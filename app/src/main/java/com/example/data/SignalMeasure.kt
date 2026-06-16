package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "signal_measurements")
data class SignalMeasure(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val rsrp: Int,            // dBm (e.g. -115 to -60)
    val rsrq: Int,            // dB (e.g. -20 to -3)
    val sinr: Int,            // dB (e.g. -10 to 35)
    val networkType: String,  // "5G", "4G LTE", "3G", etc.
    val operatorName: String, // e.g. "CrowdSense Mobile"
    val latitude: Double,
    val longitude: Double,
    val gpsAccuracy: Float,   // meters
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

    val formattedDate: String
        get() = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))

    // Estimate signal quality tier
    val signalQuality: SignalQuality
        get() = when {
            rsrp >= -85 -> SignalQuality.EXCELLENT
            rsrp >= -95 -> SignalQuality.GOOD
            rsrp >= -105 -> SignalQuality.FAIR
            else -> SignalQuality.POOR
        }
}

enum class SignalQuality(val label: String) {
    EXCELLENT("Excellent"),
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Poor")
}
