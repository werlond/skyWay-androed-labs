package com.university.skyway

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

internal data class FlightColumns(
    val fromCity: String,
    val toCity: String,
    val date: String,
    val price: Int,
    val airline: String,
    val cabinClass: String,
    val isDirect: Boolean,
    val fromEnglish: String?,
    val toEnglish: String?
) {
    fun toTicket(id: Int) = Ticket(
        id = id,
        from = fromCity,
        to = toCity,
        date = date,
        price = price,
        airline = airline,
        cabinClass = CabinClass.valueOf(cabinClass),
        isDirect = isDirect,
        fromEnglish = fromEnglish,
        toEnglish = toEnglish
    )
}

internal fun Ticket.toFlightColumns() = FlightColumns(
    fromCity = from,
    toCity = to,
    date = date,
    price = price,
    airline = airline,
    cabinClass = cabinClass.name,
    isDirect = isDirect,
    fromEnglish = fromEnglish,
    toEnglish = toEnglish
)

@Entity(tableName = "tickets")
internal data class TicketEntity(
    @PrimaryKey val id: Int,
    val position: Int,
    @Embedded val flight: FlightColumns,
    val cacheKey: String = CATALOG_CACHE_KEY
)

internal data class CachedCatalog(
    @Embedded val snapshot: CacheSnapshotEntity,
    @Relation(parentColumn = "cacheKey", entityColumn = "cacheKey")
    val tickets: List<TicketEntity>
)

@Dao
internal interface TicketDao {
    @Transaction
    @Query("SELECT * FROM cache_snapshots WHERE cacheKey = :key")
    fun observeCatalog(key: String): Flow<CachedCatalog?>

    @Upsert
    suspend fun saveTickets(tickets: List<TicketEntity>)

    @Query("DELETE FROM tickets")
    suspend fun clearCatalog()
}
