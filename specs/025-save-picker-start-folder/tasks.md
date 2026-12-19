# Tasks: Save Picker Opens in Mindmap's Folder

**Input**: Design documents from `/specs/025-save-picker-start-folder/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: The project constitution (Principle III — Test-Driven Verification) makes automated coverage **mandatory** for the pure folder-derivation logic, so test tasks are included for that function.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

Kotlin Multiplatform project with three modules (`:core`, `:data`, `:app`). Source layout:

- `core/src/commonMain/.../core/util/` — pure, JVM-testable utilities
- `core/src/commonTest/.../core/util/` — JVM unit tests
- `core/src/androidMain/.../core/extensions/` — Android-specific helpers
- `app/src/androidMain/.../MainActivity.kt` — save-flow orchestration
- `app/src/commonTest/.../helper/` — resolver tests

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: No new project infrastructure is required — the feature extends the existing `:core` and `:app` modules with no new dependencies or Gradle changes. The feature branch `025-save-picker-start-folder` already exists.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: The pure folder-derivation function that every user story depends on, plus its unit tests.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T001 [P] Add pure function `deriveParentDirectoryUri(documentUri: String): String?` in `core/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/core/util/DocumentFolderUri.kt`. Parse a `content://` document URI, extract the document ID (last path segment after `/document/` or `/tree/`), strip the final segment after the last `:` or `/`, and rebuild the parent directory URI string. Return `null` when the scheme is not `content`, the scheme is `android.resource`, the document is at a volume root, or the document-ID format is unrecognized — per the derivation rules in data-model.md.
- [X] T002 [P] Add JVM unit tests in `core/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/core/util/DocumentFolderUriTest.kt` covering the cases in research.md ("Testability note"): local-storage document URI → correct parent directory URI; volume-root document (no parent) → `null`; `android.resource` demo URI → `null`; non-`content` scheme → `null`; unrecognized provider document-ID format → `null` (no crash).

**Checkpoint**: Foundation ready — user story implementation can now begin.

---

## Phase 3: User Story 1 - Save an opened mindmap in place (Priority: P1) 🎯 MVP

**Goal**: When saving a mindmap opened from a folder, the system picker opens already positioned in that folder with the filename pre-filled, so an in-place save needs no navigation (FR-001, FR-002, FR-007).

**Independent Test**: Open a mindmap from folder "Work", edit a node, tap Save, and verify the picker opens in "Work" with the correct filename; confirm overwrites in place with no duplicate.

### Implementation for User Story 1

- [X] T003 [US1] Add Android wrapper `deriveParentFolderUri(documentUri: Uri?): Uri?` in `core/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/core/extensions/ActivityExtensions.kt`. Delegate to the pure `deriveParentDirectoryUri` (T001) and return `Uri.parse(...)` for a non-null result, else `null`.
- [X] T004 [US1] Update `launchFileSavingIntent` in `app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/MainActivity.kt` so the `initialUri` passed to `buildCreateDocumentIntent` is the derived parent folder URI (`deriveParentFolderUri(viewModel.getMapUri()?.toString()?.toUri())`) instead of the raw document URI. Leave `EXTRA_TITLE` (filename) unchanged.

**Checkpoint**: User Story 1 fully functional and testable independently (MVP).

---

## Phase 4: User Story 2 - "Save As" starts from the current folder (Priority: P2)

**Goal**: Saving under a changed filename (or to a nearby folder) starts from the mindmap's current folder, and writing a new file still works without corrupting the original (FR-001, FR-006).

**Independent Test**: Open a mindmap from "Work", tap Save, change the filename, and confirm the dialog started in "Work" and that a new file is written while the original is untouched.

### Implementation for User Story 2

- [X] T005 [US2] Verify the changed-filename ("Save As") path still resolves correctly from the new folder positioning. Confirm `SaveTargetResolver.resolve(...)` returns `WriteNewFile` when the picked filename differs from the original; add or refresh a case in `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/helper/SaveTargetResolverTest.kt` if not already covered.

**Checkpoint**: User Stories 1 and 2 both work independently.

---

## Phase 5: User Story 3 - New and demo mindmaps keep the default location (Priority: P3)

**Goal**: New and demo mindmaps (no existing file location) still open the save dialog at the default location (FR-003, FR-005) — the fallback when the parent folder cannot be derived.

**Independent Test**: Create a new mindmap (or open the demo) and tap Save; verify the dialog opens at the default location, unchanged from before the feature.

### Implementation for User Story 3

- [X] T006 [US3] Verify the new/demo fallback: when `getMapUri()` is `null` or `android.resource`, the derived folder URI is `null` and `buildCreateDocumentIntent` omits `EXTRA_INITIAL_URI` (default location). Confirm the null cases from T002 cover this at the pure-function level; add a focused assertion if a gap remains.

**Checkpoint**: All user stories independently functional.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Final validation across all stories.

- [X] T007 Run `./gradlew test` and `./gradlew :app:lint`. Implement the desktop equivalent of the fix (see T008) and run the manual scenarios in `specs/025-save-picker-start-folder/quickstart.md` on Android (API 26+) and desktop.
- [X] T008 [US1] Desktop: derive the mindmap's parent folder and pre-position the save dialog in `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt` — set `dialog.directory` via a new `initialDirectoryFor(mapUri: MindMapUri?)` helper (parse the `file://` URI, return the parent directory's `absolutePath` if it exists) before `dialog.isVisible = true` in `pickAndSaveFile(defaultFileName)`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — no new infrastructure.
- **Foundational (Phase 2)**: No dependencies — BLOCKS all user stories.
- **User Stories (Phase 3+)**: All depend on Foundational (Phase 2).
  - US1 (P1) → US2 (P2) → US3 (P3) in priority order; US2 and US3 are verification-level and do not block each other.
- **Polish (Phase 6)**: Depends on all desired user stories.

### User Story Dependencies

- **User Story 1 (P1)**: Depends on Phase 2 (T001, T002). No dependency on other stories.
- **User Story 2 (P2)**: Depends on US1's shared save intent (T004) for the folder positioning; independently testable via the existing resolver.
- **User Story 3 (P3)**: Depends on the null-fallback branch of T001; independently testable.

### Within Each User Story

- The pure derivation function (T001) and its tests (T002) come first.
- Android wrapper (T003) before the caller wiring (T004).
- Core implementation before the verification tasks (T005, T006).

### Parallel Opportunities

- T001 and T002 touch different files and can run in parallel (write function + write tests).
- T005 and T006 are independent verification tasks that can run in parallel after US1.

---

## Parallel Example: Foundational Phase

```bash
# Launch both foundational tasks together (different files):
Task: "Add pure function deriveParentDirectoryUri in core/src/commonMain/.../core/util/DocumentFolderUri.kt"
Task: "Add JVM unit tests in core/src/commonTest/.../core/util/DocumentFolderUriTest.kt"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 2 (Foundational): T001, T002.
2. Complete Phase 3 (User Story 1): T003, T004.
3. **STOP and VALIDATE**: open a mindmap from a folder, save, confirm the picker opens in that folder and overwrites in place.
4. Deploy/demo if ready.

### Incremental Delivery

1. Foundational → folder derivation works and is unit-tested.
2. Add US1 → picker opens in the mindmap's folder → test → MVP.
3. Add US2 → "Save As" verified → test.
4. Add US3 → new/demo fallback verified → test.
5. Polish → full suite + manual validation.

---

## Notes

- [P] tasks = different files, no dependencies.
- [Story] label maps task to a specific user story for traceability.
- The derivation function must never crash or fail a save: any parse ambiguity resolves to `null` (default location) — see data-model.md "Validation rules".
- This feature does not alter serialization or the `SaveTargetResolver` overwrite logic; the only behavioral change is which initial directory the picker presents (see contracts/saf-save-intent-contract.md).
- Commit after each task or logical group.
