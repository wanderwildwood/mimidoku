package com.wanderwildwood.mimidoku.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import com.wanderwildwood.mimidoku.library.PlacesBackup

/** A book that is on the card, which until there was anywhere else to be was every book. */
const val SOURCE_LOCAL = "LOCAL"

/**
 * A book that is one file another app handed over - "Open with" from a file manager - rather
 * than one found in a granted folder. Kept so its place is remembered when it is opened again,
 * and kept off the shelves: the app may only be able to read it for as long as the app that
 * handed it over allows. See [com.wanderwildwood.mimidoku.library.OpenedBook].
 */
const val SOURCE_OPENED = "OPENED"

private const val BOOKS_WITH_AUDIO =
    "SELECT DISTINCT bookUri FROM chapters WHERE audioUri != '' AND bookUri IN " +
        "(SELECT uri FROM books WHERE sourceType NOT IN ('" + SOURCE_LOCAL + "', '" + SOURCE_OPENED + "'))"

/**
 * A book as the app remembers it.
 *
 * Keyed by the document uri of its folder, because that is the one thing about a book that does
 * not change when the reader renames it or a provider reorders a listing.
 */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val author: String?,
    val chapterCount: Int,
    /** Every chapter added up, or 0 while the durations are still being read. */
    val durationMs: Long,
    /** Whatever the file says, if it says anything. Not guessed at. */
    val genre: String?,
    /**
     * What the files call themselves, where they say. A folder is what the reader organised and a
     * tag is what the publisher wrote; the tag is usually the better name and the folder is the
     * one that is always there, so the tag wins and the folder catches it when it is missing.
     */
    val tagTitle: String?,
    val tagAuthor: String?,
    /** Which chapter was playing, by uri. Null until the book has been opened. */
    val currentChapterUri: String?,
    /** How far into that chapter, in milliseconds. */
    val positionMs: Long,
    /**
     * How far into the whole book, in milliseconds — the chapters already finished plus
     * [positionMs]. Stored rather than worked out on demand so that drawing a shelf does not run
     * an aggregate per row on the thread that draws it.
     */
    val progressMs: Long,
    /** Null until the book has been played, which is what "not started" means. */
    val lastPlayedAt: Long?,
    /**
     * Where this book comes from: [SOURCE_LOCAL] for the card, or a server's own marker.
     *
     * The library screens do not read this. A book from a server is a book, and it sorts and
     * opens beside the rest; this is here so that a rescan of the card does not delete books the
     * card was never going to have, which is the one place the difference is real.
     */
    @ColumnInfo(defaultValue = SOURCE_LOCAL)
    val sourceType: String = SOURCE_LOCAL,
    /**
     * Whether the audio is actually on this phone.
     *
     * Always true for a book on the card, which is what makes the default right for every row
     * that existed before there was anywhere else for a book to be. A book on a server is false
     * until it has been fetched, and a shelf says so rather than letting a reader tap a book and
     * find out by being refused.
     */
    @ColumnInfo(defaultValue = "1")
    val kept: Boolean = true,
    /**
     * Which scan last saw this book on the card. A scan stamps everything it found and then
     * deletes whatever is still carrying an older stamp, which is how books that have gone away
     * are noticed. Done this way rather than by listing what to keep, because that list is one
     * bound variable per book and SQLite stops accepting them somewhere under a thousand.
     */
    val seenAt: Long,
)

/**
 * One chapter.
 *
 * [uri] is what this chapter *is* and [audioUri] is where its audio actually sits, and they are
 * two different things even though a file on the card makes them look like one. A reading
 * position, a bookmark and the book's own [BookEntity.currentChapterUri] all point at [uri], so
 * it has to be a thing that never changes; where the audio is does change -- a book kept from a
 * server stops being a url and becomes a file, and a url carrying a token is not the same url a
 * week later. Keying on the location would strand every bookmark the first time either happened.
 */
@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val uri: String,
    val bookUri: String,
    val name: String,
    val sortIndex: Int,
    /** 0 until the file has been opened and asked. Reading it costs a seek, so it is done later. */
    val durationMs: Long,
    /**
     * Where the audio is, for whatever wants to play or read it. The same as [uri] for a file on
     * the card, which is why this could be defaulted into every row that already existed.
     */
    @ColumnInfo(defaultValue = "")
    val audioUri: String = "",
)

/**
 * A place in a book the reader marked, or that the app marked for them.
 *
 * [automatic] is the difference between "I want to come back to this" and "this is where you were
 * when the timer ran out", which are worth telling apart in a list.
 */
@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val chapterUri: String,
    val positionMs: Long,
    val createdAt: Long,
    val automatic: Boolean,
    /**
     * The reader's own name for the place, or empty for one never named. A list of bare times is
     * no help in a book of sixty-six parts, such as an audio Bible, where a mark is worth calling
     * "Psalm 23" (asked on the forum, 20 Dec 2026).
     */
    @ColumnInfo(defaultValue = "")
    val label: String = "",
    /** What the reader wrote or said at the place, as long as they like, or empty. */
    @ColumnInfo(defaultValue = "")
    val note: String = "",
)

/**
 * A chapter mark found inside a file.
 *
 * Separate from [ChapterEntity] because it is not a file: it is a place in one. A book delivered
 * as a single twelve-hour recording has one chapter and twenty of these.
 */
@Entity(tableName = "marks")
data class MarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val chapterUri: String,
    val title: String,
    val startMs: Long,
)

@Dao
interface LibraryDao {

    @Query(
        // NOCASE, or a folder someone named in lower case sorts after every other book on the
        // shelf instead of among them.
        "SELECT * FROM books ORDER BY " +
            "IFNULL(tagAuthor, author) IS NULL, " +
            "IFNULL(tagAuthor, author) COLLATE NOCASE, " +
            "IFNULL(tagTitle, name) COLLATE NOCASE",
    )
    fun books(): Flow<List<BookEntity>>

    @Query("SELECT * FROM chapters WHERE bookUri = :bookUri ORDER BY sortIndex")
    suspend fun chaptersOf(bookUri: String): List<ChapterEntity>

    @Query("SELECT * FROM books WHERE uri = :uri")
    suspend fun book(uri: String): BookEntity?

    @Query("SELECT * FROM books WHERE uri = (SELECT bookUri FROM chapters WHERE uri = :chapterUri)")
    suspend fun bookOfChapter(chapterUri: String): BookEntity?

    /**
     * The book to offer when the app is opened cold: whatever was being read last, of the books
     * that are on the phone. One removed since has nothing to play.
     */
    @Query("SELECT * FROM books WHERE lastPlayedAt IS NOT NULL AND kept = 1 ORDER BY lastPlayedAt DESC LIMIT 1")
    suspend fun lastRead(): BookEntity?

    /** The same, leaving out one source: an opened file that can no longer be read. */
    @Query("SELECT * FROM books WHERE lastPlayedAt IS NOT NULL AND kept = 1 AND sourceType != :sourceType ORDER BY lastPlayedAt DESC LIMIT 1")
    suspend fun lastReadNotFrom(sourceType: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    /**
     * Updates what a rescan can know, and deliberately not what it cannot: a book's position and
     * when it was last played belong to the reader, not to the disk, so a rescan must never
     * overwrite them.
     */
    @Query("UPDATE books SET name = :name, author = :author, chapterCount = :chapterCount WHERE uri = :uri")
    suspend fun refreshDetails(uri: String, name: String, author: String?, chapterCount: Int)

    /**
     * Only ever books on the card. A length is learnt by opening the file, and the only files
     * that can be opened are the ones that are here: a server's book is a url until it is kept,
     * and a ContentResolver asked to open one would fail once per chapter for ever. The server
     * gives its own lengths anyway -- though not always, and those thirteen files stay at zero
     * rather than dragging every sync back through this.
     */
    @Query(
        "SELECT * FROM chapters WHERE durationMs = 0 " +
            "AND bookUri IN (SELECT uri FROM books WHERE sourceType = '" + SOURCE_LOCAL + "') " +
            "ORDER BY bookUri, sortIndex LIMIT :limit",
    )
    suspend fun chaptersWithoutDuration(limit: Int): List<ChapterEntity>

    /**
     * Files marked unreadable are asked again, once each time the app starts: a memory card out
     * or a folder briefly unreachable is not a damaged file, and should not stay one for good.
     */
    @Query(
        "UPDATE chapters SET durationMs = 0 WHERE durationMs = -1 " +
            "AND bookUri IN (SELECT uri FROM books WHERE sourceType = '" + SOURCE_LOCAL + "')",
    )
    suspend fun retryUnreadableDurations()

    /**
     * Chapters are inserted with IGNORE so a rescan cannot throw away a duration that has already
     * been read, which means the things a rescan *can* know have to be written back explicitly.
     */
    @Query("UPDATE chapters SET name = :name, sortIndex = :sortIndex, bookUri = :bookUri WHERE uri = :uri")
    suspend fun refreshChapter(uri: String, bookUri: String, name: String, sortIndex: Int)

    @Query("UPDATE chapters SET durationMs = :durationMs WHERE uri = :uri")
    suspend fun setChapterDuration(uri: String, durationMs: Long)

    /**
     * Moves a chapter's audio without touching the chapter. This is what keeping a book from a
     * server comes down to: the row stays, its bookmarks stay, and what it points at is a file
     * on the phone instead of a url.
     */
    @Query("UPDATE chapters SET audioUri = :audioUri WHERE uri = :uri")
    suspend fun setChapterAudio(uri: String, audioUri: String)

    @Query("UPDATE books SET kept = :kept WHERE uri = :uri")
    suspend fun setKept(uri: String, kept: Boolean)

    /** Everything from one source, for a reader who has given a server back. */
    @Query("DELETE FROM books WHERE sourceType = :sourceType")
    suspend fun deleteBooksOfSource(sourceType: String)

    @Transaction
    suspend fun forgetSource(sourceType: String) {
        deleteBooksOfSource(sourceType)
        deleteOrphanedChapters()
        deleteOrphanedBookmarks()
        deleteOrphanedMarks()
    }

    @Query("DELETE FROM books WHERE uri = :uri")
    suspend fun deleteBook(uri: String)

    /** One book out of the library, with its chapters, bookmarks and marks. */
    @Transaction
    suspend fun forgetBook(uri: String) {
        deleteBook(uri)
        deleteOrphanedChapters()
        deleteOrphanedBookmarks()
        deleteOrphanedMarks()
    }

    /**
     * The books of one source whose every chapter is a file on the phone, as that changes. For
     * LibriVox, whose books play from the internet until they are kept: kept there means playable,
     * so this is the only way to tell which ones would still play with the wifi off.
     */
    @Query(
        "SELECT uri FROM books WHERE sourceType = :sourceType AND NOT EXISTS " +
            "(SELECT 1 FROM chapters WHERE chapters.bookUri = books.uri AND chapters.audioUri NOT LIKE 'file:%')",
    )
    fun booksAllOnPhoneNow(sourceType: String): Flow<List<String>>

    /**
     * A book's length is its chapters', and is stored rather than summed on every read: the
     * library screen would otherwise run one aggregate per row on the thread that draws it.
     */
    @Query("UPDATE books SET genre = :genre WHERE uri = :bookUri AND genre IS NULL")
    suspend fun setGenre(bookUri: String, genre: String?)

    @Query("UPDATE books SET tagTitle = :title WHERE uri = :bookUri AND tagTitle IS NULL")
    suspend fun setTagTitle(bookUri: String, title: String?)

    @Query("UPDATE books SET tagAuthor = :author WHERE uri = :bookUri AND tagAuthor IS NULL")
    suspend fun setTagAuthor(bookUri: String, author: String?)

    @Query("UPDATE books SET durationMs = (SELECT IFNULL(SUM(durationMs), 0) FROM chapters WHERE bookUri = :bookUri) WHERE uri = :bookUri")
    suspend fun refreshBookDuration(bookUri: String)

    /**
     * Every book's length, against the chapters it has now.
     *
     * A length is normally written once, when the last of a book's files has been measured. But a
     * scan can move a file from one book to another -- a folder the reader has just said holds
     * books rather than one book hands eight chapters to eight books -- and none of those files is
     * measured again, so nothing would ever correct the length left behind. Chapters that could
     * not be read carry -1 and are left out rather than subtracted.
     */
    @Query(
        "UPDATE books SET durationMs = IFNULL(" +
            "(SELECT SUM(durationMs) FROM chapters WHERE chapters.bookUri = books.uri AND durationMs > 0), 0)",
    )
    suspend fun refreshEveryDuration()

    @Query(
        """
        UPDATE books SET
            currentChapterUri = :chapterUri,
            positionMs = :positionMs,
            lastPlayedAt = :at,
            progressMs = :positionMs + IFNULL((
                SELECT SUM(durationMs) FROM chapters
                WHERE bookUri = :uri AND durationMs > 0 AND sortIndex < (
                    SELECT sortIndex FROM chapters WHERE uri = :chapterUri
                )
            ), 0)
        WHERE uri = :uri
        """,
    )
    suspend fun rememberPosition(uri: String, chapterUri: String, positionMs: Long, at: Long)

    @Query("UPDATE books SET seenAt = :at WHERE uri = :uri")
    suspend fun markSeen(uri: String, at: Long)

    /**
     * Scoped to one source, and that scope is the whole reason [BookEntity.sourceType] exists.
     * A scan of the card knows nothing about a server's books, so without this the first rescan
     * after a sync would decide every book from the server had gone away and delete the lot --
     * and a sync would do the same to the card in return.
     */
    @Query("DELETE FROM books WHERE seenAt < :at AND sourceType = :sourceType")
    suspend fun deleteBooksUnseenSince(at: Long, sourceType: String)

    @Query("SELECT uri FROM books WHERE sourceType = :sourceType")
    suspend fun bookUrisFrom(sourceType: String): List<String>

    @Query("DELETE FROM chapters WHERE bookUri NOT IN (SELECT uri FROM books)")
    suspend fun deleteOrphanedChapters()

    @Query("DELETE FROM chapters WHERE bookUri = :bookUri AND uri NOT IN (:keep)")
    suspend fun deleteChaptersNotIn(bookUri: String, keep: List<String>)

    /** The same, for a server book: a chapter whose audio is on the phone stays, listed or not. */
    @Query("DELETE FROM chapters WHERE bookUri = :bookUri AND audioUri = '' AND uri NOT IN (:keep)")
    suspend fun deleteUndownloadedChaptersNotIn(bookUri: String, keep: List<String>)

    /**
     * A server book marked as on the phone that now has a chapter whose audio is not: a file the
     * server gained (or gave a new id). Marked as not on the phone, so the shelf offers Download,
     * which fetches only what is missing, rather than the player stopping at that chapter.
     */
    @Query("UPDATE books SET kept = 0 WHERE kept = 1 AND sourceType = :sourceType AND uri IN (SELECT bookUri FROM chapters WHERE audioUri = '')")
    suspend fun unkeepPartlyDownloaded(sourceType: String)

    /**
     * Every server book with audio of its own on the phone, whether or not it is all there, as it
     * changes: one waiting to fetch a file the server gained still holds the files it had, and
     * those must stay listed and removable rather than be left behind where nothing can reach them.
     */
    @Query(BOOKS_WITH_AUDIO)
    fun serverBooksWithAudioNow(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int

    @Query("SELECT * FROM marks WHERE bookUri = :bookUri ORDER BY startMs")
    suspend fun marksOf(bookUri: String): List<MarkEntity>

    @Query("SELECT chapterCount FROM books WHERE uri = :bookUri")
    suspend fun chapterCountOf(bookUri: String): Int?

    @Query("SELECT COUNT(*) FROM marks WHERE bookUri = :bookUri")
    suspend fun markCount(bookUri: String): Int

    /**
     * The one file of every book that is one file and has no marks against it.
     *
     * Marks are read when a file's length is, which happens once and never again — so a book
     * already in the library when the app learnt to read a new kind of chapter list would keep
     * its empty list for ever. This is how those books are found and asked a second time.
     */
    @Query(
        "SELECT * FROM chapters WHERE bookUri IN " +
            "(SELECT uri FROM books WHERE chapterCount = 1 AND sourceType = '" + SOURCE_LOCAL + "') " +
            "AND bookUri NOT IN (SELECT bookUri FROM marks)",
    )
    suspend fun singleChaptersWithoutMarks(): List<ChapterEntity>

    @Insert
    suspend fun addMarks(marks: List<MarkEntity>)

    @Query("DELETE FROM marks WHERE bookUri NOT IN (SELECT uri FROM books)")
    suspend fun deleteOrphanedMarks()

    @Query("SELECT * FROM bookmarks WHERE bookUri = :bookUri ORDER BY createdAt DESC")
    fun bookmarks(bookUri: String): Flow<List<BookmarkEntity>>

    @Insert
    suspend fun addBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("UPDATE bookmarks SET label = :label WHERE id = :id")
    suspend fun renameBookmark(id: Long, label: String)

    @Query("UPDATE bookmarks SET note = :note WHERE id = :id")
    suspend fun noteBookmark(id: Long, note: String)

    @Query("DELETE FROM bookmarks WHERE bookUri NOT IN (SELECT uri FROM books)")
    suspend fun deleteOrphanedBookmarks()

    /** Everything a places backup is written from. */
    @Query("SELECT * FROM books")
    suspend fun allBooks(): List<BookEntity>

    @Query("SELECT * FROM chapters ORDER BY bookUri, sortIndex")
    suspend fun allChapters(): List<ChapterEntity>

    @Query("SELECT * FROM bookmarks")
    suspend fun allBookmarks(): List<BookmarkEntity>

    @Query("DELETE FROM bookmarks WHERE bookUri = :bookUri")
    suspend fun deleteBookmarksOf(bookUri: String)

    @Query("SELECT * FROM bookmarks WHERE bookUri = :bookUri")
    suspend fun bookmarksOf(bookUri: String): List<BookmarkEntity>

    @Query("UPDATE marks SET bookUri = :to, chapterUri = :toChapter WHERE bookUri = :from AND chapterUri = :fromChapter")
    suspend fun moveMarks(from: String, fromChapter: String, to: String, toChapter: String)

    @Insert
    suspend fun addBookmarks(bookmarks: List<BookmarkEntity>)

    /**
     * A restore, all or nothing: each place in the file replaces the book's, and each book the
     * file has bookmarks for has its bookmarks replaced by the file's. Books the file does not
     * name are left as they are.
     */
    @Transaction
    suspend fun restorePlaces(places: List<PlacesBackup.Place>, bookmarks: Map<String, List<PlacesBackup.Mark>>) {
        places.forEach { rememberPosition(it.bookUri, it.chapterUri, it.positionMs, it.lastPlayedAt) }
        bookmarks.forEach { (bookUri, marks) ->
            deleteBookmarksOf(bookUri)
            addBookmarks(marks.map { BookmarkEntity(bookUri = bookUri, chapterUri = it.chapterUri, positionMs = it.positionMs, createdAt = it.createdAt, automatic = it.automatic, label = it.label, note = it.note) })
        }
    }

    /**
     * Folds a scan into what is already known.
     *
     * New books are inserted, known ones have their details refreshed, and books that are no
     * longer on the card are dropped. A book that is still there keeps where the reader was in it,
     * which is the whole point of remembering.
     *
     * [sourceType] says which shelf is being folded in, and nothing outside it is touched.
     */
    @Transaction
    suspend fun merge(
        books: List<BookEntity>,
        chapters: List<ChapterEntity>,
        at: Long,
        sourceType: String,
        /**
         * Books known to still exist although this pass could not read them -- a server book
         * whose details did not come back this time. Stamped as seen, so they are kept exactly
         * as they are rather than deleted with everything that belonged to them.
         */
        stillThere: Collection<String> = emptyList(),
        /**
         * Whether a chapter of a book in [books] that is missing from [chapters] is gone. True
         * only for a complete read of the card: a server book's chapters hold its downloads, and
         * a scan that could not list every folder has not seen every file.
         */
        pruneChapters: Boolean = false,
        /**
         * The server's version of [pruneChapters]: a chapter of a book in [books] that is missing
         * from [chapters] goes only if none of its audio is on the phone. A server lists each
         * book's files whole, so a file it no longer lists is gone from it, and a row left for it
         * would make the book impossible to download; a downloaded file is never lost by a sync.
         */
        pruneUndownloaded: Boolean = false,
    ) {
        // Books new to this pass that hold files of a book this pass no longer finds: its first
        // file renamed, or a file sorting in ahead of it. Read before the files change hands.
        val knownBefore = bookUrisFrom(sourceType).toSet()
        val going = knownBefore - books.mapTo(HashSet()) { it.uri } - stillThere.toSet()
        val fresh = books.mapTo(HashSet()) { it.uri } - knownBefore
        val carries = if (going.isEmpty() || fresh.isEmpty()) emptyList() else {
            val newChapters = chapters.filter { it.bookUri in fresh }.groupBy({ it.bookUri }, { it.uri })
            val ownerBefore = newChapters.values.flatten()
                .mapNotNull { uri -> bookOfChapter(uri)?.let { uri to it.uri } }.toMap()
            Renamed.pairs(newChapters, ownerBefore, going).mapNotNull { (newBook, oldBook) ->
                val was = book(oldBook) ?: return@mapNotNull null
                Carry(newBook, was, chaptersOf(oldBook).map { it.uri }, bookmarksOf(oldBook), newChapters.getValue(newBook))
            }
        }
        insertBooks(books)
        books.forEach {
            refreshDetails(it.uri, it.name, it.author, it.chapterCount)
            markSeen(it.uri, at)
        }
        stillThere.forEach { markSeen(it, at) }
        insertChapters(chapters)
        chapters.forEach { refreshChapter(it.uri, it.bookUri, it.name, it.sortIndex) }
        // A file gone from a book's folder goes from its chapters too, or the player would stop
        // at it. (SQLite takes at most 999 values in one list; a longer book keeps its rows.)
        if (pruneChapters || pruneUndownloaded) {
            val seen = chapters.groupBy({ it.bookUri }, { it.uri })
            books.forEach { book ->
                val keep = seen[book.uri].orEmpty()
                if (keep.isNotEmpty() && keep.size < 900) {
                    if (pruneChapters) deleteChaptersNotIn(book.uri, keep)
                    else deleteUndownloadedChaptersNotIn(book.uri, keep)
                }
            }
        }
        // A downloaded server book the server gave another file is no longer whole on the phone.
        if (pruneUndownloaded) unkeepPartlyDownloaded(sourceType)
        for (carry in carries) {
            val map = Renamed.chapterMap(carry.oldChapters, carry.newChapters)
            val was = carry.was
            val chapter = was.currentChapterUri?.let { map[it] }
            if (was.lastPlayedAt != null && chapter != null) {
                rememberPosition(carry.newBook, chapter, was.positionMs, was.lastPlayedAt)
            }
            val moved = carry.bookmarks.mapNotNull { b ->
                map[b.chapterUri]?.let { b.copy(id = 0, bookUri = carry.newBook, chapterUri = it) }
            }
            if (moved.isNotEmpty()) addBookmarks(moved)
            for ((from, to) in map) moveMarks(was.uri, from, carry.newBook, to)
        }
        // Everything this scan did not stamp is no longer on the card, and everything that
        // belonged to it goes with it.
        deleteBooksUnseenSince(at, sourceType)
        deleteOrphanedChapters()
        deleteOrphanedBookmarks()
        deleteOrphanedMarks()
        refreshEveryDuration()
    }
}

@Database(
    entities = [BookEntity::class, ChapterEntity::class, BookmarkEntity::class, MarkEntity::class],
    version = 11,
    exportSchema = false,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun dao(): LibraryDao

    companion object {
        @Volatile private var instance: LibraryDatabase? = null

        /**
         * Splits where a chapter's audio is from what the chapter is, and says where a book came
         * from.
         *
         * Written out rather than left to the destructive fallback below, which is the whole
         * point of it: this app has been published since v1.0 and the fallback would take every
         * reader's place in every book with it. Both columns are filled in for what is already
         * there -- every existing row is a file on the card, so its audio is exactly its uri.
         */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN sourceType TEXT NOT NULL DEFAULT '$SOURCE_LOCAL'")
                db.execSQL("ALTER TABLE books ADD COLUMN kept INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE chapters ADD COLUMN audioUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE chapters SET audioUri = uri")
            }
        }

        /** Gives a bookmark a name of its own. Every bookmark already there starts unnamed. */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN label TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Gives a bookmark room for a note. Every bookmark already there starts without one. */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): LibraryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LibraryDatabase::class.java,
                    "library.db",
                )
                    .addMigrations(MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    // Still here, and only reachable from a version older than 8. A reader
                    // upgrading from the version before this one takes the migration above and
                    // keeps everything; nobody is left without a path.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}

/** A gone book's place, bookmarks and marks, to go over to the new book that carries it on. */
class Carry(
    val newBook: String,
    val was: BookEntity,
    val oldChapters: List<String>,
    val bookmarks: List<BookmarkEntity>,
    val newChapters: List<String>,
)
