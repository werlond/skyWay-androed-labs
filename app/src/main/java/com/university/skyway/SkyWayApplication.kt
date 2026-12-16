package com.university.skyway

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class SkyWayApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database by lazy {
        Room.databaseBuilder(applicationContext, SkyWayDatabase::class.java, "skyway.db")
            .addMigrations(SkyWayDatabase.MIGRATION_1_2)
            .build()
    }

    internal val ticketsRepository by lazy {
        TicketsRepository(
            api = TicketsApi(MockoonNetwork.client, MockoonNetwork.BASE_URL),
            database = database,
            scope = applicationScope
        )
    }

    internal val purchasesRepository by lazy {
        PurchasesRepository(
            api = PurchasesApi(MockoonNetwork.client, MockoonNetwork.BASE_URL),
            authRepository = AuthRepository,
            database = database,
            scope = applicationScope
        )
    }
}
