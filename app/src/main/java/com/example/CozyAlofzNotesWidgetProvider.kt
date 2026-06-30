package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class CozyAlofzNotesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    updateWidget(context, appWidgetManager, appWidgetId)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private suspend fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.cozy_alofz_notes_widget)

        // Set click behavior to open the app (specifically the Notes tab inside MainActivity)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Notes")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 2, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        // Initial default text before DB results load
        views.setTextViewText(R.id.widget_note_text_1, "Always stay happy and design beautifully every moment 🌸")
        views.setTextViewText(R.id.widget_note_text_2, "Alofz secrets coordinates: bunny treats are hidden under the sofa!")

        try {
            val db = AppDatabase.getDatabase(context)
            val allNotes = db.noteDao().getAllNotesDirect()

            if (allNotes.isNotEmpty()) {
                views.setTextViewText(R.id.widget_note_text_1, allNotes[0].content)
                if (allNotes.size > 1) {
                    views.setTextViewText(R.id.widget_note_text_2, allNotes[1].content)
                } else {
                    views.setTextViewText(R.id.widget_note_text_2, "Create another note to pin it here on your corkboard! 🌸")
                }
            }
        } catch (e: Exception) {
            // Keep default texts if failed
        } finally {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val noteIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzNotesWidgetProvider::class.java))
            if (noteIds.isNotEmpty()) {
                val intent = Intent(context, CozyAlofzNotesWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, noteIds)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
