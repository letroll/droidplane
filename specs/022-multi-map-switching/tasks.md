# Tasks: Multi-Map Parallel Editing & Adaptive Switching

**Input**: Design documents from `/specs/022-multi-map-switching/`
**Prerequisites**: `plan.md`, `spec.md`

## Phase 1: Core Multi-Map State (US1)

- [X] T001 [US1] Create `OpenMapSession` and `OpenMapTabUi` models in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/model/OpenMapSession.kt`
- [X] T002 [US1] Update `MainUiState` to include `openMaps: List<OpenMapTabUi>` and `activeMapId: String?` in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt`
- [X] T003 [US1] Refactor `MainViewModel` to manage `List<OpenMapSession>`, `switchToMap(mapId)`, `closeMap(mapId, force)`, and file URI deduplication in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt`
- [X] T010 [US1] Update `MainViewModel.saveFile` to call `snapshotActiveSession()` and `syncOpenMapsToUiState()` after resetting `hasUnsavedChanges = false` so the active tab's dirty indicator clears immediately (`FR-007`) in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt`
- [X] T011 [US1] Add `resolveMapTabTitle(filePath, fileToSave, rootNode)` in `MainViewModel.kt` so tab titles use the edited file name without extension, falling back to root node text when unsaved (`FR-009`)
- [X] T012 [US1] Ensure `snapshotActiveSession()` and `switchToMap()` preserve each session's own `rootNode` / `nodeCurrentlyDisplayed` without mutating other sessions (`FR-008`) in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt`
- [X] T004 [P] [US1] Add unit tests for multi-map open, switch, deduplication, and close (clean & dirty) in `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/MainViewModelTest.kt`

## Phase 2: Large-Screen Tab Bar (US2)

- [X] T005 [US2] Create `MapTabBar` composable with tab selection, dirty indicator, and close button in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/MapTabBar.kt`
- [X] T006 [US2] Integrate `MapTabBar` above `MindMapCanvasScreen` in `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt`

## Phase 3: Mobile Toolbar Title Dropdown (US3)

- [X] T007 [US3] Update `AppTopBar` to render the map title as a clickable `DropdownMenu` listing `openMaps` when `!searchUiState.isSearchActive` and `openMaps.size > 1` in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/AppTopBar.kt`
- [X] T008 [US3] Wire `openMaps` and `onSelectMap` in `MainActivity.kt` (and `DesktopDroidplaneApp.kt` if shared)

## Phase 4: Verification

- [X] T009 Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:compileKotlinDesktop` to verify all tests and both targets pass
