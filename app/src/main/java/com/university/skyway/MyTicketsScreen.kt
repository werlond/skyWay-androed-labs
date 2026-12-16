package com.university.skyway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun MyTicketsScreen(
    state: MyTicketsUiState,
    connection: ServerConnection,
    onLoginClick: () -> Unit,
    onNetworkPermissionClick: () -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(stringResource(R.string.tab_my_tickets), style = MaterialTheme.typography.headlineSmall)
        }
        when (state) {
            MyTicketsUiState.SignInRequired -> item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.my_tickets_sign_in))
                    AuthConnectionNotice(connection, onNetworkPermissionClick)
                    Button(onClick = onLoginClick, enabled = connection == ServerConnection.AVAILABLE) {
                        Text(stringResource(R.string.login_action))
                    }
                }
            }
            MyTicketsUiState.Loading -> item { CircularProgressIndicator() }
            MyTicketsUiState.Failed -> item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RequestErrorMessage(R.string.my_tickets_load_failed)
                    Button(onClick = onRetry) { Text(stringResource(R.string.tickets_retry)) }
                }
            }
            is MyTicketsUiState.Loaded -> {
                if (state.refreshFailed) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RequestErrorMessage(R.string.my_tickets_refresh_failed)
                            Button(onClick = onRetry) { Text(stringResource(R.string.tickets_retry)) }
                        }
                    }
                }
                if (state.purchases.isEmpty()) {
                    item { Text(stringResource(R.string.my_tickets_empty)) }
                }
                items(state.purchases, key = { it.id }) { purchase ->
                    TicketOptionCard(
                        option = purchase.option,
                        passengerName = purchase.passengerName,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
