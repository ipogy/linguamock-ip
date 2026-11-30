package com.linguamock.jp.data.remote.gemini

import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.remote.ModularExamGateway
import com.linguamock.jp.data.security.SettingsRepository
import com.linguamock.jp.domain.gateway.ConnectionCheckResult
import com.linguamock.jp.domain.gateway.ExamGenerationGateway
import com.linguamock.jp.domain.gateway.ListeningTtsClient
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.gateway.StructuredLlmClient
import kotlinx.serialization.json.Json

/**
 * Phase 1 Direct BYOK Gateway orchestrating Google Gemini LLM, TTS, and Part 1 Photo generation.
 * Delegates shared exam generation flow to [ModularExamGateway].
 */
class DirectGoogleAiGateway(
    restClient: GeminiRestClient,
    llmClient: StructuredLlmClient,
    ttsClient: ListeningTtsClient,
    photoClient: Part1PhotoClient,
    cacheManager: AudioCacheManager,
    settingsRepository: SettingsRepository,
    json: Json = GeminiRestClient.defaultJson
) : ExamGenerationGateway by ModularExamGateway(
    connectionChecker = { checkGeminiConnection(restClient) },
    modelsLister = { restClient.listModels() },
    audioSynthesizer = PartAudioSynthesizer(ttsClient, cacheManager),
    llmClient = llmClient,
    photoClient = photoClient,
    settingsRepository = settingsRepository,
    json = json
)

private suspend fun checkGeminiConnection(restClient: GeminiRestClient): ConnectionCheckResult = try {
    val models = restClient.listModels()
    val ids = models.map { it.id }
    ConnectionCheckResult.Success(
        modelsCount = models.size,
        supportsLlm = ids.any { it.contains("gemini") },
        supportsTts = ids.any { it.contains("tts") },
        availableModelIds = ids
    )
} catch (ex: GeminiApiException) {
    ConnectionCheckResult.Failure(message = ex.message ?: "接続に失敗しました", isAuthError = ex.isAuthError)
}
