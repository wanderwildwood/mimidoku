package com.wanderwildwood.mimidoku.librivox

import android.content.res.Resources
import com.wanderwildwood.mimidoku.BuildConfig
import com.wanderwildwood.mimidoku.R
import com.wanderwildwood.mimidoku.data.BookEntity
import com.wanderwildwood.mimidoku.data.ChapterEntity
import com.wanderwildwood.mimidoku.data.LibraryDao
import com.wanderwildwood.mimidoku.server.AbsResult
import com.wanderwildwood.mimidoku.server.BookFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * LibriVox: public-domain books read aloud by volunteers, found through its own catalogue and
 * played from the Internet Archive, where LibriVox keeps the recordings.
 *
 * Off until the reader turns it on in Settings. While it is off nothing here is ever called, so
 * an app that never leaves the phone's own folders still never goes on the internet for books.
 *
 * A LibriVox book is an ordinary row in the library, like a book from a server, with one
 * difference: it can be played straight away. Its chapters' audio is the recording's address on
 * the Internet Archive, so [BookEntity.kept] is true from the moment it is added -- kept means
 * "can be played", which is what every shelf, the recent list and the player read it as. Keeping
 * it on the phone swaps each address for a file, the same way a server book is downloaded; giving
 * it back swaps the address in again. A chapter's id carries its address, so that is always
 * possible and nothing else has to be stored.
 *
 * The catalogue asks to be used considerately: results come twenty at a time, one search is two
 * requests (title and author), and a book's chapters are asked for only when the book is opened.
 */
object LibriVox {

    const val SOURCE = "LV"

    private const val API = "https://librivox.org/api/feed/audiobooks/"
    private const val LIMIT = 20
    private const val PREFIX = "librivox:"

    /** Sent with every request, so the catalogue can tell who is asking and where to find out more. */
    val userAgent = "AudioReader/${BuildConfig.VERSION_NAME} (+https://github.com/wanderwildwood/mimidoku)"

    fun bookUri(id: String) = "$PREFIX$id"

    fun isLibriVox(uri: String) = uri.startsWith(PREFIX)

    /** The book's LibriVox id, from its uri in the library. */
    fun idOf(bookUri: String) = bookUri.removePrefix(PREFIX)

    /**
     * A chapter's id: the book, then the recording's address. The address is part of the id so a
     * chapter kept on the phone can always be given its address back; LibriVox's addresses on the
     * Internet Archive do not change, so the id does not either.
     */
    fun chapterUri(bookId: String, listenUrl: String) = "$PREFIX$bookId|$listenUrl"

    /** Where a chapter can be streamed from, or null when the uri is not a LibriVox chapter's. */
    fun streamUrlOf(chapterUri: String): String? =
        chapterUri.takeIf { isLibriVox(it) && '|' in it }?.substringAfter('|')

    /** A book the catalogue found, before it is in the library. */
    data class Hit(
        val id: String,
        val title: String,
        val author: String?,
        val seconds: Long,
        val language: String?,
    )

    data class Section(val title: String, val url: String, val seconds: Long)

    data class Book(val hit: Hit, val sections: List<Section>)

    /**
     * Books whose title starts with the query, then books by an author of that surname.
     *
     * The catalogue matches a title from its start (a query of "pride" finds "Pride and
     * Prejudice") and an author by surname only, so the author search is given the last word: a
     * reader typing "jane austen" means Austen. Nothing found is an empty list, not a failure.
     *
     * Most of the catalogue files a title without its "The", "A" or "An" ("Christmas Carol"), and
     * newer entries keep it, so a title that starts with one is asked for both ways.
     */
    suspend fun search(query: String, resources: Resources): AbsResult<List<Hit>> {
        val words = query.trim()
        if (words.length < 2) return AbsResult.Success(emptyList())
        val fields = "{id,title,authors,totaltimesecs,language}"
        val titles = listOf(words, withoutArticle(words)).filter { it.length >= 2 }.distinct()
        val byTitle = mutableListOf<JSONObject?>()
        for (title in titles) {
            when (val got = get("title=" + enc("^$title") + "&fields=" + enc(fields) + "&limit=$LIMIT", resources)) {
                is AbsResult.Failure -> return got
                is AbsResult.Success -> byTitle += got.value
            }
        }
        val surname = words.substringAfterLast(' ')
        val byAuthor = if (surname.length < 2) {
            AbsResult.Success(null)
        } else {
            get("author=" + enc(surname) + "&fields=" + enc(fields) + "&limit=$LIMIT", resources)
        }
        if (byAuthor is AbsResult.Failure) return byAuthor
        val hits = LinkedHashMap<String, Hit>()
        for (json in (byTitle + (byAuthor as AbsResult.Success).value).filterNotNull()) {
            parseBooks(json).forEach { hits.putIfAbsent(it.id, it) }
        }
        return AbsResult.Success(hits.values.toList())
    }

    /** One book with its chapters, in the order they are read. */
    suspend fun book(id: String, resources: Resources): AbsResult<Book> {
        val fields = "{id,title,authors,totaltimesecs,language,sections}"
        return when (val got = get("id=" + enc(id) + "&extended=1&fields=" + enc(fields), resources)) {
            is AbsResult.Failure -> got
            is AbsResult.Success -> {
                val json = got.value?.optJSONArray("books")?.optJSONObject(0)
                val hit = json?.let(::parseHit)
                val sections = json?.optJSONArray("sections")?.let(::parseSections).orEmpty()
                if (hit == null || sections.isEmpty()) {
                    AbsResult.Failure(resources.getString(R.string.librivox_book_empty))
                } else {
                    AbsResult.Success(Book(hit, sections))
                }
            }
        }
    }

    /**
     * Puts a book into the library, ready to play, and gives back its row. A book already there
     * is left as it is -- with the reader's place in it -- and that row is given back instead.
     */
    suspend fun add(dao: LibraryDao, book: Book): BookEntity {
        val uri = bookUri(book.hit.id)
        dao.book(uri)?.let { return it }
        val chapters = book.sections.mapIndexed { index, section ->
            ChapterEntity(
                uri = chapterUri(book.hit.id, section.url),
                bookUri = uri,
                name = section.title,
                sortIndex = index,
                // The catalogue says how long each chapter is. Left at 0, the length reader would
                // open each recording over the internet to find out.
                durationMs = if (section.seconds > 0) section.seconds * 1000 else -1L,
                audioUri = section.url,
            )
        }
        val row = BookEntity(
            uri = uri,
            name = book.hit.title,
            author = book.hit.author,
            chapterCount = chapters.size,
            durationMs = chapters.sumOf { it.durationMs.coerceAtLeast(0) },
            genre = null,
            tagTitle = book.hit.title,
            tagAuthor = book.hit.author,
            currentChapterUri = null,
            positionMs = 0L,
            progressMs = 0L,
            lastPlayedAt = null,
            sourceType = SOURCE,
            kept = true,
            seenAt = 0L,
        )
        dao.insertBooks(listOf(row))
        dao.insertChapters(chapters)
        return dao.book(uri) ?: row
    }

    /**
     * About what a book takes up once downloaded. The catalog gives how long each chapter is and
     * not how big, and the recordings it points at are 64 kb/s, which is 8 bytes a millisecond.
     */
    fun estimatedBytes(durationMs: Long): Long = durationMs.coerceAtLeast(0) * 8

    /** What the downloader needs to keep a LibriVox book on the phone. */
    object Files : BookFiles {
        override fun chapterUrl(bookUri: String, chapterUri: String): String? =
            if (isLibriVox(bookUri)) streamUrlOf(chapterUri) else null

        override fun authHeader(): Pair<String, String> = "User-Agent" to userAgent
    }

    // The catalogue answers 404 for a search that found nothing, so that is an empty answer.
    private suspend fun get(query: String, resources: Resources): AbsResult<JSONObject?> =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$API?format=json&$query").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", userAgent)
                    setRequestProperty("Accept", "application/json")
                }
                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_NOT_FOUND -> AbsResult.Success(null)
                    in 200..299 -> AbsResult.Success(JSONObject(connection.inputStream.bufferedReader().readText()))
                    else -> AbsResult.Failure(resources.getString(R.string.librivox_answered, code))
                }
            } catch (e: IOException) {
                AbsResult.Failure(resources.getString(R.string.librivox_unreachable))
            } catch (e: org.json.JSONException) {
                AbsResult.Failure(resources.getString(R.string.librivox_unreadable))
            } finally {
                connection?.disconnect()
            }
        }

    /** A title without the English article it starts with, if it starts with one. */
    internal fun withoutArticle(title: String): String =
        title.replaceFirst(Regex("^(the|a|an)\\s+", RegexOption.IGNORE_CASE), "").trim()

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    internal fun parseBooks(json: JSONObject): List<Hit> {
        val books = json.optJSONArray("books") ?: return emptyList()
        return (0 until books.length()).mapNotNull { books.optJSONObject(it)?.let(::parseHit) }
    }

    internal fun parseHit(book: JSONObject): Hit? {
        val id = book.optString("id").takeIf { it.isNotBlank() } ?: return null
        val title = book.optString("title").trim().takeIf { it.isNotBlank() } ?: return null
        return Hit(
            id = id,
            title = title,
            author = book.optJSONArray("authors")?.let(::authors),
            seconds = book.optString("totaltimesecs").toLongOrNull() ?: 0L,
            language = book.optString("language").trim().takeIf { it.isNotBlank() },
        )
    }

    private fun authors(list: JSONArray): String? =
        (0 until list.length())
            .mapNotNull { list.optJSONObject(it) }
            .map { listOf(it.optString("first_name"), it.optString("last_name")).filter(String::isNotBlank).joinToString(" ").trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .takeIf { it.isNotBlank() }

    internal fun parseSections(list: JSONArray): List<Section> =
        (0 until list.length())
            .mapNotNull { list.optJSONObject(it) }
            .mapNotNull { s ->
                val url = s.optString("listen_url").trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }
                    ?: return@mapNotNull null
                Triple(s.optString("section_number").toIntOrNull() ?: Int.MAX_VALUE, s, url)
            }
            .sortedBy { it.first }
            .map { (_, s, url) ->
                Section(
                    title = s.optString("title").trim().ifBlank { "${s.optString("section_number")}" },
                    // Over https always: a plain address is one the phone may refuse to play.
                    url = url.replaceFirst("http://", "https://"),
                    seconds = s.optString("playtime").toLongOrNull() ?: 0L,
                )
            }
}
