package com.university.skyway

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TicketDetailScreen(option: TicketOption?, isPurchased: Boolean, onBuyClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (option == null) {
            Text(stringResource(R.string.ticket_not_found))
            return@Column
        }

        val locale = LocalConfiguration.current.locales[0]
        val dateFormat = remember(locale) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
        }
        val inbound = option.inbound

        TripSummary(option, isPurchased)
        Button(onClick = onBuyClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.ticket_buy))
        }
        FlightDetails(
            ticket = option.outbound,
            dateFormat = dateFormat,
            direction = if (inbound != null) stringResource(R.string.leg_outbound) else null
        )
        if (inbound != null) {
            FlightDetails(inbound, dateFormat, direction = stringResource(R.string.leg_inbound))
        }
    }
}

@Composable
private fun TripSummary(option: TicketOption, isPurchased: Boolean) {
    val outbound = option.outbound
    val roundTrip = option.inbound != null
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(if (roundTrip) R.string.round_trip else R.string.one_way),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge
                )
                if (isPurchased) PurchasedTicketLabel()
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = ticketRouteLabel(outbound),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.fare_amount, option.totalPrice),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            if (roundTrip) {
                Text(stringResource(R.string.round_trip_total), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun FlightDetails(ticket: Ticket, dateFormat: DateTimeFormatter, direction: String?) {
    val connectionLabel = if (ticket.isDirect) R.string.flight_direct else R.string.flight_connecting
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (direction != null) {
                Text(direction, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = ticketRouteLabel(ticket),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Text(
                text = ticket.departureDate.format(dateFormat),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.ticket_airline, ticket.airline),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${stringResource(cabinClassLabel(ticket.cabinClass))} · ${stringResource(connectionLabel)}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (direction != null) {
                Text(
                    text = stringResource(R.string.ticket_price, ticket.price),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = stringResource(R.string.ticket_number, ticket.id),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

internal fun cabinClassLabel(cabinClass: CabinClass): Int = when (cabinClass) {
    CabinClass.ECONOMY -> R.string.class_economy
    CabinClass.COMFORT -> R.string.class_comfort
    CabinClass.BUSINESS -> R.string.class_business
}
