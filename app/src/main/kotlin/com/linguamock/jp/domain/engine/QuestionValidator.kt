package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.Part1QuestionDto
import com.linguamock.jp.domain.model.Part2BatchResponseDto
import com.linguamock.jp.domain.model.Part3SetResponseDto
import com.linguamock.jp.domain.model.Part3TurnDto
import com.linguamock.jp.domain.model.Part4SetResponseDto
import com.linguamock.jp.domain.model.Part5BatchResponseDto
import com.linguamock.jp.domain.model.Part6SetResponseDto
import com.linguamock.jp.domain.model.Part7SetResponseDto

/** Deterministic validator enforcing TOEIC structural invariants on LLM JSON outputs. */
object QuestionValidator {
    private const val PART1_CHOICES = 4
    private const val PART2_CHOICES = 3
    private const val STANDARD_CHOICES = 4
    private const val PART3_4_QUESTIONS = 3
    private const val PART6_QUESTIONS = 4
    private const val MARKER_THREE = 3
    private const val MARKER_FOUR = 4
    private const val PART5_BLANK_TOKEN = "-------"

    fun validatePart1(dto: Part1QuestionDto): List<String> {
        val errors = mutableListOf<String>()
        if (dto.statements.size != PART1_CHOICES) {
            errors += "Part 1 must have exactly $PART1_CHOICES statements."
        }
        if (dto.correctIndex !in 0 until PART1_CHOICES) {
            errors += "Part 1 correctIndex out of range: ${dto.correctIndex}"
        }
        if (dto.statements.any { it.textEn.isBlank() }) {
            errors += "Part 1 statement textEn cannot be blank."
        }
        if (dto.statements.any { SpeechScriptCleaner.containsSpeakerLabel(it.textEn) }) {
            errors += "Part 1 statement contains a speaker label; labels are spoken by TTS."
        }
        return errors
    }

    fun validatePart2Batch(dto: Part2BatchResponseDto, expectedCount: Int): List<String> {
        val errors = mutableListOf<String>()
        if (dto.questions.size != expectedCount) {
            errors += "Part 2 expected $expectedCount questions, got ${dto.questions.size}."
        }
        dto.questions.forEachIndexed { idx, q ->
            if (q.promptEn.isBlank()) errors += "Part 2[$idx] promptEn blank."
            if (SpeechScriptCleaner.containsSpeakerLabel(q.promptEn)) {
                errors += "Part 2[$idx] promptEn contains a speaker label; labels are spoken by TTS."
            }
            if (q.options.size != PART2_CHOICES) errors += "Part 2[$idx] must have $PART2_CHOICES options."
            if (q.correctIndex !in 0 until PART2_CHOICES) errors += "Part 2[$idx] correctIndex out of range."
            if (q.options.any { it.textEn.isBlank() }) errors += "Part 2[$idx] has blank option."
            if (q.options.any { SpeechScriptCleaner.containsSpeakerLabel(it.textEn) }) {
                errors += "Part 2[$idx] option contains a speaker label; labels are spoken by TTS."
            }
        }
        return errors
    }

    fun validatePart3Set(dto: Part3SetResponseDto, expectGraphic: Boolean): List<String> {
        val errors = mutableListOf<String>()
        val speakerIds = dto.speakers.map { it.speakerId }.toSet()
        if (dto.speakers.size != 2) errors += "Part 3 requires 2 speakers."
        if (dto.turns.isEmpty()) errors += "Part 3 turns cannot be empty."
        if (hasInvalidTurn(dto.turns, speakerIds)) {
            errors += "Part 3 contains undefined speakerId, empty turn text, or a speaker label."
        }
        if (expectGraphic && dto.graphic == null) {
            errors += "Part 3 graphic expected but graphic object is null."
        }
        dto.graphic?.let { g ->
            if (g.headers.isEmpty() || g.rows.any { it.size != g.headers.size }) {
                errors += "Part 3 graphic row width does not match headers."
            }
        }
        if (dto.questions.size != PART3_4_QUESTIONS) {
            errors += "Part 3 must have $PART3_4_QUESTIONS questions."
        }
        dto.questions.forEachIndexed { idx, q ->
            if (q.options.size != STANDARD_CHOICES) errors += "Part 3 Q[$idx] needs $STANDARD_CHOICES options."
            if (q.correctIndex !in 0 until STANDARD_CHOICES) errors += "Part 3 Q[$idx] correctIndex invalid."
            if (q.options.map { it.textEn.trim() }.distinct().size != STANDARD_CHOICES) {
                errors += "Part 3 Q[$idx] contains duplicate option text."
            }
        }
        return errors
    }

    private fun hasInvalidTurn(turns: List<Part3TurnDto>, speakerIds: Set<String>): Boolean = turns.any {
        it.speakerId !in speakerIds ||
            it.textEn.isBlank() ||
            SpeechScriptCleaner.containsSpeakerLabel(it.textEn)
    }

    fun validatePart4Set(dto: Part4SetResponseDto, expectGraphic: Boolean): List<String> {
        val errors = mutableListOf<String>()
        if (dto.segments.isEmpty() || dto.segments.any { it.textEn.isBlank() }) {
            errors += "Part 4 segments cannot be empty."
        }
        if (dto.segments.any { SpeechScriptCleaner.containsSpeakerLabel(it.textEn) }) {
            errors += "Part 4 segment text contains a speaker label; labels are spoken by TTS."
        }
        if (expectGraphic && dto.graphic == null) {
            errors += "Part 4 graphic expected but graphic object is null."
        }
        dto.graphic?.let { g ->
            if (g.headers.isEmpty() || g.rows.any { it.size != g.headers.size }) {
                errors += "Part 4 graphic row width does not match headers."
            }
        }
        if (dto.questions.size != PART3_4_QUESTIONS) {
            errors += "Part 4 must have $PART3_4_QUESTIONS questions."
        }
        dto.questions.forEachIndexed { idx, q ->
            if (q.options.size != STANDARD_CHOICES) errors += "Part 4 Q[$idx] needs $STANDARD_CHOICES options."
            if (q.correctIndex !in 0 until STANDARD_CHOICES) errors += "Part 4 Q[$idx] correctIndex invalid."
        }
        return errors
    }

    fun validatePart5Batch(dto: Part5BatchResponseDto, expectedCount: Int): List<String> {
        val errors = mutableListOf<String>()
        if (dto.questions.size != expectedCount) {
            errors += "Part 5 expected $expectedCount questions, got ${dto.questions.size}."
        }
        dto.questions.forEachIndexed { idx, q ->
            val blankMatches = Regex(Regex.escape(PART5_BLANK_TOKEN)).findAll(q.sentenceWithBlankEn).count()
            if (blankMatches != 1) {
                errors += "Part 5[$idx] must contain '$PART5_BLANK_TOKEN' exactly once (found $blankMatches)."
            }
            if (q.options.size != STANDARD_CHOICES) errors += "Part 5[$idx] needs $STANDARD_CHOICES options."
            if (q.correctIndex !in 0 until STANDARD_CHOICES) errors += "Part 5[$idx] correctIndex invalid."
            if (q.options.map { it.textEn.trim().lowercase() }.distinct().size != STANDARD_CHOICES) {
                errors += "Part 5[$idx] has duplicate choice text."
            }
        }
        return errors
    }

    fun validatePart6Set(dto: Part6SetResponseDto): List<String> {
        val errors = mutableListOf<String>()
        if (dto.questions.size != PART6_QUESTIONS) {
            errors += "Part 6 must have $PART6_QUESTIONS questions."
        }
        for (marker in 1..PART6_QUESTIONS) {
            val count = Regex("\\[$marker]").findAll(dto.passageWithMarkersEn).count()
            if (count != 1) {
                errors += "Part 6 passage must contain [$marker] exactly once (found $count)."
            }
        }
        val markerSet = dto.questions.map { it.markerNumber }.toSet()
        if (markerSet != setOf(1, 2, MARKER_THREE, MARKER_FOUR)) {
            errors += "Part 6 questions must map cleanly to markers 1..4."
        }
        dto.questions.forEachIndexed { idx, q ->
            if (q.options.size != STANDARD_CHOICES) errors += "Part 6[$idx] needs $STANDARD_CHOICES options."
            if (q.correctIndex !in 0 until STANDARD_CHOICES) errors += "Part 6[$idx] correctIndex invalid."
        }
        return errors
    }

    fun validatePart7Set(dto: Part7SetResponseDto, spec: Part7SetSpec): List<String> {
        val errors = mutableListOf<String>()
        if (dto.documents.size != spec.passageCount) {
            errors += "Part 7 expected ${spec.passageCount} documents, got ${dto.documents.size}."
        }
        if (dto.questions.size != spec.questionCount) {
            errors += "Part 7 expected ${spec.questionCount} questions, got ${dto.questions.size}."
        }
        if (dto.documents.any { it.bodyTextEn.isBlank() }) {
            errors += "Part 7 document body cannot be blank."
        }
        dto.questions.forEachIndexed { idx, q ->
            if (q.options.size != STANDARD_CHOICES) errors += "Part 7[$idx] needs $STANDARD_CHOICES options."
            if (q.correctIndex !in 0 until STANDARD_CHOICES) errors += "Part 7[$idx] correctIndex invalid."
            if (q.evidenceDocIndex !in dto.documents.indices) {
                errors += "Part 7[$idx] evidenceDocIndex ${q.evidenceDocIndex} out of bounds."
            }
            if (q.questionType == "SENTENCE_INSERTION") {
                val docText = dto.documents.getOrNull(q.evidenceDocIndex)?.bodyTextEn.orEmpty()
                val hasAllMarkers = (1..PART6_QUESTIONS).all { m -> docText.contains("[$m]") }
                if (!hasAllMarkers) {
                    errors += "Part 7[$idx] SENTENCE_INSERTION requires [1]..[4] markers in target document."
                }
            }
        }
        return errors
    }
}
