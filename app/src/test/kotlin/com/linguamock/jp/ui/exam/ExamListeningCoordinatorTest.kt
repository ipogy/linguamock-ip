package com.linguamock.jp.ui.exam

import androidx.test.core.app.ApplicationProvider
import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.QuestionAudioSpec
import com.linguamock.jp.domain.model.QuestionOption
import com.linguamock.jp.domain.model.ToeicPart
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExamListeningCoordinatorTest {
    @Test
    fun buildReviewClips_part1_includesAllFourStatementsNotOnlyA() = runTest {
        val cache = AudioCacheManager(ApplicationProvider.getApplicationContext())
        val paths = listOf("/tmp/a.mp3", "/tmp/b.mp3", "/tmp/c.mp3", "/tmp/d.mp3")
        val part1Q = sampleQuestion(
            part = ToeicPart.PART_1,
            spec = QuestionAudioSpec(
                audioGroupId = "p1_0",
                mainAudioPath = paths.first(),
                optionAudioPaths = paths
            )
        )
        val clips = ExamListeningCoordinator.buildReviewClips(part1Q, cache)
        val speechClips = clips.filter { it.optionIndex != null }
        assertEquals(4, speechClips.size)
        assertEquals(paths, speechClips.map { it.filePath })
        assertEquals(listOf(0, 1, 2, 3), speechClips.map { it.optionIndex })
        assertTrue(speechClips.last().label.contains("(D)"))
        assertTrue(clips.none { it.label.contains("再生中") })
    }

    @Test
    fun buildReviewClips_part2_includesQuestionAndAllThreeResponses() = runTest {
        val cache = AudioCacheManager(ApplicationProvider.getApplicationContext())
        val optPaths = listOf("/tmp/a.mp3", "/tmp/b.mp3", "/tmp/c.mp3")
        val part2Q = sampleQuestion(
            part = ToeicPart.PART_2,
            spec = QuestionAudioSpec(
                audioGroupId = "p2_0",
                mainAudioPath = "/tmp/q.mp3",
                optionAudioPaths = optPaths
            )
        )
        val clips = ExamListeningCoordinator.buildReviewClips(part2Q, cache)
        assertEquals("/tmp/q.mp3", clips.first().filePath)
        val speechResponses = clips.filter { it.optionIndex != null }
        assertEquals(optPaths, speechResponses.map { it.filePath })
    }

    @Test
    fun buildReviewClips_part3_includesSegmentsAndQuestionPrompt() = runTest {
        val cache = AudioCacheManager(ApplicationProvider.getApplicationContext())
        val segs = listOf("/tmp/turn0.mp3", "/tmp/turn1.mp3")
        val part3Q = sampleQuestion(
            part = ToeicPart.PART_3,
            spec = QuestionAudioSpec(
                audioGroupId = "p3_0",
                mainAudioPath = segs.first(),
                segmentAudioPaths = segs,
                questionPromptAudioPath = "/tmp/p3_q0.mp3"
            )
        )
        val clips = ExamListeningCoordinator.buildReviewClips(part3Q, cache)
        val clipPaths = clips.map { it.filePath }
        assertTrue(clipPaths.containsAll(segs))
        assertEquals("/tmp/p3_q0.mp3", clipPaths.last())
    }

    private fun sampleQuestion(part: ToeicPart, spec: QuestionAudioSpec): ExamQuestion = ExamQuestion(
        questionId = "q_${part.name}",
        setGroupId = spec.audioGroupId,
        section = ExamSection.LISTENING,
        unit = ExamUnit.UNIT_1,
        part = part,
        indexInUnit = 0,
        globalNumber = 1,
        difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
        topic = "Office",
        promptEn = "Where is the meeting?",
        options = listOf("Option A", "Option B", "Option C", "Option D").mapIndexed { i, t ->
            QuestionOption(('A' + i).toString(), t)
        },
        correctIndex = 0,
        explanationJa = "解説",
        audioSpec = spec
    )
}
