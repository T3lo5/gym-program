package com.treinos.app.ui.gamification

import com.treinos.app.data.local.SessionWithExercises
import com.treinos.app.ui.history.STATUS_COMPLETED
import com.treinos.app.ui.history.buildStreak
import com.treinos.app.ui.history.sessionDay
import com.treinos.app.ui.progression.PersonalRecord
import com.treinos.app.ui.progression.personalRecord
import java.time.LocalDate
import java.time.ZoneId

/**
 * H6-8: gamificação — nível, XP e badges derivados dos dados existentes
 * (sessões concluídas, streak e recordes pessoais). Leitura pura, sem Android,
 * sem Room, sem rede, sem persistência de estado.
 */

data class GamificationLevel(
    val level: Int,
    val name: String,
    val xpRequired: Int,
    val color: Int,
)

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val xpReward: Int,
    val color: Int,
    val unlocked: Boolean,
    val unlockedAt: Long?,
    val progressCurrent: Int = if (unlocked) 1 else 0,
    val progressTarget: Int = 1,
)

data class UserGamificationState(
    val level: Int,
    val xp: Int,
    val xpToNext: Int,
    val badges: List<Badge>,
    val totalSessions: Int,
    val currentStreak: Int,
    val totalPrs: Int,
    val levelTitle: String = "Iniciante",
)

private const val XP_PER_SESSION = 50

private const val LEVEL_1_NAME = "Iniciante"
private const val LEVEL_2_NAME = "Constante"
private const val LEVEL_3_NAME = "Dedicado"
private const val LEVEL_4_NAME = "Avançado"
private const val LEVEL_5_NAME = "Mestre"

private val LEVELS = listOf(
    GamificationLevel(1, LEVEL_1_NAME, 0, 0xFF00C853.toInt()),
    GamificationLevel(2, LEVEL_2_NAME, 100, 0xFF00BFA5.toInt()),
    GamificationLevel(3, LEVEL_3_NAME, 300, 0xFF3D5AFE.toInt()),
    GamificationLevel(4, LEVEL_4_NAME, 600, 0xFF7C4DFF.toInt()),
    GamificationLevel(5, LEVEL_5_NAME, 1000, 0xFFFF6F00.toInt()),
)

/** Catálogo de badges: ícones específicos, sem repetir coração da aba Progresso. */
private val BADGE_CATALOG = listOf(
    Badge(
        id = "primeiro_treino",
        title = "Primeiro treino",
        description = "Complete sua primeira sessão.",
        icon = "fitness_center",
        xpReward = 50,
        color = 0xFF00C853.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 1,
    ),
    Badge(
        id = "semana_de_ouro",
        title = "Semana de ouro",
        description = "Complete 7 sessões.",
        icon = "emoji_events",
        xpReward = 100,
        color = 0xFFFF6F00.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 7,
    ),
    Badge(
        id = "marcador_cem",
        title = "Marcador cem",
        description = "Complete 100 sessões.",
        icon = "military_tech",
        xpReward = 500,
        color = 0xFF7C4DFF.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 100,
    ),
    Badge(
        id = "estreia_de_streak",
        title = "Estreia de streak",
        description = "Mantenha uma sequência de 3 dias com qualquer atividade.",
        icon = "local_fire_department",
        xpReward = 75,
        color = 0xFFFF6D00.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 3,
    ),
    Badge(
        id = "semana_ininterrupta",
        title = "Semana ininterrupta",
        description = "Mantenha uma sequência de 7 dias com qualquer atividade.",
        icon = "whatshot",
        xpReward = 150,
        color = 0xFFE65100.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 7,
    ),
    Badge(
        id = "primeiro_recorde",
        title = "Primeiro recorde",
        description = "Bata seu primeiro recorde pessoal.",
        icon = "workspace_premium",
        xpReward = 100,
        color = 0xFF3D5AFE.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 1,
    ),
    Badge(
        id = "colecionador_de_recordes",
        title = "Colecionador de recordes",
        description = "Bata 5 recordes pessoais.",
        icon = "auto_awesome",
        xpReward = 200,
        color = 0xFFFFAB00.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 5,
    ),
    Badge(
        id = "maratonista_modalidade",
        title = "Maratonista de modalidade",
        description = "Treine nas três modalidades (força, corrida, mobilidade).",
        icon = "bolt",
        xpReward = 150,
        color = 0xFF00C853.toInt(),
        unlocked = false,
        unlockedAt = null,
        progressTarget = 3,
    ),
)

private val MODALITY_STRENGTH = "strength"
private val MODALITY_RUN = "run"
private val MODALITY_MOBILITY = "mobility"

fun xpRequiredForLevel(level: Int): Int {
    if (level <= 1) return 0
    return 50 * (level - 1) * level
}

fun levelForXp(xp: Int): Int {
    var level = 1
    for (l in LEVELS) {
        if (xp >= l.xpRequired) level = l.level
    }
    return level.coerceAtMost(LEVELS.lastOrNull()?.level ?: level)
}

fun levelName(level: Int): String = LEVELS.firstOrNull { it.level == level }?.name ?: LEVEL_1_NAME

fun levelColor(level: Int): Int = LEVELS.firstOrNull { it.level == level }?.color ?: LEVELS.first().color

private fun sessionDate(session: SessionWithExercises): LocalDate = sessionDay(session)

private fun completedModalities(sessions: List<SessionWithExercises>): Set<String> =
    sessions
        .filter { it.session.status == STATUS_COMPLETED }
        .map { it.session.modality }
        .toSet()

private fun personalRecordsChronological(
    sessions: List<SessionWithExercises>,
): List<PersonalRecord> {
    val ids = linkedSetOf<String>()
    sessions.forEach { session ->
        session.exercises.forEach { exercise -> ids.add(exercise.exercise.exerciseId) }
    }
    return ids.mapNotNull { id -> personalRecord(sessions, id) }
        .filter { it.achievedAtMillis != null }
        .sortedBy { it.achievedAtMillis }
}

private fun firstByModality(completed: List<SessionWithExercises>): Map<String, Long> = completed
    .sortedBy { it.session.startedAt }
    .groupBy { it.session.modality }
    .mapValues { (_, sessions) -> sessions.first().session.startedAt }

private fun firstSessionStartedOn(
    completed: List<SessionWithExercises>,
    date: LocalDate,
): Long? = completed
    .filter { sessionDate(it) == date }
    .minByOrNull { it.session.startedAt }
    ?.session?.startedAt

fun computeGamificationState(
    sessions: List<SessionWithExercises>,
    streak: com.treinos.app.ui.history.StreakSummary,
    today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
): UserGamificationState {
    val completed = sessions.filter { it.session.status == STATUS_COMPLETED }
    val totalSessions = completed.size
    val modalities = completedModalities(completed)
    val chronological = completed.sortedBy { it.session.startedAt }
    val prs = personalRecordsChronological(sessions)
    val totalPrs = prs.size
    val modalityFirsts = firstByModality(completed)

    fun unlockedAtFor(badgeId: String): Long? = when (badgeId) {
        "primeiro_treino" -> chronological.getOrNull(0)?.session?.startedAt
        "semana_de_ouro" -> chronological.getOrNull(6)?.session?.startedAt
        "marcador_cem" -> chronological.getOrNull(99)?.session?.startedAt
        "estreia_de_streak" -> streak.lastCompletedDate
            ?.minusDays(2)
            ?.let { firstSessionStartedOn(completed, it) }
        "semana_ininterrupta" -> streak.lastCompletedDate
            ?.minusDays(6)
            ?.let { firstSessionStartedOn(completed, it) }
        "primeiro_recorde" -> prs.getOrNull(0)?.achievedAtMillis
        "colecionador_de_recordes" -> prs.getOrNull(4)?.achievedAtMillis
        "maratonista_modalidade" -> listOf(MODALITY_STRENGTH, MODALITY_RUN, MODALITY_MOBILITY)
            .mapNotNull { modalityFirsts[it] }
            .maxOrNull()
        else -> null
    }

    fun progressFor(badgeId: String): Pair<Int, Int> = when (badgeId) {
        "primeiro_treino" -> minOf(totalSessions, 1) to 1
        "semana_de_ouro" -> minOf(totalSessions, 7) to 7
        "marcador_cem" -> minOf(totalSessions, 100) to 100
        "estreia_de_streak" -> minOf(streak.currentDays, 3) to 3
        "semana_ininterrupta" -> minOf(streak.currentDays, 7) to 7
        "primeiro_recorde" -> minOf(totalPrs, 1) to 1
        "colecionador_de_recordes" -> minOf(totalPrs, 5) to 5
        "maratonista_modalidade" -> {
            val count = listOf(MODALITY_STRENGTH, MODALITY_RUN, MODALITY_MOBILITY)
                .count { modalities.contains(it) }
            count to 3
        }
        else -> 0 to 1
    }

    val badges = BADGE_CATALOG.map { badge ->
        val (progressCurrent, progressTarget) = progressFor(badge.id)
        val unlocked = progressCurrent >= progressTarget
        val unlockedAt = if (unlocked) {
            unlockedAtFor(badge.id) ?: chronological.firstOrNull()?.session?.startedAt
        } else null
        badge.copy(
            unlocked = unlocked,
            unlockedAt = unlockedAt,
            progressCurrent = progressCurrent,
            progressTarget = progressTarget,
        )
    }

    // XP = sessões + soma de XP dos badges desbloqueados (fonte única, consistente).
    val badgeXp = badges.filter { it.unlocked }.sumOf { it.xpReward }
    val xp = totalSessions * XP_PER_SESSION + badgeXp
    val level = levelForXp(xp)
    val xpRequiredForCurrent = xpRequiredForLevel(level)
    val xpRequiredForNext = xpRequiredForLevel(level + 1)
    val xpInLevel = (xp - xpRequiredForCurrent).coerceAtLeast(0)
    val xpToNext = if (xpRequiredForNext <= xpRequiredForCurrent) 0 else (xpRequiredForNext - xp).coerceAtLeast(0)

    return UserGamificationState(
        level = level,
        xp = xp,
        xpToNext = xpToNext,
        badges = badges.sortedWith(compareBy<Badge> { !it.unlocked }.thenBy { it.progressTarget - it.progressCurrent }),
        totalSessions = totalSessions,
        currentStreak = streak.currentDays,
        totalPrs = totalPrs,
        levelTitle = levelName(level),
    )
}
