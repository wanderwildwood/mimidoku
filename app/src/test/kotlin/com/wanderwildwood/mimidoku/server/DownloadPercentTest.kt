package com.wanderwildwood.mimidoku.server

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadPercentTest {

    @Test
    fun aBookOfOneFileCountsThroughItInFives() {
        assertEquals(0, AbsDownloader.percent(0, 1, 0.04f))
        assertEquals(35, AbsDownloader.percent(0, 1, 0.35f))
        assertEquals(35, AbsDownloader.percent(0, 1, 0.39f))
        assertEquals(100, AbsDownloader.percent(1, 1, 0f))
    }

    @Test
    fun chaptersDoneAndTheOneArrivingAddUp() {
        assertEquals(50, AbsDownloader.percent(2, 4, 0f))
        assertEquals(60, AbsDownloader.percent(2, 4, 0.5f))
    }

    @Test
    fun noChaptersIsNothingDone() {
        assertEquals(0, AbsDownloader.percent(0, 0, 0f))
    }
}
