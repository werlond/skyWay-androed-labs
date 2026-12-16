package com.university.skyway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun CheckoutScreen(
    option: TicketOption?,
    state: CheckoutState,
    passenger: PassengerForm,
    onPassengerNameChange: (FullName) -> Unit,
    isSignedIn: Boolean,
    connection: ServerConnection,
    onPay: () -> Unit,
    onLoginClick: () -> Unit,
    onMyTicketsClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (option == null) {
            Text(stringResource(R.string.ticket_not_found))
            return@Column
        }
        if (state is CheckoutState.Paid) {
            Text(
                text = stringResource(R.string.checkout_paid),
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
                style = MaterialTheme.typography.headlineSmall
            )
            TicketOptionCard(
                option = state.purchase.option,
                passengerName = state.purchase.passengerName,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = onMyTicketsClick, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.checkout_open_my_tickets))
            }
            return@Column
        }

        Text(
            text = stringResource(R.string.checkout_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
        TicketOptionCard(option, modifier = Modifier.fillMaxWidth())
        val paying = state == CheckoutState.Paying
        if (isSignedIn) {
            Text(stringResource(R.string.passenger_details), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.passenger_hint), style = MaterialTheme.typography.bodyMedium)
            FullNameFields(
                name = passenger.name,
                onNameChange = onPassengerNameChange,
                showErrors = passenger.nameInvalid,
                enabled = !paying
            )
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.checkout_demo_card)) },
            supportingContent = { Text(stringResource(R.string.checkout_no_charge)) },
            leadingContent = { Icon(Icons.Outlined.CreditCard, contentDescription = null) }
        )

        val reason = (state as? CheckoutState.Rejected)?.reason
        when {
            reason == PurchaseError.UNAVAILABLE -> RequestErrorMessage(R.string.checkout_ticket_unavailable)
            reason == PurchaseError.INVALID_REQUEST -> RequestErrorMessage(R.string.checkout_invalid_request)
            !isSignedIn && !paying -> {
                AuthConnectionNotice(connection)
                Button(
                    onClick = onLoginClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = connection == ServerConnection.AVAILABLE
                ) {
                    Text(stringResource(R.string.checkout_sign_in))
                }
            }
            else -> {
                if (state == CheckoutState.Failed) {
                    RequestErrorMessage(R.string.checkout_payment_failed)
                }
                Button(onClick = onPay, modifier = Modifier.fillMaxWidth(), enabled = !paying) {
                    Text(
                        if (paying) stringResource(R.string.checkout_paying)
                        else stringResource(R.string.checkout_pay, option.totalPrice)
                    )
                }
                if (paying) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
