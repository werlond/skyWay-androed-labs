package com.university.skyway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    state: LoginUiState,
    connection: ServerConnection,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onRegistrationClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val isSubmitting = state.status == LoginStatus.SUBMITTING || state.status == LoginStatus.SIGNED_IN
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
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineSmall)
        EmailField(
            value = state.email,
            onValueChange = onEmailChange,
            error = state.emailError,
            enabled = state.canEdit
        )
        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            errorMessage = if (state.passwordMissing) R.string.password_required else null,
            onDone = submit,
            enabled = state.canEdit
        )
        val errorMessage = when (state.status) {
            LoginStatus.INVALID_CREDENTIALS -> R.string.login_invalid_credentials
            LoginStatus.REQUEST_FAILED -> R.string.login_request_failed.takeIf {
                connection == ServerConnection.AVAILABLE
            }
            else -> null
        }
        if (errorMessage != null) {
            RequestErrorMessage(errorMessage)
        }
        AuthConnectionNotice(connection)
        Button(onClick = submit, modifier = Modifier.fillMaxWidth(), enabled = canSubmit) {
            Text(stringResource(if (isSubmitting) R.string.login_submitting else R.string.login_action))
        }
        if (isSubmitting) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.login_no_account),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onRegistrationClick, enabled = canSubmit) {
                Text(stringResource(R.string.registration_link))
            }
        }
    }
}

@Composable
internal fun AuthConnectionNotice(
    connection: ServerConnection,
    onNetworkPermissionClick: (() -> Unit)? = null
) {
    val message = when (connection) {
        ServerConnection.AVAILABLE -> return
        ServerConnection.CHECKING -> R.string.auth_connection_checking
        ServerConnection.UNAVAILABLE -> R.string.auth_connection_unavailable
        ServerConnection.PERMISSION_REQUIRED -> R.string.auth_connection_permission
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = stringResource(message),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium
            )
            if (connection == ServerConnection.PERMISSION_REQUIRED && onNetworkPermissionClick != null) {
                TextButton(onClick = onNetworkPermissionClick) {
                    Text(stringResource(R.string.tickets_allow_local_network))
                }
            }
        }
    }
}

@Composable
internal fun EmailField(
    value: String,
    onValueChange: (String) -> Unit,
    error: EmailError?,
    enabled: Boolean
) {
    val errorMessage = when (error) {
        EmailError.REQUIRED -> R.string.account_email_required
        EmailError.INVALID -> R.string.account_email_invalid
        EmailError.ALREADY_REGISTERED -> R.string.registration_email_taken
        null -> null
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(R.string.account_email_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next
        ),
        isError = errorMessage != null,
        supportingText = if (errorMessage != null) {
            { Text(stringResource(errorMessage)) }
        } else null
    )
}

@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    errorMessage: Int?,
    onDone: () -> Unit,
    enabled: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(R.string.password_label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        isError = errorMessage != null,
        supportingText = if (errorMessage != null) {
            { Text(stringResource(errorMessage)) }
        } else null
    )
}

@Composable
internal fun RequestErrorMessage(message: Int) {
    Text(
        text = stringResource(message),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error
    )
}
