package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShortcutMatcherTest {

    private val readyContext = ShortcutContext(
        hasMap = true,
        hasSelection = true,
        selectedNodeIsRoot = false,
        selectedNodeHasLink = true,
        canUndoDelete = true,
    )

    private fun match(
        key: Key,
        ctrl: Boolean = false,
        shift: Boolean = false,
        alt: Boolean = false,
        meta: Boolean = false,
        context: ShortcutContext = readyContext,
        scope: ShortcutScope = ShortcutScope.MAP,
        isMacOs: Boolean = false,
    ): ShortcutAction? = ShortcutMatcher.match(
        key = key,
        modifiers = KeyModifiers(ctrl = ctrl, shift = shift, alt = alt, meta = meta),
        context = context,
        scope = scope,
        isMacOs = isMacOs,
    )?.action

    @Test
    fun unmodifiedTabMatchesAddChildOnTheMap() {
        assertEquals(ShortcutAction.ADD_CHILD, match(Key.Tab))
    }

    @Test
    fun extraModifierPreventsMatch() {
        assertNull(match(Key.Tab, shift = true))
        assertNull(match(Key.Delete, ctrl = true))
    }

    @Test
    fun ctrlZMatchesUndoDelete() {
        assertEquals(ShortcutAction.UNDO_DELETE, match(Key.Z, ctrl = true))
    }

    @Test
    fun ctrlShiftZDoesNotMatchUndoDelete() {
        assertNull(match(Key.Z, ctrl = true, shift = true))
    }

    @Test
    fun cmdIsEquivalentToCtrlOnMacOs() {
        assertEquals(ShortcutAction.UNDO_DELETE, match(Key.Z, meta = true, isMacOs = true))
    }

    @Test
    fun metaIsNotCtrlOffMacOs() {
        assertNull(match(Key.Z, meta = true, isMacOs = false))
    }

    @Test
    fun scopesAreIsolated() {
        assertNull(match(Key.Z, ctrl = true, scope = ShortcutScope.GLOBAL))
        assertEquals(ShortcutAction.SAVE_FILE, match(Key.S, ctrl = true, scope = ShortcutScope.GLOBAL))
    }

    @Test
    fun escapeIsAvailableInBothScopes() {
        assertEquals(ShortcutAction.ESCAPE, match(Key.Escape, scope = ShortcutScope.MAP))
        assertEquals(ShortcutAction.ESCAPE, match(Key.Escape, scope = ShortcutScope.GLOBAL))
    }

    @Test
    fun disabledBindingIsSilent() {
        val rootContext = readyContext.copy(selectedNodeIsRoot = true)
        assertNull(match(Key.Delete, context = rootContext))
        assertNull(match(Key.Enter, ctrl = true, context = readyContext.copy(selectedNodeHasLink = false)))
        assertNull(match(Key.Z, ctrl = true, context = readyContext.copy(canUndoDelete = false)))
    }

    @Test
    fun mapBindingsAreInactiveWithoutMap() {
        val emptyContext = ShortcutContext()
        assertNull(match(Key.Tab, context = emptyContext))
        assertNull(match(Key.F2, context = emptyContext))
        assertNull(match(Key.DirectionUp, alt = true, context = emptyContext))
    }

    @Test
    fun globalFileCommandsRemainAvailableWithoutMap() {
        val emptyContext = ShortcutContext()
        assertEquals(ShortcutAction.NEW_MINDMAP, match(Key.N, ctrl = true, context = emptyContext, scope = ShortcutScope.GLOBAL))
        assertEquals(ShortcutAction.OPEN_FILE, match(Key.O, ctrl = true, context = emptyContext, scope = ShortcutScope.GLOBAL))
        assertEquals(ShortcutAction.HELP, match(Key.F1, context = emptyContext, scope = ShortcutScope.GLOBAL))
    }

    @Test
    fun unboundKeyIsNotMatched() {
        assertNull(match(Key.W))
        assertNull(match(Key.W, ctrl = true, scope = ShortcutScope.GLOBAL))
    }

    @Test
    fun everyBindingIsTotalForAnEmptyContext() {
        ShortcutRegistry.bindings.forEach { binding ->
            val evaluation = runCatching { binding.enabledWhen(ShortcutContext()) }
            assertTrue(evaluation.isSuccess, "enabledWhen must not throw for ${binding.action}")
        }
    }

    @Test
    fun searchNavigationRequiresActiveSearch() {
        val inactive = readyContext.copy(isSearchActive = false)
        val active = readyContext.copy(isSearchActive = true)
        assertNull(match(Key.G, ctrl = true, context = inactive, scope = ShortcutScope.GLOBAL))
        assertEquals(ShortcutAction.SEARCH_NEXT, match(Key.G, ctrl = true, context = active, scope = ShortcutScope.GLOBAL))
        assertEquals(
            ShortcutAction.SEARCH_PREVIOUS,
            match(Key.G, ctrl = true, shift = true, context = active, scope = ShortcutScope.GLOBAL),
        )
    }

    @Test
    fun zoomUsesAltArrows() {
        assertEquals(ShortcutAction.ZOOM_IN, match(Key.DirectionUp, alt = true))
        assertEquals(ShortcutAction.ZOOM_OUT, match(Key.DirectionDown, alt = true))
        assertEquals(ShortcutAction.NAVIGATE_BACK, match(Key.DirectionLeft, alt = true))
    }

    @Test
    fun copyUsesCtrlC() {
        assertEquals(ShortcutAction.COPY_NODE_TEXT, match(Key.C, ctrl = true))
    }

    @Test
    fun exitUsesCtrlQ() {
        assertEquals(ShortcutAction.EXIT_APP, match(Key.Q, ctrl = true, scope = ShortcutScope.GLOBAL))
    }

    @Test
    fun modifierKeysAreNeverMainKeys() {
        val modifiers = listOf(
            Key.CtrlLeft, Key.CtrlRight, Key.ShiftLeft, Key.ShiftRight,
            Key.AltLeft, Key.AltRight, Key.MetaLeft, Key.MetaRight,
        )
        modifiers.forEach { modifier ->
            assertTrue(runCatching { KeyCombination(key = modifier) }.isFailure)
        }
    }
}
