# Bug Fix: Desktop update button forwarded to the APK link instead of a platform-appropriate binary

- **Slug**: desktop-update-apk-link
- **Fixed**: 2026-12-05
- **Assessment**: ./assessment.md
- **Status**: applied

## Summary

The GitHub release parser now selects the download asset matching the runtime platform (`.apk` on Android, `.msi`/`.exe` on Windows, `.AppImage`/`.deb` on Linux, `.dmg`/`.zip` on macOS) instead of always picking the APK. The desktop update button therefore opens the browser at the desktop binary for the user's OS, and falls back to "View on GitHub" when a release carries no asset for that platform.

## Changes

| File | Change | Notes |
|------|--------|-------|
| `app/src/commonMain/.../update/UpdatePlatform.kt` | added | `UpdatePlatform` enum (ANDROID/WINDOWS/LINUX/MACOS/UNKNOWN) with `preferredAssetExtensions` priority list + `expect fun currentUpdatePlatform()` |
| `app/src/androidMain/.../update/UpdatePlatform.android.kt` | added | actual → `ANDROID` |
| `app/src/desktopMain/.../update/UpdatePlatform.desktop.kt` | added | actual maps `os.name` → WINDOWS/MACOS/LINUX/UNKNOWN (follows existing `PrimaryModifier.desktop.kt` convention) |
| `app/src/commonMain/.../update/GitHubRelease.kt` | modified | platform-aware asset selection in `fromJsonObject`/`fromJsonString` (new optional `platform` param, defaults to current platform); fields renamed `apkDownloadUrl`/`apkFileName`/`apkSize` → `downloadUrl`/`downloadFileName`/`downloadSize` |
| `app/src/commonMain/.../update/UpdateCheckerService.kt` | modified | `GitHubUpdateCheckerServiceImpl` gained a defaulted `platform` constructor param (production wiring in `AppKoinModule`/`MainViewModel` unchanged); passes it to release parsing |
| `app/src/commonMain/.../ui/dialog/UpdateAvailableDialog.kt` | modified | callback param renamed `apkUrl` → `downloadUrl`; uses `release.downloadUrl`; neutral fallback file name; preview updated |
| `app/src/commonMain/.../MainViewModel.kt`, `MainUiState.kt` | modified | `onDownloadAndInstall` callback signature renamed to `(downloadUrl, fileName)` |
| `app/src/androidMain/.../MainActivity.kt` | modified | lambda param renamed; still enqueues via `ApkDownloadHelper` (unchanged behavior on Android) |
| `app/src/desktopMain/.../ui/DesktopDroidplaneApp.kt` | modified | lambda renamed; `openUrlInBrowser(downloadUrl)` now receives the platform binary URL |
| `app/src/commonTest/.../update/UpdateCheckerServiceTest.kt` | modified + added tests | multi-platform fixture with realistic release asset names; 6 new selection/fallback tests; existing APK assertions now inject `platform = ANDROID` |
| `app/src/commonTest/.../MainViewModelTest.kt` | modified | fixtures renamed to `downloadUrl`/`downloadFileName` |
| `app/src/androidTest/.../UpdateDialogTest.kt` | modified | fixtures renamed; two APK-named tests renamed to asset-neutral names; fixed a pre-existing wrong assertion (see Deviations) |

## Diff Highlights

```kotlin
// UpdatePlatform.kt (common)
enum class UpdatePlatform {
    ANDROID, WINDOWS, LINUX, MACOS, UNKNOWN;
    val preferredAssetExtensions: List<String>
        get() = when (this) {
            ANDROID -> listOf(".apk")
            WINDOWS -> listOf(".msi", ".exe")
            LINUX -> listOf(".appimage", ".deb")
            MACOS -> listOf(".dmg", ".zip")
            UNKNOWN -> emptyList()
        }
}
expect fun currentUpdatePlatform(): UpdatePlatform
```

```kotlin
// GitHubRelease.kt — selection replaces the old ".apk-only" scan
private fun selectAsset(assets: JSONArray?, platform: UpdatePlatform): JSONObject? {
    if (assets == null) return null
    for (extension in platform.preferredAssetExtensions) {
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            if (asset.optString("name", "").endsWith(extension, ignoreCase = true)) return asset
        }
    }
    return null
}
```

```kotlin
// DesktopDroidplaneApp.kt — the button now forwards the platform binary
onDownloadAndInstall = { downloadUrl, _ ->
    // downloadUrl points to the release asset matching this platform
    // (.msi / .AppImage / .deb / .dmg), not the Android APK.
    openUrlInBrowser(downloadUrl)
},
```

## Tests Added or Updated

- `UpdateCheckerServiceTest::release parsing selects apk asset on Android platform` — pins ANDROID → `.apk`.
- `UpdateCheckerServiceTest::release parsing selects msi asset on Windows platform` — pins WINDOWS → `.msi`.
- `UpdateCheckerServiceTest::release parsing prefers AppImage over deb on Linux platform` — pins LINUX priority (`.AppImage` before `.deb`).
- `UpdateCheckerServiceTest::release parsing selects dmg asset on macOS platform` — pins MACOS → `.dmg`.
- `UpdateCheckerServiceTest::release parsing yields no download asset when platform has no matching asset` — pins that UNKNOWN never falls back to the APK (the reported bug).
- `UpdateCheckerServiceTest::release parsing yields no download asset when release has no asset for the platform` — pins the GitHub-page fallback path (apk-only release + WINDOWS → null).
- `UpdateCheckerServiceTest::checkForUpdates returns UpdateAvailable when remote release is newer` / `parses release without apk asset correctly` — updated to renamed fields + explicit `platform = ANDROID` injection so they are deterministic on every test target.
- `UpdateDialogTest::updateDialogShowsViewOnGithubWhenNoAssetAvailable` — now asserts "Download & Install" is absent and "View on GitHub" + "Later" are shown when no asset exists (previously asserted a button the dialog never renders).

## Local Verification

- `./gradlew :app:desktopTest` → BUILD SUCCESSFUL; `UpdateCheckerServiceTest` 17/17 passed (includes the 6 new tests), no failing suites.
- `./gradlew :app:testDebugUnitTest` (Android unit-test target, compiles `commonTest` + `expect`/`actual` for Android) → BUILD SUCCESSFUL; `UpdateCheckerServiceTest` 17/17, `MainViewModelTest` 59/59, zero failures across all result files.
- `./gradlew :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin` → BUILD SUCCESSFUL (Android main + instrumented-test sources compile; instrumented tests themselves require a device/emulator and were not executed here).
- Manual check: queried `https://api.github.com/repos/letroll/droidplane/releases/latest` (read-only) — real assets are `droidplane-1.0.49.apk`, `Droidplane-1.0.49.dmg`, `Droidplane-1.0.49.msi`, `Droidplane-1.0.49-x86_64.AppImage`, `droidplane_1.0.49_amd64.deb`. This answers assessment open question #1: desktop assets are **not** arch-specific (single `.dmg`, x86_64-only Linux builds), so OS-level matching without architecture detection is sufficient. The test fixture mirrors these real names.

## Deviations from Assessment

- **No arch detection** (assessment open question #1 resolved via the live release check): releases publish one `.dmg` and x86_64-only Linux assets, so `UpdatePlatform` matches on OS only. If arm64 Linux/macOS assets are published later, extend `preferredAssetExtensions` matching or add arch filtering.
- **Dialog stays browser-based on desktop** (assessment open question #2): the preferred remediation's "open the browser at the platform-matching asset URL" was implemented as-is; no in-app download on desktop.
- **Pre-existing broken assertion fixed**: `UpdateDialogTest::updateDialogShowsViewOnGithubWhenNoApk` asserted "Download & Install" is displayed when `apkDownloadUrl == null`, which contradicts `UpdateAvailableDialog` (it renders only "View on GitHub" + "Later" in that case). Corrected to `assertDoesNotExist()` as part of the test updates the assessment requested.
- **String resource untouched**: `update_download_install` ("Download & Install") was kept for both platforms — on desktop the user still downloads the installer and installs it, so the label remains accurate; the unused `update_no_apk_asset` string (id 1134) was left in place to keep the change minimal.
- Scope expansion: none — all touched files were listed in the assessment (the two new `UpdatePlatform` actual files are the "new expect/actual platform descriptor" it called for).

## Follow-ups

- Consider renaming the unused `update_no_apk_asset` string (or removing it) in a future cleanup.
- If the CI starts publishing arch-specific desktop assets (arm64), add architecture filtering to asset selection.
- Optional UX follow-up: a desktop-specific button label (e.g. "Download") via a new string resource, if "Download & Install" proves confusing.
- Instrumented `UpdateDialogTest` should be run on a device/emulator at least once (`:app:connectedDebugAndroidTest`) since only compilation was verified here.
