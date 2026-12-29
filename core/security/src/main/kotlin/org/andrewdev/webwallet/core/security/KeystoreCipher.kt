package org.andrewdev.webwallet.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import timber.log.Timber
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encrypts the stored secrets (refresh token, trusted-device token) with an AES-256-GCM key that never leaves the
 * Android Keystore (docs/03 §1). The key needs no user authentication, so background work can refresh the session,
 * but it is usable only while the device is unlocked. StrongBox when the device has it, the TEE otherwise.
 *
 * Before Android 15 a phone without a screen lock cannot create a key that asks for an unlocked device: the
 * Keystore fails with "User ECDH key missing". Such a phone is never locked, so there the key is made without
 * that condition instead of leaving the person unable to sign in.
 */
@Singleton
class KeystoreCipher @Inject constructor() {

    private val keyStore: KeyStore by lazy { KeyStore.getInstance(PROVIDER).apply { load(null) } }

    /** The IV followed by the ciphertext; the IV is random per call, as GCM requires. */
    fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return cipher.iv + cipher.doFinal(plain)
    }

    fun decrypt(sealed: ByteArray): ByteArray {
        require(sealed.size > IV_BYTES) { "Sealed data is too short" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, sealed, 0, IV_BYTES))
        return cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES)
    }

    /** Forgets the key, so that whatever was encrypted with it is unreadable: part of a sign-out. */
    fun reset() {
        if (keyStore.containsAlias(ALIAS)) keyStore.deleteEntry(ALIAS)
    }

    @Synchronized
    private fun key(): SecretKey {
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        return firstWorking(KeyKind.entries) { generate(it.strongBox, it.unlockedDeviceRequired) }
    }

    private fun generate(strongBox: Boolean, unlockedDeviceRequired: Boolean): SecretKey {
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .setUserAuthenticationRequired(false)
            .setUnlockedDeviceRequired(unlockedDeviceRequired)
            .setIsStrongBoxBacked(strongBox)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(spec)
            generateKey()
        }
    }

    /** What to ask of the Keystore, the strongest first. */
    internal enum class KeyKind(val strongBox: Boolean, val unlockedDeviceRequired: Boolean) {
        STRONGBOX_UNLOCKED(strongBox = true, unlockedDeviceRequired = true),
        TEE_UNLOCKED(strongBox = false, unlockedDeviceRequired = true),
        STRONGBOX(strongBox = true, unlockedDeviceRequired = false),
        TEE(strongBox = false, unlockedDeviceRequired = false),
    }

    companion object {
        /**
         * The first of [kinds] the Keystore agrees to make. A refusal is a [ProviderException]: no StrongBox in the
         * phone, or no screen lock for a key that needs one. When all are refused, the last refusal is thrown.
         */
        internal fun <K, T> firstWorking(kinds: List<K>, make: (K) -> T): T {
            var refusal: ProviderException? = null
            for (kind in kinds) {
                try {
                    return make(kind)
                } catch (e: ProviderException) {
                    Timber.d(e, "The Keystore refused %s", kind)
                    refusal = e
                }
            }
            throw refusal ?: IllegalArgumentException("No kind of key to try")
        }

        const val ALIAS = "webwallet.session"
        private const val PROVIDER = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_BITS = 256
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
    }
}
