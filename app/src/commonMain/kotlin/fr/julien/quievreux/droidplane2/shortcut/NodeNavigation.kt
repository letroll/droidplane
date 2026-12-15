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
 * Sur le racine (feature 023, FR-002) : `Droite` sélectionne le premier enfant de
 * la branche droite, `Gauche` le premier enfant de la branche gauche — même règle
 * de partition que le rendu ([MindMapLayoutEngine.firstLevelChildOnSide]). Un côté
 * vide est un no-op (FR-003). Racine replié : comportement existant préservé —
 * `Droite` déplie (`toggleFold`), `Gauche` est un no-op (research D3).
 *
 * Au premier niveau, `Haut`/`Bas` parcourent les enfants de la même branche dans
 * l'ordre d'affichage (feature 024, FR-001) : pas de saut inter-branche, pas de
 * bouclage, jamais de `toggleFold` (contract branch-iteration.md, INV-1..4).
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
        if (isRoot(selected)) {
            return navigateFromRoot(selected, NavigationDirection.Right, isCollapsed)
        }
        // Branche gauche : les enfants sont à gauche du parent, la flèche droite y va vers le parent.
        return if (isLeftBranch(selected)) {
            navigateToParent(selected)
        } else {
            navigateToChildren(selected, isCollapsed)
        }
    }

    private fun navigateLeft(selected: Node, isCollapsed: (Node) -> Boolean): NavigationResult {
        if (isRoot(selected)) {
            return navigateFromRoot(selected, NavigationDirection.Left, isCollapsed)
        }
        return if (isLeftBranch(selected)) {
            navigateToChildren(selected, isCollapsed)
        } else {
            navigateToParent(selected)
        }
    }

    private fun isRoot(node: Node): Boolean =
        MindMapLayoutEngine.resolveBranchDirection(node) == BranchDirection.ROOT

    /**
     * Navigation sensible au côté depuis le racine (feature 023, FR-002/FR-003) :
     * la flèche vise le premier enfant de la branche de son côté (ordre visuel,
     * même partition que le rendu) ; un côté vide laisse la sélection inchangée
     * (INV-3, aucune repli vers la branche opposée). Racine replié avec enfants :
     * `Droite` déplie (`toggleFold`, comportement existant), `Gauche` est un no-op
     * (la flèche gauche vise le parent, la racine n'en a pas — research D3).
     */
    private fun navigateFromRoot(
        root: Node,
        direction: NavigationDirection,
        isCollapsed: (Node) -> Boolean,
    ): NavigationResult {
        if (root.childNodes.isEmpty()) return NavigationResult(null)
        if (isCollapsed(root)) {
            return if (direction == NavigationDirection.Right) {
                NavigationResult(null, toggleFold = root)
            } else {
                NavigationResult(null)
            }
        }
        val side = if (direction == NavigationDirection.Right) {
            BranchDirection.RIGHT
        } else {
            BranchDirection.LEFT
        }
        return NavigationResult(MindMapLayoutEngine.firstLevelChildOnSide(root, side))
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
        val siblings = verticalSiblings(selected, parent)
        val index = siblings.indexOfFirst { it.id == selected.id }
        if (index <= 0) return NavigationResult(null)
        return NavigationResult(siblings[index - 1])
    }

    private fun navigateDown(selected: Node): NavigationResult {
        val parent = selected.parentNode ?: return NavigationResult(null)
        val siblings = verticalSiblings(selected, parent)
        val index = siblings.indexOfFirst { it.id == selected.id }
        if (index < 0 || index >= siblings.lastIndex) return NavigationResult(null)
        return NavigationResult(siblings[index + 1])
    }

    /**
     * Liste de parcours vertical pour Haut/Bas (features 021/024).
     *
     * Au premier niveau (parent = racine), les enfants de la même branche dans
     * l'ordre d'affichage — partition partagée avec le rendu
     * ([MindMapLayoutEngine.firstLevelChildrenOnSide], contract 024 INV-1) :
     * aucun saut inter-branche, pas de bouclage (index borné → null), jamais de
     * `toggleFold` (INV-4). Aux niveaux ≥ 2, l'ordre documentaire coïncide avec
     * l'ordre d'affichage (recherche D1) : comportement inchangé (FR-005).
     */
    private fun verticalSiblings(selected: Node, parent: Node): List<Node> =
        if (isRoot(parent)) {
            MindMapLayoutEngine.firstLevelChildrenOnSide(
                parent,
                MindMapLayoutEngine.resolveBranchDirection(selected),
            )
        } else {
            parent.childNodes
        }
}
