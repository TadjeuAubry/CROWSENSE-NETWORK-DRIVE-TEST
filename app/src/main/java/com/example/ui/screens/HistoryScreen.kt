package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SignalMeasure
import com.example.ui.CoverageSession
import com.example.ui.SignalViewModel
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(viewModel: SignalViewModel) {
    val rawRecords by viewModel.measurements.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "5G", "4G LTE", "3G")

    // Dynamic session/nodes mode selection
    var isSessionsMode by remember { mutableStateOf(true) }

    val records = remember(rawRecords, selectedFilter) {
        if (selectedFilter == "All") {
            rawRecords
        } else {
            rawRecords.filter { it.networkType.equals(selectedFilter, ignoreCase = true) }
        }
    }

    // Mathematical summarization metrics
    val avgRsrp = remember(records) {
        if (records.isEmpty()) 0 else records.map { it.rsrp }.average().roundToInt()
    }
    val avgSinr = remember(records) {
        if (records.isEmpty()) 0 else records.map { it.sinr }.average().roundToInt()
    }

    val sessions = remember(rawRecords) {
        viewModel.getSessionHistory()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("history_screen")
    ) {
        // High fidelity header matching Figure 18 (page 52 and 53 specifications)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepBlue)
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Telemetry History",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Room DB Repository",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                // SQLite record counter badge on the top right
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${rawRecords.size} SQL logs",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            val isSyncing by viewModel.isSyncing.collectAsState()
            val syncMessage by viewModel.syncMessage.collectAsState()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4F8))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync",
                                tint = DeepBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Postgres Central Sync",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkSlate
                                )
                                Text(
                                    text = if (isSyncing) "Synchronizing now..." else "Offline Cache Active",
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.synchronizeTelemetryWithBackend() },
                            enabled = !isSyncing,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepBlue),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = Color.White,
                                    strokeWidth = 1.5.dp
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text("Sync Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    syncMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = msg,
                                fontSize = 11.sp,
                                color = DarkSlate,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Display mode segmented select-bar with beautiful active states
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFECEFF1))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSessionsMode) DeepBlue else Color.Transparent)
                        .clickable { isSessionsMode = true }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sessions List (${sessions.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSessionsMode) Color.White else DarkSlate
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (!isSessionsMode) DeepBlue else Color.Transparent)
                        .clickable { isSessionsMode = false }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Signal Logs (${records.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isSessionsMode) Color.White else DarkSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isSessionsMode) {
                // SESSIONS MODE LIST
                if (sessions.isEmpty()) {
                    EmptyStateView(
                        mainText = "No Telemetry Sessions Registered",
                        subText = "Toggle the active scanner on the dashboard to register crowdsensed sessions."
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COMPLETED RUNS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6B7280)
                        )
                        Text(
                            text = "CLEAR ALL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Red,
                            modifier = Modifier.clickable { viewModel.clearAllMeasurements() }
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(sessions, key = { it.id }) { session ->
                            SessionCard(
                                session = session,
                                uploadStatus = viewModel.getUploadStatus(session.id)
                            )
                        }
                    }
                }
            } else {
                // INDIVIDUAL LOGS MODE LIST
                if (records.isNotEmpty()) {
                    // Data Profile Stats Summary box
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFECEFF1))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Captured", fontSize = 10.sp, color = Color(0xFF6B7280))
                                Text("${records.size} pts", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            }
                            Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFFCFD8DC)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Avg Power", fontSize = 10.sp, color = Color(0xFF6B7280))
                                Text("$avgRsrp dBm", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = getRsrpColor(avgRsrp))
                            }
                            Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFFCFD8DC)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Avg Noise", fontSize = 10.sp, color = Color(0xFF6B7280))
                                Text("$avgSinr dB", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = getSinrColor(avgSinr))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Segmented filter tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { filterName ->
                        val isSelected = selectedFilter == filterName
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) DeepBlue else Color(0xFFECEFF1))
                                .clickable { selectedFilter = filterName }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filterName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else DarkSlate
                            )
                        }
                    }
                }

                if (records.isEmpty()) {
                    EmptyStateView(
                        mainText = if (selectedFilter == "All") "No Telemetry Logging Registered" else "No $selectedFilter signals registered",
                        subText = "Start the logger on the Dashboard to collect telemetry node captures."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(records, key = { it.id }) { item ->
                            HistoryCard(
                                item = item,
                                onDeleteClick = { viewModel.deleteItem(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(mainText: String, subText: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudQueue,
                contentDescription = "Empty History",
                tint = Color(0xFF9E9E9E),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = mainText,
                fontWeight = FontWeight.Bold,
                color = DarkSlate,
                textAlign = TextAlign.Center,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subText,
                fontSize = 12.sp,
                color = Color(0xFF6B7280),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SessionCard(
    session: CoverageSession,
    uploadStatus: String
) {
    val isSynced = uploadStatus == "Synced"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFECEFF1).copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Amelia's & Jose's page 30 card left stripe boundary: Teal for good coverage or Amber if pending
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(if (isSynced) TealCyan else Amber)
            )

            Column(modifier = Modifier.padding(14.dp).weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        // date in Deep Royal Blue (Figure 18 specification)
                        Text(
                            text = session.date,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = DeepBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // duration and readings in small gray text
                        Text(
                            text = "${session.duration}  •  ${session.readingCount} readings",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280)
                        )
                    }

                    // Sync Tag capsule (page 52 outline / chip spec)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSynced) SignalGreen.copy(alpha = 0.15f) else Amber.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSynced) Icons.Default.CheckCircle else Icons.Default.Sync,
                                contentDescription = null,
                                tint = if (isSynced) SignalGreen else Amber,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = uploadStatus.uppercase(),
                                color = if (isSynced) SignalGreen else Amber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryCard(
    item: SignalMeasure,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFECEFF1).copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Teal color side border
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(TealCyan)
            )

            Column(modifier = Modifier.padding(14.dp).weight(1f)) {
                // Card title row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Net Type tag badging
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when (item.networkType) {
                                        "5G" -> SignalGreen.copy(alpha = 0.15f)
                                        "4G LTE" -> Color(0xFF8B5CF6).copy(alpha = 0.15f)
                                        else -> Gray.copy(alpha = 0.15f)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = item.networkType,
                                color = when (item.networkType) {
                                    "5G" -> SignalGreen
                                    "4G LTE" -> Color(0xFF8B5CF6)
                                    else -> Gray
                                },
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }

                        Column {
                            Text(
                                text = item.operatorName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkSlate
                            )
                            Text(
                                text = "${item.formattedDate} • ${item.formattedTime}",
                                fontSize = 10.sp,
                                color = Color(0xFF6B7280)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete measurement",
                            tint = Red.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Channel values grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("RSRP", fontSize = 9.sp, color = Color(0xFF6B7280))
                        Text("${item.rsrp} dBm", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = getRsrpColor(item.rsrp))
                    }
                    Column {
                        Text("RSRQ", fontSize = 9.sp, color = Color(0xFF6B7280))
                        Text("${item.rsrq} dB", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = getRsrqColor(item.rsrq))
                    }
                    Column {
                        Text("SINR", fontSize = 9.sp, color = Color(0xFF6B7280))
                        Text("${item.sinr} dB", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = getSinrColor(item.sinr))
                    }
                    Column {
                        Text("GPS Accuracy", fontSize = 9.sp, color = Color(0xFF6B7280))
                        Text("${String.format("%.1f", item.gpsAccuracy)}m", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SignalGreen)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Coordinate label metadata
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF6B7280), modifier = Modifier.size(10.dp))
                    Text(
                        text = "${String.format("%.5f", item.latitude)}°, ${String.format("%.5f", item.longitude)}°",
                        fontSize = 10.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }
        }
    }
}
