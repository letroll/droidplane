# Bug Fix: Keyboard navigation Left arrow collapses child nodes instead of navigating to parent

- **Slug**: keyboard-nav-collapse-children
- **Fixed**: 2026-12-05T12:14:46+01:00
- **Assessment**: ./assessment.md
- **Status**: applied

## Summary

Updated `NodeNavigation.navigateLeft` to always navigate to `selected.parentNode` (or return `NavigationResult(null)` at root) without collapsing child nodes. Updated `NodeNavigationTest` to assert this behavior.

## Changes

| File | Change | Notes |
|------|--------|-------|
| `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` | modified | Removed collapse-first branch in `navigateLeft` |
| `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` | modified | Replaced `leftCollapsesWhenExpandedWithChildren` with `leftGoesToParentWhenExpandedWithChildren` and `leftReturnsNullAtRootWithChildren` |

## Tests Added or Updated

- `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt::leftGoesToParentWhenExpandedWithChildren` — verifies Left on an expanded node with children moves selection to its parent and leaves `toggleFold == null`.
- `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt::leftReturnsNullAtRootWithChildren` — verifies Left on the root node with children returns `target == null` and `toggleFold == null`.

## Local Verification

- Commands run: `./gradlew :app:testDebugUnitTest --tests "*.NodeNavigationTest"` → `BUILD SUCCESSFUL in 30s`

## Deviations from Assessment

None.

## Follow-ups

- None.
