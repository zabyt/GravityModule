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
}
