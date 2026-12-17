package com.hridoy.presence.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hridoy.presence.BuildConfig
import com.hridoy.presence.PresenceApplication
import com.hridoy.presence.auth.DiscordAccount
import com.hridoy.presence.auth.DiscordOAuthClient
import com.hridoy.presence.auth.Pkce
import com.hridoy.presence.auth.SecureTokenStore
import com.hridoy.presence.auth.StoredAuth
import com.hridoy.presence.auth.UsageAccess
import com.hridoy.presence.data.local.HistoryEntity
import com.hridoy.presence.data.local.GameEntity
import com.hridoy.presence.data.local.PresetEntity
import com.hridoy.presence.data.local.PresencePreferences
import com.hridoy.presence.data.local.SettingsStore
import com.hridoy.presence.data.model.PresenceDraft
import com.hridoy.presence.media.MediaState
import com.hridoy.presence.media.MediaTrack
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PresenceUiState(
    val account: DiscordAccount? = null,
    val draft: PresenceDraft = PresenceDraft(),
    val presets: List<PresetEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val games: List<GameEntity> = emptyList(),
    val usageAccessGranted: Boolean = false,
    val detectedPackage: String? = null,
    val mediaTrack: MediaTrack? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
    val editingPresetId: String? = null,
    val preferences: PresencePreferences = PresencePreferences()
)

class PresenceViewModel(application: Application) : AndroidViewModel(application) {
    private val tokenStore = SecureTokenStore(application)
    private val settingsStore = SettingsStore(application)
    private val oauth = DiscordOAuthClient(
        BuildConfig.DISCORD_CLIENT_ID,
        "discord-${BuildConfig.DISCORD_CLIENT_ID}:/authorize/callback"
    )
    private val dao = (application as PresenceApplication).database.presenceDao()
    private val mutableState = MutableStateFlow(
        PresenceUiState(usageAccessGranted = UsageAccess.isGranted(application))
    )
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            dao.observePresets().collect { rows -> mutableState.update { it.copy(presets = rows) } }
        }
        viewModelScope.launch {
            dao.observeHistory().collect { rows -> mutableState.update { it.copy(history = rows) } }
        }
        viewModelScope.launch {
            dao.observeGames().collect { rows -> mutableState.update { it.copy(games = rows) } }
        }
        viewModelScope.launch {
            MediaState.track.collect { track ->
                mutableState.update { it.copy(mediaTrack = track) }
            }
        }
        viewModelScope.launch {
            settingsStore.preferences.collect { preferences ->
                mutableState.update { it.copy(preferences = preferences) }
            }
        }
        viewModelScope.launch { restoreAccount() }
    }

    fun beginDiscordLogin(onReady: (String?) -> Unit) {
        if (BuildConfig.DISCORD_CLIENT_ID.isBlank()) {
            mutableState.update {
                it.copy(message = "Discord login needs an application ID. See README setup instructions.")
            }
            onReady(null)
            return
        }
        val attempt = Pkce.createAttempt()
        viewModelScope.launch {
            try {
                tokenStore.write(
                    StoredAuth("", "", 0L, pendingState = attempt.state, pendingVerifier = attempt.verifier)
                )
                onReady(oauth.authorizationUrl(attempt))
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(message = failure.message ?: "Could not start Discord sign-in.")
                }
                onReady(null)
            }
        }
    }

    fun handleOAuthCallback(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, message = null) }
            try {
                val expectedScheme = "discord-${BuildConfig.DISCORD_CLIENT_ID}"
                check(uri.scheme == expectedScheme && uri.path == "/authorize/callback") {
                    "This Discord callback does not match the configured redirect."
                }
                val current = tokenStore.read() ?: error("No active Discord sign-in was found.")
                check(Pkce.matchesState(current.pendingState, uri.getQueryParameter("state"))) {
                    "Discord authorization state did not match; please try again."
                }
                val returnedError = uri.getQueryParameter("error")
                if (returnedError != null) {
                    error(uri.getQueryParameter("error_description") ?: "Discord authorization was cancelled.")
                }
                val code = uri.getQueryParameter("code") ?: error("Discord did not return an authorization code.")
                val tokens = oauth.exchange(code, current.pendingVerifier)
                tokenStore.write(
                    StoredAuth(tokens.accessToken, tokens.refreshToken, tokens.expiresAtMillis)
                )
                val profile = oauth.profile(tokens.accessToken)
                mutableState.update { it.copy(account = profile, isLoading = false, message = "Discord account connected.") }
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(isLoading = false, message = failure.message ?: "Discord sign-in failed.")
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            tokenStore.clear()
            mutableState.update { it.copy(account = null, message = "Discord account disconnected.") }
        }
    }

    fun updateDraft(draft: PresenceDraft) = mutableState.update { it.copy(draft = draft) }

    fun savePreset() {
        val draft = state.value.draft
        draft.validationError()?.let { message ->
            mutableState.update { it.copy(message = message) }
            return
        }
        viewModelScope.launch {
            val id = state.value.editingPresetId ?: UUID.randomUUID().toString()
            dao.savePreset(
                PresetEntity(
                    id = id, name = draft.name, details = draft.details, state = draft.state,
                    largeImage = draft.largeImage, smallImage = draft.smallImage,
                    largeImageText = draft.largeImageText, smallImageText = draft.smallImageText,
                    buttonOneLabel = draft.buttonOneLabel, buttonOneUrl = draft.buttonOneUrl,
                    buttonTwoLabel = draft.buttonTwoLabel, buttonTwoUrl = draft.buttonTwoUrl,
                    startedAtEpochMillis = draft.startedAtEpochMillis,
                    endsAtEpochMillis = draft.endsAtEpochMillis, activityType = draft.activityType,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.addHistory(HistoryEntity(name = draft.name, details = draft.details, state = draft.state, occurredAt = System.currentTimeMillis()))
            mutableState.update {
                it.copy(editingPresetId = id, message = "Preset saved locally. Preview only; not published to Discord.")
            }
        }
    }

    fun restorePreset(preset: PresetEntity) = mutableState.update {
        it.copy(draft = preset.toDraft(), editingPresetId = preset.id)
    }

    fun duplicatePreset(preset: PresetEntity) {
        mutableState.update {
            it.copy(draft = preset.toDraft().copy(name = "${preset.name} copy"), editingPresetId = null)
        }
    }

    fun deletePreset(id: String) {
        viewModelScope.launch { dao.deletePreset(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { dao.clearHistory() }
    }

    fun saveGame(title: String, packageName: String, platform: String) {
        if (title.isBlank() || packageName.isBlank()) {
            mutableState.update { it.copy(message = "Enter a game name and its Android package name.") }
            return
        }
        viewModelScope.launch {
            dao.saveGame(GameEntity(packageName.trim(), title.trim(), platform, System.currentTimeMillis()))
            mutableState.update { it.copy(message = "Game saved to your local catalog.") }
        }
    }

    fun deleteGame(packageName: String) {
        viewModelScope.launch { dao.deleteGame(packageName) }
    }

    fun refreshPermissions() {
        mutableState.update {
            it.copy(usageAccessGranted = UsageAccess.isGranted(getApplication<Application>()))
        }
    }

    fun detectForegroundPackage() {
        val packageName = UsageAccess.foregroundPackage(getApplication<Application>())
        mutableState.update {
            it.copy(
                detectedPackage = packageName,
                message = if (packageName == null) "No recent foreground app found. Grant Usage Access and try again." else null
            )
        }

        fun setManualPriority(enabled: Boolean) {
            viewModelScope.launch { settingsStore.setManualPriority(enabled) }
        }

        fun setAutomaticSwitching(enabled: Boolean) {
            viewModelScope.launch { settingsStore.setAutomaticSwitching(enabled) }
        }

        fun setDetectionPaused(enabled: Boolean) {
            viewModelScope.launch { settingsStore.setDetectionPaused(enabled) }
        }
    }

    private suspend fun restoreAccount() {
        try {
            val stored = tokenStore.read() ?: return
            if (stored.accessToken.isBlank()) return
            mutableState.update { it.copy(isLoading = true) }
            val tokens = if (stored.expiresAtMillis <= System.currentTimeMillis() + 60_000) {
                oauth.refresh(stored.refreshToken)
            } else null
            val usable = tokens?.let {
                StoredAuth(it.accessToken, it.refreshToken, it.expiresAtMillis)
                    .also { updated -> tokenStore.write(updated) }
            } ?: stored
            val profile = oauth.profile(usable.accessToken)
            mutableState.update { it.copy(account = profile, isLoading = false) }
        } catch (failure: Exception) {
            mutableState.update {
                it.copy(
                    account = null,
                    isLoading = false,
                    message = failure.message ?: "Could not restore the Discord session. Check your connection."
                )
            }
        }
    }
}
