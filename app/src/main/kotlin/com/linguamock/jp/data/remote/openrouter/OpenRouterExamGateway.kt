package com.linguamock.jp.data.remote.openrouter

import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.local.BundledPart1Scenes
import com.linguamock.jp.data.remote.ModularExamGateway
import com.linguamock.jp.domain.gateway.ConnectionCheckResult
import com.linguamock.jp.domain.gateway.ExamGenerationGateway
import com.linguamock.jp.domain.gateway.Part1PhotoAsset
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.gateway.StructuredLlmClient
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import java.io.IOException
import kotlinx.serialization.json.Json

/** OpenRouter implementation of [StructuredLlmClient]. */
class OpenRouterLlmClient(private val restClient: OpenRouterRestClient) : StructuredLlmClient {
    override suspend fun generateJson(
        modelId: String,
        systemInstruction: String,
        userPrompt: String,
        responseJsonSchema: String,
        thinkingLevel: String,
        imageBytes: ByteArray?,
        imageMimeType: String
    ): String = restClient.createStructuredChatCompletion(
        modelId = modelId,
        systemInstruction = systemInstruction,
        userPrompt = userPrompt,
        responseJsonSchema = responseJsonSchema,
        thinkingLevel = thinkingLevel,
        imageBytes = imageBytes,
        imageMimeType = imageMimeType
    )
}

/**
 * Prepares Part 1 photographs via OpenRouter `/api/v1/images` (e.g. `meta/muse-image`) when
 * [Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK] is active, falling back cleanly to bundled photographs.
 */
class OpenRouterPart1PhotoClient(
    private val restClient: OpenRouterRestClient,
    private val cacheManager: AudioCacheManager
) : Part1PhotoClient {
    override suspend fun preparePhoto(
        sessionId: String,
        slotIndex: Int,
        scenePrompt: String,
        policy: Part1PhotoPolicy,
        imageModelId: String
    ): Part1PhotoAsset {
        if (policy == Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK) {
            try {
                val prompt = "Realistic candid photograph for a TOEIC Part 1 test. Scene: $scenePrompt " +
                    "Natural office or workplace daylight photography, no text overlays, no watermarks."
                val (bytes, mimeType) = restClient.generateImage(imageModelId, prompt)
                val ext = if (mimeType.contains("png")) "png" else "jpg"
                val savedPath = cacheManager.saveImageFile(sessionId, "part1_slot_$slotIndex.$ext", bytes)
                return Part1PhotoAsset(
                    localPathOrAssetUri = savedPath,
                    bytes = bytes,
                    mimeType = mimeType,
                    isAiGenerated = true,
                    sceneDescriptionEn = scenePrompt
                )
            } catch (_: IOException) {
                // Fall back cleanly to bundled photographs on API, credit, or network failure.
            }
        }
        return BundledPart1Scenes.loadBundledAsset(cacheManager, slotIndex)
    }
}

/**
 * Direct BYOK Gateway routing LLM structured generation, Part 1 image generation,
 * and Listening TTS synthesis through OpenRouter.
 */
class OpenRouterExamGateway(
    restClient: OpenRouterRestClient,
    cacheManager: AudioCacheManager,
    settingsRepository: com.linguamock.jp.data.security.SettingsRepository,
    json: Json = OpenRouterRestClient.defaultJson
) : ExamGenerationGateway by ModularExamGateway(
    connectionChecker = { checkOpenRouterConnection(restClient) },
    modelsLister = { restClient.listModels() },
    audioSynthesizer = OpenRouterAudioSynthesizer(restClient, cacheManager),
    llmClient = OpenRouterLlmClient(restClient),
    photoClient = OpenRouterPart1PhotoClient(restClient, cacheManager),
    settingsRepository = settingsRepository,
    json = json
) {
    companion object {
        const val MAX_REPORTED_MODELS = 200
    }
}

private suspend fun checkOpenRouterConnection(restClient: OpenRouterRestClient): ConnectionCheckResult = try {
    val keyStatus = restClient.checkConnectionAndKey()
    val models = restClient.listModels()
    val ids = models.map { it.id }
    val tierSuffix = if (keyStatus.isFreeTier) " · Free Tier" else ""
    ConnectionCheckResult.Success(
        modelsCount = models.size,
        supportsLlm = ids.isNotEmpty(),
        supportsTts = true,
        availableModelIds = ids.take(OpenRouterExamGateway.MAX_REPORTED_MODELS) + listOf("openrouter-tts$tierSuffix")
    )
} catch (ex: OpenRouterApiException) {
    ConnectionCheckResult.Failure(message = ex.message ?: "OpenRouter 接続に失敗しました", isAuthError = ex.isAuthError)
}
