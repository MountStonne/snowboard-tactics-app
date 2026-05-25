package com.snowboardtactics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.snowboardtactics.app.data.model.SkillFocus
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import com.snowboardtactics.app.viewmodel.FilterState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    current: FilterState,
    onApply: (FilterState) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Local draft — only committed when Apply is tapped.
    var draft by remember(current) { mutableStateOf(current) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = UiStrings.filter.get(language),
                style = MaterialTheme.typography.titleLarge,
            )

            FocusChipRow(
                label = UiStrings.filterMainFocus.get(language),
                selected = draft.mainFocus,
                onToggle = { focus ->
                    draft = draft.copy(
                        mainFocus = if (focus in draft.mainFocus) draft.mainFocus - focus else draft.mainFocus + focus,
                    )
                },
            )

            FocusChipRow(
                label = UiStrings.filterAltFocus.get(language),
                selected = draft.altFocus,
                onToggle = { focus ->
                    draft = draft.copy(
                        altFocus = if (focus in draft.altFocus) draft.altFocus - focus else draft.altFocus + focus,
                    )
                },
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${UiStrings.filterDifficulty.get(language)}: ${draft.difficultyMin}–${draft.difficultyMax}",
                    style = MaterialTheme.typography.labelLarge,
                )
                RangeSlider(
                    value = draft.difficultyMin.toFloat()..draft.difficultyMax.toFloat(),
                    onValueChange = { range ->
                        draft = draft.copy(
                            difficultyMin = range.start.toInt().coerceIn(1, 10),
                            difficultyMax = range.endInclusive.toInt().coerceIn(1, 10),
                        )
                    },
                    valueRange = 1f..10f,
                    steps = 8, // 10 - 2 = 8 stops between min and max
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = draft.showUnrated,
                        onCheckedChange = { draft = draft.copy(showUnrated = it) },
                    )
                    Text(UiStrings.filterShowUnrated.get(language))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = UiStrings.filterShowFavoritesOnly.get(language),
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = draft.favoritesOnly,
                    onCheckedChange = { draft = draft.copy(favoritesOnly = it) },
                )
            }

            Spacer(Modifier.fillMaxWidth())

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            ) {
                OutlinedButton(
                    onClick = { draft = FilterState() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(UiStrings.reset.get(language))
                }
                Button(
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(UiStrings.apply.get(language))
                }
            }
        }
    }
}

@Composable
private fun FocusChipRow(
    label: String,
    selected: Set<SkillFocus>,
    onToggle: (SkillFocus) -> Unit,
) {
    val language = LocalLanguage.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SkillFocus.entries) { focus ->
                FilterChip(
                    selected = focus in selected,
                    onClick = { onToggle(focus) },
                    label = { Text(focus.label(language)) },
                )
            }
        }
    }
}
