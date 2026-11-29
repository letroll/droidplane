package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key

/**
 * Modificateurs physiquement enfoncés au moment de l'événement.
 *
 * [meta] est la touche `Cmd`/`Windows` ; [ShortcutMatcher] la traite comme
 * [ctrl] uniquement sur macOS.
 */
data class KeyModifiers(
    val ctrl: Boolean = false,
    val shift: Boolean = false,
    val alt: Boolean = false,
    val meta: Boolean = false,
)

/**
 * Résolution pure d'une combinaison de touches vers une liaison du registre.
 *
 * Aucun effet de bord, aucune allocation lourde : la liste des liaisons est
 * parcourue une seule fois par frappe.
 */
object ShortcutMatcher {

    fun match(
        key: Key,
        modifiers: KeyModifiers,
        context: ShortcutContext,
        scope: ShortcutScope,
        isMacOs: Boolean = isMacOs(),
        bindings: List<ShortcutBinding> = ShortcutRegistry.bindings,
    ): ShortcutBinding? {
        val primaryModifierPressed = modifiers.ctrl || (isMacOs && modifiers.meta)
        return bindings.firstOrNull { binding ->
            binding.scope == scope &&
                binding.combination.key == key &&
                binding.combination.ctrl == primaryModifierPressed &&
                binding.combination.shift == modifiers.shift &&
                binding.combination.alt == modifiers.alt &&
                binding.enabledWhen(context)
        }
    }
}
