package com.linguamock.jp.domain.model

import kotlinx.serialization.Serializable

/** Top-level TOEIC Listening & Reading sections. */
@Serializable
enum class ExamSection {
    LISTENING,
    READING
}

/** Adaptive unit stages within each section of the TOEIC IP Online format. */
@Serializable
enum class ExamUnit {
    UNIT_1,
    UNIT_2
}

/** TOEIC L&R Parts 1 through 7. */
@Serializable
enum class ToeicPart(val number: Int, val section: ExamSection, val labelJa: String, val optionCount: Int) {
    PART_1(number = 1, section = ExamSection.LISTENING, labelJa = "Part 1 · 写真描写", optionCount = 4),
    PART_2(number = 2, section = ExamSection.LISTENING, labelJa = "Part 2 · 応答問題", optionCount = 3),
    PART_3(number = 3, section = ExamSection.LISTENING, labelJa = "Part 3 · 会話問題", optionCount = 4),
    PART_4(number = 4, section = ExamSection.LISTENING, labelJa = "Part 4 · 説明文問題", optionCount = 4),
    PART_5(number = 5, section = ExamSection.READING, labelJa = "Part 5 · 短文穴埋め", optionCount = 4),
    PART_6(number = 6, section = ExamSection.READING, labelJa = "Part 6 · 長文穴埋め", optionCount = 4),
    PART_7(number = 7, section = ExamSection.READING, labelJa = "Part 7 · 読解問題", optionCount = 4)
}

/** Five adaptive difficulty tiers selected after Unit 1 completion. */
@Serializable
enum class DifficultyTier(val level: Int, val titleEn: String, val cefrRange: String, val scoreWeight: Double) {
    TIER_1_FOUNDATION(level = 1, titleEn = "Foundation", cefrRange = "A2 (300-450)", scoreWeight = 0.80),
    TIER_2_DEVELOPING(level = 2, titleEn = "Developing", cefrRange = "B1- (450-580)", scoreWeight = 0.90),
    TIER_3_INTERMEDIATE(level = 3, titleEn = "Intermediate", cefrRange = "B1-B2 (580-720)", scoreWeight = 1.00),
    TIER_4_UPPER_MID(level = 4, titleEn = "Upper-Mid", cefrRange = "B2 (720-850)", scoreWeight = 1.12),
    TIER_5_ADVANCED(level = 5, titleEn = "Advanced", cefrRange = "C1 (850-990)", scoreWeight = 1.24)
}

/** Official TOEIC listening accents. */
@Serializable
enum class EnglishAccent(val code: String, val displayLabel: String, val styleDirective: String) {
    US(code = "US", displayLabel = "US", styleDirective = "clear standard American English accent"),
    UK(code = "UK", displayLabel = "UK", styleDirective = "clear British Received Pronunciation accent"),
    CA(code = "CA", displayLabel = "CA", styleDirective = "clear standard Canadian English accent"),
    AU(code = "AU", displayLabel = "AU", styleDirective = "clear educated Australian English accent")
}

/** Practice vs. full CAT IP mock exam mode. */
@Serializable
enum class ExamMode {
    IP_MOCK,
    PART_PRACTICE
}

/** Overall progression stage of an active or completed exam session. */
@Serializable
enum class ExamStage {
    GENERATING_L_U1,
    LISTENING_U1,
    CAT_BRIDGE_L,
    GENERATING_L_U2,
    LISTENING_U2,
    READING_U1,
    GENERATING_R_U2,
    READING_U2,
    COMPLETED
}

/** Part 1 photo source selection policy. */
@Serializable
enum class Part1PhotoPolicy {
    AI_WITH_BUNDLED_FALLBACK,
    BUNDLED_ONLY
}

/** Answer option displayed in UI or spoken in listening audio. */
@Serializable
data class QuestionOption(
    val label: String,
    val textEn: String,
    val translationJa: String = "",
    val noteJa: String = ""
)

/** Key vocabulary item attached to a question set for review. */
@Serializable
data class VocabularyEntry(val word: String, val meaningJa: String)

/** Structured graphic table rendered natively in Compose for Part 3/4/7. */
@Serializable
data class GraphicTableData(
    val graphicType: String = "TABLE",
    val title: String,
    val subtitle: String = "",
    val headers: List<String>,
    val rows: List<List<String>>,
    val footnote: String = ""
)

/** Reading passage document for Part 6 and Part 7. */
@Serializable
data class DocumentPassage(
    val docLabel: String,
    val docType: String,
    val titleOrSubject: String = "",
    val metadataLines: List<String> = emptyList(),
    val bodyTextEn: String,
    val tableData: GraphicTableData? = null,
    val translationJa: String = ""
)

/** Individual spoken turn in Listening scripts (used for TTS and bilingual review). */
@Serializable
data class ListeningTurn(
    val speakerId: String,
    val roleName: String = "",
    val accent: EnglishAccent = EnglishAccent.US,
    val textEn: String,
    val translationJa: String = "",
    val ttsStyleHint: String = ""
)

/** Reference to generated or bundled audio clips for a listening question or set. */
@Serializable
data class QuestionAudioSpec(
    val audioGroupId: String,
    val mainAudioPath: String? = null,
    val optionAudioPaths: List<String> = emptyList(),
    val segmentAudioPaths: List<String> = emptyList(),
    val questionPromptAudioPath: String? = null,
    val preReadSeconds: Int = 0,
    val postAnswerPauseSeconds: Int = 5,
    val accentsLabel: String = "US"
)

/** Unified domain question unit persisted in DB and rendered across exam & review screens. */
@Serializable
data class ExamQuestion(
    val questionId: String,
    val setGroupId: String,
    val section: ExamSection,
    val unit: ExamUnit,
    val part: ToeicPart,
    val indexInUnit: Int,
    val globalNumber: Int,
    val difficultyTier: DifficultyTier,
    val topic: String,
    val promptEn: String,
    val promptJa: String = "",
    val options: List<QuestionOption>,
    val correctIndex: Int,
    val explanationJa: String,
    val distractorNotesJa: String = "",
    val evidenceQuoteEn: String = "",
    val evidenceDocIndex: Int = 0,
    val photoPathOrAsset: String? = null,
    val graphicTable: GraphicTableData? = null,
    val passages: List<DocumentPassage> = emptyList(),
    val listeningTurns: List<ListeningTurn> = emptyList(),
    val audioSpec: QuestionAudioSpec? = null,
    val vocabulary: List<VocabularyEntry> = emptyList(),
    val blankMarkerNumber: Int? = null
)

/** User answer and review markup for a single question. */
@Serializable
data class UserAnswerRecord(
    val selectedIndex: Int? = null,
    val eliminatedIndices: Set<Int> = emptySet(),
    val isFlagged: Boolean = false
)

/** Accuracy summary per TOEIC Part. */
@Serializable
data class PartAccuracyStat(val part: ToeicPart, val correctCount: Int, val totalCount: Int) {
    val accuracyPercent: Int
        get() = if (totalCount == 0) 0 else ((correctCount * 100.0) / totalCount).toInt()
}

/** Estimated score breakdown computed at exam completion. */
@Serializable
data class EstimatedScoreSummary(
    val totalScore: Int,
    val bandLow: Int,
    val bandHigh: Int,
    val listeningScore: Int,
    val readingScore: Int,
    val lUnit1Correct: Int,
    val lUnit1Total: Int,
    val lUnit2Correct: Int,
    val lUnit2Total: Int,
    val rUnit1Correct: Int,
    val rUnit1Total: Int,
    val rUnit2Correct: Int,
    val rUnit2Total: Int,
    val lTier: DifficultyTier,
    val rTier: DifficultyTier,
    val partStats: List<PartAccuracyStat>
) {
    val totalCorrect: Int
        get() = lUnit1Correct + lUnit2Correct + rUnit1Correct + rUnit2Correct

    val totalQuestions: Int
        get() = lUnit1Total + lUnit2Total + rUnit1Total + rUnit2Total
}

/** Complete persisted exam session supporting interruption and resume. */
@Serializable
data class ExamSessionState(
    val sessionId: String,
    val title: String,
    val mode: ExamMode,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val stage: ExamStage,
    val practicePart: ToeicPart? = null,
    val lTier: DifficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
    val rTier: DifficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
    val listeningUnit1: List<ExamQuestion> = emptyList(),
    val listeningUnit2: List<ExamQuestion> = emptyList(),
    val readingUnit1: List<ExamQuestion> = emptyList(),
    val readingUnit2: List<ExamQuestion> = emptyList(),
    val answers: Map<String, UserAnswerRecord> = emptyMap(),
    val currentListeningIndexInUnit: Int = 0,
    val currentReadingIndexInUnit: Int = 0,
    val readingRemainingSeconds: Int = 0,
    val summary: EstimatedScoreSummary? = null,
    val useExistingPoolOnly: Boolean = false
) {
    fun allQuestions(): List<ExamQuestion> = listeningUnit1 + listeningUnit2 + readingUnit1 + readingUnit2

    fun currentUnitQuestions(): List<ExamQuestion> = when (stage) {
        ExamStage.LISTENING_U1 -> listeningUnit1
        ExamStage.LISTENING_U2 -> listeningUnit2
        ExamStage.READING_U1 -> readingUnit1
        ExamStage.READING_U2 -> readingUnit2
        else -> emptyList()
    }
}

// =========================================================================
// Gemini Structured Output Response DTOs (Part 1 - Part 7 + Solver Check)
// =========================================================================

@Serializable
data class Part1ScenesResponseDto(val scenes: List<String>)

@Serializable
data class Part1StatementDto(
    val label: String,
    val textEn: String,
    val translationJa: String,
    val distractorReasonJa: String
)

@Serializable
data class Part1QuestionDto(
    val sceneSummary: String,
    val accent: String,
    val statements: List<Part1StatementDto>,
    val correctIndex: Int,
    val explanationJa: String,
    val vocabulary: List<VocabularyEntry>
)

@Serializable
data class Part2OptionDto(
    val label: String,
    val textEn: String,
    val translationJa: String,
    val distractorTrapType: String
)

@Serializable
data class Part2QuestionDto(
    val questionType: String,
    val promptAccent: String,
    val responseAccent: String,
    val promptEn: String,
    val promptJa: String,
    val options: List<Part2OptionDto>,
    val correctIndex: Int,
    val explanationJa: String
)

@Serializable
data class Part2BatchResponseDto(val questions: List<Part2QuestionDto>)

@Serializable
data class Part3SpeakerDto(val speakerId: String, val roleName: String, val gender: String, val accent: String)

@Serializable
data class Part3TurnDto(val speakerId: String, val textEn: String, val ttsStyleHint: String, val translationJa: String)

@Serializable
data class GraphicDto(
    val graphicType: String,
    val title: String,
    val subtitle: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val footnote: String
)

@Serializable
data class AudioSetOptionDto(val label: String, val textEn: String, val translationJa: String)

@Serializable
data class AudioSetQuestionDto(
    val questionCategory: String,
    val questionEn: String,
    val questionJa: String,
    val options: List<AudioSetOptionDto>,
    val correctIndex: Int,
    val evidenceQuoteEn: String,
    val explanationJa: String
)

@Serializable
data class Part3SetResponseDto(
    val topic: String,
    val speakers: List<Part3SpeakerDto>,
    val turns: List<Part3TurnDto>,
    val hasGraphic: Boolean,
    val graphic: GraphicDto? = null,
    val questions: List<AudioSetQuestionDto>,
    val vocabulary: List<VocabularyEntry>
)

@Serializable
data class Part4SpeakerDto(val roleName: String, val gender: String, val accent: String, val speechCategory: String)

@Serializable
data class Part4SegmentDto(val textEn: String, val ttsStyleHint: String, val translationJa: String)

@Serializable
data class Part4SetResponseDto(
    val topic: String,
    val speaker: Part4SpeakerDto,
    val segments: List<Part4SegmentDto>,
    val hasGraphic: Boolean,
    val graphic: GraphicDto? = null,
    val questions: List<AudioSetQuestionDto>,
    val vocabulary: List<VocabularyEntry>
)

@Serializable
data class Part5OptionDto(val label: String, val textEn: String, val partOfSpeech: String)

@Serializable
data class Part5QuestionDto(
    val grammarCategory: String,
    val sentenceWithBlankEn: String,
    val translationJa: String,
    val options: List<Part5OptionDto>,
    val correctIndex: Int,
    val explanationJa: String,
    val distractorNotesJa: String
)

@Serializable
data class Part5BatchResponseDto(val questions: List<Part5QuestionDto>)

@Serializable
data class Part6OptionDto(val label: String, val textEn: String)

@Serializable
data class Part6QuestionDto(
    val markerNumber: Int,
    val blankType: String,
    val options: List<Part6OptionDto>,
    val correctIndex: Int,
    val explanationJa: String
)

@Serializable
data class Part6SetResponseDto(
    val documentType: String,
    val headerLines: List<String>,
    val passageWithMarkersEn: String,
    val translationJa: String,
    val questions: List<Part6QuestionDto>,
    val vocabulary: List<VocabularyEntry>
)

@Serializable
data class Part7TableDto(val headers: List<String>, val rows: List<List<String>>)

@Serializable
data class Part7MetadataPairDto(val key: String, val value: String)

@Serializable
data class Part7DocumentDto(
    val docLabel: String,
    val docType: String,
    val titleOrSubject: String,
    val metadataPairs: List<Part7MetadataPairDto>,
    val bodyTextEn: String,
    val tableData: Part7TableDto? = null,
    val translationJa: String
)

@Serializable
data class Part7QuestionDto(
    val questionType: String,
    val questionEn: String,
    val questionJa: String,
    val options: List<AudioSetOptionDto>,
    val correctIndex: Int,
    val evidenceDocIndex: Int,
    val evidenceQuoteEn: String,
    val explanationJa: String
)

@Serializable
data class Part7SetResponseDto(
    val passageSetType: String,
    val documents: List<Part7DocumentDto>,
    val questions: List<Part7QuestionDto>,
    val vocabulary: List<VocabularyEntry>
)

@Serializable
data class SolverCheckResponseDto(val selectedIndex: Int, val isUnambiguous: Boolean, val reason: String)
