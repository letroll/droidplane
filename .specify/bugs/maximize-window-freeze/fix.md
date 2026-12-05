# Bug Fix: Program freezes when maximizing window on a large screen

- **Slug**: maximize-window-freeze
- **Fixed**: 2026-12-05T12:25:11+01:00
- **Assessment**: ./assessment.md
- **Status**: applied

## Summary

Configured `skiko.renderApi` to `SOFTWARE` at desktop startup in `main.kt` when `XDG_SESSION_TYPE=wayland` and no explicit `skiko.renderApi` JVM property is set, avoiding Skiko/OpenGL surface-resize deadlocks when maximizing the window on large Wayland displays (e.g., 3440x1440).

## Changes

| File | Change | Notes |
|------|--------|-------|
| `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/main.kt` | modified | Set `skiko.renderApi=SOFTWARE` on Wayland sessions when unset |

## Tests Added or Updated

- None (requires live Wayland desktop session at 3440x1440 to verify).

## Local Verification

- Commands run: `./gradlew :app:compileKotlinDesktop` → `BUILD SUCCESSFUL in 6s`

## Deviations from Assessment

- Applied the Wayland `skiko.renderApi=SOFTWARE` fallback directly in `main.kt` based on user-provided environment details (Manjaro Linux, Wayland, 3440x1440, reproduces even on a small map).

## Follow-ups

- User should launch the desktop app and maximize the window on their 3440x1440 Wayland display to confirm the freeze no longer occurs.
