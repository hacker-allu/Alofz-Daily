package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Task
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AIFocusSessionDialog(
    task: Task,
    viewModel: AppViewModel,
    onClose: () -> Unit
) {
    var aiResponse by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var secondsElapsed by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000)
            secondsElapsed++
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        val prompt = """
            You are an AI Focus Coach. 
            The user is starting a focus session for this task: '${task.title}' 
            Generate a brief Focus Plan with:
            Estimated Time: (e.g. 45 Minutes)
            Goal: (e.g. Complete Assignment Draft)
            Completion Prediction: (e.g. On Track)
            Provide a short motivating sentence.
        """.trimIndent()
        viewModel.queryGeminiAI(prompt, "") { response ->
            aiResponse = response
            isLoading = false
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(Color(0xFF1E1B4B), Color(0xFF0F172A))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.systemBars)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Focus Session", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Text(task.title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFFA78BFA), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(modifier = Modifier.height(48.dp))
                    
                    val hours = secondsElapsed / 3600
                    val minutes = (secondsElapsed % 3600) / 60
                    val seconds = secondsElapsed % 60
                    val timeString = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                    
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(240.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { (secondsElapsed % 60) / 60f },
                            modifier = Modifier.fillMaxSize(),
                            color = Color(0xFF8B5CF6),
                            trackColor = Color(0xFF312E81),
                            strokeWidth = 8.dp,
                        )
                        Text(timeString, fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Button(
                        onClick = { isRunning = !isRunning },
                        modifier = Modifier
                            .height(48.dp)
                            .width(160.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) Color(0xFFEAB308) else Color(0xFF8B5CF6))
                    ) {
                        Text(if (isRunning) "Pause" else "Resume", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Box(modifier = Modifier.weight(1f)) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color(0xFFA78BFA), modifier = Modifier.size(32.dp).align(Alignment.Center))
                        } else if (aiResponse != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF312E81).copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth().fillMaxHeight()
                            ) {
                                Column(modifier = Modifier
                                    .padding(20.dp)
                                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = "AI", tint = Color(0xFFA78BFA), modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("AI Coach", color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(getMarkdownAnnotatedString(aiResponse!!), color = Color(0xFFE2E8F0), fontSize = 15.sp, lineHeight = 22.sp)
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = {
                            viewModel.editTask(task.copy(isCompleted = true))
                            onClose()
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Complete Task", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
