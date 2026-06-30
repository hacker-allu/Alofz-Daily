package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.data.AppDatabase
import com.example.data.Event
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CozyAlofzCalendarWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return CozyAlofzCalendarWidgetFactory(applicationContext)
    }
}

class CozyAlofzCalendarWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private val headers = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private var daysList: List<String> = emptyList()
    private var eventsList: List<Event> = emptyList()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runBlocking(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                eventsList = db.eventDao().getAllEventsDirect()
            } catch (e: Exception) {
                eventsList = emptyList()
            }
        }

        val buildList = mutableListOf<String>()
        val tempCal = Calendar.getInstance()
        tempCal.set(Calendar.DAY_OF_MONTH, 1)
        
        // 1-based index (Sunday=1, Monday=2)
        val dayOfWeekIndex = tempCal.get(Calendar.DAY_OF_WEEK)
        // Offset to align starting day with Monday:
        // Sunday=1 -> offset=6
        // Monday=2 -> offset=0
        // Tuesday=3 -> offset=1
        // ...
        val offset = if (dayOfWeekIndex == Calendar.SUNDAY) 6 else dayOfWeekIndex - 2
        
        for (i in 0 until offset) {
            buildList.add("")
        }

        val maxDays = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..maxDays) {
            buildList.add(day.toString())
        }

        daysList = buildList
    }

    override fun onDestroy() {}

    override fun getCount(): Int {
        return headers.size + daysList.size
    }

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_calendar_cell)

        if (position < headers.size) {
            // Day titles header row
            views.setTextViewText(R.id.cell_day_text, headers[position])
            views.setTextColor(R.id.cell_day_text, Color.parseColor("#7E57C2"))
            views.setInt(R.id.cell_day_text, "setBackgroundResource", 0)
        } else {
            val dayIndex = position - headers.size
            val dayStr = daysList[dayIndex]
            views.setTextViewText(R.id.cell_day_text, dayStr)
            views.setTextColor(R.id.cell_day_text, Color.parseColor("#37474F"))
            views.setInt(R.id.cell_day_text, "setBackgroundResource", 0)

            if (dayStr.isNotEmpty()) {
                val dayInt = dayStr.toInt()
                val targetCal = Calendar.getInstance()
                targetCal.set(Calendar.DAY_OF_MONTH, dayInt)
                val searchDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(targetCal.time)

                // Highlighting if standard events are scheduled on that day
                val hasEvent = eventsList.any { it.eventDate == searchDateStr }
                if (hasEvent) {
                    views.setInt(R.id.cell_day_text, "setBackgroundResource", R.drawable.widget_cell_event_bg)
                    views.setTextColor(R.id.cell_day_text, Color.parseColor("#4A148C"))
                }
            }
        }

        // Deep links click template fillInIntent
        val fillInIntent = Intent().apply {
            putExtra("targetTab", "Calendar")
        }
        views.setOnClickFillInIntent(R.id.cell_day_text, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
