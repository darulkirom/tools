package com.tools.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.domain.model.AppSettings
import com.tools.domain.model.ThemeMode
import com.tools.domain.usecase.ObserveSettingsUseCase
import com.tools.domain.usecase.SetDynamicColorUseCase
import com.tools.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val setDynamicColor: SetDynamicColorUseCase,
) : ViewModel() {

    /** null selama pengaturan belum terbaca dari penyimpanan. */
    val settings: StateFlow<AppSettings?> = observeSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch { setThemeMode(mode) }
    }

    fun onDynamicColorChange(enabled: Boolean) {
        viewModelScope.launch { setDynamicColor(enabled) }
    }
}
