package com.wanderwildwood.mimidoku.playback

import com.wanderwildwood.mimidoku.playback.SleepTimer.StoppedAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SleepStoppedAtTest {

    private val chapter = "content://books/Lighthouse%2F03.mp3"
    private val stop = StoppedAt(chapter, pausedMs = 1_800_000, fadeFromMs = 1_740_000)

    @Test
    fun readsBackWhatItWrote() {
        assertEquals(stop, StoppedAt.parse(stop.encode()))
    }

    @Test
    fun aChapterWithSpacesSurvives() {
        val spaced = stop.copy(chapterUri = "file:///sdcard/Books/The Keeper/part 3.mp3")
        assertEquals(spaced, StoppedAt.parse(spaced.encode()))
    }

    @Test
    fun nothingOrGarbageIsNowhere() {
        assertNull(StoppedAt.parse(""))
        assertNull(StoppedAt.parse("12 34"))
        assertNull(StoppedAt.parse("x 34 $chapter"))
    }

    @Test
    fun playWhereItStoppedGoesBackToTheFade() {
        assertEquals(1_740_000L, stop.resumeFrom(chapter, 1_800_000))
        // The screen's own two-second rewind on play still counts as where it stopped.
        assertEquals(1_740_000L, stop.resumeFrom(chapter, 1_798_000))
    }

    @Test
    fun aReaderWhoMovedIsLeftWhereTheyWent() {
        assertNull(stop.resumeFrom(chapter, 1_800_000 - 61_000))
        assertNull(stop.resumeFrom(chapter, 1_800_000 + 61_000))
        assertNull(stop.resumeFrom("content://books/Lighthouse%2F04.mp3", 1_800_000))
        assertNull(stop.resumeFrom(null, 1_800_000))
    }
}
