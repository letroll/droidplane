package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key
import fr.julien.quievreux.droidplane2.res.AppRes

/**
 * Présentation des liaisons pour la référence intégrée.
 *
 * Le libellé du modificateur principal vient de [primaryModifierLabel] afin
 * d'afficher `⌘` sur macOS et `Ctrl` ailleurs.
 */
fun ShortcutBinding.displayCombination(): String {
    val parts = mutableListOf<String>()
    if (combination.ctrl) parts += primaryModifierLabel()
    if (combination.shift) parts += "Shift"
    if (combination.alt) parts += "Alt"
    parts += combination.key.displayName()
    return parts.joinToString("+")
}

/** Libellé localisé de l'action associée à une liaison. */
fun ShortcutAction.descriptionRes(): Int = when (this) {
    ShortcutAction.NEW_MINDMAP -> AppRes.string.shortcut_new_mindmap
    ShortcutAction.OPEN_FILE -> AppRes.string.shortcut_open_file
    ShortcutAction.SAVE_FILE -> AppRes.string.shortcut_save_file
    ShortcutAction.EXIT_APP -> AppRes.string.shortcut_exit_app
    ShortcutAction.HELP -> AppRes.string.shortcut_help
    ShortcutAction.ADD_CHILD -> AppRes.string.shortcut_add_child
    ShortcutAction.EDIT_NODE -> AppRes.string.shortcut_edit_node
    ShortcutAction.DELETE_NODE -> AppRes.string.shortcut_delete_node
    ShortcutAction.UNDO_DELETE -> AppRes.string.shortcut_undo_delete
    ShortcutAction.OPEN_LINK -> AppRes.string.shortcut_open_link
    ShortcutAction.TOGGLE_FOLD -> AppRes.string.shortcut_toggle_fold
    ShortcutAction.COPY_NODE_TEXT -> AppRes.string.shortcut_copy_node_text
    ShortcutAction.SEARCH -> AppRes.string.shortcut_search
    ShortcutAction.SEARCH_NEXT -> AppRes.string.shortcut_search_next
    ShortcutAction.SEARCH_PREVIOUS -> AppRes.string.shortcut_search_previous
    ShortcutAction.ESCAPE -> AppRes.string.shortcut_escape
    ShortcutAction.NAVIGATE_BACK -> AppRes.string.shortcut_navigate_back
    ShortcutAction.ZOOM_IN -> AppRes.string.shortcut_zoom_in
    ShortcutAction.ZOOM_OUT -> AppRes.string.shortcut_zoom_out
    ShortcutAction.NAVIGATE_UP -> AppRes.string.shortcut_navigate_up
    ShortcutAction.NAVIGATE_DOWN -> AppRes.string.shortcut_navigate_down
    ShortcutAction.NAVIGATE_LEFT -> AppRes.string.shortcut_navigate_left
    ShortcutAction.NAVIGATE_RIGHT -> AppRes.string.shortcut_navigate_right
    ShortcutAction.EDIT_TITLE -> AppRes.string.shortcut_edit_title
}

/** Titre localisé d'une catégorie de la référence. */
fun ShortcutCategory.titleRes(): Int = when (this) {
    ShortcutCategory.FILES -> AppRes.string.shortcut_category_files
    ShortcutCategory.EDIT -> AppRes.string.shortcut_category_edit
    ShortcutCategory.SEARCH -> AppRes.string.shortcut_category_search
    ShortcutCategory.NAVIGATION -> AppRes.string.shortcut_category_navigation
    ShortcutCategory.VIEW -> AppRes.string.shortcut_category_view
    ShortcutCategory.HELP -> AppRes.string.shortcut_category_help
}

private fun Key.displayName(): String = when (this) {
    Key.Tab -> "Tab"
    Key.Insert -> "Insert"
    Key.Delete -> "Del"
    Key.Spacebar -> "Space"
    Key.Enter -> "Enter"
    Key.Escape -> "Esc"
    Key.F1 -> "F1"
    Key.F2 -> "F2"
    Key.DirectionLeft -> "Left"
    Key.DirectionUp -> "Up"
    Key.DirectionDown -> "Down"
    Key.N -> "N"
    Key.O -> "O"
    Key.S -> "S"
    Key.F -> "F"
    Key.G -> "G"
    Key.Z -> "Z"
    Key.C -> "C"
    Key.Q -> "Q"
    else -> toString()
}
