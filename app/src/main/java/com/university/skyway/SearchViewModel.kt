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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
    val isRefreshing: Boolean = false,
    val refreshFailed: Boolean = false
)

sealed interface SearchAction {
    data object RefreshCatalog : SearchAction
    data class ChangeFrom(val value: String) : SearchAction
    data class ChangeTo(val value: String) : SearchAction
    data object SwapCities : SearchAction
    data class SelectDepartureDate(val millis: Long?) : SearchAction
    data class SetReturnTicket(val enabled: Boolean) : SearchAction
    data class SelectReturnDate(val millis: Long?) : SearchAction
    data class SelectClass(val index: Int) : SearchAction
    data class SetDirectOnly(val enabled: Boolean) : SearchAction
}

class SearchViewModel(
    private val repository: ITicketRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(
        SearchUiState(
            form = savedState["form"] ?: SearchForm(),
            result = SearchResult.Loading
        )
    )
    val uiState: StateFlow<SearchUiState> = mutableUiState.asStateFlow()
    private var catalogLoad: Job? = null

    fun loadCatalogIfNeeded() {
        if (uiState.value.result == SearchResult.Loading) loadCatalog()
    }

    fun onAction(action: SearchAction) {
        val state = uiState.value
        val form = state.form
        val updatedForm = when (action) {
            SearchAction.RefreshCatalog -> {
                loadCatalog(forceRefresh = true)
                return
            }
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
        mutableUiState.value = when (state.result) {
            SearchResult.Loading, SearchResult.LoadFailed -> state.copy(form = updatedForm)
            else -> buildUiState(updatedForm).copy(
                isRefreshing = state.isRefreshing,
                refreshFailed = state.refreshFailed
            )
        }
    }

    private fun loadCatalog(forceRefresh: Boolean = false) {
        if (catalogLoad?.isActive == true) return
        val state = uiState.value
        val hasCatalog = repository.catalog.value != null
        mutableUiState.value = if (hasCatalog) {
            buildUiState(state.form).copy(isRefreshing = true)
        } else {
            state.copy(result = SearchResult.Loading)
        }
        catalogLoad = viewModelScope.launch {
            try {
                repository.loadCatalog(forceRefresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.getLogger(SearchViewModel::class.java.name).log(Level.WARNING, "Could not load ticket catalog", e)
                val latest = uiState.value
                mutableUiState.value = if (hasCatalog) {
                    latest.copy(isRefreshing = false, refreshFailed = true)
                } else {
                    latest.copy(result = SearchResult.LoadFailed)
                }
                return@launch
            }
            mutableUiState.value = buildUiState(uiState.value.form)
        }
    }

    private fun buildUiState(form: SearchForm): SearchUiState {
        if (form.hasEmptyRoute) return SearchUiState(form, SearchResult.Idle)

        val search = TicketSearch(
            from = form.from,
            to = form.to,
            departureDate = form.departureDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() },
            cabinClass = CabinClass.entries[form.selectedClass],
            directOnly = form.directOnly,
            roundTrip = form.returnTicket,
            returnDate = form.returnDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
        )
        val result = if (search.roundTrip && search.returnDate != null && search.departureDate != null &&
            search.returnDate < search.departureDate
        ) {
            SearchResult.InvalidDates
        } else {
            SearchResult.Completed(repository.searchByRoute(search))
        }
        return SearchUiState(form, result)
    }
}
