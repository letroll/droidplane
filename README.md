# Droidplane

A Kotlin Multiplatform application to view and edit [Freeplane](https://docs.freeplane.org/) Mind Maps (`.mm`) on Android and Desktop (Windows, Linux, macOS).

<!-- TOC -->
* [Droidplane](#droidplane)
    * [Supported Platforms & Downloads](#supported-platforms--downloads)
    * [Features](#features)
    * [Keyboard Shortcuts](#keyboard-shortcuts)
    * [Freeplane Document Types Supported](#freeplane-document-types-supported)
    * [Author](#author)
    * [Contributor](#contributor)
<!-- TOC -->

### Supported Platforms & Downloads

Official releases are automatically published for all major platforms simultaneously on the [Releases](../../releases) page:
* **Android**: APK package (`droidplane-<version>.apk`)
* **Linux (Debian/Ubuntu)**: Debian package (`droidplane_<version>_amd64.deb`)
* **Linux (Universal)**: AppImage (`Droidplane-<version>-x86_64.AppImage`) — fonctionne sur toute distribution Linux x64 sans installation : `chmod +x Droidplane-*.AppImage && ./Droidplane-*.AppImage`
* **Windows**: Native installer (`Droidplane-<version>.msi`)
* **macOS**: Apple disk image (`Droidplane-<version>.dmg`)

### Features

* [X] Mind Map Canvas View (Pan, Zoom, 2D Tree Layout)
* [X] List View with Breadcrumb Navigation
* [X] Full Text Search with Match Navigation
* [X] Node Creation (Add Child, Add Sibling)
* [X] Node Deletion with Undo
* [X] Comprehensive Node Properties Inspector (Bottom sheet on phone, side panel on tablet)
* [X] Safe Atomic XML Save (`.mm.tmp` -> `.mm`) with 100% Round-Trip Preservation

### Keyboard Shortcuts

Droidplane ships Freeplane-compatible keyboard shortcuts for physical keyboards (desktop and Android with an external keyboard). Shortcuts are context-aware: single-key shortcuts never fire while typing in a text field, and modal dialogs suspend map editing. On macOS, `Cmd` is accepted as an equivalent of `Ctrl`.

A full reference is available in-app via **Menu → Keyboard shortcuts**, and the binding table and precedence rules are documented in [`specs/020-freeplane-keyboard-shortcuts/contracts/keyboard-shortcuts.md`](specs/020-freeplane-keyboard-shortcuts/contracts/keyboard-shortcuts.md).

Highlights:
* `Tab` / `Insert` — add a child node
* `F2` — open the node inspector (Content tab)
* `Delete` — delete the selected node (with confirmation)
* `Ctrl+Z` — undo the last deletion
* `Ctrl+Enter` — open the node link
* `Space` — fold / unfold the node
* `Ctrl+F` / `Ctrl+G` / `Ctrl+Shift+G` — search and navigate results
* `Ctrl+N` / `Ctrl+O` / `Ctrl+S` — new / open / save mind map
* `Alt+Left` / `Alt+Up` / `Alt+Down` — navigate up / zoom in / zoom out
* `Ctrl+C` — copy node text
* `F1` — open help (demo map)
* `Ctrl+Q` — quit (with unsaved-changes guard)
* `Esc` — close dialog → exit search → go to root

### Freeplane Document Types Supported

* **Core & Rich Text**: Plain text titles and formatted rich XHTML (`<richcontent TYPE="NODE">`) with visual formatting preview and raw source editing.
* **Details & Notes**: Expandable secondary node details (`TYPE="DETAILS"`) and extended note annotations (`TYPE="NOTE"`).
* **Metadata & Attributes**: Key-value metadata tables (`<attribute NAME="..." VALUE="...">`) and hyperlinks (`LINK` - URLs and internal `#ID_` targets).
* **Visual Presentation**: Node shapes (`STYLE`: `bubble`, `oval`, `rectangle`, `fork`), text colors (`COLOR`), surface fill colors (`BACKGROUND_COLOR`), font sizing and styles (`BOLD`, `ITALIC`).
* **Cloud Grouping**: Subtree enclosing clouds (`<cloud>`) with custom tint colors and outline shapes (`ROUND_RECT`, `ARC`, etc.).
* **Branch Edge Styling**: Custom edge lines connecting nodes to parents (`<edge>`), supporting `linear` straight lines, `bezier` curves, hidden edges (`hide_edge`), line widths, and stroke colors.
* **Connectors**: Cross-topic arrow links (`<arrowlink>`) with custom colors, arrowheads, and middle text labels.
* **Formulas & External Objects**: LaTeX mathematical notation (`LatexNodeHook`) and external image attachments (`ExternalObject`).
* **Desktop Hooks & Script Preservation**: Preserves unedited desktop Freeplane hooks (`MapStyle`, scripts, automatic layout) byte-for-byte on round-trip saves, with editable script text.

### Author
**Benedikt Köppel**

### Contributor
**Julien Quiévreux**
