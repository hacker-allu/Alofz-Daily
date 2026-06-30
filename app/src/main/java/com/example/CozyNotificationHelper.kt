package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object CozyNotificationHelper {
    private const val CHANNEL_ID = "cozy_persistent_channel"
    private const val NOTIFICATION_ID = 8888

    fun playCustomSound(soundName: String, volume: Float) {
        Thread {
            try {
                val sampleRate = 44100
                
                val frequencies: DoubleArray
                val durationSec: Double
                val type: String
                
                when (soundName) {
                    "Soft Bell" -> {
                        frequencies = doubleArrayOf(880.0)
                        durationSec = 1.0
                        type = "bell"
                    }
                    "Digital Beep" -> {
                        frequencies = doubleArrayOf(1200.0, 1200.0, 1200.0)
                        durationSec = 0.15
                        type = "beep"
                    }
                    "Zen Bowl" -> {
                        frequencies = doubleArrayOf(300.0)
                        durationSec = 2.0
                        type = "bowl"
                    }
                    else -> { // Cozy Chime
                        frequencies = doubleArrayOf(659.25, 783.99, 987.77, 1046.50, 1318.51, 1567.98)
                        durationSec = 0.18
                        type = "chime"
                    }
                }
                
                val numSamples = (sampleRate * durationSec).toInt()
                val totalSamples = numSamples * frequencies.size
                val buffer = ShortArray(totalSamples)

                for (i in frequencies.indices) {
                    val freq = frequencies[i]
                    val start = i * numSamples
                    for (j in 0 until numSamples) {
                        val t = j.toDouble() / sampleRate
                        val envelope = when (type) {
                            "bell" -> Math.exp(-3.0 * t)
                            "beep" -> if (t < 0.05) t/0.05 else Math.exp(-15.0 * (t - 0.05))
                            "bowl" -> Math.exp(-1.5 * t)
                            else -> if (j < numSamples * 0.15) j.toDouble() / (numSamples * 0.15) else Math.exp(-5.0 * (j - numSamples * 0.15) / numSamples)
                        }
                        
                        val value = when (type) {
                            "bell" -> (Math.sin(2.0 * Math.PI * freq * t) + 0.5 * Math.sin(2.0 * Math.PI * freq * 2 * t)) * envelope
                            "beep" -> (if (Math.sin(2.0 * Math.PI * freq * t) > 0) 1.0 else -1.0) * envelope * 0.3
                            "bowl" -> (Math.sin(2.0 * Math.PI * freq * t) + 0.2 * Math.sin(2.0 * Math.PI * freq * 1.5 * t)) * envelope
                            else -> (Math.sin(2.0 * Math.PI * freq * t) + 0.4 * Math.sin(2.0 * Math.PI * (freq * 2) * t) + 0.2 * Math.sin(2.0 * Math.PI * (freq * 3) * t)) * envelope * 0.7
                        }
                        
                        buffer[start + j] = (value * volume * Short.MAX_VALUE * 0.45).toInt().toShort()
                    }
                }

                val audioTrack = android.media.AudioTrack(
                    android.media.AudioManager.STREAM_NOTIFICATION,
                    sampleRate,
                    android.media.AudioFormat.CHANNEL_OUT_MONO,
                    android.media.AudioFormat.ENCODING_PCM_16BIT,
                    buffer.size * 2,
                    android.media.AudioTrack.MODE_STATIC
                )
                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                Thread.sleep((durationSec * frequencies.size * 1000 + 100).toLong())
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    fun showPersistentNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create the notification channel on Oreo +
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Cozy Persistent Quick Bar",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keep Alofz Daily active in your notification drawer for quick access and tracking"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 1. Pending Intent for launching MainActivity normally
        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            context,
            8881,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 2. Pending Intent with action to open task dialog direct launcher
        val plusIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("openAddTaskDialog", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val plusPendingIntent = PendingIntent.getActivity(
            context,
            8882,
            plusIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteViews = android.widget.RemoteViews(context.packageName, R.layout.notification_custom)
        remoteViews.setOnClickPendingIntent(R.id.btn_quick_add, plusPendingIntent)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_add)
            .setCustomContentView(remoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true) // Makes it persistent and non-dismissible
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(mainPendingIntent)
            .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
