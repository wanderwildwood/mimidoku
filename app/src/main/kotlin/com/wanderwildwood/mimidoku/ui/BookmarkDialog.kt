package com.wanderwildwood.mimidoku.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.mimidoku.R

/** The longest name a bookmark is given; past this it is a note, not a name. */
const val BOOKMARK_NAME_MAX = 60

/**
 * What the three dots on a bookmark open: its name, its note, and taking it away.
 *
 * The name is typed here rather than in the row, because the keyboard takes half the panel and a
 * row being typed in would be under it. Removing still asks in its own face, as it did in the row.
 * The keyboard is not brought up by itself: a reader who came to remove the mark should not have
 * half the screen taken for a name they did not want to change.
 */
@Composable
fun BookmarkDialog(
    bookmark: BookmarkRow,
    onRename: (String) -> Unit,
    onNote: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(bookmark.id) { mutableStateOf(bookmark.label) }
    val field = remember { FocusRequester() }
    val save = {
        onRename(name.trim())
        onDismiss()
    }
    EInkDialog(onDismiss = onDismiss) {
        // A dialog is its own window: its armed row needs a scope of its own.
        ArmedScope(Modifier.fillMaxWidth()) {
            Column {
                DialogTitle(bookmark.label.ifEmpty { bookmark.when_ })
                TextMMD(
                    text = bookmark.position,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    color = Color.Black,
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextFieldMMD(
                    modifier = Modifier.fillMaxWidth().focusRequester(field).testTag("bookmark_name"),
                    value = name,
                    onValueChange = { name = it.replace('\n', ' ').take(BOOKMARK_NAME_MAX) },
                    label = { TextMMD(text = stringResource(R.string.bookmarks_name)) },
                    placeholder = { TextMMD(text = stringResource(R.string.bookmarks_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                )
                Spacer(modifier = Modifier.height(8.dp))
                // The note has a box of its own. A name typed before going there is kept.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { if (name.trim() != bookmark.label) onRename(name.trim()); onNote() }
                        .testTag("bookmark_note"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextMMD(
                        text = stringResource(if (bookmark.note.isEmpty()) R.string.note_write else R.string.note_change),
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 24.sp,
                        color = Color.Black,
                    )
                }
                RemoveRow(onDelete = { onDelete(); onDismiss() })
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    DialogAction(stringResource(R.string.dialog_cancel), onDismiss)
                    Spacer(modifier = Modifier.width(31.dp))
                    DialogAction(stringResource(R.string.bookmarks_save), save)
                }
            }
        }
    }
}

@Composable
private fun RemoveRow(onDelete: () -> Unit) {
    var armed by rememberArmedFlag()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { if (armed) onDelete() else armed = true }
            .testTag("bookmark_remove"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextMMD(
            text = stringResource(if (armed) R.string.bookmarks_remove_confirm else R.string.bookmarks_cd_remove),
            style = MaterialTheme.typography.bodyLarge,
            lineHeight = 24.sp,
            color = Color.Black,
        )
    }
}
