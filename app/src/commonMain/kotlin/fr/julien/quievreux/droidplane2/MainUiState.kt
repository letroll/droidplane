package fr.julien.quievreux.droidplane2

import fr.julien.quievreux.droidplane2.model.ContentNodeType.Classic
import fr.julien.quievreux.droidplane2.data.model.Node
import fr.julien.quievreux.droidplane2.model.ContentNodeType
import fr.julien.quievreux.droidplane2.model.RecentFile
import fr.julien.quievreux.droidplane2.model.ViewIntentNode
import fr.julien.quievreux.droidplane2.update.GitHubRelease
import fr.julien.quievreux.droidplane2.model.OpenMapTabUi
import java.io.File

data class MainUiState(
    val title: String = "",
    val loading: Boolean = false,
    val leaving: Boolean = false,
    val canGoBack: Boolean = false,
    val nodeCurrentlyDisplayed: Node? = null,
    val error: String = "",
    val errorAction: ErrorAction? = null,
    val snackbarMessage: SnackbarMessage? = null,
    val canUndoDelete: Boolean = false,
    val viewIntentNode: ViewIntentNode? = null,
    val contentNodeType: ContentNodeType = Classic,
    val searchUiState: SearchUiState = SearchUiState(),
    val dialogUiState: DialogUiState = DialogUiState(),
    val navigationStack: List<String> = emptyList(),
    val selectedNodeId: String? = null,
    val collapsedNodeIds: Set<String> = emptySet(),
    val treeVersion: Long = 0L,
    val pendingSaveTempFile: File? = null,
    val openMaps: List<OpenMapTabUi> = emptyList(),
    val activeMapId: String? = null,
) {
    data class SnackbarMessage(
        val message: String,
        val actionLabel: Int? = null,
        val onAction: (() -> Unit)? = null,
        val eventId: Long = System.currentTimeMillis(),
    )

    data class ErrorAction(
        val actionLabel: Int,
        val action: () -> Unit,
    )

    data class SearchUiState(
        val isSearchActive: Boolean = false,
        val searchQuery: String = "",
        val currentResultIndex: Int = 0,
        val totalResults: Int = 0,
        /**
         * Incrémenté à chaque [MainViewModel.search] ; sert de signal d'effet
         * pour focaliser le champ même quand la recherche est déjà active.
         */
        val activationId: Long = 0L,
    )

    data class DialogUiState(
        val dialogType: DialogType = DialogType.None,
        val deferredDialogType: DialogType = DialogType.None,
    )

    sealed class DialogType {
        data object None : DialogType()

        data class AddChildNode(
            val parentNode: Node,
        ) : DialogType()

        data class DeleteConfirmation(
            val node: Node,
            val descendantCount: Int,
            val onConfirm: () -> Unit,
            val onCancel: () -> Unit,
        ) : DialogType()

        data class ExitConfirmation(
            val onConfirm: () -> Unit,
            val onCancel: () -> Unit,
        ) : DialogType()

        data class DiscardConfirmation(
            val onConfirm: () -> Unit,
            val onCancel: () -> Unit,
        ) : DialogType()

        data class OverwriteConfirmation(
            val fileName: String,
            val onConfirm: () -> Unit,
            val onCancel: () -> Unit,
        ) : DialogType()

        data class StartupChooser(
            val recentFiles: List<RecentFile>,
            val onNewMindmap: () -> Unit,
            val onOpenRecent: (RecentFile) -> Unit,
            val onBrowse: () -> Unit,
            val onOpenDemo: () -> Unit,
            val onDismiss: () -> Unit,
        ) : DialogType()

        data class RecentFiles(
            val recentFiles: List<RecentFile>,
            val onOpenRecent: (RecentFile) -> Unit,
            val onNewMindmap: () -> Unit,
            val onBrowse: () -> Unit,
            val onOpenDemo: () -> Unit,
            val onExitApp: () -> Unit,
            val onDismiss: () -> Unit,
        ) : DialogType()

        data class NodePropertiesInspector(
            val node: Node,
            val initialTab: InspectorTab = InspectorTab.CONTENT,
            val parentNode: Node? = null,
            val isNewNode: Boolean = false,
        ) : DialogType()

        data class UpdateAvailable(
            val currentVersion: String,
            val release: GitHubRelease,
            val onDownloadAndInstall: (downloadUrl: String, fileName: String) -> Unit,
            val onViewOnGitHub: (url: String) -> Unit,
            val onDismiss: () -> Unit,
        ) : DialogType()

        /** Référence des raccourcis, générée depuis `ShortcutRegistry`. */
        data object ShortcutReference : DialogType()
    }
}

enum class InspectorTab {
    CONTENT,
    ATTRIBUTES_LINKS,
    STYLING_CLOUD,
    EDGES_CONNECTORS,
    ICONS_MEDIA,
}
