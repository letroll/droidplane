package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key

/**
 * Source de vérité unique des liaisons Freeplane → actions Droidplane.
 *
 * Le moteur de raccourcis ([ShortcutMatcher]) et la référence intégrée
 * ([fr.julien.quievreux.droidplane2.ui.dialog.ShortcutReferenceDialog]) lisent
 * tous deux cette liste : aucune duplication, aucune divergence possible.
 */
object ShortcutRegistry {

    private val needsMap: (ShortcutContext) -> Boolean = { it.hasMap }

    private val needsSelectedNode: (ShortcutContext) -> Boolean = {
        it.hasMap && it.hasSelection
    }

    val bindings: List<ShortcutBinding> = listOf(
        // --- User Story 1 : édition du nœud (portée MAP) ---
        binding(
            key = Key.Tab,
            action = ShortcutAction.ADD_CHILD,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Tab",
        ),
        binding(
            key = Key.Insert,
            action = ShortcutAction.ADD_CHILD,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Insert",
        ),
        binding(
            key = Key.F2,
            action = ShortcutAction.EDIT_NODE,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "F2",
        ),
        binding(
            key = Key.Delete,
            action = ShortcutAction.DELETE_NODE,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            enabledWhen = { it.hasMap && it.hasSelection && !it.selectedNodeIsRoot },
            freeplaneLabel = "Del",
        ),
        binding(
            key = Key.Z,
            action = ShortcutAction.UNDO_DELETE,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            ctrl = true,
            enabledWhen = { it.canUndoDelete },
            freeplaneLabel = "Ctrl+Z",
        ),
        binding(
            key = Key.Enter,
            action = ShortcutAction.OPEN_LINK,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            ctrl = true,
            enabledWhen = { it.hasMap && it.hasSelection && it.selectedNodeHasLink },
            freeplaneLabel = "Ctrl+Enter",
        ),
        binding(
            key = Key.Spacebar,
            action = ShortcutAction.TOGGLE_FOLD,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Space",
        ),

        // --- Navigation par flèches (021) ---
        binding(
            key = Key.DirectionLeft,
            action = ShortcutAction.NAVIGATE_LEFT,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.NAVIGATION,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Left",
        ),
        binding(
            key = Key.DirectionRight,
            action = ShortcutAction.NAVIGATE_RIGHT,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.NAVIGATION,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Right",
        ),
        binding(
            key = Key.DirectionUp,
            action = ShortcutAction.NAVIGATE_UP,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.NAVIGATION,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Up",
        ),
        binding(
            key = Key.DirectionDown,
            action = ShortcutAction.NAVIGATE_DOWN,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.NAVIGATION,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Down",
        ),

        // --- User Story 2 : fichiers et recherche (portée GLOBAL) ---
        binding(
            key = Key.N,
            action = ShortcutAction.NEW_MINDMAP,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.FILES,
            ctrl = true,
            freeplaneLabel = "Ctrl+N",
        ),
        binding(
            key = Key.O,
            action = ShortcutAction.OPEN_FILE,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.FILES,
            ctrl = true,
            freeplaneLabel = "Ctrl+O",
        ),
        binding(
            key = Key.S,
            action = ShortcutAction.SAVE_FILE,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.FILES,
            ctrl = true,
            enabledWhen = needsMap,
            freeplaneLabel = "Ctrl+S",
        ),
        binding(
            key = Key.F,
            action = ShortcutAction.SEARCH,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.SEARCH,
            ctrl = true,
            enabledWhen = needsMap,
            freeplaneLabel = "Ctrl+F",
        ),
        binding(
            key = Key.G,
            action = ShortcutAction.SEARCH_NEXT,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.SEARCH,
            ctrl = true,
            enabledWhen = { it.isSearchActive },
            freeplaneLabel = "Ctrl+G",
        ),
        binding(
            key = Key.G,
            action = ShortcutAction.SEARCH_PREVIOUS,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.SEARCH,
            ctrl = true,
            shift = true,
            enabledWhen = { it.isSearchActive },
        ),
        binding(
            key = Key.Escape,
            action = ShortcutAction.ESCAPE,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.NAVIGATION,
            freeplaneLabel = "Esc",
        ),
        binding(
            key = Key.Escape,
            action = ShortcutAction.ESCAPE,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.NAVIGATION,
            freeplaneLabel = "Esc",
        ),

        // --- User Story 3 : navigation, zoom, copie, aide et sortie ---
        binding(
            key = Key.DirectionLeft,
            action = ShortcutAction.NAVIGATE_BACK,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.NAVIGATION,
            alt = true,
            enabledWhen = needsMap,
            freeplaneLabel = "Alt+Left",
        ),
        binding(
            key = Key.DirectionUp,
            action = ShortcutAction.ZOOM_IN,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.VIEW,
            alt = true,
            enabledWhen = needsMap,
            freeplaneLabel = "Alt+Up",
        ),
        binding(
            key = Key.DirectionDown,
            action = ShortcutAction.ZOOM_OUT,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.VIEW,
            alt = true,
            enabledWhen = needsMap,
            freeplaneLabel = "Alt+Down",
        ),
        binding(
            key = Key.C,
            action = ShortcutAction.COPY_NODE_TEXT,
            scope = ShortcutScope.MAP,
            category = ShortcutCategory.EDIT,
            ctrl = true,
            enabledWhen = needsSelectedNode,
            freeplaneLabel = "Ctrl+C",
        ),
        binding(
            key = Key.F1,
            action = ShortcutAction.HELP,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.HELP,
            freeplaneLabel = "F1",
        ),
        binding(
            key = Key.Q,
            action = ShortcutAction.EXIT_APP,
            scope = ShortcutScope.GLOBAL,
            category = ShortcutCategory.FILES,
            ctrl = true,
            freeplaneLabel = "Ctrl+Q",
        ),
    )

    private fun binding(
        key: Key,
        action: ShortcutAction,
        scope: ShortcutScope,
        category: ShortcutCategory,
        ctrl: Boolean = false,
        shift: Boolean = false,
        alt: Boolean = false,
        enabledWhen: (ShortcutContext) -> Boolean = { true },
        freeplaneLabel: String? = null,
    ): ShortcutBinding = ShortcutBinding(
        combination = KeyCombination(key = key, ctrl = ctrl, shift = shift, alt = alt),
        action = action,
        scope = scope,
        category = category,
        enabledWhen = enabledWhen,
        freeplaneLabel = freeplaneLabel,
    )
}
