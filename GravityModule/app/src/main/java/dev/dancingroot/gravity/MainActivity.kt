package dev.dancingroot.gravity

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.roundToInt

class MainActivity : Activity() {
	private var enabled = false
	private lateinit var status: TextView
	private lateinit var toggleButton: Button
	private lateinit var statusCard: LinearLayout
	private val stateReceiver = object : android.content.BroadcastReceiver() {
		override fun onReceive(context: android.content.Context, intent: Intent) {
			enabled = intent.getBooleanExtra(GravityContract.EXTRA_ENABLED, false)
			updateStatus()
		}
	}

	override fun onCreate(state: Bundle?) {
		super.onCreate(state)
		enabled = false
		window.statusBarColor = Color.rgb(18, 18, 24)
		window.navigationBarColor = Color.rgb(18, 18, 24)
		val content = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			layoutParams = ViewGroup.LayoutParams(-1, -1)
			setPadding(dp(22), dp(24), dp(22), dp(28))
			background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
				intArrayOf(Color.rgb(24, 25, 39), Color.rgb(13, 14, 21)))
		}

		content.addView(TextView(this).apply {
			text = "Gravity"
			textSize = 34f
			setTextColor(Color.rgb(238, 240, 255))
			setTypeface(typeface, android.graphics.Typeface.BOLD)
		})
		content.addView(TextView(this).apply {
			text = "Give your home screen a little motion."
			textSize = 15f
			setTextColor(Color.rgb(174, 178, 200))
			setPadding(0, dp(4), 0, dp(22))
		}, LinearLayout.LayoutParams(-1, -2))

		statusCard = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(18), dp(18), dp(18), dp(18))
			background = rounded(Color.rgb(35, 37, 56), dp(20))
		}
		status = TextView(this).apply {
			textSize = 19f
			setTypeface(typeface, android.graphics.Typeface.BOLD)
		}
		statusCard.addView(status)
		statusCard.addView(TextView(this).apply {
			text = "Workspace icons and widgets respond to device tilt. Dock apps are hidden until gravity is turned off."
			textSize = 14f
			setTextColor(Color.rgb(188, 191, 208))
			setPadding(0, dp(8), 0, 0)
		})
		content.addView(statusCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })

		toggleButton = Button(this).apply {
			text = "ENABLE GRAVITY"
			textSize = 15f
			setTextColor(Color.WHITE)
			isAllCaps = false
			background = rounded(Color.rgb(102, 91, 235), dp(16))
			stateListAnimator = null
			setOnClickListener { toggle() }
		}
		content.addView(toggleButton, LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(24) })

		content.addView(sectionTitle("GETTING STARTED"))
		content.addView(infoCard("1", "Enable the module", "Enable Gravity for both System UI and your launcher in Vector, then restart them."))
		content.addView(infoCard("2", "Turn it on", "Use the button here, or long-press the battery icon in the status bar."))
		content.addView(infoCard("3", "Tilt your device", "Move your device gently. Turn Gravity off to restore the home screen and dock."))

		setContentView(ScrollView(this).apply {
			setFillViewport(true)
			layoutParams = ViewGroup.LayoutParams(-1, -1)
			clipToPadding = false
			addView(content, ViewGroup.LayoutParams(-1, -1))
		})
		updateStatus()
	}

	private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
		setColor(color)
		cornerRadius = radius.toFloat()
	}

	private fun sectionTitle(title: String) = TextView(this).apply {
		text = title
		textSize = 12f
		letterSpacing = 0.12f
		setTypeface(typeface, android.graphics.Typeface.BOLD)
		setTextColor(Color.rgb(157, 162, 190))
		setPadding(dp(2), 0, 0, dp(10))
	}

	private fun infoCard(number: String, title: String, description: String) = LinearLayout(this).apply {
		orientation = LinearLayout.HORIZONTAL
		gravity = android.view.Gravity.CENTER_VERTICAL
		setPadding(dp(14), dp(14), dp(14), dp(14))
		background = rounded(Color.rgb(29, 31, 46), dp(16))
		val badge = TextView(this@MainActivity).apply {
			text = number
			textSize = 15f
			setTypeface(typeface, android.graphics.Typeface.BOLD)
			setTextColor(Color.WHITE)
			gravity = android.view.Gravity.CENTER
			background = rounded(Color.rgb(75, 69, 142), dp(20))
		}
		addView(badge, LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(12) })
		addView(LinearLayout(this@MainActivity).apply {
			orientation = LinearLayout.VERTICAL
			addView(TextView(this@MainActivity).apply {
				text = title
				textSize = 15f
				setTypeface(typeface, android.graphics.Typeface.BOLD)
				setTextColor(Color.rgb(237, 238, 247))
			})
			addView(TextView(this@MainActivity).apply {
				text = description
				textSize = 13f
				setTextColor(Color.rgb(171, 175, 194))
				setPadding(0, dp(3), 0, 0)
			})
		}, LinearLayout.LayoutParams(0, -2, 1f))
		layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
	}

	override fun onStart() {
		super.onStart()
		registerReceiver(stateReceiver, IntentFilter(GravityContract.ACTION_STATE), Context.RECEIVER_EXPORTED)
		GravityContract.sendToLauncher(this, GravityContract.ACTION_QUERY)
	}

	override fun onStop() {
		unregisterReceiver(stateReceiver)
		super.onStop()
	}

	private fun toggle() = GravityContract.sendToLauncher(this, GravityContract.ACTION_TOGGLE)

	private fun updateStatus() {
		status.text = if (enabled) "●  Gravity is active" else "○  Gravity is ready"
		status.setTextColor(if (enabled) Color.rgb(133, 235, 174) else Color.rgb(221, 223, 239))
		if (::toggleButton.isInitialized) toggleButton.text = if (enabled) "DISABLE GRAVITY" else "ENABLE GRAVITY"
		if (::toggleButton.isInitialized) toggleButton.background = rounded(
			if (enabled) Color.rgb(185, 74, 91) else Color.rgb(102, 91, 235), dp(16))
	}

	private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
