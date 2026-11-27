package com.university.skyway

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TicketOptionCard(option: TicketOption, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
            if (maxWidth >= 284.dp * LocalDensity.current.fontScale) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TicketRoute(option, Modifier.weight(1f))
                    Spacer(Modifier.width(16.dp))
                    TicketPrice(option)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TicketRoute(option)
                    TicketPrice(option)
                }
            }
        }
    }
}

@Composable
private fun TicketRoute(option: TicketOption, modifier: Modifier = Modifier) {
    Column(modifier) {
        val inbound = option.inbound
        if (inbound == null) {
            TicketLeg(option.outbound)
        } else {
            TicketLeg(option.outbound, stringResource(R.string.leg_outbound))
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            TicketLeg(inbound, stringResource(R.string.leg_inbound))
        }
    }
}

@Composable
private fun TicketLeg(ticket: Ticket, legLabel: String? = null) {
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
        text = "${ticket.from} → ${ticket.to}",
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
private fun TicketPrice(option: TicketOption) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.fare_amount, option.totalPrice),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (option.inbound != null) {
                Text(stringResource(R.string.round_trip_total), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
