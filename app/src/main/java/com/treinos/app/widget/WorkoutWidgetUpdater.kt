package com.treinos.app.widget

import android.content.Context

/** H8-1: força refresh do widget após mutações de plano/sessão. */
object WorkoutWidgetUpdater {
    suspend fun refresh(context: Context) {
        TodayWidget.refreshAll(context)
    }
}
