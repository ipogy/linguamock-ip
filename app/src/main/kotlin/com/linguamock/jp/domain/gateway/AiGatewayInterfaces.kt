package com.linguamock.jp.domain.gateway

import com.linguamock.jp.domain.engine.UnitBlueprint
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ListeningTurn
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.flow.Flow

/** Supported AI API providers in Phase 1 Direct BYOK mode. */
enum class AiProvider(val displayName: String) {
    GEMINI_DIRECT("Google AI Studio"),
    OPEN_ROUTER("OpenRouter")
}

/** Configurable AI model mapping across Google AI Direct and OpenRouter providers. */
data class AiModelConfig(
    val provider: AiProvider = AiProvider.GEMINI_DIRECT,
    val llmModel: String = DEFAULT_LLM_MODEL,
    val ttsConversationModel: String = DEFAULT_TTS_CONVERSATION_MODEL,
    val ttsSingleModel: String = DEFAULT_TTS_SINGLE_MODEL,
    val imageModel: String = DEFAULT_IMAGE_MODEL,
    val part1PhotoPolicy: Part1PhotoPolicy = Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK,
    val solverValidationEnabled: Boolean = false
) {
    companion object {
        const val DEFAULT_LLM_MODEL = "gemini-4-hydrogen"
        const val DEFAULT_TTS_CONVERSATION_MODEL = "gemini-3.8-flash-tts"
        const val DEFAULT_TTS_SINGLE_MODEL = "gemini-3.8-flash-lite-tts"
        const val DEFAULT_IMAGE_MODEL = "gemini-nano-banana-2.1"

        const val DEFAULT_OPENROUTER_LLM_MODEL = "deepseek/deepseek-v4-flash-0731"
        const val DEFAULT_OPENROUTER_TTS_MODEL = "qwen/qwen-audio-3.1-tts-flash"
        const val LEGACY_OPENROUTER_TTS_MODEL = "hexgrad/kokoro-82m"
        const val DEFAULT_OPENROUTER_IMAGE_MODEL = "meta/muse-image"

        val llmCandidates = listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-4-argon")
        val ttsCandidates = listOf("gemini-3.8-flash-tts", "gemini-3.8-flash-lite-tts")
        val imageCandidates = listOf("gemini-nano-banana-2.1", "gemini-3.1-flash-image", "gemini-3-pro-image")

        val openRouterLlmCandidates = listOf(
            "deepseek/deepseek-v4-flash-0731",
            "deepseek/deepseek-v4.1-flash",
            "google/gemini-3.8-flash",
            "google/gemini-4-hydrogen"
        )
        val openRouterTtsCandidates = listOf(
            "qwen/qwen-audio-3.1-tts-flash",
            "hexgrad/kokoro-82m",
            "heygen/heygen-voice-1-turbo:free",
            "heygen/heygen-voice-1-turbo",
            "fish-audio/s2.1-pro-free:free",
            "fish-audio/drama-3",
            "google/gemini-3.8-flash-lite-tts",
            "google/gemini-3.8-flash-tts"
        )
        val openRouterImageCandidates = listOf(
            "meta/muse-image",
            "black-forest-labs/flux-3-image-klein",
            "microsoft/mai-image-2.7-flash",
            "bytedance-seed/seedream-5-0-flash"
        )

        fun defaultForProvider(provider: AiProvider): AiModelConfig = when (provider) {
            AiProvider.GEMINI_DIRECT -> AiModelConfig(provider = AiProvider.GEMINI_DIRECT)
            AiProvider.OPEN_ROUTER -> AiModelConfig(
                provider = AiProvider.OPEN_ROUTER,
                llmModel = DEFAULT_OPENROUTER_LLM_MODEL,
                ttsConversationModel = DEFAULT_OPENROUTER_TTS_MODEL,
                ttsSingleModel = DEFAULT_OPENROUTER_TTS_MODEL,
                imageModel = DEFAULT_OPENROUTER_IMAGE_MODEL,
                part1PhotoPolicy = Part1PhotoPolicy.BUNDLED_ONLY
            )
        }
    }
}

/** Remote model descriptor returned from models.list. */
data class RemoteModelDescriptor(val id: String, val displayName: String)

/** Result of checking API key connectivity and model availability. */
sealed interface ConnectionCheckResult {
    data class Success(
        val modelsCount: Int,
        val supportsLlm: Boolean,
        val supportsTts: Boolean,
        val availableModelIds: List<String>
    ) : ConnectionCheckResult

    data class Failure(val message: String, val isAuthError: Boolean = false) : ConnectionCheckResult
}

/** Incremental progress emitted during streaming unit generation. */
data class GenerationProgress(
    val stepTitle: String,
    val detail: String,
    val percent: Int,
    val readyForStart: Boolean = false
)

/** Provides user-entered API keys in Phase 1 (BYOK) without exposing encryption details. */
interface ApiKeyProvider {
    suspend fun getApiKey(): String?
    suspend fun saveApiKey(rawKey: String)
    suspend fun clearApiKey()
    suspend fun getApiKeyForProvider(provider: AiProvider): String? = getApiKey()
    suspend fun saveApiKeyForProvider(provider: AiProvider, rawKey: String) = saveApiKey(rawKey)
}

/** Placeholder auth contract for Phase 2 migration to Firebase Auth + App Check + Proxy Backend. */
interface BackendAuthProvider {
    suspend fun getBearerToken(): String?
    suspend fun getAppCheckToken(): String?
}

/** Abstract structured JSON question generator (currently Google Gemini; swappable to OpenAI/Claude). */
interface StructuredLlmClient {
    suspend fun generateJson(
        modelId: String,
        systemInstruction: String,
        userPrompt: String,
        responseJsonSchema: String,
        thinkingLevel: String = "medium",
        imageBytes: ByteArray? = null,
        imageMimeType: String = "image/jpeg"
    ): String
}

/** Abstract TTS audio generator (currently Gemini TTS; swappable to Cloud TTS / ElevenLabs). */
interface ListeningTtsClient {
    suspend fun synthesizeSingleSpeakerWav(
        modelId: String,
        text: String,
        accent: EnglishAccent,
        styleHint: String,
        voiceName: String = "Kore"
    ): ByteArray

    suspend fun synthesizeConversationWav(
        modelId: String,
        turns: List<ListeningTurn>,
        speakerVoices: Map<String, String>
    ): ByteArray
}

/** Prepared Part 1 photo asset (either AI-generated file or bundled stock fallback). */
data class Part1PhotoAsset(
    val localPathOrAssetUri: String,
    val bytes: ByteArray,
    val mimeType: String,
    val isAiGenerated: Boolean,
    val sceneDescriptionEn: String = ""
)

/** Abstract photo provider for Part 1 questions. */
interface Part1PhotoClient {
    suspend fun preparePhoto(
        sessionId: String,
        slotIndex: Int,
        scenePrompt: String,
        policy: Part1PhotoPolicy,
        imageModelId: String
    ): Part1PhotoAsset
}

/**
 * Primary gateway boundary separating Domain/UI from AI transport.
 * Phase 1 uses [DirectGoogleAiGateway]; Phase 2 swaps in a Remote Backend Proxy implementation.
 */
interface ExamGenerationGateway {
    suspend fun testConnection(): ConnectionCheckResult

    suspend fun listAvailableModels(): List<RemoteModelDescriptor>

    fun generateUnitStream(
        sessionId: String,
        blueprint: UnitBlueprint,
        difficultyTier: DifficultyTier,
        startingQuestionNumber: Int,
        avoidTopics: List<String>,
        onUnitPartialReady: suspend (List<ExamQuestion>) -> Unit
    ): Flow<GenerationProgress>

    suspend fun synthesizeListeningAudioForQuestion(sessionId: String, question: ExamQuestion): ExamQuestion

    suspend fun regenerateQuestionSet(
        sessionId: String,
        targetPart: ToeicPart,
        difficultyTier: DifficultyTier,
        existingGroupQuestions: List<ExamQuestion>,
        avoidTopics: List<String>
    ): List<ExamQuestion>
}
