package fr.julien.quievreux.droidplane2.shortcut

import fr.julien.quievreux.droidplane2.data.model.Node
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NodeNavigationTest {

    private fun node(id: String, parent: Node? = null): Node = Node(
        parentNode = parent,
        id = id,
        numericId = id.hashCode(),
        text = id,
        creationDate = 0L,
        modificationDate = 0L,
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
}
