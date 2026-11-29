package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ShortcutHostTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val readyContext = ShortcutContext(
        hasMap = true,
        hasSelection = true,
        selectedNodeIsRoot = false,
        selectedNodeHasLink = true,
        canUndoDelete = true,
    )

    private class RecordingActions : ShortcutActions {
        val performed = mutableListOf<ShortcutAction>()

        override fun perform(action: ShortcutAction): Boolean {
            performed += action
            return true
        }
    }

    private fun assertPerformed(actions: RecordingActions, vararg expected: ShortcutAction) {
        composeRule.runOnIdle {
            assertEquals(expected.toList(), actions.performed)
        }
    }

    @Test
    fun mapHostTriggersEditingActions() {
        val actions = RecordingActions()
        composeRule.setContent {
            MapShortcutHost(
                context = readyContext,
                actions = actions,
                modifier = Modifier.testTag("map"),
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        composeRule.onNodeWithTag("map").requestFocus()
        composeRule.onNodeWithTag("map").performKeyInput { pressKey(Key.Tab) }
        composeRule.onNodeWithTag("map").performKeyInput { pressKey(Key.F2) }
        composeRule.onNodeWithTag("map").performKeyInput { pressKey(Key.Delete) }
        composeRule.onNodeWithTag("map").performKeyInput { pressKey(Key.Spacebar) }

        assertPerformed(
            actions,
            ShortcutAction.ADD_CHILD,
            ShortcutAction.EDIT_NODE,
            ShortcutAction.DELETE_NODE,
            ShortcutAction.TOGGLE_FOLD,
        )
    }

    @Test
    fun mapHostTriggersCtrlEnter() {
        val actions = RecordingActions()
        composeRule.setContent {
            MapShortcutHost(
                context = readyContext,
                actions = actions,
                modifier = Modifier.testTag("map"),
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        composeRule.onNodeWithTag("map").requestFocus()
        composeRule.onNodeWithTag("map").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.Enter) }
        }

        assertPerformed(actions, ShortcutAction.OPEN_LINK)
    }

    @Test
    fun unboundKeyIsNotConsumedByTheMap() {
        val actions = RecordingActions()
        composeRule.setContent {
            MapShortcutHost(
                context = readyContext,
                actions = actions,
                modifier = Modifier.testTag("map"),
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        composeRule.onNodeWithTag("map").requestFocus()
        composeRule.onNodeWithTag("map").performKeyInput { pressKey(Key.W) }

        assertPerformed(actions)
    }

    @Test
    fun globalHostTriggersFileCommands() {
        val actions = RecordingActions()
        composeRule.setContent {
            GlobalShortcutHost(
                context = readyContext,
                actions = actions,
                modifier = Modifier.testTag("global"),
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        composeRule.onNodeWithTag("global").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.N) }
        }

        assertPerformed(actions, ShortcutAction.NEW_MINDMAP)
    }

    @Test
    fun textFieldKeepsItsOwnSingleKeys() {
        val actions = RecordingActions()
        composeRule.setContent {
            Column {
                MapShortcutHost(
                    context = readyContext,
                    actions = actions,
                    modifier = Modifier
                        .testTag("map")
                        .size(120.dp),
                ) {
                    Box(Modifier.fillMaxSize())
                }
                var value by remember { mutableStateOf("") }
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("field"),
                )
            }
        }

        composeRule.onNodeWithTag("field").requestFocus()
        composeRule.onNodeWithTag("field").performKeyInput { pressKey(Key.Tab) }
        composeRule.onNodeWithTag("field").performKeyInput { pressKey(Key.Spacebar) }
        composeRule.onNodeWithTag("field").performKeyInput { pressKey(Key.Delete) }

        assertTrue("Typing must never trigger a map shortcut", actions.performed.isEmpty())
    }
}
