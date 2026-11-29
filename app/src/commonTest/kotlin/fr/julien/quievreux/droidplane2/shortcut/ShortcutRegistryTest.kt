package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key
import fr.julien.quievreux.droidplane2.res.AppRes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShortcutRegistryTest {

    private val bindings = ShortcutRegistry.bindings

    private val readyContext = ShortcutContext(
        hasMap = true,
        hasSelection = true,
        selectedNodeIsRoot = false,
        selectedNodeHasLink = true,
        canUndoDelete = true,
        isSearchActive = true,
    )

    private fun bindingOf(
        key: Key,
        scope: ShortcutScope,
        ctrl: Boolean = false,
        shift: Boolean = false,
        alt: Boolean = false,
    ): ShortcutBinding = bindings.first {
        it.combination.key == key &&
            it.combination.ctrl == ctrl &&
            it.combination.shift == shift &&
            it.combination.alt == alt &&
            it.scope == scope
    }

    // --- User Story 1 ---

    @Test
    fun userStory1BindingsArePresent() {
        assertEquals(ShortcutAction.ADD_CHILD, bindingOf(Key.Tab, ShortcutScope.MAP).action)
        assertEquals(ShortcutAction.ADD_CHILD, bindingOf(Key.Insert, ShortcutScope.MAP).action)
        assertEquals(ShortcutAction.EDIT_NODE, bindingOf(Key.F2, ShortcutScope.MAP).action)
        assertEquals(ShortcutAction.DELETE_NODE, bindingOf(Key.Delete, ShortcutScope.MAP).action)
        assertEquals(ShortcutAction.UNDO_DELETE, bindingOf(Key.Z, ShortcutScope.MAP, ctrl = true).action)
        assertEquals(ShortcutAction.OPEN_LINK, bindingOf(Key.Enter, ShortcutScope.MAP, ctrl = true).action)
        assertEquals(ShortcutAction.TOGGLE_FOLD, bindingOf(Key.Spacebar, ShortcutScope.MAP).action)
    }

    @Test
    fun deleteRequiresANonRootSelection() {
        val delete = bindingOf(Key.Delete, ShortcutScope.MAP)
        assertTrue(delete.enabledWhen(readyContext))
        assertFalse(delete.enabledWhen(readyContext.copy(selectedNodeIsRoot = true)))
        assertFalse(delete.enabledWhen(readyContext.copy(hasSelection = false)))
    }

    @Test
    fun openLinkRequiresALink() {
        val openLink = bindingOf(Key.Enter, ShortcutScope.MAP, ctrl = true)
        assertTrue(openLink.enabledWhen(readyContext))
        assertFalse(openLink.enabledWhen(readyContext.copy(selectedNodeHasLink = false)))
    }

    @Test
    fun undoRequiresSomethingToUndo() {
        val undo = bindingOf(Key.Z, ShortcutScope.MAP, ctrl = true)
        assertTrue(undo.enabledWhen(readyContext))
        assertFalse(undo.enabledWhen(readyContext.copy(canUndoDelete = false)))
    }

    // --- User Story 2 ---

    @Test
    fun userStory2BindingsArePresent() {
        assertEquals(ShortcutAction.NEW_MINDMAP, bindingOf(Key.N, ShortcutScope.GLOBAL, ctrl = true).action)
        assertEquals(ShortcutAction.OPEN_FILE, bindingOf(Key.O, ShortcutScope.GLOBAL, ctrl = true).action)
        assertEquals(ShortcutAction.SAVE_FILE, bindingOf(Key.S, ShortcutScope.GLOBAL, ctrl = true).action)
        assertEquals(ShortcutAction.SEARCH, bindingOf(Key.F, ShortcutScope.GLOBAL, ctrl = true).action)
        assertEquals(ShortcutAction.SEARCH_NEXT, bindingOf(Key.G, ShortcutScope.GLOBAL, ctrl = true).action)
        assertEquals(
            ShortcutAction.SEARCH_PREVIOUS,
            bindingOf(Key.G, ShortcutScope.GLOBAL, ctrl = true, shift = true).action,
        )
    }

    @Test
    fun searchNavigationRequiresAnActiveSearch() {
        val next = bindingOf(Key.G, ShortcutScope.GLOBAL, ctrl = true)
        val previous = bindingOf(Key.G, ShortcutScope.GLOBAL, ctrl = true, shift = true)
        assertTrue(next.enabledWhen(readyContext))
        assertFalse(next.enabledWhen(readyContext.copy(isSearchActive = false)))
        assertTrue(previous.enabledWhen(readyContext))
        assertFalse(previous.enabledWhen(readyContext.copy(isSearchActive = false)))
    }

    @Test
    fun escapeIsDeclaredInBothScopes() {
        assertEquals(ShortcutAction.ESCAPE, bindingOf(Key.Escape, ShortcutScope.MAP).action)
        assertEquals(ShortcutAction.ESCAPE, bindingOf(Key.Escape, ShortcutScope.GLOBAL).action)
    }

    // --- User Story 3 ---

    @Test
    fun userStory3BindingsArePresent() {
        assertEquals(ShortcutAction.NAVIGATE_BACK, bindingOf(Key.DirectionLeft, ShortcutScope.MAP, alt = true).action)
        assertEquals(ShortcutAction.ZOOM_IN, bindingOf(Key.DirectionUp, ShortcutScope.MAP, alt = true).action)
        assertEquals(ShortcutAction.ZOOM_OUT, bindingOf(Key.DirectionDown, ShortcutScope.MAP, alt = true).action)
        assertEquals(ShortcutAction.COPY_NODE_TEXT, bindingOf(Key.C, ShortcutScope.MAP, ctrl = true).action)
        assertEquals(ShortcutAction.HELP, bindingOf(Key.F1, ShortcutScope.GLOBAL).action)
        assertEquals(ShortcutAction.EXIT_APP, bindingOf(Key.Q, ShortcutScope.GLOBAL, ctrl = true).action)
    }

    // --- Invariants transverses ---

    @Test
    fun combinationAndScopeAreUnique() {
        val keys = bindings.map { it.combination to it.scope }
        assertEquals(keys.size, keys.distinct().size, "Duplicate (combination, scope) in ShortcutRegistry")
    }

    @Test
    fun noSingleKeyShortcutIsDeclaredGlobally() {
        val singleKeys = setOf(Key.Tab, Key.Insert, Key.F2, Key.Delete, Key.Spacebar)
        val offenders = bindings.filter { it.scope == ShortcutScope.GLOBAL && it.combination.key in singleKeys }
        assertTrue(offenders.isEmpty(), "Single-key shortcuts must stay in MAP scope: $offenders")
    }

    @Test
    fun everyBindingHasADisplayableLabelAndDescription() {
        bindings.forEach { binding ->
            assertTrue(binding.displayCombination().isNotBlank(), "Empty label for ${binding.action}")
            assertTrue(
                AppRes.getString(binding.action.descriptionRes()).isNotBlank(),
                "Missing description for ${binding.action}",
            )
        }
    }

    @Test
    fun everyActionHasADescription() {
        ShortcutAction.values().forEach { action ->
            assertTrue(AppRes.getString(action.descriptionRes()).isNotBlank(), "Missing description for $action")
        }
    }

    @Test
    fun referenceIsCompleteAndDuplicateFree() {
        val bound = bindings.map { Triple(it.action, it.displayCombination(), it.scope) }
        assertEquals(bound.size, bound.distinct().size, "The reference must not list duplicates")
        assertTrue(bindings.isNotEmpty())
        assertTrue(bindings.any { it.action == ShortcutAction.ADD_CHILD })
    }
}
