package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.ui.AlofzDailyApp
import com.example.ui.AppViewModel
import com.example.ui.AppViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Proactively ask for POST_NOTIFICATIONS on Android 13+ (API 33+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            } else {
                CozyNotificationHelper.showPersistentNotification(applicationContext)
            }
        } else {
            CozyNotificationHelper.showPersistentNotification(applicationContext)
        }

        // Core persistence setup
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(database)
        
        // Master viewmodel setup using state-managing factory
        val viewModel = ViewModelProvider(
            this, 
            AppViewModelFactory(repository, applicationContext)
        )[AppViewModel::class.java]

        handleIntents(intent, viewModel)

        setContent {
            MyApplicationTheme {
                AlofzDailyApp(viewModel = viewModel)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            CozyNotificationHelper.showPersistentNotification(applicationContext)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(database)
        val viewModel = ViewModelProvider(this, AppViewModelFactory(repository, applicationContext))[AppViewModel::class.java]
        handleIntents(intent, viewModel)
    }

    private fun handleIntents(intent: android.content.Intent?, viewModel: com.example.ui.AppViewModel) {
        intent?.let {
            // Handle App Actions / Deep Links
            if (it.action == android.content.Intent.ACTION_VIEW && it.data?.scheme == "alofzdaily") {
                val uri = it.data!!
                val path = uri.path ?: ""
                val host = uri.host ?: "" // "create"
                
                if (host == "create") {
                    when (path) {
                        "/task" -> {
                            val name = uri.getQueryParameter("name") ?: it.getStringExtra("name")
                            viewModel.setTab("Tasks")
                            if (!name.isNullOrBlank()) {
                                viewModel.addTask(name, "Personal", "Priority")
                            } else {
                                viewModel.triggerAddTaskDialog.value = true
                            }
                        }
                        "/note" -> {
                            val text = uri.getQueryParameter("text") ?: it.getStringExtra("text")
                            viewModel.setTab("Notes")
                            if (!text.isNullOrBlank()) {
                                viewModel.addNote(text.take(20), text, "", "General")
                            } else {
                                viewModel.triggerAddNoteDialog.value = true
                            }
                        }
                        "/event" -> {
                            val title = uri.getQueryParameter("title") ?: it.getStringExtra("title")
                            viewModel.setTab("Calendar")
                            if (!title.isNullOrBlank()) {
                                viewModel.triggerAddEventDialog.value = true 
                            } else {
                                viewModel.triggerAddEventDialog.value = true
                            }
                        }
                        "/money" -> {
                            viewModel.setTab("Money")
                            val type = uri.getQueryParameter("type") // "income" or "expense"
                            val amount = uri.getQueryParameter("amount")
                            val dateStr = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                            if (type == "income") {
                                if (amount != null) {
                                    viewModel.addTransaction("Voice Income", amount.toDoubleOrNull() ?: 0.0, true, "Income", dateStr)
                                } else {
                                    viewModel.triggerLedgerIncomeDialog.value = true
                                }
                            } else {
                                if (amount != null) {
                                    viewModel.addTransaction("Voice Expense", amount.toDoubleOrNull() ?: 0.0, false, "Expense", dateStr)
                                } else {
                                    viewModel.triggerLedgerExpenseDialog.value = true
                                }
                            }
                        }
                    }
                    return
                } else if (host == "assistant") {
                    val domain = uri.getQueryParameter("domain")
                    val action = uri.getQueryParameter("action")
                    when (domain) {
                        "task" -> {
                            viewModel.setTab("Tasks")
                            when (action) {
                                "create" -> {
                                    val name = uri.getQueryParameter("name")
                                    if (name != null) viewModel.addTask(name, "Personal", "Standard", false, "", "", false, "None", null, "")
                                    else viewModel.triggerAddTaskDialog.value = true
                                }
                                "complete" -> {
                                    val name = uri.getQueryParameter("name")
                                    if (name != null) {
                                        val task = viewModel.tasks.value.find { it.title.contains(name, ignoreCase = true) }
                                        if (task != null) {
                                            viewModel.editTask(task.copy(isCompleted = true))
                                        }
                                    }
                                }
                                "show_today" -> viewModel.setTab("Tasks")
                                "show_pending" -> viewModel.setTab("Tasks")
                            }
                        }
                        "habit" -> {
                            viewModel.setTab("Habits")
                            when (action) {
                                "create" -> {
                                    val name = uri.getQueryParameter("name")
                                    if (name != null) viewModel.addTask(name, "Habit", "Standard", true, "", "", true, "Daily", null, "")
                                    else viewModel.triggerAddHabitDialog.value = true
                                }
                                "log_water" -> {
                                    val amount = uri.getQueryParameter("amount")?.toIntOrNull() ?: 250
                                    val currentWater = viewModel.tasks.value.find { it.isHabit && it.title.contains("Water", ignoreCase = true) }
                                    if (currentWater != null) {
                                        val currentAmount = currentWater.detailNote.toIntOrNull() ?: 0
                                        val newAmount = currentAmount + amount
                                        viewModel.editTask(currentWater.copy(detailNote = newAmount.toString(), isCompleted = newAmount >= 2000))
                                    } else {
                                        viewModel.addTask("💧 Water Intake", "Health", "Standard", true, "", "", true, "Daily", null, amount.toString())
                                    }
                                }
                                "log_study" -> {
                                    val duration = uri.getQueryParameter("duration")?.toIntOrNull() ?: 60
                                    val studyHabit = viewModel.tasks.value.find { it.isHabit && it.title.contains("Study", ignoreCase = true) }
                                    if (studyHabit != null) {
                                        val currentDuration = studyHabit.detailNote.toIntOrNull() ?: 0
                                        val newDuration = currentDuration + duration
                                        viewModel.editTask(studyHabit.copy(detailNote = newDuration.toString(), isCompleted = newDuration >= 120))
                                    } else {
                                        viewModel.addTask("📚 Study Session", "Study", "Standard", true, "", "", true, "Daily", null, duration.toString())
                                    }
                                }
                            }
                        }
                        "event" -> {
                            viewModel.setTab("Calendar")
                            when (action) {
                                "create" -> {
                                    val title = uri.getQueryParameter("title")
                                    if (title != null) viewModel.triggerAddEventDialog.value = true // Time parsing is complex, show dialog for now
                                    else viewModel.triggerAddEventDialog.value = true
                                }
                                "show_agenda" -> viewModel.setTab("Calendar")
                            }
                        }
                        "ledger" -> {
                            viewModel.setTab("Money")
                            val dateStr = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                            when (action) {
                                "add_income" -> {
                                    val amount = uri.getQueryParameter("amount")?.toDoubleOrNull() ?: 0.0
                                    if (amount > 0) viewModel.addTransaction("Income", amount, true, "Income", dateStr)
                                    else viewModel.triggerLedgerIncomeDialog.value = true
                                }
                                "add_expense" -> {
                                    val amount = uri.getQueryParameter("amount")?.toDoubleOrNull() ?: 0.0
                                    if (amount > 0) viewModel.addTransaction("Expense", amount, false, "Expense", dateStr)
                                    else viewModel.triggerLedgerExpenseDialog.value = true
                                }
                                "show_spending" -> viewModel.setTab("Money")
                            }
                        }
                        "note" -> {
                            viewModel.setTab("Notes")
                            when (action) {
                                "create" -> {
                                    val text = uri.getQueryParameter("text")
                                    if (text != null) viewModel.addNote(text.take(20), text, "", "General")
                                    else viewModel.triggerAddNoteDialog.value = true
                                }
                                "show_recent" -> viewModel.setTab("Notes")
                            }
                        }
                    }
                    return
                }
            }

            val targetTab = it.getStringExtra("targetTab")
            if (targetTab != null) {
                viewModel.setTab(targetTab)
            }
            val ledgerAction = it.getStringExtra("ledgerAction")
            if (ledgerAction == "add_income") {
                viewModel.triggerLedgerIncomeDialog.value = true
            } else if (ledgerAction == "add_expense") {
                viewModel.triggerLedgerExpenseDialog.value = true
            }
            val openAddTask = it.getBooleanExtra("openAddTaskDialog", false)
            if (openAddTask) {
                viewModel.triggerAddTaskDialog.value = true
            }
            val widgetAction = it.getStringExtra("widget_action")
            if (widgetAction == "add_task") {
                viewModel.setTab("Tasks")
                viewModel.triggerAddTaskDialog.value = true
            } else if (widgetAction == "add_habit") {
                viewModel.setTab("Habits")
                viewModel.triggerAddHabitDialog.value = true
            } else if (widgetAction == "add_note") {
                viewModel.setTab("Notes")
                viewModel.triggerAddNoteDialog.value = true
            }

            if (it.action == "com.example.ACTION_RESCHEDULE") {
                val rescheduleId = it.getIntExtra("open_reschedule_id", -1)
                val rescheduleType = it.getStringExtra("open_reschedule_type")
                if (rescheduleId != -1) {
                    if (rescheduleType == "task" || rescheduleType == "habit") {
                        viewModel.setTab(if (rescheduleType == "task") "Tasks" else "Habits")
                        viewModel.openRescheduleDialogForTask(rescheduleId)
                    } else if (rescheduleType == "event") {
                        viewModel.setTab("Calendar")
                        viewModel.openRescheduleDialogForEvent(rescheduleId)
                    }
                }
            }
        }
    }
}
