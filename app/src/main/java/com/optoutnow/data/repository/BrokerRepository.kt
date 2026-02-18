package com.optoutnow.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.optoutnow.data.model.Broker
import com.optoutnow.data.model.Campaign
import com.optoutnow.data.model.DashboardSummary
import com.optoutnow.data.model.OptOutRecord
import com.optoutnow.data.model.OptOutStatus
import com.optoutnow.data.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrokerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val gson: Gson
) {

    // ─── Load brokers from bundled JSON ──────────────────────────────────────

    fun loadBrokers(): List<Broker> {
        val json = context.assets.open("brokers.json").bufferedReader().use { it.readText() }
        val type = object : TypeToken<List<Broker>>() {}.type
        return gson.fromJson(json, type)
    }

    // ─── Seed database if empty ───────────────────────────────────────────────

    suspend fun seedIfNeeded() {
        val count = db.optOutDao().getTotal()
        if (count == 0) {
            val brokers = loadBrokers()
            val records = brokers.map { broker ->
                OptOutRecord(
                    brokerId = broker.id,
                    brokerName = broker.name,
                    status = OptOutStatus.PENDING,
                    method = when (broker.tier) {
                        "url_and_email", "url_only" -> "url"
                        "email_only" -> "email"
                        else -> "manual"
                    }
                )
            }
            db.optOutDao().insertAll(records)
        }
    }

    // ─── Dashboard summary ────────────────────────────────────────────────────

    suspend fun getDashboardSummary(): DashboardSummary {
        val campaign = db.campaignDao().getLatest()
        return DashboardSummary(
            total = db.optOutDao().getTotal(),
            completed = db.optOutDao().getCompleted(),
            failed = db.optOutDao().getFailed(),
            pending = db.optOutDao().getPending(),
            lastRunAt = campaign?.createdAt
        )
    }

    // ─── Flows for UI ─────────────────────────────────────────────────────────

    fun getAllRecords(): Flow<List<OptOutRecord>> = db.optOutDao().getAllRecords()

    fun getRecordsByStatus(status: OptOutStatus): Flow<List<OptOutRecord>> =
        db.optOutDao().getByStatus(status)

    // ─── Campaign management ──────────────────────────────────────────────────

    suspend fun createCampaign(totalBrokers: Int): Campaign {
        val campaign = Campaign(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            totalBrokers = totalBrokers
        )
        db.campaignDao().insert(campaign)
        return campaign
    }

    suspend fun updateRecord(record: OptOutRecord) {
        db.optOutDao().update(record)
    }

    suspend fun resetForRefresh() {
        db.optOutDao().resetAllForRefresh()
    }
}
