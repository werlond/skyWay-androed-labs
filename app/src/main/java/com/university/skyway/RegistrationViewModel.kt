package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RegistrationStatus { IDLE, SUBMITTING, REQUEST_FAILED, REGISTERED }

data class RegistrationUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nameInvalid: Boolean = false,
    val emailError: EmailError? = null,
    val passwordInvalid: Boolean = false,
    val status: RegistrationStatus = RegistrationStatus.IDLE
) {
    val canEdit: Boolean
        get() = status != RegistrationStatus.SUBMITTING && status != RegistrationStatus.REGISTERED
}

class RegistrationViewModel(private val authRepository: IAuthRepository) : ViewModel() {
    private val mutableUiState = MutableStateFlow(RegistrationUiState())
    val uiState = mutableUiState.asStateFlow()

    fun changeName(name: String) {
        mutableUiState.update { state ->
            if (state.canEdit) state.copy(name = name, nameInvalid = false, status = RegistrationStatus.IDLE)
            else state
        }
    }

    fun changeEmail(email: String) {
        mutableUiState.update { state ->
            if (state.canEdit) state.copy(email = email, emailError = null, status = RegistrationStatus.IDLE)
            else state
        }
    }

    fun changePassword(password: String) {
        mutableUiState.update { state ->
            if (state.canEdit) {
                state.copy(password = password, passwordInvalid = false, status = RegistrationStatus.IDLE)
            } else state
        }
    }

    fun submit() {
        val state = mutableUiState.value
        if (!state.canEdit) return

        val name = state.name.trim()
        val email = state.email.trim().lowercase()
        val nameInvalid = name.isEmpty() || name.length > 80
        val emailError = validateAccountEmail(email)
        val passwordInvalid = state.password.length !in 8..128
        if (nameInvalid || emailError != null || passwordInvalid) {
            mutableUiState.value = state.copy(
                nameInvalid = nameInvalid,
                emailError = emailError,
                passwordInvalid = passwordInvalid
            )
            return
        }

        mutableUiState.value = state.copy(status = RegistrationStatus.SUBMITTING)
        viewModelScope.launch {
            try {
                mutableUiState.value = if (authRepository.register(name, email, state.password)) {
                    RegistrationUiState(status = RegistrationStatus.REGISTERED)
                } else {
                    state.copy(emailError = EmailError.ALREADY_REGISTERED, status = RegistrationStatus.IDLE)
                }
            } catch (_: IOException) {
                mutableUiState.value = state.copy(status = RegistrationStatus.REQUEST_FAILED)
            }
        }
    }
}
