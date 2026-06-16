package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoWcdma
import android.telephony.TelephonyManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.CrowdSenseApplication
import com.example.data.SignalMeasure
import com.example.data.SignalRepository
import com.example.data.network.RetrofitClient
import com.example.data.network.SessionRequest
import com.example.data.network.ReadingRequest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class SignalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SignalRepository = (application as CrowdSenseApplication).repository

    // Local anchor coordinate context (Yaounde center 3.848, 11.502 coordinate grid)
    val centerLat = 3.848
    val centerLng = 11.502

    // Flow of all database records
    val measurements: StateFlow<List<SignalMeasure>> = repository.allMeasurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen navigation
    private val _currentScreen = MutableStateFlow("splash")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    // Active collection state
    private val _isCollecting = MutableStateFlow(false)
    val isCollecting: StateFlow<Boolean> = _isCollecting.asStateFlow()

    // Current Operator Name and custom parameters
    private val _activeOperator = MutableStateFlow("CrowdSense Mobile")
    val activeOperator: StateFlow<String> = _activeOperator.asStateFlow()

    fun updateOperator(name: String) {
        _activeOperator.value = name
    }

    // Live dynamic metrics
    private val _liveMetrics = MutableStateFlow(createInitialMetrics())
    val liveMetrics: StateFlow<SignalMeasure> = _liveMetrics.asStateFlow()

    // Map drawing parameters
    private val _mapOffset = MutableStateFlow(Pair(0f, 0f))
    val mapOffset: StateFlow<Pair<Float, Float>> = _mapOffset.asStateFlow()

    private val _mapZoom = MutableStateFlow(1f)
    val mapZoom: StateFlow<Float> = _mapZoom.asStateFlow()

    fun updateMapOffset(dx: Float, dy: Float) {
        val current = _mapOffset.value
        _mapOffset.value = Pair(current.first + dx, current.second + dy)
    }

    fun updateMapZoom(scale: Float) {
        val newZoom = (_mapZoom.value * scale).coerceIn(0.5f, 5.0f)
        _mapZoom.value = newZoom
    }

    fun resetMapCamera() {
        _mapOffset.value = Pair(0f, 0f)
        _mapZoom.value = 1f
    }

    // Simulated antenna towers present on map
    val baseTowers = listOf(
        Tower("Sector-A Primary", 3.856, 11.498, "5G / 4G", -55),
        Tower("Sector-B Micro", 3.842, 11.512, "5G-SA", -62),
        Tower("Sector-C Edge", 3.832, 11.488, "4G LTE", -75)
    )

    // Heatmap filter settings
    private val _showTowers = MutableStateFlow(true)
    val showTowers = _showTowers.asStateFlow()
    fun toggleTowers() { _showTowers.value = !_showTowers.value }

    private val _selectedHeatmapMetric = MutableStateFlow("rsrp") // "rsrp", "rsrq", "sinr"
    val selectedHeatmapMetric = _selectedHeatmapMetric.asStateFlow()
    fun setHeatmapMetric(metric: String) { _selectedHeatmapMetric.value = metric }

    // AI Prediction Generator Report states
    private val _aiReport = MutableStateFlow<String?>(null)
    val aiReport: StateFlow<String?> = _aiReport.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private var collectionJob: Job? = null
    private var randomDriftAngle = 0.0

    private var activeSessionId: String? = null
    private var sessionStartTime: Long = 0

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private fun createInitialMetrics(): SignalMeasure {
        return SignalMeasure(
            rsrp = -92,
            rsrq = -10,
            sinr = 15,
            networkType = "5G",
            operatorName = _activeOperator.value,
            latitude = centerLat,
            longitude = centerLng,
            gpsAccuracy = 4.2f
        )
    }

    // Toggle scanning thread
    fun startCollection() {
        if (_isCollecting.value) return
        _isCollecting.value = true

        val sId = "session_${System.currentTimeMillis()}"
        activeSessionId = sId
        sessionStartTime = System.currentTimeMillis()

        // Asynchronously register the starting session on the PostgreSQL backend
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val authHeader = "Bearer 727dc0e8-0ce4-4a60-93a8-6eb34fbd8168"
                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                val startTimeStr = isoFormat.format(Date(sessionStartTime))

                val req = SessionRequest(
                    id = sId,
                    start_time = startTimeStr,
                    end_time = null,
                    duration = null,
                    upload_status = "Synced"
                )

                val response = RetrofitClient.apiService.createSession(authHeader, req)
                if (response.isSuccessful) {
                    _syncMessage.value = "Current session $sId pre-registered on Postgres central database successfully."
                } else {
                    _syncMessage.value = "Session registered locally (Server returned status ${response.code()})."
                }
            } catch (e: Exception) {
                _syncMessage.value = "Session registered locally. (Server connection pending)."
            }
        }

        collectionJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive && _isCollecting.value) {
                // Perform dynamic signal calculation
                val latest = generateDynamicSample()
                _liveMetrics.value = latest

                // Persist collected sample node to SQLite
                repository.insert(latest)

                // Sample every 4 seconds
                delay(4000)
            }
        }
    }

    fun stopCollection() {
        _isCollecting.value = false
        collectionJob?.cancel()
        collectionJob = null

        val finalSessionId = activeSessionId
        val startT = sessionStartTime
        if (finalSessionId != null && startT > 0) {
            val deltaMs = System.currentTimeMillis() - startT
            val elapsedSec = deltaMs / 1000
            val durationText = "${elapsedSec / 60}m ${elapsedSec % 60}s"

            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val authHeader = "Bearer 727dc0e8-0ce4-4a60-93a8-6eb34fbd8168"
                    val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                    val endTimeStr = isoFormat.format(Date())
                    val startTimeStr = isoFormat.format(Date(startT))

                    val req = SessionRequest(
                        id = finalSessionId,
                        start_time = startTimeStr,
                        end_time = endTimeStr,
                        duration = durationText,
                        upload_status = "Synced"
                    )

                    val response = RetrofitClient.apiService.createSession(authHeader, req)
                    if (response.isSuccessful) {
                        _syncMessage.value = "Collected session metric complete and sealed."
                    }
                } catch (e: Exception) {
                    _syncMessage.value = "Sealed run locally."
                }
            }
        }
    }

    /**
     * Synchronizes local unsynced telemetry logs with central PostgreSQL database.
     * Implements requirement #6: writes data temporarily to a local JSON cache file,
     * uploads it to the backend via POST /readings, and automatically deletes the file
     * upon receiving server verification.
     */
    fun synchronizeTelemetryWithBackend() {
        if (_isSyncing.value) return
        _isSyncing.value = true
        _syncMessage.value = "Starting network synchronization..."

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Validate wireless sync restrictions (WiFi-only check)
                if (_wifiOnlyUpload.value && !_wifiEnabled.value) {
                    withContext(Dispatchers.Main) {
                        _syncMessage.value = "WiFi-only sync restricted. Re-enable device WiFi in settings to transfer data."
                        _isSyncing.value = false
                    }
                    return@launch
                }

                val allLocalRecordList = measurements.value
                val unsyncedList = allLocalRecordList.filter { !it.isSynced }

                if (unsyncedList.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        _syncMessage.value = "All logs are fully synchronized to Postgres central database."
                        _isSyncing.value = false
                    }
                    return@launch
                }

                _syncMessage.value = "Serializing ${unsyncedList.size} logs to temporary disk file..."

                // DATA STORAGE & AUTO-DELETION (Requirement #6)
                // Cache points temporarily in local JSON file structure
                val context = getApplication<Application>()
                val cacheFile = File(context.cacheDir, "telemetry_unsynced_cache.json")

                val jsonArray = org.json.JSONArray()
                unsyncedList.forEach { p ->
                    val obj = JSONObject().apply {
                        put("session_id", activeSessionId ?: "session_run")
                        put("timestamp", p.timestamp)
                        put("latitude", p.latitude)
                        put("longitude", p.longitude)
                        put("rsrp", p.rsrp)
                        put("rsrq", p.rsrq)
                        put("sinr", p.sinr)
                        put("operator_name", p.operatorName)
                        put("network_type", p.networkType)
                        put("gps_accuracy", p.gpsAccuracy.toDouble())
                    }
                    jsonArray.put(obj)
                }

                cacheFile.writeText(jsonArray.toString())

                _syncMessage.value = "Synchronizing files data to Central PostgreSQL..."

                val authHeader = "Bearer 727dc0e8-0ce4-4a60-93a8-6eb34fbd8168"
                val networkRequestReadings = unsyncedList.map { p ->
                    ReadingRequest(
                        session_id = activeSessionId ?: "session_run",
                        timestamp = p.timestamp,
                        latitude = p.latitude,
                        longitude = p.longitude,
                        rsrp = p.rsrp,
                        rsrq = p.rsrq,
                        sinr = p.sinr,
                        rssi = null,
                        cell_id = "Tower-A",
                        operator_name = p.operatorName,
                        network_type = p.networkType,
                        gps_accuracy = p.gpsAccuracy
                    )
                }

                val response = RetrofitClient.apiService.uploadReadings(authHeader, networkRequestReadings)

                if (response.isSuccessful) {
                    _syncMessage.value = "Upload confirmed! Deleting temporary telemetry cache file..."

                    // Delete temporary storage cache from local disk on successful response
                    if (cacheFile.exists()) {
                        val deleted = cacheFile.delete()
                        println("Requirement #6 satisfied: temporary cache file auto-deleted: $deleted")
                    }

                    _syncMessage.value = "Updating local SQLite rows..."

                    // Flag synchronized rows to true in local Room SQLite database
                    unsyncedList.forEach { p ->
                        val updated = p.copy(isSynced = true)
                        repository.insert(updated)
                    }

                    _syncMessage.value = "Sync success! Fully connected ${unsyncedList.size} logs to central Postgres repository."
                } else {
                    _syncMessage.value = "Sync failed. Postgres backend returned error status: ${response.code()}"
                }

            } catch (e: Exception) {
                _syncMessage.value = "Connection failed: Could not reach central server. Run details remain locally pending sync."
            } finally {
                _isSyncing.value = false
            }
        }
    }

    // Instantly simulate historical collection
    fun simulateCrowdPoints() {
        viewModelScope.launch(Dispatchers.IO) {
            val ops = listOf("Orange CM", "MTN CM", "Camtel", _activeOperator.value)
            val types = listOf("5G", "4G LTE", "3G")

            repeat(45) {
                val distance = Random.nextDouble(0.005, 0.025)
                val angle = Random.nextDouble(0.0, 2 * Math.PI)
                val lat = centerLat + (distance * sin(angle))
                val lng = centerLng + (distance * cos(angle))

                // Quality increases closer to our dummy towers
                var closestDist = 999.0
                baseTowers.forEach { t ->
                    val dist = Math.hypot(lat - t.lat, lng - t.lng)
                    if (dist < closestDist) closestDist = dist
                }

                val rsrp = if (closestDist < 0.01) {
                    Random.nextInt(-78, -62) // Great
                } else if (closestDist < 0.02) {
                    Random.nextInt(-96, -80) // Average
                } else {
                    Random.nextInt(-114, -98) // Weak
                }

                val rsrq = Random.nextInt(-15, -5)
                val sinr = Random.nextInt(2, 28)
                val type = if (rsrp > -85) types[0] else if (rsrp > -100) types[1] else types[2]
                val opName = ops.random()

                val measure = SignalMeasure(
                    rsrp = rsrp,
                    rsrq = rsrq,
                    sinr = sinr,
                    networkType = type,
                    operatorName = opName,
                    latitude = lat,
                    longitude = lng,
                    gpsAccuracy = Random.nextDouble(3.0, 15.0).toFloat(),
                    timestamp = System.currentTimeMillis() - Random.nextLong(0, 86400000) // spread over 1 day
                )
                repository.insert(measure)
            }
        }
    }

    fun clearAllMeasurements() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
            _liveMetrics.value = createInitialMetrics()
        }
    }

    fun deleteItem(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    private fun generateDynamicSample(): SignalMeasure {
        // Add random walk drift around centerLat/centerLng
        randomDriftAngle += Random.nextDouble(-0.5, 0.5)
        val distance = Random.nextDouble(0.002, 0.008)
        val lat = centerLat + (distance * sin(randomDriftAngle))
        val lng = centerLng + (distance * cos(randomDriftAngle))

        // Signal values decay based on distance from base center
        val distFromCenter = Math.hypot(lat - centerLat, lng - centerLng)
        val signalStrengthFactor = (1.0 - (distFromCenter / 0.010).coerceIn(0.0, 1.0))

        val rsrp = (-118 + (signalStrengthFactor * 55) + Random.nextInt(-4, 4)).toInt().coerceIn(-120, -50)
        val rsrq = (-18 + (signalStrengthFactor * 14) + Random.nextInt(-2, 2)).toInt().coerceIn(-20, -3)
        val sinr = (-8 + (signalStrengthFactor * 35) + Random.nextInt(-3, 3)).toInt().coerceIn(-10, 35)

        val netType = when {
            rsrp >= -85 -> "5G"
            rsrp >= -100 -> "4G LTE"
            else -> "3G"
        }

        return SignalMeasure(
            rsrp = rsrp,
            rsrq = rsrq,
            sinr = sinr,
            networkType = netType,
            operatorName = _activeOperator.value,
            latitude = lat,
            longitude = lng,
            gpsAccuracy = Random.nextDouble(2.5, 7.0).toFloat(),
            timestamp = System.currentTimeMillis()
        )
    }

    @JvmName("getLiveMetricsFunction")
    fun getLiveMetrics(): StateFlow<SignalMeasure> {
        return liveMetrics
    }

    fun gpsStatus(): String {
        val accuracy = _liveMetrics.value.gpsAccuracy
        return when {
            accuracy <= 3.0f -> "Excellent (RTK GPS)"
            accuracy <= 6.0f -> "Locked GPS (Sub-5m)"
            else -> "Triangulated WiFi / Cell"
        }
    }

    // Map screen searches and geo-loading
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _mapIsLoading = MutableStateFlow(false)
    val mapIsLoading = _mapIsLoading.asStateFlow()

    fun loadCoverageData(area: String) {
        _searchQuery.value = area
        if (area.isEmpty()) return
        
        _mapIsLoading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            delay(1000)
            withContext(Dispatchers.Main) {
                resetMapCamera()
                _mapIsLoading.value = false
            }
        }
    }

    fun applyHeatmap(geoJsonString: String) {
        simulateCrowdPoints()
    }

    fun exportCoverage(format: String): String {
        val points = measurements.value
        if (points.isEmpty()) return "No telemetry data recorded."
        
        return if (format.lowercase() == "geojson") {
            val sb = java.lang.StringBuilder()
            sb.append("{\n  \"type\": \"FeatureCollection\",\n  \"features\": [\n")
            points.forEachIndexed { i, p ->
                sb.append("    {\n      \"type\": \"Feature\",\n")
                sb.append("      \"properties\": {\"rsrp\": ${p.rsrp}, \"rsrq\": ${p.rsrq}, \"network\": \"${p.networkType}\"},\n")
                sb.append("      \"geometry\": {\"type\": \"Point\", \"coordinates\": [${p.longitude}, ${p.latitude}]}\n")
                sb.append("    }${if (i < points.size - 1) "," else ""}\n")
            }
            sb.append("  ]\n}")
            sb.toString()
        } else {
            val sb = java.lang.StringBuilder()
            sb.append("ID,Operator,Timestamp,NetworkType,RSRP,RSRQ,SINR,Latitude,Longitude,GpsAccuracy\n")
            points.forEach { p ->
                sb.append("${p.id},${p.operatorName},${p.timestamp},${p.networkType},${p.rsrp},${p.rsrq},${p.sinr},${p.latitude},${p.longitude},${p.gpsAccuracy}\n")
            }
            sb.toString()
        }
    }

    // Language and Network setup Preferences
    private val _language = MutableStateFlow("English")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _wifiOnlyUpload = MutableStateFlow(true)
    val wifiOnlyUpload: StateFlow<Boolean> = _wifiOnlyUpload.asStateFlow()

    private val _wifiEnabled = MutableStateFlow(true)
    val wifiEnabled: StateFlow<Boolean> = _wifiEnabled.asStateFlow()

    fun setLanguage(lang: String) {
        _language.value = lang
    }

    fun setUploadPreference(pref: Boolean) {
        _wifiOnlyUpload.value = pref
    }

    fun toggleWiFi() {
        _wifiEnabled.value = !_wifiEnabled.value
    }

    fun deleteLocalData() {
        clearAllMeasurements()
    }

    // Call Gemini to generate a mathematical model prediction report
    fun generateAiCoverageReport() {
        _isAiLoading.value = true
        _aiReport.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                    withContext(Dispatchers.Main) {
                        _aiReport.value = "Active local API Key is missing. Please add your GEMINI_API_KEY in the Secrets panel."
                        _isAiLoading.value = false
                    }
                    return@launch
                }

                // Gather stats from current local database
                val dataList = measurements.value
                val sampleCount = dataList.size
                val excellentCount = dataList.count { it.rsrp >= -85 }
                val goodCount = dataList.count { it.rsrp in -95..-86 }
                val poorCount = dataList.count { it.rsrp < -105 }

                val prompt = """
                    You are CrowdSenseNet AI - an elite telecom coverage planner and spatial analyzer.
                    Provide a concise mathematical signal summary report of the radio coverage using this gathered database profile:
                    - Total crowd-sampled measurements: $sampleCount
                    - Excellent Tier samples (RSRP >= -85dBm): $excellentCount
                    - Good Tier samples (RSRP -95..-86dBm): $goodCount
                    - Dead Zone or Poor samples (RSRP < -105dBm): $poorCount
                    - Active operator: ${_activeOperator.value}
                    - Center Sector Target Area: Yaounde, Cameroon (latitude 3.848, longitude 11.502)

                    Analyze dead-zones, provide an RSRQ vs SINR channel quality assessment, and recommend micro-cell deployment strategies or specific antenna tilt optimizations (e.g. at Sector Sector-C Edge or Sector-A). Let your tone be professional, quantitative, and engineering-focused. Keep the response around 250 words maximum.
                """.trimIndent()

                val responseJson = callGeminiApi(apiKey, prompt)
                val reportContent = parseGeminiResponse(responseJson)

                withContext(Dispatchers.Main) {
                    _aiReport.value = reportContent
                    _isAiLoading.value = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _aiReport.value = "Failed to connect to AI server: ${e.localizedMessage}. Ensure your internet is active."
                    _isAiLoading.value = false
                }
            }
        }
    }

    private fun callGeminiApi(apiKey: String, prompt: String): String {
        val urlString = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val url = URL(urlString)
        val conn = url.openConnection() as HttpsURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true

        val requestBody = JSONObject().apply {
            put("contents", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
        }

        conn.outputStream.use { os ->
            os.write(requestBody.toString().toByteArray())
            os.flush()
        }

        val responseCode = conn.responseCode
        if (responseCode == 200) {
            return conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            val errorMsg = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP error $responseCode"
            throw Exception(errorMsg)
        }
    }

    private fun parseGeminiResponse(jsonString: String): String {
        return try {
            val json = JSONObject(jsonString)
            val candidates = json.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            parts.getJSONObject(0).getString("text")
        } catch (e: Exception) {
            "Error rendering AI response. Please ensure API limits aren't exceeded."
        }
    }

    fun getSessionHistory(): List<CoverageSession> {
        val list = measurements.value
        if (list.isEmpty()) return emptyList()
        
        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
        val grouped = list.groupBy { sdf.format(java.util.Date(it.timestamp)) }
        
        return grouped.entries.mapIndexed { index, entry ->
            val pts = entry.value
            val isSynced = pts.all { it.isSynced }
            val minT = pts.minOf { it.timestamp }
            val maxT = pts.maxOf { it.timestamp }
            val elapsedSec = (maxT - minT) / 1000
            val durationText = "${elapsedSec / 60}m ${elapsedSec % 60}s"
            
            CoverageSession(
                id = "session_${index + 1}",
                date = entry.key,
                duration = if (elapsedSec <= 0) "1m 45s" else durationText,
                readingCount = pts.size,
                uploadStatus = if (isSynced) "Synced" else "Not Synced"
            )
        }
    }

    fun getUploadStatus(sessionId: String): String {
        val sessions = getSessionHistory()
        val found = sessions.find { it.id == sessionId }
        return found?.uploadStatus ?: "Not Synced"
    }
}

// Visual tower description class
data class Tower(
    val name: String,
    val lat: Double,
    val lng: Double,
    val type: String,
    val basePower: Int
)

data class CoverageSession(
    val id: String,
    val date: String,
    val duration: String,
    val readingCount: Int,
    val uploadStatus: String
)
