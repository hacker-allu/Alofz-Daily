package com.example

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.data.AppDatabase
import com.example.data.Task
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class TaskWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskWidgetFactory(applicationContext)
    }
}

class TaskWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var taskList: List<Task> = emptyList()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runBlocking(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                // Filter only active tasks for convenient home screen checklists
                val list = db.taskDao().getAllTasksDirect()
                taskList = list.filter { !it.isCompleted }
            } catch (e: Exception) {
                taskList = emptyList()
            }
        }
    }

    override fun onDestroy() {}

    override fun getCount(): Int = taskList.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
        if (position >= taskList.size) return rv

        val task = taskList[position]
        rv.setTextViewText(R.id.txt_task_title, task.title)

        val prefs = context.getSharedPreferences("alofz_preferences", Context.MODE_PRIVATE)
        val selectedTheme = prefs.getString("widget_tasks_theme", "Notepad") ?: "Notepad"

        var clrTitle = android.graphics.Color.parseColor("#3E2723")
        var clrCheckbox = android.graphics.Color.parseColor("#795548")

        when (selectedTheme) {
            "Notepad" -> {
                clrTitle = android.graphics.Color.parseColor("#3E2723")
                clrCheckbox = android.graphics.Color.parseColor("#795548")
            }
            "Cozy Rose" -> {
                clrTitle = android.graphics.Color.parseColor("#461220")
                clrCheckbox = android.graphics.Color.parseColor("#E26189")
            }
            "Forest Sage" -> {
                clrTitle = android.graphics.Color.parseColor("#0E3025")
                clrCheckbox = android.graphics.Color.parseColor("#2E7D32")
            }
            "Slate Midnight" -> {
                clrTitle = android.graphics.Color.parseColor("#F1F5F9")
                clrCheckbox = android.graphics.Color.parseColor("#38BDF8")
            }
            "Lavender Dream" -> {
                clrTitle = android.graphics.Color.parseColor("#2A0F50")
                clrCheckbox = android.graphics.Color.parseColor("#7C3AED")
            }
        }

        rv.setTextColor(R.id.txt_task_title, clrTitle)
        rv.setInt(R.id.checkbox_click_area, "setColorFilter", clrCheckbox)
        // Make the item background transparent so the parent container's gradient shines through beautifully
        rv.setInt(R.id.widget_item_root, "setBackgroundColor", android.graphics.Color.TRANSPARENT)

        // Associate deep link values
        val fillInIntent = Intent().apply {
            putExtra("taskId", task.id)
            putExtra("action", "toggle_complete")
        }
        rv.setOnClickFillInIntent(R.id.checkbox_click_area, fillInIntent)

        val titleFillIn = Intent().apply {
            putExtra("targetTab", "Tasks")
        }
        rv.setOnClickFillInIntent(R.id.txt_task_title, titleFillIn)

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = if (position < taskList.size) taskList[position].id.toLong() else position.toLong()
    override fun hasStableIds(): Boolean = true
}
