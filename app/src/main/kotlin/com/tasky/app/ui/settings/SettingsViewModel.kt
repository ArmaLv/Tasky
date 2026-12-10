package com.tasky.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasky.app.BuildConfig
import com.tasky.app.data.prefs.PreferencesRepository
import com.tasky.app.data.prefs.ThemeMode
import com.tasky.app.data.prefs.UserPreferences
import com.tasky.app.update.UpdateChecker
import com.tasky.app.update.UpdateInfo
import com.tasky.app.update.UpdateManager
import com.tasky.app.update.UpdateResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State of the "check for updates" flow shown in the About section. */
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data object Downloading : UpdateUiState
    /** The user must grant "install unknown apps" before the APK can be installed. */
    data class NeedsInstallPermission(val info: UpdateInfo) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    private val updateChecker: UpdateChecker,
    private val updateManager: UpdateManager,
) : ViewModel() {

    val appVersion: String = BuildConfig.VERSION_NAME

    val prefs: StateFlow<UserPreferences> = preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val _update = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val update: StateFlow<UpdateUiState> = _update.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferences.setDynamicColor(enabled) }
    }

    fun setDefaultReminderLead(minutes: Int) {
        viewModelScope.launch { preferences.setDefaultReminderLeadMinutes(minutes) }
    }

    fun checkForUpdates() {
        if (_update.value == UpdateUiState.Checking || _update.value == UpdateUiState.Downloading) return
        _update.value = UpdateUiState.Checking
        viewModelScope.launch {
            _update.value = when (val result = updateChecker.check()) {
                is UpdateResult.Available -> UpdateUiState.Available(result.info)
                is UpdateResult.UpToDate -> UpdateUiState.UpToDate
                is UpdateResult.Error -> UpdateUiState.Error(result.message)
            }
        }
    }

    /** Downloads the APK and launches the system installer; the user confirms the install there. */
    fun downloadAndInstall(info: UpdateInfo) {
        val apkUrl = info.apkUrl ?: return
        if (!updateManager.canInstall()) {
            _update.value = UpdateUiState.NeedsInstallPermission(info)
            return
        }
        _update.value = UpdateUiState.Downloading
        viewModelScope.launch {
            val file = updateManager.download(apkUrl)
            if (file == null) {
                _update.value = UpdateUiState.Error("Download failed")
            } else {
                updateManager.install(file)
                _update.value = UpdateUiState.Available(info)
            }
        }
    }

    fun installPermissionIntent() = updateManager.installPermissionIntent()

    fun dismissUpdateState() {
        _update.value = UpdateUiState.Idle
    }
}
