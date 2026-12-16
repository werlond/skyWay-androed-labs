package com.university.skyway

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TicketOptionCard(
    option: TicketOption,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isPurchased: Boolean = false,
    passengerName: String? = null
) {
    val shape = MaterialTheme.shapes.large
    val colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val content: @Composable ColumnScope.() -> Unit = {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
            if (maxWidth >= 284.dp * LocalDensity.current.fontScale) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TicketRoute(option, Modifier.weight(1f))
                    Spacer(Modifier.width(16.dp))
                    TicketPrice(option, isPurchased)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TicketRoute(option)
                    TicketPrice(option, isPurchased)
                }
            }
        }
        if (!passengerName.isNullOrBlank()) {
            HorizontalDivider()
            Text(
                text = stringResource(R.string.ticket_passenger, passengerName),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
    if (onClick == null) {
        OutlinedCard(modifier = modifier, shape = shape, colors = colors, content = content)
    } else {
        OutlinedCard(onClick = onClick, modifier = modifier, shape = shape, colors = colors, content = content)
    }
}

@Composable
private fun TicketRoute(option: TicketOption, modifier: Modifier = Modifier) {
    Column(modifier) {
        val inbound = option.inbound
        if (inbound == null) {
            TicketLPart(option.outbound)
        } else {
            TicketLPart(option.outbound, stringResource(R.string.leg_outbound))
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            TicketLPart(inbound, stringResource(R.string.leg_inbound))
        }
    }
}

@Composable
private fun TicketLPart(ticket: Ticket, legLabel: String? = null) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Flight,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (legLabel == null) ticket.airline else "$legLabel · ${ticket.airline}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = ticketRouteLabel(ticket),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "${ticket.departureDate.format(dateFormat)} · ${stringResource(cabinClassLabel(ticket.cabinClass))}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun ticketRouteLabel(ticket: Ticket): String {
    val englishNames = LocalResources.current.getBoolean(R.bool.ticket_names_in_english)
    val from = if (englishNames) ticket.fromEnglish ?: ticket.from else ticket.from
    val to = if (englishNames) ticket.toEnglish ?: ticket.to else ticket.to
    return stringResource(R.string.ticket_route_label, from, to)
}

@Composable
private fun TicketPrice(option: TicketOption, isPurchased: Boolean) {
    Column {
        if (isPurchased) {
            PurchasedTicketLabel()
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = stringResource(R.string.fare_amount, option.totalPrice),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        if (option.inbound != null) {
            Text(
                text = stringResource(R.string.round_trip_total),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun PurchasedTicketLabel() {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(stringResource(R.string.ticket_purchased), style = MaterialTheme.typography.labelMedium)
        }
    }
}
