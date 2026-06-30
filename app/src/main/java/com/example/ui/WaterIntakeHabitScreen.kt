package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun WaterIntakeHabitScreen(
    currentAmount: Int, // in ml
    targetAmount: Int, // in ml
    onAddAmount: (Int) -> Unit,
    onBack: () -> Unit
) {
    val progress = (currentAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
    
    // Wave animation
    val infiniteTransition = rememberInfiniteTransition()
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(1000, easing = FastOutSlowInEasing))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF60A5FA)) // Light blue fresh theme
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Glass Illustration
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(240.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Drop shadow
            Canvas(modifier = Modifier.fillMaxWidth().height(40.dp).offset(x = (-20).dp, y = 10.dp)) {
                drawOval(color = Color(0xFF1D4ED8).copy(alpha = 0.5f))
            }
            // Glass outline back
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glassPath = Path().apply {
                    moveTo(30f, 0f)
                    lineTo(30f, size.height - 30f)
                    quadraticBezierTo(30f, size.height, 60f, size.height)
                    lineTo(size.width - 60f, size.height)
                    quadraticBezierTo(size.width - 30f, size.height, size.width - 30f, size.height - 30f)
                    lineTo(size.width - 30f, 0f)
                }
                drawPath(glassPath, color = Color.White.copy(alpha = 0.2f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8f))
            }

            // Water Fill
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillHeight = size.height * animatedProgress
                val startY = size.height - fillHeight

                val wavePath = Path().apply {
                    moveTo(34f, size.height - 4f)
                    lineTo(34f, startY)
                    
                    val waveLength = size.width
                    val amplitude = 15f
                    val shift = waveOffset * waveLength
                    
                    var x = 34f
                    while (x <= size.width - 34f) {
                        val y = startY + Math.sin(((x + shift) / waveLength) * 2 * Math.PI).toFloat() * amplitude
                        lineTo(x, y)
                        x += 5f
                    }
                    
                    lineTo(size.width - 34f, size.height - 4f)
                    close()
                }
                drawPath(wavePath, color = Color(0xFF3B82F6).copy(alpha = 0.8f))
            }
            
            // Glass outline front
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glassPath = Path().apply {
                    moveTo(30f, 0f)
                    lineTo(30f, size.height - 30f)
                    quadraticBezierTo(30f, size.height, 60f, size.height)
                    lineTo(size.width - 60f, size.height)
                    quadraticBezierTo(size.width - 30f, size.height, size.width - 30f, size.height - 30f)
                    lineTo(size.width - 30f, 0f)
                }
                drawPath(glassPath, color = Color.White.copy(alpha = 0.7f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8f))
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text("Drink water", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Stay moisturized", fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f))

        Spacer(modifier = Modifier.height(40.dp))

        // Progress Details
        Text("${currentAmount}ml / ${targetAmount}ml", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
        Text("${(progress * 100).toInt()}% Completed", fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f))

        Spacer(modifier = Modifier.weight(1f))

        // Quick Adds
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 30.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val amounts = listOf(100, 200, 250, 500)
            amounts.forEach { amt ->
                Button(
                    onClick = { onAddAmount(amt) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+${amt}ml", color = Color(0xFF1D4ED8), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
