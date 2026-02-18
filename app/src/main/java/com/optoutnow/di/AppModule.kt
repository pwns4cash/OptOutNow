package com.optoutnow.di

import android.content.Context
import androidx.room.Room
import com.google.gson.Gson
import com.optoutnow.data.repository.AppDatabase
import com.optoutnow.data.repository.CampaignDao
import com.optoutnow.data.repository.OptOutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "optoutnow.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideOptOutDao(db: AppDatabase): OptOutDao = db.optOutDao()

    @Provides
    fun provideCampaignDao(db: AppDatabase): CampaignDao = db.campaignDao()

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()
}
