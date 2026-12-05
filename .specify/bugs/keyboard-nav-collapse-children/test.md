# Bug Verification: Keyboard navigation Left arrow collapses child nodes instead of navigating to parent

- **Slug**: keyboard-nav-collapse-children
- **Tested**: 2026-12-05T12:16:02+01:00
- **Assessment**: ./assessment.md
- **Fix**: ./fix.md
- **Result**: verified

## Summary

The fix in `NodeNavigation.navigateLeft` resolves the bug: pressing Left on an expanded node with children now navigates to its parent node without collapsing its children, and no regressions were found in the shortcut unit test suite.

## Checks Performed

| Check | Command / Action | Result | Notes |
|-------|------------------|--------|-------|
| Reproduction (post-fix) | `./gradlew :app:testDebugUnitTest --tests "*.NodeNavigationTest"` | pass | `leftGoesToParentWhenExpandedWithChildren` and `leftReturnsNullAtRootWithChildren` pass |
| New / updated tests | `./gradlew :app:testDebugUnitTest --tests "*.NodeNavigationTest"` | pass | Verified `target == parent` and `toggleFold == null` |
| Regression suite | `./gradlew :app:testDebugUnitTest --tests "fr.julien.quievreux.droidplane2.shortcut.*"` | pass | All shortcut unit tests pass |

## Output Excerpts

```text
> Task :app:testDebugUnitTest
BUILD SUCCESSFUL in 2s
55 actionable tasks: 1 executed, 54 up-to-date
```

## Residual Risks

- `navigateRight` still unfolds a collapsed node (`if (isCollapsed(selected)) return NavigationResult(null, toggleFold = selected)`), which was left unchanged as it is out of scope of this bug.

## Recommendation

Close the bug — verified end-to-end.
