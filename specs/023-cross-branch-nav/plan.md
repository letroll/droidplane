# Implementation Plan: Traversée des branches via le racine au clavier

**Branch**: `023-cross-branch-nav` | **Date**: 2026-12-15 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/023-cross-branch-nav/spec.md`

## Summary

Rendre le racine « sensible au côté » pour la navigation clavier : `Flèche droite` depuis le racine sélectionne le premier enfant de la branche droite, `Flèche gauche` le premier enfant de la branche gauche (ordre visuel de l'affichage). Combiné au comportement existant enfant → racine (correctif `keyboard-nav-arrows-inverted`, déjà appliqué), cela permet le parcours « enfant → racine → enfant de la branche opposée » en exactement 2 pressions, dans les deux sens.

Approche technique : logique pure dans `NodeNavigation` (inchangée pour les nœuds non-racines), avec un nouvel accesseur du moteur de layout (`MindMapLayoutEngine`) qui réutilise la partition gauche/droite existante — source de vérité unique partagée avec le rendu. Side vide → aucune sélection. Racine repliée → comportement de dépliage existant préservé. Mise à jour des textes d'aide EN/FR et de la suite de tests `commonTest`.

## Technical Context

**Language/Version**: Kotlin 2.2.10, toolchain JVM/Java 21, Kotlin Multiplatform + Jetpack Compose (Multiplatform)

**Primary Dependencies**: aucune nouvelle dépendance — Compose Desktop (`jvm("desktop")`) et Compose Android existants ; la logique modifiée est dans `:app` (`commonMain`)

**Storage**: N/A — aucune persistance ; le côté des enfants de premier niveau est dérivé à la volée de `Node.position` (attribut Freeplane existant) + règles d'équilibrage de l'affichage

**Testing**: **Kotest** (matchers) + JUnit Platform via Gradle — `./gradlew :app:desktopTest` et `./gradlew :app:testDebugUnitTest` (même code `commonTest` sur les deux cibles) ; migration de `NodeNavigationTest` vers Kotest (research D6 révisée — constitution III, confirmation mainteneur 2026-12-15)

**Target Platform**: Android (minSdk 26, targetSdk 35) et Desktop JVM — code partagé dans `app/src/commonMain`

**Project Type**: application mobile/desktop Kotlin Multiplatform (modules `:app`, `:data`, `:core`)

**Performance Goals**: traitement d'une pression de flèche imperceptible (< 1 frame, 16 ms) ; complexité O(nombre d'enfants du racine) par pression, sans I/O ni recomputation de layout

**Constraints**: logique de navigation pure (sans dépendance Compose) et testable en `commonTest` ; comportement identique sur les deux cibles ; sémantique Freeplane (pas de repli vers la branche opposée si le côté cible est vide)

**Scale/Scope**: cartes mentales Freeplane ; enfants de premier niveau typiquement < 100 ; une seule fonction de navigation concernée (`NodeNavigation`)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principe | Évaluation |
|----------|------------|
| I. Modular Separation of Concerns | ✅ Conformément : modifications confinées à `:app` (`commonMain` : `shortcut/NodeNavigation.kt`, `ui/mindmap/MindMapLayoutEngine.kt`, `res/AppRes.kt`). Aucun changement dans `:data` (le modèle `Node` existant suffit) ni `:core`. |
| II. Unidirectional Data Flow | ✅ Conformément : `NodeNavigation` reste une logique pure retournant `NavigationResult` (cible / toggleFold) ; la sélection et le dépliage passent par les intents existants du ViewModel (`selectNode`, `toggleNodeCollapse`) via `ShortcutActions` — inchangé. |
| III. Test-Driven Verification | ✅ Conformément dans l'intent : chaque nouvelle branche de comportement est couverte par des tests automatisés `commonTest` (exécutés sur desktop ET Android). Finding analyze C1 résolu (2026-12-15) : confirmation mainteneur que la clause Kotest couvre la logique de navigation `:app` → `NodeNavigationTest.kt` migré vers Kotest (research D6 révisée), cohérent avec le reste du `commonTest` de `:app`. Gate qualité : `./gradlew :app:desktopTest` + `:app:testDebugUnitTest` à 100 %. |
| IV. Freeplane Format Compatibility | ✅ Conformément : aucun changement de lecture/écriture `.mm` ; le comportement cible reproduit la sémantique Freeplane (flèches du racine orientées par branche). |
| V. Performance & Simplicity | ✅ Conformément : O(enfants du racine) par pression, aucune allocation significative, pas de nouvelle abstraction — réutilisation de la partition existante (`partitionFirstLevelChildren`). |
| VI. SOLID & Complexité | ✅ Conformément : `NodeNavigation` garde sa responsabilité unique ; aucune duplication de la logique de partition (SRP/DRY via le moteur de layout) ; complexité cyclique faible (< 20) ; aucune nouvelle interface superflue. |

**Gate initial : PASS** — aucune violation, section Complexity Tracking non requise.

### Re-check post-design (Phase 1)

Après génération de `data-model.md`, `contracts/keyboard-navigation.md` et `quickstart.md` : **gate re-vérifié, PASS**.

- Aucune nouvelle dépendance, aucun nouveau module, aucune persistance (data-model : entités 100 % dérivées) — principes I, IV, V respectés.
- Le seul nouvel API publique est l'accesseur `firstLevelChildOnSide` sur `MindMapLayoutEngine` : responsabilité unique, réutilise la partition existante (DRY/SRP — principe VI) ; complexité cyclique inchangée (< 20).
- Contrats et quickstart technology-agnostic côté utilisateur, vérifiables sans connaître l'implémentation (principe III) ; couverts par `commonTest` sur les deux cibles.

Aucune violation → section Complexity Tracking toujours non requise.

## Project Structure

### Documentation (this feature)

```text
specs/023-cross-branch-nav/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/           # Phase 1 output (/speckit.plan command)
│   └── keyboard-navigation.md
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/
├── shortcut/
│   └── NodeNavigation.kt          # MODIFIÉ — navigation du racine sensible au côté
├── ui/mindmap/
│   └── MindMapLayoutEngine.kt     # MODIFIÉ — nouvel accesseur « premier enfant d'un côté »
└── res/
    └── AppRes.kt                  # MODIFIÉ — textes d'aide raccourcis EN/FR (FR-006)

app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/
└── shortcut/
    └── NodeNavigationTest.kt      # MODIFIÉ — nouveaux tests racine + mise à jour d'un test existant

specs/021-node-keyboard-navigation/
└── spec.md                        # MODIFIÉ (doc) — clause racine renvoyée vers la feature 023
```

**Structure Decision**: structure existante du module `:app` conservée — la logique de navigation vit dans `shortcut/` (logique pure testable), l'unique accesseur de partition dans `ui/mindmap/MindMapLayoutEngine.kt` (source de vérité du rendu), les textes dans `res/AppRes.kt`. Aucun nouveau fichier source, aucun nouveau module.

## Complexity Tracking

> **Fill ONLY if Constitution Check has violations that must be justified**

Aucune violation — section non applicable.