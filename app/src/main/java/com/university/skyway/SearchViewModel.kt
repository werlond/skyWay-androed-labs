package com.university.skyway

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.Serializable
import java.time.Instant
import java.time.ZoneOffset
import java.util.logging.Level
import java.util.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SearchForm(
    val from: String = "",
    val to: String = "",
    val departureDateMillis: Long? = null,
    val returnTicket: Boolean = false,
    val returnDateMillis: Long? = null,
    val selectedClass: Int = 0,
    val directOnly: Boolean = false
) : Serializable {
    val hasEmptyRoute: Boolean get() = from.isBlank() && to.isBlank()
}

sealed interface SearchResult {
    data object Idle : SearchResult
    data object Loading : SearchResult
    data object LoadFailed : SearchResult
    data object InvalidDates : SearchResult
    data class Completed(val options: List<TicketOption>) : SearchResult
}

data class SearchUiState(
    val form: SearchForm = SearchForm(),
    val result: SearchResult = SearchResult.Idle,
    val refreshFailed: Boolean = false,
    val serverConnection: ServerConnection = ServerConnection.CHECKING
)

enum class ServerConnection { CHECKING, AVAILABLE, UNAVAILABLE, PERMISSION_REQUIRED }

sealed interface SearchAction {
    data class ChangeFrom(val value: String) : SearchAction
    data class ChangeTo(val value: String) : SearchAction
    data object SwapCities : SearchAction
    data class SelectDepartureDate(val millis: Long?) : SearchAction
    data class SetReturnTicket(val enabled: Boolean) : SearchAction
    data class SelectReturnDate(val millis: Long?) : SearchAction
    data class SelectClass(val index: Int) : SearchAction
    data class SetDirectOnly(val enabled: Boolean) : SearchAction
}

private data class CatalogSyncState(
    val connection: ServerConnection = ServerConnection.CHECKING,
    val failed: Boolean = false
)

class SearchViewModel(
    private val repository: ITicketRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val formState = savedState.getStateFlow("form", SearchForm())
    private val syncState = MutableStateFlow(CatalogSyncState())
    private val syncMutex = Mutex()

    val uiState: StateFlow<SearchUiState> = combine(formState, repository.catalog, syncState) { filters, catalog, sync ->
        val result = when {
            catalog != null -> search(filters)
            sync.failed -> SearchResult.LoadFailed
            else -> SearchResult.Loading
        }
        SearchUiState(
            form = filters,
            result = result,
            refreshFailed = catalog != null && sync.failed,
            serverConnection = sync.connection
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        SearchUiState(form = formState.value, result = SearchResult.Loading)
    )

    suspend fun syncWhileActive() {
        while (true) {
            val connected = syncWithServer()
            delay(if (connected) 15_000L else 5_000L)
        }
    }

    fun onAction(action: SearchAction) {
        val form = formState.value
        val updatedForm = when (action) {
            is SearchAction.ChangeFrom -> form.copy(from = action.value)
            is SearchAction.ChangeTo -> form.copy(to = action.value)
            SearchAction.SwapCities -> form.copy(from = form.to, to = form.from)
            is SearchAction.SelectDepartureDate -> form.copy(departureDateMillis = action.millis)
            is SearchAction.SetReturnTicket -> form.copy(returnTicket = action.enabled)
            is SearchAction.SelectReturnDate -> form.copy(returnDateMillis = action.millis)
            is SearchAction.SelectClass -> form.copy(selectedClass = action.index)
            is SearchAction.SetDirectOnly -> form.copy(directOnly = action.enabled)
        }
        savedState["form"] = updatedForm
    }

    suspend fun syncWithServer(): Boolean = syncMutex.withLock {
        val result = try {
            repository.refreshCatalog()
            CatalogSyncState(ServerConnection.AVAILABLE)
        } catch (error: CancellationException) {
            throw error
        } catch (_: TicketServerUnavailable) {
            CatalogSyncState(ServerConnection.UNAVAILABLE, failed = true)
        } catch (error: Exception) {
            Logger.getLogger(SearchViewModel::class.java.name).log(Level.WARNING, "Could not load ticket catalog", error)
            CatalogSyncState(ServerConnection.AVAILABLE, failed = true)
        }
        syncState.value = result
        result.connection == ServerConnection.AVAILABLE
    }

    private fun search(form: SearchForm): SearchResult {
        if (form.hasEmptyRoute) return SearchResult.Idle

        val search = TicketSearch(
            from = form.from,
            to = form.to,
            departureDate = form.departureDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() },
            cabinClass = CabinClass.entries[form.selectedClass],
            directOnly = form.directOnly,
            roundTrip = form.returnTicket,
            returnDate = form.returnDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
        )
        return if (search.roundTrip && search.returnDate != null && search.departureDate != null &&
            search.returnDate < search.departureDate
        ) {
            SearchResult.InvalidDates
        } else {
            SearchResult.Completed(repository.searchByRoute(search))
        }
    }
}
