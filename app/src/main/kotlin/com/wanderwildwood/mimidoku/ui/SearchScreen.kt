package com.wanderwildwood.mimidoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.res.stringResource
import com.wanderwildwood.mimidoku.R
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.top_app_bar.TopAppBarMMD

/**
 * Search.
 *
 * Everything is listed before anything is typed, because on a library of a few hundred books
 * scrolling is often faster than spelling, and a screen that starts empty makes the reader prove
 * they know what they are looking for before it will help.
 *
 * Opened from the library, the field takes focus and the keyboard comes up at once, so the first
 * letter typed lands in the field rather than nowhere. Coming back from a shelf or a book does not
 * raise it again ([focusOnArrival] is false then): the reader was scrolling, not spelling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    shelves: List<LibraryRow>,
    found: List<BookRow>,
    nowPlaying: NowPlaying?,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onShelfClick: (LibraryRow) -> Unit,
    onBookClick: (BookRow) -> Unit,
    onNowPlayingClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    // Held by the caller, so both lists are where they were left when a book is closed again.
    shelfListState: LazyListState = rememberLazyListState(),
    foundListState: LazyListState = rememberLazyListState(),
    // True only on a fresh visit from the library; [onArrivalFocused] tells the caller it was used.
    focusOnArrival: Boolean = false,
    onArrivalFocused: () -> Unit = {},
    // Null while LibriVox is off, which leaves this screen exactly as it was.
    libriVox: LibriVoxSearch? = null,
    onLibriVoxClick: (BookRow) -> Unit = {},
) {
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    if (focusOnArrival) {
        LaunchedEffect(Unit) {
            fieldFocus.requestFocus()
            keyboard?.show()
            onArrivalFocused()
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // The field sits where a title would, in the same bar every other screen has.
        TopAppBarMMD(
            title = {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    // Taken from the theme rather than naming a face here, so this field cannot
                    //  drift away from every other piece of text in the app.
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.Black),
                    cursorBrush = SolidColor(Color.Black),
                    modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus),
                    decorationBox = { field ->
                        // Said in words while the field is empty; black and italic, never grey.
                        if (query.isEmpty()) {
                            TextMMD(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                fontStyle = FontStyle.Italic,
                                color = Color.Black,
                            )
                        }
                        field()
                    },
                )
            },
            navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), onBack) },
        )

        // Nothing typed yet: the shelves, so that the list is worth scrolling rather than worth
        // ignoring. Once there is a query it is books that were asked for, and a book takes the
        // same card here as it does on its shelf.
        if (query.isBlank()) {
            // No room left above the first shelf: it sat a bar's height below the line for no
            // reason anyone could name, and read as something missing.
            PagedColumn(
                modifier = Modifier.weight(1f),
                state = shelfListState,
                showCutRow = true,
            ) {
                items(shelves, key = { it.id }) { shelf ->
                    Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { onShelfClick(shelf) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextMMD(
                            text = shelf.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DottedRule()
                    }
                }
            }
        } else {
            if (found.isEmpty() && libriVox == null) {
                TextMMD(
                    text = stringResource(R.string.search_none, query.trim()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Black,
                    modifier = Modifier.weight(1f).padding(start = 16.dp, end = 16.dp, top = 24.dp),
                )
            } else {
                PagedColumn(modifier = Modifier.weight(1f), state = foundListState, showCutRow = true) {
                    if (found.isEmpty()) {
                        item(key = "none") {
                            TextMMD(
                                text = stringResource(R.string.search_none, query.trim()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Black,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                            )
                        }
                    }
                    items(found, key = { it.id }) { book ->
                        Column {
                            BookLine(book = book, showAuthor = true, onClick = { onBookClick(book) })
                            DottedRule()
                        }
                    }
                    // Below the reader's own books, under its own heading: these are not in the
                    // library until one is tapped, and the heading is what says so.
                    if (libriVox != null) {
                        item(key = "librivox") {
                            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)) {
                                TextMMD(
                                    text = stringResource(R.string.search_from_librivox),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.Black,
                                )
                                libriVox.status?.let {
                                    TextMMD(
                                        text = it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.Black,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                            }
                        }
                        items(libriVox.hits, key = { "lv-" + it.id }) { book ->
                            Column {
                                BookLine(book = book, showAuthor = true, onClick = { onLibriVoxClick(book) })
                                DottedRule()
                            }
                        }
                    }
                }
            }
        }

        if (nowPlaying != null) {
            NowPlayingBar(
                nowPlaying = nowPlaying,
                onClick = onNowPlayingClick,
                onPlayPauseClick = onPlayPauseClick,
            )
        }
    }
}

/** What LibriVox found for the query: a line to say where it has got to, and the books. */
data class LibriVoxSearch(val status: String?, val hits: List<BookRow>)
