package com.wanderwildwood.mimidoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.mimidoku.R

/** A LibriVox book in the library, and whether it would play with the wifi off. */
data class LibriVoxRow(
    val id: String,
    val title: String,
    val author: String?,
    /** What it is taking up, once it is all on the phone; null while it streams. */
    val size: String?,
    val onPhone: Boolean,
    /** "Downloading — 3 of 12" while it is being fetched, otherwise null. */
    val keeping: String?,
    val failed: Boolean,
)

/**
 * The LibriVox books in the library, opened from Settings while LibriVox is on.
 *
 * Finding a book is done in Search, beside the reader's own books; this is where the ones found
 * are looked after. Each book plays from the internet until it is downloaded, and its row says
 * which: one on the phone gives its size and can be taken off again (it goes back to streaming,
 * with the place kept), one that streams can be downloaded. Either can be removed from the library.
 */
@Composable
fun LibriVoxScreen(
    books: List<LibriVoxRow>,
    onBack: () -> Unit,
    onOpen: (LibriVoxRow) -> Unit,
    onDownload: (LibriVoxRow) -> Unit,
    onTakeOff: (LibriVoxRow) -> Unit,
    onRemove: (LibriVoxRow) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(title = stringResource(R.string.librivox_title), onBack = onBack)
            PagedColumn(modifier = Modifier.weight(1f), showCutRow = true) {
                item {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp)) {
                        Said(stringResource(R.string.librivox_intro))
                        Spacer(modifier = Modifier.height(if (books.isEmpty()) 16.dp else 32.dp))
                        if (books.isEmpty()) {
                            Said(stringResource(R.string.librivox_none_yet))
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
                if (books.isNotEmpty()) {
                    item {
                        TextMMD(
                            text = stringResource(R.string.librivox_your_books),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.Black,
                            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
                        )
                    }
                    items(books, key = { it.id }) { book ->
                        LibriVoxLine(
                            book = book,
                            onOpen = { onOpen(book) },
                            onDownload = { onDownload(book) },
                            onTakeOff = { onTakeOff(book) },
                            onRemove = { onRemove(book) },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(28.dp)) }
                }
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Said(stringResource(R.string.librivox_credit))
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LibriVoxLine(
    book: LibriVoxRow,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onTakeOff: () -> Unit,
    onRemove: () -> Unit,
) {
    val state = when {
        book.keeping != null -> book.keeping
        book.onPhone -> listOfNotNull(stringResource(R.string.librivox_on_phone), book.size).joinToString(" · ")
        book.failed -> stringResource(R.string.library_download_failed_short)
        else -> stringResource(R.string.librivox_streams)
    }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = 8.dp)) {
            TextMMD(
                text = book.title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextMMD(
                text = listOfNotNull(book.author, state).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                color = Color.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when {
            // While it is coming down, the shelf's download line is where it is stopped.
            book.keeping != null -> Unit
            book.onPhone -> {
                RowIcon(Icons.Delete, stringResource(R.string.librivox_cd_take_off), onTakeOff)
                RowIcon(Icons.Close, stringResource(R.string.librivox_cd_remove), onRemove)
            }
            else -> {
                RowIcon(Icons.Download, stringResource(R.string.library_keep_action), onDownload)
                RowIcon(Icons.Close, stringResource(R.string.librivox_cd_remove), onRemove)
            }
        }
    }
}

@Composable
private fun RowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(modifier = Modifier.size(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = description, tint = Color.Black, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun Said(text: String) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        lineHeight = 22.sp,
        color = Color.Black,
    )
}
