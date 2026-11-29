package fr.julien.quievreux.droidplane2.shortcut

/** Vrai sur macOS, où `Cmd` agit comme `Ctrl`. */
expect fun isMacOs(): Boolean

/** Libellé du modificateur principal affiché dans la référence des raccourcis. */
expect fun primaryModifierLabel(): String
