package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key

/**
 * Combinaison de touches normalisée, indépendante de la plateforme.
 *
 * [ctrl] représente le modificateur principal : `Ctrl` sur Windows/Linux et
 * `Ctrl` **ou** `Cmd` sur macOS (résolu par [ShortcutMatcher]).
 */
data class KeyCombination(
    val key: Key,
    val ctrl: Boolean = false,
    val shift: Boolean = false,
    val alt: Boolean = false,
) {
    init {
        require(key !in MODIFIER_KEYS) { "A modifier key cannot be used as the main key" }
    }

    private companion object {
        val MODIFIER_KEYS = setOf(
            Key.CtrlLeft,
            Key.CtrlRight,
            Key.ShiftLeft,
            Key.ShiftRight,
            Key.AltLeft,
            Key.AltRight,
            Key.MetaLeft,
            Key.MetaRight,
        )
    }
}

/** Portée d'interception d'une liaison. */
enum class ShortcutScope {
    /** Canevas de carte focalisé : touches simples et combinaisons de nœud. */
    MAP,

    /** Racine de l'écran : commandes applicatives, après les champs de texte. */
    GLOBAL,
}

/** Catégorie affichée dans la référence des raccourcis. */
enum class ShortcutCategory {
    FILES,
    EDIT,
    SEARCH,
    NAVIGATION,
    VIEW,
    HELP,
}

/**
 * Liaison déclarative entre une combinaison et une action.
 *
 * [enabledWhen] doit être total : il retourne `false` plutôt que lever une
 * exception pour tout contexte.
 */
data class ShortcutBinding(
    val combination: KeyCombination,
    val action: ShortcutAction,
    val scope: ShortcutScope,
    val category: ShortcutCategory,
    val enabledWhen: (ShortcutContext) -> Boolean = { true },
    val freeplaneLabel: String? = null,
)
