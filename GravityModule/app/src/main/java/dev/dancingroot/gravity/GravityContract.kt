package dev.dancingroot.gravity

import android.app.BroadcastOptions
import android.content.Context
import android.content.Intent

object GravityContract {
	const val TAG = "GravityModule"
	const val ACTION_TOGGLE = "dev.dancingroot.gravity.action.TOGGLE"
	const val ACTION_QUERY = "dev.dancingroot.gravity.action.QUERY"
	const val ACTION_SYSTEM_UI_TOGGLE = "dev.dancingroot.gravity.action.SYSTEM_UI_TOGGLE"
	const val ACTION_STATE = "dev.dancingroot.gravity.action.STATE"
	const val PERMISSION_TOGGLE = "dev.dancingroot.gravity.permission.TOGGLE"
	const val EXTRA_ENABLED = "enabled"
	const val EXTRA_HOOK_RESPONDED = "hook_responded"
	const val EXTRA_REQUEST_ID = "request_id"
	const val MODULE_PACKAGE = "dev.dancingroot.gravity"
	const val SYSTEM_UI_PACKAGE = "com.android.systemui"
	val LauncherPackages = setOf("com.android.launcher", "com.android.launcher3", "com.oplus.launcher", "com.oneplus.launcher", "com.heytap.launcher")

	fun isAuthorizedModuleSender(sender: String?) = sender == MODULE_PACKAGE
	fun isAuthorizedSystemUiSender(sender: String?) = sender == SYSTEM_UI_PACKAGE
	fun isAuthorizedControlSender(sender: String?) =
		isAuthorizedModuleSender(sender) || isAuthorizedSystemUiSender(sender)
	fun isAuthorizedControlSender(action: String?, sender: String?) = when (action) {
		ACTION_TOGGLE -> isAuthorizedModuleSender(sender)
		ACTION_SYSTEM_UI_TOGGLE -> isAuthorizedSystemUiSender(sender)
		else -> false
	}
	fun isAuthorizedLauncherSender(sender: String?) = sender != null && sender in LauncherPackages
	fun shouldPreserveGravityState(isChangingConfigurations: Boolean) = isChangingConfigurations
	fun isMatchingRequest(expected: Long, actual: Long) = expected != 0L && expected == actual
	fun shouldApplyState(activeRequestId: Long, stateRequestId: Long) =
		stateRequestId == 0L || isMatchingRequest(activeRequestId, stateRequestId)
	fun shouldAllowGravityToggle(isHomeScreenResumed: Boolean, currentlyEnabled: Boolean) =
		isHomeScreenResumed || currentlyEnabled

	fun isWithinDebounce(now: Long, previous: Long?, debounceMs: Long) =
		previous != null && now >= previous && now - previous < debounceMs

	// The launcher owns the state: senders only ask it to toggle or report.
	fun sendToLauncher(context: Context, action: String, requestId: Long? = null) {
		val options = BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle()
		LauncherPackages.forEach {
			val intent = Intent(action).setPackage(it).apply {
				if (requestId != null) putExtra(EXTRA_REQUEST_ID, requestId)
			}
			context.sendBroadcast(intent, null, options)
		}
	}

	fun sendStateToModule(context: Context, enabled: Boolean, requestId: Long) {
		val options = BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle()
		val intent = Intent(ACTION_STATE)
			.setPackage(MODULE_PACKAGE)
			.putExtra(EXTRA_ENABLED, enabled)
			.putExtra(EXTRA_HOOK_RESPONDED, true)
			.putExtra(EXTRA_REQUEST_ID, requestId)
		context.sendBroadcast(intent, null, options)
	}
}
