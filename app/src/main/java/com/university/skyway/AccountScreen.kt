package com.university.skyway

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private enum class AccountSetting { THEME, LANGUAGE }

@Composable
fun AccountScreen(
    state: AccountUiState,
    connection: ServerConnection,
    onLoginClick: () -> Unit,
    onNetworkPermissionClick: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onEditName: (FullName?) -> Unit,
    onSaveName: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val profile = state.profile
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = screenHeight).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (profile == null) {
                GuestAccount(
                    modifier = Modifier.fillMaxWidth().heightIn(min = screenHeight * 0.65f),
                    connection = connection,
                    onLoginClick = onLoginClick,
                    onNetworkPermissionClick = onNetworkPermissionClick
                )
            } else {
                SignedInProfile(profile, onEdit = { onEditName(profile.name) }, onSignOut = onSignOut)
                if (state.editor != null) {
                    EditNameDialog(state.editor, connection, onEditName, onSaveName)
                }
            }
            AppSettings(state, onThemeChange, onLanguageChange)
        }
    }
}

@Composable
private fun GuestAccount(
    modifier: Modifier,
    connection: ServerConnection,
    onLoginClick: () -> Unit,
    onNetworkPermissionClick: () -> Unit
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.account_sign_in_prompt),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        AuthConnectionNotice(connection, onNetworkPermissionClick)
        Button(onClick = onLoginClick, enabled = connection == ServerConnection.AVAILABLE) {
            Text(stringResource(R.string.login_action))
        }
    }
}

@Composable
private fun SignedInProfile(profile: AccountProfile, onEdit: () -> Unit, onSignOut: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(profile.name.displayName, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = profile.email,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onEdit) {
            Text(stringResource(R.string.edit_full_name))
        }
        TextButton(onClick = onSignOut) {
            Text(stringResource(R.string.account_sign_out))
        }
    }
}

@Composable
private fun EditNameDialog(
    editor: ProfileEditor,
    connection: ServerConnection,
    onEditName: (FullName?) -> Unit,
    onSaveName: () -> Unit
) {
    val online = connection == ServerConnection.AVAILABLE
    AlertDialog(
        onDismissRequest = { onEditName(null) },
        title = { Text(stringResource(R.string.edit_full_name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FullNameFields(editor.name, onEditName, editor.showErrors, enabled = !editor.saving)
                if (!online) {
                    Text(stringResource(R.string.profile_connection_required))
                } else if (editor.saveFailed) {
                    RequestErrorMessage(R.string.profile_save_failed)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSaveName, enabled = online && !editor.saving) {
                Text(stringResource(if (editor.saving) R.string.profile_saving else R.string.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEditName(null) }, enabled = !editor.saving) {
                Text(stringResource(R.string.account_settings_cancel))
            }
        }
    )
}

@Composable
private fun AppSettings(
    state: AccountUiState,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    var openSetting by rememberSaveable { mutableStateOf<AccountSetting?>(null) }

    Column {
        Text(
            text = stringResource(R.string.account_app_settings),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.account_theme)) },
            supportingContent = { Text(stringResource(state.theme.label())) },
            modifier = Modifier.clickable { openSetting = AccountSetting.THEME }
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.account_language)) },
            supportingContent = { Text(stringResource(state.language.label())) },
            modifier = Modifier.clickable { openSetting = AccountSetting.LANGUAGE }
        )
    }

    when (openSetting) {
        AccountSetting.THEME -> SettingsChoiceDialog(
            title = R.string.account_theme,
            options = ThemeMode.entries,
            selected = state.theme,
            label = { it.label() },
            onDismiss = { openSetting = null },
            onSelect = { mode ->
                openSetting = null
                onThemeChange(mode)
            }
        )
        AccountSetting.LANGUAGE -> SettingsChoiceDialog(
            title = R.string.account_language,
            options = AppLanguage.entries,
            selected = state.language,
            label = { it.label() },
            onDismiss = { openSetting = null },
            onSelect = { language ->
                openSetting = null
                onLanguageChange(language)
            }
        )
        null -> Unit
    }
}

@Composable
private fun <T> SettingsChoiceDialog(
    title: Int,
    options: List<T>,
    selected: T,
    label: (T) -> Int,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton
                        ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(stringResource(label(option)))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_settings_cancel)) }
        }
    )
}

private fun AppLanguage.label(): Int {
    return when (this) {
        AppLanguage.SYSTEM -> R.string.account_language_system
        AppLanguage.RUSSIAN -> R.string.account_language_russian
        AppLanguage.ENGLISH -> R.string.account_language_english
    }
}

private fun ThemeMode.label(): Int {
    return when (this) {
        ThemeMode.SYSTEM -> R.string.account_theme_system
        ThemeMode.LIGHT -> R.string.account_theme_light
        ThemeMode.DARK -> R.string.account_theme_dark
    }
}
