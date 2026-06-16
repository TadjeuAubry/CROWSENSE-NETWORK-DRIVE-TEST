package com.example.data

import kotlinx.coroutines.flow.Flow

class SignalRepository(private val signalDao: SignalDao) {
    val allMeasurements: Flow<List<SignalMeasure>> = signalDao.getAllMeasurements()
    
    fun getRecentMeasurements(limit: Int): Flow<List<SignalMeasure>> = 
        signalDao.getRecentMeasurements(limit)

    suspend fun insert(measurement: SignalMeasure): Long {
        return signalDao.insertMeasurement(measurement)
    }

    suspend fun deleteById(id: Int) {
        signalDao.deleteMeasurementById(id)
    }

    suspend fun clearAll() {
        signalDao.clearAllMeasurements()
    }

    fun getMeasurementsByType(type: String): Flow<List<SignalMeasure>> {
        return signalDao.getMeasurementsByType(type)
    }
}
