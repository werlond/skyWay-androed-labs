package com.university.skyway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable
fun RegistrationScreen(
    state: RegistrationUiState,
    connection: ServerConnection,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onLoginClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val isSubmitting = state.status == RegistrationStatus.SUBMITTING
    val canSubmit = state.canEdit && connection == ServerConnection.AVAILABLE
    val submit = {
        if (canSubmit) {
            focusManager.clearFocus()
            onSubmit()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.registration_title), style = MaterialTheme.typography.headlineSmall)
        if (state.status == RegistrationStatus.REGISTERED) {
            Text(stringResource(R.string.registration_success))
            Button(onClick = onLoginClick, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.login_action))
            }
            return@Column
        }
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.canEdit,
            label = { Text(stringResource(R.string.registration_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            isError = state.nameInvalid,
            supportingText = if (state.nameInvalid) {
                { Text(stringResource(R.string.registration_name_invalid)) }
            } else null
        )
        EmailField(
            value = state.email,
            onValueChange = onEmailChange,
            error = state.emailError,
            enabled = state.canEdit
        )
        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            errorMessage = if (state.passwordInvalid) R.string.registration_password_invalid else null,
            onDone = submit,
            enabled = state.canEdit
        )
        if (state.status == RegistrationStatus.REQUEST_FAILED && connection == ServerConnection.AVAILABLE) {
            RequestErrorMessage(R.string.registration_request_failed)
        }
        AuthConnectionNotice(connection)
        Button(onClick = submit, modifier = Modifier.fillMaxWidth(), enabled = canSubmit) {
            Text(stringResource(if (isSubmitting) R.string.registration_submitting else R.string.registration_action))
        }
        if (isSubmitting) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}
