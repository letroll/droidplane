# Implementation Plan: Multi-Map Parallel Editing & Adaptive Switching

**Branch**: `022-multi-map-switching` | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

## Summary

Support editing multiple mind maps in parallel by introducing an `OpenMapSession` model managed by `MainViewModel`, a tab bar above the canvas on Desktop/large screens (`DesktopDroidplaneApp.kt`), and a clickable toolbar title dropdown on Mobile/compact screens (`AppTopBar.kt`) when search is not active.

## Technical Context

- **Language/Framework**: Kotlin Multiplatform (Android + Desktop JVM) with Jetpack Compose Material 3
- **State Management**: `MainViewModel` (`StateFlow<MainUiState>`) + `NodeManager` (`:data` module)
- **Testing**: `kotlin.test` / `kotlinx-coroutines-test` in `app/src/commonTest`

## Architecture & Design

### 1. Multi-Map Session State (`MainViewModel` & `OpenMapSession`)
- Introduce `OpenMapSession` (in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/model/OpenMapSession.kt` or alongside `MainUiState`):
  - `id: String` (UUID)
  - `title: String` (derived from file name or `"Untitled"` / root node text)
  - `fileUri: String?` (used for deduplication when opening an already-open file)
  - `nodeManager: NodeManagerContract` (each open map has its own `NodeManager` instance so trees, undo/redo, and indexes remain isolated)
  - `isDirty: Boolean`
  - `selectedNodeId: String?`
  - `collapsedNodeIds: Set<String>`
  - `viewportState: MindMapViewportState`
- Update `MainUiState` to expose:
  - `openMaps: List<OpenMapTabUi>` (lightweight UI projection: `id`, `title`, `isDirty`, `isActive`)
  - `activeMapId: String?`
- Update `MainViewModel`:
  - `openMap(...)` / `createNewMap()`: creates a new `OpenMapSession` (or switches to existing if `fileUri` matches an already-open session).
  - `switchToMap(mapId: String)`: saves current session's transient state (`selectedNodeId`, `collapsedNodeIds`, etc.) and activates the target session.
  - `closeMap(mapId: String, force: Boolean = false)`: if `isDirty && !force`, triggers unsaved-changes confirmation; otherwise removes the session and activates an adjacent session (or empty state if none remain).
  - `saveFile(outputStream: OutputStream)`: saves the active session's `fileToSave`, sets `hasUnsavedChanges = false`, and calls `snapshotActiveSession()` + `syncOpenMapsToUiState()` so the active tab's dirty indicator clears immediately.
  - `resolveMapTabTitle(filePath, fileToSave, rootNode)` (`FR-009`): URL-decodes `filePath` and derives the tab/toolbar title from the edited file's name without extension or directory path, falling back to the root node's text when unsaved.
  - `FR-008`: `NodeManager.restoreRootNode(root)` re-indexes the target session's root node on `switchToMap`, and `snapshotActiveSession` preserves `existing.rootNode` without overwriting it with a drilled-down child node.
  - `FR-010`: `confirmDelete` and `onUndoDelete` refresh the currently displayed ancestor/root node instead of jumping to the deleted/restored node, and sync the active session snapshot immediately.

### 2. Large-Screen Tab Bar (`DesktopDroidplaneApp.kt`)
- Add a `MapTabBar` composable (`app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/MapTabBar.kt`) rendered above `MindMapCanvasScreen` in `DesktopDroidplaneApp.kt` when `openMaps.isNotEmpty()`.
- Each tab displays:
  - Map title + `*` (or dot) indicator when `isDirty`
  - Close button (`Icons.Default.Close`) calling `viewModel.closeMap(tab.id)`
  - Click action calling `viewModel.switchToMap(tab.id)`

### 3. Mobile Toolbar Dropdown (`AppTopBar.kt` & `MainActivity.kt`)
- In `AppTopBar.kt`, when `!searchUiState.isActive`:
  - If `openMaps.size > 1`, render the title with a subtle `Icons.Default.ArrowDropDown` and make it clickable to open a `DropdownMenu` listing all `openMaps` (showing active checkmark and dirty indicator).
  - Selecting an item calls `onSelectMap(tab.id)` and closes the dropdown.
- When `searchUiState.isActive` is `true`, the search bar is shown as before and the dropdown is neither rendered nor triggered.

## Verification Plan

- **Unit tests** (`app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/MainViewModelTest.kt`):
  - Opening multiple maps preserves each map's tree, dirty flag, and selection on switch.
  - Opening an already-open `fileUri` switches to the existing session without duplicating.
  - Closing a clean map removes it and activates an adjacent map; closing a dirty map requests confirmation.
- **Compilation**:
  - `./gradlew :app:testDebugUnitTest`
  - `./gradlew :app:compileKotlinDesktop`
