package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.SignalViewModel
import com.example.ui.theme.*

@Composable
fun HomeScreen(viewModel: SignalViewModel) {
    val metrics by viewModel.liveMetrics.collectAsState()
    val isRunning by viewModel.isCollecting.collectAsState()
    val records by viewModel.measurements.collectAsState()
    val activeOp by viewModel.activeOperator.collectAsState()

    var showOperatorSelector by remember { mutableStateOf(false) }
    val operators = listOf("Orange CM", "MTN CM", "Camtel", "CrowdSense Mobile", "Nexttel")

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("home_screen")
    ) {
        // High fidelity Top App Bar (Jose's page 20 and 23 specification)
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
                        text = "CrowdSenseNet",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your phone. Your network. Your map.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                // Scanning active pulse status badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isRunning) SignalGreen else Color.White.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color.White, CircleShape)
                        )
                        Text(
                            text = if (isRunning) "SCANNING" else "STANDBY",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Active Carrier Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CellTower,
                                contentDescription = "Carrier Info",
                                tint = DeepBlue
                            )
                            Column {
                                Text(
                                    text = "Active SIM Carrier Operator",
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B7280)
                                )
                                Text(
                                    text = activeOp,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkSlate
                                )
                            }
                        }

                        Button(
                            onClick = { showOperatorSelector = !showOperatorSelector },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepBlue),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Switch", fontSize = 11.sp)
                        }
                    }

                    if (showOperatorSelector) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Select Operator profile to simulate:", 
                            fontSize = 12.sp, 
                            fontWeight = FontWeight.Bold,
                            color = DarkSlate
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            operators.forEach { op ->
                                val isSelected = activeOp == op
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) DeepBlue else Color.White)
                                        .clickable {
                                            viewModel.updateOperator(op)
                                            showOperatorSelector = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = op,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else DarkSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Main Live Metrics Section
            Text(
                text = "RF CHANNEL PARAMETERS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricArcCard(
                    label = "RSRP (Signal)",
                    value = "${metrics.rsrp} dBm",
                    subText = getRsrpTier(metrics.rsrp),
                    color = getRsrpColor(metrics.rsrp),
                    modifier = Modifier.weight(1f)
                )

                MetricArcCard(
                    label = "RSRQ (Quality)",
                    value = "${metrics.rsrq} dB",
                    subText = getRsrqTier(metrics.rsrq),
                    color = getRsrqColor(metrics.rsrq),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricArcCard(
                    label = "SINR (Noise)",
                    value = "${metrics.sinr} dB",
                    subText = getSinrTier(metrics.sinr),
                    color = getSinrColor(metrics.sinr),
                    modifier = Modifier.weight(1f)
                )

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LightBlueGrey.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NetworkCheck,
                            contentDescription = "Type",
                            tint = SignalGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Bearer Profile", fontSize = 11.sp, color = Color(0xFF6B7280))
                        Text(
                            text = metrics.networkType,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepBlue
                        )
                        Text("Active Cellular Mode", fontSize = 9.sp, color = Color(0xFF6B7280))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Location & GPS Information Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(SignalGreen.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = "GPS",
                            tint = SignalGreen
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("GPS Latitude / Longitude", fontSize = 10.sp, color = Color(0xFF6B7280))
                            Text(
                                text = "Accuracy: ${String.format("%.1f", metrics.gpsAccuracy)}m", 
                                fontSize = 10.sp, 
                                color = SignalGreen, 
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${String.format("%.5f", metrics.latitude)}°, ${String.format("%.5f", metrics.longitude)}°",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Database Statistics logger Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = "Database",
                            tint = DeepBlue
                        )
                        Column {
                            Text("SQLite Crowdsensed Records", fontSize = 11.sp, color = Color(0xFF6B7280))
                            Text("${records.size} points saved locally", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                        }
                    }

                    IconButton(
                        onClick = { viewModel.simulateCrowdPoints() },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = DeepBlue.copy(alpha = 0.1f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddModerator,
                            contentDescription = "Add simulated points",
                            tint = DeepBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Large Toggle Button
            Button(
                onClick = {
                    if (isRunning) viewModel.stopCollection() else viewModel.startCollection()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("collection_toggle_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) Red else SignalGreen
                ),
                shape = RoundedCornerShape(28.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (isRunning) "STOP REAL-TIME LOGGER" else "START CROWDSENSING LOGS",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Instructive banner
            Text(
                text = "Logs are committed locally. Proceed to the Map tab or History tab to analyze live results.",
                fontSize = 11.sp,
                color = Color(0xFF6B7280),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun MetricArcCard(
    label: String,
    value: String,
    subText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = LightBlueGrey.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(color, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6B7280)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DeepBlue
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

// Signal evaluation functions based on Amelia's page 13 specifications (Good, Average, Poor thresholds)
fun getRsrpTier(rsrp: Int): String = when {
    rsrp >= -80 -> "Good Coverage"
    rsrp >= -100 -> "Average Coverage"
    else -> "Coverage Hole"
}

fun getRsrpColor(rsrp: Int): Color = when {
    rsrp >= -80 -> SignalGreen
    rsrp >= -100 -> Amber
    else -> Red
}

fun getRsrqTier(rsrq: Int): String = when {
    rsrq >= -10 -> "Good Quality"
    rsrq >= -15 -> "Average Quality"
    else -> "Severe Packet Loss"
}

fun getRsrqColor(rsrq: Int): Color = when {
    rsrq >= -10 -> SignalGreen
    rsrq >= -15 -> Amber
    else -> Red
}

fun getSinrTier(sinr: Int): String = when {
    sinr >= 15 -> "Good Link Speed"
    sinr >= 5 -> "Average Link Quality"
    else -> "Severe Thermal Noise"
}

fun getSinrColor(sinr: Int): Color = when {
    sinr >= 15 -> SignalGreen
    sinr >= 5 -> Amber
    else -> Red
}
