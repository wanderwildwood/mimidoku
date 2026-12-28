package com.wanderwildwood.mimidoku.data

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.wanderwildwood.mimidoku.library.Book
import com.wanderwildwood.mimidoku.library.OpenedBook
import com.wanderwildwood.mimidoku.library.BookScanner
import com.wanderwildwood.mimidoku.library.Folders
import com.wanderwildwood.mimidoku.library.TreeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * What the app knows about the reader's books.
 *
 * The point of this layer is that opening the app never waits on the card. What is known is
 * returned immediately from the database; a scan is something that happens afterwards and quietly
 * corrects it.
 */
class LibraryRepository(private val context: Context) {

    private val dao = LibraryDatabase.get(context).dao()

    val books: Flow<List<BookEntity>> = dao.books()

    suspend fun known(): Int = dao.count()

    /** How many books are listed as read off the card, from a granted folder. */
    suspend fun cardBooks(): Int = dao.bookUrisFrom(SOURCE_LOCAL).size

    /**
     * Reads the card and folds the result into what is already known.
     *
     * Positions survive: a book that is still there keeps where the reader was, because a rescan
     * knows about files and nothing about reading.
     */
    suspend fun rescan(trees: List<Uri>): Map<String, TreeShape> {
        val scanner = BookScanner(context.contentResolver)
        val preferences = Preferences.of(context)
        val results = trees.associate {
            it.toString() to scanner.scan(it, preferences.reading(it.toString()))
        }

        // Merged across every granted folder before writing: merge() removes what it did not see,
        // so handing it one folder at a time would have each scan delete the others' books.
        val hidden = preferences.hiddenBooks
        val found = results.values.flatMap { it.books }
            .distinctBy { it.chapters.first().uri }
            .filter { it.chapters.first().uri.toString() !in hidden }
        val books = found.map { it.toEntity() }
        val chapters = found.flatMap { book ->
            book.chapters.mapIndexed { index, chapter ->
                ChapterEntity(
                    uri = chapter.uri.toString(),
                    bookUri = book.identity(),
                    name = chapter.name,
                    sortIndex = index,
                    durationMs = 0L,
                    // A file on the card is its own location, which is why every row that
                    // existed before this column did could simply be given its own uri.
                    audioUri = chapter.uri.toString(),
                )
            }
        }
        // A folder that could not be read is not a folder that is empty: its books stay listed.
        // So do those of a folder that read only in part, a subfolder failing to list mid-scan.
        val unreadable = results.filterValues { it.shape == TreeShape.Unreadable || it.partial }.keys
        val kept = if (unreadable.isEmpty()) emptyList() else Folders.keptFrom(unreadable, dao.bookUrisFrom(SOURCE_LOCAL))
        dao.merge(
            books, chapters, at = System.currentTimeMillis(), sourceType = SOURCE_LOCAL, stillThere = kept,
            pruneChapters = results.values.none { it.partial },
        )
        return results.mapValues { it.value.shape }
    }

    /**
     * After a scan with [newTree] just chosen: which of the [unreadable] folders it replaces (see
     * [Folders.replaces]). The places and bookmarks of each one it replaces are written onto the
     * same books in [newTree]; giving the old folder up, which takes its books off, is the caller's.
     */
    suspend fun carryOver(newTree: String, unreadable: Collection<String>): List<String> {
        val listed = dao.bookUrisFrom(SOURCE_LOCAL)
        val fresh = Folders.keptFrom(listOf(newTree), listed)
        return unreadable.filter { old ->
            val stale = Folders.keptFrom(listOf(old), listed)
            val plan = PlacesFiles.carryPlan(context, stale, fresh)
            Folders.replaces(old, newTree, stale.size, plan.notFound).also { replaced ->
                if (replaced) dao.restorePlaces(plan.places, plan.bookmarks)
            }
        }
    }

    suspend fun rememberPosition(bookUri: String, chapterUri: String, positionMs: Long) {
        dao.rememberPosition(bookUri, chapterUri, positionMs, System.currentTimeMillis())
    }

    suspend fun chaptersOf(bookUri: String): List<ChapterEntity> = dao.chaptersOf(bookUri)

    fun bookmarks(bookUri: String): Flow<List<BookmarkEntity>> = dao.bookmarks(bookUri)

    suspend fun addBookmark(bookUri: String, chapterUri: String, positionMs: Long, automatic: Boolean, note: String = "") {
        dao.addBookmark(
            BookmarkEntity(
                bookUri = bookUri,
                chapterUri = chapterUri,
                positionMs = positionMs,
                createdAt = System.currentTimeMillis(),
                automatic = automatic,
                note = note,
            ),
        )
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    /** A blank name takes the name away, and the list shows the time again. */
    suspend fun renameBookmark(id: Long, label: String) = dao.renameBookmark(id, label.trim())

    /** A blank note takes the note away; the mark stays. */
    suspend fun noteBookmark(id: Long, note: String) = dao.noteBookmark(id, note.trim())

    suspend fun book(uri: String): BookEntity? = dao.book(uri)

    suspend fun bookOfChapter(chapterUri: String): BookEntity? = dao.bookOfChapter(chapterUri)

    /**
     * An opened file is offered back only while it can still be opened: one another app shared
     * is usually readable only until this app closes, and a book offered back that will not play
     * is worse than the one before it.
     */
    suspend fun lastRead(): BookEntity? {
        val last = dao.lastRead() ?: return null
        if (last.sourceType != SOURCE_OPENED) return last
        if (withContext(Dispatchers.IO) { OpenedBook.readable(context, last.uri.toUri()) }) return last
        return dao.lastReadNotFrom(SOURCE_OPENED)
    }

    suspend fun marksOf(bookUri: String): List<MarkEntity> = dao.marksOf(bookUri)

    /**
     * A book is identified by its first chapter's uri.
     *
     * The folder's own uri would be the obvious choice, but the scanner reaches books through
     * their contents and a folder that holds one loose file has no folder of its own. The first
     * chapter is always there.
     */
    private fun Book.identity(): String = chapters.first().uri.toString()

    private fun Book.toEntity() = BookEntity(
        uri = identity(),
        name = name,
        author = author,
        chapterCount = chapters.size,
        durationMs = 0L,
        genre = null,
        tagTitle = null,
        tagAuthor = null,
        currentChapterUri = null,
        positionMs = 0L,
        progressMs = 0L,
        lastPlayedAt = null,
        sourceType = SOURCE_LOCAL,
        kept = true,
        seenAt = 0L,
    )

    /** The database, for the server code, which writes the same rows through the same dao. */
    val library: LibraryDao get() = dao
}
