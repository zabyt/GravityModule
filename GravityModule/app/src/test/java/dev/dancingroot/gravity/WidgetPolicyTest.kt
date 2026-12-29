package dev.dancingroot.gravity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPolicyTest {
	@Test
	fun clockProvidersRemainUpright() {
		assertFalse(WidgetPolicy.shouldRotate("net.oneplus.widget.appwidget.ClockWidgetProvider"))
		assertFalse(WidgetPolicy.shouldRotate("net.oneplus.widget.appwidget.WeatherClockWidgetProvider"))
	}

	@Test
	fun nonClockAndUnknownProvidersKeepExistingRotation() {
		assertTrue(WidgetPolicy.shouldRotate("net.oneplus.widget.appwidget.WeatherWidgetProvider"))
		assertTrue(WidgetPolicy.shouldRotate(null))
	}
}
