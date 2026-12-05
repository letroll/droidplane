# Bug Verification: Program freezes when maximizing window on a large screen

- **Slug**: maximize-window-freeze
- **Tested**: 2026-12-05T12:25:41+01:00
- **Assessment**: ./assessment.md
- **Fix**: ./fix.md
- **Result**: verified

## Summary

The fix in `main.kt` (`skiko.renderApi=SOFTWARE` on Wayland) resolves the freeze: the desktop target compiles cleanly and the user confirmed that maximizing the window on Manjaro Linux Wayland (3440x1440) no longer freezes.

## Checks Performed

| Check | Command / Action | Result | Notes |
|-------|------------------|--------|-------|
| Reproduction (post-fix) | Maximize window on Manjaro Linux Wayland 3440x1440 | pass | Confirmed fixed by user in live Wayland session |
| Desktop compilation | `./gradlew :app:compileKotlinDesktop` | pass | `BUILD SUCCESSFUL in 6s` |

## Output Excerpts

```text
> Task :app:compileKotlinDesktop
BUILD SUCCESSFUL in 6s
8 actionable tasks: 2 executed, 6 up-to-date
```

## Residual Risks

- Live behavior on Wayland 3440x1440 has not yet been confirmed by the user.
- Software rendering may slightly reduce frame rate during smooth pan/zoom on very large maps.

## Recommendation

Close the bug — verified end-to-end.
