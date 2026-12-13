package com.tools.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.domain.model.AppSettings
import com.tools.domain.usecase.ObserveSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
) : ViewModel() {

    /** null sampai pengaturan pertama terbaca, agar tema yang salah tidak sempat berkedip. */
    val settings: StateFlow<AppSettings?> = observeSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )
}
