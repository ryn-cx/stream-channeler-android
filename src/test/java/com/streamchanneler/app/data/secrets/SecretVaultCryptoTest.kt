// TODO: Validate
package com.streamchanneler.app.data.secrets

import java.security.KeyFactory
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import javax.crypto.AEADBadTagException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

// TODO: Validate
/**
 * Checks the Android app's copy of the encrypted secrets format against values that the website's code made, so that
 * secrets saved by one can be opened by the other.
 */
class SecretVaultCryptoTest {
    // TODO: Validate
    // org.json is only a stub in JVM unit tests, so the flat vectors file is read with a pattern. Every value in it is
    // either a string or a whole number.
    private val vectorNameToValue: Map<String, String> = run {
        val vectorsJsonText = javaClass.classLoader!!.getResource("secret-vault-vectors.json")!!.readText(Charsets.UTF_8)
        Regex(""""(\w+)":\s*(?:"((?:[^"\\]|\\.)*)"|(\d+))""").findAll(vectorsJsonText).associate { vectorMatch ->
            val (vectorName, escapedStringValue, numberValue) = vectorMatch.destructured
            vectorName to if (numberValue.isNotEmpty()) numberValue else escapedStringValue.replace("\\\"", "\"").replace("\\\\", "\\")
        }
    }

    // TODO: Validate
    private fun vector(vectorName: String): String = vectorNameToValue.getValue(vectorName)

    // TODO: Validate
    private val vectorSecretVault = SecretVault(
        keyDerivationIterations = vector("key_derivation_iterations").toInt(),
        keyDerivationSaltBase64 = vector("key_derivation_salt"),
        passwordWrappedSecretsKeyBase64 = vector("password_wrapped_secrets_key"),
        encryptedSecretsBase64 = vector("encrypted_secrets"),
        revision = 1,
    )

    // TODO: Validate
    private val vectorSecretsKeyBytes = Base64.getDecoder().decode(vector("secrets_key"))

    // TODO: Validate
    @Test
    fun opensWebsitePasswordWrappedSecretsKeyWithPassword() {
        assertArrayEquals(
            vectorSecretsKeyBytes,
            SecretVaultCrypto.secretsKeyFromPassword(vectorSecretVault, vector("password"), vector("user_id")),
        )
    }

    // TODO: Validate
    @Test
    fun refusesWrongPassword() {
        assertThrows(AEADBadTagException::class.java) {
            SecretVaultCrypto.secretsKeyFromPassword(vectorSecretVault, "not the password", vector("user_id"))
        }
    }

    // TODO: Validate
    @Test
    fun opensWebsiteEncryptedSecrets() {
        assertEquals(
            vector("secrets_json"),
            SecretVaultCrypto.decryptedSecretsJsonText(vector("encrypted_secrets"), vectorSecretsKeyBytes, vector("user_id")),
        )
    }

    // TODO: Validate
    @Test
    fun refusesSecretsEncryptedForAnotherUser() {
        assertThrows(AEADBadTagException::class.java) {
            SecretVaultCrypto.decryptedSecretsJsonText(
                vector("encrypted_secrets"),
                vectorSecretsKeyBytes,
                "00000000-0000-0000-0000-000000000000",
            )
        }
    }

    // TODO: Validate
    @Test
    fun opensSecretsKeyTransferredToDevice() {
        val devicePrivateKey = KeyFactory.getInstance("EC").generatePrivate(
            PKCS8EncodedKeySpec(Base64.getDecoder().decode(vector("device_private_key_pkcs8"))),
        ) as ECPrivateKey
        assertArrayEquals(
            vectorSecretsKeyBytes,
            SecretVaultCrypto.secretsKeyFromDeviceTransfer(
                devicePrivateKey,
                vector("approver_public_key"),
                vector("transfer_wrapped_secrets_key"),
            ),
        )
    }

    // TODO: Validate
    @Test
    fun makesSameSecurityCodeAsWebsite() {
        assertEquals(vector("device_security_code"), SecretVaultCrypto.deviceSecurityCode(vector("device_public_key")))
    }

    // TODO: Validate
    @Test
    fun writesDevicePublicKeyAsUncompressedPoint() {
        val devicePublicKeyBytes = Base64.getDecoder().decode(
            SecretVaultCrypto.rawPublicKeyBase64(SecretVaultCrypto.newDeviceKeyPair().public as ECPublicKey),
        )
        assertEquals(65, devicePublicKeyBytes.size)
        assertEquals(0x04.toByte(), devicePublicKeyBytes[0])
    }

    // TODO: Validate
    @Test
    fun encryptsSecretsThatDecryptAgain() {
        val encryptedSecretsBase64 =
            SecretVaultCrypto.encryptedSecrets(vector("secrets_json"), vectorSecretsKeyBytes, vector("user_id"))
        assertEquals(
            vector("secrets_json"),
            SecretVaultCrypto.decryptedSecretsJsonText(encryptedSecretsBase64, vectorSecretsKeyBytes, vector("user_id")),
        )
    }

    // TODO: Validate
    @Test
    fun makesNewSecretVaultThatPasswordOpens() {
        val newSecretVault = SecretVaultCrypto.newSecretVault(vector("password"), vector("user_id"))
        val reopenedSecretsKeyBytes = SecretVaultCrypto.secretsKeyFromPassword(
            SecretVault(
                keyDerivationIterations = newSecretVault.keyDerivationIterations,
                keyDerivationSaltBase64 = newSecretVault.keyDerivationSaltBase64,
                passwordWrappedSecretsKeyBase64 = newSecretVault.passwordWrappedSecretsKeyBase64,
                encryptedSecretsBase64 = newSecretVault.encryptedSecretsBase64,
                revision = 1,
            ),
            vector("password"),
            vector("user_id"),
        )
        assertArrayEquals(newSecretVault.secretsKeyBytes, reopenedSecretsKeyBytes)
        assertEquals(
            SecretVaultCrypto.EMPTY_SECRETS_JSON,
            SecretVaultCrypto.decryptedSecretsJsonText(newSecretVault.encryptedSecretsBase64, reopenedSecretsKeyBytes, vector("user_id")),
        )
    }
}
