package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.SignalViewModel
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.TealCyan
import com.example.ui.theme.DarkSlate
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(viewModel: SignalViewModel) {
    LaunchedEffect(Unit) {
        delay(2200)
        viewModel.navigateTo("home")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // High-fidelity vector CrowdSenseNet logo (from Amelia's page 9 specification)
            CrowdSenseNetLogo(
                modifier = Modifier
                    .size(180.dp)
                    .padding(bottom = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "CrowdSenseNet",
                color = DarkSlate,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Your phone. Your network. Your map.",
                color = Color(0xFF6B7280),
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.5.sp
            )
        }

        // Small circular progress bar in Deep Royal Blue at the bottom (page 21)
        CircularProgressIndicator(
            color = DeepBlue,
            strokeWidth = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .size(36.dp)
        )
    }
}

@Composable
fun CrowdSenseNetLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        
        // Gradient from Teal/Cyan (#00BCD4) to Deep Royal Blue (#1565C0)
        val gradient = Brush.linearGradient(
            colors = listOf(Color(0xFF00BCD4), Color(0xFF1565C0)),
            start = Offset(w / 2f, h * 0.1f),
            end = Offset(w / 2f, h * 0.9f)
        )
        
        val centerX = w / 2f
        
        // 1. Three concentric signal waves arcing upward above the pin (page 9)
        val waveRadii = listOf(w * 0.16f, w * 0.26f, w * 0.36f)
        val strokeWidth = w * 0.045f
        val arcCenterY = h * 0.44f
        
        waveRadii.forEach { radius ->
            drawArc(
                brush = gradient,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(centerX - radius, arcCenterY - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        
        // 2. Map pin teardrop shape filled with the teal-to-blue gradient
        val pinWidth = w * 0.40f
        val pinHeight = h * 0.48f
        val pinTopY = h * 0.46f
        val pinBottomY = pinTopY + pinHeight
        
        val path = androidx.compose.ui.graphics.Path().apply {
            val topCircleRadius = pinWidth / 2f
            val topCircleCenterY = pinTopY + topCircleRadius
            
            moveTo(centerX, pinBottomY)
            cubicTo(
                centerX - topCircleRadius * 1.05f, pinBottomY - pinHeight * 0.55f,
                centerX - topCircleRadius, topCircleCenterY + topCircleRadius * 0.2f,
                centerX - topCircleRadius, topCircleCenterY
            )
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    left = centerX - topCircleRadius,
                    top = pinTopY,
                    right = centerX + topCircleRadius,
                    bottom = pinTopY + topCircleRadius * 2
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            cubicTo(
                centerX + topCircleRadius, topCircleCenterY + topCircleRadius * 0.2f,
                centerX + topCircleRadius * 1.05f, pinBottomY - pinHeight * 0.55f,
                centerX, pinBottomY
            )
            close()
        }
        
        drawPath(path = path, brush = gradient)
        
        // 3. White inner circle separated from the pin outline
        val innerCircleRadius = pinWidth * 0.34f
        val innerCircleCenterY = pinTopY + pinWidth / 2f
        drawCircle(
            color = Color.White,
            radius = innerCircleRadius,
            center = Offset(centerX, innerCircleCenterY)
        )
        
        // 4. Network mesh connection lines & nodes representing machine learning intelligence
        val r = innerCircleRadius
        val points = listOf(
            Offset(centerX - r * 0.42f, innerCircleCenterY - r * 0.42f),
            Offset(centerX + r * 0.35f, innerCircleCenterY - r * 0.48f),
            Offset(centerX + r * 0.52f, innerCircleCenterY + r * 0.18f),
            Offset(centerX - r * 0.18f, innerCircleCenterY + r * 0.52f),
            Offset(centerX - r * 0.52f, innerCircleCenterY + r * 0.12f),
            Offset(centerX + r * 0.02f, innerCircleCenterY + r * 0.02f) // Center hub node
        )
        
        val lineCol = Color(0xFF1565C0).copy(alpha = 0.3f)
        val meshStrokeWidth = 1.5.dp.toPx()
        
        val centerPt = points[5]
        for (i in 0..4) {
            drawLine(color = lineCol, start = centerPt, end = points[i], strokeWidth = meshStrokeWidth)
            val nextIdx = (i + 1) % 5
            drawLine(color = lineCol, start = points[i], end = points[nextIdx], strokeWidth = meshStrokeWidth)
        }
        
        val navyCol = Color(0xFF1565C0)
        val cyanCol = Color(0xFF00BCD4)
        val nodeRadiusRegular = 3.5.dp.toPx()
        val nodeRadiusCenter = 4.5.dp.toPx()
        
        drawCircle(color = navyCol, radius = nodeRadiusCenter, center = centerPt)
        drawCircle(color = cyanCol, radius = nodeRadiusRegular, center = points[0])
        drawCircle(color = navyCol, radius = nodeRadiusRegular, center = points[1])
        drawCircle(color = cyanCol, radius = nodeRadiusRegular, center = points[2])
        drawCircle(color = navyCol, radius = nodeRadiusRegular, center = points[3])
        drawCircle(color = cyanCol, radius = nodeRadiusRegular, center = points[4])
    }
}
