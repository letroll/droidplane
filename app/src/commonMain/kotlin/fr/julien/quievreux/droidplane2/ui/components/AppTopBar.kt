package fr.julien.quievreux.droidplane2.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.Icons.AutoMirrored.Filled
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import fr.julien.quievreux.droidplane2.res.painterResource
import fr.julien.quievreux.droidplane2.res.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.julien.quievreux.droidplane2.ui.theme.ContrastAwareReplyTheme
import fr.julien.quievreux.droidplane2.MainUiState.SearchUiState
import fr.julien.quievreux.droidplane2.model.OpenMapTabUi
import fr.julien.quievreux.droidplane2.ui.components.AppTopBarAction.Backpress
import fr.julien.quievreux.droidplane2.ui.components.AppTopBarAction.Help
import fr.julien.quievreux.droidplane2.ui.components.AppTopBarAction.Open
import fr.julien.quievreux.droidplane2.ui.components.AppTopBarAction.SearchNext
import fr.julien.quievreux.droidplane2.ui.components.AppTopBarAction.SearchPrevious
import fr.julien.quievreux.droidplane2.res.AppRes as R
import fr.julien.quievreux.droidplane2.ui.components.AppTopBarAction.Save

enum class AppTopBarAction {
    SearchNext,
    SearchPrevious,
    NewMindmap,
    Open,
    Help,
    Save,
    Undo,
    Backpress,
    ExitSearch,
    RecentFiles,
    CheckForUpdates,
    ShortcutReference,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    text: String,
    hasBackIcon: Boolean,
    onBarAction: (AppTopBarAction) -> Unit,
    hasSearchNavigateButton: Pair<Boolean, Boolean>,
    onQuery: (String) -> Unit,
    searchUiState: SearchUiState = SearchUiState(),
    onExitSearch: () -> Unit = {},
    canUndoDelete: Boolean = false,
    openMaps: List<OpenMapTabUi> = emptyList(),
    onSelectMap: (String) -> Unit = {},
    onCloseMap: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showMapSwitcher by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchUiState.activationId) {
        if (searchUiState.isSearchActive) {
            searchFocusRequester.requestFocus()
        }
    }

    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.inverseOnSurface
        ),
        title = {
            Row(
                modifier = Modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                if (searchUiState.isSearchActive) {
                    val colors = SearchBarDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                    var expanded by rememberSaveable { mutableStateOf(true) }
                    SearchBar(
                        inputField = {
                            SearchBarDefaults.InputField(
                                query = searchUiState.searchQuery,
                                onQueryChange = { query ->
                                    onQuery(query)
                                },
                                onSearch = { expanded = false },
                                expanded = expanded,
                                onExpandedChange = { expanded = it },
                                enabled = true,
                                placeholder = { Text("Search") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Filled.ArrowBack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable {
                                            onExitSearch()
                                        }
                                    )
                                },
                                trailingIcon = {
                                    if (expanded)
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.clickable {
                                                onExitSearch()
                                            }
                                        )
                                },
                                interactionSource = null,
                                modifier = Modifier
                                    .focusRequester(searchFocusRequester)
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                                            onExitSearch()
                                            true
                                        } else {
                                            false
                                        }
                                    },
                            )
                        },
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        modifier = modifier
                            .weight(1f),
                        shape = SearchBarDefaults.inputFieldShape,
                        colors = colors,
                        tonalElevation = 8.dp,
                        shadowElevation = SearchBarDefaults.ShadowElevation,
                        windowInsets = WindowInsets(
                            top = 0.dp,
                        ),
                    ) {
                        // Search results content would go here if needed
                    }

                    if (hasSearchNavigateButton.first) {
                        BarIcon(
                            imageVector = Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.search_prev),
                            onClick = { onBarAction(SearchPrevious) },
                        )
                    }

                    if (hasSearchNavigateButton.second) {
                        BarIcon(
                            imageVector = Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.search_next),
                            onClick = { onBarAction(SearchNext) },
                        )
                    }
                } else {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = modifier
                                .fillMaxWidth()
                                .clickable(enabled = openMaps.size > 1) {
                                    showMapSwitcher = true
                                }
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher),
                                contentDescription = null,
                            modifier = Modifier,
                        )
                        Text(
                            modifier = Modifier.weight(1f, fill = false),
                            text = text,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (openMaps.size > 1) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (openMaps.size > 1) {
                        DropdownMenu(
                            expanded = showMapSwitcher,
                            onDismissRequest = { showMapSwitcher = false },
                        ) {
                            openMaps.forEach { tab ->
                                DropdownMenuItem(
                                    text = {
                                        val label = if (tab.isDirty) "${tab.title} *" else tab.title
                                        Text(
                                            text = if (tab.isActive) "✓ $label" else label,
                                            color = if (tab.isActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    },
                                    onClick = {
                                        showMapSwitcher = false
                                        onSelectMap(tab.id)
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                showMapSwitcher = false
                                                onCloseMap(tab.id)
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Close ${tab.title}",
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                    }
                }
            }
        },
        navigationIcon = {
            if (hasBackIcon && !searchUiState.isSearchActive) {
                FilledIconButton(
                    onClick = {
                        onBarAction(Backpress)
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Filled.ArrowBack,
                        contentDescription = null,
                    )
                }
            }
        },
        actions = {
            if (!searchUiState.isSearchActive) {
                BarIcon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.search),
                    onClick = {
                        onQuery("")
                    },
                )
            }
            BarIcon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                onClick = { showMenu = true },
            )

            DropdownMenu(
                shadowElevation = 8.dp,
                modifier = Modifier,
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(AppTopBarAction.NewMindmap)
                    },
                    text = {
                        Text(stringResource(R.string.new_mindmap))
                    },
                )
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(Open)
                    },
                    text = {
                        Text(stringResource(R.string.open))
                    },
                )
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(Help)
                    },
                    text = {
                        Text(stringResource(R.string.help_demo))
                    },
                )
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(Save)
                    },
                    text = {
                        Text(stringResource(R.string.save))
                    },
                )
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(AppTopBarAction.RecentFiles)
                    },
                    text = {
                        Text(stringResource(R.string.menu_recent_files))
                    },
                )
                // Undo action - only visible when undo is available
                if (canUndoDelete) {
                    DropdownMenuItem(
                        onClick = {
                            showMenu = false
                            onBarAction(AppTopBarAction.Undo)
                        },
                        text = {
                            Text(stringResource(R.string.undo))
                        },
                    )
                }

                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(AppTopBarAction.CheckForUpdates)
                    },
                    text = {
                        Text(stringResource(R.string.check_for_updates))
                    },
                )

                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onBarAction(AppTopBarAction.ShortcutReference)
                    },
                    text = {
                        Text(stringResource(R.string.keyboard_shortcuts))
                    },
                )
            }
        }
    )
}

@Composable
private fun BarIcon(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: () -> Unit,
) {
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview
@Preview
@Composable
fun PreviewAppTopBar() {
    ContrastAwareReplyTheme {
        AppTopBar(
            text = "Central Idea",
            hasBackIcon = false,
            onBarAction = {},
            hasSearchNavigateButton = Pair(false, false),
            onQuery = {},
        )
    }
}