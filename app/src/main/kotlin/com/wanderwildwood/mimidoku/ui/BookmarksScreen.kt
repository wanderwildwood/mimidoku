package com.wanderwildwood.mimidoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.wanderwildwood.mimidoku.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One marked place, as the list needs it. */
data class BookmarkRow(
    val id: Long,
    /** When it was made, in words: "3 minutes ago, 11:01 PM". */
    val when_: String,
    /** Where it points, as a clock. */
    val position: String,
    val automatic: Boolean,
    /** The reader's name for it, or empty. A named mark shows its name where the time was. */
    val label: String = "",
    /** What the reader wrote there, or empty. */
    val note: String = "",
)

/**
 * The places marked in one book.
 *
 * Newest first, because the reason to open this list is almost always the thing just marked or
 * the place playback stopped, and both of those are the most recent.
 */
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkRow>,
    onClose: () -> Unit,
    onGoTo: (BookmarkRow) -> Unit,
    onDelete: (BookmarkRow) -> Unit,
    onRename: (BookmarkRow, String) -> Unit,
    onNote: (BookmarkRow) -> Unit,
    /** Saves the marks and notes as a Markdown file; null when there are none worth a file. */
    onSaveNotes: (() -> Unit)?,
    onAdd: () -> Unit,
) {
    var open by remember { mutableStateOf<Long?>(null) }
    bookmarks.firstOrNull { it.id == open }?.let { bookmark ->
        BookmarkDialog(
            bookmark = bookmark,
            onRename = { onRename(bookmark, it) },
            onNote = { open = null; onNote(bookmark) },
            onDelete = { onDelete(bookmark) },
            onDismiss = { open = null },
        )
    }
    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(title = stringResource(R.string.bookmarks_title), onClose = onClose)
            if (bookmarks.isEmpty()) {
                EmptyHelp(
                    message = stringResource(R.string.bookmarks_empty),
                    actions = listOf(stringResource(R.string.bookmarks_empty_add) to onAdd),
                )
            } else PagedColumn(contentPadding = PaddingValues(top = 15.dp, bottom = 96.dp), showCutRow = true, barClearBelow = 72.dp) {
                if (onSaveNotes != null) {
                    item(key = "save_notes") {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable(onClick = onSaveNotes)
                                    .padding(start = 16.dp, end = 27.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextMMD(
                                    text = stringResource(R.string.notes_save),
                                    style = MaterialTheme.typography.bodyLarge,
                                    lineHeight = 24.sp,
                                    color = Color.Black,
                                )
                            }
                            DottedRule()
                        }
                    }
                }
                items(bookmarks, key = { it.id }) { bookmark ->
                    Column {
                        BookmarkLine(
                            bookmark = bookmark,
                            onClick = { onGoTo(bookmark) },
                            onMore = { open = bookmark.id },
                        )
                        DottedRule()
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // 19 dp up: the height of Messaging's pencil, which rests on a 3 dp rule.
                .padding(end = 16.dp, bottom = 19.dp)
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Plus,
                contentDescription = stringResource(R.string.bookmarks_cd_add),
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun BookmarkLine(bookmark: BookmarkRow, onClick: () -> Unit, onMore: () -> Unit) {
    val named = bookmark.label.isNotEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 27.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextMMD(
                    text = if (named) bookmark.label else bookmark.when_,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 24.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // A mark the app made rather than the reader says so with the clock it was made by.
                if (bookmark.automatic) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Timelapse,
                        contentDescription = stringResource(R.string.bookmarks_cd_automatic),
                        tint = Color.Black,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            // A named mark keeps its time beneath, beside where it points: the name says what is
            // there, the time says which night it was.
            TextMMD(
                text = if (named) stringResource(R.string.bookmarks_named_line, bookmark.position, bookmark.when_) else bookmark.position,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Enough of the note to know it by; the three dots open the whole of it.
            if (bookmark.note.isNotEmpty()) {
                TextMMD(
                    text = bookmark.note,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    color = Color.Black,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        Box(
            modifier = Modifier.size(48.dp).clickable(onClick = onMore),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.More,
                contentDescription = stringResource(R.string.bookmarks_cd_more),
                tint = Color.Black,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
