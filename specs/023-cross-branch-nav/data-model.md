# Phase 1 Data Model: Traversée des branches via le racine au clavier

**Branch**: `023-cross-branch-nav` | **Date**: 2026-12-15

Aucune nouvelle entité persistée, aucun schéma, aucune migration : toutes les notions de cette feature sont **dérivées** des données Freeplane existantes.

## Entités

### 1. Carte mentale (arborescence) — existante, inchangée

Modèle `Node` du module `:data` (sérialisation `.mm` Freeplane). Champs utilisés par la navigation :

| Champ | Rôle dans la feature |
|-------|----------------------|
| `id` | Identité du nœud pour la sélection (`selectedNodeId`) |
| `position` | Attribut Freeplane optionnel (`left`, `top_or_left`, `right`, `bottom_or_right`) — entrée de la déduction du côté |
| `childNodes` | Enfants du nœud ; pour le racine, source de la partition gauche/droite |
| `parentNode` | Parent du nœud ; `null` ⇔ racine |

**Validation** : aucune règle nouvelle — le modèle existant est utilisé tel quel (FR-004, principe IV de la constitution).

### 2. Branche (côté gauche/droite) — valeur dérivée, non persistée

Type existant : `BranchDirection` (`ROOT`, `LEFT`, `RIGHT`, `ui/mindmap/MindMapLayoutEngine.kt`).

Règles de déduction (source de vérité unique : `partitionFirstLevelChildren`, partagé avec le rendu) :

1. `position` ∈ {`left`, `top_or_left`} → **LEFT**
2. `position` ∈ {`right`, `bottom_or_right`} → **RIGHT**
3. `position` absente/inconnue → équilibrage automatique des enfants non assignés du racine : `rightNeeded = (n + 1) / 2` enfants d'abord à droite, les suivants à gauche
4. Nœud sans parent → **ROOT**

**Invariants** :
- Le côté calculé pour la navigation est **identique** à celui du rendu (FR-004, SC-003) — un seul calcul, jamais dupliqué (research D2).
- Aucune écriture : la déduction est refaite à la volée, coût O(enfants du racine) par pression de flèche.

### 3. Premier enfant d'une branche — valeur dérivée

Définition : **tête de la liste partitionnée du côté demandé** — soit l'ordre visuel de la branche à l'écran (explicites d'abord dans l'ordre documentaire, puis les non assignés équilibrés). C'est la cible de FR-002.

Cas limites :
- Côté vide (aucun enfant de ce côté) → pas de cible (FR-003).
- Racine replié → les enfants ne sont pas rendus ; pas de cible, le dépliage passe par `toggleFold` (research D3).

### 4. Sélection clavier — état UI, inchangé

Portée par le ViewModel (`selectedNodeId` dans l'état UI). La navigation est une fonction pure retournant :

| Champ de `NavigationResult` | Effet |
|------------------------------|-------|
| `target: Node?` | Nœud à sélectionner (`null` = sélection inchangée) |
| `toggleFold: Node?` | Nœud à déplier/replier (intent `toggleNodeCollapse`) |

Les effets passent exclusivement par les intents existants du ViewModel (`selectNode`, `toggleNodeCollapse`) via `ShortcutActions` — flux unidirectionnel préservé (principe II).

## Transitions d'état (sélection × flèche gauche/droite)

```text
S = racine, déplié :
  Droite → premier enfant branche droite (sinon : inchangé)
  Gauche → premier enfant branche gauche (sinon : inchangé)

S = racine, replié (avec enfants) :
  Droite → toggleFold(racine), sélection inchangée          [existant — dépliage]
  Gauche → sélection inchangée (no-op)                      [existant]

S = racine, sans enfant :
  Droite/Gauche → inchangé                                   [existant]

S = enfant de premier niveau, branche droite :
  Droite → premier enfant / déplier (sinon inchangé)         [existant]
  Gauche → parent (= racine)                                 [existant]

S = enfant de premier niveau, branche gauche :
  Droite → parent (= racine)                                 [existant]
  Gauche → premier enfant / déplier (sinon inchangé)         [existant]

S = nœud de niveau ≥ 2 : inchangé dans tous les cas          [FR-005]
S = quelconque, Haut/Bas : inchangé                           [hors périmètre]
```

## Persistance

**N/A** — aucune donnée nouvelle stockée ; le côté et le « premier enfant » sont recalculés à la volée depuis `Node.position` et les règles d'équilibrage existantes.
