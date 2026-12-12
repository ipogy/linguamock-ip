package com.linguamock.jp.data.remote.openrouter

import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.domain.model.EnglishAccent

internal data class OpenRouterTtsProfile(
    val format: String,
    val fileExt: String,
    val rawPcmSampleRateHz: Int,
    val wrapPcmAsWav: Boolean,
    val supportsInstructions: Boolean,
    val mergeDialogue: Boolean,
    val serializeRequests: Boolean
)

/** Maps OpenRouter TTS model slugs to supported formats, accents, and preset voice IDs. */
internal object OpenRouterTtsVoiceCatalog {
    fun profileForModel(modelId: String): OpenRouterTtsProfile {
        val lower = modelId.lowercase()
        val isFree = lower.endsWith(":free")
        return when {
            lower.startsWith("heygen/") -> OpenRouterTtsProfile(
                format = "pcm",
                fileExt = "wav",
                rawPcmSampleRateHz = AudioCacheManager.SAMPLE_RATE_44K,
                wrapPcmAsWav = true,
                supportsInstructions = false,
                mergeDialogue = true,
                serializeRequests = isFree
            )
            lower.startsWith("google/") -> OpenRouterTtsProfile(
                format = "wav",
                fileExt = "wav",
                rawPcmSampleRateHz = AudioCacheManager.SAMPLE_RATE_24K,
                wrapPcmAsWav = false,
                supportsInstructions = true,
                mergeDialogue = false,
                serializeRequests = false
            )
            lower.startsWith("fish-audio/") -> OpenRouterTtsProfile(
                format = "mp3",
                fileExt = "mp3",
                rawPcmSampleRateHz = AudioCacheManager.SAMPLE_RATE_24K,
                wrapPcmAsWav = false,
                supportsInstructions = true,
                mergeDialogue = true,
                serializeRequests = isFree
            )
            lower.startsWith("qwen/") -> OpenRouterTtsProfile(
                format = "mp3",
                fileExt = "mp3",
                rawPcmSampleRateHz = AudioCacheManager.SAMPLE_RATE_24K,
                wrapPcmAsWav = false,
                supportsInstructions = true,
                mergeDialogue = false,
                serializeRequests = false
            )
            else -> OpenRouterTtsProfile(
                format = "mp3",
                fileExt = "mp3",
                rawPcmSampleRateHz = AudioCacheManager.SAMPLE_RATE_24K,
                wrapPcmAsWav = false,
                supportsInstructions = false,
                mergeDialogue = false,
                serializeRequests = isFree
            )
        }
    }

    private val kokoroUsVoices = listOf("af_bella", "af_sarah", "am_adam", "am_michael")
    private val kokoroUkVoices = listOf("bf_emma", "bf_alice", "bm_george", "bm_daniel")
    private val heygenVoices = listOf("nadine", "noelle", "bram", "gareth")
    private val geminiVoices = listOf("Kore", "Aoede", "Puck", "Fenrir")
    private val qwenUsFemale = listOf("Ava_v3.1", "Beth_v3.1")
    private val qwenUsMale = listOf("Brian_v3.1", "David_v3.1")
    private val qwenUkFemale = listOf("Emily_v3.1", "Luna_v3.1")
    private val qwenUkMale = listOf("Eric_v3.1", "Luca_v3.1")

    fun pickVoice(modelId: String, accent: EnglishAccent, isFemale: Boolean, slot: Int): String {
        val lower = modelId.lowercase()
        val idx = (if (isFemale) 0 else 2) + if (slot == 0) 0 else 1
        return when {
            lower.startsWith("fish-audio/") -> ""
            lower.startsWith("heygen/") -> heygenVoices[idx]
            lower.startsWith("google/") -> geminiVoices[idx]
            lower.startsWith("qwen/") -> pickQwenVoice(accent, isFemale, slot)
            else -> pickLegacyVoice(lower, accent, isFemale, idx)
        }
    }

    // Qwen の英語音声は US/UK のプレミアム音声のみ。CA は US、AU は UK で代替する。
    private fun pickQwenVoice(accent: EnglishAccent, isFemale: Boolean, slot: Int): String {
        val voiceSlot = slot.coerceIn(0, 1)
        val british = accent == EnglishAccent.UK || accent == EnglishAccent.AU
        return when {
            british && isFemale -> qwenUkFemale[voiceSlot]
            british -> qwenUkMale[voiceSlot]
            isFemale -> qwenUsFemale[voiceSlot]
            else -> qwenUsMale[voiceSlot]
        }
    }

    private fun pickLegacyVoice(lower: String, accent: EnglishAccent, isFemale: Boolean, idx: Int): String = when {
        lower.startsWith("elevenlabs/") -> if (isFemale) "sarah" else "george"
        lower.startsWith("x-ai/") -> if (isFemale) "eve" else "leo"
        accent == EnglishAccent.UK || accent == EnglishAccent.AU -> kokoroUkVoices[idx]
        else -> kokoroUsVoices[idx]
    }
}
