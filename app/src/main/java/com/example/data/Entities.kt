package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val isCompleted: Boolean = false,
    val category: String = "Routine",
    val priorityTag: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isHabit: Boolean = false,
    val habitStreak: Int = 0,
    val dueDate: String = "",
    val dueTime: String = "",
    val dueTimeEnd: String = "",
    val isPlannerItem: Boolean = false,
    val hasReminder: Boolean = true,
    val repeatInterval: String = "None",
    val imageUri: String? = null,
    val detailNote: String = "", // Extra mention/notes field in task
    val position: Int = 0
)

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val eventDate: String, // Format "yyyy-MM-dd"
    val timeText: String = "12:00 PM",
    val durationMinutes: Int = 60,
    val location: String = "",
    val iconEmoji: String = "star",
    val colorHex: String = "#FFB3BA", // Light pink
    val note: String = "",
    val isCompleted: Boolean = false
)

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val colorHex: String = "#FFFFD1", // Pastel yellow
    val tag: String = "Thoughts",
    val timestamp: Long = System.currentTimeMillis(),
    val imageUris: String = "", // Comma-separated or single image URI list
    val isFormatted: Boolean = false, // Rich text/markdown formatted note flag
    val position: Int = 0,
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val folder: String = "All Notes",
    val audioPath: String = "",
    val isCode: Boolean = false
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val amount: Double,
    val isIncome: Boolean, // true for income, false for expense
    val category: String = "Food 🍔",
    val dateStr: String, // Format "yyyy-MM-dd"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "deleted_items")
data class DeletedItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemType: String, // "Task", "Note", "Transaction", "Event"
    val title: String,
    val deletedAt: Long = System.currentTimeMillis(),
    val originalDataJson: String
)

