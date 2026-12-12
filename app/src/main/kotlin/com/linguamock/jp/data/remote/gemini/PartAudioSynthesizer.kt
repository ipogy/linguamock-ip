package com.linguamock.jp.data.remote.gemini

import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.remote.QuestionAudioSynthesizer
import com.linguamock.jp.domain.engine.SpeechScriptCleaner
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.ListeningTtsClient
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.QuestionAudioSpec
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Synthesizes and caches WAV clips per TOEIC Listening Part using [ListeningTtsClient]. */
class PartAudioSynthesizer(private val ttsClient: ListeningTtsClient, private val cacheManager: AudioCacheManager) :
    QuestionAudioSynthesizer {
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
        val accent = question.listeningTurns.firstOrNull()?.accent ?: EnglishAccent.US
        val optionPaths = coroutineScope {
            question.options.mapIndexed { idx, opt ->
                async {
                    val wav = ttsClient.synthesizeSingleSpeakerWav(
                        modelId = config.ttsSingleModel,
                        text = "(${opt.label}) ${SpeechScriptCleaner.clean(opt.textEn)}",
                        accent = accent,
                        styleHint = "neutral clear test narrator pace",
                        voiceName = "Kore"
                    )
                    cacheManager.saveAudioWav(sessionId, "${spec.audioGroupId}_opt_$idx.wav", wav)
                }
            }.awaitAll()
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
        val qAccent = question.listeningTurns.getOrNull(0)?.accent ?: EnglishAccent.US
        val rAccent = question.listeningTurns.getOrNull(1)?.accent ?: EnglishAccent.US
        val promptWav = ttsClient.synthesizeSingleSpeakerWav(
            modelId = config.ttsSingleModel,
            text = SpeechScriptCleaner.clean(question.promptEn),
            accent = qAccent,
            styleHint = "natural conversational question",
            voiceName = "Puck"
        )
        val promptPath = cacheManager.saveAudioWav(sessionId, "${spec.audioGroupId}_q.wav", promptWav)

        val optionPaths = coroutineScope {
            question.options.mapIndexed { idx, opt ->
                async {
                    val wav = ttsClient.synthesizeSingleSpeakerWav(
                        modelId = config.ttsSingleModel,
                        text = "(${opt.label}) ${SpeechScriptCleaner.clean(opt.textEn)}",
                        accent = rAccent,
                        styleHint = "natural conversational response",
                        voiceName = "Kore"
                    )
                    cacheManager.saveAudioWav(sessionId, "${spec.audioGroupId}_opt_$idx.wav", wav)
                }
            }.awaitAll()
        }
        return question.copy(audioSpec = spec.copy(mainAudioPath = promptPath, optionAudioPaths = optionPaths))
    }

    private suspend fun synthesizePart3Audio(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): ExamQuestion {
        val mainFileName = "${spec.audioGroupId}_conv.wav"
        val mainPath = cacheManager.findExistingFile(sessionId, mainFileName) ?: run {
            val convWav = ttsClient.synthesizeConversationWav(
                modelId = config.ttsConversationModel,
                turns = question.listeningTurns.map { it.copy(textEn = SpeechScriptCleaner.clean(it.textEn)) },
                speakerVoices = mapOf("SPEAKER_A" to "Puck", "SPEAKER_B" to "Kore")
            )
            cacheManager.saveAudioWav(sessionId, mainFileName, convWav)
        }
        val qWav = ttsClient.synthesizeSingleSpeakerWav(
            modelId = config.ttsSingleModel,
            text = SpeechScriptCleaner.clean(question.promptEn),
            accent = EnglishAccent.US,
            styleHint = "clear test question narrator",
            voiceName = "Aoede"
        )
        val qPath = cacheManager.saveAudioWav(sessionId, "${spec.audioGroupId}_q_${question.indexInUnit}.wav", qWav)
        return question.copy(audioSpec = spec.copy(mainAudioPath = mainPath, questionPromptAudioPath = qPath))
    }

    private suspend fun synthesizePart4Audio(
        sessionId: String,
        question: ExamQuestion,
        spec: QuestionAudioSpec,
        config: AiModelConfig
    ): ExamQuestion {
        val mainFileName = "${spec.audioGroupId}_talk.wav"
        val mainPath = cacheManager.findExistingFile(sessionId, mainFileName) ?: run {
            val accent = question.listeningTurns.firstOrNull()?.accent ?: EnglishAccent.US
            val fullScript = SpeechScriptCleaner.clean(
                question.listeningTurns.joinToString(" <short pause> ") { it.textEn }
            )
            val talkWav = ttsClient.synthesizeSingleSpeakerWav(
                modelId = config.ttsConversationModel,
                text = fullScript,
                accent = accent,
                styleHint = question.listeningTurns.firstOrNull()?.ttsStyleHint ?: "clear professional announcement",
                voiceName = "Fenrir"
            )
            cacheManager.saveAudioWav(sessionId, mainFileName, talkWav)
        }
        val qWav = ttsClient.synthesizeSingleSpeakerWav(
            modelId = config.ttsSingleModel,
            text = SpeechScriptCleaner.clean(question.promptEn),
            accent = EnglishAccent.US,
            styleHint = "clear test question narrator",
            voiceName = "Aoede"
        )
        val qPath = cacheManager.saveAudioWav(sessionId, "${spec.audioGroupId}_q_${question.indexInUnit}.wav", qWav)
        return question.copy(audioSpec = spec.copy(mainAudioPath = mainPath, questionPromptAudioPath = qPath))
    }
}
