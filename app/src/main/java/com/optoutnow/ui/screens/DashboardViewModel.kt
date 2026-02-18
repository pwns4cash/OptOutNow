package com.optoutnow.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.optoutnow.data.model.DashboardSummary
import com.optoutnow.data.repository.BrokerRepository
import com.optoutnow.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val brokerRepository: BrokerRepository,
    userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _summary = MutableStateFlow<DashboardSummary?>(null)
    val summary: StateFlow<DashboardSummary?> = _summary

    val isDncRegistered = userPreferencesRepository.isDncRegistered
    val userProfile = userPreferencesRepository.userProfile

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _summary.value = brokerRepository.getDashboardSummary()
        }
    }
}
