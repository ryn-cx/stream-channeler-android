// TODO: Validate
package com.streamchanneler.app.data.secrets

import android.util.Log
import com.streamchanneler.app.data.ApiException
import com.streamchanneler.app.data.DeviceSignInToken
import com.streamchanneler.app.data.LocalAppStorage
import com.streamchanneler.app.data.StreamChannelerApi
import java.io.IOException
import java.security.interfaces.ECPrivateKey
import javax.crypto.AEADBadTagException
import org.json.JSONObject

// TODO: Validate
class WrongPasswordException : Exception("That isn't your account password")

// TODO: Validate
/**
 * Reads, unlocks, and saves the user's end-to-end encrypted secrets. Every function makes network requests, and the
 * unlock functions also run PBKDF2, so none of them may run on the main thread.
 */
class EncryptedSecretsRepository(
    private val api: StreamChannelerApi,
    private val localAppStorage: LocalAppStorage,
) {
    // TODO: Validate
    private val storedSecrets get() = localAppStorage.storedSecrets

    // TODO: Validate
    fun refreshSecretVault() {
        storedSecrets.storeSecretVault(api.fetchSecretVault())
    }

    // TODO: Validate
    /**
     * Open the user's encrypted secrets with the account password and store the secrets key on this device, creating
     * empty encrypted secrets when the user has none yet. Throws [WrongPasswordException] when the password is wrong.
     */
    fun unlockWithPassword(password: String) {
        val userId = localAppStorage.signedInUserId ?: throw IOException("Couldn't read your account")
        val secretVault = api.fetchSecretVault()
        if (secretVault != null) {
            val secretsKeyBytes = try {
                SecretVaultCrypto.secretsKeyFromPassword(secretVault, password, userId)
            } catch (_: AEADBadTagException) {
                throw WrongPasswordException()
            }
            storedSecrets.storeSecretsKey(userId, secretsKeyBytes)
            storedSecrets.storeSecretVault(secretVault)
            return
        }
        val newSecretVault = SecretVaultCrypto.newSecretVault(password, userId)
        val createdSecretVault = api.createSecretVault(newSecretVault, password)
        storedSecrets.storeSecretsKey(userId, newSecretVault.secretsKeyBytes)
        storedSecrets.storeSecretVault(createdSecretVault)
    }

    // TODO: Validate
    /**
     * Unlock the encrypted secrets right after a password sign-in, which is the only moment the app has the password
     * without asking for it again. A failure only leaves the secrets locked, so it does not stop the sign-in.
     */
    fun unlockAfterPasswordSignIn(password: String) {
        try {
            unlockWithPassword(password)
        } catch (unlockError: Exception) {
            Log.w(TAG, "Couldn't unlock the encrypted secrets after signing in", unlockError)
        }
    }

    // TODO: Validate
    /**
     * Store the secrets key that the approving browser encrypted to this device's sign-in key pair. When the browser
     * did not have the secrets key, or this fails, the sign-in still succeeds and the secrets stay locked.
     */
    fun storeSecretsKeyFromDeviceSignIn(devicePrivateKey: ECPrivateKey, deviceSignInToken: DeviceSignInToken) {
        val approverPublicKeyBase64 = deviceSignInToken.approverPublicKeyBase64 ?: return
        val transferWrappedSecretsKeyBase64 = deviceSignInToken.transferWrappedSecretsKeyBase64 ?: return
        try {
            val userId = localAppStorage.signedInUserId ?: throw IOException("Couldn't read your account")
            val secretsKeyBytes = SecretVaultCrypto.secretsKeyFromDeviceTransfer(
                devicePrivateKey,
                approverPublicKeyBase64,
                transferWrappedSecretsKeyBase64,
            )
            storedSecrets.storeSecretsKey(userId, secretsKeyBytes)
            refreshSecretVault()
        } catch (transferError: Exception) {
            Log.w(TAG, "Couldn't store the secrets key from the device sign-in", transferError)
        }
    }

    // TODO: Validate
    /**
     * Change the decrypted secrets with [changeSecrets] and save them. When another device saved first, the server
     * refuses with 409, and the change is made again to the newer secrets.
     */
    fun saveSecrets(changeSecrets: (secretsJson: JSONObject) -> Unit) {
        val userId = localAppStorage.signedInUserId
        val secretsKeyBytes = storedSecrets.secretsKeyBytes(userId)
        if (userId == null || secretsKeyBytes == null) throw IOException("Unlock your encrypted profiles first")
        var currentSecretVault = api.fetchSecretVault()
        for (attemptNumber in 1..MAX_SAVE_ATTEMPTS) {
            storedSecrets.storeSecretVault(currentSecretVault)
            val secretVaultToChange = currentSecretVault ?: throw IOException("Your encrypted profiles were deleted")
            val secretsJson = JSONObject(
                SecretVaultCrypto.decryptedSecretsJsonText(secretVaultToChange.encryptedSecretsBase64, secretsKeyBytes, userId),
            )
            changeSecrets(secretsJson)
            try {
                val savedSecretVault = api.updateSecretVault(
                    SecretVaultCrypto.encryptedSecrets(secretsJson.toString(), secretsKeyBytes, userId),
                    secretVaultToChange.revision,
                )
                storedSecrets.storeSecretVault(savedSecretVault)
                return
            } catch (saveError: ApiException) {
                if (attemptNumber >= MAX_SAVE_ATTEMPTS || saveError.statusCode != 409) throw saveError
                currentSecretVault = api.fetchSecretVault()
            }
        }
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val TAG = "EncryptedSecrets"

        // TODO: Validate
        const val MAX_SAVE_ATTEMPTS = 3
    }
}
