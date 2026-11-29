package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key

/**
 * Garde anti-répétition automatique.
 *
 * Une touche est considérée comme « déjà enfoncée » jusqu'à son `KeyUp`
 * (ou la perte de focus, qui appelle [clear]).
 */
class KeyRepeatGuard {

    private val pressedKeys = mutableSetOf<Key>()

    /**
     * Retourne `true` la première fois qu'une touche est vue enfoncée, puis
     * `false` pour chaque répétition tant qu'aucun `KeyUp` n'est survenu.
     */
    fun shouldHandle(key: Key): Boolean = pressedKeys.add(key)

    fun onKeyUp(key: Key) {
        pressedKeys.remove(key)
    }

    fun clear() {
        pressedKeys.clear()
    }
}
