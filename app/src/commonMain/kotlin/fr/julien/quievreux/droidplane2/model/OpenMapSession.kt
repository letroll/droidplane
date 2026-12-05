package fr.julien.quievreux.droidplane2.model

import fr.julien.quievreux.droidplane2.data.model.Node
import java.io.File

/**
 * Lightweight UI projection of an open mind map tab/entry.
 */
data class OpenMapTabUi(
    val id: String,
    val title: String,
    val isDirty: Boolean = false,
    val isActive: Boolean = false,
)

/**
 * In-memory snapshot of an open mind map session for parallel editing.
 */
data class OpenMapSession(
    val id: String,
    val title: String,
    val filePath: String? = null,
    val fileToSave: File? = null,
    val rootNode: Node? = null,
    val nodeCurrentlyDisplayed: Node? = null,
    val navigationStack: List<String> = emptyList(),
    val canGoBack: Boolean = false,
    val selectedNodeId: String? = null,
    val collapsedNodeIds: Set<String> = emptySet(),
    val isDirty: Boolean = false,
) {
    fun toTabUi(isActive: Boolean): OpenMapTabUi = OpenMapTabUi(
        id = id,
        title = title.ifBlank { "Untitled" },
        isDirty = isDirty,
        isActive = isActive,
    )
}
