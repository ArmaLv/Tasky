package com.tasky.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasky.app.data.prefs.PreferencesRepository
import com.tasky.app.data.prefs.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Supplies the theme preferences that [MainActivity] applies to [com.tasky.app.ui.theme.TaskyTheme]. */
@HiltViewModel
class MainViewModel @Inject constructor(
    preferences: PreferencesRepository,
) : ViewModel() {
    val prefs: StateFlow<UserPreferences> = preferences.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())
}
