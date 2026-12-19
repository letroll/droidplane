# Research: Save Picker Opens in Mindmap's Folder

**Feature**: 025-save-picker-start-folder | **Date**: 2026-12-19

## Unknowns resolved

The single technical unknown was: **how does the app make the Android system file picker open in the mindmap's containing folder when saving an existing file?**

## Decision

Derive the **parent directory URI** from the mindmap's `content://` document URI and pass that (instead of the document URI) as `DocumentsContract.EXTRA_INITIAL_URI` on the `ACTION_CREATE_DOCUMENT` intent, using a best-effort pure function with a graceful `null` fallback.

- The derivation is a string/Uri transformation: take the document ID of the current URI, strip its last path segment, and rebuild a directory URI.
- For the local-storage provider (`com.android.externalstorage.documents`), the document ID is `<volume>:<relative/path>` (e.g. `primary:Documents/carte.mm`); the parent is obtained by removing the segment after the last `:` or `/`, then rebuilt as a directory **document** URI via `DocumentsContract.buildDocumentUri(authority, parentId)`.
- For other providers (e.g. Google Drive), the same generic stripping is attempted; if the scheme/authority is not a recognized document provider or the parent cannot be determined, the helper returns `null` and the save intent falls back to the existing behavior (no `EXTRA_INITIAL_URI`).

## Rationale

- `EXTRA_INITIAL_URI` is the documented mechanism for pre-positioning the documents navigator, and the system "does its best to launch the navigator" at that location. It is most reliably interpreted as a **directory** (tree) URI; passing the **document** URI is why the picker currently fails to land in the right folder.
- Stripping the last segment is constant-time, adds no I/O, and keeps the save flow on the existing code path (no new dependency).
- A `null` fallback preserves current behavior for new/demo mindmaps (which already skip the extra) and for any provider whose ID format we cannot parse — matching FR-003/FR-005 (default-location fallback, save still completes).

## Alternatives considered

| Alternative | Trade-off / why rejected |
|-------------|--------------------------|
| `DocumentFile.fromSingleUri(context, uri)?.parentFile?.uri` (androidx.documentfile) | More robust across providers, but pulls in the `androidx.documentfile` dependency, requires a `Context` (complicates pure testing), and can still return null without a persisted tree permission. Rejected in favor of a dependency-free, testable pure function. |
| Keep passing the document URI (current behavior) | Does not fix the reported bug — the picker does not reliably open the containing folder. |
| `DocumentsContract.findDocumentPath(...)` (API 21+) | Works but requires `ContentResolver` queries on the main design path, is provider-specific, and is heavier than needed for this feature. Rejected. |
| Persist the parent tree URI at open time (`ACTION_OPEN_DOCUMENT_TREE`) | Changes the open flow and adds persisted-permission complexity; overkill when the parent can be derived from the already-held document URI. Rejected. |

## Testability note

The core of the derivation is pure string manipulation (URI scheme/authority/document-ID → parent document-ID → directory URI). This should be extracted into a JVM-testable function (commonTest) so the following cases are covered without a device:

- Local-storage document URI → correct parent directory URI.
- Document at a volume root (no parent) → `null` (fallback).
- `android.resource` (demo) URI → `null`.
- Non-`content` scheme → `null`.
- Provider with an unrecognized document-ID format → `null` (no crash).

The Android-specific Uri building (via `DocumentsContract.buildDocumentUri`) stays in `:core` `androidMain`, wrapping the pure function.
