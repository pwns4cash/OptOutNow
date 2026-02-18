package com.optoutnow.data.repository

import androidx.room.*
import com.optoutnow.data.model.Campaign
import com.optoutnow.data.model.OptOutRecord
import com.optoutnow.data.model.OptOutStatus
import kotlinx.coroutines.flow.Flow

// ─── Type Converters ──────────────────────────────────────────────────────────

class Converters {
    @TypeConverter
    fun fromStatus(status: OptOutStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): OptOutStatus = OptOutStatus.valueOf(value)
}

// ─── DAOs ─────────────────────────────────────────────────────────────────────

@Dao
interface OptOutDao {
    @Query("SELECT * FROM opt_out_records ORDER BY brokerName ASC")
    fun getAllRecords(): Flow<List<OptOutRecord>>

    @Query("SELECT * FROM opt_out_records WHERE status = :status")
    fun getByStatus(status: OptOutStatus): Flow<List<OptOutRecord>>

    @Query("SELECT COUNT(*) FROM opt_out_records")
    suspend fun getTotal(): Int

    @Query("SELECT COUNT(*) FROM opt_out_records WHERE status = 'COMPLETED'")
    suspend fun getCompleted(): Int

    @Query("SELECT COUNT(*) FROM opt_out_records WHERE status = 'FAILED' OR status = 'MANUAL_REQUIRED'")
    suspend fun getFailed(): Int

    @Query("SELECT COUNT(*) FROM opt_out_records WHERE status = 'PENDING' OR status = 'SUBMITTED'")
    suspend fun getPending(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<OptOutRecord>)

    @Update
    suspend fun update(record: OptOutRecord)

    @Query("UPDATE opt_out_records SET status = 'PENDING' WHERE status != 'MANUAL_REQUIRED'")
    suspend fun resetAllForRefresh()

    @Query("SELECT * FROM opt_out_records WHERE brokerId = :id")
    suspend fun getById(id: String): OptOutRecord?
}

@Dao
interface CampaignDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(campaign: Campaign)

    @Update
    suspend fun update(campaign: Campaign)

    @Query("SELECT * FROM campaigns ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(): Campaign?
}

// ─── Database ─────────────────────────────────────────────────────────────────

@Database(
    entities = [OptOutRecord::class, Campaign::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun optOutDao(): OptOutDao
    abstract fun campaignDao(): CampaignDao
}
