# Data Model: Save Picker Opens in Mindmap's Folder

**Feature**: 025-save-picker-start-folder | **Date**: 2026-12-19

This feature introduces no new persistent state. It adds a **derived value** (the parent folder URI) computed on demand from the existing mindmap URI.

## Entities

### `MindMapUri` (existing — `data/src/commonMain/.../data/model/MindMapUri.kt`)

A thin value type wrapping the active mindmap's URI string. Reused unchanged.

| Field | Type | Description |
|-------|------|-------------|
| `value` | `String` | Raw URI string (e.g. `content://com.android.externalstorage.documents/document/primary%3ADocuments%2Fcarte.mm`, `file:///...`, `android.resource://...`). |
| `scheme` | `String?` | Derived: the URI scheme (`content`, `file`, `android.resource`, …). |
| `path` | `String?` | Derived: the path portion after the scheme/authority. |
| `lastPathSegment` | `String?` | Derived: the final path segment (used for display-name fallback). |

### Parent folder URI (new, derived — not stored)

| Field | Type | Description |
|-------|------|-------------|
| `parentFolderUri` | `String?` | The directory URI that the save picker should open in. Derived on demand from `MindMapUri`; `null` when it cannot be determined. |

## Derivation rules

Given the active `MindMapUri`:

1. If the scheme is not `content`, or is `android.resource` (the demo mindmap), the result is `null` (FR-003 — default location).
2. Extract the document ID from the `content://` URI (the segment after `/document/` or `/tree/`).
3. Strip the last path segment of the document ID (after the last `:` or `/`) to obtain the parent document ID.
4. Rebuild a directory **document** URI for that parent (via `DocumentsContract.buildDocumentUri`).
5. If any step is not possible (volume root with no parent, unrecognized format), the result is `null`.

`null` means "fall back to the default location" — the save intent is launched without `EXTRA_INITIAL_URI`, which is exactly today's behavior.

## Save-flow sequence (context — unchanged except the initial-URI source)

1. User taps Save → `MainViewModel.launchSaveFile(filesDirPath)` serializes to a temp file and emits `MainUiState.pendingSaveTempFile`.
2. `MainActivity` observes `pendingSaveTempFile` and calls `launchFileSavingIntent(filename, initialUri)`.
3. **Changed**: `initialUri` becomes the derived `parentFolderUri` of `viewModel.getMapUri()` (instead of the document URI itself).
4. `buildCreateDocumentIntent(filename, initialUri)` sets `EXTRA_TITLE` and, when `initialUri != null`, `EXTRA_INITIAL_URI`.
5. The picker opens in the parent folder; the returned URI is resolved by `SaveTargetResolver` as today (in-place overwrite, confirm-overwrite, or write-new).

## Validation rules

- The derived URI must never cause a crash or a failed save: any parse ambiguity resolves to `null`.
- The pre-filled filename (FR-002) must remain the current mindmap name, sourced from `getSaveFilename()` / `getMindmapFileName()` — unchanged by this feature.
