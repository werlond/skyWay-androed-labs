package com.university.skyway

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DatePicker
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.university.skyway.ui.theme.SkyWayTheme
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun SearchScreen(
    state: SearchUiState,
    onAction: (SearchAction) -> Unit,
    modifier: Modifier = Modifier,
    purchasedTickets: Set<TicketSelection> = emptySet(),
    onTicketClick: (TicketOption) -> Unit = {}
) {
    val form = state.form
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showReturnDatePicker by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            SearchFilters(
                form = form,
                onAction = onAction,
                onPickDepartureDate = { showDatePicker = true },
                onPickReturnDate = { showReturnDatePicker = true }
            )
        }

        val result = state.result
        if (result != SearchResult.Loading && result != SearchResult.LoadFailed) {
            item {
                Column {
                    if (state.refreshFailed) {
                        RequestErrorMessage(R.string.tickets_refresh_failed)
                    }
                    TextButton(
                        onClick = { onAction(SearchAction.RefreshCatalog) },
                        enabled = !state.isRefreshing
                    ) {
                        Text(
                            stringResource(
                                if (state.isRefreshing) R.string.tickets_loading else R.string.tickets_refresh
                            )
                        )
                    }
                }
            }
        }
        when (result) {
            SearchResult.Idle -> Unit
            SearchResult.Loading -> item {
                Row(
                    modifier = Modifier.padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.width(20.dp).height(20.dp))
                    Text(stringResource(R.string.tickets_loading))
                }
            }
            SearchResult.LoadFailed -> item {
                Column {
                    Text(
                        text = stringResource(R.string.tickets_load_failed),
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = { onAction(SearchAction.RefreshCatalog) }) {
                        Text(stringResource(R.string.tickets_retry))
                    }
                }
            }
            SearchResult.InvalidDates -> item {
                Text(stringResource(R.string.return_before_departure), color = MaterialTheme.colorScheme.error)
            }
            is SearchResult.Completed -> {
                if (result.options.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.search_no_results),
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                } else {
                    items(result.options, key = { "${it.outbound.id}-${it.inbound?.id}" }) { option ->
                        TicketOptionCard(
                            option = option,
                            onClick = { onTicketClick(option) },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            isPurchased = option.selection in purchasedTickets
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = form.departureDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            dismissButton = {
                TextButton(onClick = {
                    onAction(SearchAction.SelectDepartureDate(null))
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.clear_date))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onAction(SearchAction.SelectDepartureDate(it))
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.btn_ok))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showReturnDatePicker) {
        val returnDatePickerState = rememberDatePickerState(initialSelectedDateMillis = form.returnDateMillis)
        DatePickerDialog(
            onDismissRequest = { showReturnDatePicker = false },
            dismissButton = {
                TextButton(onClick = {
                    onAction(SearchAction.SelectReturnDate(null))
                    showReturnDatePicker = false
                }) {
                    Text(stringResource(R.string.clear_date))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    returnDatePickerState.selectedDateMillis?.let {
                        onAction(SearchAction.SelectReturnDate(it))
                    }
                    showReturnDatePicker = false
                }) {
                    Text(stringResource(R.string.btn_ok))
                }
            }
        ) {
            DatePicker(state = returnDatePickerState)
        }
    }
}

@Composable
private fun SearchFilters(
    form: SearchForm,
    onAction: (SearchAction) -> Unit,
    onPickDepartureDate: () -> Unit,
    onPickReturnDate: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
    val keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneOffset.UTC) }

    val classes = listOf(
        stringResource(R.string.class_economy),
        stringResource(R.string.class_comfort),
        stringResource(R.string.class_business)
    )

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = form.from,
                onValueChange = { onAction(SearchAction.ChangeFrom(it)) },
                singleLine = true,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                label = { Text(stringResource(R.string.label_from)) },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onAction(SearchAction.SwapCities) }) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = stringResource(R.string.btn_swap)
                )
            }
            OutlinedTextField(
                value = form.to,
                onValueChange = { onAction(SearchAction.ChangeTo(it)) },
                singleLine = true,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                label = { Text(stringResource(R.string.label_to)) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))

        FilledTonalButton(
            onClick = onPickDepartureDate,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(
                form.departureDateMillis?.let { dateFormatter.format(Instant.ofEpochMilli(it)) }
                    ?: stringResource(R.string.btn_pick_date)
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_return_ticket),
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = form.returnTicket,
                onCheckedChange = { onAction(SearchAction.SetReturnTicket(it)) }
            )
        }

        AnimatedVisibility(visible = form.returnTicket) {
            Column {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onPickReturnDate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        form.returnDateMillis?.let { dateFormatter.format(Instant.ofEpochMilli(it)) }
                            ?: stringResource(R.string.btn_pick_return_date)
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            classes.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = form.selectedClass == index,
                    onClick = { onAction(SearchAction.SelectClass(index)) },
                    shape = SegmentedButtonDefaults.itemShape(index, classes.size)
                ) {
                    Text(label)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.label_direct_only),
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = form.directOnly,
                onCheckedChange = { onAction(SearchAction.SetDirectOnly(it)) }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
    }
}

@Preview(showBackground = true, name = "Светлая тема")
@Composable
fun SearchScreenPreviewLight() = SearchPreview(darkTheme = false)

@Preview(showBackground = true, name = "Тёмная тема")
@Composable
fun SearchScreenPreviewDark() = SearchPreview(darkTheme = true)

@Composable
private fun SearchPreview(darkTheme: Boolean) {
    SkyWayTheme(darkTheme = darkTheme, dynamicColor = false) {
        SkyWayApp(TicketsRepository) { onTicketClick ->
            SearchScreen(SearchUiState(), onAction = {}, onTicketClick = onTicketClick)
        }
    }
}
