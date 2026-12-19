# Contract: SAF Save Intent (initial folder positioning)

**Feature**: 025-save-picker-start-folder | **Date**: 2026-12-19

The app interacts with the Android system file picker through the Storage Access Framework. This contract documents the intent shape the save flow emits, so the picker opens in the mindmap's folder.

## Producer

`core/src/androidMain/.../core/extensions/ActivityExtensions.kt` — `buildCreateDocumentIntent(filename, initialUri)`, invoked from `MainActivity.launchFileSavingIntent(...)`.

## Intent shape

| Extra / field | Value | Notes |
|---------------|-------|-------|
| `action` | `Intent.ACTION_CREATE_DOCUMENT` | Save-a-copy action. |
| `category` | `Intent.CATEGORY_OPENABLE` | Standard. |
| `type` | `*/*` | Any MIME type. |
| `Intent.EXTRA_TITLE` | `filename` | Pre-filled name (FR-002); unchanged by this feature. |
| `DocumentsContract.EXTRA_INITIAL_URI` | `parentFolderUri` (directory URI) | **Changed** — now the mindmap's parent folder, not the document URI. Omitted when `null`. |

## Behavior contract

- **Given** the active mindmap has a derivable parent folder, **then** the emitted intent carries `EXTRA_INITIAL_URI` pointing to that directory, and the picker opens there.
- **Given** the parent folder cannot be derived (`null`), **then** the extra is omitted and the picker opens at the default location (no regression for new/demo mindmaps).
- `EXTRA_INITIAL_URI` is only set on API 26+ (existing guard in `buildCreateDocumentIntent`).

## Result contract (unchanged)

On `RESULT_OK`, the returned document URI is resolved by `SaveTargetResolver.resolve(...)` into one of:

- `WriteNewFile` — new file or changed name → write to the new URI.
- `DirectOverwrite` — same URI reselected → overwrite in place.
- `ConfirmOverwrite` — platform duplicate URI → in-app overwrite confirmation.

This feature does not alter the result resolution; it only changes which initial directory the picker presents.
