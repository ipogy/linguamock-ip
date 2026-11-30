package com.linguamock.jp.data.remote

import com.linguamock.jp.data.remote.gemini.GeminiPartQuestionGenerator
import com.linguamock.jp.data.remote.gemini.GeminiRestClient
import com.linguamock.jp.data.remote.gemini.GeminiStructuredRunner
import com.linguamock.jp.data.security.SettingsRepository
import com.linguamock.jp.domain.engine.TopicDiversityEngine
import com.linguamock.jp.domain.engine.UnitBlueprint
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.ConnectionCheckResult
import com.linguamock.jp.domain.gateway.ExamGenerationGateway
import com.linguamock.jp.domain.gateway.GenerationProgress
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.gateway.RemoteModelDescriptor
import com.linguamock.jp.domain.gateway.StructuredLlmClient
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json

/** Contract for provider-specific Listening audio synthesis & caching per [ExamQuestion]. */
interface QuestionAudioSynthesizer {
    suspend fun synthesizeForQuestion(sessionId: String, question: ExamQuestion, config: AiModelConfig): ExamQuestion
}

/**
 * Shared provider-agnostic [ExamGenerationGateway] engine orchestrating question schema generation,
 * diversity sampling, solver cross-checking, and Listening audio prefetching.
 */
class ModularExamGateway(
    private val connectionChecker: suspend () -> ConnectionCheckResult,
    private val modelsLister: suspend () -> List<RemoteModelDescriptor>,
    private val audioSynthesizer: QuestionAudioSynthesizer,
    llmClient: StructuredLlmClient,
    photoClient: Part1PhotoClient,
    private val settingsRepository: SettingsRepository,
    json: Json = GeminiRestClient.defaultJson
) : ExamGenerationGateway {
    private val runner = GeminiStructuredRunner(llmClient, json)
    private val partGenerator = GeminiPartQuestionGenerator(runner, photoClient)

    override suspend fun testConnection(): ConnectionCheckResult = connectionChecker()

    override suspend fun listAvailableModels(): List<RemoteModelDescriptor> = modelsLister()

    override fun generateUnitStream(
        sessionId: String,
        blueprint: UnitBlueprint,
        difficultyTier: DifficultyTier,
        startingQuestionNumber: Int,
        avoidTopics: List<String>,
        onUnitPartialReady: suspend (List<ExamQuestion>) -> Unit
    ): Flow<GenerationProgress> = flow {
        val config = settingsRepository.currentSettings().modelConfig
        val sectionLabel = if (blueprint.section == ExamSection.LISTENING) "リスニング" else "リーディング"
        val unitLabel = if (blueprint.unit == com.linguamock.jp.domain.model.ExamUnit.UNIT_1) "前半" else "後半"
        emit(
            GenerationProgress(
                "$sectionLabel $unitLabel の問題を準備中",
                "出題バランスとトピックを選んでいます",
                PROGRESS_START
            )
        )

        val questions = if (blueprint.section == ExamSection.LISTENING) {
            generateListeningQuestions(
                sessionId,
                blueprint,
                difficultyTier,
                startingQuestionNumber,
                avoidTopics,
                config
            )
        } else {
            generateReadingQuestions(blueprint, difficultyTier, startingQuestionNumber, avoidTopics, config)
        }

        emit(GenerationProgress("問題の作成が完了しました", "${questions.size}問の品質チェックが完了しました", PROGRESS_JSON_DONE))
        finalizeUnitStream(sessionId, blueprint, questions, config, onUnitPartialReady)
    }

    private suspend fun FlowCollector<GenerationProgress>.finalizeUnitStream(
        sessionId: String,
        blueprint: UnitBlueprint,
        questions: List<ExamQuestion>,
        config: AiModelConfig,
        onUnitPartialReady: suspend (List<ExamQuestion>) -> Unit
    ) {
        if (blueprint.section == ExamSection.LISTENING) {
            val headCount = HEAD_AUDIO_PREFETCH_COUNT.coerceAtMost(questions.size)
            val voicedList = questions.toMutableList()
            for (idx in 0 until headCount) {
                val pct = PROGRESS_JSON_DONE + ((idx + 1) * PROGRESS_HEAD_AUDIO_SPAN / headCount)
                emit(
                    GenerationProgress(
                        "リスニング音声を準備中 (${idx + 1}/$headCount)",
                        "音声データを作成しています",
                        pct
                    )
                )
                voicedList[idx] = audioSynthesizer.synthesizeForQuestion(sessionId, voicedList[idx], config)
            }
            onUnitPartialReady(voicedList)
            emit(
                GenerationProgress(
                    "準備が完了しました",
                    "スタートボタンを押してテストを開始してください",
                    PROGRESS_DONE,
                    readyForStart = true
                )
            )
        } else {
            onUnitPartialReady(questions)
            emit(
                GenerationProgress(
                    stepTitle = "リーディングの準備完了",
                    detail = "全${questions.size}問・スタートボタンを押して開始してください",
                    percent = PROGRESS_DONE,
                    readyForStart = true
                )
            )
        }
    }

    override suspend fun synthesizeListeningAudioForQuestion(sessionId: String, question: ExamQuestion): ExamQuestion =
        audioSynthesizer.synthesizeForQuestion(sessionId, question, settingsRepository.currentSettings().modelConfig)

    override suspend fun regenerateQuestionSet(
        sessionId: String,
        targetPart: ToeicPart,
        difficultyTier: DifficultyTier,
        existingGroupQuestions: List<ExamQuestion>,
        avoidTopics: List<String>
    ): List<ExamQuestion> {
        val config = settingsRepository.currentSettings().modelConfig
        val first = existingGroupQuestions.firstOrNull() ?: return emptyList()
        val domain = TopicDiversityEngine.pickDomains(1, avoidTopics).first()
        val rebuilt = partGenerator.rebuildPartGroup(
            sessionId,
            targetPart,
            difficultyTier,
            first,
            existingGroupQuestions.size,
            domain,
            avoidTopics,
            config
        )
        return if (targetPart.section == ExamSection.LISTENING) {
            rebuilt.map { audioSynthesizer.synthesizeForQuestion(sessionId, it, config) }
        } else {
            rebuilt
        }
    }

    private suspend fun generateListeningQuestions(
        sessionId: String,
        blueprint: UnitBlueprint,
        tier: DifficultyTier,
        startNumber: Int,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> = coroutineScope {
        val domains = TopicDiversityEngine.pickDomains(blueprint.part3Sets + blueprint.part4Sets + 2, avoidTopics)
        val p1Job = async { generatePart1Questions(sessionId, blueprint, tier, startNumber, avoidTopics, config) }
        val p2Start = blueprint.part1Count
        val p2Job = async {
            if (blueprint.part2Count == 0) {
                emptyList()
            } else {
                partGenerator.generatePart2Batch(
                    blueprint.unit,
                    blueprint.part2Count,
                    p2Start,
                    startNumber + p2Start,
                    tier,
                    avoidTopics,
                    config
                )
            }
        }
        val p3And4Job = async {
            generatePart3And4Sets(blueprint, tier, startNumber, domains, avoidTopics, config)
        }
        p1Job.await() + p2Job.await() + p3And4Job.await()
    }

    private suspend fun generatePart1Questions(
        sessionId: String,
        blueprint: UnitBlueprint,
        tier: DifficultyTier,
        startNumber: Int,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> = coroutineScope {
        if (blueprint.part1Count == 0) return@coroutineScope emptyList()
        val useAiPhotos = config.part1PhotoPolicy == Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK
        val dynamicScenes = if (useAiPhotos) {
            runCatching {
                partGenerator.generateDynamicPart1Scenes(blueprint.part1Count, avoidTopics, config)
            }.getOrNull().orEmpty()
        } else {
            emptyList()
        }
        val p1Slots = TopicDiversityEngine.pickPart1PhotoSlots(
            count = blueprint.part1Count,
            poolSize = TopicDiversityEngine.BUNDLED_PHOTO_POOL_SIZE
        )
        (0 until blueprint.part1Count).map { slot ->
            async {
                partGenerator.generatePart1Question(
                    sessionId = sessionId,
                    unit = blueprint.unit,
                    slotIndex = p1Slots[slot],
                    indexInUnit = slot,
                    globalNumber = startNumber + slot,
                    tier = tier,
                    config = config,
                    avoidTopics = avoidTopics,
                    customScenePrompt = dynamicScenes.getOrNull(slot)
                )
            }
        }.awaitAll()
    }

    private suspend fun generatePart3And4Sets(
        blueprint: UnitBlueprint,
        tier: DifficultyTier,
        startNumber: Int,
        domains: List<String>,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> = coroutineScope {
        val p3Start = blueprint.part1Count + blueprint.part2Count
        val p3Jobs = (0 until blueprint.part3Sets).map { setIdx ->
            val offset = p3Start + (setIdx * SET_SIZE)
            val dom = domains[setIdx % domains.size]
            val hasGraphic = setIdx == blueprint.part3Sets - 1
            async {
                partGenerator.generatePart3Set(
                    blueprint.unit,
                    offset,
                    startNumber + offset,
                    tier,
                    dom,
                    hasGraphic,
                    avoidTopics,
                    config
                )
            }
        }
        val p4Start = p3Start + (blueprint.part3Sets * SET_SIZE)
        val p4Jobs = (0 until blueprint.part4Sets).map { setIdx ->
            val offset = p4Start + (setIdx * SET_SIZE)
            val dom = domains[(blueprint.part3Sets + setIdx) % domains.size]
            async {
                partGenerator.generatePart4Set(
                    blueprint.unit,
                    offset,
                    startNumber + offset,
                    tier,
                    dom,
                    setIdx == 0,
                    avoidTopics,
                    config
                )
            }
        }
        p3Jobs.awaitAll().flatten() + p4Jobs.awaitAll().flatten()
    }

    private suspend fun generateReadingQuestions(
        blueprint: UnitBlueprint,
        tier: DifficultyTier,
        startNumber: Int,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> = coroutineScope {
        val domains = TopicDiversityEngine.pickDomains(blueprint.part6Sets + blueprint.part7Specs.size + 2, avoidTopics)
        val p5Job = async {
            if (blueprint.part5Count == 0) {
                emptyList()
            } else {
                partGenerator.generatePart5Batch(
                    blueprint.unit,
                    blueprint.part5Count,
                    0,
                    startNumber,
                    tier,
                    avoidTopics,
                    config
                )
            }
        }
        val p6Start = blueprint.part5Count
        val p6Jobs = (0 until blueprint.part6Sets).map { idx ->
            val offset = p6Start + (idx * PART6_SET_SIZE)
            val dom = domains[idx % domains.size]
            async {
                partGenerator.generatePart6Set(
                    blueprint.unit,
                    offset,
                    startNumber + offset,
                    tier,
                    dom,
                    avoidTopics,
                    config
                )
            }
        }
        var runningOffset = p6Start + (blueprint.part6Sets * PART6_SET_SIZE)
        val p7Jobs = blueprint.part7Specs.mapIndexed { idx, spec ->
            val offset = runningOffset
            runningOffset += spec.questionCount
            val dom = domains[(blueprint.part6Sets + idx) % domains.size]
            async {
                partGenerator.generatePart7Set(
                    blueprint.unit,
                    spec,
                    offset,
                    startNumber + offset,
                    tier,
                    dom,
                    avoidTopics,
                    config
                )
            }
        }
        p5Job.await() + p6Jobs.awaitAll().flatten() + p7Jobs.awaitAll().flatten()
    }

    companion object {
        private const val SET_SIZE = 3
        private const val PART6_SET_SIZE = 4
        private const val HEAD_AUDIO_PREFETCH_COUNT = 5
        private const val PROGRESS_START = 10
        private const val PROGRESS_JSON_DONE = 50
        private const val PROGRESS_HEAD_AUDIO_SPAN = 45
        private const val PROGRESS_DONE = 100
    }
}
