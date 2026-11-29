package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import fr.julien.quievreux.droidplane2.res.AppRes
import fr.julien.quievreux.droidplane2.ui.dialog.ShortcutReferenceDialog
import fr.julien.quievreux.droidplane2.ui.theme.ContrastAwareReplyTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ShortcutReferenceDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listsEveryRegisteredAction() {
        composeRule.setContent {
            ContrastAwareReplyTheme {
                ShortcutReferenceDialog(onDismiss = {})
            }
        }

        ShortcutRegistry.bindings.map { it.action }.distinct().forEach { action ->
            val description = AppRes.getString(action.descriptionRes())
            val matches = composeRule.onAllNodesWithText(description).fetchSemanticsNodes()
            assertTrue("The reference must list $action ($description)", matches.isNotEmpty())
        }
    }

    @Test
    fun escapeClosesTheDialog() {
        var dismissed = false
        composeRule.setContent {
            ContrastAwareReplyTheme {
                ShortcutReferenceDialog(onDismiss = { dismissed = true })
            }
        }

        composeRule.onNodeWithTag("shortcut-reference").performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Escape) }

        composeRule.runOnIdle {
            assertTrue("Escape must close the shortcut reference", dismissed)
        }
    }
}
