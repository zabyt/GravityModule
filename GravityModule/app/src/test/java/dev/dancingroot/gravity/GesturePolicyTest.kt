package dev.dancingroot.gravity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GesturePolicyTest {
	@Test
	fun movementAtOrBelowSlopDoesNotCancelGesture() {
		assertFalse(GesturePolicy.exceedsTouchSlop(3f, 4f, 5))
		assertFalse(GesturePolicy.exceedsTouchSlop(-5f, 0f, 5))
	}

	@Test
	fun movementBeyondSlopOnEitherAxisCancelsGesture() {
		assertTrue(GesturePolicy.exceedsTouchSlop(5.1f, 0f, 5))
		assertTrue(GesturePolicy.exceedsTouchSlop(0f, -5.1f, 5))
	}
}
