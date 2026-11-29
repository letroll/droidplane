# Phase 1 — Data Model : Raccourcis clavier compatibles Freeplane

**Feature**: `020-freeplane-keyboard-shortcuts` | **Date**: 2026-11-29

Ce modèle décrit les entités **de présentation** introduites par la fonctionnalité. Aucune entité du domaine Freeplane (`Node`, `NodeManager`, format `.mm`) n'est modifiée.

---

## 1. `ShortcutAction`

Enumération des actions adressables par un raccourci. Chaque valeur correspond à une action **déjà existante** de Droidplane.

| Valeur | Action existante réutilisée | Catégorie |
|---|---|---|
| `NEW_MINDMAP` | `MainViewModel.onNewMindmapRequested()` / action plateforme | Fichiers |
| `OPEN_FILE` | `pickAndOpenFile()` / `openFileLauncher` | Fichiers |
| `SAVE_FILE` | `launchSaveFile()` + flux `pendingSaveTempFile` | Fichiers |
| `EXIT_APP` | `onExitRequested()` → transition `leaving` | Fichiers |
| `HELP` | `onHelpDemoRequested()` / carte de démonstration | Aide |
| `ADD_CHILD` | `ContextMenuAction.AddChildNode(parentNode)` | Édition |
| `EDIT_NODE` | `onOpenNodeInspector(node, CONTENT)` | Édition |
| `DELETE_NODE` | `onDeleteNode(node)` | Édition |
| `UNDO_DELETE` | `onUndoDelete()` | Édition |
| `OPEN_LINK` | `ContextMenuAction.OpenLink(node)` | Édition |
| `TOGGLE_FOLD` | `toggleNodeCollapse(node)` | Édition |
| `COPY_NODE_TEXT` | `getNodeTextForCopy(node)` + presse-papiers | Édition |
| `SEARCH` | `search("")` + focus du champ | Recherche |
| `SEARCH_NEXT` | `searchNext()` | Recherche |
| `SEARCH_PREVIOUS` | `searchPrevious()` | Recherche |
| `ESCAPE` | `dismissCurrentDialog()` → `onExitSearchMode()` → `navigateToTop()` | Navigation |
| `NAVIGATE_BACK` | `navigateUp()` | Navigation |
| `ZOOM_IN` | `MindMapViewportState.zoomIn()` | Affichage |
| `ZOOM_OUT` | `MindMapViewportState.zoomOut()` | Affichage |
| `SHOW_SHORTCUT_REFERENCE` | `setDialogState(ShortcutReference)` (non lié à une touche) | Aide |

**Règles** :
- Aucune valeur ne doit introduire une action métier nouvelle (contrainte de périmètre de la spec).
- `SHOW_SHORTCUT_REFERENCE` n'apparaît pas dans les liaisons clavier mais peut être déclenchée par le menu.

---

## 2. `KeyCombination`

Combinaison normalisée, indépendante de la plateforme.

| Champ | Type | Contrainte |
|---|---|---|
| `key` | `androidx.compose.ui.input.key.Key` | Touche principale (jamais un modificateur seul) |
| `ctrl` | `Boolean` | `true` ⇒ `Ctrl` ou `Cmd` (`Meta`) accepté |
| `shift` | `Boolean` | `true` ⇒ `Maj` requis |
| `alt` | `Boolean` | `true` ⇒ `Alt` requis |

**Règles de validation** :
- `key` ne peut pas être `Key.CtrlLeft`, `Key.CtrlRight`, `Key.ShiftLeft`, `Key.ShiftRight`, `Key.AltLeft`, `Key.AltRight`, `Key.MetaLeft`, `Key.MetaRight`.
- Une combinaison est unique au sein d'une même `ShortcutScope` (voir §5).
- L'égalité est structurelle (data class) ; les modificateurs non déclarés doivent être **absents** au moment de l'appui (ex. `Ctrl+S` ne doit pas se déclencher avec `Ctrl+Maj+S`).

---

## 3. `ShortcutScope`

| Valeur | Hôte | Touches concernées | Focus requis |
|---|---|---|---|
| `MAP` | Enveloppe focusable du canevas (`onPreviewKeyEvent`) | Touches simples et combinaisons agissant sur le nœud | Canevas ou carte de nœud focalisée |
| `GLOBAL` | Racine `Scaffold` (`onKeyEvent`) | Commandes applicatives | Un descendant quelconque focalisé |

**Règles** :
- Une touche simple (`Tab`, `Insert`, `F2`, `Suppr`, `Espace`, `Échap`) ne peut pas être déclarée en `GLOBAL`.
- `Échap` peut exister dans les deux portées : la version `MAP` agit sur le canevas, la version `GLOBAL` sert de secours quand le focus est dans la barre supérieure ; la première rencontrée consomme l'événement.

---

## 4. `ShortcutContext`

Instantané immuable de l'état nécessaire pour activer ou non une liaison.

| Champ | Type | Source | Rôle |
|---|---|---|---|
| `hasMap` | `Boolean` | `getRootNode() != null` | Désactive l'édition sans carte |
| `hasSelection` | `Boolean` | `selectedNodeId != null` | Désactive les actions sur nœud |
| `selectedNodeIsRoot` | `Boolean` | `node.parentNode == null` | Interdit `Suppr` sur la racine |
| `selectedNodeHasLink` | `Boolean` | `node.link != null` | Active `Ctrl+Entrée` |
| `canUndoDelete` | `Boolean` | `uiState.canUndoDelete` | Active `Ctrl+Z` |
| `isSearchActive` | `Boolean` | `searchUiState.isSearchActive` | Active `Ctrl+G`/`Ctrl+Maj+G`, priorité de `Échap` |
| `isDialogOpen` | `Boolean` | `dialogUiState.dialogType !is None` | Priorité de `Échap`, désactivation globale |

**Règles** :
- Le contexte est recalculé à chaque recomposition à partir de l'état `StateFlow` du ViewModel ; il ne stocke aucun objet `Node` (uniquement des booléens dérivés) pour rester léger et testable.
- `hasMap == false` ⇒ toutes les liaisons `MAP` sont désactivées ; seules `NEW_MINDMAP`, `OPEN_FILE`, `HELP` et `EXIT_APP` restent possibles en `GLOBAL`.

---

## 5. `ShortcutBinding`

Liaison déclarative entre une combinaison et une action.

| Champ | Type | Contrainte |
|---|---|---|
| `combination` | `KeyCombination` | Unique par `(scope)` |
| `action` | `ShortcutAction` | Doit avoir un exécuteur |
| `scope` | `ShortcutScope` | `MAP` ou `GLOBAL` |
| `category` | `ShortcutCategory` | `FILES`, `EDIT`, `SEARCH`, `NAVIGATION`, `VIEW`, `HELP` |
| `enabledWhen` | `(ShortcutContext) -> Boolean` | Pur, sans effet de bord, évalué après le match |
| `freeplaneLabel` | `String?` | Libellé Freeplane d'origine pour la référence (facultatif) |

**Règles de validation** :
- `enabledWhen` doit être total (retourne `false` plutôt que lever une exception) pour tout contexte.
- Une liaison `MAP` autre que `ESCAPE` doit exiger `hasMap && hasSelection` (sauf `ADD_CHILD`, qui peut cibler le nœud affiché, et `ZOOM_*`, qui ne dépend que de `hasMap`).
- Les liaisons destructives (`DELETE_NODE`) doivent exiger `!selectedNodeIsRoot`.
- `OPEN_LINK` doit exiger `selectedNodeHasLink`.
- `UNDO_DELETE` doit exiger `canUndoDelete`.

---

## 5 bis. `PlatformShortcutActions`

Actions fournies par chaque UI, car elles dépendent d'API de plateforme ou de `CompositionLocal`.

| Champ | Type | Rôle |
|---|---|---|
| `newMindmap` | `() -> Unit` | Nouvelle carte via l'action existante |
| `openFile` | `() -> Unit` | Sélecteur de fichier (SAF Android / `FileDialog` desktop) |
| `saveFile` | `() -> Unit` | Flux d'enregistrement existant |
| `openHelp` | `() -> Unit` | Carte de démonstration |
| `exitApp` | `() -> Unit` | Demande de sortie (délègue à `onExitRequested()`) |
| `copyText` | `(String) -> Unit` | Écrit dans `LocalClipboardManager` depuis la portée composable |

**Règle** : `copyText` est construit dans la portée composable (où `LocalClipboardManager` est disponible) et injecté dans l'exécuteur, qui reste une classe pure non composable.

---

## 6. `MindMapViewportState`

État d'affichage du canevas, hissé hors de `MindMapCanvasScreen`.

| Champ | Type | Valeur initiale | Contrainte |
|---|---|---|---|
| `zoom` | `Float` (`mutableFloatStateOf`) | `1.0f` | Toujours dans `[0.25, 3.0]` |
| `panOffset` | `Offset` (`mutableStateOf`) | `Offset.Zero` | Aucune |

| Méthode | Effet | Règle |
|---|---|---|
| `zoomIn(step = 0.25f)` | `zoom = (zoom + step).coerceIn(MIN, MAX)` | Idempotent à la borne haute |
| `zoomOut(step = 0.25f)` | `zoom = (zoom - step).coerceIn(MIN, MAX)` | Idempotent à la borne basse |
| `applyGesture(panDelta, zoomChange)` | `zoom = (zoom * zoomChange).coerceIn(...)` ; `panOffset += panDelta` | Reproduit exactement le comportement actuel de `detectTransformGestures` |
| `reset()` | `zoom = 1.0f` ; `panOffset = Offset.Zero` | Utilisé par le double-tap et éventuellement `Ctrl+0` (hors périmètre) |

**Invariants** :
- `zoom` est toujours fini et borné.
- Un zoom clavier ne modifie jamais `panOffset` (le centre de l'écran reste stable, comme le `graphicsLayer` existant).
- L'état survit aux recompositions ; il est recréé à chaque nouvelle instance d'UI (rotation Android incluse), ce qui est acceptable.

---

## 7. `SearchUiState` (extension)

| Champ ajouté | Type | Valeur initiale | Rôle |
|---|---|---|---|
| `activationId` | `Long` | `0L` | Incrémenté à chaque `search()` ; déclenche le focus du champ |

**Règle** : `activationId` ne décroît jamais et n'est pas réinitialisé par `onExitSearchMode()` ; il sert uniquement de signal d'effet.

---

## 8. `DialogType.ShortcutReference` (extension)

| Champ | Type | Rôle |
|---|---|---|
| — | `data object` | Aucun paramètre ; le contenu est lu depuis `ShortcutRegistry` |

**Règle** : `dismissCurrentDialog()` traite ce type comme `setDialogState(None)`.

---

## 9. Relations

```text
ShortcutRegistry 1 ── * ShortcutBinding
ShortcutBinding  * ── 1 ShortcutAction
ShortcutBinding  * ── 1 KeyCombination
ShortcutBinding  * ── 1 ShortcutScope
ShortcutBinding  * ── 1 ShortcutCategory
ShortcutMatcher  ──utilise──> ShortcutRegistry + ShortcutContext
ShortcutHost     ──utilise──> ShortcutMatcher + ShortcutActions
ShortcutActions  ──délègue──> MainViewModel + MindMapViewportState + PlatformShortcutActions
ShortcutReferenceDialog ──lit──> ShortcutRegistry
```

---

## 10. Transitions d'état (Échap)

```text
[Échap]
  ├─ dialogue ouvert ──────────────> dismissCurrentDialog() ──> None
  ├─ recherche active ─────────────> onExitSearchMode() ──> isSearchActive = false
  └─ sinon ────────────────────────> navigateToTop() ──> nodeCurrentlyDisplayed = racine
```

**Règle** : une seule transition par appui ; l'événement est consommé.

---

## 11. Règles de validation transverses

1. **Unicité** : `(combination, scope)` unique dans le registre (test `ShortcutRegistryTest`).
2. **Complétude** : toute valeur de `ShortcutAction` liée possède une branche d'exécution dans `DroidplaneShortcutActions` (test + `when` exhaustif Kotlin).
3. **Cohérence de portée** : aucune touche simple en `GLOBAL` (test).
4. **Cohérence Freeplane** : chaque liaison P1/P2 du tableau de la spec existe dans le registre avec la même combinaison (test de conformité).
5. **Sûreté** : `enabledWhen` ne lève jamais d'exception pour un contexte vide (test paramétré sur toutes les liaisons).
6. **Bornes** : `zoom` reste dans `[0.25, 3.0]` après toute séquence d'opérations (test de propriété Kotest).
