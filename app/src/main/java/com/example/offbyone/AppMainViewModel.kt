package com.example.offbyone

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.core.ui.theme.ThemeMode
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AppRootUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val codeFontSizeSp: Int = 14
)

@HiltViewModel
class AppMainViewModel @Inject constructor(
    appPreferences: AppPreferences,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    val uiState: StateFlow<AppRootUiState> = combine(
        appPreferences.themeMode,
        appPreferences.codeFontSizeSp
    ) { theme, fontSize ->
        AppRootUiState(
            themeMode = theme,
            codeFontSizeSp = fontSize
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppRootUiState()
    )

    init {
        viewModelScope.launch {
            catalogRepository.syncIfNeeded(force = false)
        }
    }
}
