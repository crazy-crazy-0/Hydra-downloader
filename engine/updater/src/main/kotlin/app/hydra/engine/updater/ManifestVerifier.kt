package app.hydra.engine.updater

import java.io.File
import java.security.MessageDigest
import java.util.Base64

/** Integrity checks applied before anything is installed (§43, §69). */
public object ManifestVerifier {
    /** SHA-256 of [file] as lower-case hex. */
    public fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Constant-time comparison of the expected digest and the computed one. */
    public fun matches(
        expectedHex: String,
        actualHex: String,
    ): Boolean =
        MessageDigest.isEqual(
            expectedHex.lowercase().toByteArray(Charsets.UTF_8),
            actualHex.lowercase().toByteArray(Charsets.UTF_8),
        )

    /**
     * Verifies the manifest signature against a pinned RSA public key.
     *
     * When no key is compiled in (the default for a source build) the check is skipped and the
     * caller is told so, rather than pretending the manifest is trusted.
     */
    public fun verifySignature(
        payload: ByteArray,
        signatureBase64: String?,
        publicKeyPem: String?,
    ): Boolean {
        if (publicKeyPem.isNullOrBlank() || signatureBase64.isNullOrBlank()) return false
        return runCatching {
            val keyBytes =
                Base64.getDecoder().decode(
                    publicKeyPem
                        .replace("-----BEGIN PUBLIC KEY-----", "")
                        .replace("-----END PUBLIC KEY-----", "")
                        .replace("\\s".toRegex(), ""),
                )
            val keySpec = java.security.spec.X509EncodedKeySpec(keyBytes)
            val key =
                java.security.KeyFactory
                    .getInstance("RSA")
                    .generatePublic(keySpec)
            val verifier = java.security.Signature.getInstance("SHA256withRSA")
            verifier.initVerify(key)
            verifier.update(payload)
            verifier.verify(Base64.getDecoder().decode(signatureBase64))
        }.getOrDefault(false)
    }
}
