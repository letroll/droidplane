# Implementation Plan: Save Picker Opens in Mindmap's Folder

**Branch**: `025-save-picker-start-folder` | **Date**: 2026-12-19 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/025-save-picker-start-folder/spec.md`

## Summary

When the user saves a mindmap that was opened from an existing file, the system file picker must open already positioned in the folder that contains that file (with the current filename pre-filled). Today the save flow passes the mindmap's **document** URI as `DocumentsContract.EXTRA_INITIAL_URI`, which does not reliably position the picker in the containing folder — the picker typically lands at a default location (e.g. "Recent" or "Downloads") instead.

The fix derives the **parent folder** from the mindmap's URI and pre-positions the save dialog there, with a graceful fallback to the current behavior when the folder cannot be derived:

- **Android**: derive the parent directory URI from the `content://` document URI and pass it as `DocumentsContract.EXTRA_INITIAL_URI`.
- **Desktop**: derive the parent directory path from the `file://` URI and set it via AWT `FileDialog.setDirectory(...)`.

The change is localized to the save-dialog construction path and does not touch serialization or data integrity.

## Technical Context

**Language/Version**: Kotlin (JVM 21 / Java 21 toolchain), Android Gradle Plugin 8.7+, Compose Multiplatform

**Primary Dependencies**: Jetpack Compose (Material 3), Koin (BOM 4.0+), AndroidX Activity Result API, Android Storage Access Framework (`DocumentsContract`, `ACTION_CREATE_DOCUMENT`), AWT `FileDialog` (desktop)

**Storage**: Android Storage Access Framework — `content://` document URIs (Android); plain file paths — `file://` URIs (desktop)

**Testing**: Kotest + JUnit Platform (JVM `commonTest`), MockK, Turbine; Compose UI tests (`androidTest`)

**Target Platform**: Android (minSdk 26 / Oreo, targetSdk 35) **and** desktop (Compose Multiplatform / AWT)

**Project Type**: mobile + desktop app (Kotlin Multiplatform — `androidMain` / `commonMain` / `desktopMain`)

**Performance Goals**: Save-dialog launch perceived latency unchanged (< 1 s); folder derivation is a constant-time string operation.

**Constraints**:
- `EXTRA_INITIAL_URI` is honored only on API 26+ (already guarded in `buildCreateDocumentIntent`).
- No new heavy dependencies (constitution: YAGNI, official Jetpack APIs preferred).
- File saving remains atomic (constitution IV); this change only affects picker positioning.
- I/O stays off the main thread (constitution V).
- Method cyclomatic complexity ≤ 20 (constitution VI).

**Scale/Scope**: Single-user app (mobile + desktop); one active mindmap at a time.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Pre-design | Post-design | Notes |
|-----------|-----------|-------------|-------|
| I. Modular Separation of Concerns | ✅ PASS | ✅ PASS | Derivation helper is generic/Android-specific and lands in `:core` (`androidMain`), next to `buildCreateDocumentIntent`; no new `:core` → `:data`/`:app` dependency. |
| II. Unidirectional Data Flow & State Consistency | ✅ PASS | ✅ PASS | No new state; intent construction stays in the Activity layer, reading `getMapUri()` from the ViewModel. |
| III. Test-Driven Verification | ✅ PASS | ✅ PASS | The folder-derivation function is pure and unit-tested on JVM. |
| IV. Freeplane Format Compatibility & Data Integrity | ✅ PASS | ✅ PASS | Serialization/overwrite logic untouched; only picker positioning changes. |
| V. Performance, Responsiveness & Simplicity | ✅ PASS | ✅ PASS | Constant-time string/Uri manipulation; no I/O added. |
| VI. SOLID & Cyclomatic Complexity | ✅ PASS | ✅ PASS | Single-purpose function, complexity well under 20. |

## Project Structure

### Documentation (this feature)

```text
specs/025-save-picker-start-folder/
├── plan.md              # This file
├── research.md          # Phase 0 output — folder-derivation decision
├── data-model.md        # Phase 1 output — MindMapUri + parent-folder concept
├── quickstart.md        # Phase 1 output — validation guide
├── contracts/           # Phase 1 output — SAF save-intent contract
└── tasks.md             # Phase 2 output (NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
core/
├── src/androidMain/kotlin/fr/julien/quievreux/droidplane2/core/extensions/
│   └── ActivityExtensions.kt        # buildCreateDocumentIntent + new folder-derivation helper
├── src/commonTest/kotlin/...        # (if pure-string logic is extracted) JVM unit tests

app/
├── src/androidMain/kotlin/fr/julien/quievreux/droidplane2/MainActivity.kt   # launchFileSavingIntent caller (Android)
├── src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt # pickAndSaveFile + initialDirectoryFor (desktop)
├── src/commonMain/kotlin/fr/julien/quievreux/droidplane2/helper/SaveTargetResolver.kt  # unchanged
└── src/commonTest/kotlin/.../MainViewModelTest.kt                          # existing save-flow tests

data/
└── src/commonMain/kotlin/fr/julien/quievreux/droidplane2/data/model/MindMapUri.kt   # existing URI model (unchanged)
```

**Structure Decision**: Single-project Kotlin Multiplatform layout. The fix touches `:core` (Android SAF helper) and both `:app` platform save flows — `MainActivity` (Android) and `DesktopDroidplaneApp` (desktop). `MindMapUri` (in `:data`) is reused as the input type for the derivation helpers; no new module or package is introduced.

## Complexity Tracking

> No constitution violations — this section intentionally left empty.
