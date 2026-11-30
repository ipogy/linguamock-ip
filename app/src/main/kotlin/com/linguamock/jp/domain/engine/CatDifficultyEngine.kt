package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.EstimatedScoreSummary
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.PartAccuracyStat
import com.linguamock.jp.domain.model.ToeicPart
import com.linguamock.jp.domain.model.UserAnswerRecord
import kotlin.math.roundToInt

/**
 * Evaluates Unit 1 performance to branch Unit 2 adaptive difficulty and estimates
 * unofficial TOEIC L&R scores (5-495 per section, 10-990 total in 5-point increments).
 */
object CatDifficultyEngine {
    private const val MIN_SECTION_SCORE = 5
    private const val MAX_SECTION_SCORE = 495
    private const val SCORE_STEP = 5
    private const val SCORE_SPAN = MAX_SECTION_SCORE - MIN_SECTION_SCORE
    private const val BAND_HALF_WIDTH = 35
    private const val MIN_TOTAL_SCORE = 10
    private const val MAX_TOTAL_SCORE = 990

    private const val TIER_5_THRESHOLD = 0.86
    private const val TIER_4_THRESHOLD = 0.70
    private const val TIER_3_THRESHOLD = 0.52
    private const val TIER_2_THRESHOLD = 0.34
    private const val MAX_RAW_WEIGHTED_RATIO = 1.12

    /** Determines Unit 2 difficulty tier from Unit 1 accuracy. */
    fun determineNextTier(unit1Questions: List<ExamQuestion>, answers: Map<String, UserAnswerRecord>): DifficultyTier {
        if (unit1Questions.isEmpty()) return DifficultyTier.TIER_3_INTERMEDIATE
        val correctCount = countCorrect(unit1Questions, answers)
        val ratio = correctCount.toDouble() / unit1Questions.size.toDouble()
        return when {
            ratio >= TIER_5_THRESHOLD -> DifficultyTier.TIER_5_ADVANCED
            ratio >= TIER_4_THRESHOLD -> DifficultyTier.TIER_4_UPPER_MID
            ratio >= TIER_3_THRESHOLD -> DifficultyTier.TIER_3_INTERMEDIATE
            ratio >= TIER_2_THRESHOLD -> DifficultyTier.TIER_2_DEVELOPING
            else -> DifficultyTier.TIER_1_FOUNDATION
        }
    }

    /** Counts correctly answered questions in a list. */
    fun countCorrect(questions: List<ExamQuestion>, answers: Map<String, UserAnswerRecord>): Int =
        questions.count { q -> answers[q.questionId]?.selectedIndex == q.correctIndex }

    /** Computes full score summary and part-by-part breakdown for a finished session. */
    fun computeSummary(session: ExamSessionState): EstimatedScoreSummary {
        val l1Correct = countCorrect(session.listeningUnit1, session.answers)
        val l2Correct = countCorrect(session.listeningUnit2, session.answers)
        val r1Correct = countCorrect(session.readingUnit1, session.answers)
        val r2Correct = countCorrect(session.readingUnit2, session.answers)

        val lScore = estimateSectionScore(
            u1Correct = l1Correct,
            u1Total = session.listeningUnit1.size,
            u2Correct = l2Correct,
            u2Total = session.listeningUnit2.size,
            u2Tier = session.lTier
        )
        val rScore = estimateSectionScore(
            u1Correct = r1Correct,
            u1Total = session.readingUnit1.size,
            u2Correct = r2Correct,
            u2Total = session.readingUnit2.size,
            u2Tier = session.rTier
        )
        val total = (lScore + rScore).coerceIn(MIN_TOTAL_SCORE, MAX_TOTAL_SCORE)
        val bandLow = (total - BAND_HALF_WIDTH).coerceAtLeast(MIN_TOTAL_SCORE)
        val bandHigh = (total + BAND_HALF_WIDTH).coerceAtMost(MAX_TOTAL_SCORE)

        val allQuestions = session.allQuestions()
        val partStats = ToeicPart.entries.mapNotNull { part ->
            val partQuestions = allQuestions.filter { it.part == part }
            if (partQuestions.isEmpty()) {
                null
            } else {
                PartAccuracyStat(
                    part = part,
                    correctCount = countCorrect(partQuestions, session.answers),
                    totalCount = partQuestions.size
                )
            }
        }

        return EstimatedScoreSummary(
            totalScore = total,
            bandLow = bandLow,
            bandHigh = bandHigh,
            listeningScore = lScore,
            readingScore = rScore,
            lUnit1Correct = l1Correct,
            lUnit1Total = session.listeningUnit1.size,
            lUnit2Correct = l2Correct,
            lUnit2Total = session.listeningUnit2.size,
            rUnit1Correct = r1Correct,
            rUnit1Total = session.readingUnit1.size,
            rUnit2Correct = r2Correct,
            rUnit2Total = session.readingUnit2.size,
            lTier = session.lTier,
            rTier = session.rTier,
            partStats = partStats
        )
    }

    internal fun estimateSectionScore(
        u1Correct: Int,
        u1Total: Int,
        u2Correct: Int,
        u2Total: Int,
        u2Tier: DifficultyTier
    ): Int {
        val totalQ = u1Total + u2Total
        if (totalQ <= 0) return MIN_SECTION_SCORE

        val weightedCorrect = u1Correct.toDouble() + (u2Correct.toDouble() * u2Tier.scoreWeight)
        val weightedDenominator = u1Total.toDouble() + (u2Total.toDouble() * MAX_RAW_WEIGHTED_RATIO)
        val normalized = (weightedCorrect / weightedDenominator).coerceIn(0.0, 1.0)
        val rawScore = MIN_SECTION_SCORE + (normalized * SCORE_SPAN)
        val rounded = (rawScore / SCORE_STEP).roundToInt() * SCORE_STEP
        return rounded.coerceIn(MIN_SECTION_SCORE, MAX_SECTION_SCORE)
    }
}
