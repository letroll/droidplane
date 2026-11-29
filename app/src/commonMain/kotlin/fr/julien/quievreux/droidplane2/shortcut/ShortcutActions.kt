package fr.julien.quievreux.droidplane2.shortcut

import fr.julien.quievreux.droidplane2.InspectorTab
import fr.julien.quievreux.droidplane2.MainUiState.DialogType
import fr.julien.quievreux.droidplane2.MainViewModel
import fr.julien.quievreux.droidplane2.data.model.Node
import fr.julien.quievreux.droidplane2.model.ContextMenuAction
import fr.julien.quievreux.droidplane2.ui.mindmap.MindMapViewportState
import fr.julien.quievreux.droidplane2.shortcut.NavigationDirection
import fr.julien.quievreux.droidplane2.shortcut.NodeNavigation

/** Exécuteur d'une action reconnue par le registre. */
interface ShortcutActions {
    /** Retourne `true` si l'action a été traitée et que l'événement doit être consommé. */
    fun perform(action: ShortcutAction): Boolean
}

/**
 * Actions fournies par chaque UI : elles dépendent d'API de plateforme ou de
 * `CompositionLocal` et ne peuvent pas vivre dans l'exécuteur commun.
 */
data class PlatformShortcutActions(
    val newMindmap: () -> Unit,
    val openFile: () -> Unit,
    val saveFile: () -> Unit,
    val openHelp: () -> Unit,
    val exitApp: () -> Unit,
    val copyText: (String) -> Unit,
)

/**
 * Traduit une [ShortcutAction] en intention existante du [MainViewModel] ou en
 * action de plateforme. Aucune logique métier nouvelle.
 */
class DroidplaneShortcutActions(
    private val viewModel: MainViewModel,
    private val viewportState: MindMapViewportState,
    private val platformActions: PlatformShortcutActions,
) : ShortcutActions {

    override fun perform(action: ShortcutAction): Boolean = when (action) {
        ShortcutAction.ADD_CHILD,
        ShortcutAction.EDIT_NODE,
        ShortcutAction.EDIT_TITLE,
        ShortcutAction.DELETE_NODE,
        ShortcutAction.UNDO_DELETE,
        ShortcutAction.OPEN_LINK,
        ShortcutAction.TOGGLE_FOLD,
        ShortcutAction.NAVIGATE_UP,
        ShortcutAction.NAVIGATE_DOWN,
        ShortcutAction.NAVIGATE_LEFT,
        ShortcutAction.NAVIGATE_RIGHT,
        ShortcutAction.COPY_NODE_TEXT,
        -> performEdit(action)

        ShortcutAction.NEW_MINDMAP,
        ShortcutAction.OPEN_FILE,
        ShortcutAction.SAVE_FILE,
        ShortcutAction.EXIT_APP,
        ShortcutAction.HELP,
        ShortcutAction.SEARCH,
        ShortcutAction.SEARCH_NEXT,
        ShortcutAction.SEARCH_PREVIOUS,
        -> performGlobal(action)

        ShortcutAction.NAVIGATE_BACK,
        ShortcutAction.ZOOM_IN,
        ShortcutAction.ZOOM_OUT,
        -> performView(action)

        ShortcutAction.ESCAPE -> handleEscape()

    }

    private fun performEdit(action: ShortcutAction): Boolean = when (action) {
        ShortcutAction.ADD_CHILD -> withSelectedNode {
            viewModel.onNodeContextMenuClick(ContextMenuAction.AddChildNode(parentNode = it))
        }

        ShortcutAction.EDIT_NODE -> withSelectedNode {
            viewModel.onOpenNodeInspector(it, InspectorTab.CONTENT)
        }

        ShortcutAction.DELETE_NODE -> withSelectedNode { viewModel.onDeleteNode(it) }

        ShortcutAction.UNDO_DELETE -> {
            viewModel.onUndoDelete()
            true
        }

        ShortcutAction.OPEN_LINK -> withSelectedNode {
            viewModel.onNodeContextMenuClick(ContextMenuAction.OpenLink(node = it))
        }

        ShortcutAction.TOGGLE_FOLD -> withSelectedNode { viewModel.toggleNodeCollapse(it) }

        ShortcutAction.NAVIGATE_UP -> withSelectedNode { node ->
            val result = NodeNavigation.navigate(node, NavigationDirection.Up, { n -> viewModel.uiState.value.collapsedNodeIds.contains(n.id) })
            result.target?.let { viewModel.selectNode(it) }
            result.toggleFold?.let { viewModel.toggleNodeCollapse(it) }
        }

        ShortcutAction.NAVIGATE_DOWN -> withSelectedNode { node ->
            val result = NodeNavigation.navigate(node, NavigationDirection.Down, { n -> viewModel.uiState.value.collapsedNodeIds.contains(n.id) })
            result.target?.let { viewModel.selectNode(it) }
            result.toggleFold?.let { viewModel.toggleNodeCollapse(it) }
        }

        ShortcutAction.NAVIGATE_LEFT -> withSelectedNode { node ->
            val result = NodeNavigation.navigate(node, NavigationDirection.Left, { n -> viewModel.uiState.value.collapsedNodeIds.contains(n.id) })
            result.target?.let { viewModel.selectNode(it) }
            result.toggleFold?.let { viewModel.toggleNodeCollapse(it) }
        }

        ShortcutAction.NAVIGATE_RIGHT -> withSelectedNode { node ->
            val result = NodeNavigation.navigate(node, NavigationDirection.Right, { n -> viewModel.uiState.value.collapsedNodeIds.contains(n.id) })
            result.target?.let { viewModel.selectNode(it) }
            result.toggleFold?.let { viewModel.toggleNodeCollapse(it) }
        }

        ShortcutAction.EDIT_TITLE -> withSelectedNode { viewModel.onOpenNodeInspector(it, InspectorTab.CONTENT) }

        ShortcutAction.COPY_NODE_TEXT -> withSelectedNode {
            platformActions.copyText(viewModel.getNodeTextForCopy(it).orEmpty())
        }

        else -> false
    }

    private fun performGlobal(action: ShortcutAction): Boolean = when (action) {
        ShortcutAction.NEW_MINDMAP -> runPlatformAction(platformActions.newMindmap)
        ShortcutAction.OPEN_FILE -> runPlatformAction(platformActions.openFile)
        ShortcutAction.SAVE_FILE -> runPlatformAction(platformActions.saveFile)
        ShortcutAction.EXIT_APP -> runPlatformAction(platformActions.exitApp)
        ShortcutAction.HELP -> runPlatformAction(platformActions.openHelp)
        ShortcutAction.SEARCH -> {
            viewModel.search("")
            true
        }

        ShortcutAction.SEARCH_NEXT -> {
            viewModel.searchNext()
            true
        }

        ShortcutAction.SEARCH_PREVIOUS -> {
            viewModel.searchPrevious()
            true
        }

        else -> false
    }

    private fun performView(action: ShortcutAction): Boolean = when (action) {
        ShortcutAction.NAVIGATE_BACK -> {
            viewModel.navigateUp()
            true
        }

        ShortcutAction.ZOOM_IN -> {
            viewportState.zoomIn()
            true
        }

        ShortcutAction.ZOOM_OUT -> {
            viewportState.zoomOut()
            true
        }

        else -> false
    }

    /**
     * Priorité d'Échap : dialogue ouvert → recherche active → racine.
     */
    private fun handleEscape(): Boolean {
        val state = viewModel.uiState.value
        return when {
            state.dialogUiState.dialogType !is DialogType.None -> {
                viewModel.dismissCurrentDialog()
                true
            }

            state.searchUiState.isSearchActive -> {
                viewModel.onExitSearchMode()
                true
            }

            else -> {
                viewModel.navigateToTop()
                true
            }
        }
    }

    private fun selectedNode(): Node? = viewModel.uiState.value.selectedNodeId
        ?.let(viewModel::getNodeByID)

    private fun withSelectedNode(block: (Node) -> Unit): Boolean {
        val node = selectedNode() ?: return false
        block(node)
        return true
    }

    private fun runPlatformAction(block: () -> Unit): Boolean {
        block()
        return true
    }
}
