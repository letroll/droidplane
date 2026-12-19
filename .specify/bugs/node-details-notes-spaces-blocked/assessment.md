# Bug Assessment: Spaces blocked in node details and notes

- **Slug**: node-details-notes-spaces-blocked
- **Created**: 2026-12-19
- **Source**: pasted text
- **Verdict**: valid
- **Severity**: medium

## Report (verbatim)

> les espaces dans les détails et les notes d'un node sont bloqués.

Translated: "The spaces in the details and notes of a node are blocked."

## Symptom

When editing a node's **details** or **notes** (and the rich-text title) through the inspector's Content tab, the user cannot type a space character normally: consecutive spaces collapse into one, and leading/trailing spaces are silently dropped. The fields are expected to accept arbitrary free-form text, including multiple and leading spaces.

## Reproduction

1. Open a mindmap and select a node, opening the properties inspector (Content tab).
2. Focus the **Details** (or **Notes**) rich editor, leaving it in the default "Preview" mode.
3. Type text containing a leading space or two consecutive spaces, e.g. `hello␣␣world`.
4. Observe: the second space (and any leading space) is removed as you type; the rendered value collapses whitespace.

## Suspected Code Paths

- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/HybridRichContentEditor.kt:143-161` — PREVIEW mode binds the `OutlinedTextField` to `plainContent` (a `remember(value)`-keyed, trimmed, whitespace-collapsed plain text) and, on change, re-wraps the raw typed text into `<html><body><p>…</p></body></html>`. This is the core lossy round-trip.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/HybridRichContentEditor.kt:144-145` — `.trim()` plus `extractPlainText` normalization strips/collapses spaces.
- `data/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/data/util/HtmlTextExtractor.kt:24-27` — `extractPlainText` collapses every whitespace run to a single space and trims ends, so spaces are non-idempotent across the plain→HTML→plain cycle.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/inspector/ContentTab.kt:133-150` — details and notes both use `HybridRichContentEditor` in PREVIEW mode by default.

## Root Cause Hypothesis

**Confidence: high.** The default PREVIEW mode of `HybridRichContentEditor` edits a *derived plain-text* view of the stored HTML, then re-serializes it to HTML on every keystroke. `HtmlTextExtractor.extractPlainText` deliberately collapses whitespace (`whitespaceRegex.replace(it, " ")` then line-end `.trim()` then whole-result `.trim()`) and the editor applies a further `.trim()`. Because the field's value is also `remember(value)`-keyed and re-derived from the normalized HTML, any space that normalization would remove (consecutive spaces, leading/trailing spaces) never survives the round trip. In SOURCE mode the bug does not occur because the raw HTML is edited directly.

## Proposed Remediation

**Preferred**: Rework the PREVIEW-mode editing so it no longer destroys ad-hoc whitespace. Two concrete levers, ideally combined:

- Do **not** `trim()` the extracted plain text, and preserve the user's raw spacing. Replace `extractPlainText(value).trim()` (and the internal `.trim()` calls in `extractPlainText`) with a whitespace-preserving extraction for the editor, or escape spaces as `&nbsp;` on the way back into HTML so consecutive/leading spaces survive.
- When re-emitting HTML from the preview (`onValueChange`), wrap the typed text without collapsing it (currently a bare `<p>$newPlainText</p>` loses nothing itself, but the *next* extraction collapses it — so the real fix is making the extraction idempotent for spaces, e.g. encode runs of spaces).

Concretely, the fix should make a round trip `plainText → HTML → plainText` stable for spaces (including trailing and doubled spaces), either by emitting `&nbsp;`/`&#160;` for spaces or by not collapsing whitespace in the extractor path used by the editor.

**Alternatives**:
- Default details/notes/title editors to SOURCE mode (edit raw HTML). Fixes the symptom but is a poor UX default and doesn't address the underlying lossy extraction.
- Make `extractPlainText` preserve whitespace globally. Cleaner data model but changes behavior for every consumer of the extractor (e.g. title stripping, search indexing), so it needs broader regression coverage.

**Files likely to change**:
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/components/HybridRichContentEditor.kt`
- `data/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/data/util/HtmlTextExtractor.kt`
- `data/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/data/util/*` (extractor tests)
- `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/ui/components/*` (editor tests, if added)

**Tests to add or update**:
- Unit test for `HtmlTextExtractor` documenting the current whitespace-collapsing behavior and, after the fix, asserting space preservation (multiple/leading spaces) across a plain→HTML→plain round trip.
- A `HybridRichContentEditor`/ContentTab-level test asserting that typing two spaces or a leading space retains them in the resulting node `detailsText`/`noteText`.

## Risks & Considerations

- Changing `extractPlainText` to preserve whitespace may alter title display, plain-text title stripping, and search/indexing consumers that rely on collapsing. Scope the change narrowly or add a dedicated editor path.
- HTML escaping must remain correct (`&nbsp;` / `&#160;` must not double-decode; see `decodeHtmlEntities` which already maps them to spaces).
- Rich-formatting toolbar actions (`wrapWithTag`, `wrapWithList`) operate on the raw value; ensure the fix does not regress bold/italic/list behavior.

## Open Questions

- [NEEDS CLARIFICATION: none — root cause is directly evident in `HybridRichContentEditor` PREVIEW mode and `HtmlTextExtractor`.]
