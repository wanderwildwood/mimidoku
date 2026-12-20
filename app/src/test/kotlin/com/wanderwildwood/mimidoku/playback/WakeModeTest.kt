package com.wanderwildwood.mimidoku.playback

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Test

class WakeModeTest {

    @Test fun aStreamedChapterKeepsTheWifiAwake() {
        assertEquals(C.WAKE_MODE_NETWORK, PlaybackService.wakeModeFor("https"))
        assertEquals(C.WAKE_MODE_NETWORK, PlaybackService.wakeModeFor("HTTP"))
    }

    @Test fun aFileOnThePhoneKeepsOnlyTheProcessorAwake() {
        assertEquals(C.WAKE_MODE_LOCAL, PlaybackService.wakeModeFor("file"))
        assertEquals(C.WAKE_MODE_LOCAL, PlaybackService.wakeModeFor("content"))
        assertEquals(C.WAKE_MODE_LOCAL, PlaybackService.wakeModeFor(null))
    }
}
