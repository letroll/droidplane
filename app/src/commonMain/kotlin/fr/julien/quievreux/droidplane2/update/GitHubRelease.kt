package fr.julien.quievreux.droidplane2.update

import org.json.JSONArray
import org.json.JSONObject

/**
 * Domain entity representing a release retrieved from GitHub.
 *
 * [downloadUrl], [downloadFileName] and [downloadSize] point to the release asset
 * matching the platform the release was parsed for (APK on Android, .msi/.exe on
 * Windows, .AppImage/.deb on Linux, .dmg/.zip on macOS). They are null when the
 * release carries no asset for that platform.
 */
data class GitHubRelease(
    val tagName: String,
    val name: String,
    val publishedAt: String,
    val body: String,
    val htmlUrl: String,
    val downloadUrl: String? = null,
    val downloadFileName: String? = null,
    val downloadSize: Long? = null
) {
    companion object {
        fun fromJsonObject(
            json: JSONObject,
            platform: UpdatePlatform = currentUpdatePlatform()
        ): GitHubRelease {
            val tagName = json.getString("tag_name")
            val name = json.optString("name").ifBlank { tagName }
            val publishedAt = json.optString("published_at", "")
            val body = json.optString("body", "")
            val htmlUrl = json.getString("html_url")

            val asset = selectAsset(json.optJSONArray("assets"), platform)

            return GitHubRelease(
                tagName = tagName,
                name = name,
                publishedAt = publishedAt,
                body = body,
                htmlUrl = htmlUrl,
                downloadUrl = asset?.getString("browser_download_url"),
                downloadFileName = asset?.optString("name", "")?.ifBlank { null },
                downloadSize = asset?.optLong("size", 0L)
            )
        }

        fun fromJsonString(
            jsonStr: String,
            platform: UpdatePlatform = currentUpdatePlatform()
        ): GitHubRelease = fromJsonObject(JSONObject(jsonStr), platform)

        /**
         * Returns the first asset whose name ends with an extension preferred by
         * [platform], trying extensions in priority order. Null when the release
         * carries no asset for that platform.
         */
        private fun selectAsset(assets: JSONArray?, platform: UpdatePlatform): JSONObject? {
            if (assets == null) return null
            for (extension in platform.preferredAssetExtensions) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    if (asset.optString("name", "").endsWith(extension, ignoreCase = true)) {
                        return asset
                    }
                }
            }
            return null
        }
    }
}
