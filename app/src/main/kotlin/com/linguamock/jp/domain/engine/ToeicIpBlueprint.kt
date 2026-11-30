package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.ToeicPart

/** Specification for a Part 7 passage set within a Reading unit. */
data class Part7SetSpec(val passageCount: Int, val questionCount: Int) {
    val passageSetType: String
        get() = when (passageCount) {
            1 -> "SINGLE"
            2 -> "DOUBLE"
            else -> "TRIPLE"
        }
}

/** Exact structure blueprint for a TOEIC IP Online unit or Part Practice session. */
data class UnitBlueprint(
    val section: ExamSection,
    val unit: ExamUnit,
    val timeLimitSeconds: Int,
    val part1Count: Int = 0,
    val part2Count: Int = 0,
    val part3Sets: Int = 0,
    val part4Sets: Int = 0,
    val part5Count: Int = 0,
    val part6Sets: Int = 0,
    val part7Specs: List<Part7SetSpec> = emptyList()
) {
    val totalQuestions: Int
        get() = part1Count +
            part2Count +
            part3Sets * ToeicIpBlueprint.QUESTIONS_PER_AUDIO_SET +
            part4Sets * ToeicIpBlueprint.QUESTIONS_PER_AUDIO_SET +
            part5Count +
            part6Sets * ToeicIpBlueprint.QUESTIONS_PER_PART6_SET +
            part7Specs.sumOf { it.questionCount }
}

/** Official TOEIC L&R IP Online (CAT 90-question / ~60-minute) and Part Practice blueprints. */
object ToeicIpBlueprint {
    const val QUESTIONS_PER_AUDIO_SET = 3
    const val QUESTIONS_PER_PART6_SET = 4
    const val READING_UNIT_1_SECONDS = 23 * 60
    const val READING_UNIT_2_SECONDS = 14 * 60
    const val PART_PRACTICE_READING_SECONDS = 10 * 60

    val listeningUnit1 = UnitBlueprint(
        section = ExamSection.LISTENING,
        unit = ExamUnit.UNIT_1,
        timeLimitSeconds = 0,
        part1Count = 3,
        part2Count = 4,
        part3Sets = 3,
        part4Sets = 3
    )

    val listeningUnit2 = UnitBlueprint(
        section = ExamSection.LISTENING,
        unit = ExamUnit.UNIT_2,
        timeLimitSeconds = 0,
        part1Count = 0,
        part2Count = 5,
        part3Sets = 3,
        part4Sets = 2
    )

    /** Reading Unit 1: Part 5 (5) + Part 6 (4) + Part 7 (16 = 3+4+4+5) = 25 questions, 23 minutes. */
    val readingUnit1 = UnitBlueprint(
        section = ExamSection.READING,
        unit = ExamUnit.UNIT_1,
        timeLimitSeconds = READING_UNIT_1_SECONDS,
        part5Count = 5,
        part6Sets = 1,
        part7Specs = listOf(
            Part7SetSpec(passageCount = 1, questionCount = 3),
            Part7SetSpec(passageCount = 1, questionCount = 4),
            Part7SetSpec(passageCount = 1, questionCount = 4),
            Part7SetSpec(passageCount = 2, questionCount = 5)
        )
    )

    /** Reading Unit 2: Part 5 (7) + Part 6 (4) + Part 7 (9 = 4+5) = 20 questions, 14 minutes. */
    val readingUnit2 = UnitBlueprint(
        section = ExamSection.READING,
        unit = ExamUnit.UNIT_2,
        timeLimitSeconds = READING_UNIT_2_SECONDS,
        part5Count = 7,
        part6Sets = 1,
        part7Specs = listOf(
            Part7SetSpec(passageCount = 1, questionCount = 4),
            Part7SetSpec(passageCount = 2, questionCount = 5)
        )
    )

    /** Focused mini-practice blueprint for quick study by Part. */
    fun partPractice(part: ToeicPart): UnitBlueprint = when (part) {
        ToeicPart.PART_1 -> UnitBlueprint(
            section = ExamSection.LISTENING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = 0,
            part1Count = 3
        )
        ToeicPart.PART_2 -> UnitBlueprint(
            section = ExamSection.LISTENING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = 0,
            part2Count = 5
        )
        ToeicPart.PART_3 -> UnitBlueprint(
            section = ExamSection.LISTENING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = 0,
            part3Sets = 3
        )
        ToeicPart.PART_4 -> UnitBlueprint(
            section = ExamSection.LISTENING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = 0,
            part4Sets = 3
        )
        ToeicPart.PART_5 -> UnitBlueprint(
            section = ExamSection.READING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = PART_PRACTICE_READING_SECONDS,
            part5Count = 7
        )
        ToeicPart.PART_6 -> UnitBlueprint(
            section = ExamSection.READING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = PART_PRACTICE_READING_SECONDS,
            part6Sets = 2
        )
        ToeicPart.PART_7 -> UnitBlueprint(
            section = ExamSection.READING,
            unit = ExamUnit.UNIT_1,
            timeLimitSeconds = PART_PRACTICE_READING_SECONDS,
            part7Specs = listOf(
                Part7SetSpec(passageCount = 1, questionCount = 4),
                Part7SetSpec(passageCount = 2, questionCount = 5)
            )
        )
    }
}
