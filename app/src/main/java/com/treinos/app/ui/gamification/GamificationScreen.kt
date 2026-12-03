package com.treinos.app.ui.gamification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.treinos.app.R
import com.treinos.app.ui.components.ScreenTopBar
import com.treinos.app.ui.components.SectionTitle

private fun badgeIcon(id: String): ImageVector = when (id) {
    "primeiro_treino" -> Icons.Default.CheckCircle
    "semana_de_ouro" -> Icons.Default.Star
    "marcador_cem" -> Icons.Default.Star
    "estreia_de_streak" -> Icons.Default.Warning
    "semana_ininterrupta" -> Icons.Default.DateRange
    "primeiro_recorde" -> Icons.Default.ThumbUp
    "colecionador_de_recordes" -> Icons.Default.Star
    "maratonista_modalidade" -> Icons.Default.CheckCircle
    else -> Icons.Default.Star
}

private fun Int.toColor(): Color = Color(this)

@Composable
fun GamificationScreen(
    state: UserGamificationState,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ScreenTopBar(
                title = stringResource(R.string.screen_gamification_title),
                onBack = onBack,
                showBack = true,
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = state.levelTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nível ${state.level} — ${state.levelTitle}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        val nextXp = state.xp + state.xpToNext
                        Text(
                            text = "${state.xp} / $nextXp XP",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val levelFloor = xpRequiredForLevel(state.level)
                    val levelCeil = levelFloor + (state.xp - levelFloor) + state.xpToNext
                    val inLevel = (state.xp - levelFloor).coerceAtLeast(0)
                    val span = (levelCeil - levelFloor).coerceAtLeast(1)
                    val progress = if (state.xpToNext <= 0) 1f else (inLevel.toFloat() / span.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.xpToNext > 0) "Faltam ${state.xpToNext} XP para o próximo nível"
                        else "Nível máximo alcançado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionTitle(text = stringResource(R.string.section_badges))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.metric_sessoes),
                    value = state.totalSessions.toString(),
                    color = MaterialTheme.colorScheme.primary,
                )
                MetricChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.metric_streak),
                    value = state.currentStreak.toString(),
                    color = MaterialTheme.colorScheme.secondary,
                )
                MetricChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.metric_recordes),
                    value = state.totalPrs.toString(),
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                for (badge in state.badges) {
                    BadgeRow(badge = badge)
                }
            }

            if (state.badges.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.msg_no_badges_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChip(modifier: Modifier = Modifier, label: String, value: String, color: Color) {
    Card(modifier = modifier.padding(vertical = 4.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
        }
    }
}

@Composable
private fun BadgeRow(badge: Badge) {
    val unlocked = badge.unlocked
    val badgeColor = Color(badge.color)
    val container = if (unlocked) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (unlocked) BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)) else null
    val contentAlpha = if (unlocked) 1f else 0.45f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .alpha(contentAlpha),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (unlocked) badgeIcon(badge.id) else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (unlocked) badgeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (unlocked) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = badge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                if (badge.progressTarget > 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val p = (badge.progressCurrent.toFloat() / badge.progressTarget.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (unlocked) "+${badge.xpReward} XP" else "${badge.progressCurrent}/${badge.progressTarget}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (unlocked) badgeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!unlocked && badge.progressTarget > 1) {
                    Text(
                        text = "+${badge.xpReward} XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
