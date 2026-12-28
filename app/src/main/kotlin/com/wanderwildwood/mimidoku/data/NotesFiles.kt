package com.wanderwildwood.mimidoku.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.wanderwildwood.mimidoku.library.NotesMarkdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Writes one book's marks and notes to a file the reader picked: the Android half of [NotesMarkdown]. */
object NotesFiles {

    /** False, with the empty file taken away again, when it could not be written. */
    suspend fun save(context: Context, uri: Uri, book: BookEntity, chapters: List<NotesMarkdown.Chapter>): Boolean =
        withContext(Dispatchers.IO) {
            val ok = runCatching {
                val marks = LibraryDatabase.get(context).dao().bookmarksOf(book.uri).map {
                    NotesMarkdown.Mark(it.chapterUri, it.positionMs, it.automatic, it.label, it.note)
                }
                val text = NotesMarkdown.write(PlacesFiles.titleOf(book), PlacesFiles.authorOf(book), chapters, marks)
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) } ?: error("no stream")
            }.isSuccess
            if (!ok) runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
            ok
        }
}
