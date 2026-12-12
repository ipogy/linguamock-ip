package com.linguamock.jp.data.remote.openrouter

import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.remote.QuestionAudioSynthesizer
import com.linguamock.jp.domain.engine.SpeechScriptCleaner
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ListeningTurn
import com.linguamock.jp.domain.model.QuestionAudioSpec
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * OpenRouter [QuestionAudioSynthesizer] supporting Kokoro 82M (MP3), HeyGen Voice Turbo (44.1kHz PCM -> WAV),
 * Fish Audio / Drama 3 (MP3), and Gemini TTS on OpenRouter (WAV), with Part 3/4 group-level deduplication.
 */
class OpenRouterAudioSynthesizer(
    private val restClient: OpenRouterRestClient,
    private val cacheManager: AudioCacheManager
) : QuestionAudioSynthesizer {
    private val freeTierMutex = Mutex()

    override suspend fun synthesizeForQuestion(
        sessionId: String,
        question: ExamQuestion,
        config: AiModelConfig
    ): ExamQuestion {
        val spec = question.audioSpec
        return if (spec == null || !spec.mainAudioPath.isNullOrBlank()) {
            question
        } else {
            when (question.part) {
                ToeicPart.PART_1 -> synthesizePart1Audio(sessionId, question, spec, config)
                ToeicPart.PART_2 -> synthesizePart2Audio(sessionId, question, spec, config)
                ToeicPart.PART_3 -> synthesizePart3Audio(sessionId, question, spec, config)
                ToeicPart.PART_4 -> synthesizePart4Audio(sessionId, question, spec, config)
                else -> question
            }
        }
    }

    private suspend fun synthesizePart1Audio(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): ExamQuestion {
        val modelId = config.ttsSingleModel
        val profile = OpenRouterTtsVoiceCatalog.profileForModel(modelId)
        val accent = question.listeningTurns.firstOrNull()?.accent ?: EnglishAccent.US
        val voice = OpenRouterTtsVoiceCatalog.pickVoice(modelId, accent, isFemale = true, slot = 0)
        val optionPaths = mapWithConcurrency(question.options.indices.toList(), profile.serializeRequests) { idx ->
            val opt = question.options[idx]
            synthesizeAndSaveIfMissing(
                sessionId = sessionId,
                fileName = "${spec.audioGroupId}_opt_$idx.${profile.fileExt}",
                modelId = modelId,
                text = "(${opt.label}) ${opt.textEn}",
                voice = voice,
                styleHint = "neutral clear test narrator pace",
                profile = profile
            )
        }
        return question.copy(
            audioSpec = spec.copy(mainAudioPath = optionPaths.firstOrNull(), optionAudioPaths = optionPaths)
        )
    }

    private suspend fun synthesizePart2Audio(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): ExamQuestion {
        val modelId = config.ttsSingleModel
        val profile = OpenRouterTtsVoiceCatalog.profileForModel(modelId)
        val qAccent = question.listeningTurns.getOrNull(0)?.accent ?: EnglishAccent.US
        val rAccent = question.listeningTurns.getOrNull(1)?.accent ?: EnglishAccent.US
        val promptPath = synthesizeAndSaveIfMissing(
            sessionId = sessionId,
            fileName = "${spec.audioGroupId}_q.${profile.fileExt}",
            modelId = modelId,
            text = question.promptEn,
            voice = OpenRouterTtsVoiceCatalog.pickVoice(modelId, qAccent, isFemale = false, slot = 0),
            styleHint = "natural conversational question",
            profile = profile
        )
        val rVoice = OpenRouterTtsVoiceCatalog.pickVoice(modelId, rAccent, isFemale = true, slot = 0)
        val optionPaths = mapWithConcurrency(question.options.indices.toList(), profile.serializeRequests) { idx ->
            val opt = question.options[idx]
            synthesizeAndSaveIfMissing(
                sessionId = sessionId,
                fileName = "${spec.audioGroupId}_opt_$idx.${profile.fileExt}",
                modelId = modelId,
                text = "(${opt.label}) ${opt.textEn}",
                voice = rVoice,
                styleHint = "natural conversational response",
                profile = profile
            )
        }
        return question.copy(audioSpec = spec.copy(mainAudioPath = promptPath, optionAudioPaths = optionPaths))
    }

    private suspend fun synthesizePart3Audio(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): ExamQuestion {
        val convModelId = config.ttsConversationModel
        val convProfile = OpenRouterTtsVoiceCatalog.profileForModel(convModelId)
        val (mainPath, segPaths) = if (convProfile.mergeDialogue) {
            val merged =
                synthesizeMergedConversation(sessionId, spec, convModelId, convProfile, question.listeningTurns)
            merged to emptyList()
        } else {
            val segs = synthesizeSplitConversation(sessionId, spec, convModelId, convProfile, question.listeningTurns)
            segs.firstOrNull() to segs
        }
        val promptPath = synthesizeQuestionPrompt(sessionId, question, spec, config)
        return question.copy(
            audioSpec = spec.copy(
                mainAudioPath = mainPath,
                questionPromptAudioPath = promptPath,
                segmentAudioPaths = segPaths
            )
        )
    }

    private suspend fun synthesizePart4Audio(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): ExamQuestion {
        val convModelId = config.ttsConversationModel
        val convProfile = OpenRouterTtsVoiceCatalog.profileForModel(convModelId)
        val accent = question.listeningTurns.firstOrNull()?.accent ?: EnglishAccent.US
        val fullScript = question.listeningTurns.joinToString(" ... ") { it.textEn }
        val mainPath = synthesizeAndSaveIfMissing(
            sessionId = sessionId,
            fileName = "${spec.audioGroupId}_talk.${convProfile.fileExt}",
            modelId = convModelId,
            text = fullScript,
            voice = OpenRouterTtsVoiceCatalog.pickVoice(convModelId, accent, isFemale = false, slot = 1),
            styleHint = question.listeningTurns.firstOrNull()?.ttsStyleHint ?: "clear professional announcement",
            profile = convProfile
        )
        val promptPath = synthesizeQuestionPrompt(sessionId, question, spec, config)
        return question.copy(audioSpec = spec.copy(mainAudioPath = mainPath, questionPromptAudioPath = promptPath))
    }

    private suspend fun synthesizeMergedConversation(
        sessionId: String,
        spec: QuestionAudioSpec,
        modelId: String,
        profile: OpenRouterTtsProfile,
        turns: List<ListeningTurn>
    ): String {
        val accent = turns.firstOrNull()?.accent ?: EnglishAccent.US
        val script = turns.joinToString("\n") { it.textEn }
        return synthesizeAndSaveIfMissing(
            sessionId = sessionId,
            fileName = "${spec.audioGroupId}_conv.${profile.fileExt}",
            modelId = modelId,
            text = script,
            voice = OpenRouterTtsVoiceCatalog.pickVoice(modelId, accent, isFemale = true, slot = 0),
            styleHint = "natural workplace dialogue, distinct pauses between speakers",
            profile = profile
        )
    }

    private suspend fun synthesizeSplitConversation(
        sessionId: String,
        spec: QuestionAudioSpec,
        modelId: String,
        profile: OpenRouterTtsProfile,
        turns: List<ListeningTurn>
    ): List<String> {
        val prefix = "${spec.audioGroupId}_conv_seg_"
        val cached = cacheManager.findExistingAudioWithPrefix(sessionId, prefix)
        return if (cached.isNotEmpty()) {
            cached
        } else {
            mapWithConcurrency(turns.indices.toList(), profile.serializeRequests) { idx ->
                val turn = turns[idx]
                val isFemale = turn.speakerId.contains("B", ignoreCase = true)
                val voice = OpenRouterTtsVoiceCatalog.pickVoice(modelId, turn.accent, isFemale = isFemale, slot = 0)
                val paddedIdx = idx.toString().padStart(2, '0')
                synthesizeAndSaveIfMissing(
                    sessionId = sessionId,
                    fileName = "$prefix$paddedIdx.${profile.fileExt}",
                    modelId = modelId,
                    text = turn.textEn,
                    voice = voice,
                    styleHint = turn.ttsStyleHint,
                    profile = profile
                )
            }
        }
    }

    private suspend fun synthesizeQuestionPrompt(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): String {
        val modelId = config.ttsSingleModel
        val profile = OpenRouterTtsVoiceCatalog.profileForModel(modelId)
        return synthesizeAndSaveIfMissing(
            sessionId = sessionId,
            fileName = "${spec.audioGroupId}_q_${question.indexInUnit}.${profile.fileExt}",
            modelId = modelId,
            text = question.promptEn,
            voice = OpenRouterTtsVoiceCatalog.pickVoice(modelId, EnglishAccent.US, isFemale = true, slot = 1),
            styleHint = "clear test question narrator",
            profile = profile
        )
    }

    private suspend fun synthesizeAndSaveIfMissing(
        sessionId: String,
        fileName: String,
        modelId: String,
        text: String,
        voice: String,
        styleHint: String,
        profile: OpenRouterTtsProfile
    ): String {
        cacheManager.findExistingFile(sessionId, fileName)?.let { return it }
        val speakable = SpeechScriptCleaner.clean(text)
        val instructions = styleHint.takeIf { profile.supportsInstructions && it.isNotBlank() }
        val rawBytes = if (profile.serializeRequests) {
            freeTierMutex.withLock {
                restClient.generateSpeech(modelId, speakable, voice, profile.format, instructions)
            }
        } else {
            restClient.generateSpeech(modelId, speakable, voice, profile.format, instructions)
        }
        return cacheManager.saveAudioFile(
            sessionId = sessionId,
            fileName = fileName,
            audioBytes = rawBytes,
            rawPcmSampleRateHz = profile.rawPcmSampleRateHz
        )
    }

    private suspend fun <T, R> mapWithConcurrency(
        items: List<T>,
        sequential: Boolean,
        block: suspend (T) -> R
    ): List<R> = if (sequential) {
        items.map { block(it) }
    } else {
        coroutineScope {
            items.map { item -> async { block(item) } }.awaitAll()
        }
    }
}
