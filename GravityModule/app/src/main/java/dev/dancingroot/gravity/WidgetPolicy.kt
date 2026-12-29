package dev.dancingroot.gravity

internal object WidgetPolicy {
	fun shouldRotate(providerClassName: String?): Boolean =
		providerClassName?.contains("clock", ignoreCase = true) != true
}
