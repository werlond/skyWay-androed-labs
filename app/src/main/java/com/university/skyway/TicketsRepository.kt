package com.university.skyway

import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ITicketRepository {
    val catalog: StateFlow<List<Ticket>?>
    suspend fun refreshCatalog()
    fun searchByRoute(search: TicketSearch): List<TicketOption>
    fun searchByText(query: String): List<Ticket>
}

internal class TicketsRepository(
    private val api: TicketsApi,
    private val database: SkyWayDatabase,
    scope: CoroutineScope
) : ITicketRepository {
    private val ticketDao = database.ticketDao()
    private val catalogMutex = Mutex()

    override val catalog = ticketDao.observeCatalog(CATALOG_CACHE_KEY)
        .map { cached ->
            cached?.tickets?.sortedBy { it.position }?.map { it.flight.toTicket(it.id) }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override suspend fun refreshCatalog() {
        catalogMutex.withLock {
            val loadedTickets = api.fetchTickets().map{ticketDto -> ticketDto.toTicket()}
            require(loadedTickets.distinctBy { it.id }.size == loadedTickets.size) {
                "Ticket catalog contains duplicate IDs"
            }
            if (loadedTickets == catalog.value) return

            val rows = loadedTickets.mapIndexed { position, ticket ->
                TicketEntity(ticket.id, position, ticket.toFlightColumns())
            }
            database.withTransaction {
                ticketDao.clearCatalog()
                ticketDao.saveTickets(rows)
                database.cacheSnapshotDao().save(CacheSnapshotEntity(CATALOG_CACHE_KEY))
            }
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
