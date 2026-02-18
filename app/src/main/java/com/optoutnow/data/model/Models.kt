package com.optoutnow.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// ─── Broker (from assets/brokers.json) ───────────────────────────────────────

data class Broker(
    val id: String,
    val name: String,
    val website: String,
    val optOutUrl: String,
    val email: String,
    val type: String,
    val tier: String,       // url_and_email | url_only | email_only | manual
    val description: String
)

// ─── User Profile ─────────────────────────────────────────────────────────────

data class UserProfile(
    val fullName: String,
    val phoneNumber: String
)

// ─── Opt-Out Record (Room entity) ─────────────────────────────────────────────

enum class OptOutStatus { PENDING, SUBMITTED, COMPLETED, FAILED, MANUAL_REQUIRED }

@Entity(tableName = "opt_out_records")
data class OptOutRecord(
    @PrimaryKey val brokerId: String,
    val brokerName: String,
    val status: OptOutStatus = OptOutStatus.PENDING,
    val submittedAt: Long? = null,
    val lastCheckedAt: Long? = null,
    val method: String = "",   // "url", "email", "manual"
    val errorMessage: String? = null
)

// ─── Campaign (groups a batch of opt-outs for one user submission) ────────────

@Entity(tableName = "campaigns")
data class Campaign(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val totalBrokers: Int,
    val completedBrokers: Int = 0,
    val failedBrokers: Int = 0
)

// ─── Summary for Dashboard UI ─────────────────────────────────────────────────

data class DashboardSummary(
    val total: Int,
    val completed: Int,
    val pending: Int,
    val failed: Int,
    val lastRunAt: Long?
) {
    val progressFraction: Float
        get() = if (total == 0) 0f else completed.toFloat() / total.toFloat()
}
