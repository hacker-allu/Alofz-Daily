package com.example.data

import android.content.Context
import android.provider.CalendarContract
import java.util.Calendar

class DeviceCalendarSync(private val context: Context) {

    fun syncEvents(): List<Event> {
        val eventsList = mutableListOf<Event>()
        
        // Ensure permission is granted before calling this method
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return eventsList
        }

        val projection = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.ALL_DAY
        )

        // Sync events from 1 month ago to 6 months in future
        val now = Calendar.getInstance()
        now.add(Calendar.MONTH, -1)
        val startTime = now.timeInMillis
        
        now.add(Calendar.MONTH, 7)
        val endTime = now.timeInMillis

        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val selectionArgs = arrayOf(startTime.toString(), endTime.toString())

        val cursor = context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${CalendarContract.Events.DTSTART} ASC"
        )

        cursor?.use {
            val titleIdx = it.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
            val startIdx = it.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
            val endIdx = it.getColumnIndexOrThrow(CalendarContract.Events.DTEND)
            val locationIdx = it.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION)
            val descIdx = it.getColumnIndexOrThrow(CalendarContract.Events.DESCRIPTION)
            val allDayIdx = it.getColumnIndexOrThrow(CalendarContract.Events.ALL_DAY)

            val outDateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val outTimeFormat = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())

            while (it.moveToNext()) {
                val title = it.getString(titleIdx) ?: "Untitled Event"
                val startMillis = it.getLong(startIdx)
                val endMillis = it.getLong(endIdx)
                val location = it.getString(locationIdx) ?: ""
                val desc = it.getString(descIdx) ?: "Imported from Device Calendar"
                val isAllDay = it.getInt(allDayIdx) == 1

                val startDateObj = java.util.Date(startMillis)
                val eventDateStr = outDateFormat.format(startDateObj)
                
                val timeTextStr = if (isAllDay) "All Day" else outTimeFormat.format(startDateObj)
                
                val durationMins = if (!isAllDay && endMillis > startMillis) {
                    ((endMillis - startMillis) / (1000 * 60)).toInt()
                } else {
                    60
                }

                eventsList.add(
                    Event(
                        title = title,
                        eventDate = eventDateStr,
                        timeText = timeTextStr,
                        durationMinutes = durationMins,
                        location = location,
                        note = desc,
                        iconEmoji = "📅",
                        colorHex = "#4285F4"
                    )
                )
            }
        }
        
        return eventsList
    }
}
