package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.SignalViewModel
import com.example.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SignalViewModel) {
    val activeOp by viewModel.activeOperator.collectAsState()
    val isCollecting by viewModel.isCollecting.collectAsState()
    val records by viewModel.measurements.collectAsState()

    val aiReport by viewModel.aiReport.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()

    val scrollState = rememberScrollState()

    val currentLanguage by viewModel.language.collectAsState()
    val wifiOnly by viewModel.wifiOnlyUpload.collectAsState()
    val wifiOn by viewModel.wifiEnabled.collectAsState()
    var showLangMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("settings_screen")
    ) {
        // High fidelity Top App Bar matching Jose's and Fernandez's spec (page 20 and 31)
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
                        text = "AI Network Planner",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Crowdsensing telemetry, simulation & AI analyzer",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // AI Coverage Analyzer Card (Predictive coverage planning via Gemini API)
            Text(
                text = "GEMINI AI CHANNEL QUALITY ASSESSOR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DeepBlue,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(DeepBlue.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI",
                                tint = DeepBlue
                            )
                        }
                        Column {
                            Text(
                                text = "Predictive Coverage Analysis", 
                                fontSize = 14.sp, 
                                fontWeight = FontWeight.Bold,
                                color = DarkSlate
                            )
                            Text(
                                text = "Formulates coverage reports based on history", 
                                fontSize = 11.sp, 
                                color = Color(0xFF6B7280)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "This module takes your local SQLite telemetry list (${records.size} points gathered so far) and feeds them into Google Gemini to predict signal decay, locate dead sectors, and suggest multi-antenna tilt deployment vectors.",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = DarkSlate.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { viewModel.generateAiCoverageReport() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isAiLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isAiLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("CRUNCHING MATHEMATICAL PATH MODELS...")
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.QueryStats, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("RUN SPATIAL AI PLANNER", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Report Output Holder
                    if (isAiLoading || aiReport != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(12.dp)
                        ) {
                            if (isAiLoading) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Analyzing signal-to-noise ratios, carrier indices, and spatial sector decay parameters to forecast antenna recommendations...",
                                        fontSize = 11.sp,
                                        color = Color(0xFF6B7280),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Text(
                                    text = aiReport ?: "",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = DarkSlate
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Fernandez's App Settings Section
            Text(
                text = "APPLICATION & DATA PREFERENCES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DeepBlue,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // 1. Language Dropdown Selection Row (Page 31 Language Card Spec)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Language, contentDescription = "Language", tint = Color(0xFF6B7280))
                            Column {
                                Text("Language Selection", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                                Text("Default system localization language", fontSize = 11.sp, color = Color(0xFF6B7280))
                            }
                        }

                        Box {
                            Button(
                                onClick = { showLangMenu = true },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(
                                    text = currentLanguage,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("English (US)") },
                                    onClick = {
                                        viewModel.setLanguage("English")
                                        showLangMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("French (FR)") },
                                    onClick = {
                                        viewModel.setLanguage("French")
                                        showLangMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFCFD8DC))
                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Upload Settings Switch Row (Page 31 Transmission Rules)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "Upload", tint = Color(0xFF6B7280))
                            Column {
                                Text("WiFi-Only Sync Upload", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                                Text("Toggle to save mobile carrier data quotas", fontSize = 11.sp, color = Color(0xFF6B7280))
                            }
                        }
                        Switch(
                            checked = wifiOnly,
                            onCheckedChange = { viewModel.setUploadPreference(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = SignalGreen)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFCFD8DC))
                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. WiFi Toggle Switch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = "WiFi", tint = Color(0xFF6B7280))
                            Column {
                                Text("Device WiFi Radio Status", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                                Text("Simulated offline/offline hardware switch", fontSize = 11.sp, color = Color(0xFF6B7280))
                            }
                        }
                        Switch(
                            checked = wifiOn,
                            onCheckedChange = { viewModel.toggleWiFi() },
                            colors = SwitchDefaults.colors(checkedThumbColor = SignalGreen)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFCFD8DC))
                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Storage & Administration Card Row (Page 31 Wipe Data Spec)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "This will permanently delete all session records from this device. This action cannot be undone.",
                            fontSize = 12.sp,
                            color = Red,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = "Delete", tint = Red)
                                Text("Wipe Database Telemetry", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Red)
                            }
                            Button(
                                onClick = { viewModel.deleteLocalData() },
                                colors = ButtonDefaults.buttonColors(containerColor = Red),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Delete DB", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Simulation parameters override
            Text(
                text = "CROWDSENSING SIMULATION PARAMETERS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Config row 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CompassCalibration, contentDescription = null, tint = Color(0xFF6B7280))
                            Column {
                                Text("Cellular Anchor Sector", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                                Text("Stationary transmitter tracking coords", fontSize = 11.sp, color = Color(0xFF6B7280))
                            }
                        }
                        Text(
                            text = "Yaounde CM",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFCFD8DC))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Config row 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Loop, contentDescription = null, tint = Color(0xFF6B7280))
                            Column {
                                Text("Logging Cycle Frequency", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                                Text("Asynchronous ticker recording rate", fontSize = 11.sp, color = Color(0xFF6B7280))
                            }
                        }
                        Text(
                            text = "Every 4.0s",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SignalGreen
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color(0xFFCFD8DC))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Config row 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF6B7280))
                            Column {
                                Text("Hardware Telemetry Source", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                                Text("Switches to simulated mock drift on emulator", fontSize = 11.sp, color = Color(0xFF6B7280))
                            }
                        }
                        Text(
                            text = "Auto Emulated",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6B7280)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Project details card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlueGrey)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Project Description & Information",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepBlue
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "CrowdSenseNet analyzes crowdsourced cellular channel dimensions to evaluate geographic signal coverage without deploying heavy probe scanners. Dynamic telemetry integrates cellular networks (GSM, LTE, 5G NR) directly onto responsive base grids.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = DarkSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}
