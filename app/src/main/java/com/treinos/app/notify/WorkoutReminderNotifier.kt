package com.treinos.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.treinos.app.R
import com.treinos.app.ui.MainActivity

/**
 * Lembrete local de treino do dia (H7-NEW). Sem nuvem, sem push: só dispara
 * quando o worker local vê que existe treino planejado para o weekday atual.
 */
class WorkoutReminderNotifier(private val context: Context) {
    private val appContext = context.applicationContext

    fun show(dayNames: List<String>): Boolean {
        if (!canPost()) return false
        ensureChannel()

        val title = appContext.getString(R.string.notification_workout_reminder_title)
        val body = if (dayNames.isEmpty()) {
            appContext.getString(R.string.notification_workout_reminder_default)
        } else {
            appContext.getString(
                R.string.notification_workout_reminder_body,
                dayNames.joinToString(" · ")
            )
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_rest)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openIntent())
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun canPost(): Boolean {
        if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notification_workout_reminder_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = appContext.getString(R.string.notification_workout_reminder_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    private fun openIntent(): PendingIntent = PendingIntent.getActivity(
        appContext,
        REQUEST_CODE_OPEN,
        Intent(appContext, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        ),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val CHANNEL_ID = "workout_reminder"
        const val NOTIFICATION_ID = 3001
        const val REQUEST_CODE_OPEN = 31
    }
}
