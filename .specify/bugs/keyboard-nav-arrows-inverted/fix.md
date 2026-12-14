# Bug Fix: Navigation clavier — flèches gauche/droite inversées sur les branches à gauche du racine

- **Slug**: keyboard-nav-arrows-inverted
- **Fixed**: 2026-12-14
- **Assessment**: ./assessment.md
- **Status**: applied

## Summary

La navigation clavier est désormais sensible au côté du nœud sélectionné : sur une branche gauche du racine, `Gauche` va vers les enfants (ou déplie) et `Droite` vers le parent, conformément à la sémantique Freeplane. Le côté est résolu par une nouvelle fonction `MindMapLayoutEngine.resolveBranchDirection` qui réutilise la **même** partition (`partitionFirstLevelChildren`) que le moteur de layout — aucune duplication, cohérence garantie avec le rendu. Racine et branches droites conservent le comportement existant.

## Changes

| File | Change | Notes |
|------|--------|-------|
| `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapLayoutEngine.kt` | added | `resolveBranchDirection(node)` : remonte la chaîne `parentNode` jusqu'au racine, retrouve l'ancêtre de premier niveau, applique `partitionFirstLevelChildren` (inchangée, toujours privée). Retourne `ROOT` si le nœud est le racine. |
| `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` | modified | `navigateRight`/`navigateLeft` permutent les cibles quand le côté est `LEFT` ; corps extraits dans `navigateToChildren`/`navigateToParent` (sémantique inchangée : enfants vides → null avant le check replié) ; helper `isLeftBranch`. KDoc mise à jour. |
| `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` | modified + added tests | Helper `node()` accepte `position` ; 6 nouveaux tests (voir ci-dessous). Les 12 tests existants passent inchangés (ils couvrent la non-régression branche droite/racine). |
| `specs/021-node-keyboard-navigation/spec.md` | modified | FR-002/FR-003 rendues conditionnelles au côté du nœud (branches droites/racine vs branches gauches). |
| `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/res/AppRes.kt` | modified | 4 textes d'aide EN/FR (`shortcut_navigate_left`/`shortcut_navigate_right`) précisant l'inversion sur branches gauches. |

**Non touchés** (contrairement à la liste « Files likely to change » de l'assessment) : `ShortcutActions.kt`, `MainViewModel.kt`, `MindMapCanvasScreen.kt` — aucune plomberie n'est nécessaire car le côté est résolu dans `NodeNavigation` elle-même (voir Déviations).

## Diff Highlights

```kotlin
// MindMapLayoutEngine.kt — nouvelle fonction (partition partagée avec computeLayout)
fun resolveBranchDirection(node: Node): BranchDirection {
    var current = node
    var firstLevelAncestor: Node? = null
    while (true) {
        val parent = current.parentNode ?: break
        firstLevelAncestor = current
        current = parent
    }
    val ancestor = firstLevelAncestor ?: return BranchDirection.ROOT
    val (leftChildren, rightChildren) = partitionFirstLevelChildren(current.childNodes)
    return if (leftChildren.any { it.id == ancestor.id }) BranchDirection.LEFT else BranchDirection.RIGHT
}
```

```kotlin
// NodeNavigation.kt — permutation des flèches sur branche gauche
private fun navigateRight(selected: Node, isCollapsed: (Node) -> Boolean): NavigationResult {
    // Branche gauche : les enfants sont à gauche du parent, la flèche droite y va vers le parent.
    return if (isLeftBranch(selected)) navigateToParent(selected) else navigateToChildren(selected, isCollapsed)
}

private fun navigateLeft(selected: Node, isCollapsed: (Node) -> Boolean): NavigationResult {
    return if (isLeftBranch(selected)) navigateToChildren(selected, isCollapsed) else navigateToParent(selected)
}
```

## Tests Added or Updated

- `NodeNavigationTest.kt::rightOnLeftBranchGoesToParent` — branche gauche (`position="left"`) : `Droite` → parent.
- `NodeNavigationTest.kt::leftOnLeftBranchSelectsFirstChild` — branche gauche (`position="top_or_left"`) : `Gauche` → premier enfant.
- `NodeNavigationTest.kt::leftOnLeftBranchExpandsWhenCollapsed` — branche gauche repliée : `Gauche` → déplier (`toggleFold`).
- `NodeNavigationTest.kt::leftBranchSubtreeKeepsInvertedMapping` — descendants d'une branche gauche héritent du côté inversé.
- `NodeNavigationTest.kt::unassignedChildBalancedToLeftInvertsArrows` — enfant sans `position` équilibré à gauche par le layout (3 enfants non assignés : 2 à droite, 1 à gauche) : même inversion ; l'enfant équilibré à droite conserve la convention normale.
- `NodeNavigationTest.kt::rootKeepsCurrentBehaviorWithLeftBranches` — racine avec branches gauches et droites : comportement actuel conservé.

## Local Verification

- `./gradlew :app:desktopTest --tests "...NodeNavigationTest" --tests "...MindMapLayoutEngineTest"` → première exécution : 1 échec (`leftOnLeftBranchExpandsWhenCollapsed`, défaut de scénario dans le test lui-même : nœud replié sans enfant — la sémantique d'origine renvoie null avant le check replié, préservée à l'identique) ; test corrigé → 18/18 + 13/13 verts.
- `./gradlew :app:desktopTest` (suite complète desktop) → **206 tests, 0 failure, 0 error** (19 classes, résultats frais du 2026-12-14 23:50:21, après toutes les modifications).
- `grep` des anciennes chaînes d'aide dans les tests → aucune assertion dépendante de ces textes.
- Manual checks : aucun (nécessiterait de lancer l'app desktop avec une carte à branche gauche ; la logique est couverte par les tests unitaires purs).

## Deviations from Assessment

1. **Approche retenue : variante de l'option 2 sans duplication.** L'assessment privilégiait l'option 1 (exposer le `branchDirection` du layout via `MainViewModel`/callback), avec l'option 2 (recalcul depuis l'arbre) comme alternative pénalisée par la duplication. La section « Risks » autorisait explicitement « extraire la logique de partition dans une fonction partagée » : c'est ce qui a été fait — `resolveBranchDirection` vit dans `MindMapLayoutEngine` et réutilise `partitionFirstLevelChildren` privée. Conséquence : `ShortcutActions.kt`, `MainViewModel.kt` et `MindMapCanvasScreen.kt` (listés « likely to change ») restent inchangés, le diff est plus petit et le risque de désynchronisation rendu/navigation est éliminé par le partage de la fonction.
2. **Question ouverte « Gauche sur nœud replié d'une branche gauche »** : tranchée pour « déplier » (sémantique Freeplane, symétrique du comportement branche droite). À confirmer par l'utilisateur si un autre comportement est souhaité.
3. **Spec** : seuls FR-002/FR-003 (les exigences normatives citées par l'assessment) ont été mis à jour ; les acceptance scenarios 1–2 (lignes 23-24) décrivent encore la convention inconditionnelle — voir Follow-ups.

## Follow-ups

- Mettre à jour les acceptance scenarios 1–2 de `specs/021-node-keyboard-navigation/spec.md` (lignes 23-24) pour refléter la sémantique conditionnelle au côté.
- `navigateUp`/`navigateDown` parcourent toujours `parent.childNodes` dans l'ordre brut, pas l'ordre visuel issu de la partition gauche/droite (signalé dans l'assessment, hors périmètre) — ticket séparé si le rendu vertical sur carte mixte gêne.
- Vérification manuelle recommandée : carte desktop avec une branche gauche explicite (drag & drop) et une carte avec enfants non assignés équilibrés automatiquement ; le code étant dans `commonMain`, valider également sur Android.
- Confirmer avec l'utilisateur le comportement « déplier » retenu pour `Gauche` sur nœud replié d'une branche gauche (voir Déviation 2).