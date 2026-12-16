package com.university.skyway

import androidx.room.withTransaction
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Purchase(val id: String, val option: TicketOption, val passengerName: String?)

data class PurchaseHistory(val sessionToken: String, val purchases: List<Purchase>)

enum class PurchaseError { SIGN_IN_REQUIRED, INVALID_REQUEST, UNAVAILABLE }

class PurchaseException(val reason: PurchaseError) : IOException(reason.name)

interface IPurchasesRepository {
    val history: StateFlow<PurchaseHistory?>
    suspend fun pay(id: String, option: TicketOption, passengerName: String): Purchase
    suspend fun loadPurchases(token: String)
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class PurchasesRepository(
    private val api: PurchasesApi,
    private val authRepository: IAuthRepository,
    private val database: SkyWayDatabase,
    scope: CoroutineScope
) : IPurchasesRepository {
    private val purchaseDao = database.purchaseDao()
    private val requestMutex = Mutex()
    override val history = authRepository.session.flatMapLatest { session ->
        if (session == null) {
            flowOf(null)
        } else {
            purchaseDao.observePurchases(session.profile.email).map { cached ->
                cached?.let {
                    PurchaseHistory(
                        session.token,
                        it.purchases.sortedByDescending { row -> row.purchase.position }
                            .map(PurchaseWithFlights::toPurchase)
                    )
                }
            }
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    override suspend fun pay(id: String, option: TicketOption, passengerName: String): Purchase {
        val session = authRepository.session.value
            ?: throw PurchaseException(PurchaseError.SIGN_IN_REQUIRED)
        val token = session.token

        return requestMutex.withLock {
            if (authRepository.session.value?.token != token) {
                throw PurchaseException(PurchaseError.SIGN_IN_REQUIRED)
            }
            val request = PurchaseRequestDto(
                id = id,
                ticketId = option.outbound.id,
                returnTicketId = option.inbound?.id,
                expectedTotal = option.totalPrice,
                passengerName = passengerName
            )
            val purchase = try {
                api.pay(request, token).toPurchase()
            } catch (error: PurchaseException) {
                if (error.reason == PurchaseError.SIGN_IN_REQUIRED) authRepository.expireSession(token)
                throw error
            }

            if (purchase.id != id || purchase.option.selection != option.selection ||
                purchase.option.totalPrice != request.expectedTotal || purchase.passengerName != passengerName
            ) {
                throw IOException("Unexpected purchase response")
            }
            saveConfirmedPurchase(session.profile.email, purchase)
            purchase
        }
    }

    override suspend fun loadPurchases(token: String) {
        requestMutex.withLock {
            val session = authRepository.session.value
            if (session?.token != token) return@withLock

            val purchases = try {
                api.loadPurchases(token).map { it.toPurchase() }
            } catch (error: PurchaseException) {
                if (error.reason == PurchaseError.SIGN_IN_REQUIRED) authRepository.expireSession(token)
                throw error
            }
            if (authRepository.session.value?.token == token) {
                val email = session.profile.email
                database.withTransaction {
                    purchaseDao.clearPurchases(email)
                    purchaseDao.savePurchases(purchases.mapIndexed { index, purchase ->
                        purchase.toEntity(email, (purchases.size - index).toLong())
                    })
                    purchaseDao.saveFlights(purchases.flatMap { it.toFlightEntities(email) })
                    database.cacheSnapshotDao().save(CacheSnapshotEntity(email))
                }
            }
        }
    }

    private suspend fun saveConfirmedPurchase(email: String, purchase: Purchase) {
        database.withTransaction {
            if (purchaseDao.containsPurchase(purchase.keyFor(email))) return@withTransaction

            val position = purchaseDao.latestPosition(email) + 1
            purchaseDao.savePurchases(listOf(purchase.toEntity(email, position)))
            purchaseDao.saveFlights(purchase.toFlightEntities(email))
            database.cacheSnapshotDao().save(CacheSnapshotEntity(email))
        }
    }

    private fun PurchaseDto.toPurchase(): Purchase =
        Purchase(id, TicketOption(outbound.toTicket(), inbound?.toTicket()), passengerName)

    private fun Purchase.keyFor(email: String): String = "$email:$id"

    private fun Purchase.toEntity(email: String, position: Long) =
        PurchaseEntity(keyFor(email), id, email, position, passengerName)

    private fun Purchase.toFlightEntities(email: String): List<PurchasedFlightEntity> {
        val key = keyFor(email)
        val outbound = option.outbound
        val inbound = option.inbound
        return buildList {
            add(PurchasedFlightEntity(key, false, outbound.id, outbound.toFlightColumns()))
            if (inbound != null) {
                add(PurchasedFlightEntity(key, true, inbound.id, inbound.toFlightColumns()))
            }
        }
    }
}
