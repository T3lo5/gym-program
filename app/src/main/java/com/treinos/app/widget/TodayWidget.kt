package com.treinos.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.treinos.app.R
import com.treinos.app.TreinosApplication
import com.treinos.app.ui.MainActivity
import java.time.LocalDate

/**
 * H8-1: widget "Próximo treino" (2x1).
 * CTA para abrir o treino do dia, retomar sessão em andamento,
 * ou fallback de treino rápido / descanso.
 */
class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as TreinosApplication).container.repository
        val active = repository.getActiveMainPlanSnapshot()
        val inProgress = repository.getLatestInProgressSession()
        val content = resolveWidgetContent(
            inProgressSession = inProgress,
            activePlan = active,
            weekday = LocalDate.now().dayOfWeek.value,
        )

        provideContent {
            WidgetBody(
                context = context,
                content = content,
            )
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            TodayWidget().updateAll(context)
        }
    }
}

@Composable
private fun WidgetBody(context: Context, content: WidgetContent) {
    val labels = labelsFor(context, content)
    val intent = actionIntent(context, content)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF1A1A18)))
            .padding(12.dp)
            .clickable(actionStartActivity(intent)),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = labels.title,
            style = TextStyle(
                color = ColorProvider(Color(0xFFF2F2EF)),
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = labels.subtitle,
            style = TextStyle(color = ColorProvider(Color(0xFFB8B8B2))),
            maxLines = 2,
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = labels.cta,
                style = TextStyle(
                    color = ColorProvider(Color(0xFFE8E86A)),
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

private data class WidgetLabels(val title: String, val subtitle: String, val cta: String)

private fun labelsFor(context: Context, content: WidgetContent): WidgetLabels = when (content) {
    is WidgetContent.Next -> WidgetLabels(
        title = content.dayName,
        subtitle = detailLine(context, content.exerciseCount),
        cta = context.getString(R.string.widget_cta_start),
    )
    is WidgetContent.Resume -> WidgetLabels(
        title = content.sessionTitle,
        subtitle = context.getString(R.string.widget_resume_subtitle),
        cta = context.getString(R.string.widget_cta_resume),
    )
    WidgetContent.Rest -> WidgetLabels(
        title = context.getString(R.string.widget_rest_title),
        subtitle = context.getString(R.string.widget_rest_subtitle),
        cta = context.getString(R.string.widget_cta_open),
    )
    WidgetContent.QuickWorkout -> WidgetLabels(
        title = context.getString(R.string.widget_quick_title),
        subtitle = context.getString(R.string.widget_quick_subtitle),
        cta = context.getString(R.string.widget_cta_quick),
    )
}

private fun detailLine(context: Context, exerciseCount: Int): String {
    if (exerciseCount <= 0) return context.getString(R.string.widget_quick_subtitle)
    return context.resources.getQuantityString(R.plurals.widget_exercise_count, exerciseCount, exerciseCount)
}

private fun actionIntent(context: Context, content: WidgetContent): Intent {
    return Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        when (content) {
            is WidgetContent.Next -> putExtra(MainActivity.EXTRA_START_DAY_ID, content.dayId)
            WidgetContent.QuickWorkout -> putExtra(MainActivity.EXTRA_OPEN_GENERATE, true)
            is WidgetContent.Resume -> putExtra(MainActivity.EXTRA_RESUME_SESSION, true)
            WidgetContent.Rest -> { /* apenas abre o app */ }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}
