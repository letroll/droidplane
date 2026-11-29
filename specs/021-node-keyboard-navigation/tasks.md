# Tasks: Navigation et édition des nœuds au clavier

**Input**: Design documents from `/specs/021-node-keyboard-navigation/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/keyboard-navigation.md`, `quickstart.md`

**Tests**: Inclus — la constitution (`III. Test-Driven Verification`) impose des tests automatisés pour la logique de navigation et le focus.

**Organization**: Tâches groupées par histoire utilisateur.

## Format: `[ID] [P?] [Story] Description`

## Path Conventions

Projet Kotlin Multiplatform, module `:app` :

- Code commun : `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/`
- Tests communs : `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/`
- Tests Android : `app/src/androidTest/java/fr/julien/quievreux/droidplane2/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirmer la base saine et préparer l'arborescence.

- [X] T001 Vérifier que la base est saine (`./gradlew :app:desktopTest` et `./gradlew :app:testDebugUnitTest`) et créer le répertoire `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/` si absent (réutilise l'existant de la fonctionnalité 020)

**Checkpoint**: Base saine.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Logique pure de navigation dans l'arbre, réutilisable par toutes les histoires.

- [X] T002 [P] Écrire les tests de `NodeNavigation` dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` (échec attendu) : `Right` sélectionne le premier enfant si déplié, déplie si replié ; `Left` sélectionne le parent ou replie ; `Up`/`Down` sélectionnent le frère précédent/suivant sans bouclage ; les descendants d'un nœud replié ne sont pas atteignables
- [X] T003 Créer `NodeNavigation.kt` (fonction pure `navigate(selected, direction, isCollapsed): Node?` et `NavigationDirection` enum `Up`, `Down`, `Left`, `Right`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` — dépend de T002
- [X] T004 [P] Étendre `ShortcutAction` avec `NAVIGATE_UP`, `NAVIGATE_DOWN`, `NAVIGATE_LEFT`, `NAVIGATE_RIGHT` et `EDIT_TITLE` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutAction.kt`

**Checkpoint**: Logique de navigation prête.

---

## Phase 3: User Story 1 - Navigation entre nœuds au clavier (Priority: P1) 🎯 MVP

**Goal**: Les flèches déplacent la sélection dans l'arbre, sans traverser les nœuds repliés.

**Independent Test**: Scénario A de `quickstart.md`.

### Tests for User Story 1 ⚠️

- [X] T005 [P] [US1] Étendre `ShortcutRegistryTest` avec les 4 liaisons fléchées (`Haut`, `Bas`, `Gauche`, `Droite`) en portée `MAP`, condition `hasMap && hasSelection`, unicité — dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistryTest.kt` (échec attendu)
- [X] T006 [P] [US1] Étendre `ShortcutHostTest` avec `performKeyInput { pressKey(Key.DirectionUp/Down/Left/Right) }` déclenchant les callbacks attendus — dans `app/src/androidTest/java/fr/julien/quievreux/droidplane2/shortcut/ShortcutHostTest.kt` (échec attendu)

### Implementation for User Story 1

- [X] T007 [US1] Ajouter les liaisons fléchées au registre dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistry.kt` — dépend de T004, T005
- [X] T008 [US1] Ajouter les branches `NAVIGATE_UP/DOWN/LEFT/RIGHT` à `DroidplaneShortcutActions` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt` : calculer la cible via `NodeNavigation.navigate(...)` et appeler `viewModel.selectNode(cible)` (ou déplier/replier si sideEffect) — dépend de T003, T007
- [X] T009 [US1] Brancher les flèches dans les hôtes existants (déjà câblés) et vérifier `ShortcutContext` inclut `hasSelection` — dans `app/src/androidMain/.../MainActivity.kt` et `app/src/desktopMain/.../ui/DesktopDroidplaneApp.kt` — dépend de T008
- [X] T010 [US1] Exécuter les tests et valider le scénario A de `quickstart.md`

**Checkpoint**: US1 fonctionnelle et testable seule (MVP).

---

## Phase 4: User Story 2 - Édition du titre au clavier (Priority: P1)

**Goal**: `F2` édite le titre avec focus automatique à la fin ; `Entrée` valide ; `Maj+Entrée` retour à la ligne ; `Échap` annule.

**Independent Test**: Scénario B de `quickstart.md`.

### Tests for User Story 2 ⚠️

- [X] T011 [P] [US2] Écrire un test Compose `NodeTitleEditingTest` dans `app/src/androidTest/java/fr/julien/quievreux/droidplane2/ui/mindmap/NodeTitleEditingTest.kt` : `F2` focalise le champ de titre avec curseur à la fin ; `Tab`/`Insert` focalise un champ vide ; `Maj+Entrée` insère `\n` ; `Entrée` valide ; `Échap` annule (échec attendu)

### Implementation for User Story 2

- [X] T012 [US2] Créer `TitleEditingState` (isEditing, nodeId, text, isNewNode) et les transitions `startEdit`, `startAdd`, `commit`, `cancel` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/TitleEditingState.kt` — dépend de T011
- [X] T013 [US2] Refactorer le champ de titre dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapCanvasScreen.kt` pour utiliser `TextFieldValue` avec `selection = TextRange(text.length)` et `FocusRequester.requestFocus()` via `LaunchedEffect(isEditing)` — dépend de T012
- [X] T014 [US2] Gérer `Entrée` (validation) et `Maj+Entrée` (insertion `\n`) via `KeyboardActions`/`KeyEvent` dans le champ de titre — dépend de T013
- [X] T015 [US2] Gérer `Échap` dans le champ de titre pour annuler l'édition — dépend de T013
- [X] T016 [US2] Brancher `F2` (via `EDIT_NODE` ou nouvelle action `EDIT_TITLE`) pour démarrer l'édition inline du titre dans `ShortcutActions.kt` — dépend de T012, T013
- [X] T017 [US2] Brancher `Tab`/`Insert` (`ADD_CHILD`) pour démarrer l'ajout avec champ de titre vide et focus — dépend de T012, T013
- [X] T018 [US2] Exécuter les tests et valider le scénario B de `quickstart.md`

**Checkpoint**: US1 et US2 fonctionnent indépendamment.

---

## Phase 5: User Story 3 - Navigation clavier dans les dialogues (Priority: P2)

**Goal**: Dialogues navigables au clavier, `Échap` ferme si fermable, `Entrée` active le bouton par défaut.

**Independent Test**: Scénario C de `quickstart.md`.

### Tests for User Story 3 ⚠️

- [X] T019 [P] [US3] Écrire un test Compose dans `app/src/androidTest/java/fr/julien/quievreux/droidplane2/ui/dialog/DialogKeyboardTest.kt` : `Tab` navigue entre boutons ; `Échap` ferme un dialogue fermable ; `Échap` sans effet sur un dialogue non fermable ; `Entrée` active le bouton par défaut (échec attendu)

### Implementation for User Story 3

- [X] T020 [US3] Ajouter un handler `onPreviewKeyEvent` `Échap` → `dismissCurrentDialog()` (déjà existant) dans les dialogues existants si absent, dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/dialog/` — dépend de T019
- [X] T021 [US3] Vérifier que les dialogues utilisent les composants Compose standard (navigation `Tab` native) et ajouter `Modifier.defaultButton()` sur le bouton de confirmation si pertinent — dépend de T020
- [X] T022 [US3] Exécuter les tests et valider le scénario C de `quickstart.md`

**Checkpoint**: Les trois histoires sont indépendamment fonctionnelles.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Consolidation, non-régression, validation finale.

- [X] T023 [P] Vérifier et nettoyer les imports morts dans les fichiers modifiés
- [X] T024 [P] Vérifier la complexité cyclomatique (≤ 20) des nouvelles fonctions
- [X] T025 Exécuter `./gradlew test` puis `./gradlew :app:lint` : zéro échec
- [X] T026 Valider l'intégralité de `quickstart.md` sur Desktop et Android
- [X] T027 Committer (`feat: add keyboard node navigation (021-node-keyboard-navigation)`)

---

## Dependencies & Execution Order

- **Setup (Phase 1)** : aucune dépendance.
- **Foundational (Phase 2)** : dépend de Setup — bloque toutes les histoires.
- **US1 (Phase 3)** : dépend de Foundational.
- **US2 (Phase 4)** : dépend de Foundational et US1 (partage `ShortcutActions.kt`).
- **US3 (Phase 5)** : dépend de Foundational.
- **Polish (Phase 6)** : dépend de toutes les histoires.

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Terminer Phase 1 + Phase 2.
2. Terminer Phase 3 (US1).
3. **STOP et VALIDER** : scénario A.
4. Démo possible : navigation clavier.

### Incremental Delivery

1. Setup + Foundational → socle prêt.
2. US1 → navigation clavier → validation → MVP.
3. US2 → édition de titre → validation.
4. US3 → dialogues → validation.
5. Polish → non-régression, lint, commit.
