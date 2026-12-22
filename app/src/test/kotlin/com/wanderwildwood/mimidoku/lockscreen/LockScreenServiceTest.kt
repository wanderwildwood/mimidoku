package com.wanderwildwood.mimidoku.lockscreen

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockScreenServiceTest {
    @Test fun listedWhereThePhoneHasNoPlayerOfItsOwn() {
        assertTrue(LockScreenService.offeredWhen(systemPlayer = false, switchedOn = false))
        assertTrue(LockScreenService.offeredWhen(systemPlayer = false, switchedOn = true))
    }

    @Test fun notListedWhereItNeverDraws() {
        assertFalse(LockScreenService.offeredWhen(systemPlayer = true, switchedOn = false))
    }

    @Test fun stillListedWhileOnSoItCanBeSwitchedOff() {
        assertTrue(LockScreenService.offeredWhen(systemPlayer = true, switchedOn = true))
    }

    @Test fun listedMeansLeftAsTheManifestHasIt() {
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, LockScreenService.stateFor(offered = true))
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, LockScreenService.stateFor(offered = false))
    }
}
