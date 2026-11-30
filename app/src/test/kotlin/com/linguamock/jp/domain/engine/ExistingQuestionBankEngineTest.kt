package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.ExamMode
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.QuestionOption
import com.linguamock.jp.domain.model.ToeicPart
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExistingQuestionBankEngineTest {
    @Test
    fun summarizePool_deduplicatesIdenticalGroupsAcrossSessions() {
        val q1 = makeQuestion("p5_1", ToeicPart.PART_5, "Prompt 1")
        val q2 = makeQuestion("p5_2", ToeicPart.PART_5, "Prompt 2")
        val s1 = makeSession("s1", readingU1 = listOf(q1, q2))
        val s2 = makeSession("s2", readingU1 = listOf(q1.copy(questionId = "dup_1"), q2.copy(questionId = "dup_2")))

        val summary = ExistingQuestionBankEngine.summarizePool(listOf(s1, s2), questionValidator = { true })

        assertEquals(2, summary.totalQuestions)
        assertEquals(2, summary.countForPart(ToeicPart.PART_5))
    }

    @Test
    fun buildRandomPartPractice_preservesPart3GroupAndMarksOfflinePool() {
        val setA = (1..3).map { idx ->
            makeQuestion("p3_setA", ToeicPart.PART_3, "Conv A Q$idx")
        }
        val setB = (1..3).map { idx ->
            makeQuestion("p3_setB", ToeicPart.PART_3, "Conv B Q$idx")
        }
        val session = makeSession("s1", listeningU1 = setA + setB)

        val built = ExistingQuestionBankEngine.buildRandomPartPracticeSession(
            part = ToeicPart.PART_3,
            sessions = listOf(session),
            nowMs = 1000L,
            questionValidator = { true },
            random = Random(42)
        )

        assertNotNull(built)
        val nonNull = built!!
        assertTrue(nonNull.useExistingPoolOnly)
        assertEquals(ExamStage.GENERATING_L_U1, nonNull.stage)
        assertEquals(6, nonNull.listeningUnit1.size)
        val groupCounts = nonNull.listeningUnit1.groupBy { it.setGroupId }.values.map { it.size }
        assertEquals(listOf(3, 3), groupCounts)
    }

    @Test
    fun buildRandomPartPractice_returnsNullWhenPoolEmpty() {
        val built = ExistingQuestionBankEngine.buildRandomPartPracticeSession(
            part = ToeicPart.PART_2,
            sessions = emptyList(),
            nowMs = 1000L,
            questionValidator = { true }
        )
        assertNull(built)
    }

    @Test
    fun buildRandomIpMock_allocatesUniqueGroupsWithoutOverlapBetweenUnits() {
        val p5Questions = (1..12).map { idx ->
            makeQuestion("p5_$idx", ToeicPart.PART_5, "Grammar Q$idx")
        }
        val session = makeSession("s_all", readingU1 = p5Questions)

        val built = ExistingQuestionBankEngine.buildRandomIpMockSession(
            sessions = listOf(session),
            nowMs = 2000L,
            questionValidator = { true },
            random = Random(7)
        )

        assertNotNull(built)
        val nonNull = built!!
        assertTrue(nonNull.useExistingPoolOnly)
        assertEquals(5, nonNull.readingUnit1.size)
        assertEquals(7, nonNull.readingUnit2.size)
        val u1Prompts = nonNull.readingUnit1.map { it.promptEn }.toSet()
        val u2Prompts = nonNull.readingUnit2.map { it.promptEn }.toSet()
        assertTrue(u1Prompts.intersect(u2Prompts).isEmpty())
    }

    @Test
    fun hasUsablePhotoOnDisk_acceptsBundledAssetsAndRejectsMissingFiles() {
        val assetQ = makeQuestion("p1_a", ToeicPart.PART_1, "Photo A", photo = "assets/part1_photos/photo_01.jpg")
        val missingFileQ = makeQuestion("p1_b", ToeicPart.PART_1, "Photo B", photo = "/nonexistent/deleted_photo.jpg")

        assertTrue(ExistingQuestionBankEngine.hasUsablePhotoOnDisk(assetQ))
        assertEquals(false, ExistingQuestionBankEngine.hasUsablePhotoOnDisk(missingFileQ))
    }

    private fun makeQuestion(groupId: String, part: ToeicPart, prompt: String, photo: String? = null): ExamQuestion =
        ExamQuestion(
            questionId = "q_${groupId}_$prompt",
            setGroupId = groupId,
            section = part.section,
            unit = ExamUnit.UNIT_1,
            part = part,
            indexInUnit = 0,
            globalNumber = 1,
            difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
            topic = "Office",
            promptEn = prompt,
            options = listOf("A", "B", "C", "D").map { QuestionOption(it, "Choice $it for $prompt") },
            correctIndex = 0,
            explanationJa = "解説",
            photoPathOrAsset = photo
        )

    private fun makeSession(
        id: String,
        listeningU1: List<ExamQuestion> = emptyList(),
        readingU1: List<ExamQuestion> = emptyList()
    ): ExamSessionState = ExamSessionState(
        sessionId = id,
        title = "Mock $id",
        mode = ExamMode.IP_MOCK,
        createdAtEpochMs = 0L,
        updatedAtEpochMs = 0L,
        stage = ExamStage.COMPLETED,
        listeningUnit1 = listeningU1,
        readingUnit1 = readingU1
    )
}
