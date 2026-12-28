package com.wanderwildwood.mimidoku.library

import com.wanderwildwood.mimidoku.library.NotesMarkdown.Chapter
import com.wanderwildwood.mimidoku.library.NotesMarkdown.Mark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesMarkdownTest {

    private val files = listOf(Chapter("Chapter 1", "a", 0), Chapter("Chapter 2", "b", 0), Chapter("Chapter 3", "c", 0))

    @Test
    fun chaptersInReadingOrderAndTimesInOrderWithinThem() {
        val text = NotesMarkdown.write(
            "The Lighthouse Keeper", "Ada Whitlock", files,
            listOf(
                Mark("c", 4_365_000, false, "", "Compare with last week."),
                Mark("a", 90_000, false, "Where the storm begins", ""),
                Mark("c", 61_000, false, "The lamp", "Look this up."),
            ),
        )
        assertEquals(
            """
            # The Lighthouse Keeper
            *Ada Whitlock*

            ## Chapter 1

            - **00:01:30** Where the storm begins

            ## Chapter 3

            - **00:01:01** The lamp
              Look this up.
            - **01:12:45** Compare with last week.

            """.trimIndent(),
            text,
        )
    }

    @Test
    fun aNoteOfManyLinesStaysInsideItsMark() {
        val text = NotesMarkdown.write("Tides", null, files, listOf(Mark("a", 0, false, "", "One\n\nTwo  \nThree\n")))
        assertTrue(text, text.endsWith("- **00:00:00** One\n\n  Two\n  Three\n"))
        assertFalse(text, text.contains("*null*"))
    }

    @Test
    fun chaptersInsideOneFileAreToldApartByTime() {
        val inside = listOf(Chapter("Opening", "a", 0), Chapter("The Ferry", "a", 60_000), Chapter("Home", "a", 120_000))
        val text = NotesMarkdown.write("Tides", null, inside, listOf(Mark("a", 60_000, false, "", "at the start"), Mark("a", 119_999, false, "", "at the end")))
        assertEquals("# Tides\n\n## The Ferry\n\n- **00:01:00** at the start\n- **00:01:59** at the end\n", text)
    }

    @Test
    fun aBookOfOneChapterHasNoHeading() {
        val text = NotesMarkdown.write("Tides", null, listOf(Chapter("tides_final", "a", 0)), listOf(Mark("a", 1_000, false, "", "x")))
        assertEquals("# Tides\n\n- **00:00:01** x\n", text)
    }

    @Test
    fun theTimersOwnMarkIsLeftOutUntilSomethingIsWrittenThere() {
        assertFalse(NotesMarkdown.wanted(true, "", " "))
        assertTrue(NotesMarkdown.wanted(true, "", "fell asleep here"))
        assertTrue(NotesMarkdown.wanted(false, "", ""))
        assertFalse(NotesMarkdown.write("T", null, files, listOf(Mark("a", 5_000, true, "", ""))).contains("**"))
    }

    @Test
    fun aMarkWhoseFileIsGoneIsStillWritten() {
        assertTrue(NotesMarkdown.write("T", null, files, listOf(Mark("gone", 5_000, false, "", "kept"))).contains("- **00:00:05** kept"))
    }

    @Test
    fun theFileNameHoldsNothingAFileOrALinkCannot() {
        assertEquals("Tides North, Part 2.md", NotesMarkdown.fileName("Tides: North, Part #2"))
        assertEquals("Notes.md", NotesMarkdown.fileName("???"))
    }
}
