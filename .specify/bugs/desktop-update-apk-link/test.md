# Bug Verification: Desktop update button forwarded to the APK link instead of a platform-appropriate binary

- **Slug**: desktop-update-apk-link
- **Tested**: 2026-12-05
- **Assessment**: ./assessment.md
- **Fix**: ./fix.md
- **Result**: verified

## Summary

The bug no longer reproduces. On the desktop target the update dialog's "Download & install" button now opens the browser at the release asset matching the user's platform (on Linux: the `.AppImage`) instead of the Android `.apk` link. The original symptom was reproduced once pre-fix by code inspection, exercised post-fix by (a) automated unit tests on both targets, (b) a live parse of the actual v1.0.49 GitHub release through the shipped desktop classes, and (c) a manual GUI reproduction performed by the user on the running desktop app, who confirmed the button now leads to the correct platform binary. No regressions were found.

## Checks Performed

| Check | Command / Action | Result | Notes |
|-------|------------------|--------|-------|
| Reproduction (post-fix, GUI) | Manual test by the user on the running desktop app (v1.0.48 vs release v1.0.49): update dialog shown, "Download & install" clicked | **pass** | User-reported: "j'ai testé moi même c'est corrigé". Agent had captured the live dialog state (screenshot of window `DroidPlane2` showing "Update Available: v1.0.49" with the three buttons) before the manual test; automated `xdotool` click attempts were inconclusive (X11/Wayland input quirks), so the click step is credited to the user's manual run, not to agent automation. |
| New / updated tests | `./gradlew :app:desktopTest` and `./gradlew :app:testDebugUnitTest` (forced re-run) | **pass** | `UpdateCheckerServiceTest` 17/17 (6 new platform-selection/fallback tests), `MainViewModelTest` 59/59. |
| Regression suite | Same two Gradle test tasks, full suites | **pass** | 198 tests / 0 failures / 0 errors on each target (desktop JVM and Android unit-test). |
| Type-check / compile | `./gradlew :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin` | **pass** | Android main + instrumented-test sources compile with renamed `downloadUrl`/`downloadFileName`/`downloadSize` fields. |
| Live platform asset parse | jshell reflection over compiled desktop classes + live GitHub API (release v1.0.49) | **pass** | `currentUpdatePlatform()=LINUX` on this machine; selection per platform verified against the real release (see excerpts). |
| Lint / type-check (style) | — | **not-run** | No ktlint/detekt/lint style tooling configured in the build. |

## Output Excerpts

Live parse of the real v1.0.49 release through the shipped `GitHubRelease` code (post-fix):

```
currentUpdatePlatform() on this machine = LINUX
ANDROID -> tag=v1.0.49 file=droidplane-1.0.49.apk
WINDOWS -> tag=v1.0.49 file=Droidplane-1.0.49.msi
LINUX   -> tag=v1.0.49 file=Droidplane-1.0.49-x86_64.AppImage
MACOS   -> tag=v1.0.49 file=Droidplane-1.0.49.dmg
UNKNOWN -> tag=v1.0.49 file=null   (dialog falls back to "View on GitHub")
```

Pre-fix behavior (assessment, code path `GitHubRelease.kt:26-42`): the parser matched only `*.apk`, so every platform — desktop included — received the APK URL. Post-fix, the same release yields the AppImage on Linux.

Test suites (fresh forced runs, 2026-12-05):

```
desktopTest:        tests=198 failures=0 errors=0
testDebugUnitTest:  tests=198 failures=0 errors=0
UpdateCheckerServiceTest (both targets): tests=17 failures=0
MainViewModelTest:  tests=59  failures=0
```

GUI state observed on the running app before the user's manual test (window `DroidPlane2`, screenshot): dialog "Update Available: v1.0.49" with "View on GitHub", "Later", "Download & install" — i.e. steps 1–3 of the assessment reproduction exercised live; step 4 (click → browser URL) completed by the user manually.

## Residual Risks

- **No architecture detection**: current releases publish a single `.dmg` and x86_64-only Linux assets, so OS-level matching suffices today. If arm64 Linux/macOS assets are published later, `UpdatePlatform.preferredAssetExtensions` matching must be extended (flagged in the assessment's open questions).
- **Agent-side GUI automation was inconclusive** (X11/Wayland synthetic-input quirks); the click step of the reproduction rests on the user's manual test rather than on agent-driven automation. The underlying URL selection is independently proven by the live parse check and unit tests.
- Instrumented `UpdateDialogTest` was compile-checked only; it still requires a device/emulator run (`:app:connectedDebugAndroidTest`) at least once.
- The unused `update_no_apk_asset` string resource (id 1134) remains in `AppRes.kt`; harmless, flagged for cleanup in `fix.md`.

## Recommendation

Close the bug — verified end-to-end. The desktop update button now forwards to the platform-appropriate binary (manually confirmed by the user on the live app, and independently confirmed by unit tests on both targets plus a live parse of the real release). The Android path is unchanged and the full regression suites are green. No re-assessment is needed.
