package com.optoutnow.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.optoutnow.data.model.OptOutRecord
import com.optoutnow.data.model.OptOutStatus
import com.optoutnow.data.repository.BrokerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

enum class BrokerFilter { ALL, COMPLETED, PENDING, FAILED }

@HiltViewModel
class BrokersViewModel @Inject constructor(
    private val brokerRepository: BrokerRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(BrokerFilter.ALL)
    val filter: StateFlow<BrokerFilter> = _filter

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search

    val records: StateFlow<List<OptOutRecord>> = combine(
        brokerRepository.getAllRecords(),
        _filter,
        _search
    ) { records, filter, search ->
        records
            .filter { record ->
                when (filter) {
                    BrokerFilter.ALL -> true
                    BrokerFilter.COMPLETED -> record.status == OptOutStatus.COMPLETED
                    BrokerFilter.PENDING -> record.status == OptOutStatus.PENDING || record.status == OptOutStatus.SUBMITTED
                    BrokerFilter.FAILED -> record.status == OptOutStatus.FAILED || record.status == OptOutStatus.MANUAL_REQUIRED
                }
            }
            .filter { record ->
                search.isBlank() || record.brokerName.contains(search, ignoreCase = true)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(filter: BrokerFilter) { _filter.value = filter }
    fun setSearch(query: String) { _search.value = query }
}
