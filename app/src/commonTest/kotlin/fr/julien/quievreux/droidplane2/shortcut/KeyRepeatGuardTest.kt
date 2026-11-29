package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeyRepeatGuardTest {

    @Test
    fun firstPressIsHandled() {
        val guard = KeyRepeatGuard()
        assertTrue(guard.shouldHandle(Key.Delete))
    }

    @Test
    fun repeatedPressIsIgnoredUntilKeyUp() {
        val guard = KeyRepeatGuard()
        assertTrue(guard.shouldHandle(Key.Delete))
        assertFalse(guard.shouldHandle(Key.Delete))
        guard.onKeyUp(Key.Delete)
        assertTrue(guard.shouldHandle(Key.Delete))
    }

    @Test
    fun keysAreTrackedIndependently() {
        val guard = KeyRepeatGuard()
        assertTrue(guard.shouldHandle(Key.Delete))
        assertTrue(guard.shouldHandle(Key.F2))
        assertFalse(guard.shouldHandle(Key.Delete))
        guard.onKeyUp(Key.F2)
        assertTrue(guard.shouldHandle(Key.F2))
    }

    @Test
    fun clearReleasesEveryKey() {
        val guard = KeyRepeatGuard()
        assertTrue(guard.shouldHandle(Key.Tab))
        guard.clear()
        assertTrue(guard.shouldHandle(Key.Tab))
    }

    @Test
    fun unknownKeyUpIsHarmless() {
        val guard = KeyRepeatGuard()
        guard.onKeyUp(Key.F1)
        assertTrue(guard.shouldHandle(Key.F1))
    }
}
