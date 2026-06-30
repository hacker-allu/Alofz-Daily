package com.example.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Task
import com.example.data.Event
import com.example.data.Note
import com.example.data.Transaction
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlannerTabContent(viewModel: AppViewModel) {
    PlannerContent(viewModel = viewModel, isCorporate = false)
}

@Composable
fun CorporatePlannerScreen(viewModel: AppViewModel) {
    PlannerContent(viewModel = viewModel, isCorporate = true)
}

@Composable
fun PlannerContent(viewModel: AppViewModel, isCorporate: Boolean) {
    val tasks by viewModel.tasks.collectAsState()
    val events by viewModel.events.collectAsState()
    var aiResponse by remember { mutableStateOf<String?>(null) }
    var aiResponseTitle by remember { mutableStateOf("Today's Plan") }
    var isLoading by remember { mutableStateOf(false) }
    var userQuery by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                userQuery = matches[0]
            }
        }
    }

    var apiError by remember { mutableStateOf(false) }

    val textColor = if (isCorporate) Color(0xFF1E293B) else ArtistInk
    val bgColor = if (isCorporate) Color(0xFFF8FAFC) else Color.Transparent

    fun fetchAIPlan() {
        if (isLoading) return
        aiResponseTitle = "Today's Plan"
        isLoading = true
        apiError = false
        val prompt = """
            You are a highly advanced AI Productivity Engine known as the "Last-Minute Life Saver".
            Your job is to protect the user from missing deadlines, prioritize their workload, and build an actionable plan.
            
            Review the user's active tasks, completed tasks, and upcoming events.
            
            IMPORTANT: DO NOT use markdown tables. Use simple text, bullet points, bold, and italic formatting only.
            
            Generate a detailed response in simple markdown following this EXACT structure:
            
            ## 🎯 Today's Plan
            Provide a summary of the day: Total high priority tasks, events, and estimated focus time required.
            
            ## 🚨 Deadline Protection Mode
            Identify any tasks due soon. If there are none, simply say "All deadlines are protected."
            If a deadline is approaching, generate a short "Rescue Plan" with estimated times for sub-steps to complete it successfully.
            
            ## ⏳ Smart Time Blocking
            Suggest a highly efficient time-blocked schedule for today incorporating their tasks, events, and habits.
            
            ## 🤖 AI Agenda Assistant
            Suggest the EXACT NEXT ACTION the user should take right now to maximize productivity and avoid falling behind.
            
            ## 🧠 AI Habit Coaching
            Analyze their habit completions and give one powerful, data-driven insight or tip for improvement.
        """.trimIndent()
        
        val activeTasks = tasks.filter { !it.isCompleted }.joinToString("\n") { 
            "- ${it.title} (Due: ${it.dueDate} ${it.dueTime}, Tag: ${it.priorityTag}, Habit: ${it.isHabit})" 
        }
        val completedTasks = tasks.filter { it.isCompleted }.joinToString("\n") { 
            "- ${it.title} (Habit: ${it.isHabit})" 
        }
        val upcomingEvents = events.joinToString("\n") { 
            "- ${it.title} on ${it.eventDate} at ${it.timeText} for ${it.durationMinutes}m" 
        }
        val textToProcess = "Active Tasks/Habits:\n$activeTasks\n\nCompleted Tasks/Habits:\n$completedTasks\n\nEvents:\n$upcomingEvents"
        
        viewModel.queryGeminiAI(prompt, textToProcess) { response ->
            if (response.isBlank() || response.contains("Rate exceeded") || response.contains("Failed") || response.contains("Error")) {
                apiError = true
                aiResponse = response
            } else {
                aiResponse = response
            }
            isLoading = false
        }
    }

    fun askAI(query: String) {
        if (query.isBlank() || isLoading) return
        aiResponseTitle = "AI Assistant Response"
        isLoading = true
        apiError = false
        val activeTasks = tasks.filter { !it.isCompleted }.joinToString("\n") { 
            "- ${it.title} (Due: ${it.dueDate} ${it.dueTime}, Tag: ${it.priorityTag}, Habit: ${it.isHabit})" 
        }
        val upcomingEvents = events.joinToString("\n") { 
            "- ${it.title} on ${it.eventDate} at ${it.timeText} for ${it.durationMinutes}m" 
        }
        val prompt = "You are an AI Productivity Assistant. The user asks: $query\n\nUser's Data:\nTasks:\n$activeTasks\nEvents:\n$upcomingEvents\n\nRespond to the user's query clearly and concisely using Markdown. DO NOT use markdown tables. Use simple bullet points, bold, and italic text. If they ask for a schedule plan or study plan, generate a detailed step-by-step timeline."
        
        viewModel.queryGeminiAI(prompt, "Please analyze the provided data.") { response ->
            if (response.isBlank() || response.contains("Rate exceeded") || response.contains("Failed") || response.contains("Error")) {
                apiError = true
                aiResponse = response
            } else {
                aiResponse = response
            }
            isLoading = false
            userQuery = ""
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        if (aiResponse == null && !isLoading && !apiError) {
            fetchAIPlan()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "AI Planner 🧠",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "The Last-Minute Life Saver",
                fontSize = 16.sp,
                color = if (isCorporate) Color(0xFF64748B) else ArtistPlum
            )
        }

        // Custom Query Input & Action Chips
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Quick Action Chips
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { askAI("Generate a detailed schedule plan for today based on my tasks and events.") },
                            label = { Text("📅 Schedule Plan") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { askAI("Create a detailed study chapter and study plan from my tasks.") },
                            label = { Text("📚 Study Plan") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                val intent = android.content.Intent(android.content.Intent.ACTION_INSERT)
                                    .setData(android.provider.CalendarContract.Events.CONTENT_URI)
                                    .putExtra(android.provider.CalendarContract.Events.TITLE, "Study Plan / Schedule")
                                context.startActivity(intent)
                            },
                            label = { Text("🗓️ Add to Calendar") }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Text Input
                OutlinedTextField(
                    value = userQuery,
                    onValueChange = { userQuery = it },
                    placeholder = { Text("Ask the AI planner...", fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = ArtistPlum,
                        unfocusedBorderColor = textColor.copy(alpha = 0.2f),
                        focusedContainerColor = bgColor,
                        unfocusedContainerColor = bgColor
                    ),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask AI Planner...")
                                    }
                                    try {
                                        speechRecognizerLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        // Ignore
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = "Voice Input", tint = ArtistPlum)
                            }
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(40.dp)
                                    .background(
                                        color = if (userQuery.isNotBlank() && !isLoading) ArtistPlum else Color.LightGray.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .clickable(enabled = userQuery.isNotBlank() && !isLoading) {
                                        askAI(userQuery)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }

        item {
            if (isLoading) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if(isCorporate) Color.White else Color(0xFFFDF4FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "loading")
                        val alpha by infiniteTransition.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 1f,
                            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                animation = androidx.compose.animation.core.tween(800),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                            ),
                            label = "alpha"
                        )
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Loading",
                            tint = ArtistPlum.copy(alpha = alpha),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("AI is thinking...", color = textColor.copy(alpha = alpha), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            } else if (apiError) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Error", tint = Color(0xFFDC2626), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("AI analysis unavailable.", color = Color(0xFF991B1B), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            aiResponse ?: "Unable to reach the Gemini AI. If this persists, please ensure your device has internet access and your API Key is configured properly.",
                            color = Color(0xFFB91C1C),
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { fetchAIPlan() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                        ) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            } else if (aiResponse != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if(isCorporate) Color.White else Color(0xFFFDF4FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = "AI", tint = CoralPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(aiResponseTitle, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textColor)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(getMarkdownAnnotatedString(aiResponse!!), color = textColor, fontSize = 15.sp)
                    }
                }
            }
        }
        
        // High risk tasks detector
        item {
            val pendingTasks = tasks.filter { !it.isCompleted }
            val now = Date()
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
            
            val highRiskTasks = pendingTasks.filter { task ->
                if (task.dueDate.isNotBlank() && task.dueTime.isNotBlank()) {
                    try {
                        val taskDate = dateFormat.parse("${task.dueDate} ${task.dueTime}")
                        if (taskDate != null) {
                            val diffHours = (taskDate.time - now.time) / (1000 * 60 * 60)
                            diffHours in 0..24 // Due within 24 hours
                        } else false
                    } catch (e: Exception) { false }
                } else false
            }

            if (highRiskTasks.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = "Warning", tint = Color(0xFFDC2626))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("⚠️ High Risk Tasks", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF991B1B))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        highRiskTasks.forEach { task ->
                            Text("• ${task.title} (Due: ${task.dueDate} ${task.dueTime})", color = Color(0xFF7F1D1D), fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = textColor.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Analytics & Insights",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            AdvancedAnalyticsDashboard(tasks = tasks, scrollable = false)
        }
    }
}
