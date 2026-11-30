package com.linguamock.jp.data.remote

import com.linguamock.jp.data.security.SettingsRepository
import com.linguamock.jp.domain.engine.UnitBlueprint
import com.linguamock.jp.domain.gateway.AiProvider
import com.linguamock.jp.domain.gateway.ConnectionCheckResult
import com.linguamock.jp.domain.gateway.ExamGenerationGateway
import com.linguamock.jp.domain.gateway.GenerationProgress
import com.linguamock.jp.domain.gateway.RemoteModelDescriptor
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.flow.Flow

/**
 * Dynamic router delegating exam generation, audio synthesis, and connection testing
 * to the currently selected [AiProvider] in [SettingsRepository].
 */
class RoutingExamGateway(
    private val settingsRepository: SettingsRepository,
    private val geminiGateway: ExamGenerationGateway,
    private val openRouterGateway: ExamGenerationGateway
) : ExamGenerationGateway {
    private suspend fun activeGateway(): ExamGenerationGateway =
        when (settingsRepository.currentSettings().modelConfig.provider) {
            AiProvider.GEMINI_DIRECT -> geminiGateway
            AiProvider.OPEN_ROUTER -> openRouterGateway
        }

    override suspend fun testConnection(): ConnectionCheckResult = activeGateway().testConnection()

    override suspend fun listAvailableModels(): List<RemoteModelDescriptor> = activeGateway().listAvailableModels()

    override fun generateUnitStream(
        sessionId: String,
        blueprint: UnitBlueprint,
        difficultyTier: DifficultyTier,
        startingQuestionNumber: Int,
        avoidTopics: List<String>,
        onUnitPartialReady: suspend (List<ExamQuestion>) -> Unit
    ): Flow<GenerationProgress> = kotlinx.coroutines.flow.flow {
        activeGateway()
            .generateUnitStream(
                sessionId = sessionId,
                blueprint = blueprint,
                difficultyTier = difficultyTier,
                startingQuestionNumber = startingQuestionNumber,
                avoidTopics = avoidTopics,
                onUnitPartialReady = onUnitPartialReady
            )
            .collect { emit(it) }
    }

    override suspend fun synthesizeListeningAudioForQuestion(sessionId: String, question: ExamQuestion): ExamQuestion =
        activeGateway().synthesizeListeningAudioForQuestion(sessionId, question)

    override suspend fun regenerateQuestionSet(
        sessionId: String,
        targetPart: ToeicPart,
        difficultyTier: DifficultyTier,
        existingGroupQuestions: List<ExamQuestion>,
        avoidTopics: List<String>
    ): List<ExamQuestion> = activeGateway().regenerateQuestionSet(
        sessionId = sessionId,
        targetPart = targetPart,
        difficultyTier = difficultyTier,
        existingGroupQuestions = existingGroupQuestions,
        avoidTopics = avoidTopics
    )
}
