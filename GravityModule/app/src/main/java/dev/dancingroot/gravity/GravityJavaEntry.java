package dev.dancingroot.gravity;

import android.util.Log;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public final class GravityJavaEntry extends XposedModule implements XposedModuleInterface {
	private static final String TAG = "GravityModule";
	private static final String SYSTEM_UI = "com.android.systemui";

	@Override
	public void onModuleLoaded(ModuleLoadedParam param) {
		log(Log.WARN, TAG, "BOOTSTRAP loaded process=" + param.getProcessName());
	}

	@Override
	public void onPackageReady(PackageReadyParam param) {
		try {
			String processName = param.getApplicationInfo().processName;
			log(Log.WARN, TAG, "PACKAGE_READY package=" + param.getPackageName() + ", process=" + processName);
			if (SYSTEM_UI.equals(param.getPackageName())) {
				GravityHookBridge.installSystemUi(this, param.getClassLoader());
			} else if (GravityContract.INSTANCE.getLauncherPackages().contains(param.getPackageName()) || "com.android.launcher".equals(processName) || "com.oplus.smartengine".equals(param.getPackageName())) {
				GravityHookBridge.installLauncher(this, param.getClassLoader());
			}
			log(Log.WARN, TAG, "PACKAGE_DONE package=" + param.getPackageName());
		} catch (Throwable error) {
			log(Log.ERROR, TAG, "Package setup failed for " + param.getPackageName(), error);
		}
	}
}
