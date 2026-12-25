// TODO: Validate
package com.streamchanneler.app.ui.settings

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import com.streamchanneler.app.data.StreamingProfileChange
import com.streamchanneler.app.data.secrets.SecretsState
import com.streamchanneler.app.profiles.P1AccessibilityClickedProfileScreen
import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.profiles.StreamingProfileScreen
import com.streamchanneler.app.streamChannelerApp
import com.streamchanneler.app.ui.common.textInput

// TODO: Validate
internal const val HIGHLIGHTED_PROFILE_LABEL = "The highlighted one"

// TODO: Validate
private const val PROFILE_ENCRYPTION_NOTE =
    "Profile names and PINs saved to your account are encrypted on your device with a key made from your account " +
        "password. Read how they are protected and decide what you are willing to save here."

// TODO: Validate
private const val PROFILE_ENCRYPTION_EXPLANATION_TITLE = "How these are protected"

// TODO: Validate
// This says the same as the website's "How these are protected" box, except for where this app stores the key. The
// website's text is in frontend/src/components/Common/SecretsEncryptionExplanation.tsx.
private const val PROFILE_ENCRYPTION_EXPLANATION =
    "• This app encrypts them with AES-256-GCM before it sends them. The Stream Channeler server only stores " +
        "the encrypted text.\n" +
        "• The encryption key is a random 256-bit key that is made on your device. The server stores that key only " +
        "after your device encrypts it with a second key, which your device makes from your account password with " +
        "PBKDF2-HMAC-SHA256 and 600,000 rounds.\n" +
        "• The server stores your account password only as a hash. Someone who gets a copy of the database, or an " +
        "admin who reads it, has to guess your password to read them. A long password that you use nowhere else " +
        "is what protects them. A short or reused password can be guessed.\n" +
        "• Your account password is sent to the server when you sign in with it, so that the server can check it. " +
        "A server that was broken into or changed could keep the password at that moment and use it to read " +
        "them.\n" +
        "• This device stores the key until you sign out, encrypted with a key in the Android Keystore that cannot " +
        "leave the device. While you are signed in, this app can read them.\n" +
        "• Every device that is signed in to your account can download the encrypted copy. A device can only read " +
        "it after you enter your account password on it, or enter it when you approve the device's sign-in.\n" +
        "• Changing your password on the website keeps them. Resetting a forgotten password deletes them, because " +
        "nothing can open them without the old password, and you enter them again."

// TODO: Validate
internal const val LOCKED_PROFILE_LABEL = "Locked, select to unlock"

// TODO: Validate
// The server used to refuse longer PINs and PINs with other characters, so the app checks them now that it cannot.
private val PROFILE_PIN_PATTERN = Regex("^\\d{1,16}$")

// TODO: Validate
private const val MAX_PROFILE_NAME_LENGTH = 255

// TODO: Validate
internal data class SiteStreamingProfile(
    val pluginKey: String,
    val profileName: String,
    val profileNumber: Int,
    val profilePin: String,
)

// TODO: Validate
internal fun hiddenProfilePinLabel(profilePin: String): String = if (profilePin.isEmpty()) "None, you enter it" else "Set, hidden"

// TODO: Validate
internal fun picksProfilesByName(profileScreen: StreamingProfileScreen): Boolean = when (profileScreen) {
    is P1AccessibilityClickedProfileScreen -> true
    is P2RemoteButtonProfileScreen -> profileScreen.readsProfileNamesOnScreen
}

// TODO: Validate
internal fun Context.profileNameInput(hint: String, shownProfileName: String): EditText =
    textInput(hint).apply { setText(shownProfileName) }

// TODO: Validate
internal fun Context.profilePinInput(shownProfilePin: String): EditText = textInput(
    "PIN, if the profile has one",
    InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
).apply {
    transformationMethod = PasswordTransformationMethod.getInstance()
    setText(shownProfilePin)
}

// TODO: Validate
internal fun Context.showSingleInputDialog(
    title: String,
    message: String,
    input: EditText,
    confirmButtonLabel: String,
    onConfirmed: (enteredText: String) -> Unit,
) {
    AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(message)
        .setView(dialogInputsColumn(listOf(input)))
        .setPositiveButton(confirmButtonLabel) { _, _ -> onConfirmed(input.text.toString().trim()) }
        .setNegativeButton("Cancel", null)
        .show()
}

// TODO: Validate
internal fun Context.streamingProfileWarning(): TextView = settingsNote(PROFILE_ENCRYPTION_NOTE)

// TODO: Validate
/** Return the settings row that shows how the saved profile names and PINs are protected in a popup. */
internal fun Context.streamingProfileEncryptionExplanationButton(): Button =
    settingButton {
        AlertDialog.Builder(this)
            .setTitle(PROFILE_ENCRYPTION_EXPLANATION_TITLE)
            .setMessage(PROFILE_ENCRYPTION_EXPLANATION)
            .setPositiveButton("OK", null)
            .show()
    }.apply { text = PROFILE_ENCRYPTION_EXPLANATION_TITLE }

// TODO: Validate
internal class StreamingProfileSettings(private val activity: Activity, private val afterProfilesSaved: () -> Unit) {
    // TODO: Validate
    private val app get() = activity.streamChannelerApp

    // TODO: Validate
    fun savedProfile(pluginKey: String): SiteStreamingProfile {
        val localAppStorage = app.localAppStorage
        return SiteStreamingProfile(
            pluginKey = pluginKey,
            profileName = localAppStorage.streamingProfileName(pluginKey),
            profileNumber = localAppStorage.streamingProfileNumber(pluginKey),
            profilePin = localAppStorage.streamingProfilePin(pluginKey),
        )
    }

    // TODO: Validate
    /** True when the app is signed in but cannot open the account's encrypted streaming profiles. */
    val areAccountProfilesLocked: Boolean
        get() = app.localAppStorage.isSignedIn && app.localAppStorage.secretsState !is SecretsState.Unlocked

    // TODO: Validate
    fun unlockAccountProfiles() {
        activity.showEncryptedSecretsUnlockDialog(afterProfilesSaved)
    }

    // TODO: Validate
    fun profilePinLabel(pluginKey: String): String =
        if (areAccountProfilesLocked) LOCKED_PROFILE_LABEL else hiddenProfilePinLabel(savedProfile(pluginKey).profilePin)

    // TODO: Validate
    fun profileLabel(pluginKey: String, profileScreen: StreamingProfileScreen): String {
        if (areAccountProfilesLocked) return LOCKED_PROFILE_LABEL
        val savedProfile = savedProfile(pluginKey)
        return when (profileScreen) {
            is P1AccessibilityClickedProfileScreen -> savedProfile.profileName.ifEmpty { HIGHLIGHTED_PROFILE_LABEL }
            is P2RemoteButtonProfileScreen -> when {
                savedProfile.profileName.isNotEmpty() && profileScreen.readsProfileNamesOnScreen -> savedProfile.profileName
                savedProfile.profileNumber > 0 && profileScreen.profileList != null -> "Number ${savedProfile.profileNumber}"
                else -> HIGHLIGHTED_PROFILE_LABEL
            }
        }
    }

    // TODO: Validate
    fun editProfile(pluginKey: String, profileScreen: StreamingProfileScreen) {
        if (areAccountProfilesLocked) {
            unlockAccountProfiles()
            return
        }
        when (profileScreen) {
            is P1AccessibilityClickedProfileScreen -> editAccessibilityClickedProfile(pluginKey)
            is P2RemoteButtonProfileScreen -> editRemoteButtonProfile(pluginKey, profileScreen)
        }
    }

    // TODO: Validate
    fun editProfilePin(pluginKey: String) {
        if (areAccountProfilesLocked) {
            unlockAccountProfiles()
            return
        }
        val savedProfile = savedProfile(pluginKey)
        activity.showSingleInputDialog(
            title = "$pluginKey profile PIN",
            message = "When $pluginKey asks for the picked profile's PIN, this PIN is entered for you. " +
                "Leave the PIN empty to enter it yourself.",
            input = activity.profilePinInput(savedProfile.profilePin),
            confirmButtonLabel = "Save",
        ) { enteredProfilePin -> saveProfiles(listOf(savedProfile.copy(profilePin = enteredProfilePin))) }
    }

    // TODO: Validate
    fun saveProfiles(profilesToSave: List<SiteStreamingProfile>) {
        val localAppStorage = app.localAppStorage
        val profileProblem = profilesToSave.firstNotNullOfOrNull(::streamingProfileProblem)
        if (profileProblem != null) {
            AlertDialog.Builder(activity).setMessage(profileProblem).setPositiveButton("OK", null).show()
            return
        }
        if (!localAppStorage.isSignedIn) {
            for (profileToSave in profilesToSave) {
                with(profileToSave) {
                    localAppStorage.writeNumberedStreamingProfile(pluginKey, profileNumber, profilePin)
                    localAppStorage.writeStreamingProfile(pluginKey, profileName, profilePin)
                }
            }
            afterProfilesSaved()
            return
        }
        app.accountSettings.updateAccountStreamingProfiles(
            profilesToSave.map { profileToSave ->
                StreamingProfileChange(
                    profileToSave.pluginKey,
                    profileName = profileToSave.profileName.ifEmpty { null },
                    profileNumber = profileToSave.profileNumber.takeIf { it > 0 },
                    profilePin = profileToSave.profilePin.ifEmpty { null },
                )
            },
            onSaved = { if (!activity.isFinishing) afterProfilesSaved() },
            onFailure = { failureMessage ->
                if (activity.isFinishing) return@updateAccountStreamingProfiles
                afterProfilesSaved()
                AlertDialog.Builder(activity).setMessage(failureMessage).setPositiveButton("OK", null).show()
            },
        )
    }

    // TODO: Validate
    /** Return why a profile cannot be saved, or null when it can. */
    private fun streamingProfileProblem(profileToSave: SiteStreamingProfile): String? = when {
        profileToSave.profilePin.isNotEmpty() && !PROFILE_PIN_PATTERN.matches(profileToSave.profilePin) ->
            "The ${profileToSave.pluginKey} PIN must be 1 to 16 digits."
        profileToSave.profileName.length > MAX_PROFILE_NAME_LENGTH ->
            "The ${profileToSave.pluginKey} profile name must be at most $MAX_PROFILE_NAME_LENGTH characters."
        else -> null
    }

    // TODO: Validate
    private fun editAccessibilityClickedProfile(pluginKey: String) {
        val savedProfile = savedProfile(pluginKey)
        activity.showSingleInputDialog(
            title = "$pluginKey profile",
            message = "When $pluginKey asks who is watching after the guide opens it, " +
                "this profile is picked for you. Leave the name empty to pick the profile it highlights, usually the last one used.",
            input = activity.profileNameInput("Profile name, exactly as the app shows it", savedProfile.profileName),
            confirmButtonLabel = "Save",
        ) { enteredProfileName -> saveProfiles(listOf(savedProfile.copy(profileName = enteredProfileName))) }
    }

    // TODO: Validate
    private fun editRemoteButtonProfile(pluginKey: String, profileScreen: P2RemoteButtonProfileScreen) {
        val savedProfile = savedProfile(pluginKey)
        val picksProfilesByNumber = profileScreen.profileList != null
        val readsProfileNamesOnScreen = profileScreen.readsProfileNamesOnScreen
        val profileNameInput = activity.profileNameInput("Profile name, exactly as the app shows it", savedProfile.profileName)
        val profileNumberInput = activity.textInput(
            "Profile number, counting from the first, or empty for the highlighted one",
            InputType.TYPE_CLASS_NUMBER,
        ).apply {
            setText(savedProfile.profileNumber.takeIf { it > 0 }?.toString().orEmpty())
        }
        val profileDialogInputs = listOfNotNull(
            profileNameInput.takeIf { readsProfileNamesOnScreen },
            profileNumberInput.takeIf { picksProfilesByNumber },
        )
        val profileDialogBuilder = AlertDialog.Builder(activity)
            .setTitle("$pluginKey profile")
            .setMessage(
                if (readsProfileNamesOnScreen) {
                    "When $pluginKey asks who is watching after the guide opens it, the name is " +
                        "read off the screen and that profile is picked for you. If the name can't be found, or is left " +
                        "empty, the profile it highlights, usually the last one used, is picked instead."
                } else {
                    "$pluginKey doesn't let other apps read its profile names, so when it asks who is " +
                        "watching after the guide opens it, " +
                        if (picksProfilesByNumber) {
                            "the profile at this number in the list is picked for you. " +
                                "Leave the number empty to pick the profile it highlights, usually the last one used."
                        } else {
                            "the profile it highlights, usually the last one used, is picked for you."
                        }
                },
            )
        if (profileDialogInputs.isEmpty()) {
            profileDialogBuilder.setPositiveButton("OK", null).show()
            return
        }
        profileDialogBuilder
            .setView(activity.dialogInputsColumn(profileDialogInputs))
            .setPositiveButton("Save") { _, _ ->
                saveProfiles(
                    listOf(
                        savedProfile.copy(
                            profileName = if (readsProfileNamesOnScreen) profileNameInput.text.toString().trim() else "",
                            profileNumber = if (picksProfilesByNumber) profileNumberInput.text.toString().trim().toIntOrNull() ?: 0 else 0,
                        ),
                    ),
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
