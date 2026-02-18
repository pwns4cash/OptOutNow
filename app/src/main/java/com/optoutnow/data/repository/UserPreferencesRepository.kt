package com.optoutnow.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.optoutnow.data.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val FULL_NAME = stringPreferencesKey("full_name")
    private val PHONE_NUMBER = stringPreferencesKey("phone_number")
    private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
    private val DNC_REGISTERED = booleanPreferencesKey("dnc_registered")

    val userProfile: Flow<UserProfile?> = context.dataStore.data.map { prefs ->
        val name = prefs[FULL_NAME] ?: return@map null
        val phone = prefs[PHONE_NUMBER] ?: return@map null
        UserProfile(name, phone)
    }

    val isOnboardingComplete: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[ONBOARDING_COMPLETE] ?: false
    }

    val isDncRegistered: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DNC_REGISTERED] ?: false
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[FULL_NAME] = profile.fullName
            prefs[PHONE_NUMBER] = profile.phoneNumber
        }
    }

    suspend fun completeOnboarding() {
        context.dataStore.edit { prefs ->
            prefs[ONBOARDING_COMPLETE] = true
        }
    }

    suspend fun markDncRegistered() {
        context.dataStore.edit { prefs ->
            prefs[DNC_REGISTERED] = true
        }
    }
}
