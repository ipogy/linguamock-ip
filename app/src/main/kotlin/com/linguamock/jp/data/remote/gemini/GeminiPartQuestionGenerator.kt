package com.linguamock.jp.data.remote.gemini

import com.linguamock.jp.domain.engine.Part7SetSpec
import com.linguamock.jp.domain.engine.QuestionValidator
import com.linguamock.jp.domain.engine.TopicDiversityEngine
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import com.linguamock.jp.domain.model.Part1QuestionDto
import com.linguamock.jp.domain.model.Part1ScenesResponseDto
import com.linguamock.jp.domain.model.Part2BatchResponseDto
import com.linguamock.jp.domain.model.Part3SetResponseDto
import com.linguamock.jp.domain.model.Part4SetResponseDto
import com.linguamock.jp.domain.model.Part5BatchResponseDto
import com.linguamock.jp.domain.model.Part6SetResponseDto
import com.linguamock.jp.domain.model.Part7SetResponseDto
import com.linguamock.jp.domain.model.ToeicPart

/** Generates validated TOEIC Part 1–7 question items and sets via [GeminiStructuredRunner]. */
class GeminiPartQuestionGenerator(
    private val runner: GeminiStructuredRunner,
    private val photoClient: Part1PhotoClient
) {
    suspend fun rebuildPartGroup(
        sessionId: String,
        part: ToeicPart,
        tier: DifficultyTier,
        first: ExamQuestion,
        groupSize: Int,
        domain: String,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> {
        val u = first.unit
        val idx = first.indexInUnit
        val num = first.globalNumber
        val hasG = first.graphicTable != null
        return when (part) {
            ToeicPart.PART_1 -> {
                val slot = TopicDiversityEngine.pickPart1PhotoSlots(1, TopicDiversityEngine.BUNDLED_PHOTO_POOL_SIZE)
                val dyn = if (config.part1PhotoPolicy == Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK) {
                    runCatching { generateDynamicPart1Scenes(1, avoidTopics, config).firstOrNull() }.getOrNull()
                } else {
                    null
                }
                listOf(generatePart1Question(sessionId, u, slot.first(), idx, num, tier, config, avoidTopics, dyn))
            }
            ToeicPart.PART_2 -> generatePart2Batch(u, 1, idx, num, tier, avoidTopics, config)
            ToeicPart.PART_3 -> generatePart3Set(u, idx, num, tier, domain, hasG, avoidTopics, config)
            ToeicPart.PART_4 -> generatePart4Set(u, idx, num, tier, domain, hasG, avoidTopics, config)
            ToeicPart.PART_5 -> generatePart5Batch(u, 1, idx, num, tier, avoidTopics, config)
            ToeicPart.PART_6 -> generatePart6Set(u, idx, num, tier, domain, avoidTopics, config)
            ToeicPart.PART_7 -> {
                val spec =
                    Part7SetSpec(first.passages.size.coerceIn(1, MAX_PASSAGES), groupSize.coerceIn(2, MAX_PART7_Q))
                generatePart7Set(u, spec, idx, num, tier, domain, avoidTopics, config)
            }
        }
    }

    suspend fun generateDynamicPart1Scenes(count: Int, avoidTopics: List<String>, config: AiModelConfig): List<String> {
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part1SceneIdeasPrompt(count, avoidTopics),
            schema = GeminiJsonSchemas.part1ScenesSchema(count),
            thinkingLevel = "low",
            serializer = Part1ScenesResponseDto.serializer(),
            validator = { res ->
                val valid = res.scenes.count { it.trim().length >= MIN_DYNAMIC_SCENE_CHARS }
                if (valid == count) emptyList() else listOf("Expected $count detailed Part 1 scenes")
            }
        )
        return dto.scenes.map { it.trim() }
    }

    suspend fun generatePart1Question(
        sessionId: String,
        unit: ExamUnit,
        slotIndex: Int,
        indexInUnit: Int,
        globalNumber: Int,
        tier: DifficultyTier,
        config: AiModelConfig,
        avoidTopics: List<String> = emptyList(),
        customScenePrompt: String? = null
    ): ExamQuestion {
        val scene = customScenePrompt?.takeIf { it.isNotBlank() } ?: TopicDiversityEngine.pickPart1Scene(slotIndex)
        val photo = photoClient.preparePhoto(sessionId, slotIndex, scene, config.part1PhotoPolicy, config.imageModel)
        val accent = TopicDiversityEngine.balancedAccents(1).first()
        val focusAngle = TopicDiversityEngine.pickPart1FocusAngle(indexInUnit)
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part1PhotoPrompt(
                accent = accent,
                tier = tier,
                sceneDescriptionEn = photo.sceneDescriptionEn,
                focusAngle = focusAngle,
                avoidTopics = avoidTopics,
                isAiGenerated = photo.isAiGenerated
            ),
            schema = GeminiJsonSchemas.part1QuestionSchema,
            thinkingLevel = "medium",
            imageBytes = photo.bytes,
            imageMimeType = photo.mimeType,
            serializer = Part1QuestionDto.serializer(),
            validator = QuestionValidator::validatePart1
        )
        return GeminiQuestionMapper.mapPart1(dto, unit, indexInUnit, globalNumber, tier, photo.localPathOrAssetUri)
    }

    suspend fun generatePart2Batch(
        unit: ExamUnit,
        count: Int,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> {
        val accents = TopicDiversityEngine.balancedAccents(count)
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part2BatchPrompt(count, tier, accents, avoidTopics),
            schema = GeminiJsonSchemas.part2BatchSchema(count),
            thinkingLevel = "low",
            serializer = Part2BatchResponseDto.serializer(),
            validator = { QuestionValidator.validatePart2Batch(it, count) }
        )
        return GeminiQuestionMapper.mapPart2(dto, unit, startIndex, startGlobal, tier)
    }

    suspend fun generatePart3Set(
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        domain: String,
        includeGraphic: Boolean,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> {
        val accents = TopicDiversityEngine.balancedAccents(2)
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part3SetPrompt(
                tier,
                domain,
                accents[0],
                accents[1],
                includeGraphic,
                avoidTopics
            ),
            schema = GeminiJsonSchemas.part3SetSchema,
            thinkingLevel = "medium",
            serializer = Part3SetResponseDto.serializer(),
            validator = { QuestionValidator.validatePart3Set(it, includeGraphic) }
        )
        return runner.verifyWithSolverIfEnabled(
            GeminiQuestionMapper.mapPart3(dto, unit, startIndex, startGlobal, tier),
            config
        )
    }

    suspend fun generatePart4Set(
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        domain: String,
        includeGraphic: Boolean,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> {
        val accent = TopicDiversityEngine.balancedAccents(1).first()
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part4SetPrompt(tier, domain, accent, includeGraphic, avoidTopics),
            schema = GeminiJsonSchemas.part4SetSchema,
            thinkingLevel = "medium",
            serializer = Part4SetResponseDto.serializer(),
            validator = { QuestionValidator.validatePart4Set(it, includeGraphic) }
        )
        return runner.verifyWithSolverIfEnabled(
            GeminiQuestionMapper.mapPart4(dto, unit, startIndex, startGlobal, tier),
            config
        )
    }

    suspend fun generatePart5Batch(
        unit: ExamUnit,
        count: Int,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        avoidTopics: List<String> = emptyList(),
        config: AiModelConfig
    ): List<ExamQuestion> {
        val categories = TopicDiversityEngine.pickPart5Categories(count)
        val domains = TopicDiversityEngine.pickDomains(count, avoidTopics)
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part5BatchPrompt(count, tier, categories, domains, avoidTopics),
            schema = GeminiJsonSchemas.part5BatchSchema(count),
            thinkingLevel = "low",
            serializer = Part5BatchResponseDto.serializer(),
            validator = { QuestionValidator.validatePart5Batch(it, count) }
        )
        return runner.verifyWithSolverIfEnabled(
            GeminiQuestionMapper.mapPart5(dto, unit, startIndex, startGlobal, tier),
            config
        )
    }

    suspend fun generatePart6Set(
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        domain: String,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> {
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part6SetPrompt(tier, domain, avoidTopics),
            schema = GeminiJsonSchemas.part6SetSchema,
            thinkingLevel = "medium",
            serializer = Part6SetResponseDto.serializer(),
            validator = QuestionValidator::validatePart6Set
        )
        return GeminiQuestionMapper.mapPart6(dto, unit, startIndex, startGlobal, tier, domain)
    }

    suspend fun generatePart7Set(
        unit: ExamUnit,
        spec: Part7SetSpec,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        domain: String,
        avoidTopics: List<String>,
        config: AiModelConfig
    ): List<ExamQuestion> {
        val preferredDocFormat = TopicDiversityEngine.pickPart7Format(startGlobal)
        val dto = runner.generateWithRetry(
            modelId = config.llmModel,
            prompt = GeminiPromptFactory.part7SetPrompt(spec, tier, domain, avoidTopics, preferredDocFormat),
            schema = GeminiJsonSchemas.part7SetSchema(spec.passageCount, spec.questionCount),
            thinkingLevel = "high",
            serializer = Part7SetResponseDto.serializer(),
            validator = { QuestionValidator.validatePart7Set(it, spec) }
        )
        return runner.verifyWithSolverIfEnabled(
            GeminiQuestionMapper.mapPart7(dto, unit, startIndex, startGlobal, tier, domain),
            config
        )
    }

    companion object {
        private const val MAX_PASSAGES = 3
        private const val MAX_PART7_Q = 5
        private const val MIN_DYNAMIC_SCENE_CHARS = 20
    }
}
