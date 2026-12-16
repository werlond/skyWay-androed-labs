package com.university.skyway

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "purchases", indices = [Index("accountEmail")])
internal data class PurchaseEntity(
    @PrimaryKey val purchaseKey: String,
    val purchaseId: String,
    val accountEmail: String,
    val position: Long,
    val passengerName: String?
)

@Entity(
    tableName = "purchased_flights",
    primaryKeys = ["purchaseKey", "isReturn"],
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["purchaseKey"],
            childColumns = ["purchaseKey"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
internal data class PurchasedFlightEntity(
    val purchaseKey: String,
    val isReturn: Boolean,
    val ticketId: Int,
    @Embedded val flight: FlightColumns
)

internal data class PurchaseWithFlights(
    @Embedded val purchase: PurchaseEntity,
    @Relation(parentColumn = "purchaseKey", entityColumn = "purchaseKey")
    val flights: List<PurchasedFlightEntity>
) {
    fun toPurchase(): Purchase {
        val outbound = flights.first { !it.isReturn }
        val inbound = flights.firstOrNull { it.isReturn }
        return Purchase(
            id = purchase.purchaseId,
            passengerName = purchase.passengerName,
            option = TicketOption(
                outbound = outbound.flight.toTicket(outbound.ticketId),
                inbound = inbound?.flight?.toTicket(inbound.ticketId)
            )
        )
    }
}

internal data class CachedPurchases(
    @Embedded val snapshot: CacheSnapshotEntity,
    @Relation(entity = PurchaseEntity::class, parentColumn = "cacheKey", entityColumn = "accountEmail")
    val purchases: List<PurchaseWithFlights>
)

@Dao
internal interface PurchaseDao {
    @Transaction
    @Query("SELECT * FROM cache_snapshots WHERE cacheKey = :email")
    fun observePurchases(email: String): Flow<CachedPurchases?>

    @Query("SELECT EXISTS(SELECT 1 FROM purchases WHERE purchaseKey = :key)")
    suspend fun containsPurchase(key: String): Boolean

    @Query("SELECT COALESCE(MAX(position), 0) FROM purchases WHERE accountEmail = :email")
    suspend fun latestPosition(email: String): Long

    @Query("DELETE FROM purchases WHERE accountEmail = :email")
    suspend fun clearPurchases(email: String)

    @Upsert
    suspend fun savePurchases(purchases: List<PurchaseEntity>)

    @Upsert
    suspend fun saveFlights(flights: List<PurchasedFlightEntity>)
}
