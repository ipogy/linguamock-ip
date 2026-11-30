package com.linguamock.jp.data.remote.gemini

import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.DocumentPassage
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.GraphicDto
import com.linguamock.jp.domain.model.GraphicTableData
import com.linguamock.jp.domain.model.ListeningTurn
import com.linguamock.jp.domain.model.Part1QuestionDto
import com.linguamock.jp.domain.model.Part2BatchResponseDto
import com.linguamock.jp.domain.model.Part3SetResponseDto
import com.linguamock.jp.domain.model.Part4SetResponseDto
import com.linguamock.jp.domain.model.Part5BatchResponseDto
import com.linguamock.jp.domain.model.Part6SetResponseDto
import com.linguamock.jp.domain.model.Part7SetResponseDto
import com.linguamock.jp.domain.model.QuestionAudioSpec
import com.linguamock.jp.domain.model.QuestionOption
import com.linguamock.jp.domain.model.ToeicPart
import java.util.UUID
import kotlin.random.Random

/** Maps validated Gemini Structured Output DTOs into unified [ExamQuestion] domain objects. */
internal object GeminiQuestionMapper {
    private const val PART1_PREREAD_SECONDS = 5
    private const val ANSWER_PAUSE_SECONDS = 5
    private const val PART3_4_PREREAD_SECONDS = 10
    private const val PART3_4_ANSWER_PAUSE_SECONDS = 8

    fun mapPart1(
        dto: Part1QuestionDto,
        unit: ExamUnit,
        indexInUnit: Int,
        globalNumber: Int,
        tier: DifficultyTier,
        photoUri: String,
        random: Random = Random.Default
    ): ExamQuestion {
        val resolvedAccent = parseAccent(dto.accent)
        val rawOptions = dto.statements.map { st ->
            QuestionOption(st.label, st.textEn, st.translationJa, st.distractorReasonJa)
        }
        val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, dto.correctIndex, random)
        return ExamQuestion(
            questionId = UUID.randomUUID().toString(),
            setGroupId = "p1_$indexInUnit",
            section = ExamSection.LISTENING,
            unit = unit,
            part = ToeicPart.PART_1,
            indexInUnit = indexInUnit,
            globalNumber = globalNumber,
            difficultyTier = tier,
            topic = dto.sceneSummary,
            promptEn = "Look at the picture and listen to the four statements.",
            options = shuffledOptions,
            correctIndex = shuffledCorrectIdx,
            explanationJa = dto.explanationJa,
            photoPathOrAsset = photoUri,
            listeningTurns = shuffledOptions.map { opt ->
                ListeningTurn(
                    opt.label,
                    accent = resolvedAccent,
                    textEn = opt.textEn,
                    translationJa = opt.translationJa
                )
            },
            audioSpec = QuestionAudioSpec(
                audioGroupId = "p1_$indexInUnit",
                preReadSeconds = PART1_PREREAD_SECONDS,
                postAnswerPauseSeconds = ANSWER_PAUSE_SECONDS,
                accentsLabel = resolvedAccent.code
            ),
            vocabulary = dto.vocabulary
        )
    }

    fun mapPart2(
        dto: Part2BatchResponseDto,
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        random: Random = Random.Default
    ): List<ExamQuestion> = dto.questions.mapIndexed { idx, q ->
        val pAccent = parseAccent(q.promptAccent)
        val rAccent = parseAccent(q.responseAccent)
        val rawOptions = q.options.map { opt ->
            QuestionOption(opt.label, opt.textEn, opt.translationJa, opt.distractorTrapType)
        }
        val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, q.correctIndex, random)
        ExamQuestion(
            questionId = UUID.randomUUID().toString(),
            setGroupId = "p2_${startIndex + idx}",
            section = ExamSection.LISTENING,
            unit = unit,
            part = ToeicPart.PART_2,
            indexInUnit = startIndex + idx,
            globalNumber = startGlobal + idx,
            difficultyTier = tier,
            topic = q.questionType,
            promptEn = q.promptEn,
            promptJa = q.promptJa,
            options = shuffledOptions,
            correctIndex = shuffledCorrectIdx,
            explanationJa = q.explanationJa,
            listeningTurns = listOf(
                ListeningTurn("QUESTION", "Speaker 1", pAccent, q.promptEn, q.promptJa),
                ListeningTurn(
                    "OPTIONS",
                    "Speaker 2",
                    rAccent,
                    shuffledOptions.joinToString(" ... ") { "(${it.label}) ${it.textEn}" }
                )
            ),
            audioSpec = QuestionAudioSpec(
                audioGroupId = "p2_${startIndex + idx}",
                postAnswerPauseSeconds = ANSWER_PAUSE_SECONDS,
                accentsLabel = "${pAccent.code} / ${rAccent.code}"
            )
        )
    }

    fun mapPart3(
        dto: Part3SetResponseDto,
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        random: Random = Random.Default
    ): List<ExamQuestion> {
        val groupId = "p3_${UUID.randomUUID()}"
        val speakerMeta = dto.speakers.associateBy { it.speakerId }
        val turns = dto.turns.map { t ->
            val spk = speakerMeta[t.speakerId]
            ListeningTurn(
                speakerId = t.speakerId,
                roleName = spk?.roleName ?: t.speakerId,
                accent = parseAccent(spk?.accent ?: "US"),
                textEn = t.textEn,
                translationJa = t.translationJa,
                ttsStyleHint = t.ttsStyleHint
            )
        }
        val graphic = dto.graphic?.toGraphicTableData()
        val accentLabel = dto.speakers.joinToString(" / ") { parseAccent(it.accent).code }
        return dto.questions.mapIndexed { idx, q ->
            val rawOptions = q.options.map { QuestionOption(it.label, it.textEn, it.translationJa) }
            val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, q.correctIndex, random)
            ExamQuestion(
                questionId = UUID.randomUUID().toString(),
                setGroupId = groupId,
                section = ExamSection.LISTENING,
                unit = unit,
                part = ToeicPart.PART_3,
                indexInUnit = startIndex + idx,
                globalNumber = startGlobal + idx,
                difficultyTier = tier,
                topic = dto.topic,
                promptEn = q.questionEn,
                promptJa = q.questionJa,
                options = shuffledOptions,
                correctIndex = shuffledCorrectIdx,
                explanationJa = q.explanationJa,
                evidenceQuoteEn = q.evidenceQuoteEn,
                graphicTable = graphic,
                listeningTurns = turns,
                audioSpec = QuestionAudioSpec(
                    audioGroupId = groupId,
                    preReadSeconds = if (idx == 0) PART3_4_PREREAD_SECONDS else 0,
                    postAnswerPauseSeconds = PART3_4_ANSWER_PAUSE_SECONDS,
                    accentsLabel = accentLabel
                ),
                vocabulary = dto.vocabulary
            )
        }
    }

    fun mapPart4(
        dto: Part4SetResponseDto,
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        random: Random = Random.Default
    ): List<ExamQuestion> {
        val groupId = "p4_${UUID.randomUUID()}"
        val accent = parseAccent(dto.speaker.accent)
        val turns = dto.segments.map { seg ->
            ListeningTurn("SPEAKER", dto.speaker.roleName, accent, seg.textEn, seg.translationJa, seg.ttsStyleHint)
        }
        val graphic = dto.graphic?.toGraphicTableData()
        return dto.questions.mapIndexed { idx, q ->
            val rawOptions = q.options.map { QuestionOption(it.label, it.textEn, it.translationJa) }
            val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, q.correctIndex, random)
            ExamQuestion(
                questionId = UUID.randomUUID().toString(),
                setGroupId = groupId,
                section = ExamSection.LISTENING,
                unit = unit,
                part = ToeicPart.PART_4,
                indexInUnit = startIndex + idx,
                globalNumber = startGlobal + idx,
                difficultyTier = tier,
                topic = dto.topic,
                promptEn = q.questionEn,
                promptJa = q.questionJa,
                options = shuffledOptions,
                correctIndex = shuffledCorrectIdx,
                explanationJa = q.explanationJa,
                evidenceQuoteEn = q.evidenceQuoteEn,
                graphicTable = graphic,
                listeningTurns = turns,
                audioSpec = QuestionAudioSpec(
                    audioGroupId = groupId,
                    preReadSeconds = if (idx == 0) PART3_4_PREREAD_SECONDS else 0,
                    postAnswerPauseSeconds = PART3_4_ANSWER_PAUSE_SECONDS,
                    accentsLabel = accent.code
                ),
                vocabulary = dto.vocabulary
            )
        }
    }

    fun mapPart5(
        dto: Part5BatchResponseDto,
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        random: Random = Random.Default
    ): List<ExamQuestion> = dto.questions.mapIndexed { idx, q ->
        val rawOptions = q.options.map { QuestionOption(it.label, it.textEn, noteJa = it.partOfSpeech) }
        val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, q.correctIndex, random)
        ExamQuestion(
            questionId = UUID.randomUUID().toString(),
            setGroupId = "p5_${startIndex + idx}",
            section = ExamSection.READING,
            unit = unit,
            part = ToeicPart.PART_5,
            indexInUnit = startIndex + idx,
            globalNumber = startGlobal + idx,
            difficultyTier = tier,
            topic = q.grammarCategory,
            promptEn = q.sentenceWithBlankEn,
            promptJa = q.translationJa,
            options = shuffledOptions,
            correctIndex = shuffledCorrectIdx,
            explanationJa = q.explanationJa,
            distractorNotesJa = q.distractorNotesJa
        )
    }

    fun mapPart6(
        dto: Part6SetResponseDto,
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        domain: String,
        random: Random = Random.Default
    ): List<ExamQuestion> {
        val groupId = "p6_${UUID.randomUUID()}"
        val passage = DocumentPassage(
            docLabel = dto.documentType,
            docType = dto.documentType,
            metadataLines = dto.headerLines,
            bodyTextEn = dto.passageWithMarkersEn,
            translationJa = dto.translationJa
        )
        return dto.questions.sortedBy { it.markerNumber }.mapIndexed { idx, q ->
            val rawOptions = q.options.map { QuestionOption(it.label, it.textEn) }
            val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, q.correctIndex, random)
            ExamQuestion(
                questionId = UUID.randomUUID().toString(),
                setGroupId = groupId,
                section = ExamSection.READING,
                unit = unit,
                part = ToeicPart.PART_6,
                indexInUnit = startIndex + idx,
                globalNumber = startGlobal + idx,
                difficultyTier = tier,
                topic = domain,
                promptEn = "Select the best choice for blank [${q.markerNumber}].",
                options = shuffledOptions,
                correctIndex = shuffledCorrectIdx,
                explanationJa = q.explanationJa,
                passages = listOf(passage),
                vocabulary = dto.vocabulary,
                blankMarkerNumber = q.markerNumber
            )
        }
    }

    fun mapPart7(
        dto: Part7SetResponseDto,
        unit: ExamUnit,
        startIndex: Int,
        startGlobal: Int,
        tier: DifficultyTier,
        domain: String,
        random: Random = Random.Default
    ): List<ExamQuestion> {
        val groupId = "p7_${UUID.randomUUID()}"
        val passages = dto.documents.map { doc ->
            DocumentPassage(
                docLabel = doc.docLabel,
                docType = doc.docType,
                titleOrSubject = doc.titleOrSubject,
                metadataLines = doc.metadataPairs.map { "${it.key}: ${it.value}" },
                bodyTextEn = doc.bodyTextEn,
                tableData = doc.tableData?.let { tbl ->
                    GraphicTableData("TABLE", doc.titleOrSubject, headers = tbl.headers, rows = tbl.rows)
                },
                translationJa = doc.translationJa
            )
        }
        return dto.questions.mapIndexed { idx, q ->
            val rawOptions = q.options.map { QuestionOption(it.label, it.textEn, it.translationJa) }
            val (shuffledOptions, shuffledCorrectIdx) = randomizeOptionOrder(rawOptions, q.correctIndex, random)
            ExamQuestion(
                questionId = UUID.randomUUID().toString(),
                setGroupId = groupId,
                section = ExamSection.READING,
                unit = unit,
                part = ToeicPart.PART_7,
                indexInUnit = startIndex + idx,
                globalNumber = startGlobal + idx,
                difficultyTier = tier,
                topic = domain,
                promptEn = q.questionEn,
                promptJa = q.questionJa,
                options = shuffledOptions,
                correctIndex = shuffledCorrectIdx,
                explanationJa = q.explanationJa,
                evidenceQuoteEn = q.evidenceQuoteEn,
                evidenceDocIndex = q.evidenceDocIndex,
                passages = passages,
                vocabulary = dto.vocabulary
            )
        }
    }

    internal fun randomizeOptionOrder(
        options: List<QuestionOption>,
        originalCorrectIndex: Int,
        random: Random = Random.Default
    ): Pair<List<QuestionOption>, Int> {
        if (options.isEmpty()) return options to originalCorrectIndex
        val indexed = options.mapIndexed { idx, opt -> idx to opt }.shuffled(random)
        val relabeled = indexed.mapIndexed { newIdx, (_, opt) ->
            opt.copy(label = ('A' + newIdx).toString())
        }
        val newCorrectIdx = indexed.indexOfFirst { it.first == originalCorrectIndex }.coerceAtLeast(0)
        return relabeled to newCorrectIdx
    }

    private fun GraphicDto.toGraphicTableData(): GraphicTableData =
        GraphicTableData(graphicType, title, subtitle, headers, rows, footnote)

    private fun parseAccent(raw: String): EnglishAccent =
        EnglishAccent.entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) } ?: EnglishAccent.US
}
