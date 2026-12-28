package dev.dancingroot.gravity

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

class MainActivity : Activity() {
	private var enabled = false
	private var launcherHookResponded = false
	private var activeCheckId = 0L
	private var nextCheckId = 0L
	private val handler = Handler(Looper.getMainLooper())
	private var checkTimeout: Runnable? = null
	private lateinit var statusTitle: TextView
	private lateinit var statusDetail: TextView
	private lateinit var toggleButton: Button
	private lateinit var gravityIndicator: View
	private lateinit var checkButton: Button
	private lateinit var managerRow: LinearLayout
	private lateinit var managerTitle: TextView
	private lateinit var managerDetail: TextView
	private lateinit var launcherTitle: TextView
	private lateinit var launcherDetail: TextView
	private lateinit var hookTitle: TextView
	private lateinit var hookDetail: TextView

	private val stateReceiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) {
			if (intent.action != GravityContract.ACTION_STATE ||
				!intent.getBooleanExtra(GravityContract.EXTRA_HOOK_RESPONDED, false)) return
			val requestId = intent.getLongExtra(GravityContract.EXTRA_REQUEST_ID, 0L)
			enabled = intent.getBooleanExtra(GravityContract.EXTRA_ENABLED, false)
			updateStatus()
			if (requestId == 0L || requestId != activeCheckId) return
			launcherHookResponded = true
			checkTimeout?.let(handler::removeCallbacks)
			checkTimeout = null
			checkButton.isEnabled = true
			checkButton.text = "CHECK AGAIN"
			updateHookCheck()
		}
	}

	override fun onCreate(state: Bundle?) {
		super.onCreate(state)
		window.statusBarColor = Color.rgb(15, 17, 26)
		window.navigationBarColor = Color.rgb(15, 17, 26)
		val page = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(22), dp(26), dp(22), dp(30))
			background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
				intArrayOf(Color.rgb(25, 28, 43), Color.rgb(13, 15, 23)))
		}
		page.addView(TextView(this).apply {
			text = "GRAVITY"
			textSize = 12f
			letterSpacing = 0.22f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(168, 160, 255))
		})
		page.addView(TextView(this).apply {
			text = "Your home screen,\nin motion."
			textSize = 32f
			setLineSpacing(dp(2).toFloat(), 1f)
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(246, 246, 255))
			setPadding(0, dp(9), 0, dp(8))
		})
		page.addView(TextView(this).apply {
			text = "Experimental launcher physics driven by your device movement."
			textSize = 15f
			setTextColor(Color.rgb(177, 182, 203))
			setPadding(0, 0, 0, dp(22))
		})

		val statusCard = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(18), dp(18), dp(18), dp(18))
			background = rounded(Color.rgb(34, 38, 57), dp(22))
		}
		val statusHeader = LinearLayout(this).apply {
			gravity = Gravity.CENTER_VERTICAL
			orientation = LinearLayout.HORIZONTAL
		}
		statusHeader.addView(TextView(this).apply {
			text = "●"
			textSize = 14f
			setTextColor(Color.rgb(134, 232, 173))
			setPadding(0, 0, dp(9), 0)
		})
		statusTitle = TextView(this).apply {
			textSize = 20f
			setTypeface(typeface, Typeface.BOLD)
		}
		statusHeader.addView(statusTitle)
		statusCard.addView(statusHeader)
		statusDetail = TextView(this).apply {
			textSize = 14f
			setTextColor(Color.rgb(184, 189, 208))
			setPadding(0, dp(8), 0, 0)
		}
		statusCard.addView(statusDetail)
		page.addView(statusCard, matchWrap().apply { bottomMargin = dp(14) })

		val activationRow = LinearLayout(this).apply {
			orientation = LinearLayout.HORIZONTAL
			gravity = Gravity.CENTER_VERTICAL
			setPadding(dp(14), dp(6), dp(8), dp(6))
			background = rounded(Color.rgb(34, 38, 57), dp(17))
		}
		gravityIndicator = View(this).apply {
			background = rounded(Color.rgb(220, 75, 88), dp(20))
			contentDescription = "Gravity disabled"
			setLayerType(View.LAYER_TYPE_SOFTWARE, null)
		}
		activationRow.addView(gravityIndicator, LinearLayout.LayoutParams(dp(20), dp(20)).apply {
			marginEnd = dp(12)
		})
		toggleButton = Button(this).apply {
			textSize = 14f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.WHITE)
			isAllCaps = false
			stateListAnimator = null
			setPadding(dp(8), 0, dp(8), 0)
			setOnClickListener { toggleGravity() }
		}
		activationRow.addView(toggleButton, LinearLayout.LayoutParams(0, dp(52), 1f))
		page.addView(activationRow, matchWrap().apply { bottomMargin = dp(10) })
		page.addView(TextView(this).apply {
			text = "Quick toggle: press and hold the battery icon at the top-right of the status bar for about 0.7 seconds. Keep your finger still; a short tap will not toggle gravity."
			textSize = 13f
			setTextColor(Color.rgb(177, 182, 203))
			setPadding(dp(4), dp(2), dp(4), dp(18))
		}, matchWrap())

		val checkHeader = LinearLayout(this).apply {
			orientation = LinearLayout.HORIZONTAL
			gravity = Gravity.CENTER_VERTICAL
		}
		checkHeader.addView(sectionTitle("SETUP CHECK"), LinearLayout.LayoutParams(0, -2, 1f))
		checkButton = Button(this).apply {
			text = "CHECK"
			textSize = 12f
			isAllCaps = false
			setTextColor(Color.rgb(195, 190, 255))
			background = rounded(Color.rgb(48, 48, 75), dp(12))
			stateListAnimator = null
			setPadding(dp(12), 0, dp(12), 0)
			setOnClickListener { runSetupCheck() }
		}
		checkHeader.addView(checkButton, LinearLayout.LayoutParams(-2, dp(38)))
		page.addView(checkHeader, matchWrap().apply { bottomMargin = dp(10) })

		val checksCard = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(14), dp(4), dp(14), dp(4))
			background = rounded(Color.rgb(24, 27, 41), dp(18))
		}
		val managerCheck = addCheckRow(checksCard, "Vector / LSPosed manager", "Checking installed manager apps…")
		managerTitle = managerCheck.first
		managerDetail = managerCheck.second
		val launcherCheck = addCheckRow(checksCard, "Supported launcher", "Checking installed launcher…")
		launcherTitle = launcherCheck.first
		launcherDetail = launcherCheck.second
		val hookCheck = addCheckRow(checksCard, "Launcher hook", "Run the setup check to verify the live hook.")
		hookTitle = hookCheck.first
		hookDetail = hookCheck.second
		page.addView(checksCard, matchWrap().apply { bottomMargin = dp(12) })

		page.addView(infoCard("MANUAL STEP", "Confirm module scope",
			"In Vector / LSPosed, enable GravityModule for both the launcher and System UI, then restart those processes. Android does not expose the manager’s scope settings to ordinary apps, so confirm this part in the manager."),
			matchWrap().apply { bottomMargin = dp(12) })

		managerRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
		managerRow.addView(Button(this).apply {
			text = "OPEN MODULE MANAGER"
			textSize = 14f
			isAllCaps = false
			setTextColor(Color.rgb(232, 231, 255))
			background = rounded(Color.rgb(49, 51, 76), dp(15))
			stateListAnimator = null
			setOnClickListener { openManager() }
		}, matchWrap(dp(50)))
		page.addView(managerRow, matchWrap().apply { bottomMargin = dp(20) })

		page.addView(sectionTitle("GOOD TO KNOW"), matchWrap().apply { bottomMargin = dp(8) })
		page.addView(infoCard("BETA", "Expect bugs",
			"Some widgets may disappear or behave incorrectly. This early build has not been tested on every ColorOS 17 phone. Back up your home-screen layout before trying it."), matchWrap())

		setContentView(ScrollView(this).apply {
			setFillViewport(true)
			clipToPadding = false
			addView(page, ViewGroup.LayoutParams(-1, -2))
		})
		updateStatus()
		refreshPackageChecks()
		animateEntrance(page)
	}

	override fun onStart() {
		super.onStart()
		registerReceiver(stateReceiver, IntentFilter(GravityContract.ACTION_STATE), Context.RECEIVER_EXPORTED)
		runSetupCheck()
	}

	override fun onStop() {
		checkTimeout?.let(handler::removeCallbacks)
		checkTimeout = null
		unregisterReceiver(stateReceiver)
		super.onStop()
	}

	private fun runSetupCheck() {
		launcherHookResponded = false
		updateHookCheck()
		refreshPackageChecks()
		nextCheckId = maxOf(System.nanoTime(), nextCheckId + 1L)
		activeCheckId = nextCheckId
		GravityContract.sendToLauncher(this, GravityContract.ACTION_QUERY, activeCheckId)
		checkButton.isEnabled = false
		checkButton.text = "CHECKING"
		checkTimeout?.let(handler::removeCallbacks)
		checkTimeout = Runnable {
			if (activeCheckId == 0L) return@Runnable
			checkButton.isEnabled = true
			checkButton.text = "CHECK AGAIN"
			activeCheckId = 0L
			updateHookCheck()
		}
		handler.postDelayed(checkTimeout!!, 5000L)
	}

	private fun refreshPackageChecks() {
		val managerPackage = listOf("org.matrix.vector.manager", "org.lsposed.manager").firstOrNull(::isPackageInstalled)
		if (managerPackage != null) {
			managerTitle.text = "Manager app found"
			managerDetail.text = "${appLabel(managerPackage)} is installed. Scope still needs manual confirmation."
			setCheckColor(managerTitle, true)
		} else {
			managerTitle.text = "Manager app not detected"
			managerDetail.text = "It may use a different package name or be hidden from this app."
			setCheckColor(managerTitle, false)
		}
		val launcherPackage = GravityContract.LauncherPackages.firstOrNull(::isPackageInstalled)
		if (launcherPackage != null) {
			launcherTitle.text = "Launcher found"
			launcherDetail.text = appLabel(launcherPackage)
			setCheckColor(launcherTitle, true)
		} else {
			launcherTitle.text = "Supported launcher not detected"
			launcherDetail.text = "A supported launcher build is required."
			setCheckColor(launcherTitle, false)
		}
		managerRow.visibility = if (managerPackage == null) View.GONE else View.VISIBLE
		updateHookCheck()
	}

	private fun updateHookCheck() {
		if (!::hookTitle.isInitialized) return
		if (launcherHookResponded) {
			hookTitle.text = "Launcher hook responded"
			hookDetail.text = "The live launcher module answered the check."
			setCheckColor(hookTitle, true)
		} else {
			hookTitle.text = "Launcher hook not confirmed"
			hookDetail.text = "Enable GravityModule for the launcher in Vector / LSPosed and restart it."
			setCheckColor(hookTitle, false)
		}
	}

	private fun isPackageInstalled(packageName: String): Boolean = try {
		packageManager.getApplicationInfo(packageName, 0)
		true
	} catch (_: PackageManager.NameNotFoundException) {
		false
	}

	private fun appLabel(packageName: String): String = try {
		packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
		} catch (_: Exception) {
			packageName
		}

	private fun openManager() {
		val packageName = listOf("org.matrix.vector.manager", "org.lsposed.manager").firstOrNull(::isPackageInstalled)
		if (packageName == null) {
			Toast.makeText(this, "No supported manager app was detected.", Toast.LENGTH_SHORT).show()
			return
		}
		val intent = packageManager.getLaunchIntentForPackage(packageName)
		if (intent != null) startActivity(intent)
		else Toast.makeText(this, "Could not open ${appLabel(packageName)}.", Toast.LENGTH_SHORT).show()
	}

	private fun toggleGravity() {
		toggleButton.isEnabled = false
		GravityContract.sendToLauncher(this, GravityContract.ACTION_TOGGLE)
		toggleButton.postDelayed({ toggleButton.isEnabled = true }, 700L)
	}

	private fun updateStatus() {
		if (!::statusTitle.isInitialized) return
		statusTitle.text = if (enabled) "Gravity is active" else "Gravity is ready"
		statusTitle.setTextColor(if (enabled) Color.rgb(143, 239, 177) else Color.rgb(238, 239, 250))
		statusDetail.text = if (enabled) "Tilt to move workspace items. Dock apps return when gravity is disabled." else "Run the setup check before enabling to confirm the launcher hook is responding."
		toggleButton.text = if (enabled) "DEACTIVATE GRAVITY" else "ACTIVATE GRAVITY"
		toggleButton.background = rounded(Color.rgb(105, 91, 238), dp(14))
		if (::gravityIndicator.isInitialized) {
			val from = if (gravityIndicator.contentDescription == "Gravity enabled") Color.rgb(77, 201, 135) else Color.rgb(220, 75, 88)
			val to = if (enabled) Color.rgb(77, 201, 135) else Color.rgb(220, 75, 88)
			gravityIndicator.contentDescription = if (enabled) "Gravity enabled" else "Gravity disabled"
			ValueAnimator.ofObject(ArgbEvaluator(), from, to).apply {
				duration = 320L
				addUpdateListener { gravityIndicator.background = rounded(it.animatedValue as Int, dp(20)) }
				start()
			}
			gravityIndicator.animate().cancel()
			gravityIndicator.scaleX = 1f
			gravityIndicator.scaleY = 1f
			gravityIndicator.animate().scaleX(1.2f).scaleY(1.2f).setDuration(160L).withEndAction {
				gravityIndicator.animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
			}.start()
		}
	}

	private fun animateEntrance(container: ViewGroup) {
		container.post {
			for (index in 0 until container.childCount) {
				val child = container.getChildAt(index)
				child.alpha = 0f
				child.translationY = dp(14).toFloat()
				child.animate().alpha(1f).translationY(0f)
					.setStartDelay(index * 45L).setDuration(320L).start()
			}
		}
	}

	private fun addCheckRow(parent: LinearLayout, title: String, detail: String): Pair<TextView, TextView> {
		val row = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(4), dp(12), dp(4), dp(12))
		}
		val titleView = TextView(this).apply {
			text = title
			textSize = 15f
			setTypeface(typeface, Typeface.BOLD)
		}
		val detailView = TextView(this).apply {
			text = detail
			textSize = 13f
			setTextColor(Color.rgb(172, 178, 200))
			setPadding(0, dp(3), 0, 0)
		}
		row.addView(titleView)
		row.addView(detailView)
		parent.addView(row, matchWrap())
		return titleView to detailView
	}

	private fun infoCard(label: String, title: String, description: String) = LinearLayout(this).apply {
		orientation = LinearLayout.VERTICAL
		setPadding(dp(16), dp(15), dp(16), dp(15))
		background = rounded(Color.rgb(27, 30, 45), dp(17))
		addView(TextView(this@MainActivity).apply {
			text = label
			textSize = 10f
			letterSpacing = 0.14f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(176, 166, 255))
		})
		addView(TextView(this@MainActivity).apply {
			text = title
			textSize = 16f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(239, 240, 250))
			setPadding(0, dp(5), 0, dp(4))
		})
		addView(TextView(this@MainActivity).apply {
			text = description
			textSize = 13f
			setTextColor(Color.rgb(174, 180, 201))
		})
	}

	private fun sectionTitle(title: String) = TextView(this).apply {
		text = title
		textSize = 11f
		letterSpacing = 0.16f
		setTypeface(typeface, Typeface.BOLD)
		setTextColor(Color.rgb(157, 164, 190))
	}

	private fun setCheckColor(view: TextView, good: Boolean) {
		view.setTextColor(if (good) Color.rgb(139, 231, 175) else Color.rgb(255, 195, 126))
	}

	private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
		setColor(color)
		cornerRadius = radius.toFloat()
	}

	private fun matchWrap(height: Int = -2) = LinearLayout.LayoutParams(-1, height)

	private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
