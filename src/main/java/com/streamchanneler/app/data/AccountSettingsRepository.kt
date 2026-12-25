// TODO: Validate
package com.streamchanneler.app.data

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.streamchanneler.app.data.secrets.EncryptedSecretsRepository
import com.streamchanneler.app.playback.custommedia.CustomMediaSignIn
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

// TODO: Validate
/** A streaming profile to save. A null or empty value removes that field. */
data class StreamingProfileChange(
    val pluginKey: String,
    val profileName: String?,
    val profileNumber: Int?,
    val profilePin: String?,
)

// TODO: Validate
class AccountSettingsRepository(
    private val api: StreamChannelerApi,
    private val localAppStorage: LocalAppStorage,
    private val encryptedSecrets: EncryptedSecretsRepository,
) {
    // TODO: Validate
    private val mainHandler = Handler(Looper.getMainLooper())
    // TODO: Validate
    private val accountSettingsExecutor = Executors.newSingleThreadExecutor()

    // TODO: Validate
    fun loadSignedInUserIfReachable() {
        runCatching { api.fetchSignedInUser() }
            .onSuccess(localAppStorage::saveSignedInUser)
            .onFailure { Log.w(TAG, "Couldn't load the account's refresh settings", it) }
        runCatching { encryptedSecrets.refreshSecretVault() }
            .onFailure { Log.w(TAG, "Couldn't load the encrypted secrets", it) }
    }

    // TODO: Validate
    fun refreshUserSettings(onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't refresh the user settings",
            onSuccess = onSuccess,
            onFailure = onFailure,
        ) {
            localAppStorage.saveSignedInUser(api.fetchSignedInUser())
            // A server without the encrypted secrets endpoint answers 404, which must not fail the refresh.
            runCatching { encryptedSecrets.refreshSecretVault() }
                .onFailure { Log.w(TAG, "Couldn't load the encrypted secrets", it) }
        }
    }

    // TODO: Validate
    /** Open the encrypted secrets with the account password. PBKDF2 takes a few seconds on a TV. */
    fun unlockEncryptedSecrets(password: String, onUnlocked: () -> Unit, onFailure: (String) -> Unit) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't unlock the encrypted secrets",
            failureMessageForViewer = "Couldn't unlock",
            onSuccess = onUnlocked,
            onFailure = onFailure,
        ) {
            encryptedSecrets.unlockWithPassword(password)
        }
    }

    // TODO: Validate
    /**
     * Save the streaming profiles to the encrypted secrets. Empty fields are removed, and a streaming service whose
     * profile has no fields left is removed. Fields and keys that this app does not know are kept.
     */
    fun updateAccountStreamingProfiles(
        streamingProfileChanges: List<StreamingProfileChange>,
        onSaved: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't save the streaming profiles",
            onSuccess = onSaved,
            onFailure = onFailure,
        ) {
            encryptedSecrets.saveSecrets { secretsJson ->
                val pluginKeyToProfileJson = secretsJson.optJSONObject("plugin_key_to_profile")
                    ?: JSONObject().also { secretsJson.put("plugin_key_to_profile", it) }
                for (streamingProfileChange in streamingProfileChanges) {
                    val profileJson = pluginKeyToProfileJson.optJSONObject(streamingProfileChange.pluginKey) ?: JSONObject()
                    profileJson.putOrRemove("profile_name", streamingProfileChange.profileName?.ifEmpty { null })
                    profileJson.putOrRemove("profile_number", streamingProfileChange.profileNumber?.takeIf { it > 0 })
                    profileJson.putOrRemove("pin", streamingProfileChange.profilePin?.ifEmpty { null })
                    if (profileJson.length() == 0) {
                        pluginKeyToProfileJson.remove(streamingProfileChange.pluginKey)
                    } else {
                        pluginKeyToProfileJson.put(streamingProfileChange.pluginKey, profileJson)
                    }
                }
            }
        }
    }

    // TODO: Validate
    /** Replace the custom media sign-ins in the encrypted secrets with [customMediaSignIns]. Other keys are kept. */
    fun replaceCustomMediaSignIns(
        customMediaSignIns: List<CustomMediaSignIn>,
        onSaved: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't save the custom media sign-ins",
            onSuccess = onSaved,
            onFailure = onFailure,
        ) {
            encryptedSecrets.saveSecrets { secretsJson ->
                val customMediaSignInsJson = JSONArray()
                for (customMediaSignIn in customMediaSignIns) {
                    customMediaSignInsJson.put(
                        JSONObject()
                            .put("web_address_prefix", customMediaSignIn.webAddressPrefix)
                            .put("username", customMediaSignIn.username)
                            .put("password", customMediaSignIn.password),
                    )
                }
                secretsJson.put("custom_media_sign_ins", customMediaSignInsJson)
            }
        }
    }

    // TODO: Validate
    private fun JSONObject.putOrRemove(fieldName: String, fieldValue: Any?) {
        if (fieldValue == null) remove(fieldName) else put(fieldName, fieldValue)
    }

    // TODO: Validate
    fun updateDuplicateEpisodeSettings(
        showsPotentialDuplicateEpisodes: Boolean?,
        subDubChoice: SubDubChoice?,
        onSaved: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't save the duplicate episode settings",
            onSuccess = onSaved,
            onFailure = onFailure,
        ) {
            localAppStorage.replaceAccountDuplicateEpisodeSettings(
                api.updateDuplicateEpisodeSettings(showsPotentialDuplicateEpisodes, subDubChoice),
            )
        }
    }

    // TODO: Validate
    fun updateChannelRefreshSettings(
        channelId: String,
        channelRefreshSettings: ChannelRefreshSettings,
        onSaved: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't save $channelId's refresh settings",
            failureMessageForViewer = "Couldn't save the channel's settings",
            onSaved,
            onFailure,
        ) {
            api.updateChannelRefreshSettings(channelId, channelRefreshSettings)
            localAppStorage.replaceAccountChannelRefreshSettings(channelId, channelRefreshSettings)
        }
    }

    // TODO: Validate
    fun loadSourcePreferences(
        loadsSavedDefault: Boolean,
        onLoaded: (List<SourcePreference>) -> Unit,
        onFailure: (String) -> Unit,
    ) {
        lateinit var loadedSourcePreferences: List<SourcePreference>
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't load the source preferences",
            failureMessageForViewer = "Couldn't load the sources",
            onSuccess = { onLoaded(loadedSourcePreferences) },
            onFailure,
        ) {
            loadedSourcePreferences = api.fetchSourcePreferences(loadsSavedDefault)
        }
    }

    // TODO: Validate
    fun saveSourcePreferencesAsDefault(
        sourcePreferences: List<SourcePreference>,
        onSaved: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        runAccountSettingsWorkInBackground(
            failureLogMessage = "Couldn't save the source preferences as the account default",
            failureMessageForViewer = "Couldn't save as your default",
            onSaved,
            onFailure,
        ) {
            val sourcePreferencesJson = sourcePreferences.toSourcePreferencesJson()
            api.updateAccountSourcePreferences(sourcePreferencesJson)
            localAppStorage.localSourcePreferencesJson = sourcePreferencesJson.toString()
        }
    }

    // TODO: Validate
    private fun runAccountSettingsWorkInBackground(
        failureLogMessage: String,
        failureMessageForViewer: String = failureLogMessage,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        accountSettingsWork: () -> Unit,
    ) {
        accountSettingsExecutor.execute {
            try {
                accountSettingsWork()
                mainHandler.post { onSuccess() }
            } catch (accountSettingsError: Exception) {
                Log.w(TAG, failureLogMessage, accountSettingsError)
                mainHandler.post { onFailure("$failureMessageForViewer: ${accountSettingsError.message}") }
            }
        }
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val TAG = "AccountSettingsRepository"
    }
}
