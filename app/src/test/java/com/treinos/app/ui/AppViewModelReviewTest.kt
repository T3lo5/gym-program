package com.treinos.app.ui

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.treinos.app.data.WorkoutRepository
import com.treinos.app.data.local.AppDatabase
import com.treinos.app.data.local.ExerciseUsageEvent
import com.treinos.app.data.local.WorkoutDao
import com.treinos.app.data.local.WorkoutDayEntity
import com.treinos.app.data.local.WorkoutPlanEntity
import com.treinos.app.data.local.WorkoutPlanExerciseEntity
import com.treinos.app.data.local.WorkoutSessionEntity
import com.treinos.app.data.prefs.AppPreferences
import com.treinos.app.data.remote.BackendApi
import com.treinos.app.data.remote.CatalogResponseDto
import com.treinos.app.data.remote.GenerateJobAck
import com.treinos.app.data.remote.GenerateJobStatus
import com.treinos.app.data.remote.GeneratePlanRequest
import com.treinos.app.data.remote.HealthResponse
import com.treinos.app.data.remote.ReviewPlanRequest
import com.treinos.app.data.remote.ReviewPlanResponse
import com.treinos.app.data.remote.SyncDownloadDto
import com.treinos.app.data.remote.SyncRequestDto
import com.treinos.app.data.remote.SyncResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.temporal.ChronoUnit

/** H6-6: janela de histórico, reagendamento no aceite, descarte e pesos de uso. */
@RunWith(RobolectricTestRunner::class)
class AppViewModelReviewTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var dao: WorkoutDao
    private lateinit var preferences: AppPreferences
    private lateinit var viewModel: AppViewModel
    private lateinit var api: CapturingApi
    private val testDispatcher = UnconfinedTestDispatcher()

    private class CapturingApi : BackendApi {
        var lastReview: ReviewPlanRequest? = null
        override suspend fun health(): HealthResponse = throw UnsupportedOperationException()
        override suspend fun submitGeneration(request: GeneratePlanRequest): GenerateJobAck =
            throw UnsupportedOperationException()
        override suspend fun generationStatus(jobId: String): GenerateJobStatus =
            throw UnsupportedOperationException()
        override suspend fun cancelGeneration(jobId: String): GenerateJobStatus =
            throw UnsupportedOperationException()
        override suspend fun sync(request: SyncRequestDto): SyncResponseDto =
            throw UnsupportedOperationException()
        override suspend fun syncDownload(deviceId: String): SyncDownloadDto =
            throw UnsupportedOperationException()
        override suspend fun catalog(): CatalogResponseDto = throw UnsupportedOperationException()
        override suspend fun reviewPlan(request: ReviewPlanRequest): ReviewPlanResponse {
            lastReview = request
            return ReviewPlanResponse(workout = request.plan, changes = listOf("ok"), source = "local")
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.workoutDao()
        preferences = AppPreferences(context)
        preferences.deviceId = "device"
        api = CapturingApi()
        Dispatchers.setMain(testDispatcher)
        viewModel = AppViewModel.factory(
            context = context,
            repository = WorkoutRepository(dao, api, preferences),
            preferences = preferences,
        ).create(AppViewModel::class.java)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
    }

    /** Plano com 10 dias de uso: o histórico enviado cobre só esses 10 dias. */
    private fun seedPlan(createdAt: Long): Long = runBlocking {
        val planId = dao.insertPlan(
            WorkoutPlanEntity(
                name = "Principal",
                kind = "main",
                createdAt = createdAt,
                nextReviewAt = Instant.now().plus(14, ChronoUnit.DAYS).toString(),
                reviewAfterWeeks = 4,
            )
        )
        val dayId = dao.insertDay(
            WorkoutDayEntity(planId = planId, name = "A", weekday = null, isRestDay = false)
        )
        dao.insertPlanExercises(
            listOf(
                WorkoutPlanExerciseEntity(
                    dayId = dayId,
                    exerciseId = "squat",
                    exerciseName = "Agachamento",
                    sets = 3,
                )
            )
        )
        planId
    }

    private fun awaitReview() {
        runBlocking {
            withTimeoutOrNull(5_000) {
                viewModel.reviewChanges.first { it.isNotEmpty() }
            } ?: error("Revisão não respondeu (message=${viewModel.message.value})")
        }
    }

    private fun warmUp() = runBlocking {
        viewModel.activePlans.first { it.isNotEmpty() }
        viewModel.sessions.first()
        Unit
    }

    private fun waitForSessions(count: Int) = runBlocking {
        withTimeoutOrNull(5_000) { viewModel.sessions.first { it.size >= count } }
            ?: error("Sessões não carregadas para a janela de revisão")
        Unit
    }

    /** `observeActivePlans` combina três fluxos: espera o emit com exercícios. */
    private fun waitForPlanWithExercises() = runBlocking {
        withTimeoutOrNull(5_000) {
            viewModel.activePlans.first { plans ->
                plans.any { it.plan.kind == "main" && it.days.any { day -> day.exercises.isNotEmpty() } }
            }
        } ?: error("Plano principal sem exercícios carregados")
        Unit
    }

    @Test
    fun janela_de_historico_cobre_desde_o_inicio_do_plano() {
        val now = System.currentTimeMillis()
        val day = 24L * 60L * 60L * 1000L
        val planId = seedPlan(createdAt = now - 10 * day)
        runBlocking {
            dao.insertSession(
                WorkoutSessionEntity(
                    planId = planId,
                    status = "completed",
                    startedAt = now - 9 * day,
                )
            )
            dao.insertSession(
                WorkoutSessionEntity(
                    planId = planId,
                    status = "completed",
                    startedAt = now - 40 * day,
                )
            )
        }
        warmUp()
        waitForSessions(2)
        viewModel.reviewPlan()
        awaitReview()
        val request = api.lastReview
        assertNotNull(request)
        assertEquals(2, request!!.history.weeks)
        assertEquals(1, request.history.sessions.size)
        assertTrue(request.history.sessions.single().startedAt >= now - 10 * day)
    }

    @Test
    fun accept_reagenda_next_review_at() {
        val oldDate = Instant.now().minus(5, ChronoUnit.DAYS).toString()
        seedPlan(createdAt = System.currentTimeMillis())
        warmUp()
        viewModel.reviewPlan()
        awaitReview()
        runBlocking {
            withTimeoutOrNull(5_000) {
                viewModel.activePlans.first { plans ->
                    plans.any { it.plan.nextReviewAt != oldDate && it.plan.nextReviewAt != null }
                }
            } ?: error("Aceite não reagendou")
        }
        viewModel.acceptReview()
        val applied = context.getString(com.treinos.app.R.string.msg_review_applied)
        runBlocking {
            withTimeoutOrNull(5_000) { viewModel.message.first { it == applied } }
                ?: error("Revisão não aplicada (${viewModel.message.value})")
        }
        val threshold = Instant.now().plus(27, ChronoUnit.DAYS)
        val next = runBlocking {
            withTimeoutOrNull(5_000) {
                viewModel.activePlans.first { plans ->
                    plans.any { p ->
                        p.plan.kind == "main" &&
                            p.plan.nextReviewAt?.let { Instant.parse(it).isAfter(threshold) } == true
                    }
                }.first { p ->
                    p.plan.kind == "main" &&
                        p.plan.nextReviewAt?.let { Instant.parse(it).isAfter(threshold) } == true
                }.plan.nextReviewAt!!
            } ?: error("Aceite não reagendou para quatro semanas")
        }
        val nextInstant = Instant.parse(next)
        assertTrue(nextInstant.isAfter(threshold))
        assertNotEquals(oldDate, next)
    }

    @Test
    fun discard_mantem_prazo_original() {
        seedPlan(createdAt = System.currentTimeMillis())
        warmUp()
        val original = runBlocking {
            viewModel.activePlans.first { it.isNotEmpty() }
                .first { it.plan.kind == "main" }.plan.nextReviewAt!!
        }
        viewModel.reviewPlan()
        awaitReview()
        viewModel.discardReview()
        val plans = runBlocking { viewModel.activePlans.first { it.isNotEmpty() } }
        assertEquals(original, plans.first { it.plan.kind == "main" }.plan.nextReviewAt)
        assertTrue(viewModel.reviewChanges.value.isEmpty())
    }

    @Test
    fun exercise_weights_vao_no_request_quando_existem() {
        val planId = seedPlan(createdAt = System.currentTimeMillis())
        runBlocking {
            dao.insertUsageEvent(
                ExerciseUsageEvent(
                    exerciseId = "squat",
                    outcome = "completed",
                    occurredAt = System.currentTimeMillis(),
                    planId = planId,
                    dayId = null,
                    source = "generation",
                )
            )
        }
        warmUp()
        waitForPlanWithExercises()
        viewModel.reviewPlan()
        awaitReview()
        val weights = api.lastReview!!.exerciseWeights
        assertTrue(weights["squat"]!! > 0)
    }
}
