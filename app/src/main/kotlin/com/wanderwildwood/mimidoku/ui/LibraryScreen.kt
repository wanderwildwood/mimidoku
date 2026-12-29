package com.wanderwildwood.mimidoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.wanderwildwood.mimidoku.R
import androidx.compose.ui.unit.dp

/** One row in the library: a shelf holding books, or a book itself. */
data class LibraryRow(
    val title: String,
    val id: String,
    /** Whether some of the shelf is on the phone to take off: an author with books on it, not a genre or a status. */
    val removable: Boolean = false,
)

/**
 * The library.
 *
 * Text and a folder, at a size that can be read at arm's length on a small panel, and nothing that
 * moves. What is on the shelf is named; how many, how long and what it looks like are not asked
 * for and not shown.
 */
@Composable
fun LibraryScreen(
    rows: List<LibraryRow>,
    status: String?,
    nowPlaying: NowPlaying?,
    onRowClick: (LibraryRow) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNowPlayingClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onRecentClick: (() -> Unit)? = null,
    // With no books at all: where they come from. Null leaves that button out.
    onChooseFolder: (() -> Unit)? = null,
    onConnectServer: (() -> Unit)? = null,
    onConnectNextcloud: (() -> Unit)? = null,
    // Held by the caller, so the list is where it was left when a shelf is closed again.
    listState: LazyListState = rememberLazyListState(),
    // Only with a server: a swipe down on the first page reads its catalogue again. A library
    // that lives on the card alone has nothing to ask, and the swipe does nothing there.
    onPullAtTop: (() -> Unit)? = null,
) {
    // The list holds on to the row at its top when rows are added, so the Recent row, added above
    // the first shelf after the first playback, landed out of sight. A list at its start stays at
    // its start; one the reader has scrolled is left where it is.
    val hasRecent = onRecentClick != null
    remember(listState, hasRecent) {
        val atStart = hasRecent && Snapshot.withoutReadObservation {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
        if (atStart) listState.requestScrollToItem(0)
        atStart
    }
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        ScreenTopBar(
            title = stringResource(R.string.library_title),
            // Search sits with Settings at the far end, the way the Kompakt's own apps keep
            // their actions, rather than hanging off the title.
            trailing = {
                BarButton(Icons.Search, stringResource(R.string.library_cd_search), onSearchClick)
                BarButton(Icons.Settings, stringResource(R.string.library_cd_settings), onSettingsClick)
            },
        )

        if (status != null) {
            TextMMD(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Black,
                modifier = Modifier.padding(start = 16.dp, bottom = 22.dp),
            )
        }

        if (rows.isEmpty() && status == null) {
            EmptyHelp(
                message = stringResource(R.string.library_empty),
                actions = emptyLibraryActions(
                    canChooseFolder = onChooseFolder != null,
                    canConnectServer = onConnectServer != null,
                    canConnectNextcloud = onConnectNextcloud != null,
                ).map {
                    when (it) {
                        EmptyAction.FOLDER -> stringResource(R.string.library_empty_folder) to onChooseFolder!!
                        EmptyAction.SERVER -> stringResource(R.string.library_empty_server) to onConnectServer!!
                        EmptyAction.NEXTCLOUD -> stringResource(R.string.library_empty_nextcloud) to onConnectNextcloud!!
                    }
                },
                modifier = Modifier.weight(1f),
            )
        } else PagedColumn(state = listState, onPullAtTop = onPullAtTop, modifier = Modifier.weight(1f).fillMaxWidth(), showCutRow = true) {
            // The books lately read, above the shelves, once there are any: the way back to a
            // book is usually the book that was being read, and that should not mean
            // remembering whose shelf it sits on.
            if (onRecentClick != null) {
                item(key = RECENT) {
                    Column {
                        ShelfRow(
                            row = LibraryRow(title = stringResource(R.string.library_recent), id = RECENT),
                            icon = Icons.Recent,
                            onClick = onRecentClick,
                        )
                        DottedRule()
                    }
                }
            }
            items(rows, key = { it.id }) { row ->
                Column {
                    ShelfRow(
                        row = row,
                        onClick = { onRowClick(row) },
                    )
                    DottedRule()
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

@Composable
private fun ShelfRow(
    row: LibraryRow,
    icon: ImageVector = Icons.Folder,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 63.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 63.dp)
                .clickable(onClick = onClick)
                .padding(start = 32.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.width(18.dp))
            TextMMD(
                text = row.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The Recent row's key, kept clear of every shelf name: no author is called this. */
private const val RECENT = "\u0000recent"

/** The ways into an empty library, in the order they are offered. */
enum class EmptyAction { FOLDER, SERVER, NEXTCLOUD }

/**
 * What an empty library offers: a folder on the phone first, then an Audiobookshelf server and a
 * Nextcloud folder side by side, each only while it is not set up yet.
 */
fun emptyLibraryActions(canChooseFolder: Boolean, canConnectServer: Boolean, canConnectNextcloud: Boolean): List<EmptyAction> =
    listOfNotNull(
        EmptyAction.FOLDER.takeIf { canChooseFolder },
        EmptyAction.SERVER.takeIf { canConnectServer },
        EmptyAction.NEXTCLOUD.takeIf { canConnectNextcloud },
    )
