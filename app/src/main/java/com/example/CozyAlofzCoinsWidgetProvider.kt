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
import java.text.DecimalFormat

class CozyAlofzCoinsWidgetProvider : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
    }

    private suspend fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.cozy_alofz_coins_widget)

        // Read selected theme
        val prefs = context.getSharedPreferences("alofz_preferences", Context.MODE_PRIVATE)
        val selectedTheme = prefs.getString("widget_ledger_theme", "Modern Card") ?: "Modern Card"
        val selectedColor = prefs.getString("widget_ledger_color", "Ocean Blue") ?: "Ocean Blue"

        var bgRes = R.drawable.widget_bg_coins
        var clrTitle = android.graphics.Color.parseColor("#1B5E20")
        var clrBalance = android.graphics.Color.parseColor("#1B5E20")
        var clrIncome = android.graphics.Color.parseColor("#2E7D32")
        var clrExpense = android.graphics.Color.parseColor("#C62828")
        var clrTint = android.graphics.Color.parseColor("#FFFFFF") // default no tint

        // 1. Select Shape Theme
        when (selectedTheme) {
            "Modern Card" -> bgRes = R.drawable.widget_bg_coins
            "Unshaped Cloud" -> bgRes = R.drawable.widget_bg_theme_unshaped_cloud
            "Glassmorphic" -> bgRes = R.drawable.widget_bg_theme_glassmorphic
            else -> bgRes = R.drawable.widget_bg_coins
        }

        // 2. Select Color Palette
        when (selectedColor) {
            "Ocean Blue" -> {
                clrTint = android.graphics.Color.parseColor("#E3F2FD")
                clrTitle = android.graphics.Color.parseColor("#0D47A1")
                clrBalance = android.graphics.Color.parseColor("#0D47A1")
                clrIncome = android.graphics.Color.parseColor("#1B5E20")
                clrExpense = android.graphics.Color.parseColor("#B71C1C")
            }
            "Emerald Mint" -> {
                clrTint = android.graphics.Color.parseColor("#E8F5E9")
                clrTitle = android.graphics.Color.parseColor("#1B4D3E")
                clrBalance = android.graphics.Color.parseColor("#1B4D3E")
                clrIncome = android.graphics.Color.parseColor("#2E7D32")
                clrExpense = android.graphics.Color.parseColor("#C62828")
            }
            "Rose Gold" -> {
                clrTint = android.graphics.Color.parseColor("#FFF0F5")
                clrTitle = android.graphics.Color.parseColor("#5B1B30")
                clrBalance = android.graphics.Color.parseColor("#5B1B30")
                clrIncome = android.graphics.Color.parseColor("#4A148C")
                clrExpense = android.graphics.Color.parseColor("#C2185B")
            }
            "Midnight Slate" -> {
                clrTint = android.graphics.Color.parseColor("#1E293B")
                clrTitle = android.graphics.Color.parseColor("#E2E8F0")
                clrBalance = android.graphics.Color.parseColor("#F8FAFC")
                clrIncome = android.graphics.Color.parseColor("#4ADE80")
                clrExpense = android.graphics.Color.parseColor("#F87171")
            }
            "Lavender Dream" -> {
                clrTint = android.graphics.Color.parseColor("#F3E5F5")
                clrTitle = android.graphics.Color.parseColor("#3D1B78")
                clrBalance = android.graphics.Color.parseColor("#3D1B78")
                clrIncome = android.graphics.Color.parseColor("#6A1B9A")
                clrExpense = android.graphics.Color.parseColor("#C2185B")
            }
            "Paper Light" -> {
                clrTint = android.graphics.Color.parseColor("#FDFBF7")
                clrTitle = android.graphics.Color.parseColor("#5D4037")
                clrBalance = android.graphics.Color.parseColor("#3E2723")
                clrIncome = android.graphics.Color.parseColor("#2E7D32")
                clrExpense = android.graphics.Color.parseColor("#C62828")
            }
        }

        views.setImageViewResource(R.id.widget_bg_image, bgRes)
        views.setInt(R.id.widget_bg_image, "setColorFilter", clrTint)
        views.setInt(R.id.widget_root, "setBackgroundResource", 0)

        views.setTextColor(R.id.widget_title, clrTitle)
        views.setTextColor(R.id.widget_balance, clrBalance)

        // Set click behavior - general content area click opens App's standard Ledger screen
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Money")
        }
        val pendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 100, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        // Setup Direct Income Button Click PendingIntent
        val incomeIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Money")
            putExtra("ledgerAction", "add_income")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val incomePendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 100 + 1, incomeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_add_income, incomePendingIntent)

        // Setup Direct Expense Button Click PendingIntent
        val expenseIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Money")
            putExtra("ledgerAction", "add_expense")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val expensePendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 100 + 2, expenseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_add_expense, expensePendingIntent)

        try {
            val db = AppDatabase.getDatabase(context)
            val txs = db.transactionDao().getAllTransactionsDirect()

            val totalIn = txs.filter { it.isIncome }.sumOf { it.amount }
            val totalOut = txs.filter { !it.isIncome }.sumOf { it.amount }
            val balance = totalIn - totalOut

            val df = DecimalFormat("₹#,##0.00")

            views.setTextViewText(R.id.widget_balance, df.format(balance))
            views.setTextViewText(R.id.widget_income, "In: +${df.format(totalIn)}")
            views.setTextViewText(R.id.widget_expense, "Out: -${df.format(totalOut)}")
            views.setTextColor(R.id.widget_income, clrIncome)
            views.setTextColor(R.id.widget_expense, clrExpense)
        } catch (e: Exception) {
            views.setTextViewText(R.id.widget_balance, "Alofz Tracker 💰")
        } finally {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val coinIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzCoinsWidgetProvider::class.java))
            if (coinIds.isNotEmpty()) {
                val intent = Intent(context, CozyAlofzCoinsWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, coinIds)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
