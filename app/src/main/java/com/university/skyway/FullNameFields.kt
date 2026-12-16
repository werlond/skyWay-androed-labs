package com.university.skyway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable
internal fun FullNameFields(
    name: FullName,
    onNameChange: (FullName) -> Unit,
    showErrors: Boolean,
    enabled: Boolean,
    lastAction: ImeAction = ImeAction.Done
) {
    val noPatronymic = name.patronymic == null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NameField(R.string.last_name, name.lastName, showErrors, enabled, ImeAction.Next) {
            onNameChange(name.copy(lastName = it))
        }
        NameField(
            R.string.first_name, name.firstName, showErrors, enabled,
            if (noPatronymic) lastAction else ImeAction.Next
        ) {
            onNameChange(name.copy(firstName = it))
        }
        NameField(
            R.string.patronymic, name.patronymic.orEmpty(), showErrors && !noPatronymic,
            enabled && !noPatronymic, lastAction
        ) {
            onNameChange(name.copy(patronymic = it))
        }
        Row(
            modifier = Modifier.fillMaxWidth().toggleable(
                value = noPatronymic,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onNameChange(name.copy(patronymic = if (it) null else "")) }
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Checkbox(checked = noPatronymic, onCheckedChange = null, enabled = enabled)
            Text(stringResource(R.string.no_patronymic))
        }
    }
}

@Composable
private fun NameField(
    label: Int,
    value: String,
    showErrors: Boolean,
    enabled: Boolean,
    imeAction: ImeAction,
    onChange: (String) -> Unit
) {
    val invalid = showErrors && !isNamePartValid(value)
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = imeAction),
        isError = invalid,
        supportingText = if (invalid) {
            { Text(stringResource(if (value.isBlank()) R.string.name_required else R.string.name_invalid)) }
        } else null
    )
}
