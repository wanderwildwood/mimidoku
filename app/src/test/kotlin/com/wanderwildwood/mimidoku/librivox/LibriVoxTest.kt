package com.wanderwildwood.mimidoku.librivox

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibriVoxTest {

    @Test
    fun chapterIdGivesBackItsAddress() {
        val url = "https://www.archive.org/download/book/part_01_64kb.mp3"
        val chapter = LibriVox.chapterUri("253", url)
        assertTrue(LibriVox.isLibriVox(chapter))
        assertEquals(url, LibriVox.streamUrlOf(chapter))
        assertEquals("253", LibriVox.idOf(LibriVox.bookUri("253")))
    }

    @Test
    fun otherChaptersHaveNoStreamAddress() {
        assertNull(LibriVox.streamUrlOf("ABS:item:ino"))
        assertNull(LibriVox.streamUrlOf("content://com.android.externalstorage.documents/tree/x"))
        assertNull(LibriVox.Files.chapterUrl("NC:book", LibriVox.chapterUri("1", "https://example.org/a.mp3")))
        assertFalse(LibriVox.isLibriVox("file:///storage/emulated/0/Music/a.mp3"))
    }

    @Test
    fun aSearchAnswerBecomesHits() {
        val json = JSONObject(
            """
            {"books":[
              {"id":"253","title":"Pride and Prejudice ","language":"English","totaltimesecs":47204,
               "authors":[{"id":"155","first_name":"Jane","last_name":"Austen"}]},
              {"id":"9","title":"Two Hands","language":"German","totaltimesecs":"60",
               "authors":[{"first_name":"Ada","last_name":"Whitlock"},{"first_name":"","last_name":"Reyes"}]},
              {"id":"","title":"No id"},
              {"id":"10","title":"   "}
            ]}
            """.trimIndent(),
        )
        val hits = LibriVox.parseBooks(json)
        assertEquals(2, hits.size)
        assertEquals(LibriVox.Hit("253", "Pride and Prejudice", "Jane Austen", 47204, "English"), hits[0])
        assertEquals("Ada Whitlock, Reyes", hits[1].author)
        assertEquals(60L, hits[1].seconds)
    }

    @Test
    fun chaptersComeInReadingOrderOverHttps() {
        val sections = JSONArray(
            """
            [
              {"section_number":"2","title":"Chapter 2","listen_url":"http://www.archive.org/download/b/two.mp3","playtime":"300"},
              {"section_number":"1","title":"Chapter 1","listen_url":"https://www.archive.org/download/b/one.mp3","playtime":"1132"},
              {"section_number":"3","title":"No audio","listen_url":"","playtime":"10"}
            ]
            """.trimIndent(),
        )
        val parsed = LibriVox.parseSections(sections)
        assertEquals(listOf("Chapter 1", "Chapter 2"), parsed.map { it.title })
        assertEquals("https://www.archive.org/download/b/two.mp3", parsed[1].url)
        assertEquals(1132L, parsed[0].seconds)
    }

    @Test
    fun aLeadingArticleIsAlsoSearchedWithout() {
        assertEquals("Christmas Carol", LibriVox.withoutArticle("A Christmas Carol"))
        assertEquals("happy prince", LibriVox.withoutArticle("the happy prince"))
        assertEquals("Outback Marriage", LibriVox.withoutArticle("An  Outback Marriage"))
        assertEquals("Theodora", LibriVox.withoutArticle("Theodora"))
        assertEquals("Anna Karenina", LibriVox.withoutArticle("Anna Karenina"))
    }

    @Test
    fun aDownloadIsEstimatedAt64KilobitsASecond() {
        assertEquals(374_400_000L, LibriVox.estimatedBytes(13 * 3_600_000L))
        assertEquals(0L, LibriVox.estimatedBytes(-1))
    }
}
