package com.shivansh.weathersnap.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.shivansh.weathersnap.data.local.dao.ReportDao
import com.shivansh.weathersnap.data.local.entity.ReportEntity

@Database(
    entities = [ReportEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WeatherSnapDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao

    companion object {
        const val DATABASE_NAME = "weathersnap_db"
    }
}
