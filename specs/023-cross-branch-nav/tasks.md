# Tasks: Traversée des branches via le racine au clavier

**Input**: Design documents from `specs/023-cross-branch-nav/`

**Prerequisites**: plan.md ✅, spec.md ✅, research.md ✅, data-model.md ✅, contracts/keyboard-navigation.md ✅, quickstart.md ✅

**Tests**: INCLUS — exigés explicitement par la spec (SC-004 : « la nouvelle logique est couverte par des tests automatisés ») et par la constitution III (Test-Driven Verification). Framework : **Kotest** (research D6 révisée — la clause Kotest de la constitution III couvre la logique de navigation `:app`, confirmation mainteneur 2026-12-15, finding analyze C1), cibles `desktopTest` + `testDebugUnitTest`.

**Organization**: tâches groupées par user story ; les tests sont écrits en PREMIER et doivent ÉCHOUER avant l'implémentation.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: peut s'exécuter en parallèle (fichiers différents, sans dépendance)
- **[Story]**: user story de rattachement (US1, US2)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: établir la base de régression avant toute modification

- [X] T001 Établir la baseline de régression : lancer `./gradlew :app:desktopTest` — attendu 206 tests verts (dont les 18 de `NodeNavigationTest`) ; consigner le décompte comme référence non-régression (SC-004). — **2026-12-15 : 206/206 verts, 0 échec (18 NodeNavigationTest).**

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: prérequis dur identifié par research.md (« Dépendance d'application »)

**⚠️ CRITICAL**: aucune tâche US1/US2 ne peut démarrer avant la fin de cette phase

- [X] T002 Commiter le correctif de bug `keyboard-nav-arrows-inverted` (prérequis — `resolveBranchDirection` n'existe que dans l'arbre de travail non commité) : fichiers `app/src/commonMain/.../shortcut/NodeNavigation.kt`, `app/src/commonMain/.../ui/mindmap/MindMapLayoutEngine.kt`, `app/src/commonMain/.../res/AppRes.kt`, `app/src/commonTest/.../shortcut/NodeNavigationTest.kt`, `specs/021-node-keyboard-navigation/spec.md` (FR-002/FR-003 rendues sensibles au côté) + artefacts `.specify/bugs/keyboard-nav-arrows-inverted/`. Vérifier au passage que `./gradlew :app:desktopTest` reste vert après commit.

**Checkpoint**: fondation prête — `resolveBranchDirection` est engageable dans le code de la feature.

---

## Phase 3: User Story 1 - Traverser d'une branche à l'autre via le racine (Priority: P1) 🎯 MVP

**Goal**: depuis un enfant du racine, 2 pressions de flèche atteignent un enfant de la branche opposée (FR-001 existante + FR-002 racine sensible au côté).

**Independent Test**: carte avec enfants des deux branches ; parcours gauche → racine → droite et droite → racine → gauche, 2 appuis chacun (scénario A du quickstart).

### Tests for User Story 1 ⚠️ ÉCRIRE D'ABORD, VÉRIFIER L'ÉCHEC

- [X] T003 [US1] Ajouter les tests échouants de la navigation du racine dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` (contract `contracts/keyboard-navigation.md`) — nouveaux tests en **Kotest** (research D6 révisée) :
  - racine déplié avec enfants à position explicite des deux côtés : `Droite` → premier enfant droit, `Gauche` → premier enfant gauche (FR-002) ;
  - enfants sans position (équilibrage `rightNeeded = (n+1)/2`, les premiers à droite) : `Droite` → premier non assigné assigné à droite, `Gauche` → premier non assigné assigné à gauche ;
  - ordre visuel mixte (explicites puis non assignés sur un même côté) : la cible est la tête de la liste partitionnée, pas le premier dans l'ordre documentaire brut (research D2) ;
  - racine replié avec enfants : `Droite` → `toggleFold` = racine, `target` = null (dépliage — comportement existant) ; `Gauche` → `target` = null, `toggleFold` = null — no-op (comportement existant, research D3).
  - Lancer `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` et **confirmer l'échec** des nouveaux tests avant de passer à l'implémentation.

- [X] T004 [US1] Migrer les tests existants de `NodeNavigationTest.kt` de `kotlin.test` vers **Kotest** (refactor 1:1 mécanique, sémantique identique — research D6 révisée, constitution III), puis mettre à jour ceux qui codent l'ANCIEN comportement du racine (supplanté par la FR-002 de la feature 023) : `rootKeepsCurrentBehaviorWithLeftBranches` (remplacer par la nouvelle sémantique : `Gauche` depuis le racine → premier enfant de la branche gauche) et `leftReturnsNullAtRootWithChildren` (remplacer par : cible = premier enfant gauche). Conserver `rightReturnsNullWhenNoChildren` tel quel (racine sans enfant → null, toujours valide). Mêmes fichiers que T003 — séquentiel, pas de parallèle.

### Implementation for User Story 1

- [X] T005 [P] [US1] Ajouter l'accesseur public `firstLevelChildOnSide(root: Node, side: BranchDirection): Node?` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapLayoutEngine.kt` : applique `partitionFirstLevelChildren` aux `childNodes` du racine et retourne `firstOrNull()` de la liste du côté demandé ; `ROOT` ou racine sans enfants du côté → null. Coût O(n), aucune duplication de la règle de partition (research D2, constitution VI).

- [X] T006 [US1] Implémenter la navigation du racine sensible au côté dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` (dépend de T005) : dans `navigateRight`/`navigateLeft`, détecter le racine via `MindMapLayoutEngine.resolveBranchDirection(selected) == BranchDirection.ROOT` ; si racine : (a) replié avec enfants → `Droite` : `NavigationResult(null, toggleFold = racine)` (dépliage existant) ; `Gauche` : `NavigationResult(null)` — no-op (existant : la flèche gauche vise le parent, la racine n'en a pas ; la sélection par côté ne s'applique que déplié, research D3), (b) sans enfants → `NavigationResult(null)` (existant), (c) déplié → `NavigationResult(MindMapLayoutEngine.firstLevelChildOnSide(racine, RIGHT | LEFT))` — null si le côté est vide (FR-003). **Chemins non-racine inchangés** (FR-005) : la branche gauche/droite existante (`isLeftBranch`) reste telle quelle. Pas de changement dans `ShortcutActions.kt` ni `MainViewModel` (câblage existant suffisant).

- [X] T007 [US1] Vérifier US1 : `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` puis suite complète `./gradlew :app:desktopTest` — tous verts (nouveaux tests + non-régression).

**Checkpoint**: US1 fonctionnelle — enfant → racine → enfant de la branche opposée en 2 pressions, les deux sens ; testable indépendamment via le scénario A du quickstart.

---

## Phase 4: User Story 2 - Comportement prévisible quand la branche cible est vide (Priority: P2)

**Goal**: côté cible vide → sélection inchangée sur le racine, sans effet de bord (FR-003).

**Independent Test**: carte à une seule branche (et carte sans enfant) ; la flèche vers le côté vide laisse la sélection sur le racine (scénario B du quickstart).

**Note d'implémentation**: le comportement est inhérent à T006 (côté vide → `NavigationResult(null)`) ; cette phase ajoute les tests de cas limites dédiés et la vérification — aucun code de production supplémentaire attendu.

### Tests for User Story 2 ⚠️ ÉCRIRE D'ABORD, VÉRIFIER L'ÉCHEC (ou la non-régression du comportement)

- [X] T008 [US2] Ajouter les tests de cas limites (style Kotest) dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` : racine dont TOUS les enfants sont à droite → `Gauche` depuis le racine → `NavigationResult(null)` (pas de repli vers la branche droite) ; racine sans enfant → `Gauche` et `Droite` → `NavigationResult(null)`. Mêmes fichiers que T003/T004 — séquentiel.

- [X] T009 [US2] Vérifier US2 : `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` — tous verts (comportement fourni par T006 ; si un test passe déjà avant T006, le documenter comme non-régression).

**Checkpoint**: US1 et US2 indépendamment fonctionnelles et testables.

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: aide utilisateur (FR-006), documentation, validation finale

- [X] T010 [P] Mettre à jour les 4 chaînes d'aide raccourcis dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/res/AppRes.kt` (`shortcut_navigate_left` EN + FR, `shortcut_navigate_right` EN + FR, lignes ~437-438 et ~483-484) pour décrire le comportement du racine : `Droite` depuis le racine → premier enfant de la branche droite, `Gauche` → premier enfant de la branche gauche (FR-006, contract § « Aide raccourcis »). Reste concis, ton existant.

- [X] T011 [P] Mettre à jour `specs/021-node-keyboard-navigation/spec.md` : indiquer que les clauses « Sur le racine … » de FR-002/FR-003 sont supplantées pour le racine par la feature 023 (`specs/023-cross-branch-nav/spec.md`, FR-002/FR-003), avec renvoi croisé. Document uniquement.

- [X] T012 Lancer les suites complètes sur les deux cibles : `./gradlew :app:desktopTest` et `./gradlew :app:testDebugUnitTest` — 100 % verts, décompte ≥ baseline T001 (SC-004). — **2026-12-15 : 211/211 vert sur chaque cible (run frais). Note : `MainViewModelTest.toggleNodeCollapse` est flaky pré-existant (3/12 échecs SANS les changements 023, stress-testé ; hors périmètre).**

- [ ] T013 Exécuter la validation manuelle du quickstart (`./gradlew :app:run`) : scénarios A à F de `specs/023-cross-branch-nav/quickstart.md` (traversée 2 pressions les deux sens, côté vide no-op, cohérence avec l'affichage, racine replié, non-régression nœuds profonds, textes d'aide EN/FR). Cocher SC-001 → SC-003.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: immédiat — lecture seule (baseline).
- **Foundational (Phase 2)**: dépend de T001 — **BLOQUE** toutes les stories (T002 rend `resolveBranchDirection` engageable).
- **US1 (Phase 3)**: après Phase 2. Tests (T003 → T004) avant implémentation (T005 → T006 → T007).
- **US2 (Phase 4)**: après T006 (comportement fourni par l'implémentation US1) ; tests T008 → vérif T009.
- **Polish (Phase 5)**: T010/T011 en parallèle une fois l'implémentation stabilisée ; T012 puis T013 après toutes les stories.

### Within Each User Story

- Tests écrits et en ÉCHEC avant l'implémentation (T003/T004 avant T006 ; T008 avant vérification T009).
- T005 (accesseur moteur de layout) avant T006 (navigation) — dépendance directe.
- Tâches du même fichier `NodeNavigationTest.kt` (T003, T004, T008) : **séquentielles** — pas de marqueur [P] entre elles.

### Parallel Opportunities

- T005 [P] peut être écrit en parallèle des tests T003/T004 (fichiers différents) — mais l'ordre TDD impose de vérifier l'échec des tests avant de lancer T006.
- T010 [P] et T011 [P] : fichiers différents, parallélisables entre elles et avec la vérification T012.
- US1 et US2 ne peuvent PAS être pleinement parallélisées (US2 dépend du comportement de T006) — séquentiel P1 → P2.

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. T001 (baseline) → T002 (commit prérequis) — CRITICAL.
2. T003 → T004 (tests, échec attendu) → T005 → T006 → T007.
3. **STOP and VALIDATE**: scénario A du quickstart — 2 pressions, les deux sens.
4. Démo possible à ce stade (MVP).

### Incremental Delivery

1. Phase 1 + 2 → fondation prête.
2. US1 → testée indépendamment → MVP.
3. US2 → testée indépendamment (cas limites côté vide).
4. Phase 5 → aide FR-006, doc 021, validation complète SC-001 → SC-004.

### Single-developer sequence (chemin critique)

```text
T001 → T002 → T003 → T004 → T005 → T006 → T007 → T008 → T009 → T010 ∥ T011 → T012 → T013
```

---

## Notes

- [P] = fichiers différents, sans dépendance ; [Story] = traçabilité user story.
- Les tests DOIVENT échouer avant implémentation (T003/T004) — constitution III.
- Commiter après chaque phase ou groupe logique (T002 est déjà un commit dédié).
- S'arrêter à tout checkpoint pour valider la story indépendamment.
- Éviter : modifier les chemins non-racine de `NodeNavigation` (FR-005), dupliquer la logique de partition (DRY — utiliser T005), toucher à `ShortcutActions.kt`/`MainViewModel` (câblage existant suffisant).
