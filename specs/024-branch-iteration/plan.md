# Implementation Plan: Itération des branches depuis le racine au clavier

**Branch**: `024-branch-iteration` | **Date**: 2026-12-15 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/024-branch-iteration/spec.md`

## Summary

Rendre `Flèche haut`/`Flèche bas` au premier niveau capables de parcourir les enfants **de la même branche** dans l'**ordre d'affichage** de la carte (tête → queue de la liste partitionnée, source de vérité unique partagée avec le rendu). Cela rend tout enfant de premier niveau atteignable depuis le racine (racine → `Gauche` → tête de branche → `Bas` × n — par exemple `U3`, deuxième enfant gauche d'une carte mixte) et supprime le saut inter-branche actuel au premier niveau (`L1` → `Bas` → `R1` sur carte mixte), qui contrevient à la FR-004 de la feature 021 (« dans l'ordre d'affichage, sans bouclage »).

Approche technique : logique pure dans `NodeNavigation` — `navigateUp`/`navigateDown` routent les enfants de premier niveau (parent = racine) vers un nouvel accesseur ordonné du moteur de layout (`MindMapLayoutEngine.firstLevelChildrenOnSide`), qui réutilise la partition existante `partitionFirstLevelChildren` (extension de l'INV-1 de la feature 023 : un seul calcul de côté/ordre, partagé rendu/navigation). Les niveaux ≥ 2 conservent l'ordre documentaire, identique à l'ordre d'affichage (research D1) ; le racine et le comportement horizontal de la 023 sont inchangés. Mise à jour des textes d'aide EN/FR (`shortcut_navigate_up`/`down`) et de la suite `commonTest` — dont la mise à jour de `downSelectsNextSibling`, qui encode l'écart d'ordre documentaire (research D5).

## Technical Context

**Language/Version**: Kotlin 2.2.10, toolchain JVM/Java 21, Kotlin Multiplatform + Jetpack Compose (Multiplatform)

**Primary Dependencies**: aucune nouvelle dépendance — la logique modifiée est dans `:app` (`commonMain`)

**Storage**: N/A — aucune persistance ; le côté et l'ordre de parcours vertical sont dérivés à la volée de `Node.position` (attribut Freeplane existant) + règles d'équilibrage du moteur de layout

**Testing**: **Kotest** (matchers, `KStringSpec`) + JUnit Platform via Gradle — `./gradlew :app:desktopTest` et `./gradlew :app:testDebugUnitTest` (même code `commonTest` sur les deux cibles) ; constitution III (research D6)

**Target Platform**: Android (minSdk 26, targetSdk 35) et Desktop JVM — code partagé dans `app/src/commonMain`

**Project Type**: application mobile/desktop Kotlin Multiplatform (modules `:app`, `:data`, `:core`)

**Performance Goals**: traitement d'une pression de flèche imperceptible (< 1 frame, 16 ms) ; complexité O(nombre d'enfants du racine) par pression, sans I/O ni recomputation de layout

**Constraints**: logique de navigation pure (sans dépendance Compose) et testable en `commonTest` ; comportement identique sur les deux cibles ; pas de bouclage ni de saut inter-branche au premier niveau (FR-004 de la 021, FR-003 de cette feature)

**Scale/Scope**: cartes mentales Freeplane ; enfants de premier niveau typiquement < 100 ; deux fonctions de navigation (`navigateUp`/`navigateDown`) et un accesseur moteur concerné

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principe | Évaluation |
|----------|------------|
| I. Modular Separation of Concerns | ✅ Conformément : modifications confinées à `:app` (`commonMain` : `shortcut/NodeNavigation.kt`, `ui/mindmap/MindMapLayoutEngine.kt`, `res/AppRes.kt`). Aucun changement dans `:data` (le modèle `Node` existant suffit, `position` lu en lecture seule) ni `:core`. |
| II. Unidirectional Data Flow | ✅ Conformément : `NodeNavigation` reste une logique pure retournant `NavigationResult` (cible / toggleFold) ; le parcours vertical n'émet jamais de `toggleFold` ; la sélection passe par les intents existants du ViewModel (`selectNode`) via `ShortcutActions` — inchangé. |
| III. Test-Driven Verification | ✅ Conformément dans l'intent : chaque nouvelle branche de comportement est couverte par des tests automatisés `commonTest` en Kotest (exécutés sur desktop ET Android). Suite existante `NodeNavigationTest` (23 tests, post-023) étendue ; le test `downSelectsNextSibling` qui encode l'écart d'ordre documentaire est mis à jour (research D5, précédent T004 de la 023). Gate qualité : `./gradlew :app:desktopTest` + `:app:testDebugUnitTest` à 100 %. |
| IV. Freeplane Format Compatibility | ✅ Conformément : aucun changement de lecture/écriture `.mm` ; `Node.position` est lu en lecture seule, aucune donnée nouvelle persistée. |
| V. Performance & Simplicity | ✅ Conformément : O(enfants du racine) par pression (même coût que la navigation racine de la 023), pas de nouvelle abstraction — réutilisation de la partition existante (`partitionFirstLevelChildren`), principes YAGNI. |
| VI. SOLID & Complexité | ✅ Conformément : `NodeNavigation` garde sa responsabilité unique ; aucune duplication de la logique de partition (SRP/DRY via le moteur de layout) ; open/closed — on ajoute un accesseur ordonné et `firstLevelChildOnSide` délègue au lieu de dupliquer ; complexité cyclique de `navigateUp`/`navigateDown` inchangée (< 20). |

**Gate initial : PASS** — aucune violation, section Complexity Tracking non requise.

### Re-check post-design (Phase 1)

Après génération de `data-model.md`, `contracts/branch-iteration.md` et `quickstart.md` : **gate re-vérifié, PASS**.

- Aucune nouvelle dépendance, aucun nouveau module, aucune persistance (data-model : entités 100 % dérivées, transitions sans état nouveau) — principes I, IV, V respectés.
- Seul nouvel API publique : l'accesseur ordonné `firstLevelChildrenOnSide` sur `MindMapLayoutEngine`, qui réutilise la partition existante ; `firstLevelChildOnSide` (023) délègue dessus — DRY/SRP (principe VI), complexité inchangée.
- Contrats et quickstart technology-agnostic côté utilisateur, vérifiables sans connaître l'implémentation (principe III) ; couverts par `commonTest` sur les deux cibles.
- Le contrat étend celui de la 023 (`contracts/keyboard-navigation.md`) sans le modifier : les flèches gauche/droite et le racine y restent régis tels quels (FR-005).

Aucune violation → section Complexity Tracking toujours non requise.

## Project Structure

### Documentation (this feature)

```text
specs/024-branch-iteration/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/           # Phase 1 output (/speckit.plan command)
│   └── branch-iteration.md
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/
├── shortcut/
│   └── NodeNavigation.kt          # MODIFIÉ — navigateUp/navigateDown : parcours dans la branche au 1er niveau
├── ui/mindmap/
│   └── MindMapLayoutEngine.kt     # MODIFIÉ — nouvel accesseur ordonné firstLevelChildrenOnSide
└── res/
    └── AppRes.kt                  # MODIFIÉ — textes d'aide raccourcis haut/bas EN/FR (FR-006)

app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/
└── shortcut/
    └── NodeNavigationTest.kt      # MODIFIÉ — nouveaux tests de branche + mise à jour de downSelectsNextSibling

specs/021-node-keyboard-navigation/
└── spec.md                        # MODIFIÉ (doc) — note de traçabilité après FR-004 (alignement 024)
```

**Structure Decision**: structure existante du module `:app` conservée — la logique de navigation vit dans `shortcut/` (logique pure testable), l'accesseur ordonné de partition dans `ui/mindmap/MindMapLayoutEngine.kt` (source de vérité du rendu, à côté de `firstLevelChildOnSide` de la 023), les textes dans `res/AppRes.kt`. Aucun nouveau fichier source, aucun nouveau module.

## Complexity Tracking

> **Fill ONLY if Constitution Check has violations that must be justified**

Aucune violation — section non applicable.