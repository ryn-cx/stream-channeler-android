// TODO: Validate
package com.streamchanneler.app.data.secrets

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

// TODO: Validate
sealed interface SecretsState {
    // TODO: Validate
    /**
     * This device has no secrets key that opens the user's encrypted secrets. [hasSecretVault] is false when the
     * server said that the user has no encrypted secrets yet.
     */
    data class Locked(val hasSecretVault: Boolean) : SecretsState

    // TODO: Validate
    /** The decrypted secrets. Each read returns a new copy, so a caller can change it before saving it. */
    data class Unlocked(val secretsJson: JSONObject) : SecretsState
}

// TODO: Validate
/**
 * Stores the secrets key on this device, encrypted with an AES key in the Android Keystore that cannot leave the
 * device, and caches the user's encrypted secrets as the server returned them. Decrypted secrets are kept only in
 * memory.
 */
class StoredSecrets(private val sharedPreferences: SharedPreferences) {
    // TODO: Validate
    private class DecryptedSecretsCacheEntry(
        val keystoreEncryptedSecretsKey: String,
        val encryptedSecretsBase64: String,
        val secretsKeyBytes: ByteArray,
        val secretsJsonText: String,
    )

    // TODO: Validate
    @Volatile
    private var decryptedSecretsCacheEntry: DecryptedSecretsCacheEntry? = null

    // TODO: Validate
    /** Return the cached encrypted secrets, or null when the server said the user has none or they were never read. */
    fun cachedSecretVault(): SecretVault? =
        sharedPreferences.getString(CACHED_SECRET_VAULT_KEY, null)
            ?.takeUnless { it == NO_SECRET_VAULT }
            ?.let { secretVaultFromJson(JSONObject(it)) }

    // TODO: Validate
    /** Cache the encrypted secrets that the server returned, or null when the server said the user has none. */
    fun storeSecretVault(secretVault: SecretVault?) {
        sharedPreferences.edit()
            .putString(CACHED_SECRET_VAULT_KEY, secretVault?.let { secretVaultToJson(it).toString() } ?: NO_SECRET_VAULT)
            .apply()
    }

    // TODO: Validate
    fun storeSecretsKey(userId: String, secretsKeyBytes: ByteArray) {
        val keystoreCipher = Cipher.getInstance(KEYSTORE_CIPHER_TRANSFORMATION)
        keystoreCipher.init(Cipher.ENCRYPT_MODE, keystoreWrappingKey())
        // The Keystore makes the nonce itself, so it is stored in front of the ciphertext.
        val keystoreEncryptedSecretsKey = Base64.getEncoder().encodeToString(keystoreCipher.iv + keystoreCipher.doFinal(secretsKeyBytes))
        sharedPreferences.edit()
            .putString(SECRETS_KEY_USER_ID_KEY, userId)
            .putString(KEYSTORE_ENCRYPTED_SECRETS_KEY_KEY, keystoreEncryptedSecretsKey)
            .apply()
    }

    // TODO: Validate
    /** Return this device's secrets key for the user, or null when it has none. */
    fun secretsKeyBytes(userId: String?): ByteArray? {
        val keystoreEncryptedSecretsKey = sharedPreferences.getString(KEYSTORE_ENCRYPTED_SECRETS_KEY_KEY, null) ?: return null
        if (userId == null || sharedPreferences.getString(SECRETS_KEY_USER_ID_KEY, null) != userId) return null
        decryptedSecretsCacheEntry?.takeIf { it.keystoreEncryptedSecretsKey == keystoreEncryptedSecretsKey }?.let { return it.secretsKeyBytes }
        val nonceAndCiphertext = Base64.getDecoder().decode(keystoreEncryptedSecretsKey)
        val keystoreCipher = Cipher.getInstance(KEYSTORE_CIPHER_TRANSFORMATION)
        keystoreCipher.init(
            Cipher.DECRYPT_MODE,
            keystoreWrappingKey(),
            GCMParameterSpec(KEYSTORE_GCM_TAG_BIT_COUNT, nonceAndCiphertext, 0, KEYSTORE_GCM_NONCE_BYTE_COUNT),
        )
        return keystoreCipher.doFinal(
            nonceAndCiphertext,
            KEYSTORE_GCM_NONCE_BYTE_COUNT,
            nonceAndCiphertext.size - KEYSTORE_GCM_NONCE_BYTE_COUNT,
        )
    }

    // TODO: Validate
    /**
     * Return the user's decrypted secrets, or that they are locked. When the stored key no longer opens the cached
     * secrets, for example because a password reset deleted them and they were made again with a new key, the stored
     * key is forgotten.
     */
    fun secretsState(userId: String?): SecretsState {
        val cachedSecretVault = cachedSecretVault()
        // Encrypted secrets that were never read count as not set up, as in the userscript. A server without the
        // encrypted secrets endpoint answers 404, so they are never read there.
        val hasSecretVault = cachedSecretVault != null
        if (cachedSecretVault == null || userId == null) return SecretsState.Locked(hasSecretVault)
        val keystoreEncryptedSecretsKey = sharedPreferences.getString(KEYSTORE_ENCRYPTED_SECRETS_KEY_KEY, null)
        decryptedSecretsCacheEntry
            ?.takeIf {
                it.keystoreEncryptedSecretsKey == keystoreEncryptedSecretsKey &&
                    it.encryptedSecretsBase64 == cachedSecretVault.encryptedSecretsBase64
            }
            ?.let { return SecretsState.Unlocked(JSONObject(it.secretsJsonText)) }
        val secretsKeyBytes = try {
            secretsKeyBytes(userId)
        } catch (keystoreError: GeneralSecurityException) {
            Log.w(TAG, "The Keystore couldn't decrypt the stored secrets key", keystoreError)
            forgetSecretsKey()
            null
        } ?: return SecretsState.Locked(hasSecretVault = true)
        val secretsJsonText = try {
            SecretVaultCrypto.decryptedSecretsJsonText(cachedSecretVault.encryptedSecretsBase64, secretsKeyBytes, userId)
        } catch (decryptionError: GeneralSecurityException) {
            Log.w(TAG, "The stored secrets key no longer opens the encrypted secrets", decryptionError)
            forgetSecretsKey()
            return SecretsState.Locked(hasSecretVault = true)
        }
        decryptedSecretsCacheEntry = DecryptedSecretsCacheEntry(
            keystoreEncryptedSecretsKey = keystoreEncryptedSecretsKey.orEmpty(),
            encryptedSecretsBase64 = cachedSecretVault.encryptedSecretsBase64,
            secretsKeyBytes = secretsKeyBytes,
            secretsJsonText = secretsJsonText,
        )
        return SecretsState.Unlocked(JSONObject(secretsJsonText))
    }

    // TODO: Validate
    private fun forgetSecretsKey() {
        decryptedSecretsCacheEntry = null
        sharedPreferences.edit().remove(SECRETS_KEY_USER_ID_KEY).remove(KEYSTORE_ENCRYPTED_SECRETS_KEY_KEY).apply()
    }

    // TODO: Validate
    /** Forget the stored secrets key, the cached encrypted secrets, and the decrypted secrets, as on sign-out. */
    fun forgetEverything() {
        decryptedSecretsCacheEntry = null
        sharedPreferences.edit()
            .remove(SECRETS_KEY_USER_ID_KEY)
            .remove(KEYSTORE_ENCRYPTED_SECRETS_KEY_KEY)
            .remove(CACHED_SECRET_VAULT_KEY)
            .apply()
    }

    // TODO: Validate
    private fun keystoreWrappingKey(): SecretKey {
        val androidKeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (androidKeyStore.getKey(KEYSTORE_WRAPPING_KEY_ALIAS, null) as SecretKey?)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEYSTORE_WRAPPING_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            generateKey()
        }
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val TAG = "StoredSecrets"

        // TODO: Validate
        const val ANDROID_KEYSTORE = "AndroidKeyStore"

        // TODO: Validate
        const val KEYSTORE_WRAPPING_KEY_ALIAS = "stream_channeler_secrets_key_wrapping_key"

        // TODO: Validate
        const val KEYSTORE_CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"

        // TODO: Validate
        const val KEYSTORE_GCM_NONCE_BYTE_COUNT = 12

        // TODO: Validate
        const val KEYSTORE_GCM_TAG_BIT_COUNT = 128

        // TODO: Validate
        const val SECRETS_KEY_USER_ID_KEY = "secretsKeyUserId"

        // TODO: Validate
        const val KEYSTORE_ENCRYPTED_SECRETS_KEY_KEY = "keystoreEncryptedSecretsKey"

        // TODO: Validate
        const val CACHED_SECRET_VAULT_KEY = "cachedSecretVault"

        // TODO: Validate
        // Stored in place of the encrypted secrets when the server said the user has none.
        const val NO_SECRET_VAULT = "none"
    }
}

// TODO: Validate
fun secretVaultFromJson(secretVaultJson: JSONObject): SecretVault =
    SecretVault(
        keyDerivationIterations = secretVaultJson.getInt("key_derivation_iterations"),
        keyDerivationSaltBase64 = secretVaultJson.getString("key_derivation_salt"),
        passwordWrappedSecretsKeyBase64 = secretVaultJson.getString("password_wrapped_secrets_key"),
        encryptedSecretsBase64 = secretVaultJson.getString("encrypted_secrets"),
        revision = secretVaultJson.getInt("revision"),
    )

// TODO: Validate
private fun secretVaultToJson(secretVault: SecretVault): JSONObject =
    JSONObject()
        .put("key_derivation_iterations", secretVault.keyDerivationIterations)
        .put("key_derivation_salt", secretVault.keyDerivationSaltBase64)
        .put("password_wrapped_secrets_key", secretVault.passwordWrappedSecretsKeyBase64)
        .put("encrypted_secrets", secretVault.encryptedSecretsBase64)
        .put("revision", secretVault.revision)
