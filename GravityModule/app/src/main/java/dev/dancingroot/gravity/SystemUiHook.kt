package dev.dancingroot.gravity

import android.content.Intent
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule

class SystemUiHook(private val module: XposedModule, private val loader: ClassLoader) {
	private val handler = Handler(Looper.getMainLooper())
	private var pendingToggle: Runnable? = null
	private var downX = 0f
	private var downY = 0f
	private val longPressMs = 650L
	private var lastToggleAt: Long? = null

	fun install() = runCatching {
		val method = View::class.java.getDeclaredMethod("dispatchTouchEvent", MotionEvent::class.java)
		module.hook(method)
			.setId("gravity-systemui-battery-touch")
			.setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
			.intercept { chain ->
				val view = chain.thisObject as? View
				val original = chain.proceed()
				val event = chain.args.firstOrNull() as? MotionEvent
				if (view != null && event != null) handleTouch(view, event, original == true)
				original
			}
	}.onFailure { module.log(android.util.Log.ERROR, GravityContract.TAG, "SystemUI hook failed", it) }

	private fun handleTouch(view: View, e: MotionEvent, handled: Boolean) {
		when (e.actionMasked) {
			MotionEvent.ACTION_DOWN ->
				if (handled && pendingToggle == null && isBatteryView(view, e)) {
					downX = e.rawX
					downY = e.rawY
					pendingToggle = Runnable { pendingToggle = null; toggle(view) }.also { handler.postDelayed(it, longPressMs) }
				}
			MotionEvent.ACTION_MOVE -> {
				if (pendingToggle != null) {
					val slop = android.view.ViewConfiguration.get(view.context).scaledTouchSlop
					if (GesturePolicy.exceedsTouchSlop(e.rawX - downX, e.rawY - downY, slop)) cancel()
				}
			}
			MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> cancel()
		}
	}

	private fun cancel() {
		pendingToggle?.let(handler::removeCallbacks)
		pendingToggle = null
	}

	private fun toggle(view: View) {
		val now = SystemClock.uptimeMillis()
		if (GravityContract.isWithinDebounce(now, lastToggleAt, 1000L)) return
		lastToggleAt = now
		val context = view.context
		context.getSystemService(Vibrator::class.java)?.vibrate(
			VibrationEffect.createOneShot(80L, VibrationEffect.DEFAULT_AMPLITUDE)
		)
		GravityContract.sendToLauncher(context, GravityContract.ACTION_SYSTEM_UI_TOGGLE)
	}

	private fun isBatteryView(view: View, event: MotionEvent): Boolean {
		val idName = runCatching { view.resources.getResourceEntryName(view.id) }.getOrDefault("").lowercase()
		val description = view.contentDescription?.toString()?.lowercase().orEmpty()
		val className = view.javaClass.name.lowercase()
		if ("battery" in idName || "battery" in description || "battery" in className) return true
		val width = view.resources.displayMetrics.widthPixels
		return event.rawY < 220f && event.rawX > width * 0.84f
	}

}
