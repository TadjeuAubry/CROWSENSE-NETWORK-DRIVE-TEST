package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SignalDao {
    @Query("SELECT * FROM signal_measurements ORDER BY timestamp DESC")
    fun getAllMeasurements(): Flow<List<SignalMeasure>>

    @Query("SELECT * FROM signal_measurements ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentMeasurements(limit: Int): Flow<List<SignalMeasure>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: SignalMeasure): Long

    @Query("DELETE FROM signal_measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: Int)

    @Query("DELETE FROM signal_measurements")
    suspend fun clearAllMeasurements()

    @Query("SELECT * FROM signal_measurements WHERE networkType = :type ORDER BY timestamp DESC")
    fun getMeasurementsByType(type: String): Flow<List<SignalMeasure>>
}
