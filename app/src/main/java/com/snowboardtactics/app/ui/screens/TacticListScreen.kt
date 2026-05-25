package com.snowboardtactics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snowboardtactics.app.ui.components.TacticListItem
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import com.snowboardtactics.app.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticListScreen(
    viewModel: MainViewModel,
    onTacticClick: (String) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val language = LocalLanguage.current
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    var showFilterSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(UiStrings.appName.get(language)) },
                navigationIcon = {
                    // systemGestureExclusion() tells the OS that this region is
                    // owned by the app — don't interpret taps here as a back
                    // gesture. enableEdgeToEdge() lets app content extend behind
                    // the 90-px left edge gesture inset on Samsung devices, and
                    // the hamburger button sits squarely inside that inset.
                    // Without this modifier, the OS intercepts the tap as a
                    // back-swipe start, popping the back stack out from under
                    // us and leaving NavHost with nothing to show -> white screen.
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.systemGestureExclusion(),
                    ) {
                        Icon(Icons.Filled.Menu, contentDescription = UiStrings.openDrawer.get(language))
                    }
                },
                actions = {
                    BadgedBox(
                        badge = {
                            if (filter.isActive) {
                                Badge { Text(filter.activeCount.toString()) }
                            }
                        },
                    ) {
                        IconButton(onClick = { showFilterSheet = true }) {
                            Icon(
                                Icons.Outlined.FilterList,
                                contentDescription = UiStrings.openFilter.get(language),
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.toggleLanguage() }) {
                        Icon(
                            Icons.Filled.Translate,
                            contentDescription = UiStrings.toggleLanguage.get(language),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::setSearchQuery,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(UiStrings.searchPlaceholder.get(language)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (entries.isEmpty()) {
                EmptyState()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(entries, key = { it.tactic.id }) { entry ->
                        TacticListItem(
                            entry = entry,
                            onClick = { onTacticClick(entry.tactic.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(entry.tactic.id) },
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterSheet(
            current = filter,
            onApply = {
                viewModel.setFilter(it)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun EmptyState() {
    val language = LocalLanguage.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.SentimentDissatisfied,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp),
            )
            Text(
                text = UiStrings.noResults.get(language),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
