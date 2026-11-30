package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.ExamMode
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.ToeicPart
import java.io.File
import java.util.UUID
import kotlin.random.Random

/** Summary of unique reusable questions available across previously generated sessions. */
data class ExistingPoolSummary(val totalQuestions: Int = 0, val countByPart: Map<ToeicPart, Int> = emptyMap()) {
    fun countForPart(part: ToeicPart): Int = countByPart[part] ?: 0
}

/**
 * Deduplicates and samples existing generated questions by cohesive [ExamQuestion.setGroupId]
 * so users can launch zero-cost random drills or full mock exams from previously saved questions.
 */
object ExistingQuestionBankEngine {
    private const val ASSETS_PREFIX = "assets/"

    /** Default disk check verifying Part 1 photos are either bundled assets or existing files. */
    fun hasUsablePhotoOnDisk(question: ExamQuestion): Boolean = if (question.part != ToeicPart.PART_1) {
        true
    } else {
        val path = question.photoPathOrAsset
        path != null && (path.startsWith(ASSETS_PREFIX) || File(path).exists())
    }

    /** Returns true if cached listening audio files for this question currently exist on disk. */
    fun hasAudioFilesOnDisk(question: ExamQuestion): Boolean {
        val spec = question.audioSpec
        val paths = if (spec == null) {
            emptyList()
        } else {
            (listOfNotNull(spec.mainAudioPath) + spec.optionAudioPaths + spec.segmentAudioPaths)
                .filter { it.isNotBlank() }
        }
        return question.section != ExamSection.LISTENING || (paths.isNotEmpty() && paths.all { File(it).exists() })
    }

    fun summarizePool(
        sessions: List<ExamSessionState>,
        questionValidator: (ExamQuestion) -> Boolean = ::hasUsablePhotoOnDisk
    ): ExistingPoolSummary {
        val groupedByPart = collectUniqueGroupsByPart(sessions, questionValidator)
        val counts = ToeicPart.entries.associateWith { part ->
            groupedByPart[part].orEmpty().sumOf { it.size }
        }
        return ExistingPoolSummary(
            totalQuestions = counts.values.sum(),
            countByPart = counts
        )
    }

    fun buildRandomPartPracticeSession(
        part: ToeicPart,
        sessions: List<ExamSessionState>,
        nowMs: Long,
        sessionId: String = UUID.randomUUID().toString(),
        questionValidator: (ExamQuestion) -> Boolean = ::hasUsablePhotoOnDisk,
        random: Random = Random.Default
    ): ExamSessionState? {
        val groups = collectUniqueGroupsByPart(sessions, questionValidator)[part].orEmpty()
        val blueprint = ToeicIpBlueprint.partPractice(part)
        val selected = takeGroupsUpToLimit(prioritizeAndShuffle(groups, random), blueprint.totalQuestions)
            .flatten()
            .let { renumberUnitQuestions(it, ExamUnit.UNIT_1, startGlobalNumber = 1) }
        val isReading = part.section == ExamSection.READING
        return selected.takeIf { it.isNotEmpty() }?.let { picked ->
            ExamSessionState(
                sessionId = sessionId,
                title = "${part.labelJa}（既存ランダム）",
                mode = ExamMode.PART_PRACTICE,
                createdAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs,
                stage = ExamStage.GENERATING_L_U1,
                practicePart = part,
                listeningUnit1 = if (isReading) emptyList() else picked,
                readingUnit1 = if (isReading) picked else emptyList(),
                readingRemainingSeconds = if (isReading) blueprint.timeLimitSeconds else 0,
                useExistingPoolOnly = true
            )
        }
    }

    fun buildRandomIpMockSession(
        sessions: List<ExamSessionState>,
        nowMs: Long,
        sessionId: String = UUID.randomUUID().toString(),
        questionValidator: (ExamQuestion) -> Boolean = ::hasUsablePhotoOnDisk,
        random: Random = Random.Default
    ): ExamSessionState? {
        val pools = collectUniqueGroupsByPart(sessions, questionValidator)
            .mapValues { (_, groups) -> prioritizeAndShuffle(groups, random).toMutableList() }
        val l1Raw = drainForBlueprint(ToeicIpBlueprint.listeningUnit1, pools)
        val l2Raw = drainForBlueprint(ToeicIpBlueprint.listeningUnit2, pools)
        val r1Raw = drainForBlueprint(ToeicIpBlueprint.readingUnit1, pools)
        val r2Raw = drainForBlueprint(ToeicIpBlueprint.readingUnit2, pools)
        if (listOf(l1Raw, l2Raw, r1Raw, r2Raw).all { it.isEmpty() }) return null

        val l1 = renumberUnitQuestions(l1Raw, ExamUnit.UNIT_1, startGlobalNumber = 1)
        val l2 = renumberUnitQuestions(l2Raw, ExamUnit.UNIT_2, startGlobalNumber = l1.size + 1)
        val r1 = renumberUnitQuestions(r1Raw, ExamUnit.UNIT_1, startGlobalNumber = l1.size + l2.size + 1)
        val r2 = renumberUnitQuestions(r2Raw, ExamUnit.UNIT_2, startGlobalNumber = l1.size + l2.size + r1.size + 1)
        return ExamSessionState(
            sessionId = sessionId,
            title = "IP形式 模擬テスト（既存ランダム）",
            mode = ExamMode.IP_MOCK,
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs,
            stage = ExamStage.GENERATING_L_U1,
            listeningUnit1 = l1,
            listeningUnit2 = l2,
            readingUnit1 = r1,
            readingUnit2 = r2,
            readingRemainingSeconds = if (r1.isNotEmpty()) ToeicIpBlueprint.readingUnit1.timeLimitSeconds else 0,
            useExistingPoolOnly = true
        )
    }

    private fun collectUniqueGroupsByPart(
        sessions: List<ExamSessionState>,
        questionValidator: (ExamQuestion) -> Boolean
    ): Map<ToeicPart, List<List<ExamQuestion>>> {
        val uniqueGroups = LinkedHashMap<String, List<ExamQuestion>>()
        sessions.forEach { session ->
            val groups = session.allQuestions().groupBy { "${it.part.name}_${it.setGroupId}" }.values
            groups.forEach { group ->
                if (group.isNotEmpty() && group.all(questionValidator)) {
                    val key = groupFingerprint(group)
                    val existing = uniqueGroups[key]
                    val existingHasAudio = existing?.all(::hasAudioFilesOnDisk) == true
                    if (existing == null || (!existingHasAudio && group.all(::hasAudioFilesOnDisk))) {
                        uniqueGroups[key] = group
                    }
                }
            }
        }
        return uniqueGroups.values.groupBy { it.first().part }
    }

    private fun prioritizeAndShuffle(groups: List<List<ExamQuestion>>, random: Random): List<List<ExamQuestion>> {
        val withAudio = groups.filter { it.all(::hasAudioFilesOnDisk) }.shuffled(random)
        val withoutAudio = groups.filterNot { it.all(::hasAudioFilesOnDisk) }.shuffled(random)
        return withAudio + withoutAudio
    }

    private fun drainForBlueprint(
        blueprint: UnitBlueprint,
        pools: Map<ToeicPart, MutableList<List<ExamQuestion>>>
    ): List<ExamQuestion> {
        val result = mutableListOf<ExamQuestion>()
        val targets = listOf(
            ToeicPart.PART_1 to blueprint.part1Count,
            ToeicPart.PART_2 to blueprint.part2Count,
            ToeicPart.PART_3 to blueprint.part3Sets * ToeicIpBlueprint.QUESTIONS_PER_AUDIO_SET,
            ToeicPart.PART_4 to blueprint.part4Sets * ToeicIpBlueprint.QUESTIONS_PER_AUDIO_SET,
            ToeicPart.PART_5 to blueprint.part5Count,
            ToeicPart.PART_6 to blueprint.part6Sets * ToeicIpBlueprint.QUESTIONS_PER_PART6_SET,
            ToeicPart.PART_7 to blueprint.part7Specs.sumOf { it.questionCount }
        )
        targets.forEach { (part, targetCount) ->
            if (targetCount > 0) {
                val pool = pools[part] ?: return@forEach
                val picked = takeGroupsUpToLimit(pool, targetCount)
                pool.removeAll(picked.toSet())
                result += picked.flatten()
            }
        }
        return result
    }

    private fun takeGroupsUpToLimit(groups: List<List<ExamQuestion>>, maxQuestions: Int): List<List<ExamQuestion>> {
        val picked = mutableListOf<List<ExamQuestion>>()
        var count = 0
        for (group in groups) {
            if (count == 0 || count + group.size <= maxQuestions) {
                picked += group
                count += group.size
            }
            if (count >= maxQuestions) break
        }
        return picked
    }

    private fun renumberUnitQuestions(
        questions: List<ExamQuestion>,
        unit: ExamUnit,
        startGlobalNumber: Int
    ): List<ExamQuestion> {
        val groupIdMap = mutableMapOf<String, String>()
        return questions.mapIndexed { idx, q ->
            val oldGroupKey = "${q.part.name}_${q.setGroupId}"
            val freshGroupId = groupIdMap.getOrPut(oldGroupKey) { "pool_${q.part.number}_${UUID.randomUUID()}" }
            q.copy(
                questionId = "pool_q_${UUID.randomUUID()}",
                setGroupId = freshGroupId,
                unit = unit,
                indexInUnit = idx,
                globalNumber = startGlobalNumber + idx
            )
        }
    }

    private fun groupFingerprint(group: List<ExamQuestion>): String {
        val head = group.first()
        val turnsSig = head.listeningTurns.joinToString("|") { it.textEn.trim() }
        val photoSig = head.photoPathOrAsset.orEmpty()
        val qsSig = group.joinToString("||") { q ->
            val opts = q.options.joinToString("/") { it.textEn.trim() }
            "${q.promptEn.trim()}::$opts"
        }
        return "${head.part.name}#$photoSig#$turnsSig#$qsSig"
    }
}
