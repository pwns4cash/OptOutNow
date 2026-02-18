package com.optoutnow.ui

import androidx.lifecycle.ViewModel
import com.optoutnow.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    val isOnboardingComplete = userPreferencesRepository.isOnboardingComplete
}
