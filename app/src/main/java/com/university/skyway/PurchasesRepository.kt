package com.university.skyway

import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Purchase(val id: String, val option: TicketOption)

data class PurchaseHistory(val sessionToken: String, val purchases: List<Purchase>)

enum class PurchaseError { SIGN_IN_REQUIRED, INVALID_REQUEST, UNAVAILABLE }

class PurchaseException(val reason: PurchaseError) : IOException(reason.name)

interface IPurchasesRepository {
    val history: StateFlow<PurchaseHistory?>
    suspend fun pay(id: String, option: TicketOption): Purchase
    suspend fun loadPurchases(token: String)
}

object PurchasesRepository : IPurchasesRepository {
    private val api by lazy { PurchasesApi(MockoonNetwork.client, MockoonNetwork.BASE_URL) }
    private val requestMutex = Mutex()
    private val mutableHistory = MutableStateFlow<PurchaseHistory?>(null)
    override val history = mutableHistory.asStateFlow()

    override suspend fun pay(id: String, option: TicketOption): Purchase {
        val token = AuthRepository.session.value?.token
            ?: throw PurchaseException(PurchaseError.SIGN_IN_REQUIRED)

        return requestMutex.withLock {
            if (AuthRepository.session.value?.token != token) {
                throw PurchaseException(PurchaseError.SIGN_IN_REQUIRED)
            }
            val request = PurchaseRequestDto(id, option.outbound.id, option.inbound?.id, option.totalPrice)
            val purchase = try {
                api.pay(request, token).toPurchase()
            } catch (error: PurchaseException) {
                if (error.reason == PurchaseError.SIGN_IN_REQUIRED) AuthRepository.expireSession(token)
                throw error
            }

            if (purchase.id != id || purchase.option.selection != option.selection ||
                purchase.option.totalPrice != request.expectedTotal
            ) {
                throw IOException("Unexpected purchase response")
            }
            if (AuthRepository.session.value?.token == token) {
                val existing = history.value?.takeIf { it.sessionToken == token }?.purchases.orEmpty()
                if (existing.none { it.id == purchase.id }) {
                    mutableHistory.value = PurchaseHistory(token, listOf(purchase) + existing)
                }
            }
            purchase
        }
    }

    override suspend fun loadPurchases(token: String) {
        requestMutex.withLock {
            if (AuthRepository.session.value?.token != token) return@withLock

            val purchases = try {
                api.loadPurchases(token).map { it.toPurchase() }
            } catch (error: PurchaseException) {
                if (error.reason == PurchaseError.SIGN_IN_REQUIRED) AuthRepository.expireSession(token)
                throw error
            }
            if (AuthRepository.session.value?.token == token) {
                mutableHistory.value = PurchaseHistory(token, purchases)
            }
        }
    }

    private fun PurchaseDto.toPurchase(): Purchase =
        Purchase(id, TicketOption(outbound.toTicket(), inbound?.toTicket()))
}
