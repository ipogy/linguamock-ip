package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.Part2BatchResponseDto
import com.linguamock.jp.domain.model.Part2OptionDto
import com.linguamock.jp.domain.model.Part2QuestionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechScriptCleanerTest {
    @Test
    fun clean_removesEnglishSpeakerLabels() {
        val script = "Man: The meeting starts at nine.\nWoman: Thanks, I'll be there."

        val cleaned = SpeechScriptCleaner.clean(script)

        assertEquals("The meeting starts at nine.\nThanks, I'll be there.", cleaned)
        assertFalse(SpeechScriptCleaner.containsSpeakerLabel(cleaned))
    }

    @Test
    fun clean_keepsLegitimateColonText() {
        val script = "Attention: the store closes at six."

        assertEquals(script, SpeechScriptCleaner.clean(script))
        assertFalse(SpeechScriptCleaner.containsSpeakerLabel(script))
    }

    @Test
    fun validator_rejectsSpeakerLabelsInPart2PromptAndOptions() {
        val dto = Part2BatchResponseDto(
            questions = listOf(
                Part2QuestionDto(
                    questionType = "WH_QUESTION",
                    promptAccent = "US",
                    responseAccent = "UK",
                    promptEn = "Woman: When does the meeting start?",
                    promptJa = "会議はいつ始まりますか。",
                    options = listOf(
                        Part2OptionDto("A", "At nine.", "9時です。", "CORRECT_DIRECT"),
                        Part2OptionDto("B", "Man: In the lobby.", "ロビーで。", "CONTEXT_MISMATCH"),
                        Part2OptionDto("C", "Yes, I did.", "はい。", "WRONG_WH_TARGET")
                    ),
                    correctIndex = 0,
                    explanationJa = "解説"
                )
            )
        )

        val errors = QuestionValidator.validatePart2Batch(dto, expectedCount = 1)

        assertTrue(errors.any { it.contains("promptEn contains a speaker label") })
        assertTrue(errors.any { it.contains("option contains a speaker label") })
    }
}
