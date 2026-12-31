package dev.dancingroot.gravity

import kotlin.math.abs

internal object GesturePolicy {
	fun exceedsTouchSlop(deltaX: Float, deltaY: Float, slop: Int): Boolean =
		abs(deltaX) > slop || abs(deltaY) > slop
}
