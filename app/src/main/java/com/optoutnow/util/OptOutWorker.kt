package com.optoutnow.util

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.google.firebase.functions.FirebaseFunctions
import com.optoutnow.data.model.OptOutStatus
import com.optoutnow.data.model.UserProfile
import com.optoutnow.data.repository.BrokerRepository
import com.optoutnow.data.repository.UserPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

@HiltWorker
class OptOutWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val brokerRepository: BrokerRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val profile = userPreferencesRepository.userProfile.first()
                ?: return Result.failure()

            // Seed DB if needed
            brokerRepository.seedIfNeeded()

            // Call Firebase Function to run opt-outs server-side
            val functions = FirebaseFunctions.getInstance()
            val data = hashMapOf(
                "fullName" to profile.fullName,
                "phoneNumber" to profile.phoneNumber
            )

            val result = functions
                .getHttpsCallable("processOptOuts")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val resultData = result.data as? Map<String, Any>
            val completed = (resultData?.get("completed") as? List<String>) ?: emptyList()
            val failed = (resultData?.get("failed") as? List<String>) ?: emptyList()

            // Update local DB records
            val now = System.currentTimeMillis()
            val allRecords = brokerRepository.getAllRecords().first()

            allRecords.forEach { record ->
                val updatedStatus = when (record.brokerId) {
                    in completed -> OptOutStatus.COMPLETED
                    in failed -> OptOutStatus.FAILED
                    else -> record.status
                }
                if (updatedStatus != record.status) {
                    brokerRepository.updateRecord(
                        record.copy(
                            status = updatedStatus,
                            submittedAt = if (updatedStatus == OptOutStatus.COMPLETED) now else record.submittedAt,
                            lastCheckedAt = now
                        )
                    )
                }
            }

            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "opt_out_periodic"

        fun scheduleOneTime(context: Context) {
            val request = OneTimeWorkRequestBuilder<OptOutWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    "${WORK_NAME}_onetime",
                    ExistingWorkPolicy.KEEP,
                    request
                )
        }

        fun schedulePeriodic(context: Context) {
            // Re-run every 90 days to catch re-added profiles
            val request = PeriodicWorkRequestBuilder<OptOutWorker>(90, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
    }
}
