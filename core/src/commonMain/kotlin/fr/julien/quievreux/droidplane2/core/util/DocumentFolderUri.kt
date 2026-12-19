package fr.julien.quievreux.droidplane2.core.util

/**
 * Derives the parent directory URI of a Storage Access Framework document URI,
 * so the system file picker can open already positioned in that folder.
 *
 * A document URI has the shape `content://<authority>/document/<encodedDocId>`
 * (or `content://<authority>/tree/<encodedDocId>`). The document ID encodes its
 * path with `%2F` for each path separator and `%3A` for the volume separator,
 * e.g. `primary%3ADocuments%2Fcarte.mm` identifies `carte.mm` inside `Documents`.
 *
 * @param documentUri the raw document URI string (e.g. from an `ACTION_OPEN_DOCUMENT` result).
 * @return the parent directory URI (`content://<authority>/document/<encodedParentId>`),
 *         or `null` when the folder cannot be determined: non-`content` scheme
 *         (including the demo `android.resource`), a document already at a volume
 *         root (no parent folder), or an unrecognized document-ID format.
 */
fun deriveParentDirectoryUri(documentUri: String): String? {
    val uri = documentUri.trim()
    if (uri.isEmpty()) return null

    if (!uri.startsWith("content://")) return null

    val authorityAndPath = uri.removePrefix("content://")
    val authority = authorityAndPath.substringBefore('/', "")
    if (authority.isEmpty()) return null

    val path = "/" + authorityAndPath.substringAfter('/', "")

    val encodedDocId = when {
        path.startsWith("/document/") -> path.removePrefix("/document/")
        path.startsWith("/tree/") -> path.removePrefix("/tree/")
        else -> return null
    }
    if (encodedDocId.isEmpty()) return null

    val separatorIndex = lastIndexOfEncodedSlash(encodedDocId)
    if (separatorIndex <= 0) return null

    val parentEncodedId = encodedDocId.substring(0, separatorIndex)
    if (parentEncodedId.isEmpty()) return null

    return "content://$authority/document/$parentEncodedId"
}

/**
 * Returns the index of the `%` in the last `%2F` / `%2f` (encoded `/`) occurrence,
 * or -1 when there is none.
 */
private fun lastIndexOfEncodedSlash(encoded: String): Int {
    var index = encoded.length - 3
    while (index >= 0) {
        if (encoded[index] == '%' &&
            encoded[index + 1] == '2' &&
            (encoded[index + 2] == 'F' || encoded[index + 2] == 'f')
        ) {
            return index
        }
        index--
    }
    return -1
}
