package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.SignalViewModel
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.Gray
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.DarkSlate
import com.example.ui.theme.LightBlueGrey
import kotlin.math.roundToInt

@OptIn(ExperimentalTextApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(viewModel: SignalViewModel) {
    val measurements by viewModel.measurements.collectAsState()
    val mapOffset by viewModel.mapOffset.collectAsState()
    val mapZoom by viewModel.mapZoom.collectAsState()
    val showTowers by viewModel.showTowers.collectAsState()
    val activeMetric by viewModel.selectedHeatmapMetric.collectAsState()
    val currentMetrics by viewModel.liveMetrics.collectAsState()

    var searchQueryText by remember { mutableStateOf("") }
    var exportFormatSelected by remember { mutableStateOf<String?>(null) } // "GeoJSON", "CSV" or null
    var exportContent by remember { mutableStateOf("") }

    var showHeatmapRaw by remember { mutableStateOf(true) }

    val textMeasurer = rememberTextMeasurer()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)) // Beautiful light grey-blue background of page
            .testTag("map_screen")
    ) {
        // High fidelity Top App Bar matching user's "Signal Stats" specification (Centered Title, Menubutton on the right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Signal Stats",
                    color = DeepBlue,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Options",
                tint = Color(0xFF6B7280),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(24.dp)
                    .clickable { }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Dual numeric stats cards side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Stat Card: 2841 cell ID (with indicator bar underneath)
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "2841",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepBlue
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        // Slider-like blue indicator bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE2E8F0)) // track
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f) // 70% filled
                                    .fillMaxHeight()
                                    .background(DeepBlue) // indicator
                            )
                        }
                    }
                }

                // Right Stat Card: networkType indicator (with indicator bar underneath)
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = if (currentMetrics.networkType.isNotEmpty()) currentMetrics.networkType else "LTE",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepBlue
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        // Slider-like blue indicator bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE2E8F0)) // track
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.9f) // 90% filled
                                    .fillMaxHeight()
                                    .background(DeepBlue) // indicator
                            )
                        }
                    }
                }
            }

            // GPS Location Card containing Lat, Lng coordinates, and the Light-Themed Street Map
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Title GPS Location
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "GPS Icon",
                            tint = DeepBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "GPS Location",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkSlate
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Latitude Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF9E9E9E),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Latitude",
                                fontSize = 12.sp,
                                color = Color(0xFF9E9E9E)
                            )
                        }
                        Text(
                            text = "${String.format("%.4f", currentMetrics.latitude)}° N",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkSlate
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Longitude Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF9E9E9E),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Longitude",
                                fontSize = 12.sp,
                                color = Color(0xFF9E9E9E)
                            )
                        }
                        Text(
                            text = "${String.format("%.4f", currentMetrics.longitude)}° E",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkSlate
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stylized Light-Themed Street Map view box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF2EFE9))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    viewModel.updateMapOffset(dragAmount.x, dragAmount.y)
                                }
                            }
                    ) {
                        // High Fidelity Cartographic Canvas
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val canvasWidth = size.width
                            val canvasHeight = size.height

                            val midX = canvasWidth / 2f + mapOffset.first
                            val midY = canvasHeight / 2f + mapOffset.second

                            val degSpan = 0.04
                            val scaleX = (canvasWidth / degSpan) * mapZoom
                            val scaleY = (canvasHeight / degSpan) * mapZoom

                            fun convertCoords(lat: Double, lng: Double): Offset {
                                val x = midX + (lng - viewModel.centerLng) * scaleX
                                val y = midY - (lat - viewModel.centerLat) * scaleY
                                return Offset(x.toFloat(), y.toFloat())
                            }

                            // 1. Draw Land Base (Beige, OpenStreetMap style)
                            drawRect(color = Color(0xFFEBF0E6)) // elegant soft land beige-grey

                            // 2. Draw Park Bodies (Green)
                            val parkColor = Color(0xFFE2F0D9) // pale cartography green
                            drawCircle(
                                color = parkColor,
                                radius = 170f * mapZoom,
                                center = Offset(midX - 110f * mapZoom, midY - 60f * mapZoom)
                            )
                            drawCircle(
                                color = parkColor,
                                radius = 110f * mapZoom,
                                center = Offset(midX + 230f * mapZoom, midY + 130f * mapZoom)
                            )

                            // 3. Draw Water River (Soft Blue Curve)
                            val waterColor = Color(0xFFCCE2EB) // soft map blue
                            drawCircle(
                                color = waterColor,
                                radius = 220f * mapZoom,
                                center = Offset(midX - 260f * mapZoom, midY + 310f * mapZoom)
                            )

                            // 4. Draw Streets grid (Crisp white secondary roads)
                            val secRoadColor = Color(0xFFFFFFFF)
                            val secStroke = 4f * mapZoom

                            // Horizontal grids
                            drawLine(secRoadColor, Offset(0f, midY - 140f * mapZoom), Offset(canvasWidth, midY - 140f * mapZoom), strokeWidth = secStroke)
                            drawLine(secRoadColor, Offset(0f, midY + 80f * mapZoom), Offset(canvasWidth, midY + 80f * mapZoom), strokeWidth = secStroke)
                            drawLine(secRoadColor, Offset(0f, midY + 220f * mapZoom), Offset(canvasWidth, midY + 220f * mapZoom), strokeWidth = secStroke)

                            // Vertical grids
                            drawLine(secRoadColor, Offset(midX - 180f * mapZoom, 0f), Offset(midX - 180f * mapZoom, canvasHeight), strokeWidth = secStroke)
                            drawLine(secRoadColor, Offset(midX + 120f * mapZoom, 0f), Offset(midX + 120f * mapZoom, canvasHeight), strokeWidth = secStroke)
                            drawLine(secRoadColor, Offset(midX - 300f * mapZoom, midY - 200f * mapZoom), Offset(midX + 300f * mapZoom, midY + 100f * mapZoom), strokeWidth = secStroke)

                            // 5. Draw Primary Expressways (Arterial peach/orange paths)
                            val priRoadColor = Color(0xFFFDBA74) // peach/orange OSM highlight
                            val priStrokeWidth = 8f * mapZoom

                            // Main Boulevard running diagonally
                            drawLine(
                                color = priRoadColor,
                                start = Offset(midX - 400f * mapZoom, midY + 180f * mapZoom),
                                end = Offset(midX + 400f * mapZoom, midY - 220f * mapZoom),
                                strokeWidth = priStrokeWidth
                            )

                            // Main Avenue running vertically
                            drawLine(
                                color = priRoadColor,
                                start = Offset(midX, 0f),
                                end = Offset(midX, canvasHeight),
                                strokeWidth = priStrokeWidth
                            )

                            // 6. Draw Street and District names
                            val labelStyle = TextStyle(
                                fontSize = (10f * mapZoom).coerceIn(8f, 14f).sp,
                                color = Color(0xFF6B7280),
                                fontWeight = FontWeight.Bold
                            )

                            drawText(
                                textMeasurer = textMeasurer,
                                text = "Bokoko",
                                style = labelStyle,
                                topLeft = Offset(midX - 220f * mapZoom, midY - 120f * mapZoom)
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = "Maroua Junction",
                                style = labelStyle,
                                topLeft = Offset(midX + 50f * mapZoom, midY - 165f * mapZoom)
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = "Balifamba",
                                style = labelStyle,
                                topLeft = Offset(midX + 180f * mapZoom, midY + 40f * mapZoom)
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = "Bulu Road Street",
                                style = labelStyle,
                                topLeft = Offset(midX - 120f * mapZoom, midY + 140f * mapZoom)
                            )

                            // 7. Overlapping Heatmap Signal Strength sectors (if shown)
                            val centerPos = convertCoords(currentMetrics.latitude, currentMetrics.longitude)
                            if (showHeatmapRaw) {
                                val radius = 50f * mapZoom

                                // Red Sector Circle (Lower left overlap)
                                drawCircle(
                                    color = Color(0x66F19A91), // beautiful light danger red
                                    radius = radius,
                                    center = centerPos + Offset(-25f * mapZoom, 20f * mapZoom)
                                )

                                // Amber Sector Circle (Upper right overlap)
                                drawCircle(
                                    color = Color(0x66FFE082), // beautiful light average orange
                                    radius = radius,
                                    center = centerPos + Offset(25f * mapZoom, -15f * mapZoom)
                                )

                                // Green Sector Circle (Lower/Middle right overlap)
                                drawCircle(
                                    color = Color(0x66A5D6A7), // beautiful light signal green
                                    radius = radius,
                                    center = centerPos + Offset(10f * mapZoom, 15f * mapZoom)
                                )
                            }

                            // 8. Draw Custom green pointer pin pointing down with vector pointing hand indicator
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(centerPos.x, centerPos.y)
                                lineTo(centerPos.x - 14f * mapZoom, centerPos.y - 26f * mapZoom)
                                quadraticTo(centerPos.x - 20f * mapZoom, centerPos.y - 44f * mapZoom, centerPos.x, centerPos.y - 50f * mapZoom)
                                quadraticTo(centerPos.x + 20f * mapZoom, centerPos.y - 44f * mapZoom, centerPos.x + 14f * mapZoom, centerPos.y - 26f * mapZoom)
                                close()
                            }

                            // Fill pin
                            drawPath(
                                path = path,
                                color = Color(0xFF4CAF50) // green fill
                            )
                            // Stroke pin
                            drawPath(
                                path = path,
                                color = Color(0xFF1B5E20), // dark green outline
                                style = Stroke(width = 2.5f * mapZoom)
                            )

                            // Pointing hand white background circle
                            drawCircle(
                                color = Color.White,
                                radius = 9f * mapZoom,
                                center = Offset(centerPos.x, centerPos.y - 32f * mapZoom)
                            )

                            // Hand icon fingers outline (pointing down)
                            val handColor = Color(0xFF1B5E20)
                            val handCenter = Offset(centerPos.x, centerPos.y - 32f * mapZoom)
                            drawCircle(
                                color = handColor,
                                radius = 5f * mapZoom,
                                center = handCenter,
                                style = Stroke(width = 2f * mapZoom)
                            )
                            drawLine(
                                color = handColor,
                                start = handCenter,
                                end = handCenter + Offset(0f, 7f * mapZoom),
                                strokeWidth = 2.5f * mapZoom
                            )
                        }

                        // Map zoom zoom floating controls attached to the map widget
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MapFloatingButtonMini(
                                icon = Icons.Default.Add,
                                onClick = { viewModel.updateMapZoom(1.25f) }
                            )
                            MapFloatingButtonMini(
                                icon = Icons.Default.Remove,
                                onClick = { viewModel.updateMapZoom(0.8f) }
                            )
                            MapFloatingButtonMini(
                                icon = Icons.Default.MyLocation,
                                onClick = { viewModel.resetMapCamera() }
                            )
                        }
                    }
                }
            }

            // Heatmap Coverage Informative Blue Panel
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE2F1F8)) // soft blue background
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info icon",
                        tint = DeepBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Heatmap Coverage",
                            color = DeepBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Displaying real-time signal strength distribution. Green circles represent excellent coverage (> -80dBm), while Amber and Red indicate progressively weaker signal zones identified in your vicinity.",
                            color = DarkSlate,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Central Grey Button: Toggle Heatmap display
            Button(
                onClick = { showHeatmapRaw = !showHeatmapRaw },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8F9397)) // Grey color as in screenshot
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (showHeatmapRaw) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (showHeatmapRaw) "HIDE HEATMAP" else "SHOW HEATMAP",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Collapsible telemetry & developer tools (preserves GeoJSON and CSV features)
            var showDevTools by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDevTools = !showDevTools },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = DeepBlue, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Telemetry & Export Tools",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkSlate
                            )
                        }
                        Icon(
                            imageVector = if (showDevTools) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (showDevTools) {
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQueryText,
                                onValueChange = { searchQueryText = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Search location (e.g. Yaounde)", fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(16.dp)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DeepBlue,
                                    unfocusedBorderColor = Color.LightGray
                                ),
                                textStyle = TextStyle(fontSize = 12.sp)
                            )

                            Button(
                                onClick = { viewModel.loadCoverageData(searchQueryText) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Search", fontSize = 11.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${measurements.size} Survey points",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                modifier = Modifier.weight(1f)
                            )

                            // Export GeoJSON
                            Button(
                                onClick = {
                                    exportFormatSelected = "GeoJSON"
                                    exportContent = viewModel.exportCoverage("geojson")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepBlue),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("GEOJSON", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }

                            // Export CSV
                            Button(
                                onClick = {
                                    exportFormatSelected = "CSV"
                                    exportContent = viewModel.exportCoverage("csv")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SignalGreen),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Default.InsertDriveFile, contentDescription = null, modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("CSV", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricToggleBadge(
                                label = "RSRP",
                                selected = activeMetric == "rsrp",
                                onClick = { viewModel.setHeatmapMetric("rsrp") }
                            )
                            MetricToggleBadge(
                                label = "RSRQ",
                                selected = activeMetric == "rsrq",
                                onClick = { viewModel.setHeatmapMetric("rsrq") }
                            )
                            MetricToggleBadge(
                                label = "SINR",
                                selected = activeMetric == "sinr",
                                onClick = { viewModel.setHeatmapMetric("sinr") }
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            if (measurements.isEmpty()) {
                                IconButton(
                                    onClick = { viewModel.simulateCrowdPoints() },
                                    modifier = Modifier.size(28.dp),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = DeepBlue.copy(alpha = 0.1f)
                                    )
                                ) {
                                    Icon(Icons.Default.AddLocation, contentDescription = null, tint = DeepBlue, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Export Dialog to present the copyable GeoJSON / CSV content
    if (exportFormatSelected != null) {
        AlertDialog(
            onDismissRequest = { exportFormatSelected = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (exportFormatSelected == "GeoJSON") Icons.Default.FileDownload else Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Export Crowdsensed Coverage ($exportFormatSelected)")
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                    Text(
                        text = "The telemetry database has been compiled and is ready for export. Copy the raw payload below:",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = exportContent,
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        readOnly = true,
                        textStyle = TextStyle(fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Black.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.05f)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { exportFormatSelected = null }
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
fun MapFloatingButtonMini(
    icon: ImageVector,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DeepBlue,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun MetricToggleBadge(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) DeepBlue else Color.White)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else DarkSlate
        )
    }
}
