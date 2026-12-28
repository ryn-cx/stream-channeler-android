// TODO: Validate
package com.streamchanneler.app.data

import com.streamchanneler.app.BuildConfig
import com.streamchanneler.app.data.secrets.NewSecretVault
import com.streamchanneler.app.data.secrets.SecretVault
import com.streamchanneler.app.data.secrets.secretVaultFromJson
import com.streamchanneler.app.streamingapps.findStreamingSite
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.zip.Deflater
import org.json.JSONArray
import org.json.JSONObject

// TODO: Validate
class ApiException(
    val statusCode: Int,
    message: String,
    val isSignInRejected: Boolean = false,
) : IOException(message)

// TODO: Validate
class StreamChannelerApi(
    private val readAccessToken: () -> String?,
    private val readLocalSourcePreferencesJson: () -> String?,
) {

    // TODO: Validate
    fun logIn(usernameOrEmail: String, password: String): String {
        val formBody =
            encodedKeyValuePairs(listOf("grant_type" to "password", "username" to usernameOrEmail, "password" to password))
        val responseText = sendApiRequest(
            method = "POST",
            url = apiUrl("/login/access-token"),
            authorization = AuthorizationMode.NONE,
            body = formBody,
            contentType = "application/x-www-form-urlencoded",
        )
        return JSONObject(responseText).getString("access_token")
    }

    // TODO: Validate
    /** Ask for a sign-in code. The approving browser encrypts the secrets key to [devicePublicKeyBase64]. */
    fun requestDeviceSignInCode(devicePublicKeyBase64: String): DeviceSignInCode {
        val deviceCodeJson = JSONObject(
            sendApiRequest(
                method = "POST",
                url = apiUrl("/login/device-code"),
                authorization = AuthorizationMode.NONE,
                body = JSONObject().put("public_key", devicePublicKeyBase64).toString(),
            ),
        )
        return DeviceSignInCode(
            deviceCode = deviceCodeJson.getString("device_code"),
            userCode = deviceCodeJson.getString("user_code"),
            verificationUri = deviceCodeJson.getString("verification_uri"),
            expiresIn = deviceCodeJson.getInt("expires_in"),
            pollInterval = deviceCodeJson.getInt("interval"),
        )
    }

    // TODO: Validate
    fun exchangeDeviceSignInCode(deviceCode: String): DeviceSignInToken? {
        val deviceTokenJson = JSONObject(
            sendApiRequest(
                method = "POST",
                url = apiUrl("/login/device-token"),
                authorization = AuthorizationMode.NONE,
                body = JSONObject().put("device_code", deviceCode).toString(),
            ),
        )
        val accessToken = deviceTokenJson.optNullableString("access_token") ?: return null
        return DeviceSignInToken(
            accessToken = accessToken,
            approverPublicKeyBase64 = deviceTokenJson.optNullableString("approver_public_key"),
            transferWrappedSecretsKeyBase64 = deviceTokenJson.optNullableString("transfer_wrapped_secrets_key"),
        )
    }

    // TODO: Validate
    /** Return the user's encrypted secrets, or null when the user has none yet. */
    fun fetchSecretVault(): SecretVault? {
        val responseText = sendApiRequest("GET", apiUrl("/users/me/secret-vault"), AuthorizationMode.REQUIRED)
        return if (responseText.trim() == "null") null else secretVaultFromJson(JSONObject(responseText))
    }

    // TODO: Validate
    /** Store the user's first encrypted secrets. The server checks [currentPassword]. */
    fun createSecretVault(newSecretVault: NewSecretVault, currentPassword: String): SecretVault =
        secretVaultFromJson(
            JSONObject(
                sendApiRequest(
                    method = "POST",
                    url = apiUrl("/users/me/secret-vault"),
                    authorization = AuthorizationMode.REQUIRED,
                    body = JSONObject()
                        .put("key_derivation_iterations", newSecretVault.keyDerivationIterations)
                        .put("key_derivation_salt", newSecretVault.keyDerivationSaltBase64)
                        .put("password_wrapped_secrets_key", newSecretVault.passwordWrappedSecretsKeyBase64)
                        .put("encrypted_secrets", newSecretVault.encryptedSecretsBase64)
                        .put("current_password", currentPassword)
                        .toString(),
                ),
            ),
        )

    // TODO: Validate
    /** Replace the user's encrypted secrets. The server refuses with 409 when [revision] is not the stored one. */
    fun updateSecretVault(encryptedSecretsBase64: String, revision: Int): SecretVault =
        secretVaultFromJson(
            JSONObject(
                sendApiRequest(
                    method = "PUT",
                    url = apiUrl("/users/me/secret-vault"),
                    authorization = AuthorizationMode.REQUIRED,
                    body = JSONObject()
                        .put("encrypted_secrets", encryptedSecretsBase64)
                        .put("revision", revision)
                        .toString(),
                ),
            ),
        )

    // TODO: Validate
    fun signOutDevice(signedOutAccessToken: String) {
        sendHttpRequestAndReadBody("DELETE", apiUrl("/users/me/devices/current"), signedOutAccessToken, null, "application/json")
    }

    // TODO: Validate
    fun fetchSignedInUser(): SignedInUser {
        val userJson = JSONObject(sendApiRequest("GET", apiUrl("/users/me"), AuthorizationMode.REQUIRED))
        return SignedInUser(
            username = userJson.getString("username"),
            userJson = userJson,
        )
    }

    // TODO: Validate
    fun updateChannelRefreshSettings(channelId: String, channelRefreshSettings: ChannelRefreshSettings) {
        sendApiRequest(
            method = "PUT",
            url = apiUrl("/users/me/channel-refresh-settings/${urlEncoded(channelId)}"),
            authorization = AuthorizationMode.REQUIRED,
            body = channelRefreshSettings.toJson().toString(),
        )
    }

    // TODO: Validate
    /** Save the given duplicate episode settings to the account. A null setting is left as it is. */
    fun updateDuplicateEpisodeSettings(showsPotentialDuplicateEpisodes: Boolean?, subDubChoice: SubDubChoice?): JSONObject {
        val duplicateEpisodeSettingsJson = JSONObject()
        showsPotentialDuplicateEpisodes?.let { duplicateEpisodeSettingsJson.put("shows_potential_duplicate_episodes", it) }
        subDubChoice?.let { duplicateEpisodeSettingsJson.put("sub_dub_choice", it.apiValue) }
        return updateAccountPreferences(duplicateEpisodeSettingsJson)
    }

    // TODO: Validate
    fun fetchSourcePreferences(fetchesSavedDefault: Boolean): List<SourcePreference> {
        val query = if (fetchesSavedDefault) listOf("saved_default" to "true") else emptyList()
        val sourcePreferencesJson = JSONArray(
            sendApiRequest("GET", apiUrl("/users/me/source-preferences", query), AuthorizationMode.REQUIRED),
        )
        return sourcePreferencesJson.toJsonObjectList().map { sourcePreferenceJson ->
            SourcePreference(
                sourceKey = sourcePreferenceJson.getString("source_key"),
                enabled = sourcePreferenceJson.getBoolean("enabled"),
                hasEpisodes = sourcePreferenceJson.getBoolean("has_episodes"),
            )
        }
    }

    fun fetchPluginKeyToFaviconUrl(): Map<String, String?> {
        val pluginFaviconsJson = JSONArray(sendApiRequest("GET", apiUrl("/plugins/favicons"), AuthorizationMode.NONE))
        return pluginFaviconsJson.toJsonObjectList().associate { pluginFaviconJson ->
            pluginFaviconJson.getString("key") to absoluteAssetUrl(pluginFaviconJson.optNullableString("favicon_url"))
        }
    }

    // TODO: Validate
    fun updateAccountSourcePreferences(sourcePreferencesJson: JSONArray) {
        updateAccountPreferences(JSONObject().put("source_preferences", sourcePreferencesJson))
    }

    // TODO: Validate
    /** Saves [changedPreferencesJson] to the account and returns the updated user. */
    private fun updateAccountPreferences(changedPreferencesJson: JSONObject): JSONObject =
        JSONObject(
            sendApiRequest(
                method = "PUT",
                url = apiUrl("/users/me/preferences"),
                authorization = AuthorizationMode.REQUIRED,
                body = changedPreferencesJson.toString(),
            ),
        ).getJSONObject("user")

    // TODO: Validate
    fun runAutomaticRefresh(): AutomaticRefreshResult {
        val automaticRefreshJson = JSONObject(
            sendApiRequest(
                "POST",
                apiUrl("/users/me/automatic-refresh", listOf("opens_channel_list" to "true")),
                AuthorizationMode.REQUIRED,
            ),
        )
        return AutomaticRefreshResult(
            refreshedChannels = automaticRefreshJson.getBoolean("refreshed_channels"),
            changedEveryChannelsEpisodes = automaticRefreshJson.getBoolean("changed_every_channels_episodes"),
            changedEpisodesChannelIds = automaticRefreshJson.getJSONArray("changed_episodes_channel_ids").toStringList(),
        )
    }

    // TODO: Validate
    fun refreshAndShuffleAll() {
        sendApiRequest("POST", apiUrl("/users/me/refresh-and-shuffle-all"), AuthorizationMode.REQUIRED)
    }

    // TODO: Validate
    fun fetchChannelList(
        channelListQuery: ChannelListQuery,
        offset: Int,
        limit: Int,
        channelOrderSeed: Int?,
        runsAutomaticRefresh: Boolean = false,
    ): List<ChannelListItem> {
        val scope = channelListQuery.scope
        val minimumTitleAndEpisodeCount = if (scope == GuideScope.PUBLIC) "1" else "0"
        val query = listOfNotNull(
            "scope" to scope.queryValue,
            "offset" to offset.toString(),
            "limit" to limit.toString(),
            "min_title_count" to minimumTitleAndEpisodeCount,
            "min_episode_count" to minimumTitleAndEpisodeCount,
            channelOrderSeed?.let { "random_seed" to it.toString() },
            "sort_options" to JSONArray().toString(),
            "filter_options" to channelListQuery.filterOptions.toString(),
            channelListQuery.titleId?.let { "title_id" to it },
            ("runs_automatic_refresh" to "true").takeIf { runsAutomaticRefresh },
            ("automatic_refresh_opens_channel_list" to "true").takeIf { runsAutomaticRefresh },
        )
        val authorization =
            if (scope == GuideScope.PUBLIC) AuthorizationMode.OPTIONAL else AuthorizationMode.REQUIRED
        val responseJson = JSONObject(sendApiRequest("GET", apiUrl("/channels", query), authorization))
        return responseJson.getJSONArray("data").toJsonObjectList().map(::parseChannelListItem)
    }

    // TODO: Validate
    private fun parseChannelListItem(channelJson: JSONObject): ChannelListItem =
        ChannelListItem(
            id = channelJson.getString("id"),
            name = channelJson.optNullableString("name"),
            channelNumber = channelJson.optNullableDouble("channel_number"),
            defaultOrder = channelJson.optNullableString("default_order"),
            customName = channelJson.optNullableString("custom_name"),
            customChannelNumber = channelJson.optNullableDouble("custom_channel_number"),
            imageId = channelJson.optNullableString("image_id"),
            authorUsername = channelJson.optNullableString("username"),
        )

    // TODO: Validate
    /**
     * Returns the first page of each channel's episodes by channel id, without the channels the server could not order.
     * The server uses the signed-in user's stored episode seeds when no seeds are given.
     */
    fun fetchVideosOfChannels(channelIds: List<String>, episodeSeeds: List<Int>?): Map<String, GuideVideosPage> {
        val query = channelIds.map { "channel_ids" to it } +
            episodeSeeds.orEmpty().map { "episode_seeds" to it.toString() }
        val responseJson = JSONObject(
            sendApiRequest("GET", apiUrl("/channels/episodes", query), AuthorizationMode.OPTIONAL),
        )
        val channelIdToEpisodesJson = responseJson.getJSONObject("episodes")
        return channelIds.mapNotNull { channelId ->
            channelIdToEpisodesJson.optJSONObject(channelId)?.let { channelId to parseGuideVideosPage(it) }
        }.toMap()
    }

    // TODO: Validate
    fun fetchChannelVideos(
        channelId: String,
        episodeSeed: Int?,
        videoOffset: Int = 0,
        videoLimit: Int = GUIDE_VIDEO_LIMIT,
    ): GuideVideosPage {
        val query = listOfNotNull(
            "limit" to videoLimit.toString(),
            "offset" to videoOffset.toString(),
            episodeSeed?.let { "randomSeed" to it.toString() },
            "userCurrentTime" to OffsetDateTime.now().format(USER_CURRENT_TIME_FORMATTER),
        )
        val channelEpisodesJson = JSONObject(
            sendApiRequest(
                "GET",
                apiUrl("/channels/${urlEncoded(channelId)}/default-order-episodes", query),
                AuthorizationMode.OPTIONAL,
            ),
        )
        return parseGuideVideosPage(channelEpisodesJson)
    }

    // TODO: Validate
    /**
     * Returns a page of a channel's episodes in the given channel order instead of the channel's default order. The
     * server keeps this order apart from the default one, so the guide's episodes do not change.
     */
    fun fetchChannelVideosInChannelOrder(
        channelId: String,
        channelOrderId: String,
        episodeSeed: Int?,
        videoOffset: Int,
        videoLimit: Int,
    ): GuideVideosPage {
        val query = listOfNotNull(
            "orderPresetId" to channelOrderId,
            "limit" to videoLimit.toString(),
            "offset" to videoOffset.toString(),
            episodeSeed?.let { "randomSeed" to it.toString() },
            "userCurrentTime" to OffsetDateTime.now().format(USER_CURRENT_TIME_FORMATTER),
        )
        val channelEpisodesJson = JSONObject(
            sendApiRequest(
                "GET",
                apiUrl("/channels/${urlEncoded(channelId)}/episodes", query),
                AuthorizationMode.OPTIONAL,
            ),
        )
        return parseGuideVideosPage(channelEpisodesJson)
    }

    // TODO: Validate
    /** Returns the website's suggested channel orders. The request does not need a signed-in account. */
    fun fetchFeaturedChannelOrders(): List<ChannelOrderChoice> =
        JSONArray(sendApiRequest("GET", apiUrl("/channel-orders/featured"), AuthorizationMode.NONE))
            .toJsonObjectList()
            .map(ChannelOrderChoice::fromJson)

    // TODO: Validate
    /** Returns the channel orders the signed-in user saved, oldest first. */
    fun fetchOwnedChannelOrders(): List<ChannelOrderChoice> {
        val query = listOf("scope" to "owned", "limit" to OWNED_CHANNEL_ORDER_LIMIT.toString())
        val ownedChannelOrdersJson = JSONObject(
            sendApiRequest("GET", apiUrl("/channel-orders", query), AuthorizationMode.REQUIRED),
        )
        return ownedChannelOrdersJson.getJSONArray("data").toJsonObjectList().map(ChannelOrderChoice::fromJson)
    }

    // TODO: Validate
    private fun parseGuideVideosPage(channelEpisodesJson: JSONObject): GuideVideosPage {
        val episodesJson = channelEpisodesJson.getJSONArray("episodes")
        val seasonIdToSeasonJson = channelEpisodesJson.getJSONObject("seasons")
        val titleIdToTitleJson = channelEpisodesJson.getJSONObject("titles")
        val sourceIdToSourceJson = channelEpisodesJson.getJSONObject("sources")
        val pluginIdToPluginJson = channelEpisodesJson.getJSONObject("plugins")
        return GuideVideosPage(
            videos = episodesJson.toJsonObjectList().map { episodeJson ->
                parseGuideVideo(
                    episodeJson,
                    seasonIdToSeasonJson,
                    titleIdToTitleJson,
                    sourceIdToSourceJson,
                    pluginIdToPluginJson,
                )
            }.filterNot { guideVideo ->
                findStreamingSite(guideVideo)?.isVideoUnplayable?.invoke(guideVideo) == true
            },
            hasMoreVideos = channelEpisodesJson.getBoolean("has_more"),
        )
    }

    // TODO: Validate
    private fun parseGuideVideo(
        episodeJson: JSONObject,
        seasonIdToSeasonJson: JSONObject,
        titleIdToTitleJson: JSONObject,
        sourceIdToSourceJson: JSONObject,
        pluginIdToPluginJson: JSONObject,
    ): GuideVideo {
        val seasonJson = seasonIdToSeasonJson.getJSONObject(episodeJson.getString("season_id"))
        val titleJson = titleIdToTitleJson.getJSONObject(seasonJson.getString("title_id"))
        // An episode that plays the user's custom media says so with a source of its own. Every other episode's source
        // is its title's source.
        val sourceId = episodeJson.optNullableString("source_id") ?: titleJson.getString("source_id")
        val sourceJson = sourceIdToSourceJson.getJSONObject(sourceId)
        val pluginJson = pluginIdToPluginJson.getJSONObject(sourceJson.getString("plugin_id"))
        val isLinkedToTmdbEpisode = episodeJson.optNullableString("tmdb_record_episode_id") != episodeJson.getString("id")
        val pluginKey = pluginJson.getString("key")
        val internetArchiveUploader = if (pluginKey == INTERNET_ARCHIVE_PLUGIN_KEY) {
            uploaderFromInternetArchiveTitleUrl(titleJson.optNullableString("url"))
        } else {
            null
        }
        val sourceTitles = if (isLinkedToTmdbEpisode) {
            linkedSourceEpisodeTitles(episodeJson, seasonJson, titleJson)
        } else {
            unlinkedEpisodeTitles(episodeJson, seasonJson, titleJson)
        }
        return GuideVideo(
            episodeId = episodeJson.getString("id"),
            // An uploader title is named after its uploader, which says nothing about the episode.
            sourceTitles = if (internetArchiveUploader == null) {
                sourceTitles
            } else {
                sourceTitles.copy(titleName = titleNameUnlessOnlyUploader(sourceTitles.titleName, internetArchiveUploader))
            },
            tmdbTitles = if (isLinkedToTmdbEpisode) tmdbEpisodeTitles(episodeJson) else null,
            url = episodeJson.getString("url"),
            episodeKey = episodeJson.optNullableString("key"),
            // A linked episode's duration is TMDB's, so the source's duration fills in when TMDB has none.
            duration = episodeJson.optNullableDouble("duration") ?: episodeJson.optNullableDouble("source_duration"),
            thumbnailUrl = absoluteAssetUrl(videoThumbnailUrl(episodeJson)),
            faviconUrl = absoluteAssetUrl(sourceJson.optNullableString("favicon_url")),
            pluginKey = pluginKey,
            watched = !episodeJson.isNull("watch_date"),
            watchCompleted = episodeJson.optBoolean("completed", false),
            watchId = episodeJson.optNullableString("episode_watch_id"),
            titleId = seasonJson.getString("title_id"),
            description = episodeJson.optNullableString("description"),
            sourceKey = sourceJson.getString("key"),
            mediaType = titleJson.optNullableString("media_type"),
            isInternetArchiveUploaderVideo = internetArchiveUploader != null,
        )
    }

    // TODO: Validate
    /**
     * Return the uploader an Internet Archive uploader title holds the uploads of, or null when the title is not an
     * uploader's uploads. Only an uploader title's URL is a search for uploader:"<uploader>", which the backend's
     * InternetArchiveBase.title_url builds.
     */
    private fun uploaderFromInternetArchiveTitleUrl(internetArchiveTitleUrl: String?): String? {
        val encodedSearchQuery = internetArchiveTitleUrl
            ?.let { runCatching { URI(it).rawQuery }.getOrNull() }
            ?.split("&")
            ?.firstOrNull { it.startsWith("query=") }
            ?.removePrefix("query=")
            ?: return null
        val internetArchiveSearchQuery = URLDecoder.decode(encodedSearchQuery, Charsets.UTF_8.name())
        return INTERNET_ARCHIVE_UPLOADER_QUERY_REGEX.matchEntire(internetArchiveSearchQuery)?.groupValues?.get(1)
    }

    // TODO: Validate
    /** Return the title name, or null when the name is only the uploader. Case and surrounding spaces are ignored. */
    private fun titleNameUnlessOnlyUploader(titleName: String?, uploader: String): String? =
        titleName?.takeUnless { it.trim().equals(uploader.trim(), ignoreCase = true) }

    // TODO: Validate
    /** Return the titles of an episode that is not linked to TMDB, which keeps its own titles in its main fields. */
    private fun unlinkedEpisodeTitles(episodeJson: JSONObject, seasonJson: JSONObject, titleJson: JSONObject): EpisodeTitles =
        EpisodeTitles(
            titleName = titleJson.optNullableString("name"),
            seasonNumber = seasonJson.optNullableDouble("season_number"),
            seasonName = seasonJson.optNullableString("name"),
            episodeNumber = episodeJson.optNullableDouble("episode_number"),
            episodeName = episodeJson.optNullableString("name"),
            airDate = episodeJson.optNullableString("air_date"),
            duration = episodeJson.optNullableDouble("duration"),
        )

    // TODO: Validate
    /** Return the source website's titles of an episode that is linked to TMDB. */
    private fun linkedSourceEpisodeTitles(episodeJson: JSONObject, seasonJson: JSONObject, titleJson: JSONObject): EpisodeTitles =
        EpisodeTitles(
            titleName = episodeJson.optNullableString("source_title_name") ?: titleJson.optNullableString("name"),
            seasonNumber = episodeJson.optNullableDouble("source_season_number"),
            seasonName = episodeJson.optNullableString("source_season_name") ?: seasonJson.optNullableString("name"),
            episodeNumber = episodeJson.optNullableDouble("source_episode_number"),
            episodeName = episodeJson.optNullableString("source_name"),
            airDate = episodeJson.optNullableString("source_air_date"),
            duration = episodeJson.optNullableDouble("source_duration"),
        )

    // TODO: Validate
    /** Return TMDB's titles of an episode that is linked to TMDB. */
    private fun tmdbEpisodeTitles(episodeJson: JSONObject): EpisodeTitles =
        EpisodeTitles(
            titleName = episodeJson.optNullableString("tmdb_title_name"),
            seasonNumber = episodeJson.optNullableDouble("tmdb_season_number"),
            seasonName = episodeJson.optNullableString("tmdb_season_name"),
            episodeNumber = episodeJson.optNullableDouble("tmdb_episode_number"),
            episodeName = episodeJson.optNullableString("name"),
            airDate = episodeJson.optNullableString("air_date"),
            duration = episodeJson.optNullableDouble("duration"),
        )

    // TODO: Validate
    private fun videoThumbnailUrl(episodeJson: JSONObject): String? {
        val imagesJson = episodeJson.getJSONArray("images").toJsonObjectList()
        val thumbnailImageJson = THUMBNAIL_IMAGE_KINDS_BY_PREFERENCE.firstNotNullOfOrNull { imageKind ->
            imagesJson.firstOrNull { imageJson -> imageJson.getString("kind") == imageKind }
        }
        return thumbnailImageJson?.getJSONObject("urls")?.getString("w300")
    }

    // TODO: Validate
    fun advanceChannelEpisodeSeeds(channelIds: List<String>) {
        sendApiRequest(
            method = "POST",
            url = apiUrl("/users/me/episode-seeds/channels/advance"),
            authorization = AuthorizationMode.REQUIRED,
            body = JSONObject().put("channel_ids", JSONArray(channelIds)).toString(),
        )
    }

    // TODO: Validate
    fun advanceEveryChannelEpisodeSeed() {
        sendApiRequest("POST", apiUrl("/users/me/episode-seeds/advance"), AuthorizationMode.REQUIRED)
    }

    // TODO: Validate
    fun advanceChannelOrderSeed() {
        sendApiRequest("POST", apiUrl("/users/me/episode-seeds/channel-order/advance"), AuthorizationMode.REQUIRED)
    }

    // TODO: Validate
    fun forgetStoredEpisodeOrders(channelIds: List<String>?) {
        sendApiRequest(
            method = "POST",
            url = apiUrl("/users/me/stored-episode-orders/forget"),
            authorization = AuthorizationMode.REQUIRED,
            body = JSONObject()
                .put("channel_ids", channelIds?.let { JSONArray(it) } ?: JSONObject.NULL)
                .toString(),
        )
    }

    
    // TODO: Validate
    fun favoriteChannel(channelId: String) {
        sendApiRequest("POST", apiUrl("/channels/${urlEncoded(channelId)}/favorite"), AuthorizationMode.REQUIRED)
    }

    
    // TODO: Validate
    fun unfavoriteChannel(channelId: String) {
        sendApiRequest("DELETE", apiUrl("/channels/${urlEncoded(channelId)}/favorite"), AuthorizationMode.REQUIRED)
    }

    // TODO: Validate
    fun markEpisodeWatched(episodeId: String, completed: Boolean, channelId: String): String {
        val responseText = sendApiRequest(
            method = "POST",
            url = apiUrl("/episodes/${urlEncoded(episodeId)}/watches"),
            authorization = AuthorizationMode.REQUIRED,
            body = JSONObject()
                .put("watch_date", Instant.now().toString())
                .put("completed", completed)
                .put("channel_id", channelId)
                .toString(),
        )
        return JSONObject(responseText).getString("id")
    }

    // TODO: Validate
    fun fetchIncompleteWatchId(episodeId: String): String? {
        val watchesJson = JSONArray(
            sendApiRequest("GET", apiUrl("/episodes/${urlEncoded(episodeId)}/watches"), AuthorizationMode.REQUIRED),
        )
        return watchesJson.toJsonObjectList()
            .firstOrNull { !it.optBoolean("completed", false) }
            ?.getString("id")
    }

    // TODO: Validate
    fun completeWatch(watchId: String) {
        sendApiRequest(
            method = "PATCH",
            url = apiUrl("/watches/${urlEncoded(watchId)}"),
            authorization = AuthorizationMode.REQUIRED,
            body = JSONObject().put("completed", true).toString(),
        )
    }

    // TODO: Validate
    fun deleteWatch(watchId: String) {
        sendApiRequest("DELETE", apiUrl("/watches/${urlEncoded(watchId)}"), AuthorizationMode.REQUIRED)
    }

    // TODO: Validate
    private enum class AuthorizationMode {
        NONE,
        OPTIONAL,
        REQUIRED,
    }

    // TODO: Validate
    private fun sendApiRequest(
        method: String,
        url: String,
        authorization: AuthorizationMode,
        body: String? = null,
        contentType: String = "application/json",
    ): String {
        val accessToken = readAccessToken()
        if (authorization == AuthorizationMode.REQUIRED && accessToken.isNullOrEmpty()) {
            throw ApiException(401, "Not signed in")
        }
        val sentAccessToken = accessToken?.takeIf { it.isNotEmpty() && authorization != AuthorizationMode.NONE }
        return try {
            sendHttpRequestAndReadBody(method, url, sentAccessToken, body, contentType)
        } catch (rejectedSignInError: ApiException) {
            if (!rejectedSignInError.isSignInRejected || authorization != AuthorizationMode.OPTIONAL) throw rejectedSignInError
            sendHttpRequestAndReadBody(method, url, null, body, contentType)
        }
    }

    // TODO: Validate
    private fun sendHttpRequestAndReadBody(
        method: String,
        url: String,
        sentAccessToken: String?,
        body: String?,
        contentType: String,
    ): String {
        // The preferences go in the URL rather than a header because Cloudflare's cache key is the URL. A header
        // would let the edge serve a response cached for other preferences.
        val sentUrl = readLocalSourcePreferencesJson()?.let { localSourcePreferencesJson ->
            val querySeparator = if ('?' in url) '&' else '?'
            "$url${querySeparator}source_preferences=${encodeSourcePreferencesQuery(localSourcePreferencesJson)}"
        } ?: url
        val connection = openHttpConnection(sentUrl)
        try {
            connection.requestMethod = method
            connection.setRequestProperty("Accept", "application/json")
            if (sentAccessToken != null) {
                connection.setRequestProperty("Authorization", "Bearer $sentAccessToken")
            }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType)
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val statusCode = connection.responseCode
            val isSuccessful = statusCode in SUCCESSFUL_STATUS_CODES
            val responseStream = if (isSuccessful) connection.inputStream else connection.errorStream
            val responseText = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (!isSuccessful) {
                val responseErrorDetail = parseErrorDetail(responseText)
                val isSignInRejected = sentAccessToken != null &&
                    (statusCode == 401 || (statusCode == 403 && responseErrorDetail == "Could not validate credentials"))
                throw ApiException(
                    statusCode,
                    responseErrorDetail ?: "$method $url failed: $statusCode",
                    isSignInRejected,
                )
            }
            return responseText
        } finally {
            connection.disconnect()
        }
    }

    // TODO: Validate
    private fun parseErrorDetail(responseText: String): String? =
        when (val detail = runCatching { JSONObject(responseText).opt("detail") }.getOrNull()) {
            is String -> detail
            is JSONArray -> detail.optJSONObject(0)?.optNullableString("msg")
            else -> null
        }

    // TODO: Validate
    fun channelImageUrl(imageId: String): String = apiUrl("/channel-images/${urlEncoded(imageId)}/w300")

    // TODO: Validate
    private fun apiUrl(path: String, query: List<Pair<String, String>> = emptyList()): String {
        val queryString = encodedKeyValuePairs(query)
        return "$API_ORIGIN/api/v1$path" + if (queryString.isEmpty()) "" else "?$queryString"
    }

    // TODO: Validate
    private fun encodedKeyValuePairs(keyValuePairs: List<Pair<String, String>>): String =
        keyValuePairs.joinToString("&") { (pairKey, pairValue) -> "${urlEncoded(pairKey)}=${urlEncoded(pairValue)}" }

    // TODO: Validate
    private fun urlEncoded(value: String): String = URLEncoder.encode(value, "UTF-8")

    // TODO: Validate
    private fun absoluteAssetUrl(assetUrl: String?): String? =
        assetUrl?.let { relativeOrAbsoluteAssetUrl ->
            // The website serves the files under /assets/, such as the custom media source's icon. The API serves
            // every other relative path.
            val assetOrigin = if (relativeOrAbsoluteAssetUrl.startsWith(WEBSITE_ASSETS_PATH)) WEBSITE_ORIGIN else API_ORIGIN
            URI("$assetOrigin/").resolve(relativeOrAbsoluteAssetUrl).toString()
        }

    // TODO: Validate
    companion object {
        // TODO: Validate
        const val API_ORIGIN = "https://api.streamchanneler.com"
        // TODO: Validate
        private const val WEBSITE_ORIGIN = "https://streamchanneler.com"
        // TODO: Validate
        private const val WEBSITE_ASSETS_PATH = "/assets/"
        // TODO: Validate
        private const val GUIDE_VIDEO_LIMIT = 20

        // The most saved channel orders read at once. Users save far fewer than this.
        private const val OWNED_CHANNEL_ORDER_LIMIT = 100
        // TODO: Validate
        private val USER_CURRENT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")
        // TODO: Validate
        private val SUCCESSFUL_STATUS_CODES = 200..299
        // TODO: Validate
        private val THUMBNAIL_IMAGE_KINDS_BY_PREFERENCE = listOf("still", "backdrop", "poster")
        // TODO: Validate
        private val INTERNET_ARCHIVE_UPLOADER_QUERY_REGEX = Regex("""uploader:"(.*)"""")
    }
}

// TODO: Validate
/**
 * Returns the source preferences JSON compressed with raw deflate and encoded as base64url without padding, the format
 * the API reads from the source_preferences query parameter. The plain JSON for every source is longer than
 * Cloudflare's 16 KB URL limit once URL-encoded; compressed it is about 3 KB.
 *
 * TODO: Warning: This docstring was AI generated.
 */
fun encodeSourcePreferencesQuery(sourcePreferencesJson: String): String {
    val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
    try {
        deflater.setInput(sourcePreferencesJson.toByteArray(Charsets.UTF_8))
        deflater.finish()
        val compressedBytes = ByteArrayOutputStream()
        val compressionBuffer = ByteArray(4096)
        while (!deflater.finished()) {
            compressedBytes.write(compressionBuffer, 0, deflater.deflate(compressionBuffer))
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(compressedBytes.toByteArray())
    } finally {
        deflater.end()
    }
}

// TODO: Validate
fun openHttpConnection(url: String): HttpURLConnection {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 30_000
    connection.setRequestProperty("User-Agent", "StreamChanneler/${BuildConfig.VERSION_NAME} (Android)")
    return connection
}
