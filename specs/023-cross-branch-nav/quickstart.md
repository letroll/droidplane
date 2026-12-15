# Quickstart: Validation de la traversée des branches via le racine

**Branch**: `023-cross-branch-nav` | **Date**: 2026-12-15

Guide de validation end-to-end. Références : [contract](./contracts/keyboard-navigation.md) (comportement attendu), [data-model](./data-model.md) (entités dérivées), [plan](./plan.md) (emports de code).

## Prérequis

- JDK 21, wrapper Gradle du projet.
- Branche `023-cross-branch-nav` avec le correctif `keyboard-nav-arrows-inverted` **commité** (prérequis : `resolveBranchDirection` n'existe que dans cet arbre — research.md, « Dépendance d'application »).

## Validation automatisée

```bash
# Suite complète desktop (baseline : 206 tests au 2026-12-15, + nouveaux tests 023)
./gradlew :app:desktopTest

# Même code commonTest, cible Android
./gradlew :app:testDebugUnitTest

# Ciblage rapide sur la navigation uniquement
./gradlew :app:desktopTest --tests "*.NodeNavigationTest"
```

**Résultat attendu** : 100 % verts sur les deux cibles (SC-004). Les tests couvrent le contract `contracts/keyboard-navigation.md` : racine dépliée par côté, côté vide, racine replié, enfants non assignés (équilibrage), ordre visuel mixte explicites/non assignés.

## Validation manuelle (application desktop)

```bash
./gradlew :app:run
```

Ouvrir une carte mentale, cliquer sur un nœud pour le sélectionner (pas de champ de saisie focalisé), utiliser les flèches du clavier.

### Scénario A — Traversée inter-branche (SC-001, contract « Séquence de référence »)

Carte : racine avec au moins un enfant de chaque branche (positions explicites `left`/`right` et/ou enfants sans position).

1. Sélectionner un enfant de la branche **gauche** → appuyer sur `Flèche droite` → **la sélection passe sur le racine** (pression 1).
2. Appuyer de nouveau sur `Flèche droite` → **la sélection passe sur le premier enfant de la branche droite** (pression 2).
3. Symétriquement depuis un enfant de la branche **droite** : `Gauche` → racine → `Gauche` → premier enfant de la branche gauche.

**Attendu** : exactement 2 pressions par parcours, dans les deux sens.

### Scénario B — Côté cible vide (SC-002, FR-003)

1. Carte dont **tous** les enfants du racine sont à droite : sélectionner le racine → `Flèche gauche` → **la sélection reste sur le racine** (aucun déplacement vers la branche droite).
2. Carte du racine **sans enfant** : `Flèche gauche` et `Flèche droite` → sélection inchangée, aucun effet de bord.

### Scénario C — Cohérence avec l'affichage (SC-003, FR-004)

Carte mixte : enfants avec positions explicites des deux côtés + enfants sans position (équilibrage automatique).

1. Sélectionner le racine → `Flèche droite` → le nœud sélectionné est **celui qui apparaît en premier à l'écran dans la branche droite** (idem `Flèche gauche` pour la branche gauche), y compris pour les enfants équilibrés automatiquement.

### Scénario D — Racine replié (edge case)

1. Replier le racine (commande dédiée) → `Flèche droite` → **le racine se déplie**, la sélection reste sur le racine (comportement existant, inchangé).
2. Replier le racine → `Flèche gauche` → **no-op** : la sélection reste sur le racine (comportement existant, inchangé — la sélection par côté ne s'applique que racine déplié, research D3).

### Scénario E — Non-régression (FR-005)

1. Sur un nœud profond (niveau ≥ 2) : flèches haut/bas (frères), gauche/droite (parent/enfants) → comportement identique à l'état actuel.
2. Sur un enfant de branche gauche : `Droite` → parent ; `Gauche` → enfants. Inchangé.

### Scénario F — Texte d'aide (FR-006)

1. Ouvrir l'aide des raccourcis clavier (EN puis FR) → les lignes « navigate left/right » décrivent le comportement **sur le racine** (premier enfant de la branche droite/gauche selon la flèche).

## Critères de succès

| Critère | Scénario |
|---------|----------|
| SC-001 — 2 pressions, les deux sens | A |
| SC-002 — côté vide : sélection inchangée | B |
| SC-003 — cible = branche de la flèche, cohérente avec l'affichage | C |
| SC-004 — suites de tests 100 % vertes | Validation automatisée |

> **Validation manuelle (2026-12-15)** : SC-001, SC-002 et SC-003 validés par le mainteneur sur l'application desktop (carte `carte-mixte.mm`, scénarios A à F — validation effectuée via l'app de la branche `024-branch-iteration`, qui contient le comportement 023 inchangé). SC-004 validé automatiquement : 211/211 tests verts sur `desktopTest` et `testDebugUnitTest` (T012).
