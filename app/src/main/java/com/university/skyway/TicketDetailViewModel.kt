package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class TicketDetailViewModel(
    repository: ITicketRepository,
    ticketId: Int,
    returnTicketId: Int? = null
) : ViewModel() {
    val option = repository.catalog
        .map { it?.findOption(ticketId, returnTicketId) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            repository.catalog.value?.findOption(ticketId, returnTicketId)
        )
}
