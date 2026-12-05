# Bug Assessment: Desktop update button forwards to the APK link instead of a platform-appropriate binary

- **Slug**: desktop-update-apk-link
- **Created**: 2026-12-05
- **Source**: pasted text
- **Verdict**: valid
- **Severity**: medium

## Report (verbatim or summarized)

> when there are an update available on desktop, the button forward to the apk link. It should be adapted binary to the platform

No URL was supplied (pasted text only), so no fetch was performed.

## Symptom

When an update is available, the update dialog's primary button on the **desktop** target opens the browser at the release's **Android `.apk` asset** URL. Desktop users are sent a link to an Android package that cannot run on their OS; they should instead be offered (or at least taken to) the binary matching their platform (`.deb` / `.AppImage` on Linux, `.msi` on Windows, `.dmg` on macOS).

## Reproduction

1. Build/run the desktop (JVM Compose) target of the app.
2. Trigger an update check while a newer GitHub release exists (`triggerUpdateCheck` runs automatically at startup, `DesktopDroidplaneApp.kt:218`).
3. The `UpdateAvailableDialog` appears; its confirm button is labeled "Download & install" (`update_download_install`).
4. Clicking it calls `openUrlInBrowser(apkUrl)` (`DesktopDroidplaneApp.kt:195-196`), which opens the browser at the `*.apk` asset URL from the GitHub release.
5. Expected: a link/download appropriate to the desktop platform (or the release page itself), not the APK.

## Suspected Code Paths

- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/update/GitHubRelease.kt:26-42` — the release parser only scans assets ending in `.apk` and exposes `apkDownloadUrl` / `apkFileName` / `apkSize`. No desktop asset is ever captured, so the rest of the flow has no platform binary to offer.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/dialog/UpdateAvailableDialog.kt:130-151` — the confirm button unconditionally invokes `onDownloadAndInstall(release.apkDownloadUrl, ...)` whenever `apkDownloadUrl != null`, regardless of platform.
- `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/ui/DesktopDroidplaneApp.kt:191-204` — desktop wiring: `onDownloadAndInstall = { apkUrl, _ -> openUrlInBrowser(apkUrl) }`, i.e. it just browses the APK URL.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt:1459-1478` — `checkForUpdates` passes the callback through unchanged; the APK-centric naming (`apkUrl`) leaks into the common API.
- `.github/workflows/android_release.yml:245-309` — confirms releases actually publish `.deb`, `.AppImage`, `.msi` and `.dmg` assets alongside the `.apk`, so the correct binaries exist upstream; only the client ignores them.

## Root Cause Hypothesis

The update pipeline was built Android-first: `GitHubRelease` extracts only the `.apk` asset, and the shared `UpdateAvailableDialog` + `MainViewModel` API are named and typed around an APK download. The desktop target reuses this path and simply opens the APK URL in a browser. Since the CI release already uploads per-platform desktop binaries, the fix is a client-side asset-selection problem, not a release-content problem. **Confidence: high** — the code path from release JSON to browser URL is fully traced and matches the reported symptom exactly.

## Proposed Remediation

**Preferred**: Make asset selection platform-aware in the common layer. Extend `GitHubRelease` (or introduce a small `PlatformAsset` concept) to also capture the desktop binaries (`.deb`, `.AppImage`, `.msi`, `.dmg`, and ideally `.exe`/`.zip` variants if published) alongside the APK, and add an expect/actual (or injected) platform identifier in the `update` package that reports the current runtime platform and architecture (e.g. Linux-x64/arm64, Windows-x64, macOS-x64/aarch64 — note `build-desktop` produces per-arch artifacts for macOS). Have `GitHubRelease`/`UpdateCheckerService` select the asset matching the current platform, and rename the dialog/VM callback surface from `apkUrl` to something neutral like `downloadUrl`/`asset`. On desktop, the "Download & install" button then opens the browser at the platform-matching asset URL; on Android nothing changes (still `.apk` via `ApkDownloadHelper`). If no matching asset exists for the platform, fall back to the existing "View on GitHub" behavior (already implemented when `apkDownloadUrl == null`).

**Alternatives**:
- Minimal change: on desktop only, always route the confirm button to `release.htmlUrl` (the GitHub release page) instead of a direct asset link. Trade-off: one extra click for the user, but far less code and no arch-detection logic; still strictly better than the APK link.
- Full in-app auto-update on desktop (download the binary, prompt to run it). Trade-off: significantly more work (signature checks, self-replacement, per-OS installers), out of scope for this bug.

**Files likely to change**:
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/update/GitHubRelease.kt`
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/update/UpdateCheckerService.kt` (asset selection, if not done in `GitHubRelease`)
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/dialog/UpdateAvailableDialog.kt` (neutral naming / platform-appropriate label)
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/MainViewModel.kt` and `MainUiState.kt` (callback rename)
- `app/src/desktopMain/.../ui/DesktopDroidplaneApp.kt` (consume the platform asset URL)
- `app/src/androidMain/.../MainActivity.kt` (follow the rename; behavior unchanged)
- New expect/actual platform descriptor, e.g. `app/src/commonMain/.../update/Platform.kt` + `androidMain`/`desktopMain` actuals

**Tests to add or update**:
- `app/src/commonTest/.../update/UpdateCheckerServiceTest.kt`: fixture releases containing `.apk` + `.deb` + `.AppImage` + `.msi` + `.dmg`; assert the selected asset per (simulated) platform, and the fallback to GitHub page when no matching asset exists.
- `UpdateDialogTest` (androidTest) / dialog preview: verify the button label and callback fire with the platform asset, not hard-coded to APK.
- `MainViewModelTest.kt` (lines ~1431, ~1494 use APK fixtures): update fixtures to the renamed fields and add a desktop-platform case.

## Risks & Considerations

- **Renaming the common callback** (`onDownloadAndInstall(apkUrl, ...)`) touches Android, desktop and tests; keep it mechanical to avoid regressions on the Android DownloadManager path (`ApkDownloadHelper`).
- **Architecture detection on desktop** (x64 vs arm64) matters for macOS `.dmg` and possibly Linux builds; if per-arch assets exist and are mis-selected, users get a binary for the wrong CPU. Verify actual asset names in a real release before implementing.
- **String resources**: `update_download_install` ("Download & install") may need platform-neutral rewording for desktop; check `AppRes.kt` string tables.
- **No API/migration/perf impact**; purely client-side update-flow logic.

## Open Questions

- [NEEDS CLARIFICATION: Do the GitHub releases publish arch-specific desktop assets (e.g. separate x64/arm64 `.dmg`), or one universal binary per OS? This determines whether arch detection is required.]
- [NEEDS CLARIFICATION: Should desktop attempt direct download of the platform binary, or is opening the browser at the asset URL (current UX, correct URL) sufficient for this fix?]
