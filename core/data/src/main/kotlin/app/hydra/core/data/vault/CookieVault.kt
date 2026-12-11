package app.hydra.core.data.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encrypts cookie files at rest with an AES-256-GCM key held in the Android Keystore (§69).
 *
 * The key never leaves the keystore; only ciphertext is written to disk.
 */
@Singleton
public class CookieVault
    @Inject
    constructor() {
        private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

        /** Encrypts [plaintext] and writes it to [target]. */
        public fun write(
            target: File,
            plaintext: String,
        ) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            target.parentFile?.mkdirs()
            target.writeBytes(iv + ciphertext)
        }

        /** Reads and decrypts [source], or null when it is missing or unreadable. */
        public fun read(source: File): String? {
            if (!source.exists()) return null
            return runCatching {
                val bytes = source.readBytes()
                val iv = bytes.copyOfRange(0, GCM_IV_BYTES)
                val ciphertext = bytes.copyOfRange(GCM_IV_BYTES, bytes.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            }.getOrNull()
        }

        /** Deletes the encrypted file. */
        public fun delete(target: File) {
            runCatching { target.delete() }
        }

        /** Encodes bytes for diagnostic display without exposing secrets. */
        public fun fingerprint(target: File): String {
            if (!target.exists()) return "absent"
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            return Base64.encodeToString(digest.digest(target.readBytes()), Base64.NO_WRAP).take(12)
        }

        private fun secretKey(): SecretKey {
            val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) return existing.secretKey
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(
                KeyGenParameterSpec
                    .Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                    ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            return generator.generateKey()
        }

        private companion object {
            const val ANDROID_KEYSTORE = "AndroidKeyStore"
            const val KEY_ALIAS = "hydra_cookie_vault"
            const val TRANSFORMATION = "AES/GCM/NoPadding"
            const val GCM_IV_BYTES = 12
            const val GCM_TAG_BITS = 128
        }
    }
