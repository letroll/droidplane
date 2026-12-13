# Feature Specification: Multi-Map Parallel Editing & Adaptive Switching

**Feature Branch**: `022-multi-map-switching`
**Created**: 2026-12-05
**Status**: Draft
**Input**: User description: "travailler sur plusieurs cartes en parallèle, avec sur grand écran une bascule entre les cartes permises par un système d'onglet et sur un écran de mobile avec le titre de la carte dans la toolbar comme une liste déroulante lorsqu'une recherche n'est pas en cours"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Open and Edit Multiple Maps in Parallel (Priority: P1)

As a user, I want to open multiple mind maps simultaneously and switch between them without losing my unsaved edits, selection, or viewport state (zoom/pan) on each map.

**Why this priority**: Parallel multi-map state management is the core foundation required by both the desktop tab bar and the mobile toolbar dropdown.

**Independent Test**: Open two `.mm` files (or create a new map while one is open), edit a node in map A, switch to map B, edit a node in map B, switch back to map A, and verify map A's edits and state are preserved.

**Acceptance Scenarios**:

1. **Given** a map A is open with unsaved edits, **When** the user opens or creates map B, **Then** map A remains open in the session and map B becomes the active map.
2. **Given** maps A and B are both open, **When** the user switches from B to A, **Then** A's node tree, dirty state, selected node, and viewport state are preserved.
3. **Given** multiple maps are open, **When** the user closes one map, **Then** the map is removed from the open list (with unsaved-changes confirmation if dirty) and another open map becomes active.

---

### User Story 2 - Tab Bar Switching on Large Screens (Priority: P1)

As a desktop or large-screen user, I want a tab bar showing all open mind maps so I can see what is open at a glance and click a tab to switch or close a map.

**Why this priority**: Primary navigation UX requested for large screens.

**Independent Test**: On Desktop (or wide viewport), open 3 maps, verify 3 tabs are displayed with their titles and dirty indicator, click a tab to switch active map, and click a tab's close button to close it.

**Acceptance Scenarios**:

1. **Given** a large-screen layout (Desktop / expanded width), **When** one or more maps are open, **Then** a tab bar displays each open map's title (plus an unsaved indicator when modified) and highlights the active tab.
2. **Given** multiple tabs are displayed, **When** the user clicks an inactive tab, **Then** that map becomes active immediately.
3. **Given** a tab has a close action, **When** the user closes a tab, **Then** it prompts if unsaved changes exist and switches to an adjacent tab if it was active.

---

### User Story 3 - Toolbar Title Dropdown Switching on Mobile (Priority: P1)

As a mobile user, I want the map title in the top toolbar to act as a dropdown selector for switching between open maps when search is not active, so I can switch maps without taking up extra vertical screen space.

**Why this priority**: Primary navigation UX requested for mobile/compact screens.

**Independent Test**: On mobile/compact width with 2+ open maps and search inactive, tap the map title in the toolbar, verify a dropdown menu lists all open maps, select another map, and verify the active map switches. Activate search and verify the dropdown is not shown/triggered.

**Acceptance Scenarios**:

1. **Given** a mobile/compact layout with at least 2 open maps and search inactive, **When** the user taps the map title in the toolbar, **Then** a dropdown menu opens listing all open maps (with active indicator and unsaved marker).
2. **Given** the toolbar dropdown is open, **When** the user selects another map, **Then** the dropdown closes and the selected map becomes active.
3. **Given** search is active in the mobile toolbar, **When** the user interacts with the toolbar, **Then** the search input is shown as usual and the map-switcher dropdown is hidden/disabled.

---

### Edge Cases

- What happens if the user tries to open a file that is already open in another tab/entry? Focus the existing open map instead of opening a duplicate; if the existing session has unsaved changes, prompt the user to optionally discard unsaved changes and reload the unmodified version from disk.
- What happens when the last open map is closed? Either show an empty/welcome state or open a fresh empty map (consistent with current app behavior).
- What happens if a map has unsaved changes when closing its tab or closing the app? Prompt for confirmation before discarding.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The application MUST support holding multiple open mind map sessions simultaneously, each with its own `NodeManager`/tree state, file URI/path, dirty flag, selected node, collapsed nodes, and viewport state.
- **FR-002**: Opening an already-open file MUST switch to the existing open map rather than creating a duplicate, and if it has unsaved changes, MUST prompt the user to optionally reload the unmodified version from disk.
- **FR-003**: On large screens (Desktop and expanded/tablet layouts), the UI MUST display a tab bar allowing the user to switch between open maps and close individual maps.
- **FR-004**: On mobile/compact screens, when search is not active and multiple maps are open, the map title in the top toolbar MUST display a dropdown indicator (`ArrowDropDown`) and act as a dropdown selector listing open maps, with both switch and close actions per item.
- **FR-005**: On mobile/compact screens, when search IS active, the toolbar MUST prioritize the search UI and MUST NOT display the map-switcher dropdown.
- **FR-006**: Closing a modified map MUST prompt the user if there are unsaved changes.
- **FR-007**: Performing the save action MUST save the currently displayed (active) map session, using that session's root node and file target, and clear that session's dirty flag upon success.
- **FR-008**: Switching between tabs MUST NOT mutate or overwrite the root node of any open map session, and MUST restore the active session's root node and indexes in `NodeManager` (`restoreRootNode`).
- **FR-009**: Each tab/entry title and the mobile toolbar title MUST display the edited file's name without its extension or directory path (including URL-decoded `content://` URIs), falling back to the root node's text when the map has not yet been saved to a file.
- **FR-010**: Deleting or undoing deletion of a node MUST refresh the currently displayed node/root view rather than jumping to the deleted/restored node when viewing an ancestor, and MUST immediately update the active session's dirty state and snapshot.

### Key Entities

- **OpenMapSession** (or equivalent): Represents an open mind map instance (unique ID, title/display name, file path/URI, `NodeManager`/root state, `isDirty`, `selectedNodeId`, `collapsedNodeIds`, `viewportState`).

## Clarifications

### Session 2026-12-13

- Q: When the user triggers Save while multiple maps are open, which map is saved? → A: Save MUST target the currently displayed (active) map session and clear its dirty indicator.
- Q: Does switching tabs affect the root node of the displayed map, and what should the tab title be? → A: Switching tabs MUST NOT affect any map's root node; the tab title MUST be the edited file name without extension (and without any directory path or URL-encoded path segments), falling back to the root node text if unsaved.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Users can open at least 5 maps in parallel and switch between them in < 100ms without losing unsaved edits.
- **SC-002**: On Desktop/large screens, switching and closing maps via tabs works without regressions to existing keyboard shortcuts or canvas rendering.
- **SC-003**: On Mobile/compact screens, switching maps via the toolbar title dropdown works when search is inactive and never interferes with active search.
