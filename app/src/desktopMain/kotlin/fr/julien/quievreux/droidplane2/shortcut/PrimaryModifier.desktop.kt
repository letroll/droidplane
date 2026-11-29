package fr.julien.quievreux.droidplane2.shortcut

private val isMac: Boolean = System.getProperty("os.name")
    .orEmpty()
    .startsWith("Mac", ignoreCase = true)

actual fun isMacOs(): Boolean = isMac

actual fun primaryModifierLabel(): String = if (isMac) "⌘" else "Ctrl"
