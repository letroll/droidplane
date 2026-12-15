# Phase 1 Data Model: Itération des branches depuis le racine au clavier

**Branch**: `024-branch-iteration` | **Date**: 2026-12-15

Aucune nouvelle entité persistée, aucun schéma, aucune migration : toutes les notions de cette feature sont **dérivées** des données Freeplane existantes, comme pour la feature 023.

## Entités

### 1. Carte mentale (arborescence) — existante, inchangée

Modèle `Node` du module `:data` (sérialisation `.mm` Freeplane). Champs utilisés par la navigation :

| Champ | Rôle dans la feature |
|-------|----------------------|
| `id` | Identité du nœud pour la sélection (`selectedNodeId`) |
| `position` | Attribut Freeplane optionnel (`left`, `top_or_left`, `right`, `bottom_or_right`) — lecture seule, entrée de la partition |
| `childNodes` | Enfants du nœud ; pour le racine, source de la partition gauche/droite |
| `parentNode` | Parent du nœud ; `parentNode == null` ⇔ racine ; `isRoot(selected.parentNode)` ⇔ `selected` est un enfant de premier niveau (research D3) |

**Validation** : aucune règle nouvelle — le modèle existant est utilisé tel quel (principe IV de la constitution).

### 2. Branche (côté gauche/droite) — valeur dérivée, inchangée (023)

Type existant : `BranchDirection` (`ROOT`, `LEFT`, `RIGHT`). Règles de déduction (source de vérité unique : `partitionFirstLevelChildren`, partagé avec le rendu) — identiques à la 023 (data-model 023, entité 2) :

1. `position` ∈ {`left`, `top_or_left`} → **LEFT**
2. `position` ∈ {`right`, `bottom_or_right`} → **RIGHT**
3. `position` absente/inconnue → équilibrage : `rightNeeded = (n + 1) / 2` enfants non assignés d'abord à droite, les suivants à gauche
4. Nœud sans parent → **ROOT**

### 3. Ordre de parcours vertical — valeur dérivée, NOUVELLE notion (cette feature)

Définition : pour un côté donné, la **liste partitionnée complète des enfants de premier niveau du racine**, dans l'ordre d'affichage de la branche (tête → queue : explicites d'abord dans l'ordre documentaire, puis les non assignés équilibrés). Exposed par l'accesseur `firstLevelChildrenOnSide` (research D2) ; `firstLevelChildOnSide` (023) en est la tête.

| Propriété | Valeur |
|-----------|--------|
| Portée | enfants de premier niveau du racine uniquement (D1) |
| Sens | tête = premier affiché (haut de l'écran), queue = dernier affiché |
| Côté vide | liste vide — tout parcours vertical est no-op |
| Branche à un seul enfant | tête et queue à la fois — `Haut` et `Bas` sont no-op |
| Persistance | aucune — recalculée à la volée, coût O(enfants du racine) |

**Invariant** : l'ordre de parcours vertical est **identique** à l'ordre visuel de la branche (FR-004, SC-003) — un seul calcul de partition, jamais dupliqué (INV-1 du contract).

### 4. Sélection clavier — état UI, inchangé

Portée par le ViewModel (`selectedNodeId` dans l'état UI). La navigation est une fonction pure retournant :

| Champ de `NavigationResult` | Effet |
|------------------------------|-------|
| `target: Node?` | Nœud à sélectionner (`null` = sélection inchangée) |
| `toggleFold: Node?` | Nœud à déplier/replier — **jamais émis par le parcours vertical** (D4) |

Les effets passent exclusivement par les intents existants du ViewModel (`selectNode`) via `ShortcutActions` — flux unidirectionnel préservé (principe II).

## Transitions d'état (sélection × flèches haut/bas)

```text
S = racine :
  Haut/Bas → inchangé (no-op existant — hors périmètre, FR-005)

S = enfant de premier niveau, branche DROITE :
  Haut → enfant précédent de la branche droite (ordre d'affichage)
         en tête : inchangé (pas de bouclage)
  Bas  → enfant suivant de la branche droite (ordre d'affichage)
         en queue : inchangé (pas de bouclage, PAS de saut vers la branche gauche)

S = enfant de premier niveau, branche GAUCHE :
  symétrique (Haut/Bas dans la branche gauche, bords = no-op)

S = nœud de niveau ≥ 2 :
  Haut/Bas → ordre documentaire (= ordre d'affichage, research D1) — inchangé [FR-005]

État replié des frères : ne bloque pas la traversée verticale (comportement existant)
```

Cas limites :

- **Racine replié** : ses enfants ne sont rendus ; la sélection ne peut pas y être au premier niveau via le flux clavier (la sélection suit le nœud replié/déplié) — hors périmètre, comportement existant préservé.
- **Carte entièrement sur un seul côté** : le parcours vertical couvre tous les enfants dans l'ordre d'affichage, soit l'ordre documentaire — aucune régression visible (edge case de la spec).

## Persistance

**N/A** — aucune donnée nouvelle stockée ; le côté et l'ordre de parcours sont recalculés à la volée depuis `Node.position` et les règles d'équilibrage existantes du moteur de layout.