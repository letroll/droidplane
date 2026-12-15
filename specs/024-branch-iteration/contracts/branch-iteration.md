# Contract: Navigation clavier — flèches haut/bas au premier niveau (itération des branches)

**Branch**: `024-branch-iteration` | **Date**: 2026-12-15

Contrat comportemental de `NodeNavigation.navigate(selected, direction, isCollapsed) → NavigationResult` pour les flèches `Haut`/`Bas`. Étend le contrat de la feature 023 (`contracts/keyboard-navigation.md`, qui régit le racine et les flèches gauche/droite) sans le modifier. Source de vérité pour les tests et la validation manuelle (quickstart.md).

## Table de comportement

| Nœud sélectionné | Flèche | Résultat (`NavigationResult`) | Exigence |
|------------------|--------|-------------------------------|----------|
| Enfant de 1er niveau, branche **droite**, non tête | `Haut` | `target` = enfant précédent de la branche droite (ordre d'affichage) | FR-001 |
| Enfant de 1er niveau, branche **droite**, **tête** | `Haut` | `target = null`, `toggleFold = null` — sélection inchangée (pas de bouclage) | FR-003 |
| Enfant de 1er niveau, branche **droite**, non queue | `Bas` | `target` = enfant suivant de la branche droite (ordre d'affichage) | FR-001 |
| Enfant de 1er niveau, branche **droite**, **queue** | `Bas` | `target = null` — sélection inchangée (**pas de saut vers la branche gauche**) | FR-003 |
| Enfant de 1er niveau, branche **gauche** | `Haut`/`Bas` | symétrique aux lignes ci-dessus dans la branche gauche | FR-001/FR-003 |
| Enfant de 1er niveau, branche à **un seul enfant** | `Haut`/`Bas` | `target = null` (tête et queue à la fois) | Edge case « branche à un seul enfant » |
| Racine | `Haut`/`Bas` | `target = null` — no-op (comportement existant) | FR-005 |
| Nœud de niveau ≥ 2 | `Haut`/`Bas` | ordre documentaire (= ordre d'affichage, research D1) — inchangé | FR-005 |
| Quelconque | `Gauche`/`Droite` | régi par le contrat 023 (`keyboard-navigation.md`) — inchangé | FR-005 |

`toggleFold` est **toujours `null`** pour `Haut`/`Bas` (le parcours vertical ne déplie jamais — D4).

## Séquence de référence — atteinte de tout enfant d'une branche (SC-001)

```text
racine --Gauche--> L1 (tête branche gauche) --Bas--> U3 (2e enfant gauche)
racine --Droite--> R1 (tête branche droite) --Bas--> U1 --Bas--> U2
```

Tout enfant de premier niveau est atteint en **1 + (position dans sa branche)** pressions (FR-002). Exemple carte mixte : racine avec enfants `[L1(gauche), R1(droite), U1, U2, U3]` → droite = `[R1, U1, U2]`, gauche = `[L1, U3]`.

## Invariants

- **INV-1 — Cohérence rendu/navigation** : l'ordre de parcours vertical est la liste partitionnée du côté (`partitionFirstLevelChildren` via `MindMapLayoutEngine`) — la même que le rendu et que le contrat 023 ; la sélection atterrit toujours sur le nœud affiché immédiatement au-dessus/au-dessous dans la même branche, y compris pour les enfants équilibrés automatiquement (FR-004, SC-003).
- **INV-2 — Pas de saut inter-branche** : `Haut`/`Bas` au premier niveau ne sélectionnent jamais un enfant de l'autre branche (SC-002) ; le franchissement inter-branche reste via le racine (contrat 023, 2 pressions).
- **INV-3 — Pas de bouclage** : en tête ou en queue de branche, la sélection reste inchangée (FR-004 de la 021 « sans bouclage », FR-003).
- **INV-4 — Pureté / UDF** : `navigate` est pur (aucune mutation de l'arbre, aucun accès UI) ; les effets passent par les intents du ViewModel (`selectNode`) via `ShortcutActions` (principe constitution II) ; le parcours vertical n'émet jamais de `toggleFold`.
- **INV-5 — Non-régression** : le racine (horizontal 023, vertical no-op), les nœuds de niveau ≥ 2 (ordre documentaire) et la garde « champ de saisie focalisé » (021) sont inchangés (FR-005, SC-004). Les tests existants validés par research D5 sont conservés tels quels.
- **INV-6 — Garde saisie** : la navigation fléchée ne se déclenche pas quand un champ de saisie a le focus (garde existante de la feature 021, préservée — hors périmètre de `NodeNavigation`).
- **INV-7 — Frères repliés** : la traversée verticale n'est pas bloquée par l'état replié des frères (comportement existant — edge case de la spec).

## Aide raccourcis (FR-006)

Les textes d'aide EN/FR (`shortcut_navigate_up` / `shortcut_navigate_down`) DOIVENT décrire le parcours **dans la même branche, dans l'ordre d'affichage** (valable au premier niveau comme aux niveaux ≥ 2, où les frères partagent tous la même branche). Proposition (formulation exacte figée en phase tasks) :

| Chaîne | EN | FR |
|--------|----|----|
| `shortcut_navigate_up` | Previous node in the branch (display order) | Nœud précédent de la branche (ordre d'affichage) |
| `shortcut_navigate_down` | Next node in the branch (display order) | Nœud suivant de la branche (ordre d'affichage) |