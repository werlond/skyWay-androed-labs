package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AccountUiState(
    val profile: AccountProfile? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM
)

class AccountViewModel(
    private val authRepository: IAuthRepository,
    private val languagePreferences: AppLanguagePreferences
) : ViewModel() {
    private val mutableTheme = MutableStateFlow(ThemeMode.SYSTEM)
    private val mutableLanguage = MutableStateFlow(languagePreferences.read())

    val uiState = combine(authRepository.session, mutableTheme, mutableLanguage) { session, theme, language ->
        AccountUiState(session?.profile, theme, language)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AccountUiState(profile = authRepository.session.value?.profile, language = mutableLanguage.value)
    )

    fun changeTheme(theme: ThemeMode) {
        mutableTheme.value = theme
    }

    fun changeLanguage(language: AppLanguage) {
        if (language == mutableLanguage.value) return
        languagePreferences.write(language)
        refreshLanguage()
    }

    fun refreshLanguage() {
        mutableLanguage.value = languagePreferences.read()
    }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }
}
