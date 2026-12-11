package com.university.skyway

import kotlinx.serialization.Serializable

@Serializable
data class TicketDto(
    val id: Int,
    val from: String,
    val to: String,
    val date: String,
    val price: Int,
    val airline: String,
    val cabinClass: String,
    val isDirect: Boolean,
    val fromEnglish: String? = null,
    val toEnglish: String? = null
) {
    internal fun toTicket() = Ticket(
        id = id,
        from = from,
        to = to,
        date = date,
        price = price,
        airline = airline,
        cabinClass = CabinClass.valueOf(cabinClass),
        isDirect = isDirect,
        fromEnglish = fromEnglish?.takeIf { it.isNotBlank() },
        toEnglish = toEnglish?.takeIf { it.isNotBlank() }
    )
}
