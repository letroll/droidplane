# Phase 1 — Data Model : Navigation et édition des nœuds au clavier

**Feature**: `021-node-keyboard-navigation` | **Date**: 2026-11-29

Aucune entité du domaine Freeplane n'est modifiée. Les entités ci-dessous sont des états de présentation.

## 1. `NodeNavigation` (fonction pure)

Calcule le nœud cible à partir du nœud sélectionné et de la touche fléchée.

| Entrée | Type | Description |
|---|---|---|
| `selected` | Node | Nœud actuellement sélectionné |
| `direction` | `NavigationDirection` | `Up`, `Down`, `Left`, `Right` |
| `isCollapsed` | (Node) -> Boolean | Indique si un nœud est replié |

| Sortie | Type | Description |
|---|---|---|
| cible | Node? | Nœud à sélectionner, ou null si aucun déplacement possible |
| sideEffect | `FoldToggle?` | Replier/déplier si la flèche agit sur le pliage |

### Règles
- `Right` : si le nœud a des enfants et est déplié → premier enfant ; si replié → déplier (sideEffect) ; sinon null.
- `Left` : si le nœud a un parent → parent ; si le nœud est déplié avec des enfants → replier (sideEffect) ; sinon null.
- `Up` : frère précédent dans `parent.childNodes`, ou null si premier.
- `Down` : frère suivant dans `parent.childNodes`, ou null si dernier.
- Un nœud replié masque ses descendants : la navigation ne les atteint pas.

## 2. `NavigationDirection`

Enum : `Up`, `Down`, `Left`, `Right`.

## 3. `TitleEditingState` (état UI local)

| Champ | Type | Description |
|---|---|---|
| `isEditing` | Boolean | Mode édition actif |
| `nodeId` | String? | Nœud en cours d'édition |
| `text` | String | Texte en cours de saisie |
| `isNewNode` | Boolean | True si ajout d'un nouveau nœud |

### Transitions
- `startEdit(node)` : isEditing=true, nodeId=node.id, text=node.text, isNewNode=false, focus à la fin.
- `startAdd(parent)` : isEditing=true, nodeId=null, text="", isNewNode=true, focus vide.
- `commit()` : si text non vide → mettre à jour/créer le nœud ; isEditing=false.
- `cancel()` : isEditing=false, aucun changement.

## 4. `DialogKeyboardState`

Pas de nouvel état : réutilise `DialogType` existant. La navigabilité est assurée par les composants Compose standard. `Échap` appelle `dismissCurrentDialog()` existant.
