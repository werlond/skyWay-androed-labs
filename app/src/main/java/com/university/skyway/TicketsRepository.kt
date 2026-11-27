package com.university.skyway

interface ITicketRepository {
    fun searchByRoute(search: TicketSearch): List<TicketOption>
    fun findById(id: Int): Ticket?
    fun searchByText(query: String): List<Ticket>
}

object TicketsRepository : ITicketRepository {
    private val tickets = listOf(
        Ticket(1, "Москва", "Санкт-Петербург", "12.12.2026", 4500, "Аэрофлот", CabinClass.ECONOMY, isDirect = true),
        Ticket(2, "Москва", "Казань", "15.12.2026", 3800, "S7", CabinClass.COMFORT, isDirect = true),
        Ticket(3, "Санкт-Петербург", "Сочи", "18.12.2026", 6200, "Победа", CabinClass.ECONOMY, isDirect = false),
        Ticket(4, "Екатеринбург", "Москва", "20.12.2026", 5100, "Уральские авиалинии", CabinClass.BUSINESS, isDirect = false),
        Ticket(5, "Новосибирск", "Москва", "22.12.2026", 7300, "S7", CabinClass.ECONOMY, isDirect = true),
        Ticket(6, "Казань", "Сочи", "25.12.2026", 4900, "Аэрофлот", CabinClass.ECONOMY, isDirect = false),
        Ticket(7, "Москва", "Калининград", "28.12.2026", 5600, "Россия", CabinClass.COMFORT, isDirect = false),
        Ticket(8, "Москва", "Сочи", "30.12.2026", 5400, "Победа", CabinClass.BUSINESS, isDirect = true),
        Ticket(9, "Москва", "Сочи", "01.12.2026", 6100, "Аэрофлот", CabinClass.ECONOMY, isDirect = true),
        Ticket(10, "Москва", "Казань", "03.12.2026", 3500, "Победа", CabinClass.ECONOMY, isDirect = false),
        Ticket(11, "Санкт-Петербург", "Москва", "05.12.2026", 4200, "S7", CabinClass.ECONOMY, isDirect = true),
        Ticket(12, "Москва", "Екатеринбург", "07.12.2026", 5800, "Уральские авиалинии", CabinClass.BUSINESS, isDirect = true),
        Ticket(13, "Пенза", "Москва", "15.12.2026", 5200, "Аэрофлот", CabinClass.ECONOMY, isDirect = true),
        Ticket(14, "Москва", "Пенза", "18.12.2026", 4800, "S7", CabinClass.ECONOMY, isDirect = true),
        Ticket(15, "Пенза", "Санкт-Петербург", "20.12.2026", 6100, "Россия", CabinClass.COMFORT, isDirect = true),
        Ticket(16, "Санкт-Петербург", "Пенза", "25.12.2026", 5900, "Аэрофлот", CabinClass.COMFORT, isDirect = false),
        Ticket(17, "Пенза", "Сочи", "28.12.2026", 5600, "Азимут", CabinClass.ECONOMY, isDirect = false),
        Ticket(18, "Сочи", "Пенза", "02.12.2026", 5300, "Азимут", CabinClass.ECONOMY, isDirect = true)
    )

    override fun searchByRoute(search: TicketSearch): List<TicketOption> {
        val origin = search.from.trim()
        val destination = search.to.trim()
        val available = tickets.filter { ticket ->
            ticket.cabinClass == search.cabinClass && (!search.directOnly || ticket.isDirect)
        }
        val outboundFlights = available.filter { ticket ->
            ticket.from.contains(origin, ignoreCase = true) &&
                ticket.to.contains(destination, ignoreCase = true) &&
                (search.departureDate == null || ticket.departureDate == search.departureDate)
        }
        if (!search.roundTrip) return outboundFlights.map { TicketOption(it) }

        val options = mutableListOf<TicketOption>()
        for (outbound in outboundFlights) {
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

    override fun findById(id: Int): Ticket? = tickets.find { it.id == id }

    override fun searchByText(query: String): List<Ticket> = tickets.filter { ticket ->
        query.isBlank() ||
            ticket.from.contains(query, ignoreCase = true) ||
            ticket.to.contains(query, ignoreCase = true) ||
            ticket.airline.contains(query, ignoreCase = true)
    }
}
