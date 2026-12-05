package fr.julien.quievreux.droidplane2.update

/**
 * Runtime platform used to pick the release asset matching the current device
 * when an application update is available.
 */
enum class UpdatePlatform {
    ANDROID,
    WINDOWS,
    LINUX,
    MACOS,
    UNKNOWN;

    /**
     * Release asset filename extensions accepted for this platform, in priority order.
     * The first matching asset wins during release parsing.
     */
    val preferredAssetExtensions: List<String>
        get() = when (this) {
            ANDROID -> listOf(".apk")
            WINDOWS -> listOf(".msi", ".exe")
            LINUX -> listOf(".appimage", ".deb")
            MACOS -> listOf(".dmg", ".zip")
            UNKNOWN -> emptyList()
        }
}

/**
 * Returns the [UpdatePlatform] of the device currently running the app.
 */
expect fun currentUpdatePlatform(): UpdatePlatform
