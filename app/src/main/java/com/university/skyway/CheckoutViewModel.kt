package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PassengerForm(val name: FullName, val nameInvalid: Boolean = false)

sealed interface CheckoutState {
    data object Ready : CheckoutState
    data object Paying : CheckoutState
    data class Paid(val purchase: Purchase) : CheckoutState
    data class Rejected(val reason: PurchaseError) : CheckoutState
    data object Failed : CheckoutState
}

class CheckoutViewModel(
    ticketsRepository: ITicketRepository,
    ticketId: Int,
    returnTicketId: Int?,
    private val purchaseId: String,
    private val repository: IPurchasesRepository,
    authRepository: IAuthRepository
) : ViewModel() {
    private val editedPassenger = MutableStateFlow<PassengerForm?>(null)
    val passenger = combine(authRepository.session, editedPassenger) { session, edited ->
        edited ?: PassengerForm(session?.profile?.name ?: FullName("", "", ""))
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        PassengerForm(authRepository.session.value?.profile?.name ?: FullName("", "", ""))
    )

    val option = ticketsRepository.catalog
        .map { it?.findOption(ticketId, returnTicketId) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ticketsRepository.catalog.value?.findOption(ticketId, returnTicketId)
        )
    private val mutableUiState = MutableStateFlow<CheckoutState>(CheckoutState.Ready)
    val uiState = combine(mutableUiState, authRepository.session, repository.history) { state, session, history ->
        val confirmedPurchase = if (session != null && history?.sessionToken == session.token) {
            history.purchases.find { it.id == purchaseId }
        } else {
            null
        }
        if (confirmedPurchase != null) CheckoutState.Paid(confirmedPurchase) else state
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CheckoutState.Ready)

    fun changePassengerName(name: FullName) {
        if (mutableUiState.value == CheckoutState.Paying || uiState.value is CheckoutState.Paid) return
        editedPassenger.value = PassengerForm(name, passenger.value.nameInvalid)
    }

    fun pay() {
        val ticketOption = option.value ?: return
        if (uiState.value is CheckoutState.Paid) return
        when (val state = mutableUiState.value) {
            CheckoutState.Ready, CheckoutState.Failed -> Unit
            is CheckoutState.Rejected -> if (state.reason != PurchaseError.SIGN_IN_REQUIRED) return
            else -> return
        }

        val name = (editedPassenger.value ?: passenger.value).name.trimmed()
        if (!name.isValid()) {
            editedPassenger.value = PassengerForm(name, nameInvalid = true)
            return
        }

        editedPassenger.value = PassengerForm(name)
        mutableUiState.value = CheckoutState.Paying
        viewModelScope.launch {
            mutableUiState.value = try {
                CheckoutState.Paid(repository.pay(purchaseId, ticketOption, name.displayName))
            } catch (error: PurchaseException) {
                CheckoutState.Rejected(error.reason)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                CheckoutState.Failed
            }
        }
    }
}
