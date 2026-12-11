package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

enum class LoginStatus {
    IDLE,
    SUBMITTING,
    INVALID_CREDENTIALS,
    REQUEST_FAILED,
    SIGNED_IN
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: EmailError? = null,
    val passwordMissing: Boolean = false,
    val status: LoginStatus = LoginStatus.IDLE
) {
    val canEdit: Boolean
        get() = status != LoginStatus.SUBMITTING && status != LoginStatus.SIGNED_IN
}

class LoginViewModel(private val authRepository: IAuthRepository) : ViewModel() {
    private val mutableUiState = MutableStateFlow(LoginUiState())
    val uiState = mutableUiState.asStateFlow()

    fun changeEmail(email: String) {
        mutableUiState.update { state ->
            if (state.canEdit) state.copy(email = email, emailError = null, status = LoginStatus.IDLE)
            else state
        }
    }

    fun changePassword(password: String) {
        mutableUiState.update { state ->
            if (state.canEdit) state.copy(password = password, passwordMissing = false, status = LoginStatus.IDLE)
            else state
        }
    }

    fun submit() {
        val state = mutableUiState.value
        if (!state.canEdit) return

        val email = state.email.trim().lowercase()
        val emailError = validateAccountEmail(email)
        val passwordMissing = state.password.isEmpty()
        if (emailError != null || passwordMissing) {
            mutableUiState.value = state.copy(emailError = emailError, passwordMissing = passwordMissing)
            return
        }

        mutableUiState.value = state.copy(status = LoginStatus.SUBMITTING)
        viewModelScope.launch {
            val status = try {
                if (authRepository.signIn(email, state.password)) {
                    LoginStatus.SIGNED_IN
                } else {
                    LoginStatus.INVALID_CREDENTIALS
                }
            } catch (_: IOException) {
                LoginStatus.REQUEST_FAILED
            } catch (_: SerializationException) {
                LoginStatus.REQUEST_FAILED
            }

            if (status == LoginStatus.SIGNED_IN) {
                mutableUiState.value = LoginUiState(status = status)
            } else {
                mutableUiState.update { it.copy(status = status) }
            }
        }
    }
}
