package com.example.ui

import com.example.BuildConfig
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppViewModel(private val repository: AppRepository, private val context: android.content.Context) : ViewModel() {

    val isUpdatingFromWeb = MutableStateFlow(false)

    // Tab Selection State
    val currentTab = MutableStateFlow("Tasks") // Custom tags: "Tasks", "Calendar", "Notes", "Money"

    // Dialog trigger state flows for widget direct actions
    val triggerLedgerIncomeDialog = MutableStateFlow(false)
    val triggerLedgerExpenseDialog = MutableStateFlow(false)
    val triggerAddTaskDialog = MutableStateFlow(false)
    val triggerAddHabitDialog = MutableStateFlow(false)
    val triggerAddNoteDialog = MutableStateFlow(false)
    val triggerAddEventDialog = MutableStateFlow(false)
    val taskToEdit = MutableStateFlow<com.example.data.Task?>(null)
    val eventToEdit = MutableStateFlow<com.example.data.Event?>(null)

    // Today Date Representation
    val todayDateStr: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    // Selected Calendar Date State
    val selectedCalendarDate = MutableStateFlow(todayDateStr)

    // Room Streams
    val tasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<Event>> = repository.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<Note>> = repository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedItems: StateFlow<List<DeletedItem>> = repository.allDeletedItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Financial Metrics (Reactive)
    val totalBalance: StateFlow<Double> = transactions
        .map { list -> list.sumOf { if (it.isIncome) it.amount else -it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalIncome: StateFlow<Double> = transactions
        .map { list -> list.filter { it.isIncome }.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpense: StateFlow<Double> = transactions
        .map { list -> list.filter { !it.isIncome }.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val prefs = context.getSharedPreferences("alofz_preferences", android.content.Context.MODE_PRIVATE)

    // Google Account Connection & Sync states for prevention of data loss
    val googleAccountEmail = MutableStateFlow<String?>(prefs.getString("google_account_email", null))
    val lastSyncTime = MutableStateFlow<String?>(null)
    val isSyncing = MutableStateFlow(false)
    val cloudSyncCode = MutableStateFlow(prefs.getString("cloud_sync_code", "") ?: "")
    
    // Status tracking for real-time error displaying / diagnostics
    val syncErrorMessage = MutableStateFlow<String?>(null)
    val syncSuccessAlert = MutableStateFlow<String?>(null)

    // Firebase Realtime Database configurations
    val firebaseDatabaseUrl = MutableStateFlow(prefs.getString("firebase_database_url", "") ?: "")
    val firebaseSyncPath = MutableStateFlow(prefs.getString("firebase_sync_path", "") ?: "")
    val firebaseAuthSecret = MutableStateFlow(prefs.getString("firebase_auth_secret", "") ?: "")

    // Dynamic Customizable States (Managing Features & Preferences)
    val userName = MutableStateFlow(prefs.getString("user_name", "Alex") ?: "Alex")
    val avatarText = MutableStateFlow(prefs.getString("avatar_text", "🐙") ?: "🐙")
    val profileImageUri = MutableStateFlow(prefs.getString("profile_image_uri", "") ?: "")
    val isPriorityTagVisible = MutableStateFlow(prefs.getBoolean("is_priority_tag_visible", true))
    val isCategoryPillVisible = MutableStateFlow(prefs.getBoolean("is_category_pill_visible", true))
    val isCloudBackupVisible = MutableStateFlow(prefs.getBoolean("is_cloud_backup_visible", true))
    val isHabitStreakVisible = MutableStateFlow(prefs.getBoolean("is_habit_streak_visible", true))
    val isTasksTabVisible = MutableStateFlow(prefs.getBoolean("show_tasks_tab", true))
    val isCalendarTabVisible = MutableStateFlow(prefs.getBoolean("show_calendar_tab", true))
    val isHabitsTabVisible = MutableStateFlow(prefs.getBoolean("show_habits_tab", true))
    val isNotesTabVisible = MutableStateFlow(prefs.getBoolean("show_notes_tab", true))
    val isMoneyTabVisible = MutableStateFlow(prefs.getBoolean("show_money_tab", true))
    val isInsightsTabVisible = MutableStateFlow(prefs.getBoolean("show_insights_tab", true))
    val isPlannerTabVisible = MutableStateFlow(prefs.getBoolean("show_planner_tab", true))

    fun updateTabVisibility(tasks: Boolean, calendar: Boolean, habits: Boolean, notes: Boolean, money: Boolean, insights: Boolean, planner: Boolean = true) {
        prefs.edit().apply {
            putBoolean("show_tasks_tab", tasks)
            putBoolean("show_calendar_tab", calendar)
            putBoolean("show_habits_tab", habits)
            putBoolean("show_notes_tab", notes)
            putBoolean("show_money_tab", money)
            putBoolean("show_insights_tab", insights)
            putBoolean("show_planner_tab", planner)
            apply()
        }
        isTasksTabVisible.value = tasks
        isCalendarTabVisible.value = calendar
        isHabitsTabVisible.value = habits
        isNotesTabVisible.value = notes
        isMoneyTabVisible.value = money
        isInsightsTabVisible.value = insights
        isPlannerTabVisible.value = planner
    }

    val appCurrency = MutableStateFlow(prefs.getString("app_currency", "₹") ?: "₹")
    val appThemeMode = MutableStateFlow(prefs.getString("app_theme_mode", "Warm Plum") ?: "Warm Plum")
    val appDesignStyle = MutableStateFlow(prefs.getString("app_design_style", "Cozy Custom") ?: "Cozy Custom")

    val taskSound = MutableStateFlow(prefs.getString("task_sound", "Cozy Chime") ?: "Cozy Chime")
    val habitSound = MutableStateFlow(prefs.getString("habit_sound", "Zen Bowl") ?: "Zen Bowl")
    val eventSound = MutableStateFlow(prefs.getString("event_sound", "Soft Bell") ?: "Soft Bell")
    val notificationVolume = MutableStateFlow(prefs.getFloat("notification_volume", 1.0f))

    fun updateSounds(task: String, habit: String, event: String, volume: Float) {
        prefs.edit().apply {
            putString("task_sound", task)
            putString("habit_sound", habit)
            putString("event_sound", event)
            putFloat("notification_volume", volume)
            apply()
        }
        taskSound.value = task
        habitSound.value = habit
        eventSound.value = event
        notificationVolume.value = volume
    }

    private val client = OkHttpClient()
    private var localLastUpdated: Long
        get() = prefs.getLong("local_last_updated_time", 0L)
        set(value) {
            prefs.edit().putLong("local_last_updated_time", value).apply()
        }

    private var lastUploadedJson: String
        get() = prefs.getString("last_uploaded_json_cache", "") ?: ""
        set(value) {
            prefs.edit().putString("last_uploaded_json_cache", value).apply()
        }

    fun updateCloudSyncCode(newCode: String) {
        prefs.edit().putString("cloud_sync_code", newCode.trim()).apply()
        cloudSyncCode.value = newCode.trim()
    }

    fun updateFirebaseConfig(url: String, path: String, secret: String) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanPath = path.trim().replace("/", "")
        val cleanSecret = secret.trim()
        
        prefs.edit().apply {
            putString("firebase_database_url", cleanUrl)
            putString("firebase_sync_path", cleanPath)
            putString("firebase_auth_secret", cleanSecret)
            apply()
        }
        firebaseDatabaseUrl.value = cleanUrl
        firebaseSyncPath.value = cleanPath
        firebaseAuthSecret.value = cleanSecret
        
        forceSyncNow()
    }

    private fun getFirebaseRestUrl(): String {
        val url = firebaseDatabaseUrl.value.trim().trimEnd('/')
        var path = firebaseSyncPath.value.trim().replace("/", "")
        if (path.isEmpty()) return ""
        val secret = firebaseAuthSecret.value.trim()
        return if (secret.isNotEmpty()) {
            "$url/$path.json?auth=$secret"
        } else {
            "$url/$path.json"
        }
    }

    init {
        viewModelScope.launch {
            try {
                val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                val currentTasks = repository.getAllTasksDirect()
                currentTasks.forEach { task ->
                    if (!task.isCompleted && task.hasReminder) {
                        scheduleTaskReminder(task)
                    }
                    if (task.isHabit && task.isCompleted && !task.dueDate.isNullOrBlank() && task.dueDate < todayStr) {
                        repository.updateTask(task.copy(isCompleted = false, dueDate = todayStr))
                    }
                }
                // Retention policy cleanup: Prune soft-deleted items older than 365 days (1 year)
                val oneYearThreshold = System.currentTimeMillis() - (1000L * 60 * 60 * 24 * 365)
                repository.pruneDeletedItemsOlderThan(oneYearThreshold)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 1. Background Polling Loop (Periodically check and sync DOWN from Firebase)
        viewModelScope.launch(Dispatchers.IO) {
            delay(4000) // Let database load first
            while (isActive) {
                try {
                    val urlStr = getFirebaseRestUrl()
                    if (urlStr.contains("firebaseio.com") || urlStr.contains("firebasedatabase.app")) {
                        val request = Request.Builder().url(urlStr).build()
                        client.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                val bodyText = response.body?.string()
                                if (!bodyText.isNullOrBlank() && bodyText != "null" && bodyText != lastUploadedJson && bodyText != "{}") {
                                    val root = org.json.JSONObject(bodyText)
                                    val cloudLastUpdated = root.optLong("lastUpdated", 0)
                                    if (cloudLastUpdated > localLastUpdated) {
                                        withContext(Dispatchers.Main) {
                                            updateFromWebPayload(bodyText)
                                            localLastUpdated = cloudLastUpdated
                                            lastUploadedJson = bodyText
                                            val now = java.text.SimpleDateFormat("hh:mm:ss a, d MMM", java.util.Locale.getDefault()).format(java.util.Date())
                                            lastSyncTime.value = now
                                            syncErrorMessage.value = null // Clear error since we grabbed newer cloud data
                                        }
                                    }
                                } else {
                                    withContext(Dispatchers.Main) {
                                        syncErrorMessage.value = null // Cleared on successful empty check
                                    }
                                }
                            } else {
                                val errBody = response.body?.string() ?: ""
                                withContext(Dispatchers.Main) {
                                    if (errBody.contains("Permission denied") || response.code == 401 || response.code == 403) {
                                        syncErrorMessage.value = "Permission Denied: Set '.read' and '.write' to true in Firebase Database Rules!"
                                    } else {
                                        syncErrorMessage.value = "Firebase Read Error (HTTP ${response.code}): ${response.message}"
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        syncErrorMessage.value = "Connection Error: ${e.localizedMessage ?: e.toString()}"
                    }
                }
                delay(6000) // Poll Firebase every 6 seconds for high responsiveness
            }
        }

        // 2. Background Uploading Loop (Upload local state to Firebase if newer)
        viewModelScope.launch(Dispatchers.IO) {
            delay(6000)
            while (isActive) {
                try {
                    val urlStr = getFirebaseRestUrl()
                    if (urlStr.contains("firebaseio.com") || urlStr.contains("firebasedatabase.app")) {
                        val currentJson = getSerializedDataJson()
                        if (currentJson != "{}" && currentJson.isNotBlank()) {
                            val root = org.json.JSONObject(currentJson)
                            if (root.length() > 0) {
                                val tempRoot = org.json.JSONObject(currentJson)
                                tempRoot.remove("lastUpdated")
                                val compareJson = tempRoot.toString()

                                val lastUploadedWithoutTime = if (lastUploadedJson.isNotEmpty() && lastUploadedJson != "{}" && lastUploadedJson != "null") {
                                    val latObj = org.json.JSONObject(lastUploadedJson)
                                    latObj.remove("lastUpdated")
                                    latObj.toString()
                                } else ""

                                if (compareJson != lastUploadedWithoutTime) {
                                    localLastUpdated = System.currentTimeMillis()
                                    root.put("lastUpdated", localLastUpdated)
                                    val uploadPayload = root.toString()

                                    val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                                    val requestBody = uploadPayload.toRequestBody(mediaType)
                                    val request = Request.Builder()
                                        .url(urlStr)
                                        .put(requestBody)
                                        .build()

                                    client.newCall(request).execute().use { response ->
                                        if (response.isSuccessful) {
                                            lastUploadedJson = uploadPayload
                                            withContext(Dispatchers.Main) {
                                                val now = java.text.SimpleDateFormat("hh:mm:ss a, d MMM", java.util.Locale.getDefault()).format(java.util.Date())
                                                lastSyncTime.value = now
                                                syncErrorMessage.value = null
                                            }
                                        } else {
                                            val errBody = response.body?.string() ?: ""
                                            withContext(Dispatchers.Main) {
                                                if (errBody.contains("Permission denied") || response.code == 401 || response.code == 403) {
                                                    syncErrorMessage.value = "Permission Denied: Set '.read' and '.write' to true in Firebase Database Rules!"
                                                } else {
                                                    syncErrorMessage.value = "Firebase Write Error (HTTP ${response.code}): ${response.message}"
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        syncErrorMessage.value = "Upload Connection Error: ${e.localizedMessage ?: e.toString()}"
                    }
                }
                delay(3000) // Check local changes every 3 seconds
            }
        }
    }

    fun forceSyncNow() {
        viewModelScope.launch(Dispatchers.IO) {
            isSyncing.value = true
            syncErrorMessage.value = null
            syncSuccessAlert.value = null
            try {
                val urlStr = getFirebaseRestUrl()
                if (urlStr.contains("firebaseio.com") || urlStr.contains("firebasedatabase.app")) {
                    val request = Request.Builder().url(urlStr).build()
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val bodyText = response.body?.string()
                            if (!bodyText.isNullOrBlank() && bodyText != "null" && bodyText != "{}") {
                                val root = org.json.JSONObject(bodyText)
                                val cloudLastUpdated = root.optLong("lastUpdated", 0)
                                if (cloudLastUpdated > localLastUpdated) {
                                    withContext(Dispatchers.Main) {
                                        updateFromWebPayload(bodyText)
                                        localLastUpdated = cloudLastUpdated
                                        lastUploadedJson = bodyText
                                        syncSuccessAlert.value = "Success! Pulled newer data from cloud database! ✅"
                                    }
                                } else if (localLastUpdated > cloudLastUpdated) {
                                    val currentJson = getSerializedDataJson()
                                    if (currentJson != "{}" && currentJson.isNotBlank()) {
                                        val currentRoot = org.json.JSONObject(currentJson)
                                        currentRoot.put("lastUpdated", localLastUpdated)
                                        val uploadPayload = currentRoot.toString()
                                        val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                                        val requestBody = uploadPayload.toRequestBody(mediaType)
                                        val putRequest = Request.Builder()
                                            .url(urlStr)
                                            .put(requestBody)
                                            .build()
                                        client.newCall(putRequest).execute().use { putRes ->
                                            if (putRes.isSuccessful) {
                                                lastUploadedJson = uploadPayload
                                                withContext(Dispatchers.Main) {
                                                    syncSuccessAlert.value = "Success! Local data uploaded to the cloud database! ✅"
                                                }
                                            } else {
                                                val errBody = putRes.body?.string() ?: ""
                                                withContext(Dispatchers.Main) {
                                                    if (errBody.contains("Permission denied") || putRes.code == 401 || putRes.code == 403) {
                                                        syncErrorMessage.value = "Permission Denied: Unable to upload. Set '.read' and '.write' to true in rules!"
                                                    } else {
                                                        syncErrorMessage.value = "Upload error (HTTP ${putRes.code})"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    withContext(Dispatchers.Main) {
                                        syncSuccessAlert.value = "Database is synchronized! Everything is fully matching. ✅"
                                    }
                                }
                            } else {
                                val currentJson = getSerializedDataJson()
                                if (currentJson != "{}" && currentJson.isNotBlank()) {
                                    val currentRoot = org.json.JSONObject(currentJson)
                                    currentRoot.put("lastUpdated", localLastUpdated)
                                    val uploadPayload = currentRoot.toString()
                                    val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                                    val requestBody = uploadPayload.toRequestBody(mediaType)
                                    val putRequest = Request.Builder()
                                        .url(urlStr)
                                        .put(requestBody)
                                        .build()
                                    client.newCall(putRequest).execute().use { putRes ->
                                        if (putRes.isSuccessful) {
                                            lastUploadedJson = uploadPayload
                                            withContext(Dispatchers.Main) {
                                                syncSuccessAlert.value = "First Backup Completed! Uploaded all tasks & logs successfully. ✅"
                                            }
                                        } else {
                                            val errBody = putRes.body?.string() ?: ""
                                            withContext(Dispatchers.Main) {
                                                if (errBody.contains("Permission denied") || putRes.code == 401 || putRes.code == 403) {
                                                    syncErrorMessage.value = "Permission Denied: Check Firebase Rules set to true!"
                                                } else {
                                                    syncErrorMessage.value = "Write Error: HTTP ${putRes.code}"
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val errBody = response.body?.string() ?: ""
                            withContext(Dispatchers.Main) {
                                if (errBody.contains("Permission denied") || response.code == 401 || response.code == 403) {
                                    syncErrorMessage.value = "Permission Denied: Check reading rules are open."
                                } else {
                                    syncErrorMessage.value = "Sync Connection Error: HTTP ${response.code} ${response.message}"
                                }
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        val formatter = SimpleDateFormat("hh:mm:ss a, d MMM", Locale.getDefault())
                        lastSyncTime.value = formatter.format(java.util.Date())
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        syncErrorMessage.value = "Invalid Database URL. Ensure it matches 'https://your-id.firebaseio.com/'"
                    }
                }
            } catch (e: java.lang.SecurityException) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    syncErrorMessage.value = "Security Error: Missing internet permission in app! Please verify app permissions."
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    syncErrorMessage.value = "Sync Exception: ${e.localizedMessage ?: e.toString()}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isSyncing.value = false
                }
            }
        }
    }

    fun updateCustomizations(
        name: String,
        avatar: String,
        profileImageUriStr: String,
        priority: Boolean,
        category: Boolean,
        cloud: Boolean,
        habitStreak: Boolean,
        currency: String,
        theme: String,
        designStyle: String
    ) {
        userName.value = name
        avatarText.value = avatar
        profileImageUri.value = profileImageUriStr
        isPriorityTagVisible.value = priority
        isCategoryPillVisible.value = category
        isCloudBackupVisible.value = cloud
        isHabitStreakVisible.value = habitStreak
        appCurrency.value = currency
        appThemeMode.value = theme
        appDesignStyle.value = designStyle

        prefs.edit().apply {
            putString("user_name", name)
            putString("avatar_text", avatar)
            putString("profile_image_uri", profileImageUriStr)
            putBoolean("is_priority_tag_visible", priority)
            putBoolean("is_category_pill_visible", category)
            putBoolean("is_cloud_backup_visible", cloud)
            putBoolean("is_habit_streak_visible", habitStreak)
            putString("app_currency", currency)
            putString("app_theme_mode", theme)
            putString("app_design_style", designStyle)
            apply()
        }
    }

    fun connectGoogleAccount(email: String) {
        googleAccountEmail.value = email
        val sanitized = email.replace(".", "_").replace("@", "_")
        firebaseSyncPath.value = sanitized
        prefs.edit().apply {
            putString("google_account_email", email)
            putString("firebase_sync_path", sanitized)
            apply()
        }
        forceSyncNow()
    }

    fun disconnectGoogleAccount() {
        googleAccountEmail.value = null
        lastSyncTime.value = null
        prefs.edit().remove("google_account_email").apply()
    }

    fun triggerCloudBackup() {
        forceSyncNow()
    }

    private fun triggerLiveSync() {
        localLastUpdated = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            val urlStr = getFirebaseRestUrl()
            if (urlStr.contains("firebaseio.com") || urlStr.contains("firebasedatabase.app")) {
                try {
                    val currentJson = getSerializedDataJson()
                    if (currentJson != "{}" && currentJson.isNotBlank()) {
                        val root = org.json.JSONObject(currentJson)
                        root.put("lastUpdated", localLastUpdated)
                        val uploadPayload = root.toString()

                        val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                        val requestBody = uploadPayload.toRequestBody(mediaType)
                        val request = Request.Builder()
                            .url(urlStr)
                            .put(requestBody)
                            .build()

                        client.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                lastUploadedJson = uploadPayload
                                withContext(Dispatchers.Main) {
                                    val now = java.text.SimpleDateFormat("hh:mm:ss a, d MMM", java.util.Locale.getDefault()).format(java.util.Date())
                                    lastSyncTime.value = now
                                    syncErrorMessage.value = null
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // TASK ACTIONS
    fun addTask(
        title: String,
        category: String,
        priorityTag: String = "",
        isHabit: Boolean = false,
        dueDate: String = "",
        dueTime: String = "",
        hasReminder: Boolean = true,
        repeatInterval: String = "None",
        imageUri: String? = null,
        detailNote: String = ""
    ) {
        viewModelScope.launch {
            var finalUri = imageUri
            if (!imageUri.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    finalUri = uploadImageToFirebase(imageUri)
                }
            }
            val generatedId = repository.insertTask(Task(
                title = title, 
                isCompleted = false, 
                category = category, 
                priorityTag = priorityTag,
                isHabit = isHabit,
                dueDate = dueDate,
                dueTime = dueTime,
                hasReminder = hasReminder,
                repeatInterval = repeatInterval,
                imageUri = finalUri,
                detailNote = detailNote
            ))
            
            if (!isHabit && dueDate.isNotBlank()) {
                repository.insertEvent(Event(
                    title = title,
                    eventDate = dueDate,
                    timeText = dueTime.ifBlank { "All Day" },
                    iconEmoji = "star",
                    colorHex = "#FFB7E2FC",
                    note = detailNote
                ))
                com.example.CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
            }
            
            val savedTask = Task(
                id = generatedId.toInt(),
                title = title, 
                isCompleted = false, 
                category = category, 
                priorityTag = priorityTag,
                isHabit = isHabit,
                dueDate = dueDate,
                dueTime = dueTime,
                hasReminder = hasReminder,
                repeatInterval = repeatInterval,
                imageUri = finalUri,
                detailNote = detailNote
            )
            scheduleTaskReminder(savedTask)
            triggerLiveSync()
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    fun addPlannerItem(
        title: String,
        dueDate: String,
        startTime: String,
        endTime: String,
        colorTag: String = "Routine"
    ) {
        viewModelScope.launch {
            val generatedId = repository.insertTask(Task(
                title = title,
                category = colorTag,
                dueDate = dueDate,
                dueTime = startTime,
                dueTimeEnd = endTime,
                isPlannerItem = true,
                hasReminder = true
            ))
            val savedTask = Task(
                id = generatedId.toInt(),
                title = title,
                category = colorTag,
                dueDate = dueDate,
                dueTime = startTime,
                dueTimeEnd = endTime,
                isPlannerItem = true,
                hasReminder = true
            )
            scheduleTaskReminder(savedTask)
            triggerLiveSync()
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    fun editTask(task: Task) {
        viewModelScope.launch {
            var finalUri = task.imageUri
            if (!task.imageUri.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    finalUri = uploadImageToFirebase(task.imageUri)
                }
            }
            val updatedTask = task.copy(imageUri = finalUri)
            repository.updateTask(updatedTask)
            scheduleTaskReminder(updatedTask)
            triggerLiveSync()
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            val newCompleted = !task.isCompleted
            val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val updatedStreak = if (task.isHabit) {
                if (newCompleted) task.habitStreak + 1 else maxOf(0, task.habitStreak - 1)
            } else {
                task.habitStreak
            }
            val updatedTask = task.copy(
                isCompleted = newCompleted,
                habitStreak = updatedStreak,
                dueDate = if (task.isHabit && newCompleted) todayStr else task.dueDate
            )
            repository.updateTask(updatedTask)
            if (newCompleted) {
                cancelTaskReminder(task.id)
                if (task.isHabit) {
                    val cozyTones = listOf(
                        "Wonderful job of consistency, dear! Tracked with grace! 🌿",
                        "Streak growing, heart glowing! Proud of your habit commitment! 🌸",
                        "Every single day is a step closer to cozy mindfulness! Beautiful! ✨",
                        "Sipping success, one habit at a time! Keep up the brilliant energy! 🏡",
                        "You did that! Deep breath in, feeling incredibly proud of you! ✨"
                    )
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(context, cozyTones.random(), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                scheduleTaskReminder(updatedTask)
            }
            triggerLiveSync()
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            try {
                val json = org.json.JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("isCompleted", task.isCompleted)
                    put("category", task.category)
                    put("priorityTag", task.priorityTag)
                    put("createdAt", task.createdAt)
                    put("isHabit", task.isHabit)
                    put("habitStreak", task.habitStreak)
                    put("dueDate", task.dueDate)
                    put("dueTime", task.dueTime)
                    put("dueTimeEnd", task.dueTimeEnd)
                    put("isPlannerItem", task.isPlannerItem)
                    put("hasReminder", task.hasReminder)
                    put("repeatInterval", task.repeatInterval)
                    put("imageUri", task.imageUri ?: "")
                    put("detailNote", task.detailNote)
                    put("position", task.position)
                }
                repository.insertDeletedItem(DeletedItem(
                    itemType = "Task",
                    title = task.title,
                    originalDataJson = json.toString()
                ))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            repository.deleteTask(task)
            cancelTaskReminder(task.id)
            triggerLiveSync()
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    // EVENT ACTIONS
    fun addEvent(title: String, dateStr: String, timeText: String, duration: Int, location: String, iconEmoji: String, colorHex: String, note: String) {
        viewModelScope.launch {
            val generatedId = repository.insertEvent(Event(
                title = title,
                eventDate = dateStr,
                timeText = timeText,
                durationMinutes = duration,
                location = location,
                iconEmoji = iconEmoji,
                colorHex = colorHex,
                note = note
            ))
            
            val savedEvent = Event(
                id = generatedId.toInt(),
                title = title,
                eventDate = dateStr,
                timeText = timeText,
                durationMinutes = duration,
                location = location,
                iconEmoji = iconEmoji,
                colorHex = colorHex,
                note = note
            )
            scheduleEventReminder(savedEvent)
            
            triggerLiveSync()
            com.example.CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    fun updateEvent(event: Event) {
        viewModelScope.launch {
            repository.updateEvent(event)
            scheduleEventReminder(event)
            triggerLiveSync()
            com.example.CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
        }
    }
    
    fun toggleEvent(event: Event) {
        viewModelScope.launch {
            val updatedEvent = event.copy(isCompleted = !event.isCompleted)
            repository.updateEvent(updatedEvent)
            triggerLiveSync()
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            try {
                val json = org.json.JSONObject().apply {
                    put("id", event.id)
                    put("title", event.title)
                    put("eventDate", event.eventDate)
                    put("timeText", event.timeText)
                    put("durationMinutes", event.durationMinutes)
                    put("location", event.location)
                    put("iconEmoji", event.iconEmoji)
                    put("colorHex", event.colorHex)
                    put("note", event.note)
                }
                repository.insertDeletedItem(DeletedItem(
                    itemType = "Event",
                    title = event.title,
                    originalDataJson = json.toString()
                ))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            repository.deleteEvent(event)
            cancelEventReminder(event.id)
            tasks.value.filter {
                it.title == event.title && it.dueDate == event.eventDate && it.dueTime == event.timeText && it.category == "Event"
            }.forEach { task ->
                repository.deleteTask(task)
            }
            triggerLiveSync()
            com.example.CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
            com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
        }
    }

    // NOTE ACTIONS
    fun addNote(
        title: String,
        content: String,
        colorHex: String,
        tag: String,
        imageUris: String = "",
        isFormatted: Boolean = false,
        isPinned: Boolean = false,
        isLocked: Boolean = false,
        folder: String = "All Notes",
        audioPath: String = ""
    ) {
        viewModelScope.launch {
            var finalImageUris = imageUris
            if (imageUris.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    finalImageUris = uploadImageToFirebase(imageUris)
                }
            }
            var finalAudioPath = audioPath
            if (audioPath.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    finalAudioPath = uploadAudioToFirebase(audioPath)
                }
            }
            repository.insertNote(Note(
                title = title,
                content = content,
                colorHex = colorHex,
                tag = tag,
                imageUris = finalImageUris,
                isFormatted = isFormatted,
                isPinned = isPinned,
                isLocked = isLocked,
                folder = folder,
                audioPath = finalAudioPath
            ))
            triggerLiveSync()
            com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
        }
    }

    fun editNote(note: Note) {
        viewModelScope.launch {
            var finalImageUris = note.imageUris
            if (note.imageUris.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    finalImageUris = uploadImageToFirebase(note.imageUris)
                }
            }
            var finalAudioPath = note.audioPath
            if (note.audioPath.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    finalAudioPath = uploadAudioToFirebase(note.audioPath)
                }
            }
            repository.updateNote(note.copy(imageUris = finalImageUris, audioPath = finalAudioPath))
            triggerLiveSync()
            com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            try {
                val json = org.json.JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("colorHex", note.colorHex)
                    put("tag", note.tag)
                    put("timestamp", note.timestamp)
                    put("imageUris", note.imageUris)
                    put("isFormatted", note.isFormatted)
                    put("position", note.position)
                    put("isPinned", note.isPinned)
                    put("isLocked", note.isLocked)
                    put("folder", note.folder)
                    put("audioPath", note.audioPath)
                    put("isCode", note.isCode)
                }
                repository.insertDeletedItem(DeletedItem(
                    itemType = "Note",
                    title = note.title,
                    originalDataJson = json.toString()
                ))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            repository.deleteNote(note)
            triggerLiveSync()
            com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
        }
    }

    // TRANSACTION ACTIONS
    fun addTransaction(title: String, amount: Double, isIncome: Boolean, category: String, dateStr: String) {
        viewModelScope.launch {
            repository.insertTransaction(Transaction(
                title = title,
                amount = amount,
                isIncome = isIncome,
                category = category,
                dateStr = dateStr
            ))
            triggerLiveSync()
            com.example.CozyAlofzCoinsWidgetProvider.triggerUpdate(context)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                val json = org.json.JSONObject().apply {
                    put("id", transaction.id)
                    put("title", transaction.title)
                    put("amount", transaction.amount)
                    put("isIncome", transaction.isIncome)
                    put("category", transaction.category)
                    put("dateStr", transaction.dateStr)
                    put("timestamp", transaction.timestamp)
                }
                repository.insertDeletedItem(DeletedItem(
                    itemType = "Transaction",
                    title = transaction.title,
                    originalDataJson = json.toString()
                ))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            repository.deleteTransaction(transaction)
            triggerLiveSync()
            com.example.CozyAlofzCoinsWidgetProvider.triggerUpdate(context)
        }
    }

    fun restoreDeletedItem(deletedItem: DeletedItem) {
        viewModelScope.launch {
            try {
                val json = org.json.JSONObject(deletedItem.originalDataJson)
                when (deletedItem.itemType) {
                    "Task" -> {
                        repository.insertTask(Task(
                            title = json.optString("title", ""),
                            isCompleted = json.optBoolean("isCompleted", false),
                            category = json.optString("category", "Routine"),
                            priorityTag = json.optString("priorityTag", ""),
                            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                            isHabit = json.optBoolean("isHabit", false),
                            habitStreak = json.optInt("habitStreak", 0),
                            dueDate = json.optString("dueDate", ""),
                            dueTime = json.optString("dueTime", ""),
                            dueTimeEnd = json.optString("dueTimeEnd", ""),
                            isPlannerItem = json.optBoolean("isPlannerItem", false),
                            hasReminder = json.optBoolean("hasReminder", true),
                            repeatInterval = json.optString("repeatInterval", "None"),
                            imageUri = json.optString("imageUri", "").ifEmpty { null },
                            detailNote = json.optString("detailNote", ""),
                            position = json.optInt("position", 0)
                        ))
                        com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
                        com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
                    }
                    "Note" -> {
                        repository.insertNote(Note(
                            title = json.optString("title", ""),
                            content = json.optString("content", ""),
                            colorHex = json.optString("colorHex", "#FFFFD1"),
                            tag = json.optString("tag", "Thoughts"),
                            timestamp = json.optLong("timestamp", System.currentTimeMillis()),
                            imageUris = json.optString("imageUris", ""),
                            isFormatted = json.optBoolean("isFormatted", false),
                            position = json.optInt("position", 0),
                            isPinned = json.optBoolean("isPinned", false),
                            isLocked = json.optBoolean("isLocked", false),
                            folder = json.optString("folder", "All Notes"),
                            audioPath = json.optString("audioPath", ""),
                            isCode = json.optBoolean("isCode", false)
                        ))
                        com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
                    }
                    "Transaction" -> {
                        repository.insertTransaction(Transaction(
                            title = json.optString("title", ""),
                            amount = json.optDouble("amount", 0.0),
                            isIncome = json.optBoolean("isIncome", false),
                            category = json.optString("category", "Food 🍔"),
                            dateStr = json.optString("dateStr", ""),
                            timestamp = json.optLong("timestamp", System.currentTimeMillis())
                        ))
                        com.example.CozyAlofzCoinsWidgetProvider.triggerUpdate(context)
                    }
                    "Event" -> {
                        repository.insertEvent(Event(
                            title = json.optString("title", ""),
                            eventDate = json.optString("eventDate", ""),
                            timeText = json.optString("timeText", "12:00 PM"),
                            iconEmoji = json.optString("iconEmoji", "star"),
                            colorHex = json.optString("colorHex", "#FFB3BA"),
                            note = json.optString("note", "")
                        ))
                        com.example.CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
                    }
                }
                repository.deleteDeletedItem(deletedItem)
                triggerLiveSync()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun permanentlyDeleteDeletedItem(deletedItem: DeletedItem) {
        viewModelScope.launch {
            repository.deleteDeletedItem(deletedItem)
        }
    }

    // POSITION REARRANGE ACTIONS
    fun moveTaskUp(taskId: Int) {
        viewModelScope.launch {
            val list = tasks.value
            val index = list.indexOfFirst { it.id == taskId }
            if (index > 0) {
                val newList = list.toMutableList()
                val temp = newList[index]
                newList[index] = newList[index - 1]
                newList[index - 1] = temp

                newList.forEachIndexed { idx, item ->
                    repository.updateTask(item.copy(position = idx))
                }
                triggerLiveSync()
                com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
                com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
            }
        }
    }

    fun moveTaskDown(taskId: Int) {
        viewModelScope.launch {
            val list = tasks.value
            val index = list.indexOfFirst { it.id == taskId }
            if (index != -1 && index < list.size - 1) {
                val newList = list.toMutableList()
                val temp = newList[index]
                newList[index] = newList[index + 1]
                newList[index + 1] = temp

                newList.forEachIndexed { idx, item ->
                    repository.updateTask(item.copy(position = idx))
                }
                triggerLiveSync()
                com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
                com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
            }
        }
    }

    fun moveNoteUp(noteId: Int) {
        viewModelScope.launch {
            val list = notes.value
            val index = list.indexOfFirst { it.id == noteId }
            if (index > 0) {
                val newList = list.toMutableList()
                val temp = newList[index]
                newList[index] = newList[index - 1]
                newList[index - 1] = temp

                newList.forEachIndexed { idx, item ->
                    repository.updateNote(item.copy(position = idx))
                }
                triggerLiveSync()
                com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
            }
        }
    }

    fun moveNoteDown(noteId: Int) {
        viewModelScope.launch {
            val list = notes.value
            val index = list.indexOfFirst { it.id == noteId }
            if (index != -1 && index < list.size - 1) {
                val newList = list.toMutableList()
                val temp = newList[index]
                newList[index] = newList[index + 1]
                newList[index + 1] = temp

                newList.forEachIndexed { idx, item ->
                    repository.updateNote(item.copy(position = idx))
                }
                triggerLiveSync()
                com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
            }
        }
    }

    // Set selected tab
    fun setTab(tab: String) {
        currentTab.value = tab
    }

    fun openRescheduleDialogForTask(taskId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val task = repository.getAllTasksDirect().find { it.id == taskId }
            if (task != null) {
                withContext(Dispatchers.Main) {
                    taskToEdit.value = task
                }
            }
        }
    }

    fun openRescheduleDialogForEvent(eventId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val event = repository.getAllEventsDirect().find { it.id == eventId }
            if (event != null) {
                withContext(Dispatchers.Main) {
                    eventToEdit.value = event
                }
            }
        }
    }

    // Set calendar date
    fun selectCalendarDate(date: String) {
        selectedCalendarDate.value = date
    }

    private fun scheduleTaskReminder(task: Task) {
        if (!task.hasReminder) {
            cancelTaskReminder(task.id)
            return
        }
        var finalDueDate = task.dueDate
        if (task.isHabit && finalDueDate.isNullOrBlank()) {
            finalDueDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        }
        if (finalDueDate.isNullOrBlank()) return

        val timeString = if (task.dueTime.isNullOrBlank()) "10:00 AM" else task.dueTime!!
        try {
            val dateTimeStr = "$finalDueDate $timeString"
            val format = java.text.SimpleDateFormat("yyyy-MM-dd hh:mm a", java.util.Locale.US)
            val date = format.parse(dateTimeStr)
            if (date != null) {
                var targetTimeMillis = date.time
                if (task.isHabit && targetTimeMillis <= System.currentTimeMillis()) {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = date
                    cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                    targetTimeMillis = cal.timeInMillis
                }

                val reminderTimes = listOf(
                    Pair(targetTimeMillis - (30 * 60 * 1000), 0.65f), // 30 mins before
                    Pair(targetTimeMillis - (15 * 60 * 1000), 0.85f), // 15 mins before
                    Pair(targetTimeMillis, 1.0f) // exact time
                )

                val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
                
                reminderTimes.forEachIndexed { index, pair ->
                    val triggerMillis = pair.first
                    val volumeMultiplier = pair.second
                    val uniqueId = task.id * 100 + index
                    
                    if (triggerMillis > System.currentTimeMillis()) {
                        val intent = android.content.Intent(context, com.example.TaskReminderReceiver::class.java).apply {
                            putExtra("task_id", uniqueId)
                            putExtra("task_title", task.title)
                            putExtra("original_id", task.id)
                            val prefix = when(index) {
                                0 -> "In 30 mins: "
                                1 -> "In 15 mins: "
                                else -> "Time's up: "
                            }
                            putExtra("task_note", prefix + if (task.isHabit) "Daily Habit Checklist! Deep breath in, let's complete this! 🌸" else (task.detailNote ?: ""))
                            putExtra("notification_type", if (task.isHabit) "habit" else if (task.category == "Event") "event" else "task")
                            putExtra("volume_multiplier", volumeMultiplier)
                        }
                        val pendingIntent = android.app.PendingIntent.getBroadcast(
                            context,
                            uniqueId,
                            intent,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                        )
                        
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            if (alarmManager.canScheduleExactAlarms()) {
                                alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                            } else {
                                alarmManager.set(android.app.AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                            }
                        } else {
                            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun cancelTaskReminder(taskId: Int) {
        try {
            val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
            for (index in 0..2) {
                val uniqueId = taskId * 100 + index
                val intent = android.content.Intent(context, com.example.TaskReminderReceiver::class.java)
                val pendingIntent = android.app.PendingIntent.getBroadcast(
                    context,
                    uniqueId,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun scheduleEventReminder(event: com.example.data.Event) {
        val timeString = if (event.timeText.isBlank()) "10:00 AM" else event.timeText
        if (event.eventDate.isBlank() || timeString == "All Day") return

        try {
            val dateTimeStr = "${event.eventDate} $timeString"
            val format = java.text.SimpleDateFormat("yyyy-MM-dd hh:mm a", java.util.Locale.US)
            val date = format.parse(dateTimeStr)
            if (date != null) {
                val targetTimeMillis = date.time
                val reminderTimes = listOf(
                    Pair(targetTimeMillis - (30 * 60 * 1000), 0.65f), // 30 mins before
                    Pair(targetTimeMillis - (15 * 60 * 1000), 0.85f), // 15 mins before
                    Pair(targetTimeMillis, 1.0f) // exact time
                )
                
                val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
                
                reminderTimes.forEachIndexed { index, pair ->
                    val triggerMillis = pair.first
                    val volumeMultiplier = pair.second
                    val uniqueId = (100000 + event.id) * 100 + index
                    
                    if (triggerMillis > System.currentTimeMillis()) {
                        val intent = android.content.Intent(context, com.example.TaskReminderReceiver::class.java).apply {
                            putExtra("task_id", uniqueId)
                            putExtra("task_title", event.title)
                            putExtra("original_id", event.id)
                            val prefix = when(index) {
                                0 -> "In 30 mins: "
                                1 -> "In 15 mins: "
                                else -> "Time's up: "
                            }
                            putExtra("task_note", prefix + (event.note.takeIf { it.isNotBlank() } ?: "Upcoming event!"))
                            putExtra("notification_type", "event")
                            putExtra("volume_multiplier", volumeMultiplier)
                        }
                        val pendingIntent = android.app.PendingIntent.getBroadcast(
                            context,
                            uniqueId,
                            intent,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                        )
                        
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            if (alarmManager.canScheduleExactAlarms()) {
                                alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                            } else {
                                alarmManager.set(android.app.AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                            }
                        } else {
                            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun cancelEventReminder(eventId: Int) {
        try {
            val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
            for (index in 0..2) {
                val uniqueId = (100000 + eventId) * 100 + index
                val intent = android.content.Intent(context, com.example.TaskReminderReceiver::class.java)
                val pendingIntent = android.app.PendingIntent.getBroadcast(
                    context,
                    uniqueId,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getSerializedDataJson(): String {
        try {
            val root = org.json.JSONObject()
            root.put("lastUpdated", localLastUpdated)
            
            // Tasks
            val tasksArr = org.json.JSONArray()
            val currentTasks = repository.getAllTasksDirect()
            currentTasks.forEach { task ->
                val obj = org.json.JSONObject()
                obj.put("id", task.id)
                obj.put("title", task.title)
                obj.put("completed", task.isCompleted)
                obj.put("category", task.category)
                obj.put("tag", task.category) // Web mapping alias
                obj.put("priority", if (task.priorityTag.contains("Low")) "Low" else if (task.priorityTag.contains("High")) "High" else "Medium")
                obj.put("createdAt", task.createdAt)
                obj.put("isHabit", task.isHabit)
                obj.put("habitStreak", task.habitStreak)
                obj.put("dueDate", task.dueDate)
                obj.put("dueTime", task.dueTime)
                obj.put("dueTimeEnd", task.dueTimeEnd)
                obj.put("isPlannerItem", task.isPlannerItem)
                obj.put("hasReminder", task.hasReminder)
                obj.put("alertEnabled", task.hasReminder) // Web mapping alias
                obj.put("repeatInterval", task.repeatInterval)
                obj.put("imageUri", task.imageUri ?: "")
                obj.put("detailNote", task.detailNote)
                obj.put("notes", task.detailNote) // Web mapping alias
                obj.put("position", task.position)
                tasksArr.put(obj)
            }
            root.put("tasks", tasksArr)
            
            // Notes
            val notesArr = org.json.JSONArray()
            val currentNotes = repository.getAllNotesDirect()
            currentNotes.forEach { note ->
                val obj = org.json.JSONObject()
                obj.put("id", note.id)
                obj.put("title", note.title)
                obj.put("content", note.content)
                obj.put("colorHex", note.colorHex)
                obj.put("tag", note.tag)
                obj.put("timestamp", note.timestamp)
                obj.put("imageUris", note.imageUris)
                obj.put("isFormatted", note.isFormatted)
                obj.put("position", note.position)
                obj.put("isPinned", note.isPinned)
                obj.put("isLocked", note.isLocked)
                obj.put("folder", note.folder)
                obj.put("audioPath", note.audioPath)
                obj.put("isCode", note.isCode)
                notesArr.put(obj)
            }
            root.put("notes", notesArr)
            
            // Events
            val eventsArr = org.json.JSONArray()
            val currentEvents = repository.getAllEventsDirect()
            currentEvents.forEach { event ->
                val obj = org.json.JSONObject()
                obj.put("id", event.id)
                obj.put("title", event.title)
                obj.put("eventDate", event.eventDate)
                obj.put("timeText", event.timeText)
                obj.put("durationMinutes", event.durationMinutes)
                obj.put("location", event.location)
                obj.put("iconEmoji", event.iconEmoji)
                obj.put("colorHex", event.colorHex)
                obj.put("note", event.note)
                eventsArr.put(obj)
            }
            root.put("events", eventsArr)
            
            // Transactions
            val txArr = org.json.JSONArray()
            val webDateSdf = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.ENGLISH)
            val currentTx = repository.getAllTransactionsDirect()
            currentTx.forEach { tx ->
                val obj = org.json.JSONObject()
                obj.put("id", tx.id)
                obj.put("title", tx.title)
                obj.put("amount", tx.amount)
                obj.put("isIncome", tx.isIncome)
                obj.put("category", tx.category)
                obj.put("dateStr", tx.dateStr)
                obj.put("timestamp", tx.timestamp)
                
                // Formatted date string for web client rendering
                val formattedWebDate = try {
                    val inputSdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val parsed = inputSdf.parse(tx.dateStr)
                    if (parsed != null) webDateSdf.format(parsed) else webDateSdf.format(java.util.Date(tx.timestamp))
                } catch (e: Exception) {
                    webDateSdf.format(java.util.Date(tx.timestamp))
                }
                obj.put("date", formattedWebDate)
                
                txArr.put(obj)
            }
            root.put("transactions", txArr)
            root.put("ledger", txArr)
            
            return root.toString()
        } catch (e: Exception) {
            e.printStackTrace()
            return "{}"
        }
    }

    fun updateFromWebPayload(json: String) {
        viewModelScope.launch {
            try {
                isUpdatingFromWeb.value = true
                val root = org.json.JSONObject(json)
                
                // Track and update local synchronization time
                val webLastUpdated = root.optLong("lastUpdated", 0)
                if (webLastUpdated > 0) {
                    localLastUpdated = webLastUpdated
                } else {
                    localLastUpdated = System.currentTimeMillis()
                }
                
                // 1. Tasks
                val taskList = if (root.has("tasks")) {
                    val tasksArr = root.getJSONArray("tasks")
                    val list = mutableListOf<Task>()
                    for (i in 0 until tasksArr.length()) {
                        val obj = tasksArr.getJSONObject(i)
                        val rawId = obj.optLong("id", 0L)
                        val id = if (rawId > 0 && rawId <= Int.MAX_VALUE) rawId.toInt() else 0
                        val title = obj.optString("title", "")
                        val completed = obj.optBoolean("completed", false)
                        val category = if (obj.has("category")) obj.optString("category", "Routine") else obj.optString("tag", "Routine")
                        val priorityWeb = obj.optString("priority", "Medium")
                        val priorityTag = ""
                        val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        val isHabit = obj.optBoolean("isHabit", false)
                        val habitStreak = obj.optInt("habitStreak", 0)
                        val dueDate = obj.optString("dueDate", "")
                        val dueTime = obj.optString("dueTime", "")
                        val dueTimeEnd = obj.optString("dueTimeEnd", "")
                        val isPlannerItem = obj.optBoolean("isPlannerItem", false)
                        val hasReminder = if (obj.has("hasReminder")) obj.optBoolean("hasReminder", true) else obj.optBoolean("alertEnabled", true)
                        val repeatInterval = obj.optString("repeatInterval", "None")
                        val imageUri = obj.optString("imageUri", "")
                        val detailNote = if (obj.has("detailNote")) obj.optString("detailNote", "") else obj.optString("notes", "")
                        val position = obj.optInt("position", i)
                        
                        list.add(Task(
                            id = if (id > 0) id else 0,
                            title = title,
                            isCompleted = completed,
                            category = category,
                            priorityTag = priorityTag,
                            createdAt = createdAt,
                            isHabit = isHabit,
                            habitStreak = habitStreak,
                            dueDate = dueDate,
                            dueTime = dueTime,
                            dueTimeEnd = dueTimeEnd,
                            isPlannerItem = isPlannerItem,
                            hasReminder = hasReminder,
                            repeatInterval = repeatInterval,
                            imageUri = if (imageUri.isNotEmpty()) imageUri else null,
                            detailNote = detailNote,
                            position = position
                        ))
                    }
                    list
                } else null
                
                // 2. Notes
                val noteList = if (root.has("notes")) {
                    val notesArr = root.getJSONArray("notes")
                    val list = mutableListOf<Note>()
                    for (i in 0 until notesArr.length()) {
                        val obj = notesArr.getJSONObject(i)
                        val rawId = obj.optLong("id", 0L)
                        val id = if (rawId > 0 && rawId <= Int.MAX_VALUE) rawId.toInt() else 0
                        val title = obj.optString("title", "")
                        val content = obj.optString("content", "")
                        val colorHex = obj.optString("colorHex", "#FFFFC5CB")
                        val tag = obj.optString("tag", "Thoughts")
                        val timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        val imageUris = obj.optString("imageUris", "")
                        val isFormatted = obj.optBoolean("isFormatted", true)
                        val position = obj.optInt("position", i)
                        val isPinned = obj.optBoolean("isPinned", false)
                        val isLocked = obj.optBoolean("isLocked", false)
                        val folder = obj.optString("folder", "All Notes")
                        val audioPath = obj.optString("audioPath", "")
                        val isCode = obj.optBoolean("isCode", false)
                        
                        list.add(Note(
                            id = if (id > 0) id else 0,
                            title = title,
                            content = content,
                            colorHex = colorHex,
                            tag = tag,
                            timestamp = timestamp,
                            imageUris = imageUris,
                            isFormatted = isFormatted,
                            position = position,
                            isPinned = isPinned,
                            isLocked = isLocked,
                            folder = folder,
                            audioPath = audioPath,
                            isCode = isCode
                        ))
                    }
                    list
                } else null
                
                // 3. Events
                val eventList = if (root.has("events")) {
                    val eventsArr = root.getJSONArray("events")
                    val list = mutableListOf<Event>()
                    for (i in 0 until eventsArr.length()) {
                        val obj = eventsArr.getJSONObject(i)
                        val rawId = obj.optLong("id", 0L)
                        val id = if (rawId > 0 && rawId <= Int.MAX_VALUE) rawId.toInt() else 0
                        val title = obj.optString("title", "")
                        val eventDate = obj.optString("eventDate", "")
                        val timeText = obj.optString("timeText", "12:00 PM")
                        val durationMinutes = obj.optInt("durationMinutes", 60)
                        val location = obj.optString("location", "")
                        val iconEmoji = obj.optString("iconEmoji", "star")
                        val colorHex = obj.optString("colorHex", "#FFB3BA")
                        val note = obj.optString("note", "")
                        
                        list.add(Event(
                            id = if (id > 0) id else 0,
                            title = title,
                            eventDate = eventDate,
                            timeText = timeText,
                            durationMinutes = durationMinutes,
                            location = location,
                            iconEmoji = iconEmoji,
                            colorHex = colorHex,
                            note = note
                        ))
                    }
                    list
                } else null
                
                // 4. Transactions
                val txArrNode = when {
                    root.has("transactions") -> root.getJSONArray("transactions")
                    root.has("ledger") -> root.getJSONArray("ledger")
                    else -> null
                }
                val txList = if (txArrNode != null) {
                    val list = mutableListOf<Transaction>()
                    for (i in 0 until txArrNode.length()) {
                        val obj = txArrNode.getJSONObject(i)
                        val rawId = obj.optLong("id", 0L)
                        val id = if (rawId > 0 && rawId <= Int.MAX_VALUE) rawId.toInt() else 0
                        val title = obj.optString("title", "")
                        
                        val amount = try {
                            if (obj.has("amount")) {
                                when (val amtVal = obj.get("amount")) {
                                    is Number -> amtVal.toDouble()
                                    is String -> amtVal.toDoubleOrNull() ?: 0.0
                                    else -> 0.0
                                }
                            } else 0.0
                        } catch (e: Exception) { 0.0 }

                        val isIncome = try {
                            if (obj.has("isIncome")) {
                                when (val incVal = obj.get("isIncome")) {
                                    is Boolean -> incVal
                                    is String -> incVal.equals("true", ignoreCase = true) || incVal.equals("income", ignoreCase = true)
                                    is Number -> incVal.toInt() == 1
                                    else -> false
                                }
                            } else {
                                val typeWeb = obj.optString("type", "")
                                typeWeb.equals("income", ignoreCase = true)
                            }
                        } catch (e: Exception) { false }

                        val category = obj.optString("category", "Food 🍔")
                        val timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        
                        var dateStr = obj.optString("dateStr", "")
                        if (dateStr.isEmpty() && obj.has("date")) {
                            val dateWeb = obj.optString("date", "")
                            dateStr = try {
                                val inputSdf = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.ENGLISH)
                                val parsedDate = inputSdf.parse(dateWeb)
                                if (parsedDate != null) {
                                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(parsedDate)
                                } else {
                                    ""
                                }
                            } catch (e: Exception) {
                                ""
                            }
                        }
                        if (dateStr.isEmpty()) {
                            dateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
                        }
                        
                        list.add(Transaction(
                            id = if (id > 0) id else 0,
                            title = title,
                            amount = amount,
                            isIncome = isIncome,
                            category = category,
                            dateStr = dateStr,
                            timestamp = timestamp
                        ))
                    }
                    list
                } else null

                // 1. Get lists of deleted IDs and metadata fingerprints from FlowState
                val deletedItemsSnapshot = deletedItems.value

                // Notes
                val deletedNoteIds = deletedItemsSnapshot
                    .filter { it.itemType.equals("Note", ignoreCase = true) }
                    .mapNotNull { item ->
                        try { org.json.JSONObject(item.originalDataJson).optInt("id", -1) } catch (e: Exception) { null }
                    }.filter { it != -1 }.toSet()
                val deletedNoteInfo = deletedItemsSnapshot
                    .filter { it.itemType.equals("Note", ignoreCase = true) }
                    .map { item ->
                        try {
                            val js = org.json.JSONObject(item.originalDataJson)
                            Pair(js.optString("title"), js.optLong("timestamp", 0))
                        } catch (e: Exception) {
                            Pair("", 0L)
                        }
                    }.toSet()

                // Tasks
                val deletedTaskIds = deletedItemsSnapshot
                    .filter { it.itemType.equals("Task", ignoreCase = true) }
                    .mapNotNull { item ->
                        try { org.json.JSONObject(item.originalDataJson).optInt("id", -1) } catch (e: Exception) { null }
                    }.filter { it != -1 }.toSet()
                val deletedTaskInfo = deletedItemsSnapshot
                    .filter { it.itemType.equals("Task", ignoreCase = true) }
                    .map { item ->
                        try {
                            val js = org.json.JSONObject(item.originalDataJson)
                            Pair(js.optString("title"), js.optLong("createdAt", 0))
                        } catch (e: Exception) {
                            Pair("", 0L)
                        }
                    }.toSet()

                // Events
                val deletedEventIds = deletedItemsSnapshot
                    .filter { it.itemType.equals("Event", ignoreCase = true) }
                    .mapNotNull { item ->
                        try { org.json.JSONObject(item.originalDataJson).optInt("id", -1) } catch (e: Exception) { null }
                    }.filter { it != -1 }.toSet()
                val deletedEventInfo = deletedItemsSnapshot
                    .filter { it.itemType.equals("Event", ignoreCase = true) }
                    .map { item ->
                        try {
                            val js = org.json.JSONObject(item.originalDataJson)
                            Pair(js.optString("title"), js.optString("eventDate"))
                        } catch (e: Exception) {
                            Pair("", "")
                        }
                    }.toSet()

                // Transactions
                val deletedTxIds = deletedItemsSnapshot
                    .filter { it.itemType.equals("Transaction", ignoreCase = true) }
                    .mapNotNull { item ->
                        try { org.json.JSONObject(item.originalDataJson).optInt("id", -1) } catch (e: Exception) { null }
                    }.filter { it != -1 }.toSet()
                val deletedTxInfo = deletedItemsSnapshot
                    .filter { it.itemType.equals("Transaction", ignoreCase = true) }
                    .map { item ->
                        try {
                            val js = org.json.JSONObject(item.originalDataJson)
                            Pair(js.optString("title"), js.optLong("timestamp", 0))
                        } catch (e: Exception) {
                            Pair("", 0L)
                        }
                    }.toSet()

                val filteredTaskList = taskList?.filter { 
                    it.id !in deletedTaskIds && Pair(it.title, it.createdAt) !in deletedTaskInfo
                }
                val filteredNoteList = noteList?.filter { 
                    it.id !in deletedNoteIds && Pair(it.title, it.timestamp) !in deletedNoteInfo
                }
                val filteredEventList = eventList?.filter { 
                    it.id !in deletedEventIds && Pair(it.title, it.eventDate) !in deletedEventInfo
                }
                val filteredTxList = txList?.filter { 
                    it.id !in deletedTxIds && Pair(it.title, it.timestamp) !in deletedTxInfo
                }

                // Perform Atomic DB write
                repository.updateAllDataInTransaction(
                    tasks = filteredTaskList,
                    notes = filteredNoteList,
                    events = filteredEventList,
                    transactions = filteredTxList
                )
                
                // Refresh all Home Screen Widget interfaces immediately after sync
                com.example.CozyAlofzWidgetProvider.triggerUpdate(context)
                com.example.CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
                com.example.CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
                com.example.CozyAlofzNotesWidgetProvider.triggerUpdate(context)
                com.example.CozyAlofzCoinsWidgetProvider.triggerUpdate(context)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                delay(150)
                isUpdatingFromWeb.value = false
            }
        }
    }

    fun queryGeminiAI(prompt: String, textToProcess: String, onResult: (String) -> Unit) {
        val apiKey = try { BuildConfig.GEMINI_API_KEY } catch (e: Exception) { "" }
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            viewModelScope.launch(Dispatchers.Main) {
                onResult("Error: Please set your GEMINI_API_KEY in the Secrets panel in AI Studio (left sidebar) to use the AI Planner.")
            }
            return
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent?key=$apiKey"
                val textContent = "$prompt:\n\n$textToProcess"
                val jsonPayload = org.json.JSONObject().apply {
                    put("contents", org.json.JSONArray().apply {
                        put(org.json.JSONObject().apply {
                            put("parts", org.json.JSONArray().apply {
                                put(org.json.JSONObject().apply {
                                    put("text", textContent)
                                })
                            })
                        })
                    })
                }.toString()
                
                val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                val body = jsonPayload.toRequestBody(mediaType)
                
                val request = okhttp3.Request.Builder()
                    .url(endpoint)
                    .post(body)
                    .build()
                
                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val responseBody = response.body?.string() ?: ""
                    val jsonResponse = org.json.JSONObject(responseBody)
                    val candidates = jsonResponse.getJSONArray("candidates")
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.getJSONObject("content")
                    val parts = contentObj.getJSONArray("parts")
                    val textOut = parts.getJSONObject(0).getString("text")
                    withContext(Dispatchers.Main) {
                        onResult(textOut.trim())
                    }
                } else {
                    val errorBody = response.body?.string() ?: ""
                    withContext(Dispatchers.Main) {
                        if (response.code == 503 || errorBody.contains("high demand") || errorBody.contains("overloaded")) {
                            onResult("Error: The AI model is currently experiencing high demand. Please try again later.")
                        } else if (response.code == 429) {
                            onResult("Error: AI quota exceeded. Please check your API key's billing plan or try again later.")
                        } else {
                            onResult("Error: AI analysis failed (${response.code}). Please verify your network and API key.")
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("Error: Offline or network issue. Please check your connection.")
                }
            }
        }
    }

    fun simulateLocalAIProcessing(prompt: String, text: String): String {
        val trimmed = text.trim()
        return when {
            prompt.contains("Summarize", ignoreCase = true) -> {
                val lines = trimmed.split("\n", ".", "?", "!").map { it.trim() }.filter { it.isNotBlank() }
                val bulletPoints = lines.take(4).joinToString("\n• ") { it }
                "✨ COZY INTELLIGENCE SUMMARY POINTS:\n• $bulletPoints"
            }
            prompt.contains("Proofread", ignoreCase = true) -> {
                val lines = trimmed.split("\n").map { line ->
                    val trimmedLine = line.trim()
                    if (trimmedLine.isNotEmpty()) {
                        trimmedLine[0].uppercaseChar() + trimmedLine.substring(1)
                    } else ""
                }
                "✨ COZY GRAMMAR POLISH:\n" + lines.joinToString("\n")
            }
            prompt.contains("style", ignoreCase = true) || prompt.contains("rewrite", ignoreCase = true) -> {
                if (prompt.contains("cozy", ignoreCase = true)) {
                    "✨ COZY TONE REWRITE 🕯️:\n" + trimmed + " \n\n*(Created with a warm tea vibe while looking over this lovely note!)*"
                } else if (prompt.contains("professional", ignoreCase = true)) {
                    "✨ EXECUTIVE TEAM REWRITE 💼:\n" + trimmed.uppercase() + " (SUBMITTED FOR RECORD COMPLIANCE)"
                } else {
                    "✨ ARTISTIC EMPOWER REWRITE 🌸:\n🌸 ~ " + trimmed + " ~ 🌸"
                }
            }
            else -> trimmed
        }
    }

    suspend fun uploadImageToFirebase(uriStr: String): String {
        if (uriStr.isBlank() || (!uriStr.startsWith("content://") && !uriStr.startsWith("file://"))) {
            return uriStr
        }
        val dbUrl = firebaseDatabaseUrl.value.trim()
        if (dbUrl.isBlank() || !dbUrl.contains("firebaseio.com") && !dbUrl.contains("firebasedatabase.app")) return uriStr

        var host = dbUrl.substringAfter("://").substringBefore("/")
        var projectId = host.substringBefore(".")
        if (projectId.endsWith("-default-rtdb")) {
            projectId = projectId.substringBefore("-default-rtdb")
        }
        val bucketName = "$projectId.appspot.com"
        val fileName = "alofz_image_" + System.currentTimeMillis() + ".jpg"

        return try {
            val uri = android.net.Uri.parse(uriStr)
            val inputStream = context.contentResolver.openInputStream(uri) ?: return uriStr
            val bytes = inputStream.readBytes()
            inputStream.close()

            val url = "https://firebasestorage.googleapis.com/v0/b/$bucketName/o?name=$fileName"
            
            val requestBody = bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            val okHttpClient = OkHttpClient()
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()
            
            val response = okHttpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string() ?: return uriStr
                val json = org.json.JSONObject(responseBody)
                val downloadToken = json.optString("downloadTokens", "")
                val encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8")
                if (downloadToken.isNotEmpty()) {
                    "https://firebasestorage.googleapis.com/v0/b/$bucketName/o/$encodedFileName?alt=media&token=$downloadToken"
                } else {
                    "https://firebasestorage.googleapis.com/v0/b/$bucketName/o/$encodedFileName?alt=media"
                }
            } else {
                uriStr
            }
        } catch (e: Exception) {
            e.printStackTrace()
            uriStr
        }
    }

    suspend fun uploadAudioToFirebase(pathStr: String): String {
        if (pathStr.isBlank() || (!pathStr.startsWith("content://") && !pathStr.startsWith("file://") && !pathStr.startsWith("/"))) {
            return pathStr
        }
        val dbUrl = firebaseDatabaseUrl.value.trim()
        if (dbUrl.isBlank() || !dbUrl.contains("firebaseio.com") && !dbUrl.contains("firebasedatabase.app")) return pathStr

        val host = dbUrl.substringAfter("://").substringBefore("/")
        var projectId = host.substringBefore(".")
        if (projectId.endsWith("-default-rtdb")) {
            projectId = projectId.substringBefore("-default-rtdb")
        }
        val bucketName = "$projectId.appspot.com"
        val extension = if (pathStr.endsWith(".wav")) ".wav" else if (pathStr.endsWith(".3gp")) ".3gp" else ".mp4"
        val fileName = "alofz_audio_" + System.currentTimeMillis() + extension

        return try {
            val bytes = if (pathStr.startsWith("/")) {
                val file = java.io.File(pathStr)
                if (!file.exists()) return pathStr
                file.readBytes()
            } else {
                val uri = android.net.Uri.parse(pathStr)
                val inputStream = context.contentResolver.openInputStream(uri) ?: return pathStr
                val b = inputStream.readBytes()
                inputStream.close()
                b
            }

            val url = "https://firebasestorage.googleapis.com/v0/b/$bucketName/o?name=$fileName"
            val mimeType = if (fileName.endsWith(".wav")) "audio/wav" else if (fileName.endsWith(".3gp")) "audio/3gpp" else "audio/mp4"
            val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val okHttpClient = OkHttpClient()
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()
            
            val response = okHttpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string() ?: return pathStr
                val json = org.json.JSONObject(responseBody)
                val downloadToken = json.optString("downloadTokens", "")
                val encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8")
                if (downloadToken.isNotEmpty()) {
                    "https://firebasestorage.googleapis.com/v0/b/$bucketName/o/$encodedFileName?alt=media&token=$downloadToken"
                } else {
                    "https://firebasestorage.googleapis.com/v0/b/$bucketName/o/$encodedFileName?alt=media"
                }
            } else {
                pathStr
            }
        } catch (e: Exception) {
            e.printStackTrace()
            pathStr
        }
    }

    fun syncWithDeviceCalendar() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                isSyncing.value = true
                val deviceSync = com.example.data.DeviceCalendarSync(context)
                val syncedEvents = deviceSync.syncEvents()
                
                val existingEvents = repository.getAllEventsDirect()
                var addedCount = 0
                
                syncedEvents.forEach { newEvent ->
                    val exists = existingEvents.any { it.title == newEvent.title && it.eventDate == newEvent.eventDate }
                    if (!exists) {
                        val generatedId = repository.insertEvent(newEvent)
                        val savedEvent = newEvent.copy(id = generatedId.toInt())
                        scheduleEventReminder(savedEvent)
                        addedCount++
                    }
                }
                
                withContext(Dispatchers.Main) {
                    lastSyncTime.value = "Just now ($addedCount events added)"
                }
                
                isSyncing.value = false
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    syncErrorMessage.value = "Error syncing device calendar: ${e.message}"
                }
                isSyncing.value = false
            }
        }
    }

    fun syncWithGoogleAccount(account: com.google.android.gms.auth.api.signin.GoogleSignInAccount, onRecoverableAuth: ((android.content.Intent) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                isSyncing.value = true
                val googleSync = com.example.data.GoogleWorkspaceSync(context)
                if (account.account == null) {
                    syncErrorMessage.value = "No Google Account found."
                    return@launch
                }
                val token = googleSync.getAccessToken(account.account!!)
                if (token != null) {
                    val authHeader = "Bearer $token"
                    val api = googleSync.apiService
                    
                    val cal = java.util.Calendar.getInstance()
                    cal.add(java.util.Calendar.MONTH, -1)
                    val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
                    dateFormat.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    val timeMinStr = dateFormat.format(cal.time)

                    // Sync Google Calendar Events
                    val eventsResponse = api.getEvents(authHeader, timeMin = timeMinStr, maxResults = 100)
                    eventsResponse.items?.forEach { gEvent ->
                        if (gEvent.summary != null && gEvent.start != null) {
                            val startDateTimeStr = gEvent.start.dateTime ?: gEvent.start.date ?: ""
                            val eventDateStr = if (startDateTimeStr.length >= 10) startDateTimeStr.substring(0, 10) else ""
                            var timeTextStr = "All Day"
                            if (startDateTimeStr.length >= 16 && startDateTimeStr.contains("T")) {
                                try {
                                    val inFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
                                    val outFormat = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US)
                                    val dateObj = inFormat.parse(startDateTimeStr.substring(0, 19))
                                    if (dateObj != null) {
                                        timeTextStr = outFormat.format(dateObj)
                                    }
                                } catch (e: Exception) {
                                    timeTextStr = startDateTimeStr.substring(11, 16)
                                }
                            }
                            
                            // Check if event exists by summary and date to prevent duplicates (simple heuristic)
                            val existingEvents = repository.getAllEventsDirect()
                            val exists = existingEvents.any { it.title == gEvent.summary && it.eventDate == eventDateStr }
                            
                            if (!exists && eventDateStr.isNotEmpty()) {
                                val newEvent = com.example.data.Event(
                                    title = gEvent.summary,
                                    eventDate = eventDateStr,
                                    timeText = timeTextStr,
                                    durationMinutes = 60,
                                    location = gEvent.location ?: "",
                                    note = gEvent.description ?: "Imported from Google Calendar",
                                    iconEmoji = "📅",
                                    colorHex = "#4285F4"
                                )
                                val generatedId = repository.insertEvent(newEvent)
                                val savedEvent = newEvent.copy(id = generatedId.toInt())
                                scheduleEventReminder(savedEvent)
                            }
                        }
                    }

                    // Sync Google Tasks
                    val listsResponse = api.getTaskLists(authHeader)
                    listsResponse.items?.forEach { list ->
                        val listId = list.id
                        if (listId != null) {
                            val tasksResponse = api.getTasks(authHeader, listId)
                            tasksResponse.items?.forEach { gTask ->
                                if (gTask.title != null) {
                                    val isCompleted = gTask.status == "completed"
                                    val existingTasks = repository.getAllTasksDirect()
                                    val exists = existingTasks.any { it.title == gTask.title }
                                    
                                    var dueStr = ""
                                    if (gTask.due != null && gTask.due.length >= 10) {
                                        dueStr = gTask.due.substring(0, 10)
                                    }

                                    if (!exists) {
                                        repository.insertTask(com.example.data.Task(
                                            title = gTask.title,
                                            isCompleted = isCompleted,
                                            category = "Work",
                                            dueDate = dueStr,
                                            detailNote = gTask.notes ?: "Imported from ${list.title}"
                                        ))
                                    }
                                }
                            }
                        }
                    }
                    
                    lastSyncTime.value = "Just now"
                }
            } catch (e: com.google.android.gms.auth.UserRecoverableAuthException) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    if (e.intent != null) {
                        onRecoverableAuth?.invoke(e.intent!!)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    syncErrorMessage.value = "Google Sync Error: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isSyncing.value = false
                }
            }
        }
    }
}

class AppViewModelFactory(private val repository: AppRepository, private val context: android.content.Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AppViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
