package com.university.skyway

import androidx.lifecycle.ViewModel

class TicketDetailViewModel(
    repository: ITicketRepository,
    ticketId: Int,
    returnTicketId: Int? = null
) : ViewModel() {
    val option: TicketOption?

    init {
        val outbound = repository.findById(ticketId)
        val inbound = returnTicketId?.let { repository.findById(it) }
        option = if (outbound == null || (returnTicketId != null && inbound == null)) {
            null
        } else {
            TicketOption(outbound, inbound)
        }
    }
}
