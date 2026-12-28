package com.wanderwildwood.mimidoku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.mimidoku.R
import kotlinx.coroutines.flow.first

/** Far more than anyone says at one place, and far less than a row of the database can hold. */
const val NOTE_MAX = 20_000

/**
 * What the reader wants to say at a place in the book: typed, or spoken through the keyboard's own
 * microphone.
 *
 * For a new note the keyboard comes up by itself; one opened again is shown to be read, and a tap
 * on it brings the keyboard. Back, or a tap beside the box, keeps what was written: a spoken note
 * is not to be lost to a stray touch. Only Cancel throws it away.
 */
@Composable
fun NoteDialog(title: String, note: String, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(note, TextRange(note.length)))
    }
    val field = remember { FocusRequester() }
    var writing by remember { mutableStateOf(false) }
    EInkDialog(onDismiss = { if (text.text.trim() == note.trim()) onCancel() else onSave(text.text.trim()) }) {
        // In here, not above: the box is its own window, and until it is up there is no field to ask.
        val window = LocalWindowInfo.current
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) {
            if (note.isNotEmpty()) return@LaunchedEffect
            field.requestFocus()
            // A window that has not the focus yet is refused the keyboard without a word.
            snapshotFlow { window.isWindowFocused }.first { it }
            keyboard?.show()
        }
        DialogTitle(title)
        Spacer(modifier = Modifier.height(12.dp))
        TextFieldMMD(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(field)
                .onFocusChanged { writing = it.hasFocus }
                .testTag("note_text"),
            value = text,
            onValueChange = { if (it.text.length <= NOTE_MAX) text = it },
            placeholder = { TextMMD(text = stringResource(R.string.note_hint)) },
            singleLine = false,
            minLines = 3,
            // The box is laid out as if the keyboard were not there. Any taller than this while
            // writing, at large text, and Save is behind it; the field scrolls within instead.
            maxLines = if (writing) 4 else 10,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            DialogAction(stringResource(R.string.dialog_cancel), onCancel)
            Spacer(modifier = Modifier.width(31.dp))
            DialogAction(stringResource(R.string.bookmarks_save)) { onSave(text.text.trim()) }
        }
    }
}
