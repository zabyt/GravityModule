package dev.dancingroot.gravity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GravityContractTest {
	@Test
	fun moduleControlOnlyAcceptsModuleIdentity() {
		assertTrue(GravityContract.isAuthorizedModuleSender(GravityContract.MODULE_PACKAGE))
		assertFalse(GravityContract.isAuthorizedModuleSender(null))
		assertFalse(GravityContract.isAuthorizedModuleSender("com.example.other"))
	}

	@Test
	fun controlActionOnlyAcceptsItsExpectedSender() {
		assertTrue(GravityContract.isAuthorizedControlSender(GravityContract.ACTION_TOGGLE, GravityContract.MODULE_PACKAGE))
		assertFalse(GravityContract.isAuthorizedControlSender(GravityContract.ACTION_TOGGLE, GravityContract.SYSTEM_UI_PACKAGE))
		assertTrue(GravityContract.isAuthorizedControlSender(GravityContract.ACTION_SYSTEM_UI_TOGGLE, GravityContract.SYSTEM_UI_PACKAGE))
		assertFalse(GravityContract.isAuthorizedControlSender(GravityContract.ACTION_SYSTEM_UI_TOGGLE, GravityContract.MODULE_PACKAGE))
		assertFalse(GravityContract.isAuthorizedControlSender("dev.dancingroot.gravity.action.UNKNOWN", GravityContract.MODULE_PACKAGE))
		assertFalse(GravityContract.isAuthorizedControlSender(null, GravityContract.MODULE_PACKAGE))
	}

	@Test
	fun systemUiControlOnlyAcceptsSystemUiIdentity() {
		assertTrue(GravityContract.isAuthorizedSystemUiSender(GravityContract.SYSTEM_UI_PACKAGE))
		assertFalse(GravityContract.isAuthorizedSystemUiSender(null))
		assertFalse(GravityContract.isAuthorizedSystemUiSender("com.example.other"))
	}

	@Test
	fun sharedControlAcceptsOnlyModuleAndSystemUiSenders() {
		assertTrue(GravityContract.isAuthorizedControlSender(GravityContract.MODULE_PACKAGE))
		assertTrue(GravityContract.isAuthorizedControlSender(GravityContract.SYSTEM_UI_PACKAGE))
		assertFalse(GravityContract.isAuthorizedControlSender(null))
		assertFalse(GravityContract.isAuthorizedControlSender("com.example.other"))
	}

	@Test
	fun stateOnlyAcceptsSupportedLauncherIdentity() {
		GravityContract.LauncherPackages.forEach {
			assertTrue(GravityContract.isAuthorizedLauncherSender(it))
		}
		assertFalse(GravityContract.isAuthorizedLauncherSender(null))
		assertFalse(GravityContract.isAuthorizedLauncherSender("com.example.other"))
	}

	@Test
	fun gravityCanOnlyBeActivatedFromHomeButCanBeDisabledElsewhere() {
		assertFalse(GravityContract.shouldAllowGravityToggle(false, false))
		assertTrue(GravityContract.shouldAllowGravityToggle(true, false))
		assertTrue(GravityContract.shouldAllowGravityToggle(true, true))
		assertTrue(GravityContract.shouldAllowGravityToggle(false, true))
	}

	@Test
	fun gravityStateIsPreservedOnlyForConfigurationChanges() {
		assertTrue(GravityContract.shouldPreserveGravityState(true))
		assertFalse(GravityContract.shouldPreserveGravityState(false))
	}

	@Test
	fun requestMatchesOnlyWhenExpectedIdIsNonzeroAndEqual() {
		assertTrue(GravityContract.isMatchingRequest(42L, 42L))
		assertFalse(GravityContract.isMatchingRequest(42L, 43L))
		assertFalse(GravityContract.isMatchingRequest(0L, 0L))
	}

	@Test
	fun stateAcceptsUnsolicitedUpdatesAndOnlyCurrentQueryReplies() {
		assertTrue(GravityContract.shouldApplyState(42L, 0L))
		assertTrue(GravityContract.shouldApplyState(42L, 42L))
		assertFalse(GravityContract.shouldApplyState(42L, 41L))
		assertFalse(GravityContract.shouldApplyState(0L, 42L))
	}

	@Test
	fun gestureDebounceDoesNotBlockTheFirstToggle() {
		assertFalse(GravityContract.isWithinDebounce(100L, null, 1000L))
		assertTrue(GravityContract.isWithinDebounce(1500L, 1000L, 1000L))
		assertFalse(GravityContract.isWithinDebounce(2000L, 1000L, 1000L))
		assertFalse(GravityContract.isWithinDebounce(900L, 1000L, 1000L))
	}
}
