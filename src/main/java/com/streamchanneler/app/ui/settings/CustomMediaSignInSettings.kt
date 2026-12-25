// TODO: Validate
package com.streamchanneler.app.ui.settings

import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import com.streamchanneler.app.data.secrets.SecretsState
import com.streamchanneler.app.playback.custommedia.CustomMediaSignIn
import com.streamchanneler.app.streamChannelerApp
import com.streamchanneler.app.ui.common.textInput

// TODO: Validate
// The website checks a sign-in the same way in frontend/src/components/CustomMedia/CustomMediaSignIns.tsx. Only https
// web addresses are allowed, so the password is never sent unencrypted.
private val HTTPS_WEB_ADDRESS_PREFIX_PATTERN = Regex("^https://[^/@\\s]+", RegexOption.IGNORE_CASE)

// TODO: Validate
/**
 * Lets the user add, change, and delete the custom media sign-ins in their encrypted secrets. The sign-ins are listed
 * in a dialog instead of in settings rows, because the settings rows are made once when the settings open.
 */
internal class CustomMediaSignInSettings(private val activity: Activity, private val afterSignInsSaved: () -> Unit) {
    // TODO: Validate
    private val app get() = activity.streamChannelerApp

    // TODO: Validate
    private val areSignInsLocked: Boolean
        get() = app.localAppStorage.secretsState !is SecretsState.Unlocked

    // TODO: Validate
    fun signInsLabel(): String {
        if (areSignInsLocked) return LOCKED_PROFILE_LABEL
        val savedSignInCount = app.localAppStorage.customMediaSignIns.size
        return if (savedSignInCount == 1) "1 saved" else "$savedSignInCount saved"
    }

    // TODO: Validate
    /** Show the saved sign-ins with a choice to add one, or ask for the account password first when they are locked. */
    fun showSignIns() {
        if (areSignInsLocked) {
            activity.showEncryptedSecretsUnlockDialog(afterSignInsSaved)
            return
        }
        val savedCustomMediaSignIns = app.localAppStorage.customMediaSignIns
        val signInChoiceLabels = listOf("Add a sign-in") +
            savedCustomMediaSignIns.map { savedSignIn -> "${savedSignIn.webAddressPrefix}  (${savedSignIn.username})" }
        AlertDialog.Builder(activity)
            .setTitle("Custom media sign-ins")
            .setItems(signInChoiceLabels.toTypedArray()) { _, chosenIndex ->
                if (chosenIndex == 0) {
                    showSignInEditor(savedSignInToEdit = null)
                } else {
                    showSignInEditor(savedSignInToEdit = savedCustomMediaSignIns[chosenIndex - 1])
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // TODO: Validate
    /** Show the fields of one sign-in. [savedSignInToEdit] is null when the user is adding a new sign-in. */
    private fun showSignInEditor(savedSignInToEdit: CustomMediaSignIn?) {
        val webAddressPrefixInput = activity.textInput("Web address, such as https://files.example.com/", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
            .apply { setText(savedSignInToEdit?.webAddressPrefix.orEmpty()) }
        val usernameInput = activity.textInput("User name").apply { setText(savedSignInToEdit?.username.orEmpty()) }
        val passwordInput = activity.textInput("Password", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
            .apply {
                transformationMethod = PasswordTransformationMethod.getInstance()
                setText(savedSignInToEdit?.password.orEmpty())
            }
        val signInEditorBuilder = AlertDialog.Builder(activity)
            .setTitle(if (savedSignInToEdit == null) "Add a custom media sign-in" else "Custom media sign-in")
            .setMessage(
                "The apps sign in with this user name and password when they play a custom media file whose web " +
                    "address starts with this web address. When more than one matches, the longest web address is used.",
            )
            .setView(activity.dialogInputsColumn(listOf(webAddressPrefixInput, usernameInput, passwordInput)))
            .setPositiveButton("Save") { _, _ ->
                val enteredSignIn = CustomMediaSignIn(
                    webAddressPrefix = webAddressPrefixInput.text.toString().trim(),
                    username = usernameInput.text.toString(),
                    password = passwordInput.text.toString(),
                )
                saveSignIns(
                    app.localAppStorage.customMediaSignIns.filter { it != savedSignInToEdit } + enteredSignIn,
                    changedSignIn = enteredSignIn,
                )
            }
            .setNegativeButton("Cancel", null)
        if (savedSignInToEdit != null) {
            signInEditorBuilder.setNeutralButton("Delete") { _, _ ->
                saveSignIns(app.localAppStorage.customMediaSignIns.filter { it != savedSignInToEdit }, changedSignIn = null)
            }
        }
        signInEditorBuilder.show()
    }

    // TODO: Validate
    /** Save the whole list of sign-ins. [changedSignIn] is checked first, and is null when a sign-in was deleted. */
    private fun saveSignIns(customMediaSignInsToSave: List<CustomMediaSignIn>, changedSignIn: CustomMediaSignIn?) {
        val changedSignInProblem = changedSignIn?.let { signInProblem(it, customMediaSignInsToSave) }
        if (changedSignInProblem != null) {
            showMessage(changedSignInProblem)
            return
        }
        app.accountSettings.replaceCustomMediaSignIns(
            customMediaSignInsToSave,
            onSaved = { if (!activity.isFinishing) afterSignInsSaved() },
            onFailure = { failureMessage ->
                if (activity.isFinishing) return@replaceCustomMediaSignIns
                afterSignInsSaved()
                showMessage(failureMessage)
            },
        )
    }

    // TODO: Validate
    /** Return why the sign-in cannot be saved in the list, or null when it can. */
    private fun signInProblem(signInToCheck: CustomMediaSignIn, customMediaSignInsToSave: List<CustomMediaSignIn>): String? = when {
        !HTTPS_WEB_ADDRESS_PREFIX_PATTERN.containsMatchIn(signInToCheck.webAddressPrefix) ->
            "The web address must start with https://"
        customMediaSignInsToSave.count { it.webAddressPrefix == signInToCheck.webAddressPrefix } > 1 ->
            "Another sign-in has the same web address"
        signInToCheck.username.isEmpty() -> "Enter a user name"
        else -> null
    }

    // TODO: Validate
    private fun showMessage(messageText: String) {
        AlertDialog.Builder(activity).setMessage(messageText).setPositiveButton("OK", null).show()
    }
}
