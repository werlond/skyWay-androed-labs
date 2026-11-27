package com.university.skyway

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun TicketDetailScreen(option: TicketOption?) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        if (option == null) {
            Text(stringResource(R.string.ticket_not_found))
            return@Column
        }
        if (option.inbound != null) {
            Text(stringResource(R.string.round_trip), style = MaterialTheme.typography.headlineSmall)
        }
        TicketLegDetails(option.outbound)
        option.inbound?.let { inbound ->
            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            TicketLegDetails(inbound)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.trip_price, option.totalPrice), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TicketLegDetails(ticket: Ticket) {
    Text(stringResource(R.string.ticket_number, ticket.id), style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(16.dp))
    TicketLegSummary(ticket)
    Text(stringResource(R.string.ticket_price, ticket.price), style = MaterialTheme.typography.titleMedium)
}

@Composable
fun TicketLegSummary(ticket: Ticket) {
    val connectionLabel = if (ticket.isDirect) R.string.flight_direct else R.string.flight_connecting
    Text("${ticket.from} → ${ticket.to}", style = MaterialTheme.typography.titleMedium)
    Text("${ticket.airline} · ${ticket.date}", style = MaterialTheme.typography.bodyMedium)
    Text("${stringResource(cabinClassLabel(ticket.cabinClass))} · ${stringResource(connectionLabel)}", style = MaterialTheme.typography.bodyMedium)
}

internal fun cabinClassLabel(cabinClass: CabinClass): Int = when (cabinClass) {
    CabinClass.ECONOMY -> R.string.class_economy
    CabinClass.COMFORT -> R.string.class_comfort
    CabinClass.BUSINESS -> R.string.class_business
}
