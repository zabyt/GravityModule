package dev.dancingroot.gravity

import io.github.libxposed.api.XposedModule

object GravityHookBridge {
	@JvmStatic
	fun installSystemUi(module: XposedModule, loader: ClassLoader) {
		SystemUiHook(module, loader).install()
	}

	@JvmStatic
	fun installLauncher(module: XposedModule, loader: ClassLoader) {
		LauncherHook(module, loader).install()
	}
}
