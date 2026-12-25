// TODO: Validate
package com.streamchanneler.app.data.secrets

import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// The format is described in the website repository's documentation/encrypted-secrets.md. The website and the browser
// userscript use the same format, so any change must be made in all three.

// TODO: Validate
/** The user's encrypted secrets as the server returns them from /users/me/secret-vault. */
data class SecretVault(
    val keyDerivationIterations: Int,
    val keyDerivationSaltBase64: String,
    val passwordWrappedSecretsKeyBase64: String,
    val encryptedSecretsBase64: String,
    val revision: Int,
)

// TODO: Validate
/** The values that POST /users/me/secret-vault stores, apart from the current password. */
data class NewSecretVault(
    val secretsKeyBytes: ByteArray,
    val keyDerivationIterations: Int,
    val keyDerivationSaltBase64: String,
    val passwordWrappedSecretsKeyBase64: String,
    val encryptedSecretsBase64: String,
)

// TODO: Validate
object SecretVaultCrypto {
    // TODO: Validate
    // OWASP's recommended iteration count for PBKDF2-HMAC-SHA256.
    const val KEY_DERIVATION_ITERATIONS = 600_000

    // TODO: Validate
    const val EMPTY_SECRETS_JSON = """{"version":1,"plugin_key_to_profile":{},"custom_media_sign_ins":[]}"""

    // TODO: Validate
    private const val AES_GCM_NONCE_BYTE_COUNT = 12

    // TODO: Validate
    private const val AES_GCM_TAG_BIT_COUNT = 128

    // TODO: Validate
    private const val SECRETS_KEY_BYTE_COUNT = 32

    // TODO: Validate
    private const val KEY_DERIVATION_SALT_BYTE_COUNT = 16

    // TODO: Validate
    private const val P256_COORDINATE_BYTE_COUNT = 32

    // TODO: Validate
    private const val DEVICE_TRANSFER_CONTEXT = "stream-channeler device transfer v1"

    // TODO: Validate
    // Crockford's base32 alphabet, which leaves out letters that look like digits.
    private const val SECURITY_CODE_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    // TODO: Validate
    private val secureRandom = SecureRandom()

    // TODO: Validate
    private fun passwordWrapContext(userId: String) = "stream-channeler secrets key v1 $userId"

    // TODO: Validate
    private fun secretsContext(userId: String) = "stream-channeler secrets v1 $userId"

    // TODO: Validate
    private fun randomBytes(byteCount: Int): ByteArray = ByteArray(byteCount).also(secureRandom::nextBytes)

    // TODO: Validate
    private fun base64FromBytes(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    // TODO: Validate
    private fun bytesFromBase64(base64Text: String): ByteArray = Base64.getDecoder().decode(base64Text)

    // TODO: Validate
    /**
     * Encrypt bytes with AES-256-GCM and a random nonce, and return the base64 of the nonce followed by the ciphertext
     * and tag. The context is authenticated, so a value encrypted for one purpose or one user cannot be opened as
     * another.
     */
    private fun sealedBase64(aesKeyBytes: ByteArray, plainBytes: ByteArray, context: String): String {
        val nonce = randomBytes(AES_GCM_NONCE_BYTE_COUNT)
        val aesGcmCipher = Cipher.getInstance("AES/GCM/NoPadding")
        aesGcmCipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(aesKeyBytes, "AES"), GCMParameterSpec(AES_GCM_TAG_BIT_COUNT, nonce))
        aesGcmCipher.updateAAD(context.toByteArray(Charsets.UTF_8))
        return base64FromBytes(nonce + aesGcmCipher.doFinal(plainBytes))
    }

    // TODO: Validate
    /** Decrypt a value from [sealedBase64], throwing an AEADBadTagException when the key or context is wrong. */
    private fun openedBytes(aesKeyBytes: ByteArray, sealedValueBase64: String, context: String): ByteArray {
        val nonceAndCiphertext = bytesFromBase64(sealedValueBase64)
        val aesGcmCipher = Cipher.getInstance("AES/GCM/NoPadding")
        aesGcmCipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(aesKeyBytes, "AES"),
            GCMParameterSpec(AES_GCM_TAG_BIT_COUNT, nonceAndCiphertext, 0, AES_GCM_NONCE_BYTE_COUNT),
        )
        aesGcmCipher.updateAAD(context.toByteArray(Charsets.UTF_8))
        return aesGcmCipher.doFinal(nonceAndCiphertext, AES_GCM_NONCE_BYTE_COUNT, nonceAndCiphertext.size - AES_GCM_NONCE_BYTE_COUNT)
    }

    // TODO: Validate
    /** Derive the AES-256 key that the secrets key is encrypted with from the account password. */
    private fun passwordKeyBytes(password: String, keyDerivationSaltBase64: String, keyDerivationIterations: Int): ByteArray {
        val passwordKeySpec = PBEKeySpec(
            password.toCharArray(),
            bytesFromBase64(keyDerivationSaltBase64),
            keyDerivationIterations,
            SECRETS_KEY_BYTE_COUNT * 8,
        )
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(passwordKeySpec).encoded
        } finally {
            passwordKeySpec.clearPassword()
        }
    }

    // TODO: Validate
    /** Return the encrypted secrets that the server stores. */
    fun encryptedSecrets(secretsJsonText: String, secretsKeyBytes: ByteArray, userId: String): String =
        sealedBase64(secretsKeyBytes, secretsJsonText.toByteArray(Charsets.UTF_8), secretsContext(userId))

    // TODO: Validate
    /** Decrypt the secrets that the server stores, throwing an AEADBadTagException when the key is wrong. */
    fun decryptedSecretsJsonText(encryptedSecretsBase64: String, secretsKeyBytes: ByteArray, userId: String): String =
        String(openedBytes(secretsKeyBytes, encryptedSecretsBase64, secretsContext(userId)), Charsets.UTF_8)

    // TODO: Validate
    /**
     * Decrypt the secrets key with the account password. This runs 600,000 rounds of PBKDF2, which takes seconds on a
     * TV, so it must not run on the main thread. Throws an AEADBadTagException when the password is wrong.
     */
    fun secretsKeyFromPassword(secretVault: SecretVault, password: String, userId: String): ByteArray =
        openedBytes(
            passwordKeyBytes(password, secretVault.keyDerivationSaltBase64, secretVault.keyDerivationIterations),
            secretVault.passwordWrappedSecretsKeyBase64,
            passwordWrapContext(userId),
        )

    // TODO: Validate
    /**
     * Return a new random secrets key with empty secrets encrypted with it, and the secrets key encrypted with a key
     * derived from the password and a new random salt. This also runs PBKDF2, so it must not run on the main thread.
     */
    fun newSecretVault(password: String, userId: String): NewSecretVault {
        val secretsKeyBytes = randomBytes(SECRETS_KEY_BYTE_COUNT)
        val keyDerivationSaltBase64 = base64FromBytes(randomBytes(KEY_DERIVATION_SALT_BYTE_COUNT))
        return NewSecretVault(
            secretsKeyBytes = secretsKeyBytes,
            keyDerivationIterations = KEY_DERIVATION_ITERATIONS,
            keyDerivationSaltBase64 = keyDerivationSaltBase64,
            passwordWrappedSecretsKeyBase64 = sealedBase64(
                passwordKeyBytes(password, keyDerivationSaltBase64, KEY_DERIVATION_ITERATIONS),
                secretsKeyBytes,
                passwordWrapContext(userId),
            ),
            encryptedSecretsBase64 = encryptedSecrets(EMPTY_SECRETS_JSON, secretsKeyBytes, userId),
        )
    }

    // TODO: Validate
    /** Make the P-256 key pair that a device sign-in code asks the approving browser to encrypt the secrets key to. */
    fun newDeviceKeyPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1"), secureRandom) }.generateKeyPair()

    // TODO: Validate
    /** Return the base64 of a P-256 public key as a 65 byte uncompressed point: 0x04, then X, then Y. */
    fun rawPublicKeyBase64(devicePublicKey: ECPublicKey): String =
        base64FromBytes(
            byteArrayOf(0x04) +
                unsignedFixedLengthBytes(devicePublicKey.w.affineX) +
                unsignedFixedLengthBytes(devicePublicKey.w.affineY),
        )

    // TODO: Validate
    // BigInteger.toByteArray adds a leading zero byte when the top bit is set and leaves out leading zero bytes, so the
    // coordinate is cut or padded to exactly 32 bytes.
    private fun unsignedFixedLengthBytes(coordinate: BigInteger): ByteArray {
        val signedBytes = coordinate.toByteArray()
        val unsignedBytes = if (signedBytes.size > P256_COORDINATE_BYTE_COUNT) {
            signedBytes.copyOfRange(signedBytes.size - P256_COORDINATE_BYTE_COUNT, signedBytes.size)
        } else {
            signedBytes
        }
        return ByteArray(P256_COORDINATE_BYTE_COUNT - unsignedBytes.size) + unsignedBytes
    }

    // TODO: Validate
    /**
     * Decrypt the secrets key that the approving browser encrypted to this device's key pair. The transfer key is
     * HKDF-SHA256 of the X coordinate of the ECDH result, with a salt of 32 zero bytes. Throws an AEADBadTagException
     * when the values do not belong to this key pair.
     */
    fun secretsKeyFromDeviceTransfer(
        devicePrivateKey: ECPrivateKey,
        approverPublicKeyBase64: String,
        transferWrappedSecretsKeyBase64: String,
    ): ByteArray {
        val approverPublicKeyBytes = bytesFromBase64(approverPublicKeyBase64)
        val approverPublicKey = KeyFactory.getInstance("EC").generatePublic(
            ECPublicKeySpec(
                ECPoint(
                    BigInteger(1, approverPublicKeyBytes.copyOfRange(1, 1 + P256_COORDINATE_BYTE_COUNT)),
                    BigInteger(1, approverPublicKeyBytes.copyOfRange(1 + P256_COORDINATE_BYTE_COUNT, approverPublicKeyBytes.size)),
                ),
                devicePrivateKey.params,
            ),
        )
        val sharedSecret = KeyAgreement.getInstance("ECDH").run {
            init(devicePrivateKey)
            doPhase(approverPublicKey, true)
            generateSecret()
        }
        val transferKeyBytes = hkdfSha256(
            inputKeyMaterial = sharedSecret,
            salt = ByteArray(32),
            info = DEVICE_TRANSFER_CONTEXT.toByteArray(Charsets.UTF_8),
        )
        return openedBytes(transferKeyBytes, transferWrappedSecretsKeyBase64, DEVICE_TRANSFER_CONTEXT)
    }

    // TODO: Validate
    /** HKDF-SHA256 (RFC 5869) with a 32 byte output, which is a single expand block. */
    private fun hkdfSha256(inputKeyMaterial: ByteArray, salt: ByteArray, info: ByteArray): ByteArray {
        val pseudorandomKey = hmacSha256(salt, inputKeyMaterial)
        return hmacSha256(pseudorandomKey, info + byteArrayOf(0x01))
    }

    // TODO: Validate
    private fun hmacSha256(keyBytes: ByteArray, messageBytes: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(keyBytes, "HmacSHA256"))
            doFinal(messageBytes)
        }

    // TODO: Validate
    /**
     * Return the security code that the device shows for its public key, as XXXX-XXXX-XXXX. The code is the first 60
     * bits of the key's SHA-256 hash, so a server that swapped in its own key would make the website show a different
     * code.
     */
    fun deviceSecurityCode(devicePublicKeyBase64: String): String {
        val publicKeyHash = MessageDigest.getInstance("SHA-256").digest(bytesFromBase64(devicePublicKeyBase64))
        var first64Bits = 0L
        for (hashByte in publicKeyHash.copyOfRange(0, 8)) {
            first64Bits = (first64Bits shl 8) or (hashByte.toLong() and 0xFF)
        }
        val first60Bits = first64Bits ushr 4
        val securityCode = (11 downTo 0).map { characterIndex ->
            SECURITY_CODE_ALPHABET[((first60Bits ushr (characterIndex * 5)) and 31).toInt()]
        }.joinToString("")
        return securityCode.chunked(4).joinToString("-")
    }
}
