package dev.dancingroot.gravity

internal object TabNavigationPolicy {
	fun indexAt(position: Float, width: Float, tabCount: Int): Int {
		if (width <= 0f || tabCount <= 0) return 0
		val index = (position.coerceIn(0f, width) / (width / tabCount)).toInt()
		return index.coerceIn(0, tabCount - 1)
	}

	fun offsetForIndex(index: Int, width: Float, bubbleWidth: Float, tabCount: Int): Float {
		if (width <= 0f || tabCount <= 0) return 0f
		val slotWidth = width / tabCount
		val safeWidth = bubbleWidth.coerceIn(0f, slotWidth)
		return index.coerceIn(0, tabCount - 1) * slotWidth + (slotWidth - safeWidth) / 2f
	}

	fun clampOffset(offset: Float, width: Float, bubbleWidth: Float): Float =
		offset.coerceIn(0f, (width - bubbleWidth).coerceAtLeast(0f))
}
