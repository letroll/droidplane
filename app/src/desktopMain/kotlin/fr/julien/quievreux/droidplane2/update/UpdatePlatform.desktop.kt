package fr.julien.quievreux.droidplane2.update

private val osName: String = System.getProperty("os.name").orEmpty()

actual fun currentUpdatePlatform(): UpdatePlatform = when {
    osName.startsWith("Windows", ignoreCase = true) -> UpdatePlatform.WINDOWS
    osName.startsWith("Mac", ignoreCase = true) || osName.contains("Darwin", ignoreCase = true) -> UpdatePlatform.MACOS
    osName.contains("Linux", ignoreCase = true) -> UpdatePlatform.LINUX
    else -> UpdatePlatform.UNKNOWN
}
