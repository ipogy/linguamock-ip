package com.linguamock.jp.data.remote.gemini

import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.local.BundledPart1Scenes
import com.linguamock.jp.domain.gateway.ListeningTtsClient
import com.linguamock.jp.domain.gateway.Part1PhotoAsset
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.gateway.StructuredLlmClient
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ListeningTurn
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Google Gemini implementation of [StructuredLlmClient]. */
class GoogleGeminiLlmClient(private val restClient: GeminiRestClient) : StructuredLlmClient {
    override suspend fun generateJson(
        modelId: String,
        systemInstruction: String,
        userPrompt: String,
        responseJsonSchema: String,
        thinkingLevel: String,
        imageBytes: ByteArray?,
        imageMimeType: String
    ): String = restClient.generateStructuredJson(
        modelId = modelId,
        systemInstruction = systemInstruction,
        userPrompt = userPrompt,
        responseJsonSchema = responseJsonSchema,
        thinkingLevel = thinkingLevel,
        imageBytes = imageBytes,
        imageMimeType = imageMimeType
    )
}

/** Google Gemini Speech Generation implementation of [ListeningTtsClient]. */
class GoogleGeminiTtsClient(private val restClient: GeminiRestClient) : ListeningTtsClient {
    override suspend fun synthesizeSingleSpeakerWav(
        modelId: String,
        text: String,
        accent: EnglishAccent,
        styleHint: String,
        voiceName: String
    ): ByteArray {
        val stylePrompt = listOf(accent.styleDirective, styleHint)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val parts = buildJsonArray {
            add(
                buildJsonObject {
                    put("text", text)
                    put("speech_metadata", buildJsonObject { put("style", stylePrompt) })
                }
            )
        }
        val speechConfig = buildJsonObject {
            put(
                "voiceConfig",
                buildJsonObject {
                    put("prebuiltVoiceConfig", buildJsonObject { put("voiceName", voiceName) })
                }
            )
        }
        return restClient.generateAudio(modelId = modelId, speechParts = parts, speechConfig = speechConfig)
    }

    override suspend fun synthesizeConversationWav(
        modelId: String,
        turns: List<ListeningTurn>,
        speakerVoices: Map<String, String>
    ): ByteArray {
        val parts = buildJsonArray {
            turns.forEach { turn ->
                val style = listOf(turn.accent.styleDirective, turn.ttsStyleHint)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                add(
                    buildJsonObject {
                        put("text", turn.textEn)
                        put(
                            "speech_metadata",
                            buildJsonObject {
                                put("speaker", turn.speakerId)
                                put("style", style)
                            }
                        )
                    }
                )
            }
        }
        val speakerConfigs = buildJsonArray {
            speakerVoices.forEach { (speakerId, voiceName) ->
                add(
                    buildJsonObject {
                        put("speaker", speakerId)
                        put(
                            "voiceConfig",
                            buildJsonObject {
                                put("prebuiltVoiceConfig", buildJsonObject { put("voiceName", voiceName) })
                            }
                        )
                    }
                )
            }
        }
        val speechConfig = buildJsonObject {
            put(
                "multiSpeakerVoiceConfig",
                buildJsonObject { put("speakerVoiceConfigs", speakerConfigs) }
            )
        }
        return restClient.generateAudio(modelId = modelId, speechParts = parts, speechConfig = speechConfig)
    }
}

/**
 * Prepares Part 1 photographs using Gemini Image (`gemini-nano-banana-2.1`) when Paid Tier is available,
 * seamlessly falling back to bundled royalty-free photographs on Free Tier or when configured.
 */
class GoogleGeminiPart1PhotoClient(
    private val restClient: GeminiRestClient,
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
                val prompt = "Generate a realistic candid photograph suitable for a TOEIC Part 1 listening test. " +
                    "Scene: $scenePrompt Natural indoor or daylight photography, no overlaid text, no watermarks."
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
            } catch (_: GeminiApiException) {
                // Free Tier API keys cannot run image output models; fall back to bundled photos cleanly.
            }
        }
        return BundledPart1Scenes.loadBundledAsset(cacheManager, slotIndex)
    }
}
