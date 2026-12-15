# Quickstart: Validation de l'itération des branches depuis le racine

**Branch**: `024-branch-iteration` | **Date**: 2026-12-15

Guide de validation end-to-end. Références : [contract](./contracts/branch-iteration.md) (comportement attendu), [data-model](./data-model.md) (entités dérivées), [plan](./plan.md) (emports de code), [contract 023](../023-cross-branch-nav/contracts/keyboard-navigation.md) (racine et gauche/droite, inchangés).

## Prérequis

- JDK 21, wrapper Gradle du projet.
- Branche `024-branch-iteration` (stackée sur `023-cross-branch-nav` — `firstLevelChildOnSide`, `resolveBranchDirection`, `isRoot` doivent exister : research.md, « Dépendance d'application »).

## Validation automatisée

```bash
# Ciblage rapide sur la navigation uniquement
./gradlew :app:desktopTest --tests "*.NodeNavigationTest"

# Suite complète desktop (baseline post-023 : 211 tests par cible, + nouveaux tests 024)
./gradlew :app:desktopTest

# Même code commonTest, cible Android
./gradlew :app:testDebugUnitTest
```

**Résultat attendu** : 100 % verts sur les deux cibles (SC-004). Les tests couvrent le contract `contracts/branch-iteration.md` : parcours dans la branche (carte mixte explicites/non assignés), bords de branche (no-op, pas de saut inter-branche), branche à un seul enfant, niveau ≥ 2 inchangé, racine inchangé (023). Le test `downSelectsNextSibling` est mis à jour conformément à research D5.

## Validation manuelle (application desktop)

```bash
./gradlew :app:run
```

Ouvrir la carte de validation (réutilisable de la 023 : `/tmp/opencode/feature-023-validation/carte-mixte.mm` — racine avec enfants `[L1(gauche), R1(droite), U1, U2, U3]`, partition affichée : droite = `[R1, U1, U2]`, gauche = `[L1, U3]`). Cliquer sur un nœud pour le sélectionner (pas de champ de saisie focalisé), utiliser les flèches du clavier.

### Scénario A — Atteindre tout enfant d'une branche depuis le racine (US1, SC-001)

1. Sélectionner le racine → `Flèche gauche` → **`L1`** (tête de la branche gauche — comportement 023).
2. Appuyer sur `Flèche bas` → **`U3`** (deuxième enfant affiché de la branche gauche).
3. Sélectionner le racine → `Flèche droite` → `R1` → `Flèche bas` → `U1` → `Flèche bas` → `U2`.

**Attendu** : tout enfant de premier niveau est atteint en 1 + (position dans la branche) pressions, sans pointeur.

### Scénario B — Bords de branche, pas de saut inter-branche (US2, SC-002)

1. Sélection `L1` → `Flèche haut` → **la sélection reste sur `L1`** (pas de bouclage vers la queue).
2. Sélection `U3` → `Flèche bas` → **la sélection reste sur `U3`** (pas de saut vers la branche droite — c'est l'écart corrigé : avant la feature, `Bas` depuis `L1` allait sur `R1`).
3. Sélection `U2` (queue de la branche droite) → `Flèche bas` → **la sélection reste sur `U2`**.

### Scénario C — Cohérence avec l'affichage (SC-003, FR-004)

1. Sur la carte mixte, vérifier que chaque pression `Haut`/`Bas` sélectionne **le nœud affiché immédiatement au-dessus/au-dessous** dans la même branche — y compris `U3`, enfant équilibré automatiquement à gauche (aucune position explicite).

### Scénario D — Non-régression (FR-005, SC-004)

1. Sur un nœud profond (niveau ≥ 2) : `Haut`/`Bas` (frères) → comportement identique à l'état actuel.
2. Sur le racine : `Haut`/`Bas` → no-op ; `Gauche`/`Droite` → comportement 023 inchangé (premier enfant de la branche de la flèche).
3. Carte dont une branche n'a qu'un seul enfant de premier niveau : `Haut` et `Bas` depuis cet enfant → no-op.

### Scénario E — Texte d'aide (FR-006)

1. Ouvrir l'aide des raccourcis clavier (EN puis FR) → les lignes « navigate up/down » décrivent le parcours **dans la même branche, dans l'ordre d'affichage**.

## Critères de succès

| Critère | Scénario |
|---------|----------|
| SC-001 — tout enfant atteignable en 1 + position pressions, les deux branches | A |
| SC-002 — 0 saut inter-branche, bords = sélection inchangée | B |
| SC-003 — sélection = nœud affiché juste au-dessus/au-dessous (y compris équilibrés) | C |
| SC-004 — suites 021/023 + nouveaux tests 100 % verts, non-régression | D + Validation automatisée |

> **Validation manuelle (2026-12-15)** : SC-001, SC-002 et SC-003 validés par le mainteneur sur l'application desktop (carte `carte-mixte.mm`, scénarios A à E). SC-004 validé automatiquement : 218/218 tests verts sur `desktopTest` et `testDebugUnitTest` (baseline 211 + 7 nouveaux tests 024).