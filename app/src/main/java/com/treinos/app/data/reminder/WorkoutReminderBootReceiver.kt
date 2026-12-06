package com.treinos.app.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.treinos.app.data.prefs.AppPreferences

/** Reagenda o lembrete após reboot/atualização do app. */
class WorkoutReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }
        val prefs = AppPreferences(context.applicationContext)
        WorkoutReminderScheduler.sync(context.applicationContext, prefs)
    }
}
