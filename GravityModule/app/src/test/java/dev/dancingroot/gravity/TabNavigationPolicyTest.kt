package dev.dancingroot.gravity

import org.junit.Assert.assertEquals
import org.junit.Test

class TabNavigationPolicyTest {
	@Test
	fun pointerPositionSelectsAndClampsTabIndex() {
		assertEquals(0, TabNavigationPolicy.indexAt(-12f, 400f, 4))
		assertEquals(1, TabNavigationPolicy.indexAt(101f, 400f, 4))
		assertEquals(3, TabNavigationPolicy.indexAt(400f, 400f, 4))
		assertEquals(0, TabNavigationPolicy.indexAt(50f, 0f, 4))
	}

	@Test
	fun selectionPillOffsetIsCenteredAndClampedToTabBar() {
		assertEquals(306f, TabNavigationPolicy.offsetForIndex(3, 400f, 88f, 4), 0.01f)
		assertEquals(0f, TabNavigationPolicy.clampOffset(-20f, 400f, 88f), 0.01f)
		assertEquals(312f, TabNavigationPolicy.clampOffset(400f, 400f, 88f), 0.01f)
	}
}
