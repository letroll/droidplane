package fr.julien.quievreux.droidplane2.shortcut

import fr.julien.quievreux.droidplane2.data.model.Node
import fr.julien.quievreux.droidplane2.ui.mindmap.BranchDirection
import fr.julien.quievreux.droidplane2.ui.mindmap.MindMapLayoutEngine

/**
 * Direction de navigation au clavier dans l'arbre.
 */
enum class NavigationDirection {
    Up,
    Down,
    Left,
    Right,
}

/**
 * Résultat d'une tentative de navigation.
 *
 * @property target nœud à sélectionner, ou null si aucun déplacement n'est possible.
 * @property collapse si non null, le nœud à replier/déplier en conséquence.
 */
data class NavigationResult(
    val target: Node?,
    val toggleFold: Node? = null,
)

/**
 * Logique pure de déplacement dans l'arbre, indépendante de Compose.
 *
 * La correspondance des flèches gauche/droite dépend du côté du nœud sélectionné
 * par rapport au racine (sémantique Freeplane) : sur une branche gauche, les
 * enfants sont dessinés à gauche du parent, donc `Gauche` va vers les enfants et
 * `Droite` va vers le parent (comportement inversé par rapport aux branches
 * droites). Le côté est résolu par [MindMapLayoutEngine.resolveBranchDirection],
 * partagée avec le moteur de layout pour rester cohérente avec le rendu.
 *
 * @param isCollapsed indique si un nœud est actuellement replié.
 */
object NodeNavigation {

    fun navigate(
        selected: Node,
        direction: NavigationDirection,
        isCollapsed: (Node) -> Boolean = { false },
    ): NavigationResult {
        return when (direction) {
            NavigationDirection.Right -> navigateRight(selected, isCollapsed)
            NavigationDirection.Left -> navigateLeft(selected, isCollapsed)
            NavigationDirection.Up -> navigateUp(selected)
            NavigationDirection.Down -> navigateDown(selected)
        }
    }

    private fun navigateRight(selected: Node, isCollapsed: (Node) -> Boolean): NavigationResult {
        // Branche gauche : les enfants sont à gauche du parent, la flèche droite y va vers le parent.
        return if (isLeftBranch(selected)) {
            navigateToParent(selected)
        } else {
            navigateToChildren(selected, isCollapsed)
        }
    }

    private fun navigateLeft(selected: Node, isCollapsed: (Node) -> Boolean): NavigationResult {
        return if (isLeftBranch(selected)) {
            navigateToChildren(selected, isCollapsed)
        } else {
            navigateToParent(selected)
        }
    }

    private fun isLeftBranch(node: Node): Boolean =
        MindMapLayoutEngine.resolveBranchDirection(node) == BranchDirection.LEFT

    private fun navigateToChildren(selected: Node, isCollapsed: (Node) -> Boolean): NavigationResult {
        val children = selected.childNodes
        if (children.isEmpty()) return NavigationResult(null)
        if (isCollapsed(selected)) {
            // déplier le nœud courant
            return NavigationResult(null, toggleFold = selected)
        }
        return NavigationResult(children.firstOrNull())
    }

    private fun navigateToParent(selected: Node): NavigationResult {
        val parent = selected.parentNode
        if (parent != null) {
            return NavigationResult(parent)
        }
        return NavigationResult(null)
    }

    private fun navigateUp(selected: Node): NavigationResult {
        val parent = selected.parentNode ?: return NavigationResult(null)
        val siblings = parent.childNodes
        val index = siblings.indexOfFirst { it.id == selected.id }
        if (index <= 0) return NavigationResult(null)
        return NavigationResult(siblings[index - 1])
    }

    private fun navigateDown(selected: Node): NavigationResult {
        val parent = selected.parentNode ?: return NavigationResult(null)
        val siblings = parent.childNodes
        val index = siblings.indexOfFirst { it.id == selected.id }
        if (index < 0 || index >= siblings.lastIndex) return NavigationResult(null)
        return NavigationResult(siblings[index + 1])
    }
}
