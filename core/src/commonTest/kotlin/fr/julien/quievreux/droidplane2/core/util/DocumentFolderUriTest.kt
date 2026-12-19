package fr.julien.quievreux.droidplane2.core.util

import fr.julien.quievreux.droidplane2.core.testutils.KStringSpec
import io.kotest.matchers.shouldBe

class DocumentFolderUriTest : KStringSpec(setMain = false) {

    init {
        "deriveParentDirectoryUri returns the containing folder for a local-storage document" {
            deriveParentDirectoryUri(
                "content://com.android.externalstorage.documents/document/primary%3ADocuments%2Fcarte.mm"
            ) shouldBe "content://com.android.externalstorage.documents/document/primary%3ADocuments"
        }

        "deriveParentDirectoryUri strips only the last segment for a nested folder" {
            deriveParentDirectoryUri(
                "content://com.android.externalstorage.documents/document/primary%3ADocuments%2FWork%2Fcarte.mm"
            ) shouldBe "content://com.android.externalstorage.documents/document/primary%3ADocuments%2FWork"
        }

        "deriveParentDirectoryUri handles lowercase percent-encoding" {
            deriveParentDirectoryUri(
                "content://com.android.externalstorage.documents/document/primary%3aDocuments%2fcarte.mm"
            ) shouldBe "content://com.android.externalstorage.documents/document/primary%3aDocuments"
        }

        "deriveParentDirectoryUri returns null for a document at the volume root (no parent folder)" {
            deriveParentDirectoryUri(
                "content://com.android.externalstorage.documents/document/primary%3Acarte.mm"
            ) shouldBe null
        }

        "deriveParentDirectoryUri returns null for an unrecognized opaque document ID" {
            deriveParentDirectoryUri(
                "content://com.android.providers.downloads.documents/document/12345"
            ) shouldBe null
        }

        "deriveParentDirectoryUri returns null for the demo android.resource URI" {
            deriveParentDirectoryUri("android.resource://com.example/raw/example.mm") shouldBe null
        }

        "deriveParentDirectoryUri returns null for a non-content scheme" {
            deriveParentDirectoryUri("file:///storage/emulated/0/Documents/carte.mm") shouldBe null
        }

        "deriveParentDirectoryUri returns null for blank input" {
            deriveParentDirectoryUri("   ") shouldBe null
        }

        "deriveParentDirectoryUri returns null for a malformed content URI without a document path" {
            deriveParentDirectoryUri("content://com.example.authority") shouldBe null
        }
    }
}
