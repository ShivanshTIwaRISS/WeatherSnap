package com.shivansh.weathersnap.di

import android.content.Context
import androidx.room.Room
import com.shivansh.weathersnap.data.local.WeatherSnapDatabase
import com.shivansh.weathersnap.data.local.dao.ReportDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WeatherSnapDatabase {
        return Room.databaseBuilder(
            context,
            WeatherSnapDatabase::class.java,
            WeatherSnapDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    @Singleton
    fun provideReportDao(database: WeatherSnapDatabase): ReportDao {
        return database.reportDao()
    }
}
