package fr.julien.quievreux.droidplane2.ui.dialog

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import fr.julien.quievreux.droidplane2.res.stringResource
import fr.julien.quievreux.droidplane2.shortcut.ShortcutCategory
import fr.julien.quievreux.droidplane2.shortcut.ShortcutRegistry
import fr.julien.quievreux.droidplane2.shortcut.descriptionRes
import fr.julien.quievreux.droidplane2.shortcut.displayCombination
import fr.julien.quievreux.droidplane2.shortcut.titleRes
import fr.julien.quievreux.droidplane2.res.AppRes as R

/**
 * Référence des raccourcis, générée depuis [ShortcutRegistry].
 *
 * Aucune liste n'est dupliquée : toute liaison active apparaît ici, et toute
 * évolution du registre se reflète automatiquement.
 */
@Composable
fun ShortcutReferenceDialog(onDismiss: () -> Unit) {
    val bindings = remember {
        ShortcutRegistry.bindings.distinctBy { it.action to it.displayCombination() }
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .testTag("shortcut-reference")
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
            .focusable(),
        title = {
            Text(stringResource(R.string.keyboard_shortcuts))
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShortcutCategory.values().forEach { category ->
                    val categoryBindings = bindings.filter { it.category == category }
                    if (categoryBindings.isNotEmpty()) {
                        item(key = "category-${category.name}") {
                            Text(
                                text = stringResource(category.titleRes()),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(
                            items = categoryBindings,
                            key = { binding -> "${binding.scope}-${binding.action}-${binding.displayCombination()}" },
                        ) { binding ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = binding.displayCombination(),
                                    modifier = Modifier.width(120.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = stringResource(binding.action.descriptionRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.shortcut_close))
            }
        },
    )
}
