package com.university.skyway

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
    data object InvalidDates : SearchResult
    data class Completed(val options: List<TicketOption>) : SearchResult
}

data class SearchUiState(
    val form: SearchForm = SearchForm(),
    val result: SearchResult = SearchResult.Idle
)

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

class SearchViewModel(
    private val repository: ITicketRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(
        buildUiState(savedState["form"] ?: SearchForm())
    )
    val uiState: StateFlow<SearchUiState> = mutableUiState.asStateFlow()

    fun onAction(action: SearchAction) {
        val form = uiState.value.form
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
        mutableUiState.value = buildUiState(updatedForm)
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
