// TODO: Validate
package com.streamchanneler.app.ui.settings

import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import com.streamchanneler.app.data.secrets.SecretsState
import com.streamchanneler.app.streamChannelerApp
import com.streamchanneler.app.ui.common.textInput

// TODO: Validate
/** The label of the setting that shows whether the encrypted streaming profiles and custom media sign-ins are open. */
internal fun encryptedSecretsStateLabel(secretsState: SecretsState): String = when (secretsState) {
    is SecretsState.Unlocked -> "Unlocked"
    is SecretsState.Locked -> if (secretsState.hasSecretVault) LOCKED_PROFILE_LABEL else "Not set up, select to set up"
}

// TODO: Validate
/**
 * Ask for the account password and open the user's encrypted streaming profiles and custom media sign-ins with it,
 * or set them up when the user has none yet.
 */
internal fun Activity.showEncryptedSecretsUnlockDialog(afterUnlocked: () -> Unit) {
    val app = streamChannelerApp
    val hasSecretVault = (app.localAppStorage.secretsState as? SecretsState.Locked)?.hasSecretVault != false
    val passwordInput = textInput("Account password", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
    AlertDialog.Builder(this)
        .setTitle(if (hasSecretVault) "Unlock encrypted profiles" else "Set up encrypted profiles")
        .setMessage(
            "Your streaming profiles, PINs, and custom media sign-ins are encrypted on your device with a key made " +
                "from your Stream Channeler account password. Enter the password to " +
                (if (hasSecretVault) "open them on this device." else "set them up."),
        )
        .setView(dialogInputsColumn(listOf(passwordInput)))
        .setPositiveButton(if (hasSecretVault) "Unlock" else "Set up") { _, _ ->
            val enteredPassword = passwordInput.text.toString()
            if (enteredPassword.isEmpty()) return@setPositiveButton
            val unlockingDialog = AlertDialog.Builder(this)
                .setMessage("Unlocking. This takes a few seconds…")
                .setCancelable(false)
                .show()
            app.accountSettings.unlockEncryptedSecrets(
                enteredPassword,
                onUnlocked = {
                    if (isFinishing) return@unlockEncryptedSecrets
                    unlockingDialog.dismiss()
                    afterUnlocked()
                },
                onFailure = { failureMessage ->
                    if (isFinishing) return@unlockEncryptedSecrets
                    unlockingDialog.dismiss()
                    AlertDialog.Builder(this).setMessage(failureMessage).setPositiveButton("OK", null).show()
                },
            )
        }
        .setNegativeButton("Cancel", null)
        .show()
}
