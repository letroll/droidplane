package fr.julien.quievreux.droidplane2.shortcut

import fr.julien.quievreux.droidplane2.data.model.Node
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NodeNavigationTest {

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

    @Test
    fun rightSelectsFirstChildWhenExpanded() {
        val root = node("root")
        val child1 = node("c1", parent = root)
        val child2 = node("c2", parent = root)
        attach(root, child1, child2)

        val result = NodeNavigation.navigate(root, NavigationDirection.Right) { false }
        assertEquals(child1, result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun rightExpandsWhenCollapsed() {
        val root = node("root")
        val child1 = node("c1", parent = root)
        attach(root, child1)

        val result = NodeNavigation.navigate(root, NavigationDirection.Right) { true }
        assertEquals(null, result.target)
        assertEquals(root, result.toggleFold)
    }

    @Test
    fun rightReturnsNullWhenNoChildren() {
        val leaf = node("leaf")
        val result = NodeNavigation.navigate(leaf, NavigationDirection.Right) { false }
        assertNull(result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun leftGoesToParent() {
        val root = node("root")
        val child = node("child", parent = root)
        attach(root, child)

        val result = NodeNavigation.navigate(child, NavigationDirection.Left) { false }
        assertEquals(root, result.target)
    }

    @Test
    fun leftGoesToParentWhenExpandedWithChildren() {
        val root = node("root")
        val parent = node("parent", parent = root)
        val child = node("c1", parent = parent)
        attach(root, parent)
        attach(parent, child)

        val result = NodeNavigation.navigate(parent, NavigationDirection.Left) { false }
        assertEquals(root, result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun leftReturnsNullAtRootWithChildren() {
        val root = node("root")
        val child = node("c1", parent = root)
        attach(root, child)

        val result = NodeNavigation.navigate(root, NavigationDirection.Left) { false }
        assertNull(result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun leftReturnsNullAtRootWithoutChildren() {
        val root = node("root")
        val result = NodeNavigation.navigate(root, NavigationDirection.Left) { false }
        assertNull(result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun upSelectsPreviousSibling() {
        val root = node("root")
        val c1 = node("c1", parent = root)
        val c2 = node("c2", parent = root)
        val c3 = node("c3", parent = root)
        attach(root, c1, c2, c3)

        val result = NodeNavigation.navigate(c2, NavigationDirection.Up)
        assertEquals(c1, result.target)
    }

    @Test
    fun upReturnsNullForFirstSibling() {
        val root = node("root")
        val c1 = node("c1", parent = root)
        val c2 = node("c2", parent = root)
        attach(root, c1, c2)

        val result = NodeNavigation.navigate(c1, NavigationDirection.Up)
        assertNull(result.target)
    }

    @Test
    fun downSelectsNextSibling() {
        val root = node("root")
        val c1 = node("c1", parent = root)
        val c2 = node("c2", parent = root)
        val c3 = node("c3", parent = root)
        attach(root, c1, c2, c3)

        val result = NodeNavigation.navigate(c2, NavigationDirection.Down)
        assertEquals(c3, result.target)
    }

    @Test
    fun downReturnsNullForLastSibling() {
        val root = node("root")
        val c1 = node("c1", parent = root)
        val c2 = node("c2", parent = root)
        attach(root, c1, c2)

        val result = NodeNavigation.navigate(c2, NavigationDirection.Down)
        assertNull(result.target)
    }

    @Test
    fun upDownReturnNullAtRoot() {
        val root = node("root")
        assertNull(NodeNavigation.navigate(root, NavigationDirection.Up).target)
        assertNull(NodeNavigation.navigate(root, NavigationDirection.Down).target)
    }

    // --- Branches gauches : flèches gauche/droite inversées (bug keyboard-nav-arrows-inverted) ---

    @Test
    fun rightOnLeftBranchGoesToParent() {
        val root = node("root")
        val leftChild = node("left", parent = root, position = "left")
        attach(root, leftChild)

        val result = NodeNavigation.navigate(leftChild, NavigationDirection.Right) { false }
        assertEquals(root, result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun leftOnLeftBranchSelectsFirstChild() {
        val root = node("root")
        val leftChild = node("left", parent = root, position = "top_or_left")
        val grandChild = node("g1", parent = leftChild)
        attach(root, leftChild)
        attach(leftChild, grandChild)

        val result = NodeNavigation.navigate(leftChild, NavigationDirection.Left) { false }
        assertEquals(grandChild, result.target)
        assertEquals(null, result.toggleFold)
    }

    @Test
    fun leftOnLeftBranchExpandsWhenCollapsed() {
        val root = node("root")
        val leftChild = node("left", parent = root, position = "left")
        val grandChild = node("g1", parent = leftChild)
        attach(root, leftChild)
        attach(leftChild, grandChild)

        val result = NodeNavigation.navigate(leftChild, NavigationDirection.Left) { true }
        assertNull(result.target)
        assertEquals(leftChild, result.toggleFold)
    }

    @Test
    fun leftBranchSubtreeKeepsInvertedMapping() {
        val root = node("root")
        val leftChild = node("left", parent = root, position = "left")
        val mid = node("mid", parent = leftChild)
        val deep = node("deep", parent = mid)
        attach(root, leftChild)
        attach(leftChild, mid)
        attach(mid, deep)

        // Toute la sous-arborescence gauche hérite du côté inversé.
        assertEquals(deep, NodeNavigation.navigate(mid, NavigationDirection.Left).target)
        assertEquals(leftChild, NodeNavigation.navigate(mid, NavigationDirection.Right).target)
        assertEquals(mid, NodeNavigation.navigate(deep, NavigationDirection.Right).target)
        assertNull(NodeNavigation.navigate(deep, NavigationDirection.Left).target)
    }

    @Test
    fun unassignedChildBalancedToLeftInvertsArrows() {
        // 3 enfants sans position : le layout équilibre les 2 premiers à droite, le dernier à gauche.
        val root = node("root")
        val c1 = node("c1", parent = root)
        val c2 = node("c2", parent = root)
        val c3 = node("c3", parent = root)
        attach(root, c1, c2, c3)
        val c3Child = node("c3a", parent = c3)
        attach(c3, c3Child)

        // c3 est équilibré à gauche par le layout → inversion.
        assertEquals(c3Child, NodeNavigation.navigate(c3, NavigationDirection.Left).target)
        assertEquals(root, NodeNavigation.navigate(c3, NavigationDirection.Right).target)

        // c1 est équilibré à droite → convention normale conservée.
        val c1Child = node("c1a", parent = c1)
        attach(c1, c1Child)
        assertEquals(c1Child, NodeNavigation.navigate(c1, NavigationDirection.Right).target)
        assertEquals(root, NodeNavigation.navigate(c1, NavigationDirection.Left).target)
    }

    @Test
    fun rootKeepsCurrentBehaviorWithLeftBranches() {
        val root = node("root")
        val left = node("left", parent = root, position = "left")
        val right = node("right", parent = root, position = "right")
        attach(root, left, right)

        assertEquals(left, NodeNavigation.navigate(root, NavigationDirection.Right).target)
        assertNull(NodeNavigation.navigate(root, NavigationDirection.Left).target)
    }
}
