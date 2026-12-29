package org.andrewdev.webwallet.core.security

import org.andrewdev.webwallet.core.security.KeystoreCipher.KeyKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.security.ProviderException

/** Which key is made when the Keystore refuses the stronger ones (docs/03 §1). */
class KeystoreCipherTest {

    @Test
    fun `the strongest key is asked for first and nothing else when it works`() {
        val asked = mutableListOf<KeyKind>()

        val made = KeystoreCipher.firstWorking(KeyKind.entries) { kind -> kind.also(asked::add) }

        assertEquals(KeyKind.STRONGBOX_UNLOCKED, made)
        assertEquals(listOf(KeyKind.STRONGBOX_UNLOCKED), asked)
    }

    @Test
    fun `a phone without a screen lock gets a key that does not ask for an unlocked device`() {
        val made = KeystoreCipher.firstWorking(KeyKind.entries) { kind ->
            if (kind.unlockedDeviceRequired) throw ProviderException("User ECDH key missing")
            if (kind.strongBox) throw ProviderException("No StrongBox")
            kind
        }

        assertEquals(KeyKind.TEE, made)
    }

    @Test
    fun `a phone without StrongBox keeps the unlocked device condition`() {
        val made = KeystoreCipher.firstWorking(KeyKind.entries) { kind ->
            if (kind.strongBox) throw ProviderException("No StrongBox")
            kind
        }

        assertEquals(KeyKind.TEE_UNLOCKED, made)
    }

    @Test
    fun `when every key is refused the last refusal is thrown`() {
        val refusals = KeyKind.entries.associateWith { ProviderException(it.name) }

        val thrown = assertThrows(ProviderException::class.java) {
            KeystoreCipher.firstWorking(KeyKind.entries) { kind -> throw refusals.getValue(kind) }
        }

        assertSame(refusals[KeyKind.TEE], thrown)
    }

    @Test
    fun `another failure is not taken for a refusal`() {
        assertThrows(IllegalStateException::class.java) {
            KeystoreCipher.firstWorking(KeyKind.entries) { error("broken") }
        }
    }
}
