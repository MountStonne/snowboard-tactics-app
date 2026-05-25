package com.snowboardtactics.app.ui.components

import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Multi-line text field with REAL-TIME save (no debounce).
 *
 * Every keystroke fires [onCommit], which the Repository writes to Room on its
 * own long-lived scope — so writes are durable even if the user navigates away
 * mid-edit.
 *
 * Tricky part: [initialNote] starts as "" on first composition (StateFlow's initial
 * value is null) and later becomes the real note when Room emits. We need the field
 * to show the real value WITHOUT clobbering anything the user has already typed.
 * The [lastSeen] tracker lets us tell "user hasn't diverged from the source" from
 * "user is mid-edit".
 */
@Composable
fun NotesField(
    tacticId: String,
    initialNote: String,
    placeholder: String,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by rememberSaveable(tacticId) { mutableStateOf(initialNote) }
    var lastSeen by rememberSaveable(tacticId) { mutableStateOf(initialNote) }

    LaunchedEffect(initialNote) {
        // If our local text equals the last value we saw flow in from Room, the user
        // hasn't typed anything since then — safe to adopt the new external value.
        // If text has diverged (user is mid-edit), keep their text.
        if (text == lastSeen) {
            text = initialNote
        }
        lastSeen = initialNote
    }

    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onCommit(it)
        },
        placeholder = { Text(placeholder) },
        minLines = 4,
        modifier = modifier,
    )
}
