package com.wanderwildwood.mimidoku.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The chime goes by [SleepTimer.isFading], which has to agree with what the volume does. */
class SleepFadeTest {

    @Test
    fun aFullClockIsNotFading() {
        assertFalse(SleepTimer.isFading(15 * 60_000L))
        assertFalse(SleepTimer.isFading(61_000L))
    }

    @Test
    fun theLastMinuteIsFading() {
        assertTrue(SleepTimer.isFading(59_000L))
        assertTrue(SleepTimer.isFading(1_000L))
    }

    @Test
    fun fadingIsExactlyWhenTheVolumeIsDown() {
        for (left in 1_000L..120_000L step 1_000L) {
            assertEquals(SleepTimer.windDownVolume(left) < 1f, SleepTimer.isFading(left))
        }
    }
}
