package com.shivansh.weathersnap.data.repository

import com.shivansh.weathersnap.data.local.dao.ReportDao
import com.shivansh.weathersnap.data.local.entity.ReportEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val reportDao: ReportDao
) {
    /**
     * Get all saved reports as a Flow, ordered by creation date descending.
     */
    fun getAllReports(): Flow<List<ReportEntity>> {
        return reportDao.getAllReports()
    }

    /**
     * Save a new report to the database on IO thread.
     */
    suspend fun saveReport(report: ReportEntity): Long {
        return withContext(Dispatchers.IO) {
            reportDao.insertReport(report)
        }
    }

    /**
     * Get a specific report by ID.
     */
    suspend fun getReportById(id: Long): ReportEntity? {
        return withContext(Dispatchers.IO) {
            reportDao.getReportById(id)
        }
    }

    /**
     * Delete a report by ID.
     */
    suspend fun deleteReport(id: Long) {
        withContext(Dispatchers.IO) {
            reportDao.deleteReport(id)
        }
    }
}
