package fr.julien.quievreux.droidplane2.shortcut

import fr.julien.quievreux.droidplane2.core.testutils.KStringSpec
import fr.julien.quievreux.droidplane2.data.model.Node
import io.kotest.matchers.shouldBe

/**
 * Tests de la navigation clavier dans l'arbre ([NodeNavigation]).
 *
 * Couvre le contract `specs/023-cross-branch-nav/contracts/keyboard-navigation.md`
 * (racine sensible au côté : FR-002/FR-003, feature 023) et la non-régression des
 * branches gauche/droite (feature 021 + correctif keyboard-nav-arrows-inverted, FR-005).
 * Framework : Kotest (constitution III, research D6 révisée) — migration 1:1 depuis
 * kotlin.test pour les tests existants (T004).
 */
class NodeNavigationTest : KStringSpec() {

    private fun node(id: String, parent: Node? = null, position: String? = null): Node = Node(
        parentNode = parent,
        id = id,
        numericId = id.hashCode(),
        text = id,
        creationDate = 0L,
        modificationDate = 0L,
        position = position,
    )

    private fun attach(parent: Node, vararg children: Node): Node {
        children.forEach { parent.childNodes.add(it) }
        return parent
    }

    init {
        // --- Tests existants migrés 1:1 depuis kotlin.test (T004, sémantique inchangée) ---

        "rightSelectsFirstChildWhenExpanded" {
            val root = node("root")
            val child1 = node("c1", parent = root)
            val child2 = node("c2", parent = root)
            attach(root, child1, child2)

            val result = NodeNavigation.navigate(root, NavigationDirection.Right) { false }
            result.target shouldBe child1
            result.toggleFold shouldBe null
        }

        "rightExpandsWhenCollapsed" {
            val root = node("root")
            val child1 = node("c1", parent = root)
            attach(root, child1)

            val result = NodeNavigation.navigate(root, NavigationDirection.Right) { true }
            result.target shouldBe null
            result.toggleFold shouldBe root
        }

        // Conserver tel quel (T004) : racine sans enfant → null, toujours valide.
        "rightReturnsNullWhenNoChildren" {
            val leaf = node("leaf")
            val result = NodeNavigation.navigate(leaf, NavigationDirection.Right) { false }
            result.target shouldBe null
            result.toggleFold shouldBe null
        }

        "leftGoesToParent" {
            val root = node("root")
            val child = node("child", parent = root)
            attach(root, child)

            val result = NodeNavigation.navigate(child, NavigationDirection.Left) { false }
            result.target shouldBe root
        }

        "leftGoesToParentWhenExpandedWithChildren" {
            val root = node("root")
            val parent = node("parent", parent = root)
            val child = node("c1", parent = parent)
            attach(root, parent)
            attach(parent, child)

            val result = NodeNavigation.navigate(parent, NavigationDirection.Left) { false }
            result.target shouldBe root
            result.toggleFold shouldBe null
        }

        "leftReturnsNullAtRootWithoutChildren" {
            val root = node("root")
            val result = NodeNavigation.navigate(root, NavigationDirection.Left) { false }
            result.target shouldBe null
            result.toggleFold shouldBe null
        }

        "upSelectsPreviousSibling" {
            val root = node("root")
            val c1 = node("c1", parent = root)
            val c2 = node("c2", parent = root)
            val c3 = node("c3", parent = root)
            attach(root, c1, c2, c3)

            val result = NodeNavigation.navigate(c2, NavigationDirection.Up)
            result.target shouldBe c1
        }

        "upReturnsNullForFirstSibling" {
            val root = node("root")
            val c1 = node("c1", parent = root)
            val c2 = node("c2", parent = root)
            attach(root, c1, c2)

            val result = NodeNavigation.navigate(c1, NavigationDirection.Up)
            result.target shouldBe null
        }

        "downSelectsNextSibling" {
            val root = node("root")
            val c1 = node("c1", parent = root)
            val c2 = node("c2", parent = root)
            val c3 = node("c3", parent = root)
            attach(root, c1, c2, c3)

            val result = NodeNavigation.navigate(c2, NavigationDirection.Down)
            result.target shouldBe c3
        }

        "downReturnsNullForLastSibling" {
            val root = node("root")
            val c1 = node("c1", parent = root)
            val c2 = node("c2", parent = root)
            attach(root, c1, c2)

            val result = NodeNavigation.navigate(c2, NavigationDirection.Down)
            result.target shouldBe null
        }

        "upDownReturnNullAtRoot" {
            val root = node("root")
            NodeNavigation.navigate(root, NavigationDirection.Up).target shouldBe null
            NodeNavigation.navigate(root, NavigationDirection.Down).target shouldBe null
        }

        // --- Branches gauches : flèches gauche/droite inversées (bug keyboard-nav-arrows-inverted) ---

        "rightOnLeftBranchGoesToParent" {
            val root = node("root")
            val leftChild = node("left", parent = root, position = "left")
            attach(root, leftChild)

            val result = NodeNavigation.navigate(leftChild, NavigationDirection.Right) { false }
            result.target shouldBe root
            result.toggleFold shouldBe null
        }

        "leftOnLeftBranchSelectsFirstChild" {
            val root = node("root")
            val leftChild = node("left", parent = root, position = "top_or_left")
            val grandChild = node("g1", parent = leftChild)
            attach(root, leftChild)
            attach(leftChild, grandChild)

            val result = NodeNavigation.navigate(leftChild, NavigationDirection.Left) { false }
            result.target shouldBe grandChild
            result.toggleFold shouldBe null
        }

        "leftOnLeftBranchExpandsWhenCollapsed" {
            val root = node("root")
            val leftChild = node("left", parent = root, position = "left")
            val grandChild = node("g1", parent = leftChild)
            attach(root, leftChild)
            attach(leftChild, grandChild)

            val result = NodeNavigation.navigate(leftChild, NavigationDirection.Left) { true }
            result.target shouldBe null
            result.toggleFold shouldBe leftChild
        }

        "leftBranchSubtreeKeepsInvertedMapping" {
            val root = node("root")
            val leftChild = node("left", parent = root, position = "left")
            val mid = node("mid", parent = leftChild)
            val deep = node("deep", parent = mid)
            attach(root, leftChild)
            attach(leftChild, mid)
            attach(mid, deep)

            // Toute la sous-arborescence gauche hérite du côté inversé.
            NodeNavigation.navigate(mid, NavigationDirection.Left).target shouldBe deep
            NodeNavigation.navigate(mid, NavigationDirection.Right).target shouldBe leftChild
            NodeNavigation.navigate(deep, NavigationDirection.Right).target shouldBe mid
            NodeNavigation.navigate(deep, NavigationDirection.Left).target shouldBe null
        }

        "unassignedChildBalancedToLeftInvertsArrows" {
            // 3 enfants sans position : le layout équilibre les 2 premiers à droite, le dernier à gauche.
            val root = node("root")
            val c1 = node("c1", parent = root)
            val c2 = node("c2", parent = root)
            val c3 = node("c3", parent = root)
            attach(root, c1, c2, c3)
            val c3Child = node("c3a", parent = c3)
            attach(c3, c3Child)

            // c3 est équilibré à gauche par le layout → inversion.
            NodeNavigation.navigate(c3, NavigationDirection.Left).target shouldBe c3Child
            NodeNavigation.navigate(c3, NavigationDirection.Right).target shouldBe root

            // c1 est équilibré à droite → convention normale conservée.
            val c1Child = node("c1a", parent = c1)
            attach(c1, c1Child)
            NodeNavigation.navigate(c1, NavigationDirection.Right).target shouldBe c1Child
            NodeNavigation.navigate(c1, NavigationDirection.Left).target shouldBe root
        }

        // --- Racine sensible au côté (feature 023, FR-002) : anciens tests du comportement racine mis à jour (T004) ---

        // Remplace rootKeepsCurrentBehaviorWithLeftBranches (ancien comportement : Droite → premier enfant
        // documentaire, Gauche → null). Nouvelle sémantique : chaque flèche vise la branche de son côté.
        "rootSelectsFirstChildOfPressedSideBranch" {
            val root = node("root")
            val left1 = node("l1", parent = root, position = "left")
            val right1 = node("r1", parent = root, position = "right")
            val left2 = node("l2", parent = root, position = "left")
            val right2 = node("r2", parent = root, position = "right")
            attach(root, left1, right1, left2, right2)

            NodeNavigation.navigate(root, NavigationDirection.Right) { false }.target shouldBe right1
            NodeNavigation.navigate(root, NavigationDirection.Left) { false }.target shouldBe left1
        }

        // Remplace leftReturnsNullAtRootWithChildren (ancien comportement : Gauche → null sur la racine).
        // Nouvelle sémantique : Gauche depuis le racine → premier enfant de la branche gauche.
        "leftAtRootSelectsFirstLeftChild" {
            val root = node("root")
            val leftChild = node("left", parent = root, position = "left")
            attach(root, leftChild)

            val result = NodeNavigation.navigate(root, NavigationDirection.Left) { false }
            result.target shouldBe leftChild
            result.toggleFold shouldBe null
        }

        // --- Nouveaux tests du contract (T003) ---

        // Enfants sans position : équilibrage rightNeeded = (n+1)/2, les premiers à droite (research D2).
        "rootUnassignedChildrenBalancedRightFirst" {
            val root = node("root")
            val c1 = node("c1", parent = root)
            val c2 = node("c2", parent = root)
            val c3 = node("c3", parent = root)
            attach(root, c1, c2, c3)

            // rightNeeded = 2 → droite = [c1, c2], gauche = [c3].
            NodeNavigation.navigate(root, NavigationDirection.Right) { false }.target shouldBe c1
            NodeNavigation.navigate(root, NavigationDirection.Left) { false }.target shouldBe c3
        }

        // Ordre visuel mixte : la cible est la tête de la liste partitionnée (explicites d'abord),
        // pas le premier dans l'ordre documentaire brut (research D2, contract INV-1).
        "rootSideTargetIsPartitionedHeadNotDocumentOrder" {
            val root = node("root")
            val u1 = node("u1", parent = root)
            val u2 = node("u2", parent = root)
            val explicitLeft = node("l1", parent = root, position = "left")
            attach(root, u1, u2, explicitLeft)

            // rightNeeded = 2 → droite = [u1, u2], gauche = [l1].
            // Premier gauche « documentaire » parmi les non assignés = u2, mais la tête de la
            // branche gauche affichée est l1 (explicite) — c'est la cible attendue.
            NodeNavigation.navigate(root, NavigationDirection.Left) { false }.target shouldBe explicitLeft
            NodeNavigation.navigate(root, NavigationDirection.Right) { false }.target shouldBe u1
        }

        // Racine repliée avec enfants (edge case, research D3) : comportement existant préservé.
        // Droite → dépliage (toggleFold) ; Gauche → no-op (la flèche gauche vise le parent, absent).
        "collapsedRootRightExpandsAndLeftIsNoOp" {
            val root = node("root")
            val child = node("c1", parent = root)
            attach(root, child)
            val isCollapsed: (Node) -> Boolean = { it.id == root.id }

            val right = NodeNavigation.navigate(root, NavigationDirection.Right, isCollapsed)
            right.target shouldBe null
            right.toggleFold shouldBe root

            val left = NodeNavigation.navigate(root, NavigationDirection.Left, isCollapsed)
            left.target shouldBe null
            left.toggleFold shouldBe null
        }

        // --- Cas limites US2 : côté cible vide (FR-003, contract INV-3) ---

        // Tous les enfants à droite → Gauche depuis le racine : no-op, sans repli vers la branche droite.
        "rootWithAllChildrenOnRightLeftArrowIsNoOp" {
            val root = node("root")
            val r1 = node("r1", parent = root, position = "right")
            val r2 = node("r2", parent = root, position = "right")
            attach(root, r1, r2)

            val result = NodeNavigation.navigate(root, NavigationDirection.Left) { false }
            result.target shouldBe null
            result.toggleFold shouldBe null
        }

        // Racine sans enfant → les deux flèches sont des no-ops (contract : « Racine, sans enfant »).
        "rootWithoutChildrenBothArrowsAreNoOps" {
            val root = node("root")

            val left = NodeNavigation.navigate(root, NavigationDirection.Left) { false }
            left.target shouldBe null
            left.toggleFold shouldBe null

            val right = NodeNavigation.navigate(root, NavigationDirection.Right) { false }
            right.target shouldBe null
            right.toggleFold shouldBe null
        }
    }
}