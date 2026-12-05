# Bug Assessment: Keyboard navigation Left arrow collapses child nodes instead of navigating to parent

- **Slug**: keyboard-nav-collapse-children
- **Created**: 2026-12-05T12:11:28+01:00
- **Source**: pasted text
- **Verdict**: valid
- **Severity**: medium

## Report (verbatim or summarized)

> lorsque je veux naviguer au clavier dans les nodes, l'utilisation de la flèche vers la racine de la carte réduit parfois les nodes enfant ce que je ne désire pas

## Symptom

When navigating the mind map with the keyboard, pressing the arrow key towards the root (`Key.DirectionLeft`) on an expanded node that has children collapses its child nodes instead of moving the selection to its parent node.

## Reproduction

1. Open a mind map with at least a root node, an expanded intermediate node (`parent`), and a child node under it.
2. Select the expanded intermediate node (which has children and is not collapsed).
3. Press the Left arrow key (`Key.DirectionLeft`) to navigate towards the root.
4. Observed: the intermediate node's children are collapsed (`toggleFold`), and selection stays on the intermediate node. Expected: selection moves to the parent node (towards the root) without collapsing the children.

## Suspected Code Paths

- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt:56-66` — `navigateLeft()` explicitly checks `if (selected.childNodes.isNotEmpty() && !isCollapsed(selected))` and returns `NavigationResult(null, toggleFold = selected)` before checking `selected.parentNode`.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt:109-113` — `ShortcutAction.NAVIGATE_LEFT` executes `result.toggleFold?.let { viewModel.toggleNodeCollapse(it) }`.
- `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt:66-75` — `leftCollapsesWhenExpandedWithChildren` currently asserts this collapse-first behavior.

## Root Cause Hypothesis

`NodeNavigation.navigateLeft` was intentionally implemented with a "collapse-first" rule (`if (selected.childNodes.isNotEmpty() && !isCollapsed(selected)) return NavigationResult(null, toggleFold = selected)`), mirroring tree-view conventions where Left collapses an expanded node before moving to its parent. However, in a mind map navigation context, the user expects Left to always navigate towards the parent/root, since folding/unfolding already has a dedicated `ShortcutAction.TOGGLE_FOLD` action. Confidence: high.

## Proposed Remediation

**Preferred**: Update `NodeNavigation.navigateLeft` in `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` to always navigate to `selected.parentNode` when `parent != null` (and return `NavigationResult(null)` at root), without returning `toggleFold = selected`. Update `NodeNavigationTest.kt` to replace `leftCollapsesWhenExpandedWithChildren` with a test verifying that Left on an expanded node with children moves to `parent` and leaves `toggleFold == null`.

**Alternatives**:
- Make collapse-on-left configurable via a user preference, if some users rely on the tree-view collapse-first behavior. Trade-off: adds settings complexity for a minor navigation preference.

**Files likely to change**:
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt`
- `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt`

**Tests to add or update**:
- Update `leftCollapsesWhenExpandedWithChildren` in `NodeNavigationTest.kt` to assert `target == parent` and `toggleFold == null` when navigating Left from an expanded node with children.
- Verify `leftReturnsNullAtRootWithoutChildren` and add/verify a test for root with children returning `NavigationResult(null)` (no `toggleFold`).

## Risks & Considerations

- Users accustomed to tree-view Left-to-collapse behavior will need to use the dedicated fold shortcut (`TOGGLE_FOLD`).
- `navigateRight` still unfolds a collapsed node (`if (isCollapsed(selected)) return NavigationResult(null, toggleFold = selected)`); confirm if that should remain as-is.

## Open Questions

- None.
