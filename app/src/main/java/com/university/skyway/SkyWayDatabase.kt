package com.university.skyway

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase
import androidx.room.Upsert

internal const val CATALOG_CACHE_KEY = "ticket-catalog"

// A snapshot can be present even when the server returned an empty list.
@Entity(tableName = "cache_snapshots")
internal data class CacheSnapshotEntity(@PrimaryKey val cacheKey: String)

@Dao
internal interface CacheSnapshotDao {
    @Upsert
    suspend fun save(snapshot: CacheSnapshotEntity)
}

@Database(
    entities = [
        CacheSnapshotEntity::class,
        TicketEntity::class,
        PurchaseEntity::class,
        PurchasedFlightEntity::class
    ],
    version = 1,
    exportSchema = false
)
internal abstract class SkyWayDatabase : RoomDatabase() {
    abstract fun ticketDao(): TicketDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun cacheSnapshotDao(): CacheSnapshotDao
}
