package com.snowboardtactics.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings

@Composable
fun DifficultyDialog(
    current: Int?,
    onPick: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiStrings.ratingDialogTitle.get(language)) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items((1..10).toList()) { value ->
                    FilterChip(
                        selected = current == value,
                        onClick = { onPick(value); onDismiss() },
                        label = { Text(value.toString()) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(null); onDismiss() }) {
                Text(UiStrings.clear.get(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(UiStrings.cancel.get(language))
            }
        },
    )
}
