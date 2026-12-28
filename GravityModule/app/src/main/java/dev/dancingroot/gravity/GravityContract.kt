package dev.dancingroot.gravity

import android.app.BroadcastOptions
import android.content.Context
import android.content.Intent
import android.os.Build

object GravityContract {
	const val TAG = "GravityModule"
	const val ACTION_TOGGLE = "dev.dancingroot.gravity.action.TOGGLE"
	const val ACTION_QUERY = "dev.dancingroot.gravity.action.QUERY"
	const val ACTION_STATE = "dev.dancingroot.gravity.action.STATE"
	const val EXTRA_ENABLED = "enabled"
	const val EXTRA_HOOK_RESPONDED = "hook_responded"
	const val EXTRA_REQUEST_ID = "request_id"
	const val MODULE_PACKAGE = "dev.dancingroot.gravity"
	val LauncherPackages = setOf("com.android.launcher", "com.android.launcher3", "com.oplus.launcher", "com.oneplus.launcher", "com.heytap.launcher")

	// The launcher owns the state: senders only ask it to toggle or report.
	fun sendToLauncher(context: Context, action: String, requestId: Long? = null) {
		val options = if (Build.VERSION.SDK_INT >= 34)
			BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle() else null
		LauncherPackages.forEach {
			val intent = Intent(action).setPackage(it).apply {
				if (requestId != null) putExtra(EXTRA_REQUEST_ID, requestId)
			}
			if (Build.VERSION.SDK_INT >= 34) context.sendBroadcast(intent, null, options)
			else context.sendBroadcast(intent)
		}
	}
}
