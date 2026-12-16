package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ProfileEditor(
    val name: FullName,
    val showErrors: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false
)

private data class SessionEditor(val token: String, val form: ProfileEditor)

data class AccountUiState(
    val profile: AccountProfile? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val editor: ProfileEditor? = null
)

class AccountViewModel(
    private val authRepository: IAuthRepository,
    private val languagePreferences: AppLanguagePreferences
) : ViewModel() {
    private val mutableTheme = MutableStateFlow(ThemeMode.SYSTEM)
    private val mutableLanguage = MutableStateFlow(languagePreferences.read())

    private val editor = MutableStateFlow<SessionEditor?>(null)

    val uiState = combine(
        authRepository.session, mutableTheme, mutableLanguage, editor
    ) { session, theme, language, draft ->
        val form = draft?.takeIf { it.token == session?.token }?.form
        AccountUiState(session?.profile, theme, language, form)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AccountUiState(profile = authRepository.session.value?.profile, language = mutableLanguage.value)
    )

    fun editName(name: FullName?) {
        val session = authRepository.session.value ?: return
        val current = editor.value?.takeIf { it.token == session.token }?.form
        if (current?.saving == true) return
        editor.value = name?.let {
            SessionEditor(session.token, ProfileEditor(it, showErrors = current?.showErrors == true))
        }
    }

    fun saveName() {
        val (token, draft) = editor.value ?: return
        if (draft.saving || token != authRepository.session.value?.token) return
        val name = draft.name.trimmed()
        if (!name.isValid()) {
            editor.value = SessionEditor(token, draft.copy(showErrors = true))
            return
        }
        val saving = SessionEditor(token, draft.copy(saving = true, saveFailed = false))
        editor.value = saving
        viewModelScope.launch {
            try {
                authRepository.updateName(name)
                editor.compareAndSet(saving, null)
            } catch (_: IOException) {
                editor.compareAndSet(saving, SessionEditor(token, draft.copy(saveFailed = true)))
            }
        }
    }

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
        editor.value = null
        viewModelScope.launch { authRepository.signOut() }
    }
}
