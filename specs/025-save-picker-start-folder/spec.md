# Feature Specification: Save Picker Opens in Mindmap's Folder

**Feature Branch**: `025-save-picker-start-folder`

**Created**: 2026-12-19

**Status**: Draft

**Input**: User description: "lors d'une sauvegarde d'une mindmap déjà enregistré. Le file picker doit démarrer automatiquement dans le dossier dans lequel la mindmap existe."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Save an opened mindmap in place (Priority: P1)

A user opens an existing mindmap from a specific folder (for example, their "Work" folder), makes changes, and taps Save. The save dialog should already be positioned in that same folder with the current filename pre-filled, so the user can confirm the save immediately without manually navigating the folder tree.

**Why this priority**: This is the core reported pain point — every in-place save currently forces the user to re-navigate to the mindmap's folder, which is slow, error-prone, and risks saving to the wrong location.

**Independent Test**: Open a mindmap from folder X, edit a node, tap Save, and verify the save dialog is already showing folder X with the correct filename. This can be tested and delivered on its own.

**Acceptance Scenarios**:

1. **Given** a mindmap was opened from folder "Work", **When** the user taps Save, **Then** the save dialog opens already positioned in folder "Work".
2. **Given** a mindmap was opened from folder "Work", **When** the user taps Save, **Then** the filename field is pre-filled with the mindmap's current name.
3. **Given** the save dialog is positioned in the mindmap's folder, **When** the user confirms the save, **Then** the mindmap is saved in place and no duplicate file is created.

---

### User Story 2 - "Save As" starts from the current folder (Priority: P2)

A user wants to save the currently open mindmap to a nearby folder (for example, a subfolder of, or a sibling to, the folder the mindmap came from). The save dialog should default to the mindmap's current folder as the starting point, so the user only needs a short navigation rather than starting from scratch.

**Why this priority**: It is a natural extension of the in-place save improvement and removes repeated navigation when creating nearby copies or exports.

**Independent Test**: Open a mindmap from folder "Work", tap Save, change the filename, and confirm the dialog started in "Work" and allows saving elsewhere.

**Acceptance Scenarios**:

1. **Given** a mindmap opened from folder "Work", **When** the user initiates a save and changes the filename, **Then** the dialog starts in folder "Work" and permits choosing a different destination.
2. **Given** the user chooses a different destination, **When** the save completes, **Then** a new file is written to the chosen destination and the original file is left unchanged.

---

### User Story 3 - New and demo mindmaps keep the default location (Priority: P3)

A user creates a brand-new mindmap (or opens the built-in demo mindmap) and saves it. Because there is no existing file location, the save dialog should fall back to the system's default location, exactly as today.

**Why this priority**: This guards against regressions — the new behavior must only apply when the mindmap genuinely has an existing file location.

**Independent Test**: Create a new mindmap and tap Save; verify the dialog opens at the default location, unchanged from current behavior.

**Acceptance Scenarios**:

1. **Given** a brand-new mindmap with no file location, **When** the user taps Save, **Then** the dialog opens at the default location.
2. **Given** the demo mindmap, **When** the user taps Save, **Then** the dialog opens at the default location.

---

### Edge Cases

- The mindmap was opened from a cloud storage provider (for example, Google Drive) rather than local storage. The dialog should open in that provider's folder when the platform supports it, and otherwise degrade gracefully to the default location without failing the save.
- The mindmap's original folder has been deleted, or the app has lost permission to access it. The save must still complete by falling back to the default location rather than erroring out.
- The mindmap's filename contains characters or an extension that the destination provider treats specially. Saving must not corrupt or rename the file unexpectedly.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: When a user saves a mindmap that was opened from an existing file, the system MUST open the save dialog positioned in the folder that contains that file.
- **FR-002**: The save dialog MUST pre-fill the current mindmap's filename.
- **FR-003**: When the mindmap has no existing file location (a new mindmap or the demo mindmap), the system MUST open the save dialog at the default location.
- **FR-004**: The positioned-folder behavior MUST apply regardless of where the mindmap was opened from (local storage, removable storage, or a cloud provider the platform supports).
- **FR-005**: If the mindmap's original folder is no longer available, the system MUST fall back to the default location and still allow the save to complete.
- **FR-006**: The saved file MUST contain the same mindmap content as the current state; the positioning change MUST NOT alter the data written.
- **FR-007**: Confirming a save from the mindmap's own folder MUST overwrite the existing file in place without creating a duplicate.

### Key Entities *(include if feature involves data)*

- **Mindmap document**: The open mindmap, which carries a display name and, when opened from disk, a file location (the folder that contains it).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: When saving a mindmap opened from a folder, the save dialog is positioned in that folder in at least 95% of cases, requiring no manual navigation by the user.
- **SC-002**: A user can complete an in-place save of an existing mindmap without navigating the folder tree.
- **SC-003**: Saving a brand-new mindmap or the demo mindmap still opens the dialog at the default location (no regression).
- **SC-004**: No duplicate files are created when a user confirms an in-place save.

## Assumptions

- The feature applies to **both** the Android app (system storage picker) and the desktop app (native file dialog); each has its own save flow that must open in the mindmap's folder.
- "Folder" means the directory that directly contains the mindmap file, not an ancestor or the app's default download location.
- Cloud-provider positioning is best-effort: where the platform cannot position the dialog inside a specific provider folder, falling back to the default location is acceptable and must not break saving.
- The existing overwrite-confirmation behavior (for when the platform creates a temporary duplicate) remains unchanged by this feature.
