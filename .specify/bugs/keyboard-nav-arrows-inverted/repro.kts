// Reproduction exécutable du scénario de l'assessment (bug keyboard-nav-arrows-inverted)
// contre les classes de production compilées (app + data, cible desktop).
// Usage: kotlinc -script repro.kts -cp "<app-classes>:<data-classes>[:<core-classes>]"
import fr.julien.quievreux.droidplane2.data.model.Node
import fr.julien.quievreux.droidplane2.shortcut.NavigationDirection
import fr.julien.quievreux.droidplane2.shortcut.NodeNavigation
import fr.julien.quievreux.droidplane2.ui.mindmap.MindMapLayoutEngine

fun mk(id: String, parent: Node?, position: String? = null): Node {
    val n = Node(
        parentNode = parent,
        id = id,
        numericId = id.hashCode(),
        text = id,
        creationDate = 0L,
        modificationDate = 0L,
        position = position,
    )
    parent?.childNodes?.add(n)
    return n
}

var failures = 0
fun check(label: String, actual: String?, expected: String?) {
    val ok = actual == expected
    if (!ok) failures++
    println("${if (ok) "PASS" else "FAIL"} | $label | obtenu=$actual attendu=$expected")
}

fun targetOf(n: Node, d: NavigationDirection): String? =
    NodeNavigation.navigate(n, d) { false }.target?.id

println("== Scénario 1 : branche gauche explicite (POSITION=\"left\") ==")
val root = mk("root", null)
val left = mk("left", root, "left")
val grandChild = mk("g1", left)
check("côté de 'left'", MindMapLayoutEngine.resolveBranchDirection(left).name, "LEFT")
check("Droite sur 'left' -> parent", targetOf(left, NavigationDirection.Right), "root")
check("Gauche sur 'left' -> premier enfant", targetOf(left, NavigationDirection.Left), "g1")
check("Droite sur 'g1' (descendant) -> parent", targetOf(grandChild, NavigationDirection.Right), "left")
check("Gauche sur 'g1' (sans enfant) -> null", targetOf(grandChild, NavigationDirection.Left), null)

println("== Scénario 2 : enfants sans position, équilibrage automatique du layout ==")
val root2 = mk("root2", null)
val a = mk("a", root2)
mk("b", root2)
val c = mk("c", root2)
mk("a1", a)
mk("c1", c)
check("côté de 'c' (3e non assigné -> gauche)", MindMapLayoutEngine.resolveBranchDirection(c).name, "LEFT")
check("Droite sur 'c' -> parent", targetOf(c, NavigationDirection.Right), "root2")
check("Gauche sur 'c' -> enfant", targetOf(c, NavigationDirection.Left), "c1")
check("côté de 'a' (1er non assigné -> droite)", MindMapLayoutEngine.resolveBranchDirection(a).name, "RIGHT")
check("Droite sur 'a' -> enfant", targetOf(a, NavigationDirection.Right), "a1")
check("Gauche sur 'a' -> parent", targetOf(a, NavigationDirection.Left), "root2")

println("== Scénario 3 : racine — comportement actuel conservé ==")
check("Droite sur racine -> premier enfant", targetOf(root, NavigationDirection.Right), "left")
check("Gauche sur racine -> null", targetOf(root, NavigationDirection.Left), null)

println()
if (failures == 0) {
    println("REPRO OK : tous les comportements vérifiés sont conformes au correctif (0 échec).")
} else {
    println("REPRO ÉCHEC : $failures comportement(s) non conforme(s).")
}