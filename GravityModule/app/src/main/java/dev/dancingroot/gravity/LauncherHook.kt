package dev.dancingroot.gravity

import android.app.Activity
import android.content.*
import android.hardware.*
import android.os.*
import android.util.Log
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import java.lang.reflect.Method
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule

class LauncherHook(private val module: XposedModule, private val loader: ClassLoader) {
	private var attachScheduled = false

	fun install() {
		runCatching {
			val launcherClass = loader.loadClass("com.android.launcher.Launcher")
			hook(launcherClass.getDeclaredMethod("onResume"), "onResume") {
				LauncherQueryResponder.install(it, module)
				Controller.resume(it, module)
			}
			hook(launcherClass.getDeclaredMethod("onPause"), "onPause") { Controller.pause(it) }
			hook(launcherClass.getDeclaredMethod("onDestroy"), "onDestroy") { Controller.destroy(it) }
			if (!attachScheduled) {
				attachScheduled = true
				Handler(Looper.getMainLooper()).postDelayed({ Controller.attachCurrent(module) }, 1500L)
			}
			module.log(Log.INFO, GravityContract.TAG, "Launcher lifecycle hooks installed")
		}.onFailure { module.log(Log.ERROR, GravityContract.TAG, "Launcher hook failed", it) }
	}

	private fun hook(method: Method, name: String, after: (Activity) -> Unit) {
		if (name in installedHooks) return
		module.hook(method)
			.setId("gravity-launcher-$name")
			.setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
			.intercept { chain ->
				val result = chain.proceed()
				(chain.thisObject as? Activity)?.let(after)
				result
			}
		installedHooks.add(name)
	}

	private companion object { val installedHooks = mutableSetOf<String>() }
}

private object LauncherQueryResponder {
	private var registered = false

	@Synchronized
	fun install(activity: Activity, module: XposedModule) {
		if (registered) return
		val receiver = object : BroadcastReceiver() {
			override fun onReceive(context: Context, intent: Intent) {
				if (intent.action != GravityContract.ACTION_QUERY ||
					!GravityContract.isAuthorizedModuleSender(sentFromPackage)) return
				GravityContract.sendStateToModule(
					context,
					Controller.wanted,
					intent.getLongExtra(GravityContract.EXTRA_REQUEST_ID, 0L),
				)
				module.log(Log.INFO, GravityContract.TAG, "Launcher hook check answered")
			}
		}
		activity.applicationContext.registerReceiver(
			receiver,
			IntentFilter(GravityContract.ACTION_QUERY),
			Context.RECEIVER_EXPORTED,
		)
		registered = true
		module.log(Log.INFO, GravityContract.TAG, "Launcher query responder registered")
	}
}

private object Controller {
	var wanted = false
	private var active: GravityController? = null

	fun resume(activity: Activity, module: XposedModule) {
		// Only the home screen has a workspace; ignore other launcher activities.
		val id = activity.resources.getIdentifier("workspace", "id", activity.packageName)
		if (id == 0 || activity.findViewById<ViewGroup>(id) == null) {
			module.log(Log.WARN, GravityContract.TAG, "Workspace view not found in ${activity.javaClass.name}; resourceId=$id")
			return
		}
		val workspace = activity.findViewById<ViewGroup>(id) ?: return
		val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: workspace.rootView as? ViewGroup
		if (root == null) {
			module.log(Log.ERROR, GravityContract.TAG, "Could not resolve a ViewGroup root for launcher workspace")
			return
		}
		if (active?.activity !== activity) {
			active?.close(resetWanted = false)
			active = GravityController(activity, module, root, workspace)
		}
		module.log(Log.INFO, GravityContract.TAG, "Launcher home resumed: ${activity.javaClass.name}")
		active?.resume()
	}
	fun pause(activity: Activity) { if (active?.activity === activity) active?.pause() }
	fun destroy(activity: Activity) {
		if (active?.activity === activity) {
			val preserveWanted = GravityContract.shouldPreserveGravityState(activity.isChangingConfigurations)
			active?.close(resetWanted = !preserveWanted)
			active = null
		}
	}

	// Covers a launcher that was already open when the module loaded.
	fun attachCurrent(module: XposedModule) {
		runCatching {
			val thread = Class.forName("android.app.ActivityThread").getMethod("currentActivityThread").invoke(null)!!
			val records = thread.javaClass.getDeclaredField("mActivities").apply { isAccessible = true }.get(thread) as Map<*, *>
			records.values.forEach { r ->
				val a = r!!.javaClass.getDeclaredField("activity").apply { isAccessible = true }.get(r) as? Activity
				if (a != null && a.hasWindowFocus()) resume(a, module)
			}
		}.onFailure { module.log(Log.WARN, GravityContract.TAG, "Activity lookup failed", it) }
	}
}

private class GravityController(
	val activity: Activity,
	private val module: XposedModule,
	root: ViewGroup,
	workspace: ViewGroup,
) : SensorEventListener {
	private val sensors = activity.getSystemService(SensorManager::class.java)
	private val engine = PhysicsEngine(root, workspace.id)
	private var resumed = false
	private var running = false
	private var gravitySensor: Sensor? = null
	private val rotationMatrix = FloatArray(9)
	private val remappedMatrix = FloatArray(9)
	private val orientation = FloatArray(3)
	private var neutralX: Float? = null
	private var neutralY: Float? = null
	private var loggedFirstSensorEvent = false

	private val controlReceiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) {
			if (!GravityContract.isAuthorizedControlSender(intent.action, sentFromPackage)) {
				module.log(Log.WARN, GravityContract.TAG, "Rejected control sender $sentFromPackage for action ${intent.action}")
				return
			}
			module.log(Log.INFO, GravityContract.TAG,
				"Control request action=${intent.action} sender=$sentFromPackage requestId=${intent.getLongExtra(GravityContract.EXTRA_REQUEST_ID, 0L)} wanted=${Controller.wanted}")
			handleControl(context, intent)
		}
	}

	init {
		val controlFilter = IntentFilter(GravityContract.ACTION_TOGGLE).apply {
			addAction(GravityContract.ACTION_SYSTEM_UI_TOGGLE)
		}
		activity.registerReceiver(controlReceiver, controlFilter, Context.RECEIVER_EXPORTED)
		module.log(Log.INFO, GravityContract.TAG, "Launcher control receiver registered")
	}

	private fun handleControl(context: Context, intent: Intent) {
		when (intent.action) {
			GravityContract.ACTION_TOGGLE, GravityContract.ACTION_SYSTEM_UI_TOGGLE -> {
				val requestId = intent.getLongExtra(GravityContract.EXTRA_REQUEST_ID, 0L)
				if (!GravityContract.shouldAllowGravityToggle(resumed, Controller.wanted)) {
					module.log(Log.INFO, GravityContract.TAG, "Ignoring gravity activation while launcher home is not resumed")
					GravityContract.sendStateToModule(context, Controller.wanted, requestId)
					return
				}
				Controller.wanted = !Controller.wanted
				update()
			}
			else -> return
		}
		GravityContract.sendStateToModule(context, Controller.wanted,
			intent.getLongExtra(GravityContract.EXTRA_REQUEST_ID, 0L))
		module.log(Log.INFO, GravityContract.TAG, "Gravity state reported enabled=${Controller.wanted}")
	}

	fun resume() { resumed = true; update() }
	fun pause() { resumed = false; update() }
	fun close(resetWanted: Boolean) {
		resumed = false
		val wasWanted = Controller.wanted
		if (resetWanted) Controller.wanted = false
		update()
		engine.restore()
		if (resetWanted && wasWanted) {
			GravityContract.sendStateToModule(activity.applicationContext, false, 0L)
		}
		runCatching { activity.unregisterReceiver(controlReceiver) }
	}

	private fun update() {
		val run = resumed && Controller.wanted
		if (run == running) return
		running = run
		module.log(Log.INFO, GravityContract.TAG, "Controller update resumed=$resumed wanted=${Controller.wanted} running=$run")
		if (run) {
			val sensor = sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY)
				?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
				?: sensors?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
			if (sensor == null) {
				disableForUnavailableSensor("Gravity, accelerometer, and rotation-vector sensors unavailable")
				return
			}
			gravitySensor = sensor
			neutralX = null
			neutralY = null
			loggedFirstSensorEvent = false
			if (sensors?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME) != true) {
				disableForUnavailableSensor("Failed to register ${sensor.name}")
				return
			}
			module.log(Log.INFO, GravityContract.TAG, "Using motion sensor ${sensor.name} (${sensor.type})")
			engine.start()
		} else {
			sensors?.unregisterListener(this)
			gravitySensor = null
			neutralX = null
			neutralY = null
			if (Controller.wanted) engine.pause() else engine.restore()
		}
	}

	private fun disableForUnavailableSensor(message: String) {
		val wasWanted = Controller.wanted
		running = false
		gravitySensor = null
		Controller.wanted = false
		engine.restore()
		module.log(Log.ERROR, GravityContract.TAG, message)
		if (wasWanted) {
			GravityContract.sendStateToModule(activity.applicationContext, false, 0L)
		}
	}

	override fun onSensorChanged(event: SensorEvent) {
		if (event.sensor !== gravitySensor || event.values.size < 3) return
		val screenGravity = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
			SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
			val (axisX, axisY) = when (currentDisplayRotation()) {
				Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
				Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
				Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
				else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
			}
			if (!SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)) return
			SensorManager.getOrientation(remappedMatrix, orientation)
			kotlin.math.sin(orientation[2].toDouble()).toFloat() to kotlin.math.sin(orientation[1].toDouble()).toFloat()
		} else {
			val scale = if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) SensorManager.GRAVITY_EARTH else 9.81f
			val x = event.values[0] / scale
			val y = event.values[1] / scale
			when (currentDisplayRotation()) {
				Surface.ROTATION_90 -> y to -x
				Surface.ROTATION_180 -> -x to -y
				Surface.ROTATION_270 -> -y to x
				else -> -x to y
			}
		}
		if (neutralX == null || neutralY == null) {
			neutralX = screenGravity.first
			neutralY = screenGravity.second
			return
		}
		val tiltX = ((screenGravity.first - neutralX!!) * 2.5f).coerceIn(-1f, 1f)
		val tiltY = ((screenGravity.second - neutralY!!) * 2.5f).coerceIn(-1f, 1f)
		engine.setGravity(tiltX, tiltY)
		if (!loggedFirstSensorEvent) {
			loggedFirstSensorEvent = true
			module.log(Log.INFO, GravityContract.TAG, "Motion input active: x=$tiltX y=$tiltY")
		}
	}

	private fun currentDisplayRotation(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
		activity.display?.rotation ?: Surface.ROTATION_0
	} else {
		@Suppress("DEPRECATION")
		(activity.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.rotation
	}
	override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
