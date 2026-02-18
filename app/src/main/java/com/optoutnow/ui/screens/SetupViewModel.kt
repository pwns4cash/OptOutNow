package com.optoutnow.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.optoutnow.data.model.UserProfile
import com.optoutnow.data.repository.BrokerRepository
import com.optoutnow.data.repository.UserPreferencesRepository
import com.optoutnow.util.OptOutWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SetupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val brokerRepository: BrokerRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun submitSetup(fullName: String, phoneNumber: String, onComplete: () -> Unit) {
        if (fullName.isBlank() || phoneNumber.isBlank()) {
            _error.value = "Please fill in both fields."
            return
        }
        if (!isValidPhone(phoneNumber)) {
            _error.value = "Please enter a valid US phone number."
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            try {
                val profile = UserProfile(fullName.trim(), phoneNumber.trim())
                userPreferencesRepository.saveUserProfile(profile)
                brokerRepository.seedIfNeeded()
                userPreferencesRepository.completeOnboarding()

                // Schedule one-time immediate run + periodic 90-day refresh
                OptOutWorker.scheduleOneTime(context)
                OptOutWorker.schedulePeriodic(context)

                onComplete()
            } catch (e: Exception) {
                _error.value = "Something went wrong. Please try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() { _error.value = null }

    private fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.length == 10 || (digits.length == 11 && digits.startsWith("1"))
    }
}
