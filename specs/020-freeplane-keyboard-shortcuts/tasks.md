# Tasks: Raccourcis clavier compatibles Freeplane

**Input**: Design documents from `/specs/020-freeplane-keyboard-shortcuts/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/keyboard-shortcuts.md`, `quickstart.md`

**Tests**: Inclus — la constitution (`III. Test-Driven Verification`, NON-NEGOTIABLE) impose des tests automatisés pour la logique et les événements clavier. Écrire les tests avant l'implémentation et vérifier qu'ils échouent.

**Organization**: Tâches groupées par histoire utilisateur pour permettre une implémentation et une validation indépendantes.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Peut être exécuté en parallèle (fichiers différents, aucune dépendance sur une tâche incomplète)
- **[Story]**: Histoire utilisateur concernée (`US1`, `US2`, `US3`)
- Chemins de fichiers exacts dans chaque description

## Path Conventions

Projet Kotlin Multiplatform existant, module `:app` :

- Code commun : `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/`
- Android : `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/`
- Desktop : `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/`
- Tests communs : `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/`
- Tests Android instrumentés : `app/src/androidTest/java/fr/julien/quievreux/droidplane2/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Préparer l'arborescence et confirmer la base saine avant toute modification.

- [X] T001 Vérifier que la base est saine (`./gradlew :app:desktopTest` et `./gradlew :app:testDebugUnitTest`) et créer les répertoires `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/`, `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/` et `app/src/androidTest/java/fr/julien/quievreux/droidplane2/shortcut/`
- [X] T002 [P] Confirmer dans `app/build.gradle.kts` qu'aucune dépendance supplémentaire n'est nécessaire (`compose.ui` fournit déjà `androidx.compose.ui.input.key` et `LocalClipboardManager`)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Types, matcher et hôtes partagés par toutes les histoires. **Aucune histoire ne peut démarrer avant la fin de cette phase.**

- [X] T003 [P] Créer l'enum `ShortcutAction` avec les 20 valeurs du data-model (`NEW_MINDMAP`, `OPEN_FILE`, `SAVE_FILE`, `EXIT_APP`, `HELP`, `ADD_CHILD`, `EDIT_NODE`, `DELETE_NODE`, `UNDO_DELETE`, `OPEN_LINK`, `TOGGLE_FOLD`, `COPY_NODE_TEXT`, `SEARCH`, `SEARCH_NEXT`, `SEARCH_PREVIOUS`, `ESCAPE`, `NAVIGATE_BACK`, `ZOOM_IN`, `ZOOM_OUT`, `SHOW_SHORTCUT_REFERENCE`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutAction.kt`
- [X] T004 [P] Créer `KeyCombination` (data class `key`, `ctrl`, `shift`, `alt`), `ShortcutScope` (`MAP`, `GLOBAL`), `ShortcutCategory` (`FILES`, `EDIT`, `SEARCH`, `NAVIGATION`, `VIEW`, `HELP`) et `ShortcutBinding` (`combination`, `action`, `scope`, `category`, `enabledWhen`, `freeplaneLabel`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutBinding.kt` — contraintes : `key` ne peut pas être un modificateur seul ; l'égalité est structurelle
- [X] T005 [P] Créer `ShortcutContext` (`hasMap`, `hasSelection`, `selectedNodeIsRoot`, `selectedNodeHasLink`, `canUndoDelete`, `isSearchActive`, `isDialogOpen`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutContext.kt`
- [X] T006 Écrire les tests du matcher dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutMatcherTest.kt` (échec attendu) : correspondance exacte des modificateurs, absence de match si un modificateur non déclaré est enfoncé, portées `MAP`/`GLOBAL`, `Ctrl` ≡ `Cmd`, contexte vide sans exception — dépend de T003, T004, T005 (les tests référencent ces types)
- [X] T007 Créer `ShortcutMatcher` (fonction pure `match(key, modifiers, context, scope): ShortcutAction?`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutMatcher.kt` — dépend de T003, T004, T005, T006
- [X] T008 [P] Créer l'interface `ShortcutActions` (`perform(action): Boolean`) et le conteneur `PlatformShortcutActions` (`newMindmap`, `openFile`, `saveFile`, `openHelp`, `exitApp`, `copyText: (String) -> Unit`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt`
- [X] T009 [P] Créer `expect fun isMacOs(): Boolean` et `expect fun primaryModifierLabel(): String` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/PrimaryModifier.kt`
- [X] T010 [P] Implémenter `actual` Android (`isMacOs() = false`, libellé `Ctrl`) dans `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/PrimaryModifier.android.kt`
- [X] T011 [P] Implémenter `actual` Desktop (`System.getProperty("os.name")`, libellé `⌘` sur macOS sinon `Ctrl`) dans `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/PrimaryModifier.desktop.kt`
- [X] T012 [P] Écrire les tests de `KeyRepeatGuard` dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/KeyRepeatGuardTest.kt` (échec attendu) : `KeyDown` répété ignoré, `KeyUp` réautorise, purge sur perte de focus
- [X] T013 Créer `KeyRepeatGuard` (ensemble de touches enfoncées, `shouldHandle(key)`, `onKeyUp(key)`, `clear()`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/KeyRepeatGuard.kt` — dépend de T012
- [X] T014 Créer les hôtes Compose `MapShortcutHost` (`Modifier.onPreviewKeyEvent` + `focusRequester` + `focusable` + `KeyRepeatGuard`) et `GlobalShortcutHost` (`Modifier.onKeyEvent`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutHost.kt` — dépend de T007, T008, T013

**Checkpoint**: Fondation prête — les histoires peuvent démarrer.

---

## Phase 3: User Story 1 - Édition des nœuds au clavier (Priority: P1) 🎯 MVP

**Goal**: `Tab`/`Insert`, `F2`, `Suppr`, `Ctrl+Z`, `Ctrl+Entrée` et `Espace` agissent sur le nœud sélectionné, sans quitter le clavier.

**Independent Test**: Ouvrir une carte, sélectionner un nœud et exécuter `Tab`, `F2`, `Échap`, `Espace`, `Ctrl+Entrée`, `Ctrl+Z`, `Suppr` en vérifiant chaque action (scénario A de `quickstart.md`).

### Tests for User Story 1 ⚠️

> **Écrire ces tests d'abord et vérifier qu'ils échouent.**

- [X] T015 [P] [US1] Écrire `ShortcutRegistryTest` (partie P1) dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistryTest.kt` : présence des 6 liaisons P1, unicité de `(combination, scope)`, `DELETE_NODE` exige `!selectedNodeIsRoot`, `OPEN_LINK` exige `selectedNodeHasLink`, `UNDO_DELETE` exige `canUndoDelete`, aucune touche simple en `GLOBAL`
- [X] T016 [P] [US1] Écrire les tests Compose de l'hôte `MAP` dans `app/src/androidTest/java/fr/julien/quievreux/droidplane2/shortcut/ShortcutHostTest.kt` : `performKeyInput { pressKey(Key.Tab) }`, `F2`, `Delete`, `Spacebar`, `Ctrl+Enter` déclenchent les callbacks attendus ; une touche non liée n'est pas consommée

### Implementation for User Story 1

- [X] T017 [US1] Créer `ShortcutRegistry` avec les liaisons P1 (`Tab`/`Insert` → `ADD_CHILD`, `F2` → `EDIT_NODE`, `Suppr` → `DELETE_NODE`, `Ctrl+Z` → `UNDO_DELETE`, `Ctrl+Entrée` → `OPEN_LINK`, `Espace` → `TOGGLE_FOLD`), toutes en portée `MAP`, dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistry.kt` — dépend de T004, T007, T015
- [X] T018 [US1] Implémenter `DroidplaneShortcutActions` (branches P1 uniquement, `else -> false` pour le reste) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt` : `ADD_CHILD` → `onNodeContextMenuClick(ContextMenuAction.AddChildNode(parent))`, `EDIT_NODE` → `onOpenNodeInspector(node, InspectorTab.CONTENT)`, `DELETE_NODE` → `onDeleteNode(node)`, `UNDO_DELETE` → `onUndoDelete()`, `OPEN_LINK` → `onNodeContextMenuClick(ContextMenuAction.OpenLink(node))`, `TOGGLE_FOLD` → `toggleNodeCollapse(node)` — dépend de T008, T017
- [X] T019 [US1] Envelopper le canevas Android avec `MapShortcutHost` dans `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/MainActivity.kt`, construire `ShortcutContext` depuis `uiState`/`selectedNodeId`, demander le focus à l'affichage de la carte et à chaque changement de sélection, et supprimer `onKeyDown` (Ctrl+Z) — dépend de T014, T018
- [X] T020 [US1] Envelopper le canevas Desktop avec `MapShortcutHost` dans `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt`, construire le `ShortcutContext` et supprimer le handler `Window(onPreviewKeyEvent)` de `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/main.kt` — dépend de T014, T018
- [X] T021 [US1] Exécuter `./gradlew :app:desktopTest :app:testDebugUnitTest :app:connectedDebugAndroidTest` et valider le scénario A de `quickstart.md` sur Desktop et Android

**Checkpoint**: US1 pleinement fonctionnelle et testable seule (MVP).

---

## Phase 4: User Story 2 - Fichiers et recherche au clavier (Priority: P2)

**Goal**: `Ctrl+N/O/S`, `Ctrl+F`, `Ctrl+G`, `Ctrl+Maj+G` et `Échap` pilotent les commandes existantes.

**Independent Test**: `Ctrl+F`, saisir une requête, `Ctrl+G`, `Ctrl+Maj+G`, `Échap`, puis `Ctrl+N`, `Ctrl+O`, `Ctrl+S` (scénarios B et D de `quickstart.md`).

### Tests for User Story 2 ⚠️

- [X] T022 [US2] Étendre `ShortcutRegistryTest` avec les liaisons P2 (`Ctrl+N/O/S`, `Ctrl+F`, `Ctrl+G`, `Ctrl+Maj+G`, `Échap`) : présence, unicité, `Ctrl+G`/`Ctrl+Maj+G` exigent `isSearchActive`, `Échap` présent en `MAP` et `GLOBAL` — dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistryTest.kt` (échec attendu)
- [X] T023 [US2] Étendre `ShortcutHostTest` avec l'hôte `GLOBAL` et la non-propagation depuis un `TextField` (`Ctrl+Z`, `Ctrl+C`, `Suppr`, `Tab`, `Espace` ne doivent pas déclencher d'action de carte) dans `app/src/androidTest/java/fr/julien/quievreux/droidplane2/shortcut/ShortcutHostTest.kt` (échec attendu)

### Implementation for User Story 2

- [X] T024 [US2] Ajouter les liaisons P2 au registre dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistry.kt` — dépend de T017, T022
- [X] T025 [US2] Ajouter `activationId: Long` (valeur initiale `0L`, incrémenté à chaque `search()`) à `SearchUiState` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainUiState.kt` et l'incrémenter dans `MainViewModel.search()` (`app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt`)
- [X] T026 [US2] Ajouter `dismissCurrentDialog()` à `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt` : traiter chaque `DialogType` en appelant `onCancel`/`onDismiss`/`onDismissNodeInspector` ou `setDialogState(None)` — dépend de T025
- [X] T027 [US2] Ajouter `FocusRequester` + `LaunchedEffect(searchUiState.activationId)` pour focaliser le champ de recherche et un `onPreviewKeyEvent` `Échap` → `onExitSearch()` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/AppTopBar.kt` — dépend de T025
- [X] T028 [US2] Ajouter les branches P2 à `DroidplaneShortcutActions` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt` : `SEARCH` → `search("")`, `SEARCH_NEXT` → `searchNext()`, `SEARCH_PREVIOUS` → `searchPrevious()`, `ESCAPE` → dialogue → recherche → `navigateToTop()`, `NEW_MINDMAP`/`OPEN_FILE`/`SAVE_FILE` → `PlatformShortcutActions` — dépend de T018, T024, T026
- [X] T029 [US2] Brancher `GlobalShortcutHost` et construire `PlatformShortcutActions` (à partir de `onBarAction`, `openFileLauncher`, `launchFileSavingIntent`) dans `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/MainActivity.kt` — dépend de T019, T028
- [X] T030 [US2] Brancher `GlobalShortcutHost` et construire `PlatformShortcutActions` (à partir de `onBarAction`, `pickAndOpenFile`, `pickAndSaveFile`, `openDemoMap`) dans `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt` — dépend de T020, T028
- [X] T031 [US2] Exécuter les tests et valider les scénarios B et D de `quickstart.md` (recherche, fichiers, saisie de texte, dialogue ouvert)

**Checkpoint**: US1 et US2 fonctionnent indépendamment.

---

## Phase 5: User Story 3 - Navigation, zoom, copie et référence (Priority: P3)

**Goal**: `Alt+Gauche`, `Alt+Haut/Bas`, `Ctrl+C`, `F1`, `Ctrl+Q` et la référence des raccourcis.

**Independent Test**: `Alt+Gauche`, `Alt+Haut/Bas`, `Ctrl+C`, `F1`, puis ouverture de la référence et vérification de chaque ligne (scénarios C et E de `quickstart.md`).

### Tests for User Story 3 ⚠️

- [X] T032 [P] [US3] Écrire `MindMapViewportStateTest` dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/MindMapViewportStateTest.kt` (échec attendu) : zoom initial 1,0, `zoomIn`/`zoomOut` par 0,25, bornes `[0.25, 3.0]`, idempotence aux bornes, `reset()` remet zoom 1,0 et pan à zéro, `applyGesture` reproduit le pincement
- [X] T033 [US3] Étendre `ShortcutRegistryTest` avec les liaisons P3 (`Alt+Gauche`, `Alt+Haut`, `Alt+Bas`, `Ctrl+C`, `F1`, `Ctrl+Q`) et vérifier que la référence liste 100 % des liaisons sans doublon — dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistryTest.kt` (échec attendu)
- [X] T034 [P] [US3] Écrire un test Compose de `ShortcutReferenceDialog` dans `app/src/androidTest/java/fr/julien/quievreux/droidplane2/shortcut/ShortcutReferenceDialogTest.kt` : toutes les liaisons du registre sont affichées, `Échap` ferme le dialogue

### Implementation for User Story 3

- [X] T035 [US3] Créer `MindMapViewportState` (`@Stable`, `zoom` borné `[0.25, 3.0]`, `panOffset`, `zoomIn(0.25f)`, `zoomOut(0.25f)`, `applyGesture`, `reset`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapViewportState.kt` — dépend de T032
- [X] T036 [US3] Refactorer `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapCanvasScreen.kt` pour consommer `MindMapViewportState` (paramètre avec valeur par défaut rappelée) au lieu des `remember` locaux `zoom`/`panOffset`, en conservant le double-tap de reset — dépend de T035
- [X] T037 [US3] Ajouter les liaisons P3 au registre dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistry.kt` — dépend de T024, T033
- [X] T038 [US3] Ajouter `onExitRequested()` (déclenche la transition `leaving` existante) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt` — dépend de T025
- [X] T039 [US3] Ajouter les branches P3 à `DroidplaneShortcutActions` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt` : `NAVIGATE_BACK` → `navigateUp()`, `ZOOM_IN`/`ZOOM_OUT` → `viewportState`, `COPY_NODE_TEXT` → `PlatformShortcutActions.copyText(getNodeTextForCopy(node))`, `HELP` → `PlatformShortcutActions.openHelp`, `EXIT_APP` → `onExitRequested()` — dépend de T028, T035, T037, T038
- [X] T040 [US3] Ajouter `DialogType.ShortcutReference` (`data object`) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainUiState.kt` et créer `ShortcutReferenceDialog` (liste par catégorie, libellés via `primaryModifierLabel()`, `Échap`/clic extérieur/bouton pour fermer) dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/dialog/ShortcutReferenceDialog.kt` — dépend de T037
- [X] T041 [US3] Ajouter `AppTopBarAction.ShortcutReference` et l'entrée de menu « Raccourcis clavier » dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/AppTopBar.kt` — dépend de T040
- [X] T042 [US3] Brancher le dialogue de référence et passer `MindMapViewportState` + `PlatformShortcutActions` (help, exit) dans `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/MainActivity.kt` — dépend de T029, T036, T041
- [X] T043 [US3] Brancher le dialogue de référence et passer `MindMapViewportState` + `PlatformShortcutActions` (help, exit) dans `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt` — dépend de T030, T036, T041
- [X] T044 [US3] Exécuter les tests et valider les scénarios C et E de `quickstart.md` (navigation, zoom, copie, aide, référence, macOS si disponible)

**Checkpoint**: Les trois histoires sont indépendamment fonctionnelles.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Consolidation, non-régression et validation finale.

- [X] T045 [P] Vérifier et nettoyer les handlers clavier résiduels (`onKeyDown` dans `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/MainActivity.kt`, `Window(onPreviewKeyEvent)` dans `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/main.kt`) et les imports morts dans les fichiers modifiés de `app/src`
- [X] T046 [P] Vérifier la complexité cyclomatique (≤ 20) des nouvelles fonctions (`ShortcutMatcher.match` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutMatcher.kt`, `DroidplaneShortcutActions.perform` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt`, `ShortcutReferenceDialog` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/dialog/ShortcutReferenceDialog.kt`) et découper si nécessaire
- [X] T047 [P] Mettre à jour la documentation utilisateur (`README.md`, section « Raccourcis clavier ») avec un renvoi vers la référence intégrée et le contrat `specs/020-freeplane-keyboard-shortcuts/contracts/keyboard-shortcuts.md`
- [X] T048 Exécuter `./gradlew test` puis `./gradlew :app:lint` sur la configuration de `app/build.gradle.kts` : zéro échec, aucune erreur de lint bloquante
- [X] T049 Valider l'intégralité de `specs/020-freeplane-keyboard-shortcuts/quickstart.md` sur Desktop (Windows/Linux) et Android avec clavier physique, y compris le scénario D (cas limites) et la non-régression tactile
- [X] T050 Vérifier la performance perçue des liaisons de `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutRegistry.kt` : aucune action P1 ne dépasse 100 ms, aucune allocation ou I/O sur le thread principal pendant la frappe
- [X] T051 Committer l'ensemble du dépôt (`feat: add Freeplane-compatible keyboard shortcuts (020-freeplane-keyboard-shortcuts)`) après validation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)** : aucune dépendance, démarre immédiatement.
- **Foundational (Phase 2)** : dépend de Setup — **bloque toutes les histoires**.
- **US1 (Phase 3)** : dépend de Foundational ; aucune dépendance sur US2/US3.
- **US2 (Phase 4)** : dépend de Foundational et de US1 pour les fichiers partagés `ShortcutRegistry.kt` et `ShortcutActions.kt` (T017/T018 créent les fichiers, T024/T028 les étendent).
- **US3 (Phase 5)** : dépend de Foundational et de US2 pour `ShortcutRegistry.kt`/`ShortcutActions.kt`/`AppTopBar.kt`/`MainViewModel.kt`.
- **Polish (Phase 6)** : dépend de toutes les histoires retenues.

### User Story Dependencies

- **US1 (P1)** : indépendante — MVP.
- **US2 (P2)** : indépendamment testable, mais partage trois fichiers avec US1 ; à exécuter après US1 ou avec coordination.
- **US3 (P3)** : indépendamment testable, mais partage quatre fichiers avec US1/US2 ; à exécuter après eux ou avec coordination.

> Les histoires restent **fonctionnellement** indépendantes : chacune peut être validée par son scénario `quickstart.md` sans dépendre des suivantes.

### Within Each User Story

1. Tests d'abord (échec vérifié).
2. Types/registre avant exécuteur.
3. Exécuteur avant branchement UI.
4. Branchement Android et Desktop avant validation manuelle.
5. Story validée avant de passer à la priorité suivante.

### Parallel Opportunities

- Phase 2 : T003, T004, T005, T006, T008, T009, T010, T011, T012 sont parallélisables (fichiers distincts). T007, T013, T014 sont séquentiels.
- US1 : T015 et T016 en parallèle (fichiers de test distincts). T019 et T020 en parallèle (Android vs Desktop).
- US2 : T022 et T023 en parallèle ; T029 et T030 en parallèle.
- US3 : T032, T033, T034 en parallèle ; T042 et T043 en parallèle.
- Polish : T045, T046, T047 en parallèle.

---

## Parallel Example: User Story 1

```bash
# Tests en parallèle (fichiers distincts)
Task: "Écrire ShortcutRegistryTest (P1) dans app/src/commonTest/.../shortcut/ShortcutRegistryTest.kt"
Task: "Écrire ShortcutHostTest (MAP) dans app/src/androidTest/.../shortcut/ShortcutHostTest.kt"

# Branchements UI en parallèle (Android vs Desktop)
Task: "Envelopper le canevas Android avec MapShortcutHost dans app/src/androidMain/.../MainActivity.kt"
Task: "Envelopper le canevas Desktop avec MapShortcutHost dans app/src/desktopMain/.../ui/DesktopDroidplaneApp.kt"
```

## Parallel Example: User Story 3

```bash
Task: "Écrire MindMapViewportStateTest dans app/src/commonTest/.../shortcut/MindMapViewportStateTest.kt"
Task: "Étendre ShortcutRegistryTest (P3) dans app/src/commonTest/.../shortcut/ShortcutRegistryTest.kt"
Task: "Écrire ShortcutReferenceDialogTest dans app/src/androidTest/.../shortcut/ShortcutReferenceDialogTest.kt"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Terminer Phase 1 (Setup).
2. Terminer Phase 2 (Foundational) — bloquant.
3. Terminer Phase 3 (US1).
4. **STOP et VALIDER** : scénario A de `quickstart.md` sur Desktop et Android.
5. Démo possible : édition complète au clavier.

### Incremental Delivery

1. Setup + Foundational → socle prêt.
2. US1 → édition clavier → validation → MVP.
3. US2 → fichiers et recherche → validation.
4. US3 → navigation, zoom, copie, référence → validation.
5. Polish → non-régression, lint, documentation, commit.

### Parallel Team Strategy

1. L'équipe termine Setup + Foundational ensemble.
2. Ensuite :
   - Développeur A : US1 (crée `ShortcutRegistry.kt` et `ShortcutActions.kt`).
   - Développeur B : prépare les tests US2/US3 et les actuals de plateforme.
   - Les extensions de `ShortcutRegistry.kt`/`ShortcutActions.kt` sont séquencées après US1 pour éviter les conflits.
3. Chaque histoire est validée par son scénario avant intégration.

---

## Notes

- `[P]` = fichiers différents, aucune dépendance sur une tâche incomplète.
- Les tests sont obligatoires (constitution) et doivent échouer avant l'implémentation.
- Contraintes rappelées : `(combination, scope)` unique ; aucune touche simple en `GLOBAL` ; zoom borné `[0.25, 3.0]` ; une liaison inactive est silencieuse ; `Ctrl` ≡ `Cmd` sur macOS.
- Ne jamais intercepter une touche dans un champ de texte ; `Ctrl+Z` reste en portée `MAP`.
- Committer après chaque groupe logique ; arrêt possible à chaque checkpoint.
- Éviter les tâches vagues et les modifications simultanées d'un même fichier.

## Phase 7: Convergence

- [X] T05& [US3] Deduplicate the shortcut reference rows in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/dialog/ShortcutReferenceDialog.kt` so that a liaison registered in both `MAP` and `GLOBAL` scopes (e.g. `Échap`) is shown only once, while preserving SC-006/CT-07 (no omission, no duplicate) — per SC-006 (partial)
- [X] T05& [P] Add a "Raccourcis clavier" section to `README.md` referencing the in-app reference and `specs/020-freeplane-keyboard-shortcuts/contracts/keyboard-shortcuts.md`, as planned by T047 — per T047 (missing)
- [X] T05& [P] Review and either bind or remove the unused `SHOW_SHORTCUT_REFERENCE` value in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutAction.kt` and its branch in `DroidplaneShortcutActions` (currently no binding references it) — per ShortcutAction (unrequested)
