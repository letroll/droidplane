# Contract: Navigation clavier — flèches gauche/droite

**Branch**: `023-cross-branch-nav` | **Date**: 2026-12-15

Contrat comportemental de `NodeNavigation.navigate(selected, direction, isCollapsed) → NavigationResult` pour les flèches gauche/droite. Source de vérité pour les tests et la validation manuelle (quickstart.md).

## Table de comportement

| Nœud sélectionné | Flèche | Résultat (`NavigationResult`) | Exigence |
|------------------|--------|-------------------------------|----------|
| Racine, déplié, a des enfants à droite | `Droite` | `target` = premier enfant de la branche droite (ordre visuel) | FR-002 |
| Racine, déplié, a des enfants à gauche | `Gauche` | `target` = premier enfant de la branche gauche (ordre visuel) | FR-002 |
| Racine, déplié, côté cible **vide** | `Droite`/`Gauche` | `target = null`, `toggleFold = null` — sélection inchangée | FR-003 |
| Racine, replié (avec enfants) | `Droite` | `toggleFold` = racine, `target = null` (dépliage — comportement existant) | Edge case « Racine replié » |
| Racine, replié (avec enfants) | `Gauche` | `target` = null, `toggleFold` = null — no-op (comportement existant : la flèche gauche vise le parent, la racine n'en a pas) | Edge case « Racine replié » |
| Racine, sans enfant | `Droite`/`Gauche` | `target = null` — inchangé | US2 |
| Enfant de 1er niveau, branche **droite** | `Droite` | Premier enfant / déplier si replié ; sinon inchangé | FR-005 (existant) |
| Enfant de 1er niveau, branche **droite** | `Gauche` | `target` = parent (= racine) | FR-001 (existant) |
| Enfant de 1er niveau, branche **gauche** | `Droite` | `target` = parent (= racine) | FR-001 (existant) |
| Enfant de 1er niveau, branche **gauche** | `Gauche` | Premier enfant / déplier si replié ; sinon inchangé | FR-005 (existant) |
| Nœud de niveau ≥ 2 | toutes flèches | Inchangé (comportement 021 + correctif bug préservé) | FR-005 |
| Quelconque | `Haut`/`Bas` | Inchangé | hors périmètre |

## Séquence de référence — traversée inter-branche (SC-001)

```text
Enfant branche gauche --Droite--> racine --Droite--> premier enfant branche droite
Enfant branche droite --Gauche--> racine --Gauche--> premier enfant branche gauche
```

Exactement **2 pressions** dans les deux sens.

## Invariants

- **INV-1 — Cohérence rendu/navigation** : le côté d'un nœud et le « premier enfant d'un côté » sont calculés par la même règle que l'affichage (`partitionFirstLevelChildren` via `MindMapLayoutEngine`) ; la sélection ne peut jamais atterrir sur un nœud rendu de l'autre côté (FR-004, SC-003).
- **INV-2 — Pas de nœud invisible** : la navigation ne sélectionne jamais un nœud non rendu (enfants d'un racine replié → dépliage via `toggleFold`, jamais de sélection) (research D3).
- **INV-3 — Côté vide = no-op** : aucune repli automatique vers la branche opposée, aucun effet de bord (FR-003, SC-002).
- **INV-4 — Pureté / UDF** : `navigate` est pur (aucune mutation de l'arbre, aucun accès UI) ; les effets passent par les intents du ViewModel (`selectNode`, `toggleNodeCollapse`) via `ShortcutActions` (principe constitution II).
- **INV-5 — Non-régression** : pour tout nœud ayant un parent, le résultat est identique à l'état post-correctif `keyboard-nav-arrows-inverted` (FR-005, SC-004).
- **INV-6 — Garde saisie** : la navigation fléchée ne se déclenche pas quand un champ de saisie a le focus (garde existante de la feature 021, préservée — hors périmètre de `NodeNavigation`).

## Aide raccourcis (FR-006)

Les textes d'aide EN/FR (`shortcut_navigate_left` / `shortcut_navigate_right`) DOIVENT décrire : branche gauche → `Gauche` enfants / `Droite` parent ; branche droite → `Droite` enfants / `Gauche` parent ; **sur le racine** : `Droite` → premier enfant de la branche droite, `Gauche` → premier enfant de la branche gauche (inchangé si le côté est vide).
