package com.university.skyway

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ITicketRepository {
    val catalog: StateFlow<List<Ticket>?>
    suspend fun loadCatalog(forceRefresh: Boolean = false)
    fun searchByRoute(search: TicketSearch): List<TicketOption>
    fun searchByText(query: String): List<Ticket>
}

object TicketsRepository : ITicketRepository {
    private val api by lazy {
        TicketsApi(MockoonNetwork.client, MockoonNetwork.BASE_URL)
    }
    private val catalogMutex = Mutex()

    private val mutableCatalog = MutableStateFlow<List<Ticket>?>(null)
    override val catalog = mutableCatalog.asStateFlow()

    override suspend fun loadCatalog(forceRefresh: Boolean) {
        catalogMutex.withLock {
            if (catalog.value != null && !forceRefresh) return

            val loadedTickets = api.fetchTickets().map(TicketDto::toTicket)
            require(loadedTickets.distinctBy { it.id }.size == loadedTickets.size) {
                "Ticket catalog contains duplicate IDs"
            }
            mutableCatalog.value = loadedTickets
        }
    }

    override fun searchByRoute(search: TicketSearch): List<TicketOption> {
        val searchFrom = search.from.trim()
        val searchTo = search.to.trim()
        val available = catalog.value.orEmpty().filter { ticket ->
            ticket.cabinClass == search.cabinClass && (!search.directOnly || ticket.isDirect)
        }
        val fromToSearches = available.filter { ticket ->
            matchesCity(searchFrom, ticket.from, ticket.fromEnglish) &&
                matchesCity(searchTo, ticket.to, ticket.toEnglish) &&
                (search.departureDate == null || ticket.departureDate == search.departureDate)
        }
        if (!search.roundTrip) return fromToSearches.map { TicketOption(it) }

        val options = mutableListOf<TicketOption>()
        for (outbound in fromToSearches) {
            for (inbound in available) {
                if (inbound.from == outbound.to && inbound.to == outbound.from &&
                    inbound.departureDate >= outbound.departureDate &&
                    (search.returnDate == null || inbound.departureDate == search.returnDate)
                ) {
                    options.add(TicketOption(outbound, inbound))
                }
            }
        }
        return options
    }

    override fun searchByText(query: String): List<Ticket> = catalog.value.orEmpty().filter { ticket ->
        query.isBlank() ||
            matchesCity(query, ticket.from, ticket.fromEnglish) ||
            matchesCity(query, ticket.to, ticket.toEnglish) ||
            ticket.airline.contains(query, ignoreCase = true)
    }
}

private fun matchesCity(query: String, russianName: String, englishName: String?): Boolean {
    return russianName.contains(query, ignoreCase = true) ||
        englishName?.contains(query, ignoreCase = true) == true
}

internal fun List<Ticket>.findOption(ticketId: Int, returnTicketId: Int?): TicketOption? {
    val outbound = find { it.id == ticketId } ?: return null
    val inbound = returnTicketId?.let { id -> find { it.id == id } ?: return null }
    return TicketOption(outbound, inbound)
}
