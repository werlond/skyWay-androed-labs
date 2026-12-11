package com.university.skyway

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface MyTicketsUiState {
    data object SignInRequired : MyTicketsUiState
    data object Loading : MyTicketsUiState
    data object Failed : MyTicketsUiState
    data class Loaded(
        val purchases: List<Purchase>,
        val refreshFailed: Boolean = false
    ) : MyTicketsUiState {
        val purchasedTickets = purchases.map { it.option.selection }.toSet()
    }
}

class MyTicketsViewModel(
    authRepository: IAuthRepository,
    purchasesRepository: IPurchasesRepository
) : ViewModel() {
    private val refreshes = MutableStateFlow(0)
    private val failedToken = MutableStateFlow<String?>(null)

    val uiState = combine(authRepository.session, purchasesRepository.history, failedToken) { session, history, failure ->
        when {
            session == null -> MyTicketsUiState.SignInRequired
            history?.sessionToken == session.token -> MyTicketsUiState.Loaded(
                purchases = history.purchases,
                refreshFailed = failure == session.token
            )
            failure == session.token -> MyTicketsUiState.Failed
            else -> MyTicketsUiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MyTicketsUiState.Loading)

    init {
        viewModelScope.launch {
            combine(authRepository.session, refreshes) { session, _ -> session }.collectLatest { session ->
                failedToken.value = null
                if (session == null) return@collectLatest

                try {
                    purchasesRepository.loadPurchases(session.token)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    failedToken.value = session.token
                }
            }
        }
    }

    fun refresh() {
        refreshes.update { it + 1 }
    }
}
