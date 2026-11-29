package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Hôte des raccourcis de la carte.
 *
 * Le sous-arbre est focalisable et ne contient **aucun champ de texte** : les
 * touches simples ne peuvent donc jamais perturber une saisie. Les événements
 * sont interceptés en phase *preview*, avant le système de focus Compose.
 */
@Composable
fun MapShortcutHost(
    context: ShortcutContext,
    actions: ShortcutActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val repeatGuard = remember { KeyRepeatGuard() }

    // Le canevas reprend le focus quand aucun dialogue ni recherche ne le retient.
    LaunchedEffect(context.isSearchActive, context.isDialogOpen) {
        if (!context.isSearchActive && !context.isDialogOpen) {
            focusRequester.requestFocus()
        }
    }

    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                if (!focusState.isFocused) repeatGuard.clear()
            }
            .onPreviewKeyEvent { event ->
                handleKeyEvent(event, ShortcutScope.MAP, context, actions, repeatGuard)
            }
            .focusable()
    ) {
        content()
    }
}

/**
 * Hôte des raccourcis applicatifs.
 *
 * Branché à la racine, il utilise `onKeyEvent` (phase *bubble*) : un champ de
 * texte focalisé consomme d'abord ses propres touches (`Ctrl+C`, `Ctrl+Z`,
 * `Tab`, `Suppr`, `Espace`…).
 */
@Composable
fun GlobalShortcutHost(
    context: ShortcutContext,
    actions: ShortcutActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val repeatGuard = remember { KeyRepeatGuard() }

    Box(
        modifier = modifier.onKeyEvent { event ->
            handleKeyEvent(event, ShortcutScope.GLOBAL, context, actions, repeatGuard)
        }
    ) {
        content()
    }
}

private fun handleKeyEvent(
    event: KeyEvent,
    scope: ShortcutScope,
    context: ShortcutContext,
    actions: ShortcutActions,
    repeatGuard: KeyRepeatGuard,
): Boolean {
    when (event.type) {
        KeyEventType.KeyUp -> {
            repeatGuard.onKeyUp(event.key)
            return false
        }

        KeyEventType.KeyDown -> Unit

        else -> return false
    }

    val binding = ShortcutMatcher.match(
        key = event.key,
        modifiers = event.toKeyModifiers(),
        context = context,
        scope = scope,
    ) ?: return false

    if (binding.action.ignoresAutoRepeat && !repeatGuard.shouldHandle(event.key)) {
        // La touche est maintenue : on consomme la répétition sans rejouer l'action.
        return true
    }

    return actions.perform(binding.action)
}

private fun KeyEvent.toKeyModifiers(): KeyModifiers = KeyModifiers(
    ctrl = isCtrlPressed,
    shift = isShiftPressed,
    alt = isAltPressed,
    meta = isMetaPressed,
)
