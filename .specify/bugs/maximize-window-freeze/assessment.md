# Bug Assessment: Program freezes when maximizing window on a large screen

- **Slug**: maximize-window-freeze
- **Created**: 2026-12-05T12:18:27+01:00
- **Source**: pasted text
- **Verdict**: likely valid, needs reproduction
- **Severity**: high

## Report (verbatim or summarized)

> lorsque je maximise la fenêtre du programe sur mon grand écran, le programme freeze

## Symptom

When maximizing the desktop application window on a large screen, the program becomes unresponsive (freezes).

## Reproduction

1. Launch the DroidPlane2 desktop application on a large screen.
2. Maximize the application window.
3. Observed: the program freezes. Expected: the window resizes smoothly and remains responsive.

[NEEDS CLARIFICATION: Which OS / display server (Linux X11/Wayland, Windows, macOS) and screen resolution/DPI scaling does this occur on?]
[NEEDS CLARIFICATION: Does the freeze happen on an empty/small map or only with a large mind map?]

## Suspected Code Paths

- `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/main.kt:23-33` — `Window(onCloseRequest = ::exitApplication, title = "DroidPlane2")` uses default `WindowState` and default Skiko rendering configuration without render API fallback or resize diagnostics.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapCanvasScreen.kt:74-138` — `BoxWithConstraints` recomposes the mind map canvas (`MindMapCloudLayer`, edge/node layers) on window resize; large surface allocation or heavy recomposition on a large/HiDPI display could trigger a stall or Skiko/GPU driver deadlock.

## Root Cause Hypothesis

No explicit infinite layout loop (`onGloballyPositioned` mutating state, etc.) was found in `app/src`. The freeze is most likely caused either by a Skiko/Compose Desktop GPU rendering or surface-resize deadlock on large/HiDPI displays (common on Linux X11/Wayland with OpenGL/Vulkan), or by heavy canvas/bitmap reallocation during `BoxWithConstraints` recomposition at high resolution. Confidence: low (needs reproduction and thread dump / Skiko render API test).

## Proposed Remediation

**Preferred**:
1. Reproduce locally on a large/HiDPI display and capture a thread dump (`jstack <pid>`) during the freeze to distinguish between a UI-thread deadlock, Skiko native render hang, or CPU-bound recomposition.
2. Test launching with `-Dskiko.renderApi=SOFTWARE` vs default hardware rendering to isolate GPU/Skiko surface-resize issues.
3. If caused by Skiko hardware rendering on Linux/large screens, configure a safe render API fallback or document the JVM flag; if caused by Compose recomposition/allocation, throttle or optimize the resize-dependent canvas layers in `MindMapCanvasScreen.kt`.

**Files likely to change**:
- `app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/main.kt` (if Skiko/window configuration is needed)
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapCanvasScreen.kt` (if canvas resize recomposition is the bottleneck)

**Tests to add or update**:
- Desktop UI resize/maximize smoke test or benchmark at large viewport dimensions (e.g., 3840x2160) if reproducible in Compose.

## Risks & Considerations

- Switching Skiko to software rendering globally could reduce frame rate on smooth pan/zoom gestures.

## Open Questions

- [NEEDS CLARIFICATION: Which OS / display server (Linux X11/Wayland, Windows, macOS) and screen resolution/scaling does this occur on?]
- [NEEDS CLARIFICATION: Does the freeze happen with an empty/small map or only with a large mind map?]
- [NEEDS CLARIFICATION: Does launching with `-Dskiko.renderApi=SOFTWARE` avoid the freeze?]
