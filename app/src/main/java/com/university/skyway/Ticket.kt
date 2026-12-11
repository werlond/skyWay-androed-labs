package com.university.skyway

import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class CabinClass { ECONOMY, COMFORT, BUSINESS }

data class TicketSearch(
    val from: String,
    val to: String,
    val departureDate: LocalDate?,
    val cabinClass: CabinClass,
    val directOnly: Boolean,
    val roundTrip: Boolean,
    val returnDate: LocalDate?
)

data class TicketOption(val outbound: Ticket, val inbound: Ticket? = null) {
    val totalPrice: Int get() = outbound.price + (inbound?.price ?: 0)
    val selection: TicketSelection get() = TicketSelection(outbound.id, inbound?.id)
}

data class TicketSelection(val outboundId: Int, val inboundId: Int?)

private val ticketDateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

data class Ticket(
    val id: Int,
    val from: String,
    val to: String,
    val date: String,
    val price: Int,
    val airline: String,
    val cabinClass: CabinClass,
    val isDirect: Boolean,
    val fromEnglish: String? = null,
    val toEnglish: String? = null
) {
    val departureDate: LocalDate = LocalDate.parse(date, ticketDateFormat)
}
