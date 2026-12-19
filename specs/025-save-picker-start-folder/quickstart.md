# Quickstart / Validation Guide: Save Picker Opens in Mindmap's Folder

**Feature**: 025-save-picker-start-folder | **Date**: 2026-12-19

How to verify the feature works end-to-end. See [contracts/saf-save-intent-contract.md](./contracts/saf-save-intent-contract.md) and [data-model.md](./data-model.md) for the derivation rules.

## Prerequisites

- Android emulator or device running API 26+ (the `EXTRA_INITIAL_URI` guard requires Oreo), and/or a desktop run configuration.
- The app built from this branch: `./gradlew :app:assembleDebug` (Android) or `./gradlew :app:run` (desktop).

## Automated validation

Run the JVM unit tests for the folder-derivation function:

```bash
./gradlew test
```

Expected: the new derivation cases pass, including:
- local-storage document URI → correct parent directory URI;
- volume-root document (no parent) → `null`;
- `android.resource` demo URI → `null`;
- non-`content` scheme → `null`;
- unrecognized provider document-ID format → `null` (no crash).

Run the full suite to confirm no regression in the existing save flow:

```bash
./gradlew test
./gradlew :app:lint
```

## Manual validation scenarios

### SC-001 / SC-002 — picker opens in the mindmap's folder

1. Create a mindmap, save it to a non-default folder (e.g. `Documents/Work`).
2. Close and reopen the mindmap from `Documents/Work`.
3. Edit a node, then tap **Save**.
4. **Expected**: the system file picker opens already positioned in `Documents/Work`, with the filename pre-filled.
5. Confirm the save. **Expected**: the file is overwritten in place, no duplicate `carte (1).mm` is created.

### SC-003 — new/demo mindmap unchanged

1. Tap **New** (or open the demo mindmap).
2. Tap **Save**.
3. **Expected**: the picker opens at the default location, exactly as before this feature.

### FR-005 — folder no longer available

1. Open a mindmap from a folder, then (outside the app) delete that folder.
2. Return to the app and tap **Save**.
3. **Expected**: the app falls back to the default location and the save still completes without error.

### Desktop — save dialog opens in the mindmap's folder

1. Launch the desktop app and open a mindmap from a folder (e.g. `~/Documents/Work`).
2. Edit a node, then trigger **Save**.
3. **Expected**: the native save dialog opens already positioned in `~/Documents/Work`, with the filename pre-filled.
4. Confirm the save. **Expected**: the file is overwritten in place.

## Notes

- The Android and desktop apps each have their own save flow; both are covered by this feature.
- The implementation details of the fix belong to `tasks.md` and the implementation phase; this guide only documents how to validate the behavior.
