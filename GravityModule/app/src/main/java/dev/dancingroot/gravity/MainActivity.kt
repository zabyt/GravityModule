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
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.liquidglass.LiquidGlassButton
import com.example.liquidglass.GlassMaterial
import com.example.liquidglass.LiquidGlassListGroup
import com.example.liquidglass.LiquidGlassListItem
import com.example.liquidglass.LiquidGlassTabBar
import com.example.liquidglass.LiquidGlassView
import kotlin.math.roundToInt

class MainActivity : Activity() {
	private var enabled = false
	private var launcherHookResponded = false
	private var launcherHookCheckTimedOut = false
	private var managerPackageDetected = false
	private var launcherPackageDetected = false
	private var activeCheckId = 0L
	private var nextCheckId = 0L
	private val handler = Handler(Looper.getMainLooper())
	private var checkTimeout: Runnable? = null
	private lateinit var pageContainer: FrameLayout
	private lateinit var navBar: LiquidGlassTabBar
	private val tabPages = mutableListOf<ScrollView>()
	private var selectedTab = -1
	private val pageTransitionGenerations = mutableMapOf<Int, Int>()
	private lateinit var statusTitle: TextView
	private lateinit var statusDetail: TextView
	private lateinit var statusIndicator: TextView
	private lateinit var checkButton: LiquidGlassButton
	private lateinit var managerRow: LinearLayout
	private lateinit var managerTitle: TextView
	private lateinit var managerDetail: TextView
	private lateinit var launcherTitle: TextView
	private lateinit var launcherDetail: TextView
	private lateinit var hookTitle: TextView
	private lateinit var hookDetail: TextView
	private lateinit var setupGuidanceDetail: TextView

	private val stateReceiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) {
			if (intent.action != GravityContract.ACTION_STATE ||
				!GravityContract.isAuthorizedLauncherSender(sentFromPackage) ||
				!intent.getBooleanExtra(GravityContract.EXTRA_HOOK_RESPONDED, false)) return
			val requestId = intent.getLongExtra(GravityContract.EXTRA_REQUEST_ID, 0L)
			if (!GravityContract.shouldApplyState(activeCheckId, requestId)) return
			enabled = intent.getBooleanExtra(GravityContract.EXTRA_ENABLED, false)
			updateStatus()
			if (!GravityContract.isMatchingRequest(activeCheckId, requestId)) return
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
		window.statusBarColor = Color.rgb(10, 15, 31)
		window.navigationBarColor = Color.rgb(10, 15, 31)
		val page = createPage()
		page.addView(pageTitle("Gravity", "Your launcher, responding to motion."), matchWrap().apply { bottomMargin = dp(20) })
		page.addView(sectionTitle("MODULE STATUS"), matchWrap().apply { bottomMargin = dp(10) })

		val statusContent = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(22), dp(22), dp(22), dp(22))
		}
		val statusHeader = LinearLayout(this).apply {
			gravity = Gravity.CENTER_VERTICAL
			orientation = LinearLayout.HORIZONTAL
		}
		statusIndicator = TextView(this).apply {
			text = "●"
			textSize = 12f
			setTextColor(Color.rgb(134, 232, 173))
			setPadding(0, 0, dp(9), 0)
		}
		statusHeader.addView(statusIndicator)
		statusHeader.addView(TextView(this).apply {
			text = "GRAVITY MODULE"
			textSize = 11f
			letterSpacing = 0.12f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(194, 187, 255))
		}, LinearLayout.LayoutParams(0, -2, 1f))
		statusHeader.addView(TextView(this).apply {
			text = "◉"
			textSize = 25f
			gravity = Gravity.CENTER
			setTextColor(Color.argb(190, 188, 206, 255))
		}, LinearLayout.LayoutParams(dp(44), dp(44)))
		statusContent.addView(statusHeader)
		statusTitle = TextView(this).apply {
			textSize = 27f
			setTypeface(typeface, Typeface.BOLD)
			setPadding(0, dp(15), 0, 0)
		}
		statusContent.addView(statusTitle)
		statusDetail = TextView(this).apply {
			textSize = 14f
			setTextColor(Color.rgb(184, 189, 208))
			setPadding(0, dp(6), 0, dp(18))
		}
		statusContent.addView(statusDetail)
		statusContent.addView(actionButton("HOW TO ACTIVATE  ›") { selectTab(2) }, matchWrap(dp(48)))
		val statusCard = glassSurface(statusContent, 30, selected = true)
		page.addView(statusCard, matchWrap().apply { bottomMargin = dp(22) })

		page.addView(sectionTitle("QUICK START"), matchWrap().apply { bottomMargin = dp(10) })
		page.addView(groupedPanel {
			addView(featureRow("01", "Open your launcher Home", "Gravity can only be activated from the home screen."))
			addView(divider())
			addView(featureRow("02", "Hold the battery icon", "Press for about 650 ms, then tilt to move items."))
		}, matchWrap())

		val setupPage = buildSetupPage()
		val guidePage = buildGuidePage()

		val backdrop = FrameLayout(this).apply {
			background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
				intArrayOf(Color.rgb(7, 12, 27), Color.rgb(22, 29, 59), Color.rgb(10, 17, 36)))
		}
		pageContainer = FrameLayout(this)
		tabPages.addAll(listOf(scrollPage(page), scrollPage(setupPage), scrollPage(guidePage)))
		tabPages.forEach { pageContainer.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) }
		val appLayer = FrameLayout(this)
		appLayer.addView(pageContainer, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
		val bottomBar = createBottomNavigation()
		appLayer.addView(bottomBar, FrameLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
			leftMargin = dp(18)
			rightMargin = dp(18)
			bottomMargin = dp(14)
		})
		backdrop.addView(appLayer, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
		setContentView(backdrop)
		selectTab(0)
		updateStatus()
		refreshPackageChecks()
		animateEntrance(appLayer)
	}

	private fun createPage() = LinearLayout(this).apply {
		orientation = LinearLayout.VERTICAL
		setPadding(dp(2), dp(24), dp(2), dp(124))
	}

	private fun buildSetupPage(): LinearLayout {
		val page = createPage()
		page.addView(pageTitle("Setup", "See what is ready and what to do next."), matchWrap().apply { bottomMargin = dp(24) })
		val checkHeader = LinearLayout(this).apply {
			orientation = LinearLayout.HORIZONTAL
			gravity = Gravity.CENTER_VERTICAL
		}
		checkHeader.addView(sectionTitle("REQUIREMENTS"), LinearLayout.LayoutParams(0, -2, 1f))
		checkButton = LiquidGlassButton(this).apply {
			text = "CHECK NOW"
			setTextSize(12f)
			setTextColor(Color.rgb(235, 231, 255))
			cornerRadius = dp(16).toFloat()
			material = GlassMaterial.REGULAR
			refractionHeight = dp(12).toFloat()
			bevelWidth = dp(18).toFloat()
			enableSensorHighlight = true
			enableAdaptiveTint = true
			enableDynamicBackground = true
			setPadding(dp(14), 0, dp(14), 0)
			setOnClickListener { runSetupCheck() }
		}
		checkHeader.addView(checkButton, LinearLayout.LayoutParams(-2, dp(40)))
		page.addView(checkHeader, matchWrap().apply { bottomMargin = dp(10) })

		val checksCard = LiquidGlassListGroup(this).apply {
			style = LiquidGlassListGroup.Style.MERGED
			cornerRadius = dp(24).toFloat()
			enableDynamicBackground = true
		}
		val managerCheck = addCheckRow(checksCard, "Manager app", "Checking installed manager apps…")
		managerTitle = managerCheck.first
		managerDetail = managerCheck.second
		val launcherCheck = addCheckRow(checksCard, "Supported launcher", "Checking installed launcher…")
		launcherTitle = launcherCheck.first
		launcherDetail = launcherCheck.second
		val hookCheck = addCheckRow(checksCard, "Launcher hook", "Run the check to verify the live hook.")
		hookTitle = hookCheck.first
		hookDetail = hookCheck.second
		page.addView(checksCard, matchWrap().apply { bottomMargin = dp(24) })
		page.addView(sectionTitle("NEXT ACTION"), matchWrap().apply { bottomMargin = dp(10) })
		setupGuidanceDetail = TextView(this).apply {
			textSize = 14f
			setLineSpacing(dp(2).toFloat(), 1f)
			setTextColor(Color.rgb(190, 204, 231))
		}
		page.addView(glassSurface(LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(18), dp(16), dp(18), dp(16))
			addView(setupGuidanceDetail, matchWrap())
		}, 20), matchWrap().apply { bottomMargin = dp(24) })

		page.addView(sectionTitle("FRAMEWORK ACCESS"), matchWrap().apply { bottomMargin = dp(10) })
		page.addView(infoCard("VECTOR / LSPOSED", "Confirm module scope",
			"Enable GravityModule for both the launcher and System UI, then restart those processes. Android does not expose manager scope settings to ordinary apps. Back up your launcher layout before testing this beta."),
			matchWrap().apply { bottomMargin = dp(12) })
		managerRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
		managerRow.addView(actionButton("OPEN MODULE MANAGER  ›") { openManager() }, matchWrap(dp(50)))
		page.addView(managerRow, matchWrap().apply { bottomMargin = dp(24) })

		page.addView(sectionTitle("BUILD DETAILS"), matchWrap().apply { bottomMargin = dp(10) })
		page.addView(infoCard("CURRENT BUILD", BuildConfig.VERSION_NAME,
			"Experimental beta. Back up your home-screen layout before trying it."), matchWrap())
		return page
	}

	private fun buildGuidePage(): LinearLayout {
		val page = createPage()
		page.addView(pageTitle("Quick guide", "Three steps to try Gravity."), matchWrap().apply { bottomMargin = dp(24) })
		page.addView(TextView(this).apply {
			text = "Gravity controls are designed for your launcher home screen."
			textSize = 15f
			setTextColor(Color.rgb(181, 190, 213))
		}, matchWrap().apply { bottomMargin = dp(16) })
		val steps = groupedPanel {
			addView(featureRow("01", "Start at Home", "Open your launcher home screen. Other apps cannot activate Gravity."))
			addView(divider())
			addView(featureRow("02", "Hold to activate", "Press and hold the status-bar battery icon for about 650 ms. Keep still."))
			addView(divider())
			addView(featureRow("03", "Tilt and explore", "Tilt your phone to move workspace items. Repeat the hold to turn Gravity off."))
		}
		page.addView(steps)
		return page
	}

	private fun pageTitle(title: String, subtitle: String) = LinearLayout(this).apply {
		orientation = LinearLayout.VERTICAL
		addView(TextView(this@MainActivity).apply {
			text = title
			textSize = 36f
			letterSpacing = -0.025f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(247, 249, 255))
		})
		addView(TextView(this@MainActivity).apply {
			text = subtitle
			textSize = 14f
			setTextColor(Color.rgb(190, 204, 231))
			setPadding(0, dp(6), 0, 0)
		})
	}

	private fun panelContent() = LinearLayout(this).apply {
		orientation = LinearLayout.VERTICAL
		setPadding(dp(16), dp(4), dp(16), dp(4))
	}

	private fun groupedPanel(content: LinearLayout.() -> Unit) =
		glassSurface(panelContent().apply(content), 24)

	private fun glassSurface(content: View, radiusDp: Int, selected: Boolean = false) =
		createGlassView(radiusDp, selected).apply {
			addView(content, FrameLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
		}

	private fun createGlassView(radiusDp: Int, selected: Boolean = false) = LiquidGlassView(this).apply {
		cornerRadius = dp(radiusDp).toFloat()
		material = GlassMaterial.REGULAR
		refractionHeight = dp(12).toFloat()
		bevelWidth = dp(20).toFloat()
		dispersionStrength = 0.06f
		enableSensorHighlight = true
		enableAdaptiveTint = true
		enableDynamicBackground = true
		setGlassTint(Color.rgb(120, 118, 180), if (selected) 0.24f else 0.14f)
		elevation = dp(if (selected) 8 else 5).toFloat()
	}

	private fun featureRow(number: String, title: String, detail: String) = LinearLayout(this).apply {
		orientation = LinearLayout.HORIZONTAL
		gravity = Gravity.CENTER_VERTICAL
		setPadding(dp(2), dp(13), dp(2), dp(13))
		val marker = TextView(this@MainActivity).apply {
			text = number
			textSize = 14f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(226, 232, 255))
			gravity = Gravity.CENTER
		}
		val markerGlass = LiquidGlassView(this@MainActivity).apply {
			cornerRadius = dp(15).toFloat()
			material = GlassMaterial.REGULAR
			refractionHeight = dp(10).toFloat()
			bevelWidth = dp(16).toFloat()
			enableDynamicBackground = true
			addView(marker, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
		}
		addView(markerGlass, LinearLayout.LayoutParams(dp(42), dp(42)))
		val copy = LinearLayout(this@MainActivity).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(14), 0, 0, 0)
		}
		copy.addView(TextView(this@MainActivity).apply {
			text = title
			textSize = 16f
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(246, 246, 252))
		})
		copy.addView(TextView(this@MainActivity).apply {
			text = detail
			textSize = 13f
			setTextColor(Color.rgb(181, 187, 204))
			setPadding(0, dp(4), 0, 0)
		})
		addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
	}

	private fun divider() = View(this).apply {
		setBackgroundColor(Color.argb(42, 190, 211, 255))
		layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(1)).apply {
			leftMargin = dp(54)
		}
	}

	private fun scrollPage(page: LinearLayout) = ScrollView(this).apply {
		setFillViewport(true)
		clipToPadding = false
		isVerticalScrollBarEnabled = false
		addView(page, ViewGroup.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
	}

	private fun addPageHeading(page: LinearLayout, eyebrow: String, title: String, detail: String) {
		page.addView(sectionTitle(eyebrow), matchWrap().apply { bottomMargin = dp(12) })
		page.addView(TextView(this).apply {
			text = title
			textSize = 31f
			setLineSpacing(dp(1).toFloat(), 1f)
			setTypeface(typeface, Typeface.BOLD)
			setTextColor(Color.rgb(248, 249, 255))
		}, matchWrap())
		page.addView(TextView(this).apply {
			text = detail
			textSize = 14f
			setTextColor(Color.rgb(181, 190, 213))
			setPadding(0, dp(8), 0, dp(20))
		}, matchWrap())
	}

	private fun createBottomNavigation(): LiquidGlassTabBar = LiquidGlassTabBar(this).apply {
		setTabs(listOf(
			LiquidGlassTabBar.TabItem("Home", resources.getDrawable(android.R.drawable.ic_menu_view, theme)),
			LiquidGlassTabBar.TabItem("Setup", resources.getDrawable(android.R.drawable.ic_menu_manage, theme)),
			LiquidGlassTabBar.TabItem("Guide", resources.getDrawable(android.R.drawable.ic_menu_help, theme)),
		))
		cornerRadius = dp(30).toFloat()
		material = GlassMaterial.REGULAR
		refractionHeight = dp(18).toFloat()
		bevelWidth = dp(24).toFloat()
		dispersionStrength = 0.1f
		enableSensorHighlight = true
		enableAdaptiveTint = true
		enableDynamicBackground = true
		setGlassTint(Color.rgb(110, 120, 165), 0.2f)
		selectedTintColor = Color.rgb(235, 226, 255)
		selectedIndex = 0
		setPadding(dp(8), dp(4), dp(8), dp(4))
		backdropSource = pageContainer
		elevation = dp(12).toFloat()
		navBar = this
		onTabSelected = { index -> selectTab(index) }
	}

	private fun selectTab(index: Int) {
		if (!::pageContainer.isInitialized || index !in tabPages.indices) return
		if (selectedTab == index) return
		val previousIndex = selectedTab
		selectedTab = index
		if (::navBar.isInitialized) navBar.selectedIndex = index
		tabPages.forEachIndexed { pageIndex, page ->
			if (pageIndex == index) {
				pageTransitionGenerations[pageIndex] = (pageTransitionGenerations[pageIndex] ?: 0) + 1
				page.animate().cancel()
				page.visibility = View.VISIBLE
				page.bringToFront()
				page.alpha = 0f
				page.translationX = dp(if (index > previousIndex) 18 else -18).toFloat()
				page.animate().alpha(1f).translationX(0f).setDuration(300L)
					.setInterpolator(PathInterpolator(0.2f, 0.75f, 0.2f, 1f)).start()
			} else if (page.visibility == View.VISIBLE) {
				val generation = (pageTransitionGenerations[pageIndex] ?: 0) + 1
				pageTransitionGenerations[pageIndex] = generation
				page.animate().cancel()
				page.animate().alpha(0f).translationX(dp(if (index > pageIndex) -10 else 10).toFloat())
					.setDuration(170L).withEndAction {
						if (pageTransitionGenerations[pageIndex] == generation && selectedTab != pageIndex) {
							page.visibility = View.GONE
							page.alpha = 1f
							page.translationX = 0f
						}
					}.start()
			} else {
				page.alpha = 1f
				page.translationX = 0f
			}
		}
	}

	private fun actionButton(label: String, action: () -> Unit) = LiquidGlassButton(this).apply {
		text = label
		setTextSize(13f)
		setTextColor(Color.rgb(246, 248, 255))
		cornerRadius = dp(15).toFloat()
		material = GlassMaterial.REGULAR
		refractionHeight = dp(12).toFloat()
		bevelWidth = dp(18).toFloat()
		dispersionStrength = 0.08f
		enableSensorHighlight = true
		enableAdaptiveTint = true
		enableDynamicBackground = true
		setGlassTint(Color.rgb(111, 130, 183), 0.2f)
		setPadding(dp(14), 0, dp(14), 0)
		setOnClickListener { action() }
	}

	override fun onStart() {
		super.onStart()
		registerReceiver(stateReceiver, IntentFilter(GravityContract.ACTION_STATE), Context.RECEIVER_EXPORTED)
		runSetupCheck()
	}

	override fun onStop() {
		checkTimeout?.let(handler::removeCallbacks)
		checkTimeout = null
		activeCheckId = 0L
		unregisterReceiver(stateReceiver)
		super.onStop()
	}

	private fun runSetupCheck() {
		launcherHookResponded = false
		launcherHookCheckTimedOut = false
		updateHookCheck()
		refreshPackageChecks()
		activeCheckId = nextRequestId()
		GravityContract.sendToLauncher(this, GravityContract.ACTION_QUERY, activeCheckId)
		checkButton.isEnabled = false
		checkButton.text = "CHECKING"
		checkTimeout?.let(handler::removeCallbacks)
		checkTimeout = Runnable {
			if (activeCheckId == 0L) return@Runnable
			checkButton.isEnabled = true
			checkButton.text = "CHECK AGAIN"
			activeCheckId = 0L
			launcherHookCheckTimedOut = true
			updateHookCheck()
		}
		handler.postDelayed(checkTimeout!!, 5000L)
	}

	private fun refreshPackageChecks() {
		val managerPackage = listOf("org.matrix.vector.manager", "org.lsposed.manager").firstOrNull(::isPackageInstalled)
		managerPackageDetected = managerPackage != null
		if (managerPackage != null) {
			managerTitle.text = "Manager app found"
			managerDetail.text = "${appLabel(managerPackage)} is installed. Scope still needs manual confirmation."
			setCheckColor(managerTitle, true)
		} else {
			managerTitle.text = "Manager app not detected"
			managerDetail.text = "Install a supported Vector or LSPosed manager, or confirm its visibility."
			setCheckColor(managerTitle, false)
		}
		val launcherPackage = GravityContract.LauncherPackages.firstOrNull(::isPackageInstalled)
		launcherPackageDetected = launcherPackage != null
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
		} else if (launcherHookCheckTimedOut) {
			hookTitle.text = "Launcher did not respond"
			hookDetail.text = "Check that GravityModule is enabled for the launcher in Vector / LSPosed, then restart the launcher and try again."
			setCheckColor(hookTitle, false)
		} else {
			hookTitle.text = "Launcher hook check pending"
			hookDetail.text = "Waiting for a response from the launcher."
			setCheckColor(hookTitle, false)
		}
		updateSetupGuidance()
	}

	private fun updateSetupGuidance() {
		if (!::setupGuidanceDetail.isInitialized) return
		setupGuidanceDetail.text = when {
			!launcherPackageDetected -> "Install or switch to a supported launcher build, then run the check again."
			!managerPackageDetected -> "Install a supported Vector or LSPosed manager. Enable GravityModule for the launcher and System UI there, then check again."
			launcherHookCheckTimedOut -> "Open the module manager and confirm GravityModule is enabled for both the launcher and System UI. Restart those processes, then check again."
			launcherHookResponded -> "The launcher responded. Confirm System UI is also in module scope before using status-bar activation."
			else -> "Run the check while the supported launcher is available. Module scope must be confirmed in the manager."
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

	private fun nextRequestId(): Long {
		nextCheckId = maxOf(System.nanoTime(), nextCheckId + 1L)
		return nextCheckId
	}

	private fun updateStatus() {
		if (!::statusTitle.isInitialized) return
		statusTitle.text = if (enabled) "Gravity is active" else "Gravity is ready"
		statusTitle.setTextColor(if (enabled) Color.rgb(143, 239, 177) else Color.rgb(250, 250, 255))
		statusDetail.text = if (enabled) "Tilt to move workspace items. Long-press the battery icon again to turn gravity off." else "Gravity can only be activated while the launcher home screen is open."
		statusIndicator.setTextColor(if (enabled) Color.rgb(134, 232, 173) else Color.rgb(255, 202, 143))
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
		val row = LiquidGlassListItem(this).apply {
			headline = title
			supportingText = detail
			setLeadingIconResource(android.R.drawable.ic_menu_info_details)
			enableDynamicBackground = true
			headlineTextView.textSize = 15f
			supportingTextView.textSize = 13f
			supportingTextView.setTextColor(Color.rgb(190, 204, 231))
		}
		parent.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
		return row.headlineTextView to row.supportingTextView
	}

	private fun infoCard(label: String, title: String, description: String): LiquidGlassView {
		val content = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(dp(18), dp(17), dp(18), dp(17))
			addView(TextView(this@MainActivity).apply {
				text = label
				textSize = 10f
				letterSpacing = 0.16f
				setTypeface(typeface, Typeface.BOLD)
				setTextColor(Color.rgb(169, 197, 250))
			})
			addView(TextView(this@MainActivity).apply {
				text = title
				textSize = 17f
				setTypeface(typeface, Typeface.BOLD)
				setTextColor(Color.rgb(245, 248, 255))
				setPadding(0, dp(6), 0, dp(5))
			})
			addView(TextView(this@MainActivity).apply {
				text = description
				textSize = 13f
				setLineSpacing(dp(2).toFloat(), 1f)
				setTextColor(Color.rgb(190, 204, 231))
			})
		}
		return glassSurface(content, 20)
	}

	private fun sectionTitle(title: String) = TextView(this).apply {
		text = title
		textSize = 10f
		letterSpacing = 0.18f
		setTypeface(typeface, Typeface.BOLD)
		setTextColor(Color.rgb(164, 190, 239))
	}

	private fun setCheckColor(view: TextView, good: Boolean) {
		view.setTextColor(if (good) Color.rgb(139, 231, 175) else Color.rgb(255, 195, 126))
	}

	private fun matchWrap(height: Int = -2) = LinearLayout.LayoutParams(-1, height)

	private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

}
