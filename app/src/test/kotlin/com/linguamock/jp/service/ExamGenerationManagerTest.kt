package com.linguamock.jp.service

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.local.ExamRepository
import com.linguamock.jp.data.local.LinguaMockDatabase
import com.linguamock.jp.data.security.SettingsRepository
import com.linguamock.jp.domain.engine.UnitBlueprint
import com.linguamock.jp.domain.gateway.ConnectionCheckResult
import com.linguamock.jp.domain.gateway.ExamGenerationGateway
import com.linguamock.jp.domain.gateway.ExamNotifier
import com.linguamock.jp.domain.gateway.GenerationProgress
import com.linguamock.jp.domain.gateway.RemoteModelDescriptor
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.ExamMode
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.QuestionOption
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExamGenerationManagerTest {
    private lateinit var database: LinguaMockDatabase
    private lateinit var repository: ExamRepository
    private lateinit var managerScope: CoroutineScope

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, LinguaMockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ExamRepository(database.examSessionDao())
        managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        managerScope.cancel()
        database.close()
    }

    @Test
    fun startInitialGeneration_runsForegroundServicePersistsAndWaitsForStart() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val gate = CompletableDeferred<Unit>()
        var gatewayCalls = 0
        val fakeGateway = object : ExamGenerationGateway {
            override suspend fun testConnection(): ConnectionCheckResult =
                ConnectionCheckResult.Success(1, true, true, listOf("test"))

            override suspend fun listAvailableModels(): List<RemoteModelDescriptor> = emptyList()

            override fun generateUnitStream(
                sessionId: String,
                blueprint: UnitBlueprint,
                difficultyTier: DifficultyTier,
                startingQuestionNumber: Int,
                avoidTopics: List<String>,
                onUnitPartialReady: suspend (List<ExamQuestion>) -> Unit
            ): Flow<GenerationProgress> = flow {
                gatewayCalls++
                emit(GenerationProgress("作成中", "問題を生成しています", 30))
                gate.await()
                val generated = listOf(sampleReadingQuestion())
                onUnitPartialReady(generated)
                emit(GenerationProgress("準備完了", "スタートボタンを押してください", 100, readyForStart = true))
            }

            override suspend fun synthesizeListeningAudioForQuestion(
                sessionId: String,
                question: ExamQuestion
            ): ExamQuestion = question

            override suspend fun regenerateQuestionSet(
                sessionId: String,
                targetPart: ToeicPart,
                difficultyTier: DifficultyTier,
                existingGroupQuestions: List<ExamQuestion>,
                avoidTopics: List<String>
            ): List<ExamQuestion> = existingGroupQuestions
        }

        val fgStarts = mutableListOf<Int>()
        var fgStops = 0
        val fakeFg = object : GenerationForegroundController {
            override fun startOrUpdate(stepTitle: String, detail: String, percent: Int) {
                fgStarts += percent
            }

            override fun stop() {
                fgStops++
            }
        }
        var readyAlerts = 0
        val fakeNotifier = object : ExamNotifier {
            override fun createChannels() = Unit
            override fun showGenerationProgress(stepTitle: String, detail: String, percent: Int) = Unit
            override fun showGenerationReady(title: String, detail: String) {
                readyAlerts++
            }
            override fun showListeningPlayback(partLabel: String, detailLabel: String, isPlaying: Boolean) = Unit
            override fun showPausedSession(sessionTitle: String) = Unit
            override fun showExamCompleted(totalScore: Int, listeningScore: Int, readingScore: Int) = Unit
            override fun showNotificationPreview(): Boolean = true
            override fun clearOngoingExamNotifications() = Unit
        }

        val manager = ExamGenerationManager(
            examRepository = repository,
            gateway = fakeGateway,
            cacheManager = AudioCacheManager(context),
            settingsRepository = SettingsRepository(context),
            examNotifier = fakeNotifier,
            foregroundController = fakeFg,
            scope = managerScope
        )
        val initial = ExamSessionState(
            sessionId = "bg_session_1",
            title = "Part 5",
            mode = ExamMode.PART_PRACTICE,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
            stage = ExamStage.GENERATING_L_U1,
            practicePart = ToeicPart.PART_5
        )
        repository.saveSession(initial)

        manager.startInitialGeneration(initial)
        manager.startInitialGeneration(initial) // Idempotent while running
        awaitUntil { gatewayCalls == 1 }
        assertEquals(1, gatewayCalls)
        assertTrue(fgStarts.isNotEmpty())

        gate.complete(Unit)

        val status = manager.observeStatus("bg_session_1").first { it.pendingStartStage != null }
        assertEquals(ExamStage.READING_U1, status.pendingStartStage)
        assertEquals(1, readyAlerts)
        assertTrue(fgStops >= 1)

        val persisted = repository.getSession("bg_session_1")
        assertEquals(ExamStage.GENERATING_L_U1, persisted?.stage)
        assertEquals(1, persisted?.readingUnit1?.size)
    }

    private suspend fun awaitUntil(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        withTimeout(timeoutMs) {
            while (!condition()) {
                delay(10)
            }
        }
    }

    private fun sampleReadingQuestion(): ExamQuestion = ExamQuestion(
        questionId = "r1",
        setGroupId = "p5_1",
        section = ExamSection.READING,
        unit = ExamUnit.UNIT_1,
        part = ToeicPart.PART_5,
        indexInUnit = 0,
        globalNumber = 1,
        difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
        topic = "Grammar",
        promptEn = "Ms. Sato will ------- the report.",
        options = listOf("submit", "submits", "submitting", "submission").mapIndexed { i, t ->
            QuestionOption(('A' + i).toString(), t)
        },
        correctIndex = 0,
        explanationJa = "助動詞の後ろは原形。"
    )
}
