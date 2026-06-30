package com.example.ui

import kotlinx.coroutines.*

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.theme.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester

// Helper function to format selected text with markdown/HTML syntax
fun applySyntaxToSelection(value: TextFieldValue, prefix: String, suffix: String): TextFieldValue {
    val text = value.text
    val selection = value.selection
    val start = selection.min
    val end = selection.max
    
    val before = text.substring(0, start)
    val selectedText = text.substring(start, end)
    val after = text.substring(end)
    
    val newText = before + prefix + selectedText + suffix + after
    val newSelectionStart = start + prefix.length
    val newSelectionEnd = newSelectionStart + selectedText.length
    
    return TextFieldValue(
        text = newText,
        selection = TextRange(newSelectionStart, newSelectionEnd)
    )
}

fun convertUriToBase64(context: android.content.Context, uri: android.net.Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val attachmentsDir = java.io.File(context.filesDir, "attachments")
        if (!attachmentsDir.exists()) {
            attachmentsDir.mkdirs()
        }
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val extension = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("gif") -> "gif"
            mimeType.contains("pdf") -> "pdf"
            else -> "jpg"
        }
        val file = java.io.File(attachmentsDir, "attach_${System.currentTimeMillis()}.$extension")
        java.io.FileOutputStream(file).use { output ->
            inputStream.use { input ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun getMarkdownAnnotatedString(rawContent: String): androidx.compose.ui.text.AnnotatedString {
    val content = rawContent.replace(Regex("(?m)^\\s*[-*]\\s+"), "• ")
    return androidx.compose.ui.text.buildAnnotatedString {
        append(content)
        
        // 1. Match Bold: **text**
        var lastIdx = 0
        while (true) {
            val start = content.indexOf("**", lastIdx)
            if (start == -1) break
            val end = content.indexOf("**", start + 2)
            if (end == -1) break
            
            // Faint Markdown tags (styled transparent so they are practically invisible in instant formatting mode)
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                start,
                start + 2
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold),
                start + 2,
                end
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                end,
                end + 2
            )
            lastIdx = end + 2
        }
        
        // 2. Match Italic: _text_
        lastIdx = 0
        while (true) {
            val start = content.indexOf("_", lastIdx)
            if (start == -1) break
            val end = content.indexOf("_", start + 1)
            if (end == -1) break
            
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                start,
                start + 1
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                start + 1,
                end
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                end,
                end + 1
            )
            lastIdx = end + 1
        }
        
        // 3. Match Strikethrough: ~~text~~
        lastIdx = 0
        while (true) {
            val start = content.indexOf("~~", lastIdx)
            if (start == -1) break
            val end = content.indexOf("~~", start + 2)
            if (end == -1) break
            
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                start,
                start + 2
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough),
                start + 2,
                end
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                end,
                end + 2
            )
            lastIdx = end + 2
        }
        
        // 4. Match Underline: ~text~ (avoid conflict with strikethrough ~~)
        lastIdx = 0
        while (true) {
            val start = content.indexOf("~", lastIdx)
            if (start == -1) break
            if (start + 1 < content.length && content[start + 1] == '~') {
                lastIdx = start + 2
                continue
            }
            val end = content.indexOf("~", start + 1)
            if (end == -1) break
            if (end + 1 < content.length && content[end + 1] == '~') {
                lastIdx = end + 2
                continue
            }
            
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                start,
                start + 1
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                start + 1,
                end
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                end,
                end + 1
            )
            lastIdx = end + 1
        }
        
        // 5. Match Monospace Code: `text`
        lastIdx = 0
        while (true) {
            val start = content.indexOf("`", lastIdx)
            if (start == -1) break
            val end = content.indexOf("`", start + 1)
            if (end == -1) break
            
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                start,
                start + 1
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = Color(0xFFF2F0E9),
                    color = Color(0xFF5D4037)
                ),
                start + 1,
                end
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                end,
                end + 1
            )
            lastIdx = end + 1
        }
        
        // 6. Match Headings (##, ###)
        val lines = content.split('\n')
        var currentOffset = 0
        for (line in lines) {
            if (line.startsWith("### ")) {
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                    currentOffset,
                    currentOffset + 4
                )
                addStyle(
                    androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    currentOffset + 4,
                    currentOffset + line.length
                )
            } else if (line.startsWith("## ")) {
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                    currentOffset,
                    currentOffset + 3
                )
                addStyle(
                    androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    currentOffset + 3,
                    currentOffset + line.length
                )
            } else if (line.startsWith("# ")) {
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Color.Transparent, fontSize = 0.sp),
                    currentOffset,
                    currentOffset + 2
                )
                addStyle(
                    androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
                    currentOffset + 2,
                    currentOffset + line.length
                )
            }
            currentOffset += line.length + 1 // +1 for the newline character
        }
    }
}

class MarkdownVisualTransformation : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val formatted = getMarkdownAnnotatedString(text.text)
        return androidx.compose.ui.text.input.TransformedText(formatted, androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}


@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AlofzDailyApp(viewModel: AppViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val events by viewModel.events.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val deletedItems by viewModel.deletedItems.collectAsState()

    val totalBalance by viewModel.totalBalance.collectAsState()
    val totalIncome by viewModel.totalIncome.collectAsState()
    val totalExpense by viewModel.totalExpense.collectAsState()

    val haptic = LocalHapticFeedback.current

    // Dialog flags
    var showAddTask by remember { mutableStateOf(false) }
    var showAddHabit by remember { mutableStateOf(false) }
    var showAddEvent by remember { mutableStateOf(false) }
    var showAddNote by remember { mutableStateOf(false) }
    var activeFocusSessionTask: Task? by remember { mutableStateOf(null) }
    var showAddMoney by remember { mutableStateOf(false) }
    var isIncomeOnAddMoneyDialog by remember { mutableStateOf(false) }
    var expandedNote by remember { mutableStateOf<Note?>(null) }
    var showConfirmOAuthDialog by remember { mutableStateOf(false) }
    var showProfileSettings by remember { mutableStateOf(false) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }
    var eventToEdit by remember { mutableStateOf<Event?>(null) }
    var initialEventHour by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(viewModel.taskToEdit.collectAsState().value) {
        val vmTask = viewModel.taskToEdit.value
        if (vmTask != null) {
            taskToEdit = vmTask
            viewModel.taskToEdit.value = null
        }
    }

    LaunchedEffect(viewModel.eventToEdit.collectAsState().value) {
        val vmEvent = viewModel.eventToEdit.value
        if (vmEvent != null) {
            eventToEdit = vmEvent
            showAddEvent = true
            viewModel.eventToEdit.value = null
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val recoverableAuthLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val account = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(context)
            if (account != null) {
                // Retry sync now that auth is granted
                viewModel.syncWithGoogleAccount(account) { _ -> }
            }
        }
    }

    val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { _ -> }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val isGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!isGranted) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val googleSignInLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
                if (account != null) {
                    viewModel.syncWithGoogleAccount(account) { intent ->
                        recoverableAuthLauncher.launch(intent)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModel.syncErrorMessage.value = "Google Sign-In failed."
            }
        }
    }
    
    // Automatically sync in background if already signed in
    LaunchedEffect(Unit) {
        val lastSignedInAccount = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(context)
        if (lastSignedInAccount != null && com.google.android.gms.auth.api.signin.GoogleSignIn.hasPermissions(lastSignedInAccount, com.google.android.gms.common.api.Scope("https://www.googleapis.com/auth/calendar"))) {
            viewModel.syncWithGoogleAccount(lastSignedInAccount) { intent ->
                // Ignore recoverable auth silently on startup
            }
        }
        
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            viewModel.syncWithDeviceCalendar()
        }
    }

    val triggerLedgerIncome by viewModel.triggerLedgerIncomeDialog.collectAsState()
    val triggerLedgerExpense by viewModel.triggerLedgerExpenseDialog.collectAsState()
    val triggerAddTask by viewModel.triggerAddTaskDialog.collectAsState()

    LaunchedEffect(triggerLedgerIncome, triggerLedgerExpense, triggerAddTask, viewModel.triggerAddHabitDialog.collectAsState().value, viewModel.triggerAddNoteDialog.collectAsState().value, viewModel.triggerAddEventDialog.collectAsState().value) {
        if (triggerLedgerIncome) {
            isIncomeOnAddMoneyDialog = true
            showAddMoney = true
            viewModel.triggerLedgerIncomeDialog.value = false
        } else if (triggerLedgerExpense) {
            isIncomeOnAddMoneyDialog = false
            showAddMoney = true
            viewModel.triggerLedgerExpenseDialog.value = false
        } else if (triggerAddTask) {
            showAddTask = true
            viewModel.triggerAddTaskDialog.value = false
        } else if (viewModel.triggerAddHabitDialog.value) {
            showAddHabit = true
            viewModel.triggerAddHabitDialog.value = false
        } else if (viewModel.triggerAddEventDialog.value) {
            showAddEvent = true
            viewModel.triggerAddEventDialog.value = false
        } else if (viewModel.triggerAddNoteDialog.value) {
            showAddNote = true
            viewModel.triggerAddNoteDialog.value = false
        }
    }

    val googleEmail by viewModel.googleAccountEmail.collectAsState()
    val lastSyncTime by viewModel.lastSyncTime.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    var dragOffsetY by remember { mutableStateOf(0f) }
    val maxDrag = 350f
    val animatedDragOffsetY by animateFloatAsState(
        targetValue = if (isSyncing) 150f else dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

    val nestedScrollConnection = remember(isSyncing) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isSyncing) return Offset.Zero
                if (available.y < 0f && dragOffsetY > 0f) {
                    val proposed = dragOffsetY + available.y * 0.45f
                    return if (proposed < 0f) {
                        val consumed = -dragOffsetY / 0.45f
                        dragOffsetY = 0f
                        Offset(0f, consumed)
                    } else {
                        dragOffsetY = proposed
                        Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (isSyncing) return Offset.Zero
                if (available.y > 0f) {
                    val proposed = (dragOffsetY + available.y * 0.45f).coerceAtMost(maxDrag)
                    dragOffsetY = proposed
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isSyncing && dragOffsetY > 160f) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.forceSyncNow()
                }
                dragOffsetY = 0f
                return Velocity.Zero
            }
        }
    }
    val cloudSyncCode by viewModel.cloudSyncCode.collectAsState()
    val firebaseDatabaseUrl by viewModel.firebaseDatabaseUrl.collectAsState()
    val firebaseSyncPath by viewModel.firebaseSyncPath.collectAsState()
    val firebaseAuthSecret by viewModel.firebaseAuthSecret.collectAsState()
    val syncErrorMessage by viewModel.syncErrorMessage.collectAsState()
    val syncSuccessAlert by viewModel.syncSuccessAlert.collectAsState()

    // Collect customization states from ViewModel
    val userName by viewModel.userName.collectAsState()
    val avatarText by viewModel.avatarText.collectAsState()
    val profileImageUri by viewModel.profileImageUri.collectAsState()
    val isPriorityTagVisible by viewModel.isPriorityTagVisible.collectAsState()
    val isCategoryPillVisible by viewModel.isCategoryPillVisible.collectAsState()
    val isCloudBackupVisible by viewModel.isCloudBackupVisible.collectAsState()
    val isHabitStreakVisible by viewModel.isHabitStreakVisible.collectAsState()
    val appCurrency by viewModel.appCurrency.collectAsState()
    val appThemeMode by viewModel.appThemeMode.collectAsState()
    val appDesignStyle by viewModel.appDesignStyle.collectAsState()
    val isTasksTabVisible by viewModel.isTasksTabVisible.collectAsState()
    val isCalendarTabVisible by viewModel.isCalendarTabVisible.collectAsState()
    val isHabitsTabVisible by viewModel.isHabitsTabVisible.collectAsState()
    val isNotesTabVisible by viewModel.isNotesTabVisible.collectAsState()
    val isMoneyTabVisible by viewModel.isMoneyTabVisible.collectAsState()
    val isInsightsTabVisible by viewModel.isInsightsTabVisible.collectAsState()
    val isPlannerTabVisible by viewModel.isPlannerTabVisible.collectAsState()

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        val actualBg = ArtistBg
        val isDarkTheme = appThemeMode == "Cyber Neon" || appThemeMode == "Gothic Velvet"
        LaunchedEffect(appThemeMode, actualBg) {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                window.statusBarColor = actualBg.toArgb()
                window.navigationBarColor = actualBg.toArgb()
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDarkTheme
                insetsController.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    // Synchronize global custom colors with current theme preference Reactively
    LaunchedEffect(appThemeMode) {
        when (appThemeMode) {
            "Ocean Breeze" -> {
                ArtistBg = Color(0xFFF0F4F8)
                ArtistInk = Color(0xFF101725)
                ArtistPlum = Color(0xFF2D5A7B)
                ArtistSlate = Color(0xFF4A5568)
                ArtistBorder = Color(0xFFD9E2EC)
                ArtistSurface = Color(0xFFE1EBF5)
                ArtistPink = Color(0xFFD2EBF7)
                ArtistPinkAccent = Color(0xFF99D1ED)
                ArtistLavender = Color(0xFFDBEAFE)
                ArtistLavenderAccent = Color(0xFF93C5FD)
                ArtistActiveText = Color(0xFF1E3A8A)
            }
            "Forest Jade" -> {
                ArtistBg = Color(0xFFF3F7F4)
                ArtistInk = Color(0xFF121B14)
                ArtistPlum = Color(0xFF386641)
                ArtistSlate = Color(0xFF4C5E51)
                ArtistBorder = Color(0xFFDBE5DF)
                ArtistSurface = Color(0xFFE6EFEA)
                ArtistPink = Color(0xFFF1FAEE)
                ArtistPinkAccent = Color(0xFFA8DADC)
                ArtistLavender = Color(0xFFD8F3DC)
                ArtistLavenderAccent = Color(0xFF74C69D)
                ArtistActiveText = Color(0xFF1B4332)
            }
            "Sunset Clay" -> {
                ArtistBg = Color(0xFFFAF5F0)
                ArtistInk = Color(0xFF2B1610)
                ArtistPlum = Color(0xFFBC4749)
                ArtistSlate = Color(0xFF6B5854)
                ArtistBorder = Color(0xFFF0E3DF)
                ArtistSurface = Color(0xFFF7ECE8)
                ArtistPink = Color(0xFFFCEADE)
                ArtistPinkAccent = Color(0xFFF4A261)
                ArtistLavender = Color(0xFFF8EDEB)
                ArtistLavenderAccent = Color(0xFFFCD5CE)
                ArtistActiveText = Color(0xFF6A040F)
            }
            "Cyber Neon" -> {
                ArtistBg = Color(0xFF0F0E17)
                ArtistInk = Color(0xFFFFFFFE)
                ArtistPlum = Color(0xFFFF8906)
                ArtistSlate = Color(0xFFA7A9BE)
                ArtistBorder = Color(0xFF2E2F3E)
                ArtistSurface = Color(0xFF222129)
                ArtistPink = Color(0xFFF25F4C)
                ArtistPinkAccent = Color(0xFFE53170)
                ArtistLavender = Color(0xFF90B4CE)
                ArtistLavenderAccent = Color(0xFF3DA9FC)
                ArtistActiveText = Color(0xFFFF8906)
            }
            "Corporate Slate" -> {
                ArtistBg = Color(0xFFF4F6F9)
                ArtistInk = Color(0xFF1E293B)
                ArtistPlum = Color(0xFF0F172A)
                ArtistSlate = Color(0xFF475569)
                ArtistBorder = Color(0xFFE2E8F0)
                ArtistSurface = Color(0xFFFFFFFF)
                ArtistPink = Color(0xFFEFF6FF)
                ArtistPinkAccent = Color(0xFFBFDBFE)
                ArtistLavender = Color(0xFFF1F5F9)
                ArtistLavenderAccent = Color(0xFF94A3B8)
                ArtistActiveText = Color(0xFF2563EB)
            }
            "Gothic Velvet" -> {
                ArtistBg = Color(0xFF16121E)
                ArtistInk = Color(0xFFF2E9FC)
                ArtistPlum = Color(0xFFBB86FC)
                ArtistSlate = Color(0xFF9A8F9E)
                ArtistBorder = Color(0xFF381E72)
                ArtistSurface = Color(0xFF231A33)
                ArtistPink = Color(0xFFCF6679)
                ArtistPinkAccent = Color(0xFFFF5252)
                ArtistLavender = Color(0xFFD7C4FF)
                ArtistLavenderAccent = Color(0xFFB0FFB9)
                ArtistActiveText = Color(0xFFE8DEF8)
            }
            else -> { // "Warm Plum" - default
                ArtistBg = Color(0xFFFCF8F6)
                ArtistInk = Color(0xFF1D1B1E)
                ArtistPlum = Color(0xFF6E5468)
                ArtistSlate = Color(0xFF49454F)
                ArtistBorder = Color(0xFFE7E0EC)
                ArtistSurface = Color(0xFFF3EDF7)
                ArtistPink = Color(0xFFFFD8E4)
                ArtistPinkAccent = Color(0xFFFFB2C5)
                ArtistLavender = Color(0xFFE8DEF8)
                ArtistLavenderAccent = Color(0xFFD0BCFF)
                ArtistActiveText = Color(0xFF21005D)
            }
        }
    }

    // Task stats for "Alofz" Cloud Expression
    val completedCount = tasks.count { it.isCompleted }
    val totalCount = tasks.size
    val cloudProgress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    val parentTodayStr = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()) }
    val taskListState = rememberLazyListState()
    val parentTodayTasks = remember(tasks, parentTodayStr) {
        tasks.filter { 
            val isDueTodayOrOverdue = it.dueDate.isNotEmpty() && it.dueDate <= parentTodayStr
            isDueTodayOrOverdue && !it.isCompleted && !it.isPlannerItem
        }
    }

    // Interactive Motivation Box Quote Picker
    val motivatorQuote = remember(completedCount, totalCount) {
        when {
            totalCount == 0 -> "Let's add some cozy goals for today! 🐾"
            completedCount == totalCount -> "INCREDIBLE! Alofz is super proud of you! 🎉"
            cloudProgress >= 0.5f -> "More than halfway! Keep bouncing along! 🍯"
            else -> "One small step at a time, you've got this! ☕"
        }
    }

    val quoteToDisplay = remember(syncSuccessAlert, syncErrorMessage, parentTodayTasks, motivatorQuote) {
        when {
            syncSuccessAlert != null -> "✅ $syncSuccessAlert"
            syncErrorMessage != null -> "⚠️ $syncErrorMessage"
            parentTodayTasks.isNotEmpty() -> {
                if (parentTodayTasks.size > 1) {
                    "⏰ Cosy Alert: \"${parentTodayTasks.first().title}\" & ${parentTodayTasks.size - 1} more are awaiting you! 🌸"
                } else {
                    "⏰ Cosy Alert: \"${parentTodayTasks.first().title}\" is awaiting you! 🌸"
                }
            }
            else -> motivatorQuote
        }
    }


    if (appDesignStyle == "Professional Material 3" && false) {
        CorporateSlateAppUI(
            viewModel = viewModel,
            currentTab = currentTab,
            tasks = tasks,
            events = events,
            notes = notes,
            transactions = transactions,
            totalBalance = totalBalance,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            haptic = haptic,
            appCurrency = appCurrency,
            userName = userName,
            avatarText = avatarText,
            profileImageUri = profileImageUri,
            completedCount = completedCount,
            totalCount = totalCount,
            cloudProgress = cloudProgress,
            lastSyncTime = lastSyncTime,
            isSyncing = isSyncing,
            onAddTaskClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showAddTask = true
            },
            onAddEventClick = { showAddEvent = true },
            onEditEventClick = { event ->
                eventToEdit = event
                showAddEvent = true
            },
            onAddNoteClick = { showAddNote = true },
            onAddMoneyClick = { showAddMoney = true },
            onEditTask = { taskToEdit = it },
            onProfileSettingsClick = { showProfileSettings = true }
        )
    } else {
        Scaffold(
            modifier = Modifier
                .fillMaxSize(),
            containerColor = ArtistBg,
            topBar = {
                Surface(
                    color = ArtistBg,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.clickable(
                                    interactionSource = null,
                                    indication = null,
                                    onClick = { viewModel.forceSyncNow() }
                                )
                            ) {
                                Text(
                                    text = "Alofz Daily",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = ArtistPlum,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(start = 2.dp, top = 2.dp)
                                        .height(3.dp)
                                        .width(40.dp)
                                        .background(ArtistPink, RoundedCornerShape(1.5.dp))
                                )
                            }
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    val istZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
                                    val cal = java.util.Calendar.getInstance(istZone)
                                    val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                                    val greeting = when (hour) {
                                        in 5..11 -> "Good Morning,"
                                        in 12..16 -> "Good Afternoon,"
                                        in 17..20 -> "Good Evening,"
                                        else -> "Good Night,"
                                    }
                                    
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = ArtistSlate
                                        )
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = userName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = ArtistInk
                                            )
                                        )
                                        if (isSyncing) {
                                            androidx.compose.material3.CircularProgressIndicator(
                                                modifier = Modifier.size(10.dp),
                                                strokeWidth = 2.dp,
                                                color = ArtistInk
                                            )
                                        }
                                    }
                                }

                                // Premium monogram avatar frame
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ArtistSurface)
                                        .border(1.dp, ArtistBorder, CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showProfileSettings = true
                                        }
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(ArtistBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (profileImageUri.isNotEmpty()) {
                                            coil.compose.AsyncImage(
                                                model = profileImageUri,
                                                contentDescription = "Profile Photo",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                        } else {
                                            Text(
                                                text = avatarText,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ArtistInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAiAssistant = true },
                    containerColor = ArtistLavenderAccent,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant")
                }
            },
            bottomBar = {
                // "Artistic Flair" custom bottom navigation bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 0.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = ArtistBg,
                        tonalElevation = 6.dp,
                        border = BorderStroke(1.dp, ArtistBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tabs = mutableListOf<NavigationTab>().apply {
                                if (isTasksTabVisible) add(NavigationTab("Tasks", "📝", ArtistLavender))
                                if (isCalendarTabVisible) add(NavigationTab("Calendar", "📅", ArtistLavender))
                                if (isHabitsTabVisible) add(NavigationTab("Habits", "🔁", ArtistLavender))
                                if (isNotesTabVisible) add(NavigationTab("Notes", "✍️", ArtistLavender))
                                if (isMoneyTabVisible) add(NavigationTab("Money", "💰", ArtistLavender))
                                if (isPlannerTabVisible) add(NavigationTab("Planner", "🧠", ArtistLavender))
                            }

                            tabs.forEach { tab ->
                                val isSelected = currentTab == tab.title
                                // Cute spring color interpolation for active tab pill
                                val animatedColor by animateColorAsState(
                                    targetValue = if (isSelected) tab.color else Color.Transparent,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                )
                                val animatedScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.15f else 0.90f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                                )
                                val animatedRotation by animateFloatAsState(
                                    targetValue = if (isSelected) -8f else 0f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy)
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .scale(animatedScale)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(animatedColor)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.setTab(tab.title)
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = tab.emoji,
                                            fontSize = 22.sp,
                                            modifier = Modifier
                                                .graphicsLayer(
                                                    rotationZ = animatedRotation,
                                                    scaleX = if (isSelected) 1.1f else 1.0f,
                                                    scaleY = if (isSelected) 1.1f else 1.0f
                                                )
                                                .padding(bottom = 2.dp)
                                        )
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                                color = if (isSelected) ArtistActiveText else ArtistSlate.copy(alpha = 0.55f)
                                            ),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                // Dynamic Priorities Card Styled as the Artistic pink section (only shown in Tasks tab as requested!)
                val isProgressBarVisible by remember {
                    derivedStateOf {
                        currentTab == "Tasks" && taskListState.firstVisibleItemIndex == 0 && taskListState.firstVisibleItemScrollOffset < 50
                    }
                }
                AnimatedVisibility(
                    visible = isProgressBarVisible,
                    enter = expandVertically(animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)) + fadeIn(animationSpec = tween(300)),
                    exit = shrinkVertically(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)) + fadeOut(animationSpec = tween(300))
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = ArtistPink,
                        border = BorderStroke(1.5.dp, ArtistPinkAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1.2f)) {
                                AlofzCloudProgression(cloudProgress)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1.8f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color.White.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "PRIORITY TASK",
                                            color = ArtistSlate,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${completedCount.toString().padStart(2, '0')} / ${totalCount.toString().padStart(2, '0')}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ArtistSlate
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                val hasSyncAlert = syncSuccessAlert != null || syncErrorMessage != null
                                val quoteColor = when {
                                    syncSuccessAlert != null -> Color(0xFF2E7D32)
                                    syncErrorMessage != null -> Color(0xFFC62828)
                                    parentTodayTasks.isNotEmpty() -> ArtistPlum
                                    else -> ArtistInk
                                }
                                Text(
                                    text = quoteToDisplay,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = quoteColor,
                                    lineHeight = 16.sp,
                                    modifier = if (hasSyncAlert) {
                                        Modifier.clickable {
                                            viewModel.syncSuccessAlert.value = null
                                            viewModel.syncErrorMessage.value = null
                                        }
                                    } else Modifier
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.4f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(cloudProgress)
                                                .clip(CircleShape)
                                                .background(ArtistPlum)
                                        )
                                    }
                                    val overdue = tasks.count { !it.isCompleted && it.dueDate.isNotEmpty() && it.dueDate < parentTodayStr }
                                    val dueToday = tasks.count { !it.isCompleted && it.dueDate == parentTodayStr }
                                    val progressText = buildString {
                                        append("${(cloudProgress * 100).toInt()}% Done")
                                        if (overdue > 0) append(" • $overdue overdue")
                                        else if (dueToday > 0) append(" • $dueToday due today")
                                    }
                                    Text(
                                        text = progressText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            color = ArtistPlum
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 🌟 MAIN CONTEXT SWITCHER WITH ANIMATIONS
                Crossfade(
                    targetState = currentTab,
                    animationSpec = tween(durationMillis = 300),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { tabName ->
                    when (tabName) {
                        "Tasks" -> TasksTabContent(
                            tasks = tasks,
                            onAddClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showAddTask = true
                            },
                            onToggle = { task ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleTask(task)
                            },
                            onDelete = { task ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteTask(task)
                            },
                            onEditTask = { task ->
                                taskToEdit = task
                            },
                            onMoveTaskUp = { task ->
                                viewModel.moveTaskUp(task.id)
                            },
                            onMoveTaskDown = { task ->
                                viewModel.moveTaskDown(task.id)
                            },
                            isCategoryVisible = isCategoryPillVisible,
                            isPriorityVisible = isPriorityTagVisible,
                            isHabitStreakVisible = isHabitStreakVisible,
                            onDateClick = { date ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.selectCalendarDate(date)
                                viewModel.setTab("Calendar")
                            },
                            onStartFocus = { task ->
                                activeFocusSessionTask = task
                            },
                            listState = taskListState
                        )
                        "Habits" -> HabitsTabContent(
                            tasks = tasks,
                            onToggle = { task ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleTask(task)
                            },
                            onAddClick = { showAddHabit = true },
                            onEditTask = { task -> taskToEdit = task },
                            onDelete = { task ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteTask(task)
                            }
                        )
                        "Calendar" -> CorporateCalendarScreen(
                            tasks = tasks,
                            events = events,
                            selectedDate = viewModel.selectedCalendarDate.collectAsState().value,
                            onDateSelect = { date ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.selectCalendarDate(date)
                            },
                            onAddClick = { showAddEvent = true },
                            onSyncDeviceCalendar = { viewModel.syncWithDeviceCalendar() },
                            onDelete = { event ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteEvent(event)
                            },
                            onEditEvent = { event ->
                                eventToEdit = event
                                showAddEvent = true
                            },
                            onToggleTask = { task ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleTask(task)
                            },
                            onDeleteTask = { task ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteTask(task)
                            },
                            onEditTask = { task -> taskToEdit = task },
                            onToggleEvent = { event ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleEvent(event)
                            }
                        )
                        "Notes" -> NotesTabContent(
                            notes = notes,
                            onAddClick = { showAddNote = true },
                            onDeleteNote = { note ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteNote(note)
                            },
                            onViewNote = { note ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                expandedNote = note
                            },
                            onMoveNoteUp = { note ->
                                viewModel.moveNoteUp(note.id)
                            },
                            onMoveNoteDown = { note ->
                                viewModel.moveNoteDown(note.id)
                            },
                            onPinToggle = { note ->
                                viewModel.editNote(note.copy(isPinned = !note.isPinned))
                            }
                        )
                        "Money" -> MoneyTabContent(
                            transactions = transactions,
                            totalBalance = totalBalance,
                            totalIncome = totalIncome,
                            totalExpense = totalExpense,
                            onAddClick = { showAddMoney = true },
                            onDelete = { transaction ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteTransaction(transaction)
                            },
                            appCurrency = appCurrency
                        )
                        "Insights" -> AnalyticsTabContent(
                            tasks = tasks,
                            notes = notes,
                            transactions = transactions
                        )
                        "Planner" -> PlannerTabContent(
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

    // --- POPUP DIALOGS ---

    // 1. Add Task Popup
    if (showAddTask) {
        AddTaskDialog(
            onDismiss = { showAddTask = false },
            onSave = { title, category, priority, isHabit, dueDate, dueTime, hasReminder, repeatInterval, imageUri, detailNote ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.addTask(title, category, priority, isHabit, dueDate, dueTime, hasReminder, repeatInterval, imageUri, detailNote)
                showAddTask = false
            }
        )
    }

    if (showAddHabit) {
        HabitDialog(
            taskToEdit = null,
            onDismiss = { showAddHabit = false },
            onSave = { title, category, priority, isHabit, dueDate, dueTime, hasReminder, repeatInterval, imageUri, detailNote ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.addTask(title, category, priority, isHabit, dueDate, dueTime, hasReminder, repeatInterval, imageUri, detailNote)
                showAddHabit = false
            }
        )
    }

    // 1b. Edit/Manage Task Popup (Highly manageable)
    if (taskToEdit != null) {
        if (taskToEdit!!.isHabit) {
            HabitDialog(
                taskToEdit = taskToEdit,
                onDismiss = { taskToEdit = null },
                onSave = { title, category, priority, isHabit, dueDate, dueTime, hasReminder, repeatInterval, imageUri, detailNote ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val updated = taskToEdit!!.copy(
                        title = title,
                        category = category,
                        priorityTag = priority,
                        isHabit = isHabit,
                        dueDate = dueDate,
                        dueTime = dueTime,
                        hasReminder = hasReminder,
                        repeatInterval = repeatInterval,
                        imageUri = imageUri,
                        detailNote = detailNote
                    )
                    viewModel.editTask(updated)
                    taskToEdit = null
                }
            )
        } else {
            EditTaskDialog(
                task = taskToEdit!!,
                onDismiss = { taskToEdit = null },
                onSave = { updatedTask ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.editTask(updatedTask)
                    taskToEdit = null
                }
            )
        }
    }

    // 2. Add Event Popup
    if (showAddEvent) {
        val selectedDateStr = viewModel.selectedCalendarDate.collectAsState().value
        val initTimeLabel = initialEventHour?.let { h ->
            val ampm = if (h < 12) "AM" else "PM"
            val hl = if (h == 0) 12 else if (h > 12) h - 12 else h
            String.format("%02d:00 %s", hl, ampm)
        }
        AddEventDialog(
            selectedDate = selectedDateStr,
            eventToEdit = eventToEdit,
            initialTime = initTimeLabel,
            onDismiss = { 
                showAddEvent = false
                eventToEdit = null
                initialEventHour = null
            },
            onSave = { title, time, duration, location, icon, color, note ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (eventToEdit != null) {
                    val updated = eventToEdit!!.copy(
                        title = title, timeText = time, durationMinutes = duration, location = location, iconEmoji = icon, colorHex = color, note = note
                    )
                    viewModel.updateEvent(updated)
                } else {
                    viewModel.addEvent(title, selectedDateStr, time, duration, location, icon, color, note)
                }
                showAddEvent = false
                eventToEdit = null
            }
        )
    }

    // 3. Add Note Popup
    if (showAddNote) {
        AddNoteDialog(
            onDismiss = { showAddNote = false },
            onSave = { title, content, color, tag, imageUris, isFormatted, isLocked, folder, audioPath ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.addNote(
                    title = title,
                    content = content,
                    colorHex = color,
                    tag = tag,
                    imageUris = imageUris,
                    isFormatted = isFormatted,
                    isPinned = false,
                    isLocked = isLocked,
                    folder = folder,
                    audioPath = audioPath
                )
                showAddNote = false
            }
        )
    }

    // 4. Note Detail Popup (Click to read note)
    if (expandedNote != null) {
        NoteDetailDialog(
            note = expandedNote!!,
            onDismiss = { expandedNote = null },
            onDelete = {
                viewModel.deleteNote(expandedNote!!)
                expandedNote = null
            },
            onSaveEdit = { updatedNote ->
                viewModel.editNote(updatedNote)
                expandedNote = null
            }
        )
    }

    // 5. Add Money Transaction Popup
    if (showAddMoney) {
        AddMoneyDialog(
            appCurrency = appCurrency,
            isIncomeDefault = isIncomeOnAddMoneyDialog,
            onDismiss = { showAddMoney = false },
            onSave = { title, amount, isIncome, category, date ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.addTransaction(title, amount, isIncome, category, date)
                showAddMoney = false
            }
        )
    }

    // 6. Connect Google Account / Backup Dialog
    if (showConfirmOAuthDialog) {
        Dialog(onDismissRequest = { showConfirmOAuthDialog = false }) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ArtistBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "☁️ Google Sync Integration",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = ArtistPlum
                        ),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Text(
                        text = "Do you want to safely link your Alofz Daily tasks, calendar schedules, money ledgers, and notes with your Google Account aloofallu123@gmail.com?\n\nThis secures your productivity from storage loss and keeps all data synchronised in real time.",
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArtistSlate,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showConfirmOAuthDialog = false },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.5f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistSlate),
                            border = BorderStroke(1.5.dp, ArtistBorder)
                        ) {
                            Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val googleSync = com.example.data.GoogleWorkspaceSync(context)
                                googleSignInLauncher.launch(googleSync.getSignInClient().signInIntent)
                                showConfirmOAuthDialog = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.5f),
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White)
                        ) {
                            Text("Authorize", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // 7. Profile Customization Dialog
    if (showProfileSettings) {
        ProfileCustomizerDialog(
            userName = userName,
            avatarText = avatarText,
            profileImageUri = profileImageUri,
            isPriorityTagVisible = isPriorityTagVisible,
            isCategoryPillVisible = isCategoryPillVisible,
            isCloudBackupVisible = isCloudBackupVisible,
            isHabitStreakVisible = isHabitStreakVisible,
            isTasksTabVisible = isTasksTabVisible,
            isCalendarTabVisible = isCalendarTabVisible,
            isHabitsTabVisible = isHabitsTabVisible,
            isNotesTabVisible = isNotesTabVisible,
            isMoneyTabVisible = isMoneyTabVisible,
            isInsightsTabVisible = isInsightsTabVisible,
            isPlannerTabVisible = isPlannerTabVisible,
            appCurrency = appCurrency,
            appThemeMode = appThemeMode,
            appDesignStyle = appDesignStyle,
            googleEmail = googleEmail,
            isSyncing = isSyncing,
            lastSyncTime = lastSyncTime,
            cloudSyncCode = cloudSyncCode,
            onUpdateCloudSyncCode = { viewModel.updateCloudSyncCode(it) },
            firebaseDatabaseUrl = firebaseDatabaseUrl,
            firebaseSyncPath = firebaseSyncPath,
            firebaseAuthSecret = firebaseAuthSecret,
            onUpdateFirebaseConfig = { url, path, secret -> viewModel.updateFirebaseConfig(url, path, secret) },
            onLinkGoogle = { showConfirmOAuthDialog = true },
            onUnlinkGoogle = { viewModel.disconnectGoogleAccount() },
            onSyncDeviceCalendar = { viewModel.syncWithDeviceCalendar() },
            onManualSync = { viewModel.forceSyncNow() },
            syncErrorMessage = syncErrorMessage,
            syncSuccessAlert = syncSuccessAlert,
            onDismiss = { showProfileSettings = false },
            tasks = tasks,
            notes = notes,
            transactions = transactions,
            deletedItems = deletedItems,
            onRestoreItem = { viewModel.restoreDeletedItem(it) },
            onPermanentlyDeleteItem = { viewModel.permanentlyDeleteDeletedItem(it) },
            onSave = { name, avatar, profileUri, priority, category, cloud, habitStreak, currency, theme, designStyle ->
                viewModel.updateCustomizations(name, avatar, profileUri, priority, category, cloud, habitStreak, currency, theme, designStyle)
            },
            onSaveTabs = { tasksTab, calendarTab, habitsTab, notesTab, moneyTab, insightsTab, plannerTab ->
                viewModel.updateTabVisibility(tasksTab, calendarTab, habitsTab, notesTab, moneyTab, insightsTab, plannerTab)
            },
            onNavigateToInsights = {
                viewModel.setTab("Planner")
            }
        )
    }

    if (showAiAssistant) {
        AiAssistantDialog(
            onDismiss = { showAiAssistant = false },
            viewModel = viewModel
        )
    }

    if (activeFocusSessionTask != null) {
        AIFocusSessionDialog(
            task = activeFocusSessionTask!!,
            viewModel = viewModel,
            onClose = { activeFocusSessionTask = null }
        )
    }
}

@Composable
fun ProfileCustomizerDialog(
    onDismiss: () -> Unit,
    userName: String,
    avatarText: String,
    profileImageUri: String,
    isPriorityTagVisible: Boolean,
    isCategoryPillVisible: Boolean,
    isCloudBackupVisible: Boolean,
    isHabitStreakVisible: Boolean,
    isTasksTabVisible: Boolean,
    isCalendarTabVisible: Boolean,
    isHabitsTabVisible: Boolean,
    isNotesTabVisible: Boolean,
    isMoneyTabVisible: Boolean,
    isInsightsTabVisible: Boolean,
    isPlannerTabVisible: Boolean,
    appCurrency: String,
    appThemeMode: String,
    appDesignStyle: String,
    googleEmail: String?,
    isSyncing: Boolean,
    lastSyncTime: String?,
    cloudSyncCode: String,
    onUpdateCloudSyncCode: (String) -> Unit,
    firebaseDatabaseUrl: String,
    firebaseSyncPath: String,
    firebaseAuthSecret: String,
    onUpdateFirebaseConfig: (String, String, String) -> Unit,
    onLinkGoogle: () -> Unit,
    onUnlinkGoogle: () -> Unit,
    onSyncDeviceCalendar: () -> Unit,
    onManualSync: () -> Unit,
    syncErrorMessage: String?,
    syncSuccessAlert: String?,
    tasks: List<Task>,
    notes: List<Note>,
    transactions: List<Transaction>,
    deletedItems: List<com.example.data.DeletedItem>,
    onRestoreItem: (com.example.data.DeletedItem) -> Unit,
    onPermanentlyDeleteItem: (com.example.data.DeletedItem) -> Unit,
    onSave: (
        name: String,
        avatar: String,
        profileUri: String,
        priority: Boolean,
        category: Boolean,
        cloud: Boolean,
        habitStreak: Boolean,
        currency: String,
        theme: String,
        designStyle: String
    ) -> Unit,
    onSaveTabs: (
        tasks: Boolean, calendar: Boolean, habits: Boolean, notes: Boolean, money: Boolean, insights: Boolean, planner: Boolean
    ) -> Unit,
    onNavigateToInsights: () -> Unit
) {
    var nameInput by remember { mutableStateOf(userName) }
    var selectedAvatar by remember { mutableStateOf(avatarText) }
    var profileImageUriInput by remember { mutableStateOf(profileImageUri) }
    var priorityVisible by remember { mutableStateOf(isPriorityTagVisible) }
    var categoryVisible by remember { mutableStateOf(isCategoryPillVisible) }
    var cloudVisible by remember { mutableStateOf(isCloudBackupVisible) }
    var habitStreakVisible by remember { mutableStateOf(isHabitStreakVisible) }
    var tasksTabVisible by remember { mutableStateOf(isTasksTabVisible) }
    var calendarTabVisible by remember { mutableStateOf(isCalendarTabVisible) }
    var habitsTabVisible by remember { mutableStateOf(isHabitsTabVisible) }
    var notesTabVisible by remember { mutableStateOf(isNotesTabVisible) }
    var moneyTabVisible by remember { mutableStateOf(isMoneyTabVisible) }
    var insightsTabVisible by remember { mutableStateOf(isInsightsTabVisible) }
    var plannerTabVisible by remember { mutableStateOf(isPlannerTabVisible) }
    var currencyInput by remember { mutableStateOf(appCurrency) }
    var selectedTheme by remember { mutableStateOf(appThemeMode) }
    var selectedDesignStyle by remember { mutableStateOf(appDesignStyle) }

    var rtdbUrlInput by remember { mutableStateOf(firebaseDatabaseUrl) }
    var syncPathInput by remember { mutableStateOf(firebaseSyncPath) }
    var authSecretInput by remember { mutableStateOf(firebaseAuthSecret) }

    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }
    var showSuccessTick by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(firebaseDatabaseUrl, firebaseSyncPath, firebaseAuthSecret) {
        rtdbUrlInput = firebaseDatabaseUrl
        syncPathInput = firebaseSyncPath
        authSecretInput = firebaseAuthSecret
    }

    LaunchedEffect(nameInput, selectedAvatar, profileImageUriInput, priorityVisible, categoryVisible, cloudVisible, habitStreakVisible, currencyInput, selectedTheme, selectedDesignStyle) {
        onSave(nameInput, selectedAvatar, profileImageUriInput, priorityVisible, categoryVisible, cloudVisible, habitStreakVisible, currencyInput, selectedTheme, selectedDesignStyle)
    }

    LaunchedEffect(tasksTabVisible, calendarTabVisible, habitsTabVisible, notesTabVisible, moneyTabVisible, insightsTabVisible, plannerTabVisible) {
        onSaveTabs(tasksTabVisible, calendarTabVisible, habitsTabVisible, notesTabVisible, moneyTabVisible, insightsTabVisible, plannerTabVisible)
    }

    val avatars = listOf("🐙", "🦁", "🐯", "🐨", "", "🐷", "🐸", "🐔", "🦄", "🦊", "🐼", "🐝")
    val themes = listOf("Warm Plum", "Corporate Slate", "Ocean Breeze", "Forest Jade", "Sunset Clay", "Cyber Neon", "Gothic Velvet")
    val currencies = listOf("₹", "$", "€", "£", "¥")

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            color = ArtistBg,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Static Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Alofz 🎨",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = ArtistPlum
                        )
                    )
                    IconButton(onClick = onDismiss) {
                        Text("❌", fontSize = 16.sp)
                    }
                }
                
                HorizontalDivider(color = ArtistBorder.copy(alpha = 0.5f), thickness = 1.dp)
                
                // Scrollable Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 0. Profile Mini Insights
                val completedTasks = tasks.count { it.isCompleted }
                val totalMoney = transactions.filter { it.isIncome }.sumOf { it.amount } - transactions.filter { !it.isIncome }.sumOf { it.amount }
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ArtistBorder.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✅ Tasks Done", fontSize = 12.sp, color = ArtistSlate, fontWeight = FontWeight.Bold)
                        Text("$completedTasks", fontSize = 18.sp, color = ArtistPlum, fontWeight = FontWeight.Black)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💰 Balance", fontSize = 12.sp, color = ArtistSlate, fontWeight = FontWeight.Bold)
                        Text(String.format("%s%.2f", appCurrency, totalMoney), fontSize = 18.sp, color = ArtistPink, fontWeight = FontWeight.Black)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✍️ Notes", fontSize = 12.sp, color = ArtistSlate, fontWeight = FontWeight.Bold)
                        Text("${notes.size}", fontSize = 18.sp, color = ArtistPlum, fontWeight = FontWeight.Black)
                    }
                }

                // 1. Profile Name
                Text(
                    text = "Profile Name ",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtistSlate
                    )
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text("What should we call you?") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                        focusedBorderColor = ArtistPlum,
                        unfocusedBorderColor = ArtistBorder,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. Select Avatar Emoji
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Select Persona Emojis",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = ArtistSlate)
                    )
                    
                    val imageLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
                    ) { uri ->
                        if (uri != null) {
                            coroutineScope.launch {
                                isUploading = true
                                uploadProgress = 0.2f
                                kotlinx.coroutines.delay(300)
                                try {
                                    val inputStream = context.contentResolver.openInputStream(uri)
                                    val file = java.io.File(context.filesDir, "profile_pic_${System.currentTimeMillis()}.jpg")
                                    val outputStream = java.io.FileOutputStream(file)
                                    uploadProgress = 0.5f
                                    inputStream?.copyTo(outputStream)
                                    inputStream?.close()
                                    outputStream.close()
                                    uploadProgress = 1.0f
                                    profileImageUriInput = file.absolutePath
                                    showSuccessTick = true
                                    kotlinx.coroutines.delay(1500)
                                    showSuccessTick = false
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                } finally {
                                    isUploading = false
                                }
                            }
                        }
                    }
                    
                    if (isUploading) {
                        androidx.compose.material3.CircularProgressIndicator(
                            progress = { uploadProgress },
                            modifier = Modifier.size(24.dp),
                            color = ArtistPlum,
                        )
                    } else if (showSuccessTick) {
                        Icon(Icons.Default.Check, contentDescription = "Success", tint = Color(0xFF4CAF50), modifier = Modifier.size(24.dp))
                    } else {
                        TextButton(onClick = { imageLauncher.launch("image/*") }) {
                            Text("Upload Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (profileImageUriInput.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ArtistPink)
                                .border(2.dp, ArtistPlum, CircleShape)
                                .clickable { profileImageUriInput = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            coil.compose.AsyncImage(
                                model = profileImageUriInput,
                                contentDescription = "Profile Photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp).background(Color.Black.copy(alpha=0.5f), CircleShape))
                        }
                    }
                    avatars.forEach { av ->
                        val isSelected = selectedAvatar == av
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) ArtistPink else Color.White)
                                .border(
                                    2.dp,
                                    if (isSelected) ArtistPlum else ArtistBorder,
                                    CircleShape
                                )
                                .clickable { selectedAvatar = av }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = av, fontSize = 22.sp)
                        }
                    }
                }

                // 3. Feature On/Off Toggles
                Text(
                    text = "On/Off Features ⚙️",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtistSlate
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .border(1.5.dp, ArtistBorder, RoundedCornerShape(24.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Feature: Habit Streak
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Show Habit Streaks 📈", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            Text("Renders habit progress on tasks", fontSize = 10.sp, color = ArtistSlate)
                        }
                        Switch(
                            checked = habitStreakVisible,
                            onCheckedChange = { habitStreakVisible = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ArtistPlum,
                                uncheckedThumbColor = ArtistSlate,
                                uncheckedTrackColor = ArtistBorder
                            )
                        )
                    }

                    HorizontalDivider(color = ArtistBorder.copy(alpha = 0.5f))

                    // Feature: Category Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Show Category Tags 🏷️", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            Text("Displays task category pill", fontSize = 10.sp, color = ArtistSlate)
                        }
                        Switch(
                            checked = categoryVisible,
                            onCheckedChange = { categoryVisible = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ArtistPlum,
                                uncheckedThumbColor = ArtistSlate,
                                uncheckedTrackColor = ArtistBorder
                            )
                        )
                    }

                    HorizontalDivider(color = ArtistBorder.copy(alpha = 0.5f))

                    // Feature: Google Backup Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Google Cloud Syncer ☁️", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            Text("Show cloud backup panel", fontSize = 10.sp, color = ArtistSlate)
                        }
                        Switch(
                            checked = cloudVisible,
                            onCheckedChange = { cloudVisible = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ArtistPlum,
                                uncheckedThumbColor = ArtistSlate,
                                uncheckedTrackColor = ArtistBorder
                            )
                        )
                    }
                }

                // 3b. Dock Widget Management
                Text(
                    text = "Dock Management 📱",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ArtistPlum,
                        fontWeight = FontWeight.Bold
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(16.dp))
                        .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val tabs = listOf(
                        "Tasks 📝" to tasksTabVisible,
                        "Calendar 📅" to calendarTabVisible,
                        "Habits 🔁" to habitsTabVisible,
                        "Notes ✍️" to notesTabVisible,
                        "Money 💰" to moneyTabVisible,
                        "Planner 🧠" to plannerTabVisible
                    )
                    
                    tabs.forEach { (name, checked) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            Switch(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    when (name) {
                                        "Tasks 📝" -> tasksTabVisible = isChecked
                                        "Calendar 📅" -> calendarTabVisible = isChecked
                                        "Habits 🔁" -> habitsTabVisible = isChecked
                                        "Notes ✍️" -> notesTabVisible = isChecked
                                        "Money 💰" -> moneyTabVisible = isChecked
                                        "Planner 🧠" -> plannerTabVisible = isChecked
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ArtistPlum,
                                    uncheckedThumbColor = ArtistSlate,
                                    uncheckedTrackColor = ArtistBorder
                                )
                            )
                        }
                    }
                }

                // 4. Preferred Currency Settings
                Text(
                    text = "Ledger Currency Symbol 🪙",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtistSlate
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currencies.forEach { cur ->
                        val isSelected = currencyInput == cur
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) ArtistPlum else Color.White)
                                .border(1.5.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                .clickable { currencyInput = cur },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cur,
                                color = if (isSelected) Color.White else ArtistInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }

                // 5. Select Theme Mode
                Text(
                    text = "App Theme Accent 🎨",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtistSlate
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themes.forEach { themeName ->
                        val isSelected = selectedTheme == themeName
                        val themeColor = when (themeName) {
                            "Ocean Breeze" -> Color(0xFF2D5A7B)
                            "Corporate Slate" -> Color(0xFF0F172A)
                            "Forest Jade" -> Color(0xFF386641)
                            "Sunset Clay" -> Color(0xFFBC4749)
                            "Cyber Neon" -> Color(0xFFFF8906)
                            "Gothic Velvet" -> Color(0xFFBB86FC)
                            else -> Color(0xFF6E5468)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) ArtistPlum.copy(alpha = 0.15f) else Color.White)
                                .border(
                                    2.dp,
                                    if (isSelected) ArtistPlum else ArtistBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedTheme = themeName }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(themeColor)
                                )
                                Text(
                                    text = themeName,
                                    color = ArtistInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 5a. Notification Sounds & Volume
                Text(
                    text = "Notification Sounds 🎵",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtistSlate
                    )
                )
                
                val prefs = context.getSharedPreferences("alofz_preferences", android.content.Context.MODE_PRIVATE)
                
                var notificationVolume by remember { mutableStateOf(prefs.getFloat("notification_volume", 1.0f)) }
                var taskSound by remember { mutableStateOf(prefs.getString("task_sound", "Cozy Chime") ?: "Cozy Chime") }
                var habitSound by remember { mutableStateOf(prefs.getString("habit_sound", "Zen Bowl") ?: "Zen Bowl") }
                var eventSound by remember { mutableStateOf(prefs.getString("event_sound", "Soft Bell") ?: "Soft Bell") }
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, ArtistBorder, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Volume Slider
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Notification Volume", fontSize = 12.sp, color = ArtistInk, fontWeight = FontWeight.Bold)
                            Text("${(notificationVolume * 100).toInt()}%", fontSize = 12.sp, color = ArtistPlum, fontWeight = FontWeight.Bold)
                        }
                        androidx.compose.material3.Slider(
                            value = notificationVolume,
                            onValueChange = { 
                                notificationVolume = it 
                                prefs.edit().putFloat("notification_volume", it).apply()
                            },
                            valueRange = 0f..1.0f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = ArtistPlum,
                                activeTrackColor = ArtistPink,
                                inactiveTrackColor = ArtistBorder
                            )
                        )
                    }
                    
                    val soundOptions = listOf("Cozy Chime", "Soft Bell", "Digital Beep", "Zen Bowl")
                    
                    // Task Sound
                    Column {
                        Text("Task Sound", fontSize = 12.sp, color = CocoaMedium, modifier = Modifier.padding(bottom = 6.dp))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(soundOptions) { s ->
                                val isSelected = taskSound == s
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ArtistPlum else Color.Transparent)
                                        .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            taskSound = s
                                            prefs.edit().putString("task_sound", s).apply()
                                            com.example.CozyNotificationHelper.playCustomSound(s, notificationVolume)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(s, fontSize = 12.sp, color = if (isSelected) Color.White else ArtistInk)
                                }
                            }
                        }
                    }
                    
                    // Habit Sound
                    Column {
                        Text("Habit Sound", fontSize = 12.sp, color = CocoaMedium, modifier = Modifier.padding(bottom = 6.dp))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(soundOptions) { s ->
                                val isSelected = habitSound == s
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ArtistPlum else Color.Transparent)
                                        .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            habitSound = s
                                            prefs.edit().putString("habit_sound", s).apply()
                                            com.example.CozyNotificationHelper.playCustomSound(s, notificationVolume)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(s, fontSize = 12.sp, color = if (isSelected) Color.White else ArtistInk)
                                }
                            }
                        }
                    }
                    
                    // Event Sound
                    Column {
                        Text("Event Sound", fontSize = 12.sp, color = CocoaMedium, modifier = Modifier.padding(bottom = 6.dp))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(soundOptions) { s ->
                                val isSelected = eventSound == s
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ArtistPlum else Color.Transparent)
                                        .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            eventSound = s
                                            prefs.edit().putString("event_sound", s).apply()
                                            com.example.CozyNotificationHelper.playCustomSound(s, notificationVolume)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(s, fontSize = 12.sp, color = if (isSelected) Color.White else ArtistInk)
                                }
                            }
                        }
                    }
                }

                // 5b. Choose Widget Themes & Colors
                
                var widgetTasksTheme by remember { mutableStateOf(prefs.getString("widget_tasks_theme", "Notepad") ?: "Notepad") }
                var widgetTasksColor by remember { mutableStateOf(prefs.getString("widget_tasks_color", "Paper Light") ?: "Paper Light") }
                
                var widgetLedgerTheme by remember { mutableStateOf(prefs.getString("widget_ledger_theme", "Modern Card") ?: "Modern Card") }
                var widgetLedgerColor by remember { mutableStateOf(prefs.getString("widget_ledger_color", "Ocean Blue") ?: "Ocean Blue") }
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, ArtistBorder, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Tasks Widget Settings 📝", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                    
                    Text("Layout Style", fontSize = 12.sp, color = CocoaMedium)
                    val tasksThemes = listOf("Notepad", "Modern Card", "Unshaped Pages", "Glassmorphic")
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(tasksThemes) { t ->
                            val isSelected = widgetTasksTheme == t
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) ArtistPlum else Color.Transparent)
                                    .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        widgetTasksTheme = t
                                        prefs.edit().putString("widget_tasks_theme", t).apply()
                                        com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                             ) {
                                Text(t, fontSize = 11.sp, color = if (isSelected) Color.White else ArtistInk)
                            }
                        }
                    }

                    Text("Color Palette", fontSize = 12.sp, color = CocoaMedium)
                    val colorOptions = listOf("Paper Light", "Midnight Dark", "Rose Gold", "Forest Sage", "Ocean Blue", "Lavender Dream")
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(colorOptions) { c ->
                            val isSelected = widgetTasksColor == c
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) ArtistPlum else Color.Transparent)
                                    .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        widgetTasksColor = c
                                        prefs.edit().putString("widget_tasks_color", c).apply()
                                        com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(c, fontSize = 11.sp, color = if (isSelected) Color.White else ArtistInk)
                            }
                        }
                    }

                    Divider(color = ArtistBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

                    Text("Ledger Widget Settings 💰", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                    Text("Layout Style", fontSize = 12.sp, color = CocoaMedium)
                    val ledgerThemes = listOf("Modern Card", "Unshaped Cloud", "Glassmorphic")
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(ledgerThemes) { t ->
                            val isSelected = widgetLedgerTheme == t
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) ArtistPlum else Color.Transparent)
                                    .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        widgetLedgerTheme = t
                                        prefs.edit().putString("widget_ledger_theme", t).apply()
                                        com.example.CozyAlofzCoinsWidgetProvider.triggerUpdate(context)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(t, fontSize = 11.sp, color = if (isSelected) Color.White else ArtistInk)
                            }
                        }
                    }

                    Text("Color Palette", fontSize = 12.sp, color = CocoaMedium)
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(colorOptions) { c ->
                            val isSelected = widgetLedgerColor == c
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) ArtistPlum else Color.Transparent)
                                    .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        widgetLedgerColor = c
                                        prefs.edit().putString("widget_ledger_color", c).apply()
                                        com.example.CozyAlofzCoinsWidgetProvider.triggerUpdate(context)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(c, fontSize = 11.sp, color = if (isSelected) Color.White else ArtistInk)
                            }
                        }
                    }
                }

                // 6. Google & Firebase Live Sync Hub
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, ArtistBorder, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Firebase Live Database Sync ☁️",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArtistPlum
                        )
                        if (isSyncing) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ArtistPlum
                            )
                        } else {
                            Text(
                                text = "Active",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFE8F5E9))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Sync this app live in real-time with the companion web client using your own Google Firebase Realtime Database.",
                        fontSize = 11.sp,
                        color = ArtistSlate
                    )

                    // 1. Database URL Input
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Firebase RTDB URL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                        androidx.compose.foundation.text.BasicTextField(
                            value = rtdbUrlInput,
                            onValueChange = { rtdbUrlInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArtistBg)
                                .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = ArtistInk, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            decorationBox = { innerTextField ->
                                if (rtdbUrlInput.isEmpty()) {
                                    Text("https://your-database-id.firebaseio.com", fontSize = 11.sp, color = ArtistSlate.copy(alpha = 0.5f))
                                }
                                innerTextField()
                            }
                        )
                    }

                    // 2. Sync Path/Folder
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("User Sync Path / Folders", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                        androidx.compose.foundation.text.BasicTextField(
                            value = syncPathInput,
                            onValueChange = { syncPathInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArtistBg)
                                .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = ArtistInk, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            decorationBox = { innerTextField ->
                                if (syncPathInput.isEmpty()) {
                                    Text("aloofallu123_gmail_com", fontSize = 11.sp, color = ArtistSlate.copy(alpha = 0.5f))
                                }
                                innerTextField()
                            }
                        )
                    }

                    // 3. Database Secret API Key (optional)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Database Secret Key (Auth - Optional)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                        androidx.compose.foundation.text.BasicTextField(
                            value = authSecretInput,
                            onValueChange = { authSecretInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArtistBg)
                                .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = ArtistInk, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            decorationBox = { innerTextField ->
                                if (authSecretInput.isEmpty()) {
                                    Text("Enter database auth secret if restricted...", fontSize = 11.sp, color = ArtistSlate.copy(alpha = 0.5f))
                                }
                                innerTextField()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (rtdbUrlInput.trim().isNotEmpty()) {
                                    onUpdateFirebaseConfig(
                                        rtdbUrlInput.trim(),
                                        syncPathInput.trim().ifEmpty { "aloofallu123_gmail_com" },
                                        authSecretInput.trim()
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text("Apply Settings ⚙️", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onManualSync,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistInk),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text("Sync Now 🔄", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (lastSyncTime != null) {
                        Text(
                            text = "Last Synced: $lastSyncTime",
                            fontSize = 10.sp,
                            color = Color(0xFF2E7D32),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isSyncing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ArtistPink.copy(alpha = 0.3f))
                                .border(1.5.dp, ArtistPlum, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ArtistPlum
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Synchronizing cozy data safe cloud backup... ☁️",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ArtistPlum
                            )
                        }
                    }

                    if (syncSuccessAlert != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE8F5E9))
                                .border(1.5.dp, Color(0xFF2E7D32), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = syncSuccessAlert,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1B5E20)
                            )
                        }
                    }

                    if (syncErrorMessage != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFEBEE))
                                .border(1.5.dp, Color(0xFFC62828), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "⚠️ Connection Diagnostic Alert",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB71C1C)
                            )
                            Text(
                                text = syncErrorMessage,
                                fontSize = 10.sp,
                                color = Color(0xFFC62828)
                            )
                        }
                    }
                }

                // Launcher Widgets Section
                Text(
                    text = "Alofz Widgets 🧩",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ArtistPlum,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(top = 12.dp)
                )

                Text(
                    text = "Long-press your home screen to add beautifully designed tracking widgets for Tasks, Habits, Calendar, and Ledger.",
                    fontSize = 12.sp,
                    color = ArtistSlate,
                    lineHeight = 16.sp
                )

                // Insights Feature Access
                Text(
                    text = "AI Hub & Planner 🧠",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ArtistPlum,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(top = 12.dp)
                )

                Button(
                    onClick = {
                        onNavigateToInsights()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArtistPlum,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "View AI Productivity Plan",
                        fontWeight = FontWeight.Bold
                    )
                }

                // 8. Cozy Retrograde Trash & Recovery Section
                var showRecoveryBin by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, ArtistBorder, RoundedCornerShape(20.dp))
                        .clickable { showRecoveryBin = !showRecoveryBin }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🗑️", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cozy Retrieval & Trash Bin",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArtistInk
                        )
                    }
                    Text(
                        text = if (showRecoveryBin) "HIDE 🔼" else "SHOW 🔽",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum
                    )
                }

                if (showRecoveryBin) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, ArtistBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Cozy Retention Policy: Deleted items are preserved in raw SQLite for up to 1 year and can be selectively restored back to active state at any time.",
                                fontSize = 11.sp,
                                color = ArtistSlate,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )

                            // --- FILTERS ---
                            // 1. SELECT TYPE FILTER
                            var selectedTypeFilter by remember { mutableStateOf("All") }
                            val types = listOf("All", "Task", "Note", "Transaction", "Event")
                            
                            Text("Filter by Type:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                types.forEach { t ->
                                    val isSel = selectedTypeFilter == t
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSel) ArtistPlum else ArtistBg)
                                            .border(1.dp, if (isSel) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                            .clickable { selectedTypeFilter = t }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = t,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) Color.White else ArtistInk
                                        )
                                    }
                                }
                            }

                            // 2. SELECT RANGE TIMER
                            var rangeFilter by remember { mutableStateOf("All Time") }
                            val ranges = listOf("All Time", "Last 7 Days", "Last 30 Days", "Last 90 Days")

                            Text("Filter by Retention Range:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ranges.forEach { r ->
                                    val isSel = rangeFilter == r
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSel) ArtistPlum else ArtistBg)
                                            .border(1.dp, if (isSel) ArtistPlum else ArtistBorder, RoundedCornerShape(12.dp))
                                            .clickable { rangeFilter = r }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = r,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) Color.White else ArtistInk
                                        )
                                    }
                                }
                            }

                            // Apply logic to filter deletedItems list based on selectedTypeFilter & rangeFilter
                            val filteredDeletedList = remember(deletedItems, selectedTypeFilter, rangeFilter) {
                                val now = System.currentTimeMillis()
                                val rangeMs = when (rangeFilter) {
                                    "Last 7 Days" -> 7L * 24 * 60 * 60 * 1000
                                    "Last 30 Days" -> 30L * 24 * 60 * 60 * 1000
                                    "Last 90 Days" -> 90L * 24 * 60 * 60 * 1000
                                    else -> Long.MAX_VALUE // All items
                                }

                                deletedItems.filter { item ->
                                    val matchesType = selectedTypeFilter == "All" || item.itemType == selectedTypeFilter
                                    val matchesRange = (now - item.deletedAt) <= rangeMs
                                    matchesType && matchesRange
                                }
                            }

                            // Range Bulk Restore button
                            if (filteredDeletedList.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        filteredDeletedList.forEach { onRestoreItem(it) }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Restore All in selected Range (${filteredDeletedList.size} items) 🔄", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = ArtistBorder.copy(alpha = 0.5f))

                            if (filteredDeletedList.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No soft-deleted active items found in this range. Clean slate! ✨",
                                        fontSize = 11.sp,
                                        color = ArtistSlate,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    filteredDeletedList.forEach { item ->
                                        val iconStr = when (item.itemType) {
                                            "Task" -> "✅"
                                            "Note" -> "📝"
                                            "Transaction" -> "🪙"
                                            "Event" -> "📅"
                                            else -> "📦"
                                        }

                                        val simpleDate = java.text.SimpleDateFormat(
                                            "MMM d, hh:mm a",
                                            java.util.Locale.getDefault()
                                        ).format(java.util.Date(item.deletedAt))

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ArtistBg)
                                                .border(1.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(iconStr, fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = item.title.ifEmpty { "Untitled (${item.itemType})" },
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ArtistInk,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "Deleted: $simpleDate",
                                                        fontSize = 10.sp,
                                                        color = ArtistSlate
                                                    )
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // RESTORE BUTTON
                                                IconButton(
                                                    onClick = { onRestoreItem(item) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Text("🔄", fontSize = 14.sp)
                                                }

                                                // PERMANENT PURGE BUTTON
                                                IconButton(
                                                    onClick = { onPermanentlyDeleteItem(item) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Text("❌", fontSize = 14.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            } // Close the outer column
        }
    }
}

// Data holder helper for bottom bar
data class NavigationTab(val title: String, val emoji: String, val color: Color)



// --- COMPONENT: SUB-TAB CONTENTS ---

// TAB: HABITS
@Composable
fun HabitsTabContent(
    tasks: List<Task>,
    onToggle: (Task) -> Unit,
    onAddClick: () -> Unit,
    onEditTask: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    val habits = remember(tasks) { tasks.filter { it.isHabit } }
    var selectedHabitForDetails by remember { mutableStateOf<Task?>(null) }
    
    fun getHabitTimeSlot(timeStr: String): Pair<Int, String> {
        if (timeStr.isBlank()) return Pair(0, "Morning")
        try {
            val sdf = SimpleDateFormat("hh:mm a", Locale.US)
            val date = sdf.parse(timeStr)
            val cal = Calendar.getInstance().apply { time = date!! }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            return when {
                hour < 12 -> Pair(0, "Morning")
                hour < 17 -> Pair(1, "Afternoon")
                hour < 21 -> Pair(2, "Evening")
                else ->      Pair(3, "Night")
            }
        } catch (e: Exception) {
            return Pair(0, "Morning")
        }
    }
    
    fun getHabitTimeMillis(timeStr: String): Long {
        if (timeStr.isBlank()) return 0L
        try {
            val sdf = SimpleDateFormat("hh:mm a", Locale.US)
            return sdf.parse(timeStr)?.time ?: 0L
        } catch (e: Exception) {
            return 0L
        }
    }

    val groupedHabits = habits
        .sortedBy { getHabitTimeMillis(it.dueTime) }
        .groupBy { getHabitTimeSlot(it.dueTime) }
        .toSortedMap(compareBy { it.first })

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp, start = 16.dp, end = 16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Routine",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = ArtistPlum
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Habit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "New Habit", 
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (habits.isEmpty()) {
                item {
                    Text(
                        "No habits built yet! Start forming good routines today.",
                        fontSize = 14.sp,
                        color = ArtistSlate,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                groupedHabits.forEach { (slot, slotHabits) ->
                    item {
                        Text(
                            text = slot.second,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArtistSlate,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    items(slotHabits, key = { it.id }) { habit ->
                        val animatedAlpha by androidx.compose.animation.core.animateFloatAsState(targetValue = if (habit.isCompleted) 0.6f else 1f)
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (habit.isCompleted) Color(0xFFF1F8E9) else Color.White),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .alpha(animatedAlpha)
                                .clickable { selectedHabitForDetails = habit }
                        ) {
                            Column(modifier = Modifier.animateContentSize().padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.title,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (habit.isCompleted) ArtistSlate else ArtistInk,
                                            textDecoration = if (habit.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (habit.habitStreak > 0) {
                                                Surface(
                                                    color = Color(0xFFFEF3C7),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.padding(end = 8.dp)
                                                ) {
                                                    Text(
                                                        "🔥 ${habit.habitStreak} Streak",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFD97706),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            if (habit.hasReminder && habit.dueTime.isNotEmpty()) {
                                                Icon(Icons.Default.Schedule, contentDescription = "Schedule", tint = ArtistPinkAccent, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(text = habit.dueTime, fontSize = 12.sp, color = ArtistPinkAccent, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable { onToggle(habit) }
                                            .background(if (habit.isCompleted) Color(0xFF4CAF50) else Color(0xFFF1F5F9))
                                            .border(2.dp, if (habit.isCompleted) Color.Transparent else ArtistBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (habit.isCompleted) {
                                            Icon(Icons.Default.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    if (selectedHabitForDetails != null) {
        HabitDetailsModal(
            habit = selectedHabitForDetails!!,
            onDismiss = { selectedHabitForDetails = null },
            onEdit = {
                selectedHabitForDetails = null
                onEditTask(it)
            },
            onDelete = {
                selectedHabitForDetails = null
                onDelete(it)
            }
        )
    }
}

@Composable
fun HabitDetailsModal(
    habit: Task,
    onDismiss: () -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onDismiss() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(text = "Habit Details", fontSize = 12.sp, color = ArtistSlate, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = habit.title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = ArtistInk)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (habit.detailNote.isNotBlank()) {
                        Text(text = habit.detailNote, fontSize = 14.sp, color = ArtistSlate)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Current Streak", fontSize = 11.sp, color = ArtistSlate)
                            Text("🔥 ${habit.habitStreak} days", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                        }
                        Column {
                            Text("Schedule", fontSize = 11.sp, color = ArtistSlate)
                            Text("${habit.repeatInterval}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Analytics 📈", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Completion rate and history graphs will appear here.", fontSize = 12.sp, color = ArtistSlate)
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { onEdit(habit) }) { Text("Edit") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { onDelete(habit) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))) { Text("Delete", color = Color.White) }
                    }
                }
            }
        }
    }
}

// TAB: TASKS
@Composable
fun TasksTabContent(
    tasks: List<Task>,
    onAddClick: () -> Unit,
    onToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onEditTask: (Task) -> Unit,
    onMoveTaskUp: (Task) -> Unit = {},
    onMoveTaskDown: (Task) -> Unit = {},
    isCategoryVisible: Boolean = true,
    isPriorityVisible: Boolean = true,
    isHabitStreakVisible: Boolean = true,
    onDateClick: ((String) -> Unit)? = null,
    onStartFocus: (Task) -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    var activeFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    val categories = listOf("All", "💼 Work", "📚 Study", "🏠 Personal", "🛒 Shopping", "💰 Finance", "🎯 Goals", "🎨 Creative", "👨👩👧 Family", "🚀 Projects")

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date()) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Main title with actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Routine",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = CocoaDark
                )
            )

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Task", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Task", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
                    // Category Filter Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = activeFilter == cat
                            val bgColor = if (isSelected) CoralPrimary else MaterialTheme.colorScheme.surfaceVariant
                            val borderCol = if (isSelected) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            val textCol = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgColor)
                                    .border(1.5.dp, borderCol, RoundedCornerShape(16.dp))
                                    .clickable { activeFilter = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    color = textCol,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Active Search Bar
                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 13.sp, 
                            color = CocoaDark,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        decorationBox = { innerTextField ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White, RoundedCornerShape(24.dp))
                                    .border(1.5.dp, ArtistLavenderAccent.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Search, 
                                    contentDescription = "Search", 
                                    tint = ArtistPlum, 
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search your daily tasks...", 
                                            fontSize = 13.sp, 
                                            color = CocoaMedium.copy(alpha = 0.6f)
                                        )
                                    }
                                    innerTextField()
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Clear, 
                                            contentDescription = "Clear Search", 
                                            tint = ArtistPlum, 
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Filter tasks list
                    val filteredTasks = remember(tasks, activeFilter, searchQuery) {
                        tasks.filter {
                            (activeFilter == "All" || it.category == activeFilter) &&
                            (searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true))
                        }
                    }

                    val activeTasks = remember(filteredTasks, todayStr) {
                        filteredTasks.filter { !it.isCompleted }.sortedWith(compareBy<Task> { task ->
                            // Deadline protection: Sort by due date if it's approaching
                            if (task.dueDate.isNotEmpty()) {
                                val isOverdue = task.dueDate < todayStr
                                val isDueToday = task.dueDate == todayStr
                                when {
                                    isOverdue -> 0
                                    isDueToday -> 1
                                    else -> 2
                                }
                            } else {
                                3
                            }
                        }.thenBy { it.dueDate }.thenByDescending { it.priorityTag.isNotEmpty() })
                    }
                    
                    val completedTasks = remember(filteredTasks) {
                        filteredTasks.filter { it.isCompleted }
                    }

                    if (filteredTasks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("☕", fontSize = 48.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "All clean! No matching tasks found.",
                                    color = CocoaMedium,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeTasks.isNotEmpty()) {
                                items(activeTasks, key = { it.id }) { task ->
                                    TaskRowItem(
                                        task = task,
                                        onToggle = onToggle,
                                        onDelete = onDelete,
                                        onClick = onEditTask,
                                        onMoveUp = { onMoveTaskUp(task) },
                                        onMoveDown = { onMoveTaskDown(task) },
                                        isCategoryVisible = isCategoryVisible,
                                        isPriorityVisible = isPriorityVisible,
                                        isHabitStreakVisible = isHabitStreakVisible,
                                        onDateClick = onDateClick,
                                        onStartFocus = onStartFocus
                                    )
                                }
                            }

                            if (completedTasks.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Completed Tasks",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            color = ArtistPlum
                                        ),
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                                    )
                                }
                                items(completedTasks, key = { it.id }) { task ->
                                    TaskRowItem(
                                        task = task,
                                        onToggle = onToggle,
                                        onDelete = onDelete,
                                        onClick = onEditTask,
                                        isCategoryVisible = isCategoryVisible,
                                        isPriorityVisible = isPriorityVisible,
                                        isHabitStreakVisible = isHabitStreakVisible,
                                        onDateClick = onDateClick,
                                        onStartFocus = onStartFocus
                                    )
                                }
                            }
                        }
                    }
                }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun TaskRowItem(
    task: Task,
    onToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onClick: (Task) -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    isCategoryVisible: Boolean = true,
    isPriorityVisible: Boolean = true,
    isHabitStreakVisible: Boolean = true,
    onDateClick: ((String) -> Unit)? = null,
    onStartFocus: ((Task) -> Unit)? = null
) {
    val completeScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1.01f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
    )

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var dragOffsetY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val dragModifier = if (onMoveUp != null && onMoveDown != null && !task.isCompleted) {
        Modifier.pointerInput(task.id) {
            detectDragGesturesAfterLongPress(
                onDragStart = { _: androidx.compose.ui.geometry.Offset ->
                    isDragging = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDragEnd = {
                    isDragging = false
                    dragOffsetY = 0f
                },
                onDragCancel = {
                    isDragging = false
                    dragOffsetY = 0f
                },
                onDrag = { change: androidx.compose.ui.input.pointer.PointerInputChange, dragAmount: androidx.compose.ui.geometry.Offset ->
                    change.consume()
                    dragOffsetY += dragAmount.y
                    if (dragOffsetY < -120f) {
                        onMoveUp()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragOffsetY = 0f
                    } else if (dragOffsetY > 120f) {
                        onMoveDown()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragOffsetY = 0f
                    }
                }
            )
        }
    } else Modifier

    val todayDateStr = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
    }
    val isOverdue = remember(task.dueDate, task.isCompleted, todayDateStr) {
        !task.isCompleted && !task.dueDate.isNullOrBlank() && task.dueDate <= todayDateStr
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (task.isCompleted) Color.White.copy(alpha = 0.6f) else Color.White,
        border = BorderStroke(
            width = if (isOverdue) 2.5.dp else 2.dp,
            color = when {
                task.isCompleted -> ArtistLavender
                isOverdue -> Color(0xFFFCA5A5) // beautiful warning red border
                isDragging -> ArtistPlum
                else -> ArtistBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(if (isDragging) 1.04f else completeScale)
            .padding(horizontal = 2.dp)
            .graphicsLayer {
                translationY = dragOffsetY
            }
            .then(dragModifier)
            .clickable { onClick(task) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Sketched checkbox outline matching Artistic Flair
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (task.isCompleted) ArtistLavenderAccent else ArtistPink.copy(alpha = 0.4f)
                        )
                        .border(
                            2.dp,
                            if (task.isCompleted) ArtistLavenderAccent else ArtistPlum,
                            CircleShape
                        )
                        .clickable { onToggle(task) },
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Done",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Cozy sticker emoji
                        val stickerEmoji = when (task.imageUri) {
                            "home" -> "🏡 "
                            "work" -> " "
                            "fitness" -> " "
                            "treat" -> "🍰 "
                            "cart" -> " "
                            "idea" -> " "
                            "flower" -> "🌸 "
                            else -> null
                        }
                        if (stickerEmoji != null) {
                            Text(stickerEmoji, fontSize = 16.sp)
                        }

                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = if (task.isCompleted) ArtistSlate else ArtistInk,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!task.detailNote.isNullOrBlank()) {
                        Text(
                            text = task.detailNote,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = ArtistSlate.copy(alpha = 0.8f),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        if (false /* Removed under task category requirement */) {
                            val categoryEmoji = when (task.category) {
                                "Work" -> ""
                                "Health" -> ""
                                "Chill" -> ""
                                "Personal" -> ""
                                "Finance" -> ""
                                "Groceries" -> ""
                                "Ideas" -> ""
                                else -> ""
                            }
                            Box(
                                modifier = Modifier
                                    .background(ArtistPlum.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                    .border(1.dp, ArtistPlum.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$categoryEmoji ${task.category}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistPlum
                                )
                            }
                        }
                        if (task.isHabit && isHabitStreakVisible) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Repeating Habit",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        
                        val createdDateStr = remember(task.createdAt) { java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault()).format(java.util.Date(task.createdAt)) }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Created",
                                tint = ArtistPink,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = createdDateStr,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ArtistPink
                            )
                        }
                        
                        if (!task.detailNote.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Has detail note",
                                tint = ArtistPlum.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        // Due date & time badge
                        if (!task.dueDate.isNullOrBlank()) {
                            val timeStr = if (!task.dueTime.isNullOrBlank()) " @ ${task.dueTime}" else ""
                            val isToday = task.dueDate == todayDateStr
                            val sdf = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()) }
                            val nearDateStr = remember {
                                val c = Calendar.getInstance()
                                c.add(Calendar.DAY_OF_YEAR, 2)
                                sdf.format(c.time)
                            }
                            val isNear = task.dueDate > todayDateStr && task.dueDate <= nearDateStr
                            
                            val badgeBg: Color
                            val badgeBorder: Color
                            val badgeText: Color
                            val badgeIcon: ImageVector
                            
                            when {
                                task.isCompleted -> {
                                    badgeBg = ArtistSurface
                                    badgeBorder = ArtistBorder
                                    badgeText = ArtistSlate
                                    badgeIcon = Icons.Default.CalendarToday
                                }
                                isOverdue && isToday -> {
                                    badgeBg = Color(0xFFFFEEEA)
                                    badgeBorder = Color(0xFFFED7AA)
                                    badgeText = Color(0xFFC2410C)
                                    badgeIcon = Icons.Default.Warning
                                }
                                isOverdue -> {
                                    badgeBg = Color(0xFFFEF2F2)
                                    badgeBorder = Color(0xFFFCA5A5)
                                    badgeText = Color(0xFFDC2626)
                                    badgeIcon = Icons.Default.Error
                                }
                                isNear -> {
                                    badgeBg = Color(0xFFFFF7ED)
                                    badgeBorder = Color(0xFFFFEDD5)
                                    badgeText = Color(0xFFF97316)
                                    badgeIcon = Icons.Default.CalendarToday
                                }
                                else -> {
                                    badgeBg = ArtistSurface
                                    badgeBorder = ArtistBorder
                                    badgeText = ArtistSlate
                                    badgeIcon = Icons.Default.CalendarToday
                                }
                            }
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = if (onDateClick != null) {
                                    Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDateClick(task.dueDate)
                                    }
                                } else Modifier
                            ) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = "Due Date",
                                    tint = badgeText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${task.dueDate}$timeStr",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeText
                                )
                            }
                        }
                        // Repeat interval badge
                        if (!task.repeatInterval.isNullOrBlank() && task.repeatInterval != "None") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🔁 ${task.repeatInterval}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistPlum
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Play focus button
                if (!task.isCompleted && onStartFocus != null) {
                    IconButton(onClick = { onStartFocus(task) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Start Focus Session",
                            tint = Color(0xFFFF6B6B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                // Drag and drop is supported via press and hold, arrow buttons are removed. Include a beautiful drag status indicator.
                if (!task.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Press and hold task to reorder",
                        tint = ArtistPlum.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp).padding(end = 4.dp)
                    )
                }
                IconButton(onClick = { onDelete(task) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = ArtistPlum.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// TAB: COZY CUSTOM CALENDAR
@Composable
fun CalendarTabContent(
    events: List<Event>,
    tasks: List<Task>,
    selectedDate: String,
    onDateSelect: (String) -> Unit,
    onAddClick: () -> Unit,
    onDeleteEvent: (Event) -> Unit,
    onToggleTask: (Task) -> Unit,
    onAddScheduleAtHour: (Int) -> Unit = {},
    onEditEvent: (Event) -> Unit = {},
    onToggleEvent: (Event) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    
    // Generate dates: 30 days before today to 60 days after
    val dateList = remember {
        val list = mutableListOf<Calendar>()
        val today = Calendar.getInstance()
        today.add(Calendar.DAY_OF_YEAR, -30)
        for (i in 0..90) {
            val c = Calendar.getInstance()
            c.time = today.time
            c.add(Calendar.DAY_OF_YEAR, i)
            list.add(c)
        }
        list
    }
    
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    
    // We want it to be initially scrolled to today.
    LaunchedEffect(Unit) {
        val targetDateStr = if (selectedDate.isNotEmpty() && selectedDate != todayStr) selectedDate else todayStr
        if (selectedDate.isEmpty() || selectedDate != todayStr) {
            onDateSelect(todayStr)
        }
        val idx = dateList.indexOfFirst {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it.time) == targetDateStr
        }
        if (idx != -1) {
            val targetIdx = (idx - 2).coerceAtLeast(0)
            listState.scrollToItem(targetIdx)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // App Bar / Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum
                    )
                )
                val friendlyHeaderLabel = remember(selectedDate) {
                    try {
                        val inputFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val dateObj = inputFmt.parse(selectedDate)
                        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(dateObj!!)
                    } catch (e: Exception) { selectedDate }
                }

                Text(
                    text = friendlyHeaderLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = ArtistSlate, fontWeight = FontWeight.Bold
                    )
                )
            }

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal Scrollable Dates Strip
        val dayNameFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
        val dateLocalFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(dateList) { dayCal ->
                val dayName = remember(dayCal.timeInMillis) { dayNameFormat.format(dayCal.time) }
                val dayNum = dayCal.get(Calendar.DAY_OF_MONTH)
                val dateStrLocal = remember(dayCal.timeInMillis) { dateLocalFormat.format(dayCal.time) }
                
                val isSelected = selectedDate == dateStrLocal
                val isToday = todayStr == dateStrLocal
                val hasEvents = events.any { it.eventDate == dateStrLocal }

                val bgColor = if (isSelected) ArtistPlum else Color.Transparent
                val contentColor = if (isSelected) Color.White else ArtistInk
                val borderColor = if (isToday && !isSelected) ArtistPlum else Color.Transparent

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable { onDateSelect(dateStrLocal) }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = dayName.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) Color.White.copy(alpha = 0.8f) else ArtistSlate
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dayNum.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (hasEvents) (if (isSelected) Color.White else ArtistPink) else Color.Transparent)
                    )
                }
            }
        }



        val selectedDayEvents = events.filter { it.eventDate == selectedDate }
        val selectedDayTasks = tasks.filter { !it.isHabit && it.dueDate == selectedDate }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                for (hour in 0..23) {
                    val hourLabel = String.format("%02d:00", hour)
                    val ampmLabel = if (hour == 0) "12 AM" else if (hour < 12) "$hour AM" else if (hour == 12) "12 PM" else "${hour - 12} PM"

                    val isCurrentHour = remember(hour, selectedDate, todayStr) {
                        val currentCal = Calendar.getInstance()
                        val currentHour24 = currentCal.get(Calendar.HOUR_OF_DAY)
                        selectedDate == todayStr && hour == currentHour24
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Text(
                            text = ampmLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isCurrentHour) FontWeight.Black else FontWeight.Bold,
                            color = if (isCurrentHour) ArtistPlum else ArtistSlate,
                            modifier = Modifier.width(48.dp).padding(top = 8.dp)
                        )
                        Box(modifier = Modifier.weight(1f).clickable { onAddScheduleAtHour(hour) }) {
                            HorizontalDivider(color = if (isCurrentHour) ArtistPlum.copy(alpha = 0.5f) else ArtistBorder, modifier = Modifier.padding(top = 14.dp))
                            
                            Column {
                                Spacer(modifier = Modifier.height(18.dp))
                                
                                val eventsInHour = selectedDayEvents.filter { 
                                    try {
                                        val timeStr = it.timeText
                                        val d = timeFormat.parse(timeStr)
                                        val c = Calendar.getInstance()
                                        c.time = d
                                        c.get(Calendar.HOUR_OF_DAY) == hour
                                    } catch (e: Exception) { false }
                                }
                                eventsInHour.forEach { ev ->
                                    EventRowItem(ev, onDeleteEvent, onEditEvent, onToggleEvent)
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                
                                val tasksInHour = selectedDayTasks.filter {
                                    try {
                                        val timeStr = it.dueTime
                                        if (timeStr.isEmpty()) false else {
                                            val d = timeFormat.parse(timeStr)
                                            val c = Calendar.getInstance()
                                            c.time = d
                                            c.get(Calendar.HOUR_OF_DAY) == hour
                                        }
                                    } catch (e: Exception) { false }
                                }
                                tasksInHour.forEach { task ->
                                    TaskCalendarRowItem(task, onToggleTask, showDueDate = false)
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                }
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun TaskCalendarRowItem(
    task: Task,
    onToggle: (Task) -> Unit,
    showDueDate: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (task.isCompleted) Color(0xFFF1F8E9) else Color.White,
        border = BorderStroke(1.5.dp, if (task.isCompleted) Color(0xFFC8E6C9) else ArtistBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (task.isCompleted) Color(0xFF4CAF50) else ArtistPink.copy(alpha = 0.4f)
                        )
                        .border(
                            1.5.dp,
                            if (task.isCompleted) Color(0xFF4CAF50) else ArtistPlum,
                            CircleShape
                        )
                        .clickable { onToggle(task) },
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Done",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (task.isCompleted) Color(0xFF2E7D32) else ArtistInk,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                        )
                        if (task.category.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(ArtistLavender, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = task.category,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistPlum
                                )
                            }
                        }
                    }
                    val detailNoteText = if (task.detailNote.isNotEmpty()) " • ${task.detailNote}" else ""
                    val dueLabel = if (showDueDate && task.dueDate.isNotEmpty()) "Due: ${task.dueDate}$detailNoteText" else if (task.dueTime.isNotEmpty()) "Scheduled at ${task.dueTime}$detailNoteText" else "Task due today$detailNoteText"
                    
                    val sdf = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()) }
                    val todayStr = remember { sdf.format(java.util.Date()) }
                    val nearDateStr = remember {
                        val c = Calendar.getInstance()
                        c.add(Calendar.DAY_OF_YEAR, 2)
                        sdf.format(c.time)
                    }
                    val isOverdue = showDueDate && task.dueDate.isNotEmpty() && task.dueDate < todayStr
                    val isToday = showDueDate && task.dueDate.isNotEmpty() && task.dueDate == todayStr
                    val isNear = showDueDate && task.dueDate.isNotEmpty() && task.dueDate > todayStr && task.dueDate <= nearDateStr
                    
                    val dueDateColor = when {
                        isOverdue || isToday -> Color(0xFFDC2626)
                        isNear -> Color(0xFFF97316)
                        showDueDate -> ArtistSlate
                        else -> ArtistSlate
                    }
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (showDueDate && task.dueDate.isNotEmpty()) Icons.Default.CalendarToday else if (task.dueTime.isNotEmpty()) Icons.Default.Schedule else Icons.Default.Task,
                            contentDescription = null,
                            tint = dueDateColor,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = dueLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = dueDateColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HabitCalendarRowItem(
    task: Task,
    onToggle: (Task) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (task.isCompleted) Color(0xFFF1F8E9) else Color.White,
        border = BorderStroke(1.5.dp, if (task.isCompleted) Color(0xFFC8E6C9) else ArtistBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (task.isCompleted) Color(0xFF4CAF50) else ArtistPink.copy(alpha = 0.4f)
                        )
                        .border(
                            1.5.dp,
                            if (task.isCompleted) Color(0xFF4CAF50) else ArtistPlum,
                            CircleShape
                        )
                        .clickable { onToggle(task) },
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Done",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (task.isCompleted) Color(0xFF2E7D32) else ArtistInk,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (task.isCompleted) Icons.Default.LocalFireDepartment else Icons.Default.Repeat,
                            contentDescription = null,
                            tint = if (task.isCompleted) Color(0xFF2E7D32) else ArtistSlate,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (task.isCompleted) "Completed today! Keep going" else "Repeated everyday • Click to tick off",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (task.isCompleted) Color(0xFF2E7D32) else ArtistSlate
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EventRowItem(event: Event, onDelete: (Event) -> Unit, onEdit: (Event) -> Unit = {}, onToggle: (Event) -> Unit = {}) {
    val blockColor = remember(event.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(event.colorHex))
        } catch (e: Exception) {
            ArtistPlum
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (event.isCompleted) Color(0xFFF1F8E9) else Color.White,
        border = BorderStroke(2.dp, if (event.isCompleted) Color(0xFFC8E6C9) else ArtistBorder),
        modifier = Modifier.fillMaxWidth().clickable { onEdit(event) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Checkbox / Emoji Box
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (event.isCompleted) Color(0xFF4CAF50).copy(alpha = 0.20f) else blockColor.copy(alpha = 0.20f))
                        .border(2.dp, if (event.isCompleted) Color(0xFF4CAF50) else blockColor, RoundedCornerShape(16.dp))
                        .clickable { onToggle(event) },
                    contentAlignment = Alignment.Center
                ) {
                    if (event.isCompleted) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Completed", tint = Color(0xFF4CAF50), modifier = Modifier.size(24.dp))
                    } else {
                        val imageVector = when (event.iconEmoji) {
                            "restaurant" -> Icons.Default.Restaurant
                            "directions_bike" -> Icons.Default.DirectionsBike
                            "pets" -> Icons.Default.Pets
                            "menu_book" -> Icons.Default.MenuBook
                            "cake" -> Icons.Default.Cake
                            "laptop_mac" -> Icons.Default.LaptopMac
                            "palette" -> Icons.Default.Palette
                            "local_cafe" -> Icons.Default.LocalCafe
                            else -> Icons.Default.Star
                        }
                        Icon(imageVector = imageVector, contentDescription = null, tint = blockColor, modifier = Modifier.size(24.dp))
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = if (event.isCompleted) ArtistSlate else ArtistInk,
                            textDecoration = if (event.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "⏰ " + event.timeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArtistSlate
                        )
                        if (event.note.isNotEmpty()) {
                            Text(
                                text = "• " + event.note,
                                fontSize = 11.sp,
                                color = ArtistSlate.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(onClick = { onDelete(event) }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete Event",
                    tint = ArtistPlum.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// -----------------------------------------------------------------
// TAB: COZY STICKY NOTES WITH APPLE NOTES DESIGN MODULES
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NotesTabContent(
    notes: List<Note>,
    onAddClick: () -> Unit,
    onDeleteNote: (Note) -> Unit,
    onViewNote: (Note) -> Unit,
    onMoveNoteUp: (Note) -> Unit = {},
    onMoveNoteDown: (Note) -> Unit = {},
    onPinToggle: (Note) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All Notes 📁") }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderInputText by remember { mutableStateOf("") }
    
    // Dynamic folders tracker
    var customFolders by remember { mutableStateOf(listOf("Personal", "Work", "Drafts", "Receipts", "Secrets")) }
    val allFolders = remember(customFolders) { listOf("All Notes", "Pinned Notes") + customFolders + listOf("+ Custom Folder") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Cozy Notes",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum
                    )
                )
                Text(
                    text = "Apple Notes Premium System",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = ArtistSlate,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = ArtistPink, contentColor = ArtistInk),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Note", tint = ArtistInk, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Note", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        // Folder/Category Filter Chips Row (Apple Notes Style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            allFolders.forEach { folderOpt ->
                val isSelected = selectedFolder == folderOpt
                val chipColor = if (isSelected) ArtistPlum else Color(0xFFF0EBE0)
                val contentColor = if (isSelected) Color.White else ArtistInk.copy(alpha = 0.8f)
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(chipColor)
                        .clickable {
                            if (folderOpt == "+ Custom Folder") {
                                showCreateFolderDialog = true
                            } else {
                                selectedFolder = folderOpt
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = folderOpt,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search through titles, body contents, folders or tags
        androidx.compose.foundation.text.BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = ArtistInk),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .border(1.dp, ArtistPlum, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search, 
                        contentDescription = "Search", 
                        tint = ArtistSlate.copy(alpha = 0.7f), 
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search typed text, tags, scanned folders...", fontSize = 12.sp, color = ArtistSlate.copy(alpha = 0.6f))
                        }
                        innerTextField()
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Clear, 
                                contentDescription = "Clear Search", 
                                tint = ArtistSlate.copy(alpha = 0.7f), 
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Apply filters
        val filteredNotes = notes.filter { note ->
            val matchesSearch = note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true) ||
                    note.tag.contains(searchQuery, ignoreCase = true) ||
                    note.folder.contains(searchQuery, ignoreCase = true)
            
            val matchesFolder = when (selectedFolder) {
                "All Notes 📁" -> true
                "Pinned Notes 📌" -> note.isPinned
                else -> {
                    // Extract alphanumeric name to verify matching
                    val fClean = selectedFolder.replace(Regex("[^a-zA-Z0-9]"), "").trim().lowercase()
                    val noteFClean = note.folder.replace(Regex("[^a-zA-Z0-9]"), "").trim().lowercase()
                    noteFClean == fClean
                }
            }
            matchesSearch && matchesFolder
        }

        if (filteredNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📝", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No results found!" else "Cabinet Folder is empty!",
                        color = ArtistSlate,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        } else {
            // Apple Notes grouping list: Pinned vs standard
            val pinnedList = filteredNotes.filter { it.isPinned }
            val standardList = filteredNotes.filter { !it.isPinned }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (pinnedList.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = "Pinned Header", tint = ArtistPink, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "PINNED NOTES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = ArtistPink,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                    
                    item {
                        androidx.compose.foundation.layout.FlowRow(
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pinnedList.forEach { note ->
                                NoteStickyItem(
                                    note = note,
                                    onView = onViewNote,
                                    onDelete = onDeleteNote,
                                    onPinToggle = { onPinToggle(note) },
                                    modifier = Modifier.fillMaxWidth(0.48f)
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = ArtistBorder.copy(alpha = 0.5f), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                if (standardList.isNotEmpty()) {
                    if (pinnedList.isNotEmpty()) {
                        item {
                            Text(
                                "ALL NOTES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = ArtistSlate,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    item {
                        androidx.compose.foundation.layout.FlowRow(
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            standardList.forEach { note ->
                                NoteStickyItem(
                                    note = note,
                                    onView = onViewNote,
                                    onDelete = onDeleteNote,
                                    onPinToggle = { onPinToggle(note) },
                                    onMoveUp = { onMoveNoteUp(note) },
                                    onMoveDown = { onMoveNoteDown(note) },
                                    modifier = Modifier.fillMaxWidth(0.48f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom folder dialog launcher
    if (showCreateFolderDialog) {
        Dialog(onDismissRequest = { showCreateFolderDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, ArtistBorder),
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("New Folder 📁", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = ArtistPlum))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Type a prefix name for hierarchical sorting of your sticky notes.", fontSize = 12.sp, color = ArtistSlate)
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    OutlinedTextField(
                        value = folderInputText,
                        onValueChange = { folderInputText = it },
                        placeholder = { Text("e.g. Travel Logs ✈️") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(18.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showCreateFolderDialog = false }) {
                            Text("Cancel", color = ArtistSlate)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (folderInputText.isNotBlank()) {
                                    val formatted = folderInputText.trim()
                                    customFolders = customFolders + formatted
                                    selectedFolder = formatted
                                }
                                showCreateFolderDialog = false
                                folderInputText = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum)
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteStickyItem(
    note: Note,
    onView: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onPinToggle: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    val noteBgColor = remember(note.colorHex) {
        try {
            val parsed = android.graphics.Color.parseColor(note.colorHex)
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(parsed, hsv)
            hsv[1] = (hsv[1] * 0.35f).coerceIn(0f, 0.12f)
            hsv[2] = 0.99f
            Color(android.graphics.Color.HSVToColor(hsv))
        } catch (e: Exception) {
            Color(0xFFFFFDFC)
        }
    }

    val dateStr = remember(note.timestamp) {
        try {
            SimpleDateFormat("MM/dd/yy", Locale.getDefault()).format(Date(note.timestamp))
        } catch (e: Exception) {
            ""
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(noteBgColor)
            .border(1.dp, Color(0xFFE2DDD1), RoundedCornerShape(16.dp))
            .clickable { onView(note) }
            .padding(12.dp)
            .height(138.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Card top row tags and operations
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (note.isPinned) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = ArtistPink,
                                modifier = Modifier.size(10.dp).padding(end = 3.dp)
                            )
                        }
                        Text(
                            text = if (note.tag.startsWith("#")) note.tag.lowercase() else "#${note.tag.lowercase()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArtistPlum.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Note options",
                                tint = ArtistPlum.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (note.isPinned) "📌 Unpin Note" else "📌 Pin Note", fontSize = 13.sp) },
                                onClick = {
                                    showMenu = false
                                    onPinToggle()
                                }
                            )

                            if (onMoveUp != null && !note.isPinned) {
                                DropdownMenuItem(
                                    text = { Text("⬆️ Move Up", fontSize = 13.sp) },
                                    onClick = {
                                        showMenu = false
                                        onMoveUp()
                                    }
                                )
                            }

                            if (onMoveDown != null && !note.isPinned) {
                                DropdownMenuItem(
                                    text = { Text("⬇️ Move Down", fontSize = 13.sp) },
                                    onClick = {
                                        showMenu = false
                                        onMoveDown()
                                    }
                                )
                            }

                            DropdownMenuItem(
                                text = { Text("🗑️ Delete", fontSize = 13.sp) },
                                onClick = {
                                    showMenu = false
                                    onDelete(note)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.isLocked) {
                        Icon(Icons.Default.Lock, contentDescription = "Locked Note", tint = ArtistPlum.copy(alpha = 0.8f), modifier = Modifier.size(12.dp).padding(end = 3.dp))
                    }
                    if (note.isCode) {
                        Icon(Icons.Default.Code, contentDescription = "Code Note", tint = ArtistPlum.copy(alpha = 0.8f), modifier = Modifier.size(12.dp).padding(end = 3.dp))
                    }
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtistInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Locked notes hide content snippet
                if (note.isLocked) {
                    Text(
                        text = "🔒 Secure Locked Note.\nEnter passcode to reveal contents.",
                        fontSize = 11.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = ArtistSlate.copy(alpha = 0.6f),
                        maxLines = 3,
                        lineHeight = 14.sp
                    )
                } else {
                    val cardAnnotated = remember(note.content) {
                        parseNoteMarkup(note.content)
                    }

                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            withStyle(style = androidx.compose.ui.text.SpanStyle(
                                color = ArtistInk.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Normal
                            )) {
                                append("$dateStr  ")
                            }
                            append(cardAnnotated)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ArtistSlate,
                            fontFamily = if (note.isCode) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                            fontSize = if (note.isCode) 10.sp else 11.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp
                    )
                }
            }

            // Bottom attachment presence triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Folder stamp
                Text(
                    text = note.folder.trim(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = ArtistSlate.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Render badges
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (note.audioPath.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ArtistPlum.copy(alpha = 0.1f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text("🎙️ Audio Memo", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                        }
                    }
                    if (note.imageUris.isNotBlank()) {
                        val isSketch = note.imageUris.startsWith("sketch://")
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSketch) Color(0xFFE8F5E9) else Color(0xFFE3F2FD))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (isSketch) "🎨 Sketch" else "🖼️ Photo",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSketch) Color(0xFF2E7D32) else Color(0xFF1565C0)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// TAB: MONEY MANAGEMENT
@Composable
fun MoneyTabContent(
    transactions: List<Transaction>,
    totalBalance: Double,
    totalIncome: Double,
    totalExpense: Double,
    onAddClick: () -> Unit,
    onDelete: (Transaction) -> Unit,
    appCurrency: String = "₹"
) {
    val df = remember(appCurrency) { DecimalFormat("${appCurrency}#,##0.00") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Piggy Manager",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = ArtistPlum
                )
            )

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Paid, contentDescription = "Add Transaction", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Record", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // "Artistic Flair" Balance Overview Card
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = ArtistSurface,
            border = BorderStroke(2.dp, ArtistBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "CURRENT PIGGY VALUE 🪙",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = ArtistSlate,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = df.format(totalBalance),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistInk
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                HorizontalDivider(color = ArtistBorder, thickness = 2.dp)

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Incomes 📈", fontSize = 10.sp, fontWeight = FontWeight.Black, color = ArtistSlate)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = df.format(totalIncome),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF2E7D32) // Deep emerald green
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(30.dp)
                            .background(ArtistBorder)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Expenses 📉", fontSize = 10.sp, fontWeight = FontWeight.Black, color = ArtistSlate)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = df.format(totalExpense),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = ArtistPlum // Plum expense color
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Balance ratio custom drawing
        Text(
            text = "Expense-to-Income Tracker",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                color = ArtistSlate,
                letterSpacing = 1.sp
            ),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        val totalFlowVal = totalIncome + totalExpense
        val expenseRatio = if (totalFlowVal > 0) (totalExpense / totalFlowVal).toFloat() else 0.5f

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(ArtistLavenderAccent) // Saturated light purple indicating income flow
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(expenseRatio)
                    .background(ArtistPinkAccent) // Soft glowing pink indicating expense flow
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Cash History",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Black,
                color = ArtistInk
            ),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🪙", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No coins recorded. Click 'Add Record'!",
                        color = ArtistSlate,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions, key = { it.id }) { tr ->
                    TransactionRowItem(tr, onDelete, appCurrency)
                }
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    tr: Transaction,
    onDelete: (Transaction) -> Unit,
    appCurrency: String = "₹"
) {
    val df = remember(appCurrency) { DecimalFormat("${appCurrency}#,##0.00") }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(2.dp, ArtistBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Category Tag
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (tr.isIncome) ArtistLavender.copy(alpha = 0.6f) else ArtistPink.copy(alpha = 0.6f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val categoryParts = tr.category.split(" ")
                    val categoryEmoji = if (categoryParts.size > 1) categoryParts.last() else "🪙"
                    Text(text = categoryEmoji, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = tr.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = ArtistInk
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr.dateStr + " • " + tr.category.split(" ").first(),
                        fontSize = 11.sp,
                        color = ArtistSlate,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = (if (tr.isIncome) "+" else "-") + df.format(tr.amount),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = if (tr.isIncome) Color(0xFF2E7D32) else ArtistPlum
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = { onDelete(tr) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete entry",
                        tint = ArtistPlum.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HabitDialog(
    taskToEdit: Task? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, priority: String, isHabit: Boolean, dueDate: String, dueTime: String, hasReminder: Boolean, repeatInterval: String, imageUri: String?, detailNote: String) -> Unit
) {
    val initialParts = taskToEdit?.imageUri?.split("|")
    val initialStickerId = initialParts?.getOrNull(0)?.takeIf { it.isNotBlank() }
    val initialColorHex = initialParts?.getOrNull(1)?.takeIf { it.isNotBlank() }

    var title by remember { mutableStateOf(taskToEdit?.title ?: "") }
    var detailNote by remember { mutableStateOf(taskToEdit?.detailNote ?: "") }
    var selectedCategory by remember { mutableStateOf((taskToEdit?.category?.takeIf { it.isNotBlank() }) ?: "💼 Work") }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var selectedPriority by remember { mutableStateOf((taskToEdit?.priorityTag?.takeIf { it.isNotBlank() }) ?: "") }
    var isHabit = true
    var dueDate by remember { mutableStateOf(taskToEdit?.dueDate ?: "") }
    var dueTime by remember { mutableStateOf((taskToEdit?.dueTime?.takeIf { it.isNotBlank() }) ?: "08:00 AM") }
    var hasReminder by remember { mutableStateOf(taskToEdit?.hasReminder ?: true) }
    
    val initialRepeat = taskToEdit?.repeatInterval?.takeIf { it != "None" } ?: "Daily"
    val isBuiltInRepeat = listOf("Daily", "Weekdays", "Weekends", "Weekly", "Monthly", "Yearly").contains(initialRepeat)
    
    var repeatInterval by remember { mutableStateOf(if (isBuiltInRepeat) initialRepeat else "Custom") }
    var customRepeatValue by remember { mutableStateOf(if (isBuiltInRepeat) "Every 3 days" else initialRepeat) }
    
    var selectedSticker by remember { mutableStateOf<String?>(initialStickerId) }
    var selectedColor by remember { mutableStateOf<String?>(initialColorHex) }

    var showTimePanel by remember { mutableStateOf(false) }
    var showRepeatPanel by remember { mutableStateOf(false) }
    var showStickerPanel by remember { mutableStateOf(false) }

    val categories = listOf("💼 Work", "📚 Study", "🏠 Personal", "🛒 Shopping", "💰 Finance", "🎯 Goals", "🎨 Creative", "👨👩👧 Family", "🚀 Projects")
    val priorities = listOf("Priority", "Chill", "Urgent")
    val repeatOptions = listOf("Daily", "Weekdays", "Weekends", "Weekly", "Monthly", "Yearly", "Custom")

    val context = androidx.compose.ui.platform.LocalContext.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (title.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    val stickers = listOf(
        "🏡 Home Sweet Home" to "home",
        " Workspace Boost" to "work",
        " Fitness Target" to "fitness",
        "🍰 Sweet Celebration" to "treat",
        " Grocery Cart" to "cart",
        " Brilliant Thought" to "idea",
        "🌸 Radiant Flower" to "flower"
    )
    val colors = listOf(
        "Azure" to "#E0F7FA",
        "Mint" to "#E8F5E9",
        "Blush" to "#FCE4EC",
        "Lavender" to "#F3E5F5",
        "Lemon" to "#FFF9C4"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClick = onDismiss,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ArtistBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClick = {},
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding().imePadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Add Habit Routine ✨",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = ArtistPlum
                            )
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Clear, contentDescription = "Close", tint = ArtistSlate)
                        }
                    }

                    // 1. Task Title Single-line input
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = { Text("What habit are you starting?", fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )

                    // Task Extra Note / Mention Input
                    OutlinedTextField(
                        value = detailNote,
                        onValueChange = { detailNote = it },
                        placeholder = { Text("Extra notes or motivation... (Optional)", fontSize = 12.sp) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 2. Project / Category Dropdown Select
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Select Category:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = ArtistSlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ArtistSurface, RoundedCornerShape(12.dp))
                                    .border(1.5.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable { categoryMenuExpanded = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedCategory,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistInk
                                )
                                Icon(
                                    imageVector = if (categoryMenuExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expand dropdown",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            
                            DropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .background(Color.White)
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = cat,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selectedCategory == cat) ArtistPlum else ArtistInk
                                                )
                                                if (selectedCategory == cat) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = ArtistPlum,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedCategory = cat
                                            categoryMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3. Inline Time Picker
                    val timePickerDialog = android.app.TimePickerDialog(
                        context,
                        { _, h, m ->
                            val amPm = if (h < 12) "AM" else "PM"
                            val hr = if (h % 12 == 0) 12 else h % 12
                            val minStr = if (m < 10) "0$m" else "$m"
                            dueTime = "$hr:$minStr $amPm"
                        },
                        8, 0, false
                    )

                    Column {
                        OutlinedButton(
                            onClick = { timePickerDialog.show() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistInk),
                            border = BorderStroke(1.dp, ArtistBorder)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Schedule, contentDescription = "Time", tint = ArtistPlum, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (dueTime.isBlank()) "Select Time" else dueTime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        
                        // Quick Presets
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Morning (07:00 AM)", "08:00 AM", "09:00 AM", "Noon (12:00 PM)", "Evening (06:00 PM)", "Night (09:00 PM)").forEach { presetTimeStr ->
                                val realTimeStr = presetTimeStr.substringAfter("(").substringBefore(")")
                                val label = presetTimeStr.substringBefore(" (")
                                val isSelected = dueTime == realTimeStr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) ArtistPlum.copy(alpha = 0.15f) else Color.Transparent)
                                        .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(8.dp))
                                        .clickable { dueTime = realTimeStr }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(label.ifBlank { realTimeStr }, fontSize = 10.sp, color = if (isSelected) ArtistPlum else ArtistSlate, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 4. Repeat Habits (Always Visible)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ArtistSurface, RoundedCornerShape(16.dp))
                            .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Text("Repeat Habits", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(repeatOptions) { rep ->
                                val isSelected = repeatInterval == rep
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ArtistPlum else Color.White)
                                        .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(10.dp))
                                        .clickable { repeatInterval = rep }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = rep,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else ArtistSlate
                                    )
                                }
                            }
                        }

                        if (repeatInterval == "Custom") {
                            OutlinedTextField(
                                value = customRepeatValue,
                                onValueChange = { customRepeatValue = it },
                                placeholder = { Text("e.g. Every 3 Days, Weekly on Mon", fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                                    focusedBorderColor = ArtistPlum,
                                    unfocusedBorderColor = ArtistBorder,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                        }
                    }

                    // 5. Hide Color Selector behind an icon
                    var showColorPicker by remember { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { showColorPicker = !showColorPicker }.padding(vertical = 8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = "Choose Color", tint = ArtistPlum, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (showColorPicker) "Hide Color Palette" else "Choose Habit Color", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                    }
                    
                    if (showColorPicker) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Card Background Color", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                colors.forEach { (colorName, hex) ->
                                    val isSelected = selectedColor == hex
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(hex)))
                                            .border(2.dp, if (isSelected) ArtistPlum else Color.Transparent, CircleShape)
                                            .clickable {
                                                selectedColor = if (isSelected) null else hex
                                            }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistSlate),
                            border = BorderStroke(1.5.dp, ArtistBorder)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val compiledImageUri = if (selectedSticker != null || selectedColor != null) {
                                        "${selectedSticker ?: ""}|${selectedColor ?: ""}"
                                    } else {
                                        null
                                    }
                                    onSave(
                                        title,
                                        selectedCategory,
                                        selectedPriority,
                                        isHabit,
                                        dueDate,
                                        dueTime,
                                        hasReminder,
                                        if (repeatInterval == "Custom") customRepeatValue else repeatInterval,
                                        compiledImageUri,
                                        detailNote
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White)
                        ) {
                            Text("Create Habit ✨", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- POPUP DIALOG FOR ADDING TASKS ---
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: String,
        priority: String,
        isHabit: Boolean,
        dueDate: String,
        dueTime: String,
        hasReminder: Boolean,
        repeatInterval: String,
        imageUri: String?,
        detailNote: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var detailNote by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("💼 Work") }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var selectedPriority by remember { mutableStateOf("") }
    var isHabit by remember { mutableStateOf(false) }
    var dueDate by remember { mutableStateOf("") }
    var dueTime by remember { mutableStateOf("10:00 AM") }
    var hasReminder by remember { mutableStateOf(true) }
    var repeatInterval by remember { mutableStateOf("None") }
    var customRepeatValue by remember { mutableStateOf("Every 3 days") }
    var selectedSticker by remember { mutableStateOf<String?>(null) }

    // Custom inline accordion panel flags
    var showDatePanel by remember { mutableStateOf(false) }
    var showTimePanel by remember { mutableStateOf(false) }
    var showRepeatPanel by remember { mutableStateOf(false) }
    var showStickerPanel by remember { mutableStateOf(false) }

    val categories = listOf("💼 Work", "📚 Study", "🏠 Personal", "🛒 Shopping", "💰 Finance", "🎯 Goals", "🎨 Creative", "👨👩👧 Family", "🚀 Projects")
    val priorities = listOf("Priority", "Chill", "Urgent")
    val repeatOptions = listOf("None", "Daily", "Weekly", "Monthly", "Custom")

    val context = androidx.compose.ui.platform.LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val stickers = listOf(
        "🏡 Home Sweet Home" to "home",
        " Workspace Boost" to "work",
        " Fitness Target" to "fitness",
        "🍰 Sweet Celebration" to "treat",
        " Grocery Cart" to "cart",
        " Brilliant Thought" to "idea",
        "🌸 Radiant Flower" to "flower"
    )

    val todayDateStr = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date())
    }
    val tomorrowDateStr = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1)
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }
    val nextMondayDateStr = remember {
        val cal = Calendar.getInstance()
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClick = onDismiss,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ArtistBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClick = {},
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding().imePadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Add Cozy Task ✨",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = ArtistPlum
                            )
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Clear, contentDescription = "Close", tint = ArtistSlate)
                        }
                    }

                    // 1. Task Title Single-line input
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = { Text("What needs to be done?", fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )

                    // Task Extra Note / Mention Input
                    OutlinedTextField(
                        value = detailNote,
                        onValueChange = { detailNote = it },
                        placeholder = { Text("Task notes or extra mentions... (Optional)", fontSize = 12.sp) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 2. Project / Category Dropdown Select
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Select Project / Category:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = ArtistSlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ArtistSurface, RoundedCornerShape(12.dp))
                                    .border(1.5.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable { categoryMenuExpanded = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val categoryEmoji = when (selectedCategory) {
                                    "Work" -> ""
                                    "Health" -> ""
                                    "Chill" -> ""
                                    "Personal" -> ""
                                    "Finance" -> ""
                                    "Groceries" -> ""
                                    "Ideas" -> ""
                                    else -> ""
                                }
                                Text(
                                    text = "$categoryEmoji $selectedCategory",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistInk
                                )
                                Icon(
                                    imageVector = if (categoryMenuExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expand dropdown",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            
                            DropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .background(Color.White)
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = {
                                            val itemEmoji = when (cat) {
                                                "Work" -> ""
                                                "Health" -> ""
                                                "Chill" -> ""
                                                "Personal" -> ""
                                                "Finance" -> ""
                                                "Groceries" -> ""
                                                "Ideas" -> ""
                                                else -> ""
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "$itemEmoji $cat",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selectedCategory == cat) ArtistPlum else ArtistInk
                                                )
                                                if (selectedCategory == cat) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = ArtistPlum,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedCategory = cat
                                            categoryMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3. Compact Features Toggle Menu (Manage features by just clicking icons)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ArtistSurface, RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Date toggle icon
                        IconButton(
                            onClick = { showDatePanel = !showDatePanel },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (showDatePanel || dueDate.isNotEmpty()) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Toggle Date Selection",
                                tint = if (showDatePanel || dueDate.isNotEmpty()) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Time toggle icon
                        IconButton(
                            onClick = { showTimePanel = !showTimePanel },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (showTimePanel) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Toggle Time Selection",
                                tint = if (showTimePanel) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Repeat toggle icon (Only shown if hasReminder is true)
                        if (hasReminder) {
                            IconButton(
                                onClick = { showRepeatPanel = !showRepeatPanel },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (showRepeatPanel || repeatInterval != "None") ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = "Toggle Repeat Options",
                                    tint = if (showRepeatPanel || repeatInterval != "None") ArtistPlum else ArtistSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Sticker toggle icon
                        IconButton(
                            onClick = { showStickerPanel = !showStickerPanel },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (showStickerPanel || selectedSticker != null) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Toggle Illustrator Stickers",
                                tint = if (showStickerPanel || selectedSticker != null) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Reminder Toggle Icon (Direct Yes/No toggle state action immediately!)
                        IconButton(
                            onClick = { 
                                hasReminder = !hasReminder 
                                if (!hasReminder) {
                                    repeatInterval = "None"
                                    showRepeatPanel = false
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (hasReminder) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = if (hasReminder) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = "Toggle Notification Reminder On/Off",
                                tint = if (hasReminder) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Habit streak tracker toggle (Direct Habit stream flag state action immediately!)
                        IconButton(
                            onClick = { isHabit = !isHabit },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isHabit) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Toggle Habit Streak Stream Tracker",
                                tint = if (isHabit) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // --- EXPANDABLE PANELS INLINE (Only unrolled when corresponding icon clicked) ---
                    
                    // A. Inline Date Panel
                    if (showDatePanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Target Due Date", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            
                            // Visual Native DatePickerDialog trigger row instead of typing input
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val mCalendar = Calendar.getInstance()
                                        val datePickerDialog = android.app.DatePickerDialog(
                                            context,
                                            { _, year, monthOfYear, dayOfMonth ->
                                                dueDate = String.format("%04d-%02d-%02d", year, monthOfYear + 1, dayOfMonth)
                                            },
                                            mCalendar.get(Calendar.YEAR),
                                            mCalendar.get(Calendar.MONTH),
                                            mCalendar.get(Calendar.DAY_OF_MONTH)
                                        )
                                        datePickerDialog.show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (dueDate.isEmpty()) "Tap to select date..." else "Selected: $dueDate",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dueDate.isEmpty()) ArtistSlate else ArtistInk
                                )
                                Icon(Icons.Default.CalendarToday, contentDescription = "DatePicker", tint = ArtistPlum, modifier = Modifier.size(16.dp))
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val dates = listOf(
                                    "Today" to todayDateStr,
                                    "Tomorrow" to tomorrowDateStr,
                                    "Next Mon" to nextMondayDateStr
                                )
                                dates.forEach { (lbl, dStr) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (dueDate == dStr) ArtistPink else Color.White)
                                            .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                                            .clickable { dueDate = dStr }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(lbl, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }
                            }
                        }
                    }

                    // B. Inline Time Panel
                    if (showTimePanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text("Due Time Alert", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            // Visual Native TimePickerDialog trigger row instead of typing input
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val mCalendar = Calendar.getInstance()
                                        val timePickerDialog = android.app.TimePickerDialog(
                                            context,
                                            { _, sHour, sMinute ->
                                                val ampm = if (sHour < 12) "AM" else "PM"
                                                val displayHour = when {
                                                    sHour == 0 -> 12
                                                    sHour > 12 -> sHour - 12
                                                    else -> sHour
                                                }
                                                dueTime = String.format("%02d:%02d %s", displayHour, sMinute, ampm)
                                            },
                                            mCalendar.get(Calendar.HOUR_OF_DAY),
                                            mCalendar.get(Calendar.MINUTE),
                                            false
                                        )
                                        timePickerDialog.show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (dueTime.isEmpty()) "Tap to select time..." else "Selected: $dueTime",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dueTime.isEmpty()) ArtistSlate else ArtistInk
                                )
                                Icon(Icons.Default.Schedule, contentDescription = "TimePicker", tint = ArtistPlum, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // C. Inline Repeat Recurrence Panel (Only visible if hasReminder is true)
                    if (showRepeatPanel && hasReminder) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Repeat Recurrence Cycle", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeatOptions.forEach { rep ->
                                    val isSelected = repeatInterval == rep
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) ArtistPlum else Color.White)
                                            .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(10.dp))
                                            .clickable { repeatInterval = rep }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = rep,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else ArtistSlate
                                        )
                                    }
                                }
                            }

                            if (repeatInterval == "Custom") {
                                OutlinedTextField(
                                    value = customRepeatValue,
                                    onValueChange = { customRepeatValue = it },
                                    placeholder = { Text("Describe recurrence, e.g., Every 3 Days", fontSize = 11.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                                        focusedBorderColor = ArtistPlum,
                                        unfocusedBorderColor = ArtistBorder,
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    // D. Inline Sticker Panel
                    if (showStickerPanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Illustration Sticker Layout Graphic", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                stickers.forEach { (stickerText, id) ->
                                    val isSelected = selectedSticker == id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) ArtistPink else Color.White)
                                            .border(1.5.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                selectedSticker = if (isSelected) null else id
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(stickerText, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistSlate),
                            border = BorderStroke(1.5.dp, ArtistBorder)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onSave(
                                        title,
                                        selectedCategory,
                                        selectedPriority,
                                        isHabit,
                                        dueDate,
                                        dueTime,
                                        hasReminder,
                                        if (repeatInterval == "Custom") customRepeatValue else repeatInterval,
                                        selectedSticker,
                                        detailNote
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White)
                        ) {
                            Text("Create Cozy ✨", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- POPUP DIALOG FOR HIGHLY EDITING & MANAGING TASKS ---
@Composable
fun EditTaskDialog(
    task: Task,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var detailNote by remember { mutableStateOf(task.detailNote ?: "") }
    var selectedCategory by remember { mutableStateOf(task.category) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var selectedPriority by remember { mutableStateOf(task.priorityTag ?: "") }
    var isHabit by remember { mutableStateOf(task.isHabit) }
    var dueDate by remember { mutableStateOf(task.dueDate ?: "") }
    var dueTime by remember { mutableStateOf(task.dueTime ?: "10:00 AM") }
    var hasReminder by remember { mutableStateOf(task.hasReminder) }
    val isCustomInitial = task.repeatInterval != null && task.repeatInterval !in listOf("None", "Daily", "Weekly", "Monthly")
    var repeatInterval by remember { mutableStateOf(if (isCustomInitial) "Custom" else (task.repeatInterval ?: "None")) }
    var customRepeatValue by remember { mutableStateOf(if (isCustomInitial) task.repeatInterval!! else "Every 3 days") }

    // Custom inline accordion panel flags
    var showDatePanel by remember { mutableStateOf(false) }
    var showTimePanel by remember { mutableStateOf(false) }
    var showRepeatPanel by remember { mutableStateOf(false) }

    val categories = listOf("💼 Work", "📚 Study", "🏠 Personal", "🛒 Shopping", "💰 Finance", "🎯 Goals", "🎨 Creative", "👨👩👧 Family", "🚀 Projects")
    val priorities = listOf("Priority", "Chill", "Urgent")
    val repeatOptions = listOf("None", "Daily", "Weekly", "Monthly", "Custom")

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (title.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    val todayDateStr = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date())
    }
    val tomorrowDateStr = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1)
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }
    val nextMondayDateStr = remember {
        val cal = Calendar.getInstance()
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClick = onDismiss,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ArtistBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClick = {},
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding().imePadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Edit Cozy Task ✏️",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = ArtistPlum,
                                fontSize = 18.sp
                            )
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Clear, contentDescription = "Close", tint = ArtistSlate)
                        }
                    }

                    // 1. Task Title Single-line input
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = { Text("What needs to be done?", fontSize = 13.sp) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = ArtistInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )

                    // Task Extra Note / Mention Input
                    OutlinedTextField(
                        value = detailNote,
                        onValueChange = { detailNote = it },
                        placeholder = { Text("Task notes or extra mentions... (Optional)", fontSize = 12.sp) },
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = ArtistInk,
                            fontSize = 13.sp
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 2. Project / Category Dropdown Select
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Select Project / Category:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = ArtistSlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ArtistSurface, RoundedCornerShape(12.dp))
                                    .border(1.5.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable { categoryMenuExpanded = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val categoryEmoji = when (selectedCategory) {
                                    "Work" -> ""
                                    "Health" -> ""
                                    "Chill" -> ""
                                    "Personal" -> ""
                                    "Finance" -> ""
                                    "Groceries" -> ""
                                    "Ideas" -> ""
                                    else -> ""
                                }
                                Text(
                                    text = "$categoryEmoji $selectedCategory",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistInk
                                )
                                Icon(
                                    imageVector = if (categoryMenuExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expand dropdown",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            
                            DropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .background(Color.White)
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = {
                                            val itemEmoji = when (cat) {
                                                "Work" -> ""
                                                "Health" -> ""
                                                "Chill" -> ""
                                                "Personal" -> ""
                                                "Finance" -> ""
                                                "Groceries" -> ""
                                                "Ideas" -> ""
                                                else -> ""
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "$itemEmoji $cat",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selectedCategory == cat) ArtistPlum else ArtistInk
                                                )
                                                if (selectedCategory == cat) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = ArtistPlum,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedCategory = cat
                                            categoryMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }



                    Spacer(modifier = Modifier.height(2.dp))

                    // 3. Compact Features Toggle Menu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ArtistSurface, RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Date toggle icon
                        IconButton(
                            onClick = { showDatePanel = !showDatePanel },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (showDatePanel || dueDate.isNotEmpty()) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Toggle Date Selection",
                                tint = if (showDatePanel || dueDate.isNotEmpty()) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Time toggle icon
                        IconButton(
                            onClick = { showTimePanel = !showTimePanel },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (showTimePanel) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Toggle Time Selection",
                                tint = if (showTimePanel) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Repeat toggle icon (Only shown if hasReminder is true)
                        if (hasReminder) {
                            IconButton(
                                onClick = { showRepeatPanel = !showRepeatPanel },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (showRepeatPanel || repeatInterval != "None") ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = "Toggle Repeat Options",
                                    tint = if (showRepeatPanel || repeatInterval != "None") ArtistPlum else ArtistSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Reminder Toggle Icon
                        IconButton(
                            onClick = { 
                                hasReminder = !hasReminder
                                if (!hasReminder) {
                                    repeatInterval = "None"
                                    showRepeatPanel = false
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (hasReminder) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = if (hasReminder) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = "Toggle Reminder",
                                tint = if (hasReminder) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Habit streak tracker toggle
                        IconButton(
                            onClick = { isHabit = !isHabit },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isHabit) ArtistPink.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Toggle Habit",
                                tint = if (isHabit) ArtistPlum else ArtistSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // --- EXPANDABLE PANELS INLINE ---

                    // A. Inline Date Panel
                    if (showDatePanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Target Due Date", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            
                            // Native DatePickerDialog Trigger Box!
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val mCalendar = Calendar.getInstance()
                                        val datePickerDialog = android.app.DatePickerDialog(
                                            context,
                                            { _, year, monthOfYear, dayOfMonth ->
                                                dueDate = String.format("%04d-%02d-%02d", year, monthOfYear + 1, dayOfMonth)
                                            },
                                            mCalendar.get(Calendar.YEAR),
                                            mCalendar.get(Calendar.MONTH),
                                            mCalendar.get(Calendar.DAY_OF_MONTH)
                                        )
                                        datePickerDialog.show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (dueDate.isEmpty()) "Tap to select date..." else "Selected: $dueDate",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dueDate.isEmpty()) ArtistSlate else ArtistInk
                                )
                                Icon(Icons.Default.CalendarToday, contentDescription = "DatePicker", tint = ArtistPlum, modifier = Modifier.size(16.dp))
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val dates = listOf(
                                    "Today" to todayDateStr,
                                    "Tomorrow" to tomorrowDateStr,
                                    "Next Mon" to nextMondayDateStr
                                )
                                dates.forEach { (lbl, dStr) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (dueDate == dStr) ArtistPink else Color.White)
                                            .border(1.dp, ArtistBorder, RoundedCornerShape(8.dp))
                                            .clickable { dueDate = dStr }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(lbl, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }
                            }
                        }
                    }

                    // B. Inline Time Panel
                    if (showTimePanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text("Due Time Alert", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            // Native TimePickerDialog Box
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, ArtistBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val mCalendar = Calendar.getInstance()
                                        val timePickerDialog = android.app.TimePickerDialog(
                                            context,
                                            { _, sHour, sMinute ->
                                                val ampm = if (sHour < 12) "AM" else "PM"
                                                val displayHour = when {
                                                    sHour == 0 -> 12
                                                    sHour > 12 -> sHour - 12
                                                    else -> sHour
                                                }
                                                dueTime = String.format("%02d:%02d %s", displayHour, sMinute, ampm)
                                            },
                                            mCalendar.get(Calendar.HOUR_OF_DAY),
                                            mCalendar.get(Calendar.MINUTE),
                                            false
                                        )
                                        timePickerDialog.show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (dueTime.isEmpty()) "Tap to select time..." else "Selected: $dueTime",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dueTime.isEmpty()) ArtistSlate else ArtistInk
                                )
                                Icon(Icons.Default.Schedule, contentDescription = "TimePicker", tint = ArtistPlum, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // C. Inline Repeat Recurrence Panel (Only visible if hasReminder is true)
                    if (showRepeatPanel && hasReminder) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArtistSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, ArtistBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Repeat Recurrence Cycle", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeatOptions.forEach { rep ->
                                    val isSelected = repeatInterval == rep
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) ArtistPlum else Color.White)
                                            .border(1.dp, if (isSelected) ArtistPlum else ArtistBorder, RoundedCornerShape(10.dp))
                                            .clickable { repeatInterval = rep }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = rep,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else ArtistSlate
                                        )
                                    }
                                }
                            }

                            if (repeatInterval == "Custom") {
                                OutlinedTextField(
                                    value = customRepeatValue,
                                    onValueChange = { customRepeatValue = it },
                                    placeholder = { Text("Describe recurrence, e.g., Every 3 Days", fontSize = 11.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                                        focusedBorderColor = ArtistPlum,
                                        unfocusedBorderColor = ArtistBorder,
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    // Task Metadata: Added on & Scheduled for
                    val addedDateAndTime = remember(task.createdAt) {
                        if (task.createdAt > 0L) {
                            val date = java.util.Date(task.createdAt)
                            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                            sdf.format(date)
                        } else {
                            "N/A"
                        }
                    }

                    val scheduledDateAndTime = remember(dueDate, dueTime) {
                        if (dueDate.isNotEmpty()) {
                            "$dueDate ${if (dueTime.isNotEmpty()) "at $dueTime" else ""}".trim()
                        } else {
                            "No scheduled date/time set"
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ArtistSurface, RoundedCornerShape(16.dp))
                            .border(1.5.dp, ArtistBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📅 Created Date/Time:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistSlate
                                )
                                Text(
                                    text = addedDateAndTime,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistInk
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⏰ Scheduled Date/Time:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistSlate
                                )
                                Text(
                                    text = scheduledDateAndTime,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistInk
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistSlate),
                            border = BorderStroke(1.5.dp, ArtistBorder)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onSave(
                                        task.copy(
                                            title = title,
                                            category = selectedCategory,
                                            priorityTag = selectedPriority,
                                            isHabit = isHabit,
                                            dueDate = dueDate,
                                            dueTime = dueTime,
                                            hasReminder = hasReminder,
                                            repeatInterval = if (repeatInterval == "Custom") customRepeatValue else repeatInterval,
                                            detailNote = detailNote
                                        )
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.3f),
                            colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White)
                        ) {
                            Text("Save details 💾", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- POPUP DIALOG FOR ADDING CALENDAR EVENTS ---
@Composable
fun AddEventDialog(
    selectedDate: String,
    eventToEdit: Event? = null,
    initialTime: String? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, time: String, duration: Int, location: String, icon: String, colorHex: String, note: String) -> Unit
) {
    var title by remember { mutableStateOf(eventToEdit?.title ?: "") }
    var timeText by remember { mutableStateOf(eventToEdit?.timeText ?: (initialTime ?: "10:00 AM")) }
    var durationText by remember { mutableStateOf(eventToEdit?.durationMinutes?.toString() ?: "60") }
    var location by remember { mutableStateOf(eventToEdit?.location ?: "") }
    var selectedIconName by remember { mutableStateOf(eventToEdit?.iconEmoji ?: "star") }
    var note by remember { mutableStateOf(eventToEdit?.note ?: "") }

    val iconNames = listOf("star", "restaurant", "directions_bike", "pets", "menu_book", "cake", "laptop_mac", "palette", "local_cafe")
    val pastelColors = listOf("#FFB3BA", "#FFDFBA", "#FFFFD1", "#BFFCC6", "#85E3FF", "#E8D7FF")
    var selectedColor by remember { mutableStateOf(eventToEdit?.colorHex ?: pastelColors[0]) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color.White,
            border = BorderStroke(2.dp, ArtistBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Alofz Plan: Add Event 🌸",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum
                    ),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What are we doing? 🍡", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                        focusedBorderColor = ArtistPlum,
                        unfocusedBorderColor = ArtistBorder
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Time (10:00 AM)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("Mins", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(0.7f)
                    )
                }
                
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Notes", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedBorderColor = ArtistPlum,
                            unfocusedBorderColor = ArtistBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "Pick Icon representation",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistSlate
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    iconNames.forEach { iconName ->
                        val isSelected = selectedIconName == iconName
                        val imageVector = when (iconName) {
                            "restaurant" -> Icons.Default.Restaurant
                            "directions_bike" -> Icons.Default.DirectionsBike
                            "pets" -> Icons.Default.Pets
                            "menu_book" -> Icons.Default.MenuBook
                            "cake" -> Icons.Default.Cake
                            "laptop_mac" -> Icons.Default.LaptopMac
                            "palette" -> Icons.Default.Palette
                            "local_cafe" -> Icons.Default.LocalCafe
                            else -> Icons.Default.Star
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) ArtistLavender.copy(alpha = 0.6f) else Color.Transparent)
                                .clickable { selectedIconName = iconName },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = imageVector, contentDescription = iconName, modifier = Modifier.size(20.dp), tint = ArtistPlum)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "Pick Highlight color",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistSlate
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pastelColors.forEach { colorString ->
                        val colorVal = Color(android.graphics.Color.parseColor(colorString))
                        val isSelected = selectedColor == colorString

                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(colorVal)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) ArtistInk else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorString }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistSlate),
                        border = BorderStroke(1.5.dp, ArtistBorder)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { 
                            if (title.isNotBlank()) {
                                val duration = durationText.toIntOrNull() ?: 60
                                onSave(title, timeText, duration, location, selectedIconName, selectedColor, note)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- POPUP DIALOG FOR ADDING NOTES ---
@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, colorHex: String, tag: String, imageUris: String, isFormatted: Boolean, isLocked: Boolean, folder: String, audioPath: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var contentValue by remember { mutableStateOf(TextFieldValue("")) }
    var tag by remember { mutableStateOf("Thoughts") }
    var imageUris by remember { mutableStateOf("") }
    var isFormatted by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf("All Notes") }

    val attachmentsList = remember { mutableStateOf(emptyList<NoteSticker>()) }
    val checklistItems = remember { mutableStateOf(emptyList<NoteCheckItem>()) }

    val updateExtraData = { newAttachments: List<NoteSticker>, newChecklist: List<NoteCheckItem> ->
        attachmentsList.value = newAttachments
        checklistItems.value = newChecklist
        imageUris = serializeNoteExtraData(NoteExtraData(newAttachments, newChecklist))
    }
    
    // Audio recorder states
    val context = androidx.compose.ui.platform.LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var audioPathState by remember { mutableStateOf("") }
    var recorderInstance by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var recordingDurationSec by remember { mutableStateOf(0) }
    var showMicPermissionToast by remember { mutableStateOf(false) }
    
    // Playback state of recorded voice memo
    var mediaPlayerInstance by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var isPlayingAudio by remember { mutableStateOf(false) }
    
    // Sketch dialog triggers
    var showSketchPad by remember { mutableStateOf(false) }
    
    // AI progress loader
    var isAIThinking by remember { mutableStateOf(false) }
    var aiStatusMessage by remember { mutableStateOf("") }

    val colorHexes = listOf("#FFFFC5CB", "#FFFFE5B4", "#FFFFA2D5", "#FFC4F5C9", "#FFB7E2FC", "#FFE2D6FC")
    var selectedColor by remember { mutableStateOf(colorHexes[1]) }
    val tags = listOf("Thoughts", "Inspiration", "To-Do", "Secrets")
    val foldersList = listOf("All Notes", "Personal", "Work", "Drafts", "Secrets")

    // Helper to start recording
    val startAudioRecording = {
        try {
            val file = java.io.File(context.filesDir, "audio_note_${System.currentTimeMillis()}.3gp")
            val recorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                android.media.MediaRecorder(context)
            } else {
                android.media.MediaRecorder()
            }
            recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.THREE_GPP)
            recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AMR_NB)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
            
            recorderInstance = recorder
            isRecording = true
            audioPathState = file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Mic permission launcher
    val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startAudioRecording()
        } else {
            showMicPermissionToast = true
        }
    }

    // Timer for voice memo
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingDurationSec = 0
            while (isRecording) {
                kotlinx.coroutines.delay(1000)
                recordingDurationSec++
            }
        }
    }

    // Media player release
    DisposableEffect(Unit) {
        onDispose {
            recorderInstance?.release()
            mediaPlayerInstance?.release()
        }
    }

    val docPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val localPath = convertUriToBase64(context, uri)
            val targetStr = localPath ?: uri.toString()
            val mime = context.contentResolver.getType(uri) ?: ""
            val isImage = mime.startsWith("image/")
            
            val sticker = if (isImage) {
                NoteSticker(type = "image", uri = targetStr)
            } else {
                val fileName = getFileName(context, uri)
                NoteSticker(type = "file", uri = targetStr, label = fileName)
            }
            updateExtraData(attachmentsList.value + sticker, checklistItems.value)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFFFFDFC)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                // Top control bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = ArtistPlum),
                        elevation = null,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = ArtistPlum,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                "Cancel",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = ArtistPlum
                                )
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Passcode Lock Toggle Icon
                        IconButton(onClick = { isLocked = !isLocked }) {
                            Icon(
                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Toggle Passcode Lock",
                                tint = if (isLocked) ArtistPink else ArtistSlate.copy(alpha = 0.5f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        
                        // Done / Save
                        Button(
                            onClick = {
                                val finalContent = if (contentValue.text.isBlank()) "" else contentValue.text
                                val finalTitle = if (title.isBlank()) "Untitled" else title
                                onSave(finalTitle, finalContent, selectedColor, tag, imageUris, isFormatted, isLocked, selectedFolder, audioPathState)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = ArtistPlum),
                            elevation = null,
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                "Done",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistPlum
                                )
                            )
                        }
                    }
                }

                // AI Progress Loader Indicator
                if (isAIThinking) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ArtistPink.copy(alpha = 0.2f))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("✨", fontSize = 16.sp, modifier = Modifier.padding(end = 6.dp))
                        Text(
                            text = aiStatusMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArtistPlum
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp, color = ArtistPlum)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp)
                ) {
                    // Folders configuration
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Folder Folder:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            foldersList.forEach { fName ->
                                val isSelected = selectedFolder == fName
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ArtistPlum.copy(alpha = 0.15f) else Color(0xFFF2F0E9))
                                        .border(if (isSelected) 1.5.dp else 0.dp, if (isSelected) ArtistPlum else Color.Transparent, RoundedCornerShape(10.dp))
                                        .clickable { selectedFolder = fName }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(fName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSelected) ArtistPlum else ArtistSlate)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tags and Colors Row
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            tags.forEach { t ->
                                val isSelected = tag == t
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ArtistPlum else Color(0xFFF2F0E9))
                                        .clickable { tag = t }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = t,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else ArtistInk.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Selected Color Panel
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            colorHexes.forEach { colString ->
                                val paint = Color(android.graphics.Color.parseColor(colString))
                                val isSelected = selectedColor == colString

                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(paint)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.dp,
                                            color = if (isSelected) ArtistInk else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = colString }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = java.text.SimpleDateFormat("MMMM d, yyyy 'at' h:mm a", java.util.Locale.getDefault()).format(java.util.Date()),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ArtistSlate.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Title
                    TextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { 
                            Text(
                                "Title",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.LightGray
                                )
                            ) 
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtistInk
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Render our gorgeous cohesive attachments list if added!
                    if (attachmentsList.value.isNotEmpty()) {
                        NoteAttachmentsList(
                            attachments = attachmentsList.value,
                            isEditing = true,
                            onDeleteSticker = { cid ->
                                val filtered = attachmentsList.value.filter { it.id != cid }
                                updateExtraData(filtered, checklistItems.value)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }

                    if (checklistItems.value.isNotEmpty()) {
                        DockedChecklistComponent(
                            checklist = checklistItems.value,
                            isEditing = true,
                            onUpdateChecklist = { updatedList ->
                                updateExtraData(attachmentsList.value, updatedList)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Content editor text area with instant parsing visual transformation
                    TextField(
                        value = contentValue,
                        onValueChange = { contentValue = it },
                        placeholder = { 
                            Text(
                                "Type your thoughts, notes, or ideas here... Checklist and stickers are compiled in the note dock below.",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = Color.LightGray
                                )
                            ) 
                        },
                        visualTransformation = MarkdownVisualTransformation(),
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = ArtistInk,
                            lineHeight = 22.sp
                        ),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )

                    // Persistent Media / Actions Bar at the bottom of the content editor
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(Color(0xFFF7F5F0), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFE5E0D5), RoundedCornerShape(12.dp))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Photo / Image Picker using standard material vectors
                        IconButton(onClick = { docPickerLauncher.launch("image/*") }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "Photo",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text("Photo", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            }
                        }
                        
                        // 2. Sketch Drawing using standard material vectors
                        IconButton(onClick = { showSketchPad = true }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Sketch",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text("Sketch", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            }
                        }
                        
                        // 3. Audio Recorder Memo Button using standard material vectors
                        val hasMicPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.RECORD_AUDIO
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                        IconButton(
                            onClick = {
                                if (isRecording) {
                                    try {
                                        recorderInstance?.stop()
                                        recorderInstance?.release()
                                        val sticker = NoteSticker(type = "voice", uri = audioPathState)
                                        updateExtraData(attachmentsList.value + sticker, checklistItems.value)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                    recorderInstance = null
                                    isRecording = false
                                } else {
                                    if (hasMicPermission) {
                                        startAudioRecording()
                                    } else {
                                        micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Voice",
                                    tint = if (isRecording) Color.Red else ArtistPlum,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    if (isRecording) "Stop (${recordingDurationSec}s)" else "Voice",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRecording) Color.Red else ArtistInk
                                )
                            }
                        }
                        
                        // 4. File Selector using standard material vectors
                        IconButton(onClick = { docPickerLauncher.launch("*/*") }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = "File",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text("File", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            }
                        }

                        // 5. Checklist Builder using standard material vectors
                        IconButton(onClick = {
                            val newItem = NoteCheckItem(text = "New task")
                            updateExtraData(attachmentsList.value, checklistItems.value + newItem)
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Checklist",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text("Checklist", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                            }
                        }
                    }
                }

                if (showMicPermissionToast) {
                    androidx.compose.material3.Text(
                        text = "⚠️ Mic permission is needed for voice recording memos!",
                        color = ArtistPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp).align(Alignment.CenterHorizontally)
                    )
                }
            }

            // FLOATING MARKDOWN SELECTION ACTION BAR OVERLAY AT THE BOTTOM
            if (!contentValue.selection.collapsed) {
                SelectionMarkdownToolbar(
                    value = contentValue,
                    onValueChange = { contentValue = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                )
            }
        }
    }
}

    if (showSketchPad) {
        SketchPadDialog(
            initialSketch = "",
            onDismiss = { showSketchPad = false },
            onSave = { sketchStr ->
                val sticker = NoteSticker(type = "sketch", uri = sketchStr)
                updateExtraData(attachmentsList.value + sticker, checklistItems.value)
                showSketchPad = false
            }
        )
    }
}

// -----------------------------------------------------------------
// SKETCH DRAWING ENGINE & HELPER CORE
data class SketchPath(
    val color: Color,
    val size: Float,
    val points: List<androidx.compose.ui.geometry.Offset>
)

fun serializeSketch(paths: List<SketchPath>): String {
    val sb = java.lang.StringBuilder("sketch://")
    paths.forEachIndexed { i, path ->
        if (i > 0) sb.append("||")
        val colorInt = path.color.toArgb()
        sb.append(String.format("#%08X", colorInt)).append("|").append(path.size).append("|")
        path.points.forEachIndexed { j, pt ->
            if (j > 0) sb.append(";")
            sb.append(pt.x).append(",").append(pt.y)
        }
    }
    return sb.toString()
}

fun deserializeSketch(sketchStr: String): List<SketchPath> {
    val list = mutableListOf<SketchPath>()
    if (!sketchStr.startsWith("sketch://")) return list
    val payload = sketchStr.removePrefix("sketch://")
    if (payload.isBlank()) return list
    val pathsRaw = payload.split("||")
    pathsRaw.forEach { pathRaw ->
        try {
            val parts = pathRaw.split("|")
            if (parts.size >= 3) {
                val colorCol = Color(android.graphics.Color.parseColor(parts[0]))
                val sizeVal = parts[1].toFloat()
                val ptsRaw = parts[2].split(";")
                val pts = ptsRaw.mapNotNull { ptRaw ->
                    val coords = ptRaw.split(",")
                    if (coords.size == 2) {
                        androidx.compose.ui.geometry.Offset(coords[0].toFloat(), coords[1].toFloat())
                    } else null
                }
                if (pts.isNotEmpty()) {
                    list.add(SketchPath(colorCol, sizeVal, pts))
                }
            }
        } catch (e: Exception) {
            // Ignore malformed paths
        }
    }
    return list
}

@Composable
fun SketchViewer(sketchStr: String, modifier: Modifier = Modifier) {
    val paths = remember(sketchStr) { deserializeSketch(sketchStr) }
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(Color(0xFFF9F6EE), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE2DDD1), RoundedCornerShape(12.dp))
    ) {
        paths.forEach { path ->
            if (path.points.size > 1) {
                val composePath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(path.points[0].x, path.points[0].y)
                    for (i in 1 until path.points.size) {
                        lineTo(path.points[i].x, path.points[i].y)
                    }
                }
                drawPath(
                    path = composePath,
                    color = path.color,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = path.size,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )
            } else if (path.points.size == 1) {
                drawCircle(
                    color = path.color,
                    radius = path.size / 2f,
                    center = path.points[0]
                )
            }
        }
    }
}

@Composable
fun SelectionMarkdownToolbar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D192B).copy(alpha = 0.95f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Header description for context
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🪄 Rich Text Actions & Formatting Menu",
                    fontSize = 11.sp,
                    color = Color.LightGray.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold
                )
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cut
                TextButton(
                    onClick = {
                        val selection = value.selection
                        if (selection.length > 0) {
                            val selectedText = value.text.substring(selection.min, selection.max)
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(selectedText))
                            val before = value.text.substring(0, selection.min)
                            val after = value.text.substring(selection.max)
                            onValueChange(TextFieldValue(before + after, androidx.compose.ui.text.TextRange(selection.min)))
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("✂️ Cut", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                
                // Copy
                TextButton(
                    onClick = {
                        val selection = value.selection
                        if (selection.length > 0) {
                            val selectedText = value.text.substring(selection.min, selection.max)
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(selectedText))
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("📋 Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Paste
                TextButton(
                    onClick = {
                        val selection = value.selection
                        val before = value.text.substring(0, selection.min)
                        val after = value.text.substring(selection.max)
                        val pasted = clipboardManager.getText()?.text ?: ""
                        onValueChange(TextFieldValue(before + pasted + after, androidx.compose.ui.text.TextRange(selection.min + pasted.length)))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("📥 Paste", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Select All
                TextButton(
                    onClick = {
                        onValueChange(value.copy(selection = androidx.compose.ui.text.TextRange(0, value.text.length)))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("🔍 Select All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.width(2.dp).height(20.dp).background(Color.White.copy(alpha = 0.25f)))
                
                // Bold
                IconButton(
                    onClick = { onValueChange(applySyntaxToSelection(value, "**", "**")) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("𝐁", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                
                // Italic
                IconButton(
                    onClick = { onValueChange(applySyntaxToSelection(value, "_", "_")) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("𝑰", fontSize = 15.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = Color.White)
                }

                // Underline
                IconButton(
                    onClick = { onValueChange(applySyntaxToSelection(value, "~", "~")) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("U", textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                // Strikethrough
                IconButton(
                    onClick = { onValueChange(applySyntaxToSelection(value, "~~", "~~")) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("~~S~~", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                }

                // Checklist [ ]
                IconButton(
                    onClick = {
                        val curText = value.text
                        val selectionStart = value.selection.start
                        val before = curText.substring(0, selectionStart)
                        val after = curText.substring(selectionStart)
                        val added = if (before.endsWith("\n") || before.isEmpty()) "[ ] " else "\n[ ] "
                        onValueChange(TextFieldValue(before + added + after, androidx.compose.ui.text.TextRange(selectionStart + added.length)))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("☑️", fontSize = 14.sp, color = Color.White)
                }

                // Quote Callout block >
                IconButton(
                    onClick = {
                        val curText = value.text
                        val selectionStart = value.selection.start
                        val before = curText.substring(0, selectionStart)
                        val after = curText.substring(selectionStart)
                        val added = if (before.endsWith("\n") || before.isEmpty()) "> " else "\n> "
                        onValueChange(TextFieldValue(before + added + after, androidx.compose.ui.text.TextRange(selectionStart + added.length)))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("❝❞", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                // Hyperlink [text](url)
                IconButton(
                    onClick = {
                        val curText = value.text
                        val selection = value.selection
                        val start = selection.min
                        val end = selection.max
                        val selectedText = curText.substring(start, end).ifEmpty { "Link Text" }
                        val before = curText.substring(0, start)
                        val after = curText.substring(end)
                        val added = "[$selectedText](https://example.com)"
                        onValueChange(TextFieldValue(before + added + after, androidx.compose.ui.text.TextRange(start + 1, start + 1 + selectedText.length)))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("🔗", fontSize = 15.sp, color = Color.White)
                }

                // Table
                IconButton(
                    onClick = {
                        val curText = value.text
                        val selectionStart = value.selection.start
                        val before = curText.substring(0, selectionStart)
                        val after = curText.substring(selectionStart)
                        val added = if (before.endsWith("\n") || before.isEmpty()) {
                            "| Header 1 | Header 2 |\n|---|---|\n| Item A | Item B |"
                        } else {
                            "\n| Header 1 | Header 2 |\n|---|---|\n| Item A | Item B |"
                        }
                        onValueChange(TextFieldValue(before + added + after, androidx.compose.ui.text.TextRange(selectionStart + added.length)))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("📊", fontSize = 15.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun SketchPadDialog(
    initialSketch: String = "",
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val paths = remember { mutableStateListOf<SketchPath>() }
    val currentPoints = remember { mutableStateListOf<androidx.compose.ui.geometry.Offset>() }
    
    var brushColor by remember { mutableStateOf(ArtistPlum) }
    var brushSize by remember { mutableStateOf(6f) }
    
    val colors = listOf(ArtistPlum, Color(0xFFAB47BC), Color(0xFFFF7043), Color(0xFF4CAF50), Color(0xFF2196F3), Color.Black)
    val sizes = listOf(4f, 8f, 15f, 25f)
    
    LaunchedEffect(initialSketch) {
        if (initialSketch.startsWith("sketch://")) {
            paths.clear()
            paths.addAll(deserializeSketch(initialSketch))
        }
    }
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFFBFBF9)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp).windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = ArtistPlum)
                    }
                    Text(
                        "Doodle Sketch Pad 🎨",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = ArtistPlum)
                    )
                    TextButton(onClick = {
                        val serialized = serializeSketch(paths)
                        onSave(serialized)
                    }) {
                        Text("Save Sketch", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = ArtistPlum))
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.5.dp, Color(0xFFE2DDD1), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull()
                                    if (change != null) {
                                        if (change.pressed) {
                                            currentPoints.add(change.position)
                                        } else {
                                            if (currentPoints.isNotEmpty()) {
                                                paths.add(SketchPath(brushColor, brushSize, currentPoints.toList()))
                                                currentPoints.clear()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        paths.forEach { path ->
                            if (path.points.size > 1) {
                                val composePath = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(path.points[0].x, path.points[0].y)
                                    for (i in 1 until path.points.size) {
                                        lineTo(path.points[i].x, path.points[i].y)
                                    }
                                }
                                drawPath(
                                    path = composePath,
                                    color = path.color,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = path.size,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            } else if (path.points.size == 1) {
                                drawCircle(color = path.color, radius = path.size / 2f, center = path.points[0])
                            }
                        }
                        
                        if (currentPoints.size > 1) {
                            val activePath = androidx.compose.ui.graphics.Path().apply {
                                moveTo(currentPoints[0].x, currentPoints[0].y)
                                for (i in 1 until currentPoints.size) {
                                    lineTo(currentPoints[i].x, currentPoints[i].y)
                                }
                            }
                            drawPath(
                                path = activePath,
                                color = brushColor,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = brushSize,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                        }
                    }
                    
                    if (paths.isEmpty() && currentPoints.isEmpty()) {
                        Text(
                            "Draw with your finger or stylus here! ✍️",
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(14.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { c ->
                            val isSel = brushColor == c
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) ArtistPlum else Color.LightGray.copy(alpha = 0.5f), CircleShape)
                                    .clickable { brushColor = c }
                            )
                        }
                    }
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = {
                            if (paths.isNotEmpty()) paths.removeLast()
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Undo last stroke", tint = ArtistPlum)
                        }
                        IconButton(onClick = {
                            paths.clear()
                            currentPoints.clear()
                        }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear All", tint = ArtistPlum)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Brush Weight:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        sizes.forEach { sz ->
                            val isSel = brushSize == sz
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) ArtistPlum else Color(0xFFE2DDD1))
                                    .clickable { brushSize = sz }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("${sz.toInt()}px", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else CocoaDark)
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// COZY MATHEMATICAL SOLVER (MATH NOTES ENGINE)
fun evaluateMathExpression(expr: String): String? {
    try {
        val clean = expr.replace(" ", "").replace("=", "")
        if (clean.isBlank()) return null
        
        fun eval(str: String): Double {
            return object : Any() {
                var pos = -1
                var ch = 0
                fun nextChar() {
                    ch = if (++pos < str.length) str[pos].code else -1
                }
                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.code) nextChar()
                    if (ch == charToEat) {
                        nextChar()
                        return true
                    }
                    return false
                }
                fun parse(): Double {
                    nextChar()
                    val x = parseExpression()
                    if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
                    return x
                }
                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        if (eat('+'.code)) x += parseTerm()
                        else if (eat('-'.code)) x -= parseTerm()
                        else return x
                    }
                }
                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        if (eat('*'.code)) x *= parseFactor()
                        else if (eat('/'.code)) x /= parseFactor()
                        else return x
                    }
                }
                fun parseFactor(): Double {
                    if (eat('+'.code)) return parseFactor()
                    if (eat('-'.code)) return -parseFactor()
                    var x: Double
                    val startPos = this.pos
                    if (eat('('.code)) {
                        x = parseExpression()
                        eat(')'.code)
                    } else if (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) {
                        while (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) nextChar()
                        x = str.substring(startPos, this.pos).toDouble()
                    } else {
                        throw RuntimeException("Unexpected character: " + ch.toChar())
                    }
                    return x
                }
            }.parse()
        }
        
        val result = eval(clean)
        return if (result % 1.0 == 0.0) {
            result.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", result)
        }
    } catch (e: Exception) {
        return null
    }
}

fun solveMathNotesInText(text: String): String {
    val lines = text.split("\n")
    val processedLines = lines.map { line ->
        if (line.endsWith("=") && !line.substring(0, line.length-1).trim().endsWith("=")) {
            val expression = line.substring(0, line.length - 1).trim()
            val result = evaluateMathExpression(expression)
            if (result != null) {
                "$line $result"
            } else {
                line
            }
        } else {
            val eqIndex = line.indexOf("=")
            if (eqIndex != -1 && eqIndex == line.length - 1) {
                val expression = line.substring(0, eqIndex).trim()
                val result = evaluateMathExpression(expression)
                if (result != null) "$line $result" else line
            } else {
                line
            }
        }
    }
    return processedLines.joinToString("\n")
}

// Parse note text markup into rich annotated string with bold, italic, strikethrough, underlines, code tags and clickable URLs
fun parseNoteMarkup(content: String): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        val text = content
        var currentIdx = 0
        while (currentIdx < text.length) {
            val nextBold = text.indexOf("**", currentIdx)
            val nextItalic = text.indexOf("_", currentIdx)
            val nextUnderline = text.indexOf("~", currentIdx)
            val nextCode = text.indexOf("`", currentIdx)
            val nextLink = text.indexOf("[", currentIdx)
            val nextDirectUrl = text.indexOf("http://", currentIdx).let { if (it == -1) text.indexOf("https://", currentIdx) else it }
            
            val nextStrikethrough = text.indexOf("~~", currentIdx)
            
            val minNext = listOf(
                if (nextBold != -1) nextBold else Int.MAX_VALUE,
                if (nextItalic != -1) nextItalic else Int.MAX_VALUE,
                if (nextStrikethrough != -1) nextStrikethrough else Int.MAX_VALUE,
                if (nextStrikethrough == -1 && nextUnderline != -1) nextUnderline else Int.MAX_VALUE,
                if (nextCode != -1) nextCode else Int.MAX_VALUE,
                if (nextLink != -1) nextLink else Int.MAX_VALUE,
                if (nextDirectUrl != -1) nextDirectUrl else Int.MAX_VALUE
            ).minOrNull() ?: Int.MAX_VALUE
            
            if (minNext == Int.MAX_VALUE) {
                append(text.substring(currentIdx))
                break
            }
            
            if (minNext > currentIdx) {
                append(text.substring(currentIdx, minNext))
                currentIdx = minNext
            }
            
            when (minNext) {
                nextBold -> {
                    val endBold = text.indexOf("**", currentIdx + 2)
                    if (endBold != -1) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Black))
                        append(text.substring(currentIdx + 2, endBold))
                        pop()
                        currentIdx = endBold + 2
                    } else {
                        append("**")
                        currentIdx += 2
                    }
                }
                nextItalic -> {
                    val endItalic = text.indexOf("_", currentIdx + 1)
                    if (endItalic != -1) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                        append(text.substring(currentIdx + 1, endItalic))
                        pop()
                        currentIdx = endItalic + 1
                    } else {
                        append("_")
                        currentIdx += 1
                    }
                }
                nextStrikethrough -> {
                    val endStrike = text.indexOf("~~", currentIdx + 2)
                    if (endStrike != -1) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                        append(text.substring(currentIdx + 2, endStrike))
                        pop()
                        currentIdx = endStrike + 2
                    } else {
                        append("~~")
                        currentIdx += 2
                    }
                }
                nextUnderline -> {
                    val endUnder = text.indexOf("~", currentIdx + 1)
                    if (endUnder != -1) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
                        append(text.substring(currentIdx + 1, endUnder))
                        pop()
                        currentIdx = endUnder + 1
                    } else {
                        append("~")
                        currentIdx += 1
                    }
                }
                nextCode -> {
                    val endCode = text.indexOf("`", currentIdx + 1)
                    if (endCode != -1) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            background = Color(0xFFEFEBE9),
                            color = Color(0xFF5D4037)
                        ))
                        append(text.substring(currentIdx + 1, endCode))
                        pop()
                        currentIdx = endCode + 1
                    } else {
                        append("`")
                        currentIdx += 1
                    }
                }
                nextLink -> {
                    val endLabel = text.indexOf("]", currentIdx + 1)
                    if (endLabel != -1 && endLabel + 1 < text.length && text[endLabel + 1] == '(') {
                        val endUrl = text.indexOf(")", endLabel + 2)
                        if (endUrl != -1) {
                            val label = text.substring(currentIdx + 1, endLabel)
                            val url = text.substring(endLabel + 2, endUrl)
                            pushStringAnnotation(tag = "URL", annotation = url)
                            pushStyle(androidx.compose.ui.text.SpanStyle(
                                color = Color(0xFF1976D2),
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                fontWeight = FontWeight.Bold
                            ))
                            append(label)
                            pop()
                            pop()
                            currentIdx = endUrl + 1
                        } else {
                            append("[")
                            currentIdx += 1
                        }
                    } else {
                        append("[")
                        currentIdx += 1
                    }
                }
                nextDirectUrl -> {
                    var endUrlIdx = currentIdx
                    while (endUrlIdx < text.length && !text[endUrlIdx].isWhitespace() && text[endUrlIdx] != ')' && text[endUrlIdx] != ']') {
                        endUrlIdx++
                    }
                    val url = text.substring(currentIdx, endUrlIdx)
                    pushStringAnnotation(tag = "URL", annotation = url)
                    pushStyle(androidx.compose.ui.text.SpanStyle(
                        color = Color(0xFF1976D2),
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        fontWeight = FontWeight.Bold
                    ))
                    append(url)
                    pop()
                    pop()
                    currentIdx = endUrlIdx
                }
                else -> {
                    append(text[currentIdx].toString())
                    currentIdx++
                }
            }
        }
    }
}

// --- POPUP DIALOG FOR DETAIL VIEW OF STICKY NOTES ---
@Composable
fun NoteDetailDialog(
    note: Note,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSaveEdit: (Note) -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }

    // Detail media player states
    var detailMediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var isPlayingDetailAudio by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            detailMediaPlayer?.release()
        }
    }

    // Edit states
    val context = androidx.compose.ui.platform.LocalContext.current
    var editedTitle by remember { mutableStateOf(note.title) }
    var editedContentValue by remember { mutableStateOf(TextFieldValue(note.content)) }
    var editedImageUris by remember { mutableStateOf(note.imageUris ?: "") }
    var editedIsFormatted by remember { mutableStateOf(true) } // Auto-enable formatting
    var editedTag by remember { mutableStateOf(note.tag) }
    var editedColor by remember { mutableStateOf(note.colorHex) }
    var editedIsCode by remember { mutableStateOf(note.isCode) }

    val editAttachmentsList = remember { mutableStateOf(parseNoteExtraData(note.imageUris ?: "").attachments) }
    val editChecklistItems = remember { mutableStateOf(parseNoteExtraData(note.imageUris ?: "").checklist) }

    val updateEditExtraData = { newAttachments: List<NoteSticker>, newChecklist: List<NoteCheckItem> ->
        editAttachmentsList.value = newAttachments
        editChecklistItems.value = newChecklist
        editedImageUris = serializeNoteExtraData(NoteExtraData(newAttachments, newChecklist))
    }

    var isRecording by remember { mutableStateOf(false) }
    var recordingDurationSec by remember { mutableStateOf(0) }
    var audioPathState by remember { mutableStateOf(note.audioPath) }
    var recorderInstance by remember { mutableStateOf<android.media.MediaRecorder?>(null) }

    fun startAudioRecording() {
        try {
            val audioFile = java.io.File(context.cacheDir, "audio_note_edit_${System.currentTimeMillis()}.3gp")
            audioPathState = audioFile.absolutePath
            val recorder = android.media.MediaRecorder(context).apply {
                setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                setOutputFormat(android.media.MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AMR_NB)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }
            recorderInstance = recorder
            isRecording = true
            recordingDurationSec = 0
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                kotlinx.coroutines.delay(1000)
                recordingDurationSec++
            }
        }
    }

    val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startAudioRecording()
        }
    }

    val editDocPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val localPath = convertUriToBase64(context, uri)
            val targetStr = localPath ?: uri.toString()
            val mime = context.contentResolver.getType(uri) ?: ""
            val isImage = mime.startsWith("image/")
            
            val sticker = if (isImage) {
                NoteSticker(type = "image", uri = targetStr)
            } else {
                val fileName = getFileName(context, uri)
                NoteSticker(type = "file", uri = targetStr, label = fileName)
            }
            updateEditExtraData(editAttachmentsList.value + sticker, editChecklistItems.value)
        }
    }

    var showSketchPad by remember { mutableStateOf(false) }

    val colorHexes = listOf("#FFFFC5CB", "#FFFFE5B4", "#FFFFA2D5", "#FFC4F5C9", "#FFB7E2FC", "#FFE2D6FC")
    val tags = listOf("Thoughts", "Inspiration", "To-Do", "Secrets")

    val dateStr = remember(note.timestamp) {
        try {
            SimpleDateFormat("MMMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(note.timestamp))
        } catch (e: Exception) {
            ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFFFFDFC) // Apple Notes ivory paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (isEditing) {
                                isEditing = false
                            } else {
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = ArtistPlum),
                        elevation = null,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = ArtistPlum,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                "Notes",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = ArtistPlum
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isEditing) {
                            // Pencil Edit Button
                            IconButton(onClick = { isEditing = true }) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit Note",
                                    tint = ArtistPlum,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            // Delete button
                            IconButton(onClick = onDelete) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete Note",
                                    tint = ArtistPlum.copy(alpha = 0.8f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            // Done editing Button
                            Button(
                                onClick = {
                                    onSaveEdit(
                                        note.copy(
                                            title = editedTitle,
                                            content = editedContentValue.text,
                                            imageUris = editedImageUris,
                                            isFormatted = editedIsFormatted,
                                            tag = editedTag,
                                            colorHex = editedColor,
                                            isCode = editedIsCode
                                        )
                                    )
                                    isEditing = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = ArtistPlum),
                                elevation = null,
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    "Save",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = ArtistPlum
                                    )
                                )
                            }
                        }
                    }
                }

                if (isEditing) {
                    // Editing Layout
                    Box(
                        modifier = Modifier
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                            // Tag and Color Pickers
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    tags.forEach { t ->
                                        val isSelected = editedTag == t
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSelected) ArtistPlum else Color(0xFFF2F0E9))
                                                .clickable { editedTag = t }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = t,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else ArtistInk.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    colorHexes.forEach { col ->
                                        val paint = Color(android.graphics.Color.parseColor(col))
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(paint)
                                                .border(
                                                    width = if (editedColor == col) 1.5.dp else 0.dp,
                                                    color = if (editedColor == col) ArtistInk else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { editedColor = col }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF2F0E9))
                                    .clickable { editedIsCode = !editedIsCode }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Default.Code,
                                        contentDescription = "Format Code",
                                        tint = ArtistPlum,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            "Set as Monospace Code Box",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ArtistInk
                                        )
                                        Text(
                                            "Displays note in retro developer format with Copy button",
                                            fontSize = 9.sp,
                                            color = ArtistSlate.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                Switch(
                                    checked = editedIsCode,
                                    onCheckedChange = { editedIsCode = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = ArtistPlum,
                                        uncheckedThumbColor = Color.Gray,
                                        uncheckedTrackColor = Color.LightGray
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                             // Borderless Title Editor
                            TextField(
                                value = editedTitle,
                                onValueChange = { editedTitle = it },
                                placeholder = { Text("Title", style = MaterialTheme.typography.headlineMedium.copy(color = Color.LightGray)) },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistInk
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Render our gorgeous cohesive attachments list if added!
                            if (editAttachmentsList.value.isNotEmpty()) {
                                NoteAttachmentsList(
                                    attachments = editAttachmentsList.value,
                                    isEditing = true,
                                    onDeleteSticker = { cid ->
                                        val filtered = editAttachmentsList.value.filter { it.id != cid }
                                        updateEditExtraData(filtered, editChecklistItems.value)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                )
                            }

                            if (editChecklistItems.value.isNotEmpty()) {
                                DockedChecklistComponent(
                                    checklist = editChecklistItems.value,
                                    isEditing = true,
                                    onUpdateChecklist = { updatedList ->
                                        updateEditExtraData(editAttachmentsList.value, updatedList)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Borderless Content Scrollable Editor
                            TextField(
                                value = editedContentValue,
                                onValueChange = { editedContentValue = it },
                                placeholder = { Text("Note", style = MaterialTheme.typography.bodyLarge.copy(color = Color.LightGray)) },
                                visualTransformation = MarkdownVisualTransformation(),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = ArtistInk,
                                    lineHeight = 22.sp
                                ),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            )

                            // Persistent Media / Actions Bar at the bottom of the content editor
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(Color(0xFFF7F5F0), RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFFE5E0D5), RoundedCornerShape(12.dp))
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Photo / Image Picker using standard material vectors
                                IconButton(onClick = { editDocPickerLauncher.launch("image/*") }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = "Photo",
                                            tint = ArtistPlum,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text("Photo", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }
                                
                                // 2. Sketch Drawing using standard material vectors
                                IconButton(onClick = { showSketchPad = true }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = "Sketch",
                                            tint = ArtistPlum,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text("Sketch", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }
                                
                                // 3. Audio Recorder Memo Button using standard material vectors
                                val hasMicPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context,
                                    android.Manifest.permission.RECORD_AUDIO
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                                IconButton(
                                    onClick = {
                                        if (isRecording) {
                                            try {
                                                recorderInstance?.stop()
                                                recorderInstance?.release()
                                                val sticker = NoteSticker(type = "voice", uri = audioPathState)
                                                updateEditExtraData(editAttachmentsList.value + sticker, editChecklistItems.value)
                                            } catch (e: Exception) {
                                                e.printStackTrace()
                                            }
                                            recorderInstance = null
                                            isRecording = false
                                        } else {
                                            if (hasMicPermission) {
                                                startAudioRecording()
                                            } else {
                                                micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = "Voice",
                                            tint = if (isRecording) Color.Red else ArtistPlum,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            if (isRecording) "Stop (${recordingDurationSec}s)" else "Voice",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isRecording) Color.Red else ArtistInk
                                        )
                                    }
                                }
                                
                                // 4. File Selector using standard material vectors
                                IconButton(onClick = { editDocPickerLauncher.launch("*/*") }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.AttachFile,
                                            contentDescription = "File",
                                            tint = ArtistPlum,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text("File", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }

                                // 5. Checklist Builder using standard material vectors
                                IconButton(onClick = {
                                    val newItem = NoteCheckItem(text = "New task")
                                    updateEditExtraData(editAttachmentsList.value, editChecklistItems.value + newItem)
                                }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Checklist",
                                            tint = ArtistPlum,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text("Checklist", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                    }
                                }
                            }
                        }
                    }

                    // FLOATING MARKDOWN SELECTION ACTION BAR OVERLAY AT THE BOTTOM
                    if (!editedContentValue.selection.collapsed) {
                        SelectionMarkdownToolbar(
                            value = editedContentValue,
                            onValueChange = {
                                editedContentValue = it
                                editedIsFormatted = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp)
                        )
                    }
                }
                } else {
                    // Display Mode - Luxurious, authentic Apple Notes look
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Date Centered with Folder badge click state
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ArtistPlum.copy(alpha = 0.1f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = " ${note.folder.ifEmpty { "All Notes" }}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArtistPlum
                                )
                            }
                            
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = ArtistSlate.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Medium
                                )
                            )

                            if (note.isLocked) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "Passcode Secured",
                                    tint = ArtistPink,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.width(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Large displays note Title
                        Text(
                            text = editedTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = ArtistInk
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Render our gorgeous cohesive attachments list !
                        val viewAttachments = remember(editedImageUris) { parseNoteExtraData(editedImageUris).attachments }
                        val viewChecklist = remember(editedImageUris) { parseNoteExtraData(editedImageUris).checklist }

                        if (viewAttachments.isNotEmpty()) {
                            NoteAttachmentsList(
                                attachments = viewAttachments,
                                isEditing = false,
                                onDeleteSticker = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }

                        if (viewChecklist.isNotEmpty()) {
                            DockedChecklistComponent(
                                checklist = viewChecklist,
                                isEditing = false,
                                onUpdateChecklist = { updatedList ->
                                    val updatedExtra = parseNoteExtraData(editedImageUris).copy(checklist = updatedList)
                                    editedImageUris = serializeNoteExtraData(updatedExtra)
                                    onSaveEdit(note.copy(imageUris = editedImageUris))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (note.isCode) {
                            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                color = Color(0xFF1E1E2E), // terminal dark slate background
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF313244))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                Icons.Default.Code,
                                                contentDescription = "Code Box",
                                                tint = Color(0xFF89B4FA),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "Monospace Code box",
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB4BEFE)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(editedContentValue.text))
                                                android.widget.Toast.makeText(context, "Code copied to clipboard! 📋", android.widget.Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF313244),
                                                contentColor = Color(0xFFCDD6F4)
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = Color(0xFFCDD6F4), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = editedContentValue.text,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = Color(0xFFA6E3A1), // nice retro terminal light green
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        // Parse content lines and separate checklists from markdown
                        val chunks = remember(editedContentValue.text) {
                            editedContentValue.text.split("\n")
                        }

                        if (!note.isCode) {

                        if (chunks.any { it.trim().startsWith("[ ]") || it.trim().startsWith("[x]") }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFBF9F4))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Interactive checklists 🧾", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ArtistPlum.copy(alpha = 0.1f))
                                        .clickable {
                                            val nonChecked = chunks.filter { !it.trim().startsWith("[x]") }
                                            val checked = chunks.filter { it.trim().startsWith("[x]") }
                                            val sortedContent = (nonChecked + checked).joinToString("\n")
                                            editedContentValue = TextFieldValue(sortedContent)
                                            onSaveEdit(note.copy(content = sortedContent))
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Move Toggled Tasks to Bottom 🧹", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            chunks.forEachIndexed { idx, line ->
                                val trimmed = line.trim()
                                if (trimmed.startsWith("[ ]") || trimmed.startsWith("[x]")) {
                                    val isChecked = trimmed.startsWith("[x]")
                                    val taskText = if (isChecked) trimmed.substring(3).trim() else trimmed.substring(3).trim()
                                    
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val prefix = if (isChecked) "[ ]" else "[x]"
                                                val updatedLines = chunks.toMutableList()
                                                updatedLines[idx] = "$prefix $taskText"
                                                val finalContent = updatedLines.joinToString("\n")
                                                
                                                editedContentValue = TextFieldValue(finalContent)
                                                onSaveEdit(note.copy(content = finalContent))
                                            }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        if (isChecked) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(ArtistPlum, CircleShape)
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Checked task",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .border(2.dp, ArtistPlum.copy(alpha = 0.6f), CircleShape)
                                            )
                                        }
                                        
                                        Spacer(modifier = Modifier.width(10.dp))
                                        
                                        Text(
                                            text = taskText,
                                            fontSize = 15.sp,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                textDecoration = if (isChecked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                                                color = if (isChecked) ArtistSlate.copy(alpha = 0.6f) else ArtistInk
                                            )
                                        )
                                    }
                                } else {
                                    if (line.isNotEmpty()) {
                                        // Inline media and drawing support
                                        val sketchUri = if (trimmed.startsWith("sketch://")) trimmed 
                                                        else if (trimmed.contains("[sketch](sketch://")) {
                                                            val startIdx = trimmed.indexOf("sketch://")
                                                            val endIdx = trimmed.indexOf(")", startIdx)
                                                            if (endIdx != -1) trimmed.substring(startIdx, endIdx) else ""
                                                        } else if (trimmed.contains("![sketch](sketch://")) {
                                                            val startIdx = trimmed.indexOf("sketch://")
                                                            val endIdx = trimmed.indexOf(")", startIdx)
                                                            if (endIdx != -1) trimmed.substring(startIdx, endIdx) else ""
                                                        } else ""
                                                        
                                        val imageUri = if (trimmed.contains("![Image](") || trimmed.contains("![image](")) {
                                                            val startIdx = trimmed.indexOf("](") + 2
                                                            val endIdx = trimmed.indexOf(")", startIdx)
                                                            if (endIdx != -1) trimmed.substring(startIdx, endIdx) else ""
                                                       } else if (trimmed.startsWith("http") && (trimmed.endsWith(".jpg") || trimmed.endsWith(".png") || trimmed.endsWith(".jpeg") || trimmed.endsWith(".webp") || trimmed.contains("/photo-") || trimmed.contains("content://"))) {
                                                            trimmed
                                                       } else ""
                                                       
                                        val audioUri = if (trimmed.contains("[audio](") || trimmed.contains("[audio_note](")) {
                                                            val startIdx = trimmed.indexOf("](") + 2
                                                            val endIdx = trimmed.indexOf(")", startIdx)
                                                            if (endIdx != -1) trimmed.substring(startIdx, endIdx) else ""
                                                       } else if (trimmed.startsWith("/data/") && (trimmed.endsWith(".3gp") || trimmed.contains("audio_note_"))) {
                                                            trimmed
                                                       } else ""

                                        if (sketchUri.isNotEmpty()) {
                                            SketchViewer(
                                                sketchStr = sketchUri,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(180.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFFFFDFC))
                                                    .border(1.dp, Color(0xFFF2EFE9), RoundedCornerShape(12.dp))
                                            )
                                        } else if (imageUri.isNotEmpty()) {
                                            var imgCropMode by remember { mutableStateOf<androidx.compose.ui.layout.ContentScale>(androidx.compose.ui.layout.ContentScale.Fit) }
                                            var cropText by remember { mutableStateOf("Original Fit") }
                                            
                                            Card(
                                                shape = RoundedCornerShape(12.dp),
                                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .wrapContentHeight()
                                                    .padding(vertical = 4.dp)
                                                    .clickable {
                                                        if (imgCropMode == androidx.compose.ui.layout.ContentScale.Fit) {
                                                            imgCropMode = androidx.compose.ui.layout.ContentScale.Crop
                                                            cropText = "Cropped"
                                                        } else {
                                                            imgCropMode = androidx.compose.ui.layout.ContentScale.Fit
                                                            cropText = "Original Fit"
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.BottomEnd) {
                                                    coil.compose.AsyncImage(
                                                        model = imageUri.trim(),
                                                        contentDescription = "Attached inline image",
                                                        contentScale = imgCropMode,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .wrapContentHeight()
                                                            .background(Color(0xFFFBF9F4))
                                                            .padding(4.dp)
                                                    )
                                                    
                                                    Surface(
                                                        shape = RoundedCornerShape(topStart = 8.dp, bottomEnd = 12.dp),
                                                        color = Color.Black.copy(alpha = 0.6f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "✂️ Crop (${cropText})",
                                                                color = Color.White,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else if (audioUri.isNotEmpty()) {
                                            var inlineIsPlaying by remember { mutableStateOf(false) }
                                            var inlineMediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
                                            
                                            DisposableEffect(audioUri) {
                                                onDispose {
                                                    inlineMediaPlayer?.release()
                                                }
                                            }
                                            
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFFEDF5F1),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCCDCD3)),
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            try {
                                                                if (inlineIsPlaying) {
                                                                    inlineMediaPlayer?.pause()
                                                                    inlineIsPlaying = false
                                                                } else {
                                                                    if (inlineMediaPlayer == null) {
                                                                        val mp = android.media.MediaPlayer()
                                                                        mp.setDataSource(audioUri)
                                                                        mp.prepare()
                                                                        mp.setOnCompletionListener {
                                                                            inlineIsPlaying = false
                                                                        }
                                                                        inlineMediaPlayer = mp
                                                                    }
                                                                    inlineMediaPlayer?.start()
                                                                    inlineIsPlaying = true
                                                                }
                                                            } catch (e: Exception) {
                                                                e.printStackTrace()
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFF2E7D32))
                                                    ) {
                                                        Icon(
                                                            imageVector = if (inlineIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                            contentDescription = "Inline audio player",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = "Voice Memo (${audioUri.substringAfterLast("/")}) 🎙️",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF1B5E20)
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = if (line.trim().startsWith("|") && line.trim().endsWith("|")) {
                                                    // Render basic tables nicely inline with dashes/separators cleaned
                                                    if (line.contains("---")) parseNoteMarkup("") else parseNoteMarkup(line.trim().split("|").filter { it.isNotBlank() }.joinToString(" │ "))
                                                } else if (line.trim().startsWith(">")) {
                                                    parseNoteMarkup("   ▮  _" + line.trim().removePrefix(">").trim() + "_")
                                                } else {
                                                    parseNoteMarkup(line)
                                                },
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    color = if (line.trim().startsWith(">")) ArtistSlate else ArtistInk,
                                                    lineHeight = 22.sp,
                                                    fontStyle = if (line.trim().startsWith(">")) androidx.compose.ui.text.font.FontStyle.Italic else null
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    if (showSketchPad) {
        SketchPadDialog(
            onDismiss = { showSketchPad = false },
            onSave = { sketchBase64 ->
                editedImageUris = sketchBase64
                showSketchPad = false
            }
        )
    }
        }
    }
}

// End of NoteDetailDialog setup block

// --- POPUP DIALOG FOR ADDING MONEY RECORDS ---
@Composable
fun AddMoneyDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double, isIncome: Boolean, category: String, date: String) -> Unit,
    appCurrency: String = "₹",
    isIncomeDefault: Boolean = false
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(isIncomeDefault) }

    val categoriesExpense = listOf("🍔 Food", "🚕 Transport", "🛍 Shopping", "🎮 Entertainment", "🏠 Home", "💡 Bills", "💊 Health", "🎓 Education", "💰 Savings", "📈 Investment", "🎁 Gifts", "✈️ Travel", "🐶 Pets", "📱 Subscriptions", "📦 Other")
    val categoriesIncome = listOf("💼 Salary", "🎁 Gift", "💳 Refund", "📈 Investment", "📦 Other")

    var selectedCategory by remember { mutableStateOf(if (isIncomeDefault) categoriesIncome[0] else categoriesExpense[0]) }

    val todayCalendar = remember { Calendar.getInstance() }
    val todayDateStr = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        todayCalendar.get(Calendar.YEAR),
        todayCalendar.get(Calendar.MONTH) + 1,
        todayCalendar.get(Calendar.DAY_OF_MONTH)
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color.White,
            border = BorderStroke(2.dp, ArtistBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Add Ledger Entry ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum
                    ),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Select Income vs Expense Switch bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ArtistSurface)
                        .padding(3.dp)
                ) {
                    // Expense Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (!isIncome) ArtistPinkAccent else Color.Transparent)
                            .clickable {
                                isIncome = false
                                selectedCategory = categoriesExpense[0]
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Expense 📉",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = if (!isIncome) Color.White else ArtistSlate
                        )
                    }

                    // Income Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isIncome) ArtistLavenderAccent else Color.Transparent)
                            .clickable {
                                isIncome = true
                                selectedCategory = categoriesIncome[0]
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Income 📈",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isIncome) Color.White else ArtistSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Record label (Optional)", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                        focusedBorderColor = ArtistPlum,
                        unfocusedBorderColor = ArtistBorder
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($appCurrency)", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ArtistInk,
                                unfocusedTextColor = ArtistInk,
                        focusedBorderColor = ArtistPlum,
                        unfocusedBorderColor = ArtistBorder
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "Pick Category",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistSlate
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))

                val availableCategories = if (isIncome) categoriesIncome else categoriesExpense

                // Grid picker of categories
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        val bgColor = if (isSelected) ArtistPlum else ArtistSurface
                        val textCol = if (isSelected) Color.White else ArtistSlate
                        val borderCol = if (isSelected) ArtistPlum else ArtistBorder
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor)
                                .border(1.5.dp, borderCol, RoundedCornerShape(12.dp))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = cat, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textCol)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ArtistSlate),
                        border = BorderStroke(1.5.dp, ArtistBorder)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) {
                                val finalTitle = if (title.isBlank()) selectedCategory else title
                                onSave(finalTitle, amt, isIncome, selectedCategory, todayDateStr)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Custom Expression Cloud Drawn on Canvas
@Composable
fun AlofzCloudProgression(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(126.dp, 72.dp).offset(y = (-4.5).dp)) {
            val w = size.width
            val h = size.height

            // Clumpy cute white cloud curves
            drawCircle(
                color = Color.White,
                radius = h * 0.35f,
                center = androidx.compose.ui.geometry.Offset(w * 0.30f, h * 0.60f)
            )
            drawCircle(
                color = Color.White,
                radius = h * 0.35f,
                center = androidx.compose.ui.geometry.Offset(w * 0.70f, h * 0.60f)
            )
            drawCircle(
                color = Color.White,
                radius = h * 0.45f,
                center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.45f)
            )
            drawRect(
                color = Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.30f, h * 0.42f),
                size = androidx.compose.ui.geometry.Size(w * 0.40f, h * 0.45f)
            )

            // Cheeks (blushing cheeks are sweet)
            drawCircle(
                color = Color(0xFFFFB3BA).copy(alpha = 0.82f),
                radius = 11f,
                center = androidx.compose.ui.geometry.Offset(w * 0.38f, h * 0.58f)
            )
            drawCircle(
                color = Color(0xFFFFB3BA).copy(alpha = 0.82f),
                radius = 11f,
                center = androidx.compose.ui.geometry.Offset(w * 0.62f, h * 0.58f)
            )

            // Eyes and mouth depending on progress
            val eyeY = h * 0.46f
            if (progress >= 1.0f) {
                // Joyous star squint lines: ^  ^
                // Left eye
                drawLine(
                    color = Color(0xFF3B2F2F),
                    start = androidx.compose.ui.geometry.Offset(w * 0.39f, eyeY + 4f),
                    end = androidx.compose.ui.geometry.Offset(w * 0.42f, eyeY - 4f),
                    strokeWidth = 5.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF3B2F2F),
                    start = androidx.compose.ui.geometry.Offset(w * 0.42f, eyeY - 4f),
                    end = androidx.compose.ui.geometry.Offset(w * 0.45f, eyeY + 4f),
                    strokeWidth = 5.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                // Right eye
                drawLine(
                    color = Color(0xFF3B2F2F),
                    start = androidx.compose.ui.geometry.Offset(w * 0.55f, eyeY + 4f),
                    end = androidx.compose.ui.geometry.Offset(w * 0.58f, eyeY - 4f),
                    strokeWidth = 5.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF3B2F2F),
                    start = androidx.compose.ui.geometry.Offset(w * 0.58f, eyeY - 4f),
                    end = androidx.compose.ui.geometry.Offset(w * 0.61f, eyeY + 4f),
                    strokeWidth = 5.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )

                // Huge smiley arc
                drawArc(
                    color = Color(0xFFFF8B94),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = androidx.compose.ui.geometry.Offset(w * 0.47f, h * 0.53f),
                    size = androidx.compose.ui.geometry.Size(w * 0.07f, h * 0.09f)
                )
            } else if (progress <= 0.0f) {
                // Sleepy eyes: -  -
                drawLine(
                    color = Color(0xFF3B2F2F),
                    start = androidx.compose.ui.geometry.Offset(w * 0.39f, eyeY),
                    end = androidx.compose.ui.geometry.Offset(w * 0.45f, eyeY),
                    strokeWidth = 5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF3B2F2F),
                    start = androidx.compose.ui.geometry.Offset(w * 0.55f, eyeY),
                    end = androidx.compose.ui.geometry.Offset(w * 0.61f, eyeY),
                    strokeWidth = 5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )

                // Tiny 'o' sleeping mouth
                drawCircle(
                    color = Color(0xFF3B2F2F),
                    radius = 5.5f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.57f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f)
                )
            } else {
                // Happy normal look: •  •
                drawCircle(
                    color = Color(0xFF3B2F2F),
                    radius = 5f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.42f, eyeY)
                )
                drawCircle(
                    color = Color(0xFF3B2F2F),
                    radius = 5f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.58f, eyeY)
                )

                // Small gentle smile arc
                drawArc(
                    color = Color(0xFF3B2F2F),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(w * 0.47f, h * 0.51f),
                    size = androidx.compose.ui.geometry.Size(w * 0.05f, h * 0.06f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            }
        }

        // Small indicator text below cloud (underneath)
        Text(
            text = "Alofz ☁️",
            color = CocoaMedium,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = 12.dp)
        )
    }
}

// COMPONENT: ADVANCED ANALYTICS DASHBOARD
@Composable
fun AnalyticsTabContent(
    tasks: List<Task>,
    notes: List<Note>,
    transactions: List<Transaction>,
    scrollable: Boolean = true
) {
    AdvancedAnalyticsDashboard(tasks, scrollable)
}

@Composable
fun AdvancedAnalyticsDashboard(
    tasks: List<Task>,
    scrollable: Boolean = true
) {
    val habits = tasks.filter { it.isHabit }
    val regularTasks = tasks.filter { !it.isHabit }
    
    val completedHabits = habits.count { it.isCompleted }
    val totalHabits = habits.size
    val habitCompletionRate = if (totalHabits > 0) (completedHabits.toFloat() / totalHabits) * 100 else 0f
    
    val completedTasks = regularTasks.count { it.isCompleted }
    val totalTasks = regularTasks.size
    val taskCompletionRate = if (totalTasks > 0) (completedTasks.toFloat() / totalTasks) * 100 else 0f
    
    val scrollModifier = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(scrollModifier)
            .padding(bottom = 20.dp, start = 8.dp, end = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Analytics Header
        Text(
            text = "Advanced Analytics 📈",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Black,
                color = ArtistPlum
            )
        )
        Text(
            text = "Track your productivity trends and habit consistency",
            style = MaterialTheme.typography.bodySmall.copy(color = ArtistSlate),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // KPI Row 1: Habit Performance
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnalyticsKpiCard(
                title = "Habit Completion",
                value = "${habitCompletionRate.toInt()}%",
                subtitle = "$completedHabits / $totalHabits habits",
                color = Color(0xFF4CAF50),
                modifier = Modifier.weight(1f)
            )
            val longestStreakDay = habits.maxOfOrNull { it.habitStreak } ?: 0
            AnalyticsKpiCard(
                title = "Longest Streak",
                value = "$longestStreakDay days",
                subtitle = "Keep it up! 🔥",
                color = Color(0xFFFF9800),
                modifier = Modifier.weight(1f)
            )
        }
        
        // Habit Heatmap placeholder
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ArtistBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Activity Heatmap", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                Spacer(modifier = Modifier.height(12.dp))
                // Just drawing a mock 7x5 flex layout
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (week in 0..6) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (day in 0..4) {
                                val alpha = remember { listOf(0.1f, 0.3f, 0.6f, 1.0f).random() }
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ArtistPlum.copy(alpha = alpha))
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Less", fontSize = 10.sp, color = ArtistSlate)
                    Text("More", fontSize = 10.sp, color = ArtistSlate)
                }
            }
        }

        // KPI Row 2: Task Performance
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
             AnalyticsKpiCard(
                title = "Tasks Completed",
                value = "$completedTasks / $totalTasks",
                subtitle = "Backlog progress",
                color = Color(0xFF2196F3),
                modifier = Modifier.weight(1f)
            )
            // Mock Productivity score
            val productivityScore = ((habitCompletionRate + taskCompletionRate) / 2).toInt()
            AnalyticsKpiCard(
                title = "Productivity Score",
                value = "$productivityScore",
                subtitle = "Based on activity",
                color = Color(0xFF9C27B0),
                modifier = Modifier.weight(1f)
            )
        }
        
        // Weekly Trend Graph
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ArtistBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                 Text("Weekly Trend", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                 Spacer(modifier = Modifier.height(16.dp))
                 // Simple Bar Chart
                 Row(
                     modifier = Modifier.fillMaxWidth().height(120.dp),
                     horizontalArrangement = Arrangement.SpaceEvenly,
                     verticalAlignment = Alignment.Bottom
                 ) {
                     val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                     val heights = remember { days.map { (30..100).random() } }
                     
                     days.forEachIndexed { index, dayName ->
                         Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxHeight()) {
                             Box(
                                 modifier = Modifier
                                     .width(24.dp)
                                     .height((heights[index]).dp)
                                     .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                     .background(ArtistPlum)
                             )
                             Spacer(modifier = Modifier.height(4.dp))
                             Text(text = dayName, fontSize = 10.sp, color = ArtistSlate)
                         }
                     }
                 }
            }
        }
    }
}

@Composable
fun AnalyticsKpiCard(title: String, value: String, subtitle: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ArtistBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = color)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, fontSize = 10.sp, color = ArtistSlate)
        }
    }
}

class AppSyncInterface(
    private val ctx: android.content.Context,
    private val viewModel: AppViewModel
) {
    @android.webkit.JavascriptInterface
    fun postData(json: String) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        mainHandler.post {
            viewModel.updateFromWebPayload(json)
        }
    }

    @android.webkit.JavascriptInterface
    fun getData(): String {
        return kotlinx.coroutines.runBlocking { viewModel.getSerializedDataJson() }
    }

    @android.webkit.JavascriptInterface
    fun openFile(uri: String) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        mainHandler.post {
            try {
                val file = java.io.File(uri)
                if (file.exists()) {
                    // Disable VmPolicy FileUriExposedException checks so we can open direct file:// Uris with system chooser
                    val builder = android.os.StrictMode.VmPolicy.Builder()
                    android.os.StrictMode.setVmPolicy(builder.build())

                    val fileUri = android.net.Uri.fromFile(file)
                    val ext = file.extension.lowercase()
                    val mime = when (ext) {
                        "pdf" -> "application/pdf"
                        "png", "jpg", "jpeg", "gif", "webp" -> "image/*"
                        "mp3", "wav", "m4a", "ogg", "aac" -> "audio/*"
                        "mp4", "3gp", "mkv" -> "video/*"
                        "txt", "log", "html", "css", "js", "json" -> "text/plain"
                        else -> "*/*"
                    }

                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        setDataAndType(fileUri, mime)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    ctx.startActivity(android.content.Intent.createChooser(intent, "Open file attachment"))
                } else {
                    android.widget.Toast.makeText(ctx, "Attachment file not found physically on device", android.widget.Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(ctx, "Failed to open document: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebTabContent(viewModel: AppViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var webViewRef by remember { mutableStateOf<android.webkit.WebView?>(null) }
    
    val tasksState by viewModel.tasks.collectAsState()
    val notesState by viewModel.notes.collectAsState()
    val eventsState by viewModel.events.collectAsState()
    val txState by viewModel.transactions.collectAsState()

    var isWebViewPageLoaded by remember { mutableStateOf(false) }
    val isUpdatingFromWeb by viewModel.isUpdatingFromWeb.collectAsState()
    val scope = rememberCoroutineScope()

    // Sync from native to web when database changes:
    LaunchedEffect(tasksState, notesState, eventsState, txState, isUpdatingFromWeb) {
        if (isWebViewPageLoaded && !isUpdatingFromWeb) {
            val json = viewModel.getSerializedDataJson()
            val base64 = android.util.Base64.encodeToString(json.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
            webViewRef?.evaluateJavascript("javascript:if(window.updateFromNativeBase64){window.updateFromNativeBase64('$base64');}", null)
        }
    }



    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF241221))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Alofz Two-Way Hub 🌐",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Real-time sync between Room & Web Assets",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFF1E4EC).copy(alpha = 0.7f)
                        )
                    )
                }
                
                Button(
                    onClick = {
                        scope.launch {
                            val json = viewModel.getSerializedDataJson()
                            val base64 = android.util.Base64.encodeToString(json.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
                            webViewRef?.evaluateJavascript("javascript:if(window.updateFromNativeBase64){window.updateFromNativeBase64('$base64');}", null)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD43D68)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Sync 🔄", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { paddingValues ->
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                android.webkit.WebView(ctx).apply {
                    webViewRef = this
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        allowFileAccess = true
                        allowContentAccess = true
                        mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    }
                    
                    webChromeClient = android.webkit.WebChromeClient()
                    
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isWebViewPageLoaded = true
                            
                            scope.launch {
                                val json = viewModel.getSerializedDataJson()
                                val base64 = android.util.Base64.encodeToString(json.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
                                view?.evaluateJavascript("javascript:if(window.updateFromNativeBase64){window.updateFromNativeBase64('$base64');}", null)
                            }
                        }
                    }
                    
                    addJavascriptInterface(AppSyncInterface(ctx, viewModel), "AppSync")
                    
                    loadUrl("file:///android_asset/web-hosting/index.html")
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            update = {
                webViewRef = it
            }
        )
    }
}

// ==========================================
// CORPORATE / ENTERPRISE PROFESSIONAL APP UI
// ==========================================

@Composable
fun CorporateSlateAppUI(
    viewModel: AppViewModel,
    currentTab: String,
    tasks: List<Task>,
    events: List<Event>,
    notes: List<Note>,
    transactions: List<Transaction>,
    totalBalance: Double,
    totalIncome: Double,
    totalExpense: Double,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    appCurrency: String,
    userName: String,
    avatarText: String,
    profileImageUri: String,
    completedCount: Int,
    totalCount: Int,
    cloudProgress: Float,
    lastSyncTime: String?,
    isSyncing: Boolean,
    onAddTaskClick: () -> Unit,
    onAddEventClick: () -> Unit,
    onEditEventClick: (Event) -> Unit,
    onAddNoteClick: () -> Unit,
    onAddMoneyClick: () -> Unit,
    onEditTask: (Task) -> Unit,
    onProfileSettingsClick: () -> Unit
) {
    var activeWaterHabit: Task? by remember { mutableStateOf(null) }
    var activeFocusSessionTask: Task? by remember { mutableStateOf(null) }
    var showAiAssistant by remember { mutableStateOf(false) }
    
    val bgLight = ArtistBg
    val cardBg = ArtistSurface
    val borderCol = ArtistBorder
    val textPrimary = ArtistInk
    val textSecondary = ArtistSlate
    val activeBlue = ArtistPlum
    val successColor = Color(0xFF16A34A)
    val primaryDark = ArtistPlum

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = bgLight,
            topBar = {
            Surface(
                color = primaryDark,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = { viewModel.forceSyncNow() }
                            )
                        ) {
                            Text(
                                text = "Alofz Daily",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = if (primaryDark == Color(0xFFFFFFFF) || (primaryDark.red > 0.8f && primaryDark.green > 0.8f)) Color.Black else Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(successColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Workspace Active",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (primaryDark == Color(0xFFFFFFFF) || (primaryDark.red > 0.8f && primaryDark.green > 0.8f)) Color.DarkGray else Color(0xFFCBD5E1),
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                val istZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
                                val cal = java.util.Calendar.getInstance(istZone)
                                val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                                val greeting = when (hour) {
                                    in 5..11 -> "Good Morning,"
                                    in 12..16 -> "Good Afternoon,"
                                    in 17..20 -> "Good Evening,"
                                    else -> "Good Night,"
                                }
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (primaryDark == Color(0xFFFFFFFF) || (primaryDark.red > 0.8f && primaryDark.green > 0.8f)) Color.DarkGray else Color(0xFFF1F5F9),
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = userName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (primaryDark == Color(0xFFFFFFFF) || (primaryDark.red > 0.8f && primaryDark.green > 0.8f)) Color.DarkGray else Color(0xFFF1F5F9),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (primaryDark == Color(0xFFFFFFFF)) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.2f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onProfileSettingsClick()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (profileImageUri.isNotEmpty()) {
                                    coil.compose.AsyncImage(
                                        model = profileImageUri,
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else {
                                    Text(text = avatarText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (primaryDark == Color(0xFFFFFFFF) || (primaryDark.red > 0.8f && primaryDark.green > 0.8f)) Color.Black else Color.White)
                                }
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAiAssistant = true },
                containerColor = primaryDark,
                contentColor = if (primaryDark == Color(0xFFFFFFFF) || (primaryDark.red > 0.8f && primaryDark.green > 0.8f)) Color.Black else Color.White
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant")
            }
        },
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = cardBg,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val corporateTabs = mutableListOf(
                    Triple("Tasks", "Backlog", Icons.Default.List),
                    Triple("Habits", "Routines", Icons.Default.Sync),
                    Triple("Calendar", "Schedules", Icons.Default.DateRange),
                    Triple("Notes", "Documents", Icons.Default.Edit),
                    Triple("Money", "Ledger", Icons.Default.AccountBalanceWallet),
                    Triple("Planner", "AI Hub", Icons.Default.Lightbulb)
                )

                corporateTabs.forEach { (tabKey, tabLabel, icon) ->
                    val isSelected = currentTab == tabKey
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.setTab(tabKey)
                        },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = tabLabel,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = activeBlue,
                            selectedTextColor = activeBlue,
                            indicatorColor = activeBlue.copy(alpha = 0.12f),
                            unselectedIconColor = textSecondary,
                            unselectedTextColor = textSecondary
                        )
                    )
                }
            }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(bgLight)
        ) {
            // Analytical KPI Dashboard Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Task Efficiency KPI
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Backlog Status",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                        val overdue = tasks.count { !it.isCompleted && it.dueDate.isNotEmpty() && it.dueDate < todayStr }
                        val dueToday = tasks.count { !it.isCompleted && it.dueDate == todayStr }
                        val progressText = buildString {
                            append(if (totalCount == 0) "0% Done" else "${(cloudProgress * 100).toInt()}% Ready")
                            if (overdue > 0) append(" • $overdue overdue")
                            else if (dueToday > 0) append(" • $dueToday due today")
                        }
                        Text(
                            text = progressText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(borderCol)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(cloudProgress)
                                    .background(activeBlue)
                            )
                        }
                    }
                }

                // Financial Balance KPI
                Card(
                    modifier = Modifier.weight(1.1f),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Net Liquid Balance",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val formattedBalance = DecimalFormat("#,##0.00").format(totalBalance)
                        Text(
                            text = "$appCurrency $formattedBalance",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (totalBalance >= 0) successColor else Color(0xFFDC2626)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ledger Reconciled",
                            fontSize = 10.sp,
                            color = textSecondary
                        )
                    }
                }

                // System Records Count KPI
                Card(
                    modifier = Modifier.weight(1.1f),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Recorded Data",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${events.size + notes.size} Logs",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "SCH: ${events.size} | DOC: ${notes.size}",
                            fontSize = 10.sp,
                            color = textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Sub-screen Container with Crossfade
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(200),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) { activeScreen ->
                when (activeScreen) {
                    "Tasks" -> CorporateTasksScreen(
                        tasks = tasks,
                        onAddClick = onAddTaskClick,
                        onToggle = { viewModel.toggleTask(it) },
                        onDelete = { viewModel.deleteTask(it) },
                        onEdit = onEditTask,
                        onDateClick = { date ->
                            viewModel.selectCalendarDate(date)
                            viewModel.setTab("Calendar")
                        },
                        onStartFocus = { activeFocusSessionTask = it }
                    )
                    "Habits" -> CorporateHabitsScreen(
                        tasks = tasks,
                        onAddClick = onAddTaskClick,
                        onAddTemplate = { title, category, type -> 
                            // Quick task creation logic using viewModel, ideally through the caller but we can just use the provided viewModel
                            viewModel.addTask(title = title, category = category, priorityTag = "", isHabit = true, dueDate = "", dueTime = "", detailNote = if (type == "counter") "0" else "", hasReminder = true, repeatInterval = "Daily", imageUri = "")
                        },
                        onToggle = { viewModel.toggleTask(it) },
                        onDelete = { viewModel.deleteTask(it) },
                        onEdit = onEditTask,
                        onOpenWaterScreen = { activeWaterHabit = it }
                    )
                    "Calendar" -> CorporateCalendarScreen(
                        tasks = tasks,
                        events = events,
                        selectedDate = viewModel.selectedCalendarDate.collectAsState().value,
                        onDateSelect = { viewModel.selectCalendarDate(it) },
                        onAddClick = onAddEventClick,
                        onSyncDeviceCalendar = { viewModel.syncWithDeviceCalendar() },
                        onDelete = { viewModel.deleteEvent(it) },
                        onEditEvent = onEditEventClick,
                        onToggleTask = { viewModel.toggleTask(it) },
                        onDeleteTask = { viewModel.deleteTask(it) },
                        onEditTask = onEditTask,
                        onToggleEvent = { viewModel.toggleEvent(it) }
                    )
                    "Notes" -> CorporateNotesScreen(
                        notes = notes,
                        onAddClick = onAddNoteClick,
                        onDelete = { viewModel.deleteNote(it) }
                    )
                    "Money" -> CorporateMoneyScreen(
                        transactions = transactions,
                        totalBalance = totalBalance,
                        onAddClick = onAddMoneyClick,
                        onDelete = { viewModel.deleteTransaction(it) },
                        appCurrency = appCurrency
                    )
                    "Insights", "Analytics" -> CorporateAnalyticsScreen(
                        tasks = tasks,
                        notes = notes,
                        transactions = transactions
                    )
                    "Planner" -> CorporatePlannerScreen(
                        viewModel = viewModel
                    )
                } // closes when
            } // closes Crossfade
        } // closes Column
    } // closes Scaffold content padding block
    
    // Water Screen Overlay inside the Box, above Scaffold
    if (activeFocusSessionTask != null) {
        AIFocusSessionDialog(
            task = activeFocusSessionTask!!,
            viewModel = viewModel,
            onClose = { activeFocusSessionTask = null }
        )
    }

    if (showAiAssistant) {
        AiAssistantDialog(
            onDismiss = { showAiAssistant = false },
            viewModel = viewModel
        )
    }

    if (activeWaterHabit != null) {
        val habit = activeWaterHabit!!
        val currentVol = habit.detailNote.toIntOrNull() ?: 0
        val target = 4000
        WaterIntakeHabitScreen(
            currentAmount = currentVol,
            targetAmount = target,
            onAddAmount = { amt ->
                val newAmt = currentVol + amt
                viewModel.editTask(habit.copy(detailNote = newAmt.toString(), isCompleted = newAmt >= target))
                activeWaterHabit = habit.copy(detailNote = newAmt.toString(), isCompleted = newAmt >= target)
            },
            onBack = { activeWaterHabit = null }
        )
    }
} // closes Box
} // closes CorporateSlateAppUI function

@Composable
fun CorporateHabitsScreen(
    tasks: List<Task>,
    onAddClick: () -> Unit,
    onAddTemplate: (title: String, category: String, type: String) -> Unit,
    onToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onOpenWaterScreen: (Task) -> Unit
) {
    var showTemplatesOptions by remember { mutableStateOf(false) }

    val habits = tasks.filter { it.isHabit }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                Text(
                    text = "Corporate Routines",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = Color.DarkGray),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            if (habits.isEmpty()) {
                item {
                    Text("No routines configured.", color = Color.Gray, modifier = Modifier.padding(vertical = 16.dp))
                }
            } else {
                items(habits) { habit ->
                    val isWater = habit.title.contains("Water", ignoreCase = true)
                    val parts = habit.imageUri?.split("|")
                    val stickerId = parts?.getOrNull(0)?.takeIf { it.isNotBlank() }
                    val colorHex = parts?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    
                    val cardBgColor = try {
                        if (colorHex != null) androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(colorHex)) else Color.White
                    } catch(e: Exception) { Color.White }
                    
                    val stickerEmoji = when (stickerId) {
                        "home" -> "🏡 "
                        "work" -> "💻 "
                        "fitness" -> "🏋️ "
                        "treat" -> "🍰 "
                        "cart" -> "🛒 "
                        "idea" -> "💡 "
                        "flower" -> "🌸 "
                        else -> if (isWater) "💧 " else ""
                    }

                    var isExpanded by remember { mutableStateOf(false) }
                    val scale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (habit.isCompleted && !isWater) 1.02f else 1.0f,
                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBgColor,
                        border = BorderStroke(1.5.dp, if (habit.isCompleted && !isWater) ArtistPlum.copy(alpha = 0.5f) else Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .scale(scale)
                            .clickable {
                                if (isWater) {
                                    onOpenWaterScreen(habit)
                                } else {
                                    isExpanded = !isExpanded
                                }
                            }
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isWater) {
                                    // Animated Checkbox
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(if (habit.isCompleted) ArtistPlum else Color.Transparent, CircleShape)
                                            .border(2.dp, if (habit.isCompleted) Color.Transparent else ArtistSlate.copy(alpha = 0.5f), CircleShape)
                                            .clickable { onToggle(habit) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.animation.AnimatedVisibility(visible = habit.isCompleted) {
                                            Icon(Icons.Default.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                } else {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.size(28.dp).background(Color(0xFF3B82F6).copy(alpha=0.1f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.WaterDrop, contentDescription = "Water", tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$stickerEmoji${habit.title}",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (habit.isCompleted && !isWater) ArtistSlate else ArtistInk,
                                        textDecoration = if (habit.isCompleted && !isWater) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                    )
                                    if (isWater) {
                                        val amt = habit.detailNote.toIntOrNull() ?: 0
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (amt / 4000f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                            color = Color(0xFF3B82F6),
                                            trackColor = Color(0xFFDBEAFE)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (habit.habitStreak > 0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.LocalFireDepartment, contentDescription = "Streak", tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("${habit.habitStreak} days", fontSize = 12.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Black)
                                            }
                                        }
                                        if (isWater) {
                                            val amt = habit.detailNote.toIntOrNull() ?: 0
                                            Text("${amt}ml / 4000ml", fontSize = 12.sp, color = Color(0xFF1D4ED8), fontWeight = FontWeight.Bold)
                                        } else if (habit.dueTime.isNotEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Schedule, contentDescription = "Time", tint = ArtistSlate, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(habit.dueTime, fontSize = 12.sp, color = ArtistSlate, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                            }
                            
                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha=0.03f)).padding(16.dp)) {
                                    if (habit.detailNote.isNotBlank() && !isWater) {
                                        Text(habit.detailNote, fontSize = 13.sp, color = ArtistSlate, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, modifier = Modifier.padding(bottom = 12.dp))
                                    }
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        TextButton(onClick = { onDelete(habit) }, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF4444))) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Delete")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(onClick = { onEdit(habit) }, colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum), contentPadding = PaddingValues(horizontal = 16.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit Habit")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showTemplatesOptions = true },
            containerColor = ArtistPlum,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Routine")
        }

        if (showTemplatesOptions) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { showTemplatesOptions = false }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Add Habit", fontSize = 20.sp, fontWeight = FontWeight.Black, color = ArtistInk, modifier = Modifier.padding(bottom = 16.dp))
                        
                        Text("Smart Templates", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ArtistSlate, modifier = Modifier.padding(bottom = 12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFFEFF6FF)).clickable {
                                showTemplatesOptions = false
                                onAddTemplate("💧 Water Intake", "Health", "counter")
                            }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("💧", fontSize = 32.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Water", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                                }
                            }
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFDF4FF)).clickable {
                                showTemplatesOptions = false
                                onAddTemplate("📚 Study Session", "Study", "duration")
                            }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("📚", fontSize = 32.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Study", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF86198F))
                                }
                            }
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFFECFCCB)).clickable {
                                showTemplatesOptions = false
                                onAddTemplate("🏃 Daily Exercise", "Health", "checkbox")
                            }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🏃", fontSize = 32.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Exercise", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3F6212))
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        TextButton(onClick = {
                            showTemplatesOptions = false
                            onAddClick()
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("Create Custom Habit", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ArtistPlum)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CorporateTasksScreen(
    tasks: List<Task>,
    onAddClick: () -> Unit,
    onToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDateClick: ((String) -> Unit)? = null,
    onStartFocus: (Task) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date()) }

    val categories = listOf("All", "🔁 Routine", "💼 Work", "💊 Health", "🛋 Chill")

    val bgLight = ArtistBg
    val cardBg = ArtistSurface
    val borderCol = ArtistBorder
    val textPrimary = ArtistInk
    val textSecondary = ArtistSlate
    val activeBlue = ArtistPlum

    val filteredTasks = remember(tasks, searchQuery, categoryFilter) {
        tasks.filter { task ->
            val matchesQuery = task.title.contains(searchQuery, ignoreCase = true)
            val matchesCat = if (categoryFilter == "All" || categoryFilter == "ALL") {
                true
            } else {
                val cleanFilter = if (categoryFilter.contains(" ")) categoryFilter.substringAfter(" ").trim() else categoryFilter
                task.category.contains(cleanFilter, ignoreCase = true)
            }
            !task.isHabit && matchesQuery && matchesCat
        }
    }

    var selectedSubTab by remember { mutableStateOf("tasks") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Daily Operations & Tracker",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, color = textPrimary),
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = "Manage your routine, tasks, and daily habits with exact alarms",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )
            }

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = activeBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.6.dp))
                Text("Add", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .background(borderCol.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selectedSubTab == "tasks") activeBlue else Color.Transparent)
                    .clickable { selectedSubTab = "tasks" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Tasks",
                        tint = if (selectedSubTab == "tasks") Color.White else textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tasks Backlog",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedSubTab == "tasks") Color.White else textSecondary
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selectedSubTab == "habits") activeBlue else Color.Transparent)
                    .clickable { selectedSubTab = "habits" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Habits",
                        tint = if (selectedSubTab == "habits") Color.White else textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Cozy Habits",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedSubTab == "habits") Color.White else textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedSubTab == "tasks") {
            var searchIsFocused by remember { mutableStateOf(false) }
        val currentBorderCol = if (searchIsFocused) activeBlue else borderCol

        androidx.compose.foundation.text.BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .onFocusChanged { focusState ->
                    searchIsFocused = focusState.isFocused
                },
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cardBg, RoundedCornerShape(12.dp))
                        .border(1.dp, currentBorderCol, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search, 
                        contentDescription = "Search", 
                        tint = textSecondary, 
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search action items...", fontSize = 12.sp, color = textSecondary)
                        }
                        innerTextField()
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Clear, 
                                contentDescription = "Clear Search", 
                                tint = textSecondary, 
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                val isSelected = categoryFilter == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) activeBlue else cardBg)
                        .border(
                            1.dp,
                            if (isSelected) activeBlue else borderCol,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { categoryFilter = cat }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else textSecondary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val activeTasks = filteredTasks.filter { !it.isCompleted }.sortedWith(compareBy<Task> { task ->
            // Deadline protection: Sort by due date if it's approaching
            if (task.dueDate.isNotEmpty()) {
                val isOverdue = task.dueDate < todayStr
                val isDueToday = task.dueDate == todayStr
                when {
                    isOverdue -> 0
                    isDueToday -> 1
                    else -> 2
                }
            } else {
                3
            }
        }.thenBy { it.dueDate }.thenByDescending { it.priorityTag.isNotEmpty() })
        
        val completedTasks = filteredTasks.filter { it.isCompleted }

        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.List, contentDescription = "Empty", tint = textSecondary, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No Backlog Tasks Found",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = textPrimary
                    )
                    Text(
                        text = "No action items matching the current filter query.",
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeTasks.isNotEmpty()) {
                    items(activeTasks) { task ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, borderCol),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onToggle(task) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = activeBlue,
                                        uncheckedColor = textSecondary
                                    )
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = textPrimary
                                    )
                                    if (!task.detailNote.isNullOrBlank()) {
                                        Text(
                                            text = task.detailNote,
                                            fontSize = 11.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            color = textSecondary.copy(alpha = 0.8f),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (task.isHabit) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Habit",
                                                tint = activeBlue,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        val cleanPriority = task.priorityTag.replace(Regex("[^a-zA-Z0-9 ]"), "").trim().uppercase()
                                        if (cleanPriority.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Priority",
                                                tint = Color(0xFFE11D48),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        if (!task.detailNote.isNullOrBlank()) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = "Notes",
                                                tint = textSecondary.copy(alpha = 0.7f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }

                                        if (task.dueDate.isNotEmpty()) {
                                            val sdf = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()) }
                                            val nearDateStr = remember {
                                                val c = Calendar.getInstance()
                                                c.add(Calendar.DAY_OF_YEAR, 2)
                                                sdf.format(c.time)
                                            }
                                            
                                            val isOverdue = !task.isCompleted && task.dueDate < todayStr
                                            val isToday = !task.isCompleted && task.dueDate == todayStr
                                            val isNear = !task.isCompleted && task.dueDate > todayStr && task.dueDate <= nearDateStr

                                            val bgColor = when {
                                                isOverdue || isToday -> Color(0xFFFEF2F2)
                                                isNear -> Color(0xFFFFF7ED)
                                                else -> Color.Transparent
                                            }
                                            val bdColor = when {
                                                isOverdue || isToday -> BorderStroke(1.dp, Color(0xFFFCA5A5))
                                                isNear -> BorderStroke(1.dp, Color(0xFFFFEDD5))
                                                else -> null
                                            }
                                            val fgColor = when {
                                                isOverdue || isToday -> Color(0xFFDC2626)
                                                isNear -> Color(0xFFF97316)
                                                else -> textSecondary
                                            }
                                            val labelText = when {
                                                isToday -> "Due Today: ${task.dueDate}"
                                                isOverdue -> "Overdue: ${task.dueDate}"
                                                else -> "Due: ${task.dueDate}"
                                            }
                                            val labelIcon = when {
                                                isToday -> Icons.Default.Warning
                                                isOverdue -> Icons.Default.Error
                                                else -> Icons.Default.CalendarToday
                                            }
                                            
                                            androidx.compose.material3.Surface(
                                                color = bgColor,
                                                border = bdColor,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .clickable { onDateClick?.invoke(task.dueDate) }
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                                                    Icon(
                                                        imageVector = labelIcon,
                                                        contentDescription = null,
                                                        tint = fgColor,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = labelText,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = fgColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                IconButton(onClick = { onStartFocus(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Focus", tint = Color(0xFFFF6B6B), modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onEdit(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = textSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDelete(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                if (completedTasks.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Completed Tasks",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            ),
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                        )
                    }
                    items(completedTasks) { task ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, borderCol.copy(alpha = 0.5f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onToggle(task) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = activeBlue,
                                        uncheckedColor = textSecondary
                                    )
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = textSecondary.copy(alpha = 0.6f),
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                    if (!task.detailNote.isNullOrBlank()) {
                                        Text(
                                            text = task.detailNote,
                                            fontSize = 11.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            color = textSecondary.copy(alpha = 0.6f),
                                            textDecoration = TextDecoration.LineThrough,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (task.isHabit) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Habit",
                                                tint = activeBlue.copy(alpha = 0.6f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        val cleanPriority = task.priorityTag.replace(Regex("[^a-zA-Z0-9 ]"), "").trim().uppercase()
                                        if (cleanPriority.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Priority",
                                                tint = Color(0xFFE11D48).copy(alpha = 0.6f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        if (task.dueDate.isNotEmpty()) {
                                            androidx.compose.material3.Surface(
                                                color = Color.Transparent,
                                                modifier = Modifier
                                                    .clickable { onDateClick?.invoke(task.dueDate) }
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(10.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Due: ${task.dueDate}",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = textSecondary.copy(alpha = 0.6f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                IconButton(onClick = { onEdit(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = textSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDelete(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        } else {
            val activeHabits = tasks.filter { task ->
                val matchesCat = if (categoryFilter == "All" || categoryFilter == "ALL") {
                    true
                } else {
                    val cleanFilter = if (categoryFilter.contains(" ")) categoryFilter.substringAfter(" ").trim() else categoryFilter
                    task.category.contains(cleanFilter, ignoreCase = true)
                }
                task.isHabit && matchesCat
            }
            val maxStreak = activeHabits.maxOfOrNull { it.habitStreak } ?: 0

            val userRank = when {
                maxStreak == 0 -> "Garden Sprout"
                maxStreak in 1..2 -> "Gentle Whisperer"
                maxStreak in 3..5 -> "Cozy Trailblazer"
                maxStreak in 6..10 -> "Streak Alchemist"
                maxStreak in 11..20 -> "Mindful Champion"
                else -> "Zen Mastery Legend"
            }

            val positiveNote = when {
                maxStreak == 0 -> "Let's plant our first seeds today, sweet soul!"
                maxStreak in 1..2 -> "Every tiny step counts. You are doing wonderfully!"
                maxStreak in 3..5 -> "Consistency looks beautiful on you! Keep rising!"
                maxStreak in 6..10 -> "Look at you shine! Streaking with authentic grace!"
                else -> "An absolute master of habits. Peace and structure flows!"
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, borderCol)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(activeBlue.copy(alpha = 0.08f), bgLight)
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LUMINOUS HABIT RANK",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeBlue,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = userRank,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = positiveNote,
                            fontSize = 11.sp,
                            color = textSecondary,
                            lineHeight = 15.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(activeBlue.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (maxStreak > 0) Icons.Default.LocalFireDepartment else Icons.Default.Eco,
                                contentDescription = "Rank Icon",
                                tint = activeBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${maxStreak}d Streak",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }
                }
            }

            if (activeHabits.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Star, contentDescription = "Empty Habits", tint = textSecondary, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Active Habits",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Click 'Add' (or Add Task) and toggle the Star icon to configure your first daily habit!",
                            fontSize = 11.sp,
                            color = textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                val timelineDays = remember {
                    val sdf = SimpleDateFormat("E", Locale.getDefault())
                    val days = mutableListOf<String>()
                    for (offset in 6 downTo 0) {
                        val targetCal = Calendar.getInstance()
                        targetCal.add(Calendar.DAY_OF_YEAR, -offset)
                        days.add(sdf.format(targetCal.time).substring(0, 1))
                    }
                    days
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeHabits) { habit ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (habit.isCompleted) activeBlue.copy(alpha = 0.4f) else borderCol),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(activeBlue.copy(alpha = 0.1f), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val categoryIcon = when (habit.category.lowercase()) {
                                                "routine" -> Icons.Default.Sync
                                                "work" -> Icons.Default.Work
                                                "health" -> Icons.Default.Favorite
                                                "chill" -> Icons.Default.Spa
                                                "personal" -> Icons.Default.Person
                                                "finance" -> Icons.Default.AttachMoney
                                                "groceries" -> Icons.Default.ShoppingCart
                                                "ideas" -> Icons.Default.Lightbulb
                                                else -> Icons.Default.Star
                                            }
                                            Icon(imageVector = categoryIcon, contentDescription = "Category", tint = activeBlue, modifier = Modifier.size(18.dp))
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = habit.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = textPrimary,
                                                style = if (habit.isCompleted) MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough) else MaterialTheme.typography.bodyMedium
                                            )

                                            val timeText = if (habit.dueTime.isNotEmpty()) habit.dueTime else "10:00 AM"
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Notifications,
                                                    contentDescription = "Reminder Time",
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Daily at $timeText",
                                                    fontSize = 10.sp,
                                                    color = textSecondary
                                                )
                                                if (habit.hasReminder) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(Icons.Default.NotificationsActive, contentDescription = "Active", tint = activeBlue, modifier = Modifier.size(10.dp))
                                                }
                                            }
                                        }

                                        if (habit.habitStreak > 0) {
                                            Row(
                                                modifier = Modifier
                                                    .background(Color(0xFFFFF7ED), RoundedCornerShape(10.dp))
                                                    .border(1.dp, Color(0xFFFED7AA), RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.LocalFireDepartment, contentDescription = "Streak", tint = Color(0xFFC2410C), modifier = Modifier.size(10.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(text = "${habit.habitStreak}d", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color(0xFFC2410C))
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }

                                    IconButton(
                                        onClick = { onToggle(habit) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(if (habit.isCompleted) activeBlue else activeBlue.copy(alpha = 0.1f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Mark Habit Completed",
                                            tint = if (habit.isCompleted) Color.White else activeBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Consistency Timeline",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textSecondary
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        for (offset in 6 downTo 0) {
                                            val dayChar = timelineDays[6 - offset]

                                            val isToday = (offset == 0)
                                            val isDotCompleted = if (habit.isCompleted) {
                                                offset < habit.habitStreak
                                            } else {
                                                offset > 0 && offset <= habit.habitStreak
                                            }

                                            val dotBg = when {
                                                isDotCompleted -> activeBlue
                                                isToday -> activeBlue.copy(alpha = 0.15f)
                                                else -> borderCol.copy(alpha = 0.4f)
                                            }
                                            val dotBorderColor = when {
                                                isDotCompleted -> activeBlue
                                                isToday -> activeBlue
                                                else -> borderCol
                                            }
                                            val dotTextColor = when {
                                                isDotCompleted -> Color.White
                                                isToday -> activeBlue
                                                else -> textSecondary
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(dotBg)
                                                    .border(1.dp, dotBorderColor, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = dayChar,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = dotTextColor
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { onEdit(habit) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("Edit Reminder", fontSize = 11.sp, color = activeBlue, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    TextButton(
                                        onClick = { onDelete(habit) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("Remove", fontSize = 11.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CorporateCalendarScreen(
    tasks: List<Task>,
    events: List<Event>,
    selectedDate: String,
    onDateSelect: (String) -> Unit,
    onAddClick: () -> Unit,
    onSyncDeviceCalendar: () -> Unit,
    onDelete: (Event) -> Unit,
    onEditEvent: (Event) -> Unit,
    onToggleTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    onEditTask: (Task) -> Unit,
    onToggleEvent: (Event) -> Unit = {}
) {
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val today = remember { Calendar.getInstance() }
    val todayStr = remember { sdf.format(today.time) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val calendarPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onSyncDeviceCalendar()
        } else {
            android.widget.Toast.makeText(context, "Calendar permission is required to sync", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        onDateSelect(todayStr)
    }

    var displayedCalendar by remember {
        mutableStateOf(Calendar.getInstance().apply {
            if (selectedDate.isNotEmpty()) {
                val parts = selectedDate.split("-")
                try {
                    set(Calendar.YEAR, parts[0].toInt())
                    set(Calendar.MONTH, parts[1].toInt() - 1)
                } catch (e: Exception) {}
            }
        })
    }
    
    var calendarViewMode by remember { mutableStateOf("Agenda") } // "Month", "Week", "Agenda"

    LaunchedEffect(selectedDate) {
        if (selectedDate.isNotEmpty()) {
            val parts = selectedDate.split("-")
            try {
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, parts[0].toInt())
                    set(Calendar.MONTH, parts[1].toInt() - 1)
                }
                displayedCalendar = newCal
            } catch (e: Exception) {}
        }
    }

    val daysInMonthList = remember(displayedCalendar) {
        val list = mutableListOf<Calendar?>()
        val cal = displayedCalendar.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        
        // Pad the initial slots
        val padding = firstDayOfWeek - 1
        for (i in 0 until padding) {
            list.add(null)
        }
        
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..totalDays) {
            val dCal = cal.clone() as Calendar
            dCal.set(Calendar.DAY_OF_MONTH, day)
            list.add(dCal)
        }
        list
    }

    val rows = remember(daysInMonthList) {
        daysInMonthList.chunked(7).map { row ->
            if (row.size < 7) {
                row + List(7 - row.size) { null }
            } else {
                row
            }
        }
    }

    val selectedTasks = remember(tasks, selectedDate) {
        tasks.filter { task -> 
            task.dueDate == selectedDate || 
            (task.isHabit && (task.repeatInterval == "Daily" || task.repeatInterval == "Weekdays" || task.repeatInterval == "Weekends" || task.repeatInterval == "Custom")) 
        }
    }

    val selectedEvents = remember(events, selectedDate) {
        events.filter { it.eventDate == selectedDate }
    }

    val outstandingCorporateDues = remember(tasks, selectedDate) {
        tasks.filter { !it.isCompleted && !it.isHabit && !it.dueDate.isNullOrBlank() && it.dueDate < selectedDate }
    }

    val bgLight = ArtistBg
    val cardBg = ArtistSurface
    val borderCol = ArtistBorder
    val textPrimary = ArtistInk
    val textSecondary = ArtistSlate
    val activeBlue = ArtistPlum

    val selectedDateDisplay = remember(selectedDate) {
        try {
            val date = sdf.parse(selectedDate)
            if (date != null) {
                SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault()).format(date)
            } else {
                selectedDate
            }
        } catch (e: Exception) {
            selectedDate
        }
    }

    val formattedSelectedDateTitle = remember(selectedDate) {
        if (selectedDate == todayStr) {
            "Today's Agenda"
        } else {
            selectedDateDisplay
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(10.dp))

        // View Mode Switcher and Add Event
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val modes = listOf("Month", "Week", "Agenda")
                modes.forEach { mode ->
                    val isSelected = calendarViewMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color.White else Color.Transparent)
                            .clickable { calendarViewMode = mode }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) ArtistPlum else ArtistSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Sync Calendar Button
            IconButton(
                onClick = {
                    if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        onSyncDeviceCalendar()
                    } else {
                        calendarPermissionLauncher.launch(android.Manifest.permission.READ_CALENDAR)
                    }
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8F5E9))
                    .border(1.dp, Color(0xFF81C784), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Sync, contentDescription = "Sync Device Calendar", tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
            }
            
            Spacer(modifier = Modifier.width(10.dp))

            // Premium Add Event Button
            IconButton(
                onClick = onAddClick,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArtistPlum)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        androidx.compose.animation.AnimatedVisibility(visible = calendarViewMode == "Month") {
            // Month Selector Bar (Premium Aesthetic)
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, borderCol)
            ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayedCalendar.time),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, color = textPrimary)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(activeBlue.copy(alpha = 0.1f))
                                .clickable {
                                    displayedCalendar = Calendar.getInstance()
                                    onDateSelect(todayStr)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Today", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = activeBlue)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFF1F5F9))) {
                            IconButton(
                                onClick = {
                                    val newCal = displayedCalendar.clone() as Calendar
                                    newCal.add(Calendar.MONTH, -1)
                                    displayedCalendar = newCal
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev Month", tint = activeBlue, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    val newCal = displayedCalendar.clone() as Calendar
                                    newCal.add(Calendar.MONTH, 1)
                                    displayedCalendar = newCal
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next Month", tint = activeBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Weekday Labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    val weekdays = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                    weekdays.forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Days Month Grid
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (i in 0..6) {
                            val dayCal = week.getOrNull(i)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (dayCal != null) {
                                    val dateStr = sdf.format(dayCal.time)
                                    val isSelected = dateStr == selectedDate
                                    val isToday = dateStr == todayStr
                                    val dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH).toString()

                                    val hasEventsOnDay = events.any { it.eventDate == dateStr }
                                    val hasTasksOnDay = tasks.any { it.dueDate == dateStr }
                                    val hasIncompleteDueOnDay = tasks.any { !it.isCompleted && !it.dueDate.isNullOrBlank() && it.dueDate == dateStr && it.dueDate <= todayStr }

                                    val bgModifier = when {
                                        isSelected -> Modifier.background(activeBlue, CircleShape)
                                        isToday -> Modifier.border(1.5.dp, activeBlue.copy(alpha = 0.6f), CircleShape)
                                        hasIncompleteDueOnDay -> Modifier
                                            .background(Color(0xFFFEF2F2), CircleShape)
                                            .border(1.5.dp, Color(0xFFFCA5A5), CircleShape)
                                        else -> Modifier
                                    }

                                    Column(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { onDateSelect(dateStr) }
                                            .then(bgModifier),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = dayOfMonth,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Black else FontWeight.Medium,
                                            color = when {
                                                isSelected -> Color.White
                                                isToday -> activeBlue
                                                hasIncompleteDueOnDay -> Color(0xFFDC2626)
                                                dayCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY -> Color(0xFFDC2626)
                                                else -> textPrimary
                                            }
                                        )

                                        // Activity indicators dots
                                        if (hasEventsOnDay || hasTasksOnDay) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (hasEventsOnDay) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(3.dp)
                                                            .background(if (isSelected) Color.White else Color(0xFFFFB3BA), CircleShape)
                                                    )
                                                }
                                                if (hasTasksOnDay) {
                                                    val dotColor = when {
                                                        isSelected -> Color.White
                                                        hasIncompleteDueOnDay -> Color(0xFFDC2626)
                                                        else -> activeBlue
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(3.dp)
                                                            .background(dotColor, CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } // End of AnimatedVisibility

        androidx.compose.animation.AnimatedVisibility(visible = calendarViewMode == "Week") {
            val listState = rememberLazyListState()
            val dateList = remember {
                val list = mutableListOf<Calendar>()
                val todayCal = Calendar.getInstance()
                todayCal.add(Calendar.DAY_OF_YEAR, -30)
                for (i in 0..90) {
                    val c = Calendar.getInstance()
                    c.time = todayCal.time
                    c.add(Calendar.DAY_OF_YEAR, i)
                    list.add(c)
                }
                list
            }
            LaunchedEffect(selectedDate) {
                val idx = dateList.indexOfFirst {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it.time) == selectedDate
                }
                if (idx != -1) {
                    listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
                }
            }
            val dayNameFormatCorp = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
            val dateLocalFormatCorp = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dateList, key = { it.timeInMillis }) { dayCal ->
                    val dayName = remember(dayCal.timeInMillis) { dayNameFormatCorp.format(dayCal.time) }
                    val dayNum = dayCal.get(Calendar.DAY_OF_MONTH)
                    val dateStrLocal = remember(dayCal.timeInMillis) { dateLocalFormatCorp.format(dayCal.time) }
                    
                    val isSelected = selectedDate == dateStrLocal
                    val isToday = todayStr == dateStrLocal
                    val hasEvents = events.any { it.eventDate == dateStrLocal }

                    val bgColor by androidx.compose.animation.animateColorAsState(if (isSelected) ArtistPlum else Color.Transparent)
                    val contentColor by androidx.compose.animation.animateColorAsState(if (isSelected) Color.White else ArtistInk)
                    val borderColor by androidx.compose.animation.animateColorAsState(if (isToday && !isSelected) ArtistPlum else Color.Transparent)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                            .clickable { onDateSelect(dateStrLocal) }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = dayName.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White.copy(alpha = 0.8f) else ArtistSlate
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dayNum.toString(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (hasEvents) (if (isSelected) Color.White else ArtistPink) else Color.Transparent)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (calendarViewMode == "Agenda") {
            var agendaFilter by remember { mutableStateOf("Today") }
            val agendaFilters = listOf("Today", "Tomorrow", "This Week", "This Month", "All")
            LazyRow(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(agendaFilters) { filter ->
                    val isSelected = agendaFilter == filter
                    Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if(isSelected) ArtistPlum else Color(0xFFF1F5F9)).clickable{ agendaFilter = filter }.padding(horizontal=12.dp, vertical=6.dp)) {
                        Text(filter, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if(isSelected) Color.White else ArtistSlate)
                    }
                }
            }

            // Simple agenda list grouping
            val currentCal = Calendar.getInstance()
            val todayFilterStr = sdf.format(currentCal.time)
            currentCal.add(Calendar.DAY_OF_YEAR, 1)
            val tomorrowFilterStr = sdf.format(currentCal.time)
            
            val filteredEvents = remember(agendaFilter, events, todayFilterStr, tomorrowFilterStr) {
                when (agendaFilter) {
                    "Today" -> events.filter { it.eventDate == todayFilterStr }
                    "Tomorrow" -> events.filter { it.eventDate == tomorrowFilterStr }
                    "This Week" -> events.take(15) // Simplified for UI
                    "This Month" -> events.take(30)
                    else -> events
                }
            }
            
            val filteredTasks = remember(agendaFilter, selectedTasks, todayFilterStr, tomorrowFilterStr) {
                when (agendaFilter) {
                    "Today" -> selectedTasks.filter { it.dueDate == todayFilterStr && !it.isCompleted }
                    "Tomorrow" -> selectedTasks.filter { it.dueDate == tomorrowFilterStr && !it.isCompleted }
                    "This Week" -> selectedTasks.filter { !it.isCompleted }.take(15)
                    "This Month" -> selectedTasks.filter { !it.isCompleted }.take(30)
                    else -> selectedTasks.filter { !it.isCompleted }
                }
            }

            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                
                // 1. Due Tasks Section
                if (outstandingCorporateDues.isNotEmpty() && (agendaFilter == "Today" || agendaFilter == "All")) {
                    item {
                        Text("Overdue Targets", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFFDC2626), modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(outstandingCorporateDues.sortedBy { it.dueDate }) { task ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)), border = BorderStroke(1.dp, Color(0xFFFCA5A5)), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleTask(task) }, modifier = Modifier.size(24.dp)) {
                                    Icon(imageVector = Icons.Default.RadioButtonUnchecked, contentDescription = "Complete", tint = Color(0xFFDC2626))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f).clickable { onEditTask(task) }) {
                                    Text(task.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF991B1B))
                                    Text("Due: ${task.dueDate}", fontSize = 10.sp, color = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                }

                if (filteredEvents.isEmpty() && filteredTasks.isEmpty() && outstandingCorporateDues.isEmpty()) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No Upcoming Events", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ArtistSlate)
                            Text("Your agenda is clear for $agendaFilter. Enjoy!", fontSize = 12.sp, color = textSecondary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onAddClick, colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum)) {
                                Text("Add Event")
                            }
                        }
                    }
                } else {
                    val groups = listOf("Morning" to 0..11, "Afternoon" to 12..16, "Evening" to 17..20, "Night" to 21..23)
                    groups.forEach { (groupName, hourRange) ->
                        val groupEvents = filteredEvents.filter { e -> 
                            val h = e.timeText.takeWhile { it.isDigit() }.toIntOrNull() ?: 12
                            val isPm = e.timeText.contains("PM", ignoreCase = true)
                            val hour24 = if (isPm && h < 12) h + 12 else if (!isPm && h == 12) 0 else h
                            hour24 in hourRange
                        }
                        if (groupEvents.isNotEmpty()) {
                            item {
                                Text(text = groupName, fontSize = 14.sp, fontWeight = FontWeight.Black, color = textPrimary, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                            }
                            items(groupEvents.sortedBy { it.timeText }) { event ->
                                EventRowItem(
                                    event = event,
                                    onDelete = onDelete,
                                    onEdit = onEditEvent,
                                    onToggle = onToggleEvent
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                    
                    if (filteredTasks.isNotEmpty()) {
                        item {
                            Text(text = "Agenda Tasks", fontSize = 14.sp, fontWeight = FontWeight.Black, color = textPrimary, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                        }
                        items(filteredTasks.sortedBy { it.priorityTag }) { task -> // Smart sort by priority
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, ArtistBorder), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onToggleTask(task) }, modifier = Modifier.size(24.dp)) {
                                        Icon(imageVector = Icons.Default.RadioButtonUnchecked, contentDescription = "Complete", tint = ArtistSlate)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f).clickable { onEditTask(task) }) {
                                        Text(task.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArtistInk)
                                        if (task.priorityTag.isNotEmpty()) {
                                            Text(task.priorityTag, fontSize = 10.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
        // Daily Checklist & Schedules list for selected date
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedSelectedDateTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = textPrimary)
            )

            val totalEngagements = selectedEvents.size + selectedTasks.size + outstandingCorporateDues.size
            if (totalEngagements > 0) {
                Box(
                    modifier = Modifier
                        .background(activeBlue.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$totalEngagements items",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeBlue
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Time-based hourly rows (Google Calendar style)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Check if there are overdue tasks
            if (outstandingCorporateDues.isNotEmpty()) {
                item {
                    Text(
                        text = "Outstanding Dues (Overdue)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFDC2626),
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                items(outstandingCorporateDues) { task ->
                    val isCompleted = task.isCompleted
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleTask(task) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "Toggle Complete",
                                        tint = if (isCompleted) activeBlue else Color(0xFFDC2626),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onEditTask(task) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = task.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFFDC2626),
                                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )

                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFFFEE2E2), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = task.category.ifEmpty { "Task" },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFDC2626)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Overdue: ${task.dueDate}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFDC2626)
                                        )
                                        if (task.detailNote.isNotEmpty()) {
                                            Text(
                                                text = task.detailNote,
                                                fontSize = 10.sp,
                                                color = Color(0xFF991B1B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onEditTask(task) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Task", tint = Color(0xFF7F1D1D), modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDeleteTask(task) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // Render 24 hourly rows
            val unscheduledTasks = selectedTasks.filter { task ->
                task.dueTime.isBlank()
            }
            if (unscheduledTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "Any-Time Tasks",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 72.dp)
                    )
                }
                items(unscheduledTasks) { task ->
                    val isCompleted = task.isCompleted
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (isCompleted) Color(0xFFF1F5F9) else Color(0xFFFDF4FF)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isCompleted) Color(0xFFE2E8F0) else ArtistPlum.copy(alpha = 0.3f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp, start = 72.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleTask(task) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Toggle Complete",
                                    tint = if (isCompleted) ArtistSlate else ArtistPlum,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f).clickable { onEditTask(task) }) {
                                Text(
                                    text = task.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isCompleted) ArtistSlate else ArtistInk,
                                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (task.category.isNotEmpty()) {
                                    Text(task.category, fontSize = 10.sp, color = ArtistSlate, fontWeight = FontWeight.Medium)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onEditTask(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Task", tint = ArtistSlate, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteTask(task) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            items(24) { hourIndex ->
                val hour = (hourIndex + 5) % 24
                val amPm = if (hour < 12) "AM" else "PM"
                val displayHour12 = if (hour % 12 == 0) 12 else hour % 12
                val displayHourStr = "$displayHour12:00 $amPm"

                val isCurrentHour = remember(hour, selectedDate, todayStr) {
                    val currentCal = Calendar.getInstance()
                    val currentHour24 = currentCal.get(Calendar.HOUR_OF_DAY)
                    selectedDate == todayStr && hour == currentHour24
                }

                // Filter items for this hour
                val hourPrefix1 = "$displayHour12:"
                val hourPrefix2 = if (displayHour12 < 10) "0$displayHour12:" else hourPrefix1

                val hourEvents = selectedEvents.filter { event ->
                    val timeStr = event.timeText.uppercase()
                    timeStr.contains(displayHourStr) || ((timeStr.startsWith(hourPrefix1) || timeStr.startsWith(hourPrefix2)) && timeStr.contains(amPm))
                }
                
                val hourTasks = selectedTasks.filter { task ->
                    val timeStr = task.dueTime.uppercase()
                    timeStr.contains(displayHourStr) || ((timeStr.startsWith(hourPrefix1) || timeStr.startsWith(hourPrefix2)) && timeStr.contains(amPm))
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Time Axis
                    Box(modifier = Modifier.width(60.dp).padding(top = 10.dp), contentAlignment = Alignment.TopEnd) {
                        Text(
                            text = if (displayHour12 < 10) " $displayHourStr" else displayHourStr,
                            fontSize = 11.sp,
                            fontWeight = if (isCurrentHour) FontWeight.Black else FontWeight.Bold,
                            color = if (isCurrentHour) activeBlue else textSecondary
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))

                    // Timeline Content
                    Column(
                        modifier = Modifier.weight(1f)
                            .drawBehind {
                                drawLine(
                                    color = if (isCurrentHour) activeBlue.copy(alpha = 0.5f) else borderCol.copy(alpha = 0.5f),
                                    start = androidx.compose.ui.geometry.Offset(0f, 18.dp.toPx()),
                                    end = androidx.compose.ui.geometry.Offset(size.width, 18.dp.toPx()),
                                    strokeWidth = if (isCurrentHour) 2.dp.toPx() else 1.dp.toPx()
                                )
                            }
                            .padding(bottom = 24.dp)
                    ) {
                        hourEvents.forEach { event ->
                            val eventColor = remember(event.colorHex) {
                                try {
                                    Color(android.graphics.Color.parseColor(event.colorHex))
                                } catch (e: Exception) {
                                    activeBlue
                                }
                            }
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn() + expandIn(),
                                exit = fadeOut() + shrinkOut()
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = eventColor.copy(alpha=0.15f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    border = BorderStroke(1.dp, eventColor.copy(alpha=0.3f))
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (event.isCompleted) Color(0xFF4CAF50) else eventColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(onClick = { onToggleEvent(event) }, modifier = Modifier.size(24.dp)) {
                                            Icon(
                                                imageVector = if (event.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = "Toggle Complete",
                                                tint = if (event.isCompleted) Color(0xFF4CAF50) else eventColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f).clickable { onEditEvent(event) }) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val eventIcon = when (event.iconEmoji) {
                                                    "restaurant" -> Icons.Default.Restaurant
                                                    "directions_bike" -> Icons.Default.DirectionsBike
                                                    "pets" -> Icons.Default.Pets
                                                    "menu_book" -> Icons.Default.MenuBook
                                                    "cake" -> Icons.Default.Cake
                                                    "laptop_mac" -> Icons.Default.LaptopMac
                                                    "palette" -> Icons.Default.Palette
                                                    "local_cafe" -> Icons.Default.LocalCafe
                                                    else -> Icons.Default.Star
                                                }
                                                Icon(eventIcon, contentDescription = "Event", tint = eventColor, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = event.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (event.isCompleted) textSecondary else textPrimary,
                                                    textDecoration = if (event.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None
                                                )
                                            }
                                            if (event.timeText.isNotEmpty() || event.note.isNotEmpty() || event.location.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    if (event.timeText.isNotEmpty()) {
                                                        Text("${event.timeText} (${event.durationMinutes}m)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = eventColor)
                                                    }
                                                    if (event.location.isNotEmpty()) {
                                                        Text("📍 ${event.location}", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = textSecondary)
                                                    }
                                                    if (event.note.isNotEmpty()) {
                                                        Text(event.note, fontSize = 10.sp, color = textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onEditEvent(event) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Event", tint = Color(0xFF7F1D1D), modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(onClick = { onDelete(event) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Event", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }

                        hourTasks.forEach { task ->
                            val isCompleted = task.isCompleted
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn() + expandIn(),
                                exit = fadeOut() + shrinkOut()
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = cardBg),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    border = BorderStroke(1.dp, if (isCompleted) borderCol else activeBlue.copy(alpha=0.3f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onToggleTask(task) }, modifier = Modifier.size(28.dp)) {
                                            Icon(
                                                imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = "Toggle",
                                                tint = if (isCompleted) activeBlue else textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f).clickable { onEditTask(task) }) {
                                            Text(
                                                text = task.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isCompleted) textSecondary else textPrimary,
                                                textDecoration = if (isCompleted) TextDecoration.LineThrough else null
                                            )
                                            if (task.priorityTag.contains("Priority")) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Warning, contentDescription = "Priority", tint = Color(0xFFF59E0B), modifier = Modifier.size(10.dp))
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text("Priority", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onDeleteTask(task) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        
                    }
                }
            }
        } // End LazyColumn
        } // End else
    } // End Column fillMaxSize
} // End CorporateCalendarScreen

@Composable
fun CorporateNotesScreen(
    notes: List<Note>,
    onAddClick: () -> Unit,
    onDelete: (Note) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredNotes = remember(notes, query) {
        notes.filter {
            it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true)
        }
    }

    val bgLight = ArtistBg
    val cardBg = ArtistSurface
    val borderCol = ArtistBorder
    val textPrimary = ArtistInk
    val textSecondary = ArtistSlate
    val activeBlue = ArtistPlum

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Luminous Log",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, color = textPrimary),
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = "A beautiful garden for your thoughts. 🌸",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )
            }

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = activeBlue, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Note", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search your journal...", fontSize = 14.sp, color = textSecondary) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = activeBlue,
                unfocusedBorderColor = borderCol.copy(alpha = 0.6f),
                focusedContainerColor = cardBg,
                unfocusedContainerColor = cardBg.copy(alpha = 0.8f)
            ),
            trailingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = textSecondary, modifier = Modifier.size(20.dp)) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(activeBlue.copy(alpha = 0.05f), bgLight)
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .border(1.dp, borderCol.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color.White, CircleShape)
                            .border(1.dp, borderCol.copy(alpha=0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📓", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "It's so quiet here...",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap 'New Note' to plant your first idea.",
                        fontSize = 12.sp,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredNotes) { note ->
                    var isExpanded by remember { mutableStateOf(false) }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.clickable { isExpanded = !isExpanded },
                        border = BorderStroke(1.dp, borderCol.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(cardBg, activeBlue.copy(alpha = 0.03f))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(activeBlue.copy(alpha = 0.1f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = "✨", fontSize = 16.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = note.title.ifEmpty { "Untitled" },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(borderCol.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = note.tag.ifEmpty { "General" }.lowercase(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textSecondary
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onDelete(note) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFFFEF2F2), CircleShape)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = note.content,
                                fontSize = 14.sp,
                                color = textPrimary.copy(alpha = 0.85f),
                                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 20.sp
                            )
                            if (!isExpanded && note.content.lines().size > 3 || note.content.length > 100) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Read more ↓",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = activeBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CorporateMoneyScreen(
    transactions: List<Transaction>,
    totalBalance: Double,
    onAddClick: () -> Unit,
    onDelete: (Transaction) -> Unit,
    appCurrency: String
) {
    val bgLight = ArtistBg
    val cardBg = ArtistSurface
    val borderCol = ArtistBorder
    val textPrimary = ArtistInk
    val textSecondary = ArtistSlate
    val activeBlue = ArtistPlum

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Financial Ledger",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, color = textPrimary),
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = "Double-entry compliance metrics and custom accounts",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )
            }

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = activeBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Transaction", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = borderCol.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transaction & Tag", modifier = Modifier.weight(1.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                Text("Date", modifier = Modifier.weight(1f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary, textAlign = TextAlign.Center)
                Text("Balance Delta", modifier = Modifier.weight(1f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary, textAlign = TextAlign.Right)
                Spacer(modifier = Modifier.width(36.dp))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = "Empty", tint = textSecondary, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No Transaction Records",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = textPrimary
                    )
                    Text(
                        text = "Your ledger transactions are currently clean.",
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions) { trx ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, borderCol),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.5f)) {
                                Text(
                                    text = trx.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val cleanCat = trx.category.replace(Regex("[^a-zA-Z0-9 ]"), "").trim()
                                Text(
                                    text = cleanCat,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textSecondary
                                )
                            }

                            Text(
                                text = trx.dateStr,
                                modifier = Modifier.weight(1f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )

                            val formattedAmount = DecimalFormat("#,##0.00").format(trx.amount)
                            val displayAmount = if (trx.isIncome) "+$appCurrency $formattedAmount" else "-$appCurrency $formattedAmount"
                            Text(
                                text = displayAmount,
                                modifier = Modifier.weight(1f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = if (trx.isIncome) Color(0xFF16A34A) else Color(0xFFDC2626),
                                textAlign = TextAlign.Right
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            IconButton(onClick = { onDelete(trx) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CorporateAnalyticsScreen(tasks: List<Task>, notes: List<Note>, transactions: List<Transaction>) { 
    AdvancedAnalyticsDashboard(tasks = tasks) 
}
@Composable
fun AddPlannerItemDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, dueDate: String, startTime: String, endTime: String, category: String) -> Unit,
    initialDate: String
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Routine") }
    var dueDate by remember { mutableStateOf(initialDate) }
    var startTime by remember { mutableStateOf("09:00 AM") }
    var endTime by remember { mutableStateOf("10:30 AM") }
    
    val categories = listOf("💼 Work", "📚 Study", "🏠 Personal", "🛒 Shopping", "💰 Finance", "🎯 Goals", "🎨 Creative", "👨👩👧 Family", "🚀 Projects")
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClick = onDismiss,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ArtistBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .padding(horizontal = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Schedule Day Plan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = CocoaDark)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("What's on the schedule?") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                            focusedBorderColor = CoralPrimary,
                            unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start Time") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                                focusedBorderColor = CoralPrimary,
                                unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                            )
                        )
                        
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End Time") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                                focusedBorderColor = CoralPrimary,
                                unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Date (yyyy-MM-dd)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                            focusedBorderColor = CoralPrimary,
                            unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text("Choose Tag 🏷️", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CocoaMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val activeCol = when (cat) {
                                "Work" -> Color(0xFFC9F0FF)
                                "Health" -> Color(0xFFD2FBD4)
                                "Chill" -> Color(0xFFFFE0D2)
                                "Study" -> Color(0xFFECE0FF)
                                else -> Color(0xFFFFD1D8)
                            }
                            val borderCol = if (isSelected) CoralPrimary else Color.Transparent
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeCol)
                                    .border(2.dp, borderCol, RoundedCornerShape(12.dp))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CocoaDark)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = CocoaMedium)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onSave(title, dueDate, startTime, endTime, selectedCategory)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Plan✨")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditPlannerItemDialog(
    task: Task,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var selectedCategory by remember { mutableStateOf(task.category) }
    var dueDate by remember { mutableStateOf(task.dueDate) }
    var startTime by remember { mutableStateOf(task.dueTime) }
    var endTime by remember { mutableStateOf(task.dueTimeEnd) }
    
    val categories = listOf("💼 Work", "📚 Study", "🏠 Personal", "🛒 Shopping", "💰 Finance", "🎯 Goals", "🎨 Creative", "👨👩👧 Family", "🚀 Projects")
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClick = onDismiss,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ArtistBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .padding(horizontal = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Refine Day Plan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = CocoaDark)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("What's on the schedule?") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                            focusedBorderColor = CoralPrimary,
                            unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start Time") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                                focusedBorderColor = CoralPrimary,
                                unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                            )
                        )
                        
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End Time") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                                focusedBorderColor = CoralPrimary,
                                unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Date (yyyy-MM-dd)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CocoaDark,
                                unfocusedTextColor = CocoaDark,
                            focusedBorderColor = CoralPrimary,
                            unfocusedBorderColor = CocoaLight.copy(alpha = 0.5f)
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text("Choose Tag 🏷️", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CocoaMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val activeCol = when (cat) {
                                "Work" -> Color(0xFFC9F0FF)
                                "Health" -> Color(0xFFD2FBD4)
                                "Chill" -> Color(0xFFFFE0D2)
                                "Study" -> Color(0xFFECE0FF)
                                else -> Color(0xFFFFD1D8)
                            }
                            val borderCol = if (isSelected) CoralPrimary else Color.Transparent
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeCol)
                                    .border(2.dp, borderCol, RoundedCornerShape(12.dp))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CocoaDark)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = CocoaMedium)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onSave(task.copy(
                                        title = title,
                                        category = selectedCategory,
                                        dueDate = dueDate,
                                        dueTime = startTime,
                                        dueTimeEnd = endTime
                                    ))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Apply Changes ✨")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayPlannerItemRow(
    task: Task,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val containerCol = when (task.category) {
        "Work" -> Color(0xFFC9F0FF)
        "Health" -> Color(0xFFD2FBD4)
        "Chill" -> Color(0xFFFFE0D2)
        "Study" -> Color(0xFFECE0FF)
        else -> Color(0xFFFFD1D8)
    }
    val leftBarCol = when (task.category) {
        "Work" -> Color(0xFF29B6F6)
        "Health" -> Color(0xFF66BB6A)
        "Chill" -> Color(0xFFFF7043)
        "Study" -> Color(0xFFAB47BC)
        else -> Color(0xFFEC407A)
    }
    
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerCol.copy(alpha = 0.4f),
        border = BorderStroke(1.5.dp, leftBarCol.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .background(leftBarCol, RoundedCornerShape(2.dp))
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle(task) },
                colors = CheckboxDefaults.colors(
                    checkedColor = leftBarCol,
                    uncheckedColor = CocoaMedium
                )
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = "Time", tint = leftBarCol, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${task.dueTime} - ${task.dueTimeEnd}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CocoaDark
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = task.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CocoaDark,
                    textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onMoveUp, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(16.dp), tint = CocoaMedium)
                }
                IconButton(onClick = onMoveDown, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(16.dp), tint = CocoaMedium)
                }
                IconButton(onClick = { onEdit(task) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Plan", modifier = Modifier.size(16.dp), tint = CocoaMedium)
                }
                IconButton(onClick = { onDelete(task) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Plan", modifier = Modifier.size(16.dp), tint = CocoaMedium)
                }
            }
        }
    }
}

@Composable
fun AiAssistantDialog(
    onDismiss: () -> Unit,
    viewModel: AppViewModel
) {
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var voiceLang by remember { mutableStateOf("en-US") }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }

    val context = androidx.compose.ui.platform.LocalContext.current
    val speechRecognizerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val matches = data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                query = matches[0]
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color(0xFF8B5CF6), modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("AI Task Assistant", fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color.Black)
                Text("I can automatically add tasks or events for you.", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("e.g. Set an event for tomorrow 9am for shop") },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedLabelColor = Color.Black,
                        unfocusedLabelColor = Color.Gray,
                        cursorColor = Color.Black,
                        focusedBorderColor = Color(0xFF8B5CF6),
                        unfocusedBorderColor = Color.LightGray
                    ),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { voiceLang = if (voiceLang == "en-US") "ml-IN" else "en-US" },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.width(40.dp)
                            ) {
                                Text(if (voiceLang == "en-US") "EN" else "ML", fontSize = 12.sp, color = Color(0xFF8B5CF6), fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = {
                                val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, voiceLang)
                                }
                                try {
                                    speechRecognizerLauncher.launch(intent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }) {
                                Icon(Icons.Default.Mic, contentDescription = "Voice Input", tint = Color(0xFF8B5CF6))
                            }
                        }
                    }
                )

                if (resultMessage != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(resultMessage!!, color = if (resultMessage!!.startsWith("Added")) Color(0xFF10B981) else Color.Red, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                    ) { Text("Close") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (query.isNotBlank()) {
                                isLoading = true
                                resultMessage = null
                                val currentDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                                val currentTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                                val prompt = "You are an AI assistant for a productivity app. Today is $currentDate and current time is $currentTime. Convert the following natural language request into a JSON array of actions. Actions can be 'add_task' or 'add_event'. Schema for each object in array: { 'type': 'task'|'event', 'title': 'String', 'date': 'yyyy-MM-dd' (if known, else omit), 'time': 'HH:mm' (if known, else omit) }. IMPORTANT: If user asks to 'set as event', 'set in calendar', or mentions 'calendar' or 'event', map it to an 'event'. Otherwise it is a 'task'. User request: \"$query\". Output ONLY raw JSON."
                                viewModel.queryGeminiAI(prompt, "") { res ->
                                    isLoading = false
                                    try {
                                        val jsonStr = res.replace("```json", "").replace("```", "").trim()
                                        val jsonArray = org.json.JSONArray(jsonStr)
                                        for (i in 0 until jsonArray.length()) {
                                            val item = jsonArray.getJSONObject(i)
                                            val type = item.optString("type")
                                            val title = item.optString("title")
                                            val date = item.optString("date", "")
                                            val time = item.optString("time", "")
                                            if (type == "task") {
                                                viewModel.addTask(title = title, category = "Work", priorityTag = "High", dueDate = date, dueTime = time, hasReminder = true)
                                            } else if (type == "event") {
                                                viewModel.addEvent(title = title, dateStr = date, timeText = time, duration = 60, location = "", iconEmoji = "📅", colorHex = "#FF5722", note = "")
                                            }
                                        }
                                        resultMessage = "Added successfully! ✨"
                                        query = ""
                                    } catch (e: Exception) {
                                        resultMessage = "Couldn't understand request. Try again."
                                    }
                                }
                            }
                        },
                        enabled = !isLoading && query.isNotBlank(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF8B5CF6),
                            contentColor = Color.White,
                            disabledContainerColor = Color.LightGray,
                            disabledContentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Process ✨")
                        }
                    }
                }
            }
        }
    }
}
