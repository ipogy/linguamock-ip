package com.linguamock.jp.domain.engine

import com.linguamock.jp.data.remote.gemini.GeminiPartQuestionGenerator
import com.linguamock.jp.data.remote.gemini.GeminiPromptFactory
import com.linguamock.jp.data.remote.gemini.GeminiQuestionMapper
import com.linguamock.jp.data.remote.gemini.GeminiRestClient
import com.linguamock.jp.data.remote.gemini.GeminiStructuredRunner
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.Part1PhotoAsset
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.gateway.StructuredLlmClient
import com.linguamock.jp.domain.model.AudioSetOptionDto
import com.linguamock.jp.domain.model.AudioSetQuestionDto
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ExamMode
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.GraphicDto
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import com.linguamock.jp.domain.model.Part2BatchResponseDto
import com.linguamock.jp.domain.model.Part2OptionDto
import com.linguamock.jp.domain.model.Part2QuestionDto
import com.linguamock.jp.domain.model.Part3SetResponseDto
import com.linguamock.jp.domain.model.Part3SpeakerDto
import com.linguamock.jp.domain.model.Part3TurnDto
import com.linguamock.jp.domain.model.Part5BatchResponseDto
import com.linguamock.jp.domain.model.Part5OptionDto
import com.linguamock.jp.domain.model.Part5QuestionDto
import com.linguamock.jp.domain.model.Part6OptionDto
import com.linguamock.jp.domain.model.Part6QuestionDto
import com.linguamock.jp.domain.model.Part6SetResponseDto
import com.linguamock.jp.domain.model.QuestionOption
import com.linguamock.jp.domain.model.ToeicPart
import com.linguamock.jp.domain.model.UserAnswerRecord
import com.linguamock.jp.domain.model.VocabularyEntry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToeicIpAndCatTest {
    @Test
    fun blueprint_matchesOfficialIpOnlineCounts() {
        assertEquals(25, ToeicIpBlueprint.listeningUnit1.totalQuestions)
        assertEquals(20, ToeicIpBlueprint.listeningUnit2.totalQuestions)
        assertEquals(25, ToeicIpBlueprint.readingUnit1.totalQuestions)
        assertEquals(20, ToeicIpBlueprint.readingUnit2.totalQuestions)
        val total = ToeicIpBlueprint.listeningUnit1.totalQuestions +
            ToeicIpBlueprint.listeningUnit2.totalQuestions +
            ToeicIpBlueprint.readingUnit1.totalQuestions +
            ToeicIpBlueprint.readingUnit2.totalQuestions
        assertEquals(90, total)
        assertEquals(0, ToeicIpBlueprint.listeningUnit2.part1Count)
        assertEquals(23 * 60, ToeicIpBlueprint.readingUnit1.timeLimitSeconds)
        assertEquals(14 * 60, ToeicIpBlueprint.readingUnit2.timeLimitSeconds)
    }

    @Test
    fun catDifficultyEngine_selectsTier5ForHighScore() {
        val l1Questions = List(25) { idx ->
            sampleQuestion("l1_$idx", ExamSection.LISTENING, ExamUnit.UNIT_1, ToeicPart.PART_3, 0)
        }
        val answers = l1Questions.take(22).associate { it.questionId to UserAnswerRecord(selectedIndex = 0) }
        assertEquals(DifficultyTier.TIER_5_ADVANCED, CatDifficultyEngine.determineNextTier(l1Questions, answers))
    }

    @Test
    fun catDifficultyEngine_computesRoundedScoreAndPartStats() {
        val l1Questions = List(25) { idx ->
            sampleQuestion("l1_$idx", ExamSection.LISTENING, ExamUnit.UNIT_1, ToeicPart.PART_3, 0)
        }
        val l2Questions = List(20) { idx ->
            sampleQuestion("l2_$idx", ExamSection.LISTENING, ExamUnit.UNIT_2, ToeicPart.PART_2, 1)
        }
        val r1Questions = List(25) { idx ->
            sampleQuestion("r1_$idx", ExamSection.READING, ExamUnit.UNIT_1, ToeicPart.PART_5, 2)
        }
        val r2Questions = List(20) { idx ->
            sampleQuestion("r2_$idx", ExamSection.READING, ExamUnit.UNIT_2, ToeicPart.PART_7, 3)
        }
        val fullAnswers = buildMap {
            l1Questions.take(22).forEach { put(it.questionId, UserAnswerRecord(selectedIndex = 0)) }
            l2Questions.take(15).forEach { put(it.questionId, UserAnswerRecord(selectedIndex = 1)) }
            r1Questions.take(18).forEach { put(it.questionId, UserAnswerRecord(selectedIndex = 2)) }
            r2Questions.take(14).forEach { put(it.questionId, UserAnswerRecord(selectedIndex = 3)) }
        }
        val session = ExamSessionState(
            sessionId = "s1",
            title = "Test",
            mode = ExamMode.IP_MOCK,
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L,
            stage = ExamStage.COMPLETED,
            lTier = DifficultyTier.TIER_5_ADVANCED,
            rTier = DifficultyTier.TIER_4_UPPER_MID,
            listeningUnit1 = l1Questions,
            listeningUnit2 = l2Questions,
            readingUnit1 = r1Questions,
            readingUnit2 = r2Questions,
            answers = fullAnswers
        )
        val summary = CatDifficultyEngine.computeSummary(session)
        assertEquals(69, summary.totalCorrect)
        assertEquals(90, summary.totalQuestions)
        assertEquals(0, summary.listeningScore % 5)
        assertEquals(0, summary.readingScore % 5)
        assertEquals(summary.listeningScore + summary.readingScore, summary.totalScore)
    }

    @Test
    fun validator_enforcesPart2ThreeChoicesAndPart5BlankAndPart6Markers() {
        val invalidPart2 = Part2BatchResponseDto(
            questions = listOf(
                Part2QuestionDto(
                    questionType = "WH_QUESTION",
                    promptAccent = "US",
                    responseAccent = "UK",
                    promptEn = "Where is the report?",
                    promptJa = "報告書はどこですか？",
                    options = listOf(
                        Part2OptionDto("A", "On your desk.", "机の上です。", "CORRECT_DIRECT"),
                        Part2OptionDto("B", "At 3 p.m.", "3時です。", "WRONG_WH_TARGET")
                    ),
                    correctIndex = 0,
                    explanationJa = "解説"
                )
            )
        )
        assertTrue(QuestionValidator.validatePart2Batch(invalidPart2, expectedCount = 1).isNotEmpty())

        val invalidPart5 = Part5BatchResponseDto(
            questions = listOf(
                Part5QuestionDto(
                    grammarCategory = "PART_OF_SPEECH",
                    sentenceWithBlankEn = "No blank token here.",
                    translationJa = "訳",
                    options = listOf(
                        Part5OptionDto("A", "review", "verb"),
                        Part5OptionDto("B", "reviews", "verb"),
                        Part5OptionDto("C", "reviewing", "participle"),
                        Part5OptionDto("D", "reviewer", "noun")
                    ),
                    correctIndex = 0,
                    explanationJa = "解説",
                    distractorNotesJa = "誤答"
                )
            )
        )
        assertTrue(QuestionValidator.validatePart5Batch(invalidPart5, expectedCount = 1).isNotEmpty())

        val validPart6 = Part6SetResponseDto(
            documentType = "EMAIL",
            headerLines = listOf("From: HR"),
            passageWithMarkersEn = "Hello [1] team. We [2] plan to [3] expand. [4]",
            translationJa = "和訳",
            questions = (1..4).map { marker ->
                Part6QuestionDto(
                    markerNumber = marker,
                    blankType = if (marker == 4) "SENTENCE_INSERTION" else "GRAMMAR",
                    options = listOf("A", "B", "C", "D").map { lbl -> Part6OptionDto(lbl, "Option $lbl") },
                    correctIndex = 0,
                    explanationJa = "解説"
                )
            },
            vocabulary = listOf(VocabularyEntry("expand", "拡大する"))
        )
        assertTrue(QuestionValidator.validatePart6Set(validPart6).isEmpty())
    }

    @Test
    fun validator_checksPart3GraphicColumns() {
        val badGraphicSet = Part3SetResponseDto(
            topic = "Room",
            speakers = listOf(
                Part3SpeakerDto("SPEAKER_A", "Manager", "MALE", "US"),
                Part3SpeakerDto("SPEAKER_B", "Clerk", "FEMALE", "UK")
            ),
            turns = listOf(
                Part3TurnDto("SPEAKER_A", "Hello.", "calm", "こんにちは。"),
                Part3TurnDto("SPEAKER_B", "Hi.", "calm", "こんにちは。")
            ),
            hasGraphic = true,
            graphic = GraphicDto(
                graphicType = "TABLE",
                title = "Rooms",
                subtitle = "Floor 1",
                headers = listOf("Room", "Seats"),
                rows = listOf(listOf("A", "10", "ExtraColumn")),
                footnote = ""
            ),
            questions = (1..3).map { q ->
                AudioSetQuestionDto(
                    questionCategory = "DETAIL",
                    questionEn = "Question $q?",
                    questionJa = "質問$q",
                    options = listOf("A", "B", "C", "D").map { AudioSetOptionDto(it, "Choice $it", "訳") },
                    correctIndex = 0,
                    evidenceQuoteEn = "Hello.",
                    explanationJa = "解説"
                )
            },
            vocabulary = listOf(VocabularyEntry("room", "部屋"))
        )
        assertTrue(QuestionValidator.validatePart3Set(badGraphicSet, expectGraphic = true).isNotEmpty())
    }

    @Test
    fun topicDiversityEngine_filtersAvoidedTopicsAndShufflesPhotosAndFormats() {
        val slots = TopicDiversityEngine.pickPart1PhotoSlots(
            count = 3,
            poolSize = TopicDiversityEngine.BUNDLED_PHOTO_POOL_SIZE
        )
        assertEquals(3, slots.distinct().size)
        assertTrue(slots.all { it in 0 until TopicDiversityEngine.BUNDLED_PHOTO_POOL_SIZE })

        val avoided = listOf("Optometry clinic eyewear lens adjustment", "Artisanal bakery sourdough oven repair")
        val picked = TopicDiversityEngine.pickDomains(count = 5, avoidTopics = avoided)
        assertEquals(5, picked.size)
        assertTrue(picked.none { it.contains("Optometry") || it.contains("Artisanal bakery") })

        val prompt1 = GeminiPromptFactory.part5BatchPrompt(
            count = 2,
            tier = DifficultyTier.TIER_3_INTERMEDIATE,
            grammarCategories = listOf("PREPOSITION", "CONJUNCTION"),
            domains = picked.take(2),
            avoidTopics = avoided
        )
        val prompt2 = GeminiPromptFactory.part7SetPrompt(
            spec = Part7SetSpec(passageCount = 1, questionCount = 3),
            tier = DifficultyTier.TIER_4_UPPER_MID,
            domain = picked.last(),
            avoidTopics = avoided,
            preferredDocFormat = "CHAT_THREAD"
        )
        assertTrue(prompt1.contains("[Variation #"))
        assertTrue(prompt1.contains("Alvarez"))
        assertTrue(prompt2.contains("CHAT_THREAD"))
        assertTrue(TopicDiversityEngine.balancedAccents(4).toSet() == EnglishAccent.entries.toSet())
    }

    @Test
    fun dynamicPart1Scenes_generatesCustomPromptAndPassesToPhotoClient() = runTest {
        val dynamicDesc = "A florist wearing a denim apron arranges yellow tulips on a wooden sidewalk display rack."
        var capturedScenePrompt = ""
        val fakeLlm = object : StructuredLlmClient {
            override suspend fun generateJson(
                modelId: String,
                systemInstruction: String,
                userPrompt: String,
                responseJsonSchema: String,
                thinkingLevel: String,
                imageBytes: ByteArray?,
                imageMimeType: String
            ): String = if (userPrompt.contains("photograph scene descriptions")) {
                """{"scenes":["$dynamicDesc"]}"""
            } else {
                """
                {
                  "sceneSummary":"Florist outdoors",
                  "accent":"US",
                  "statements":[
                    {"label":"A","textEn":"A florist is arranging flowers on a display rack.","translationJa":"花屋が花を並べている。","distractorReasonJa":""},
                    {"label":"B","textEn":"A customer is paying at a cash register.","translationJa":"客がレジで支払っている。","distractorReasonJa":"対象不在"},
                    {"label":"C","textEn":"Bicycles are parked inside a garage.","translationJa":"自転車が車庫にある。","distractorReasonJa":"場所不一致"},
                    {"label":"D","textEn":"Workers are painting a storefront wall.","translationJa":"作業員が壁を塗っている。","distractorReasonJa":"動作不一致"}
                  ],
                  "correctIndex":0,
                  "explanationJa":"解説",
                  "vocabulary":[{"word":"arrange","meaningJa":"並べる"},{"word":"display rack","meaningJa":"陳列棚"}]
                }
                """.trimIndent()
            }
        }
        val fakePhoto = object : Part1PhotoClient {
            override suspend fun preparePhoto(
                sessionId: String,
                slotIndex: Int,
                scenePrompt: String,
                policy: Part1PhotoPolicy,
                imageModelId: String
            ): Part1PhotoAsset {
                capturedScenePrompt = scenePrompt
                return Part1PhotoAsset(
                    localPathOrAssetUri = "/tmp/p1.jpg",
                    bytes = byteArrayOf(1, 2),
                    mimeType = "image/jpeg",
                    isAiGenerated = true,
                    sceneDescriptionEn = scenePrompt
                )
            }
        }
        val gen = GeminiPartQuestionGenerator(GeminiStructuredRunner(fakeLlm, GeminiRestClient.defaultJson), fakePhoto)
        val scenes = gen.generateDynamicPart1Scenes(1, listOf("bakery"), AiModelConfig())
        assertEquals(listOf(dynamicDesc), scenes)
        val q = gen.generatePart1Question(
            sessionId = "s_dyn",
            unit = ExamUnit.UNIT_1,
            slotIndex = 0,
            indexInUnit = 0,
            globalNumber = 1,
            tier = DifficultyTier.TIER_3_INTERMEDIATE,
            config = AiModelConfig(part1PhotoPolicy = Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK),
            customScenePrompt = scenes.first()
        )
        assertEquals(dynamicDesc, capturedScenePrompt)
        assertEquals("/tmp/p1.jpg", q.photoPathOrAsset)
        assertTrue(
            GeminiPromptFactory.part1PhotoPrompt(
                EnglishAccent.US,
                DifficultyTier.TIER_3_INTERMEDIATE,
                dynamicDesc,
                isAiGenerated = true
            ).contains("verify visually")
        )
    }

    @Test
    fun optionRandomizer_part5_distributesAllFourSlotsUniformly() {
        val basePart5Dto = Part5BatchResponseDto(
            questions = listOf(
                Part5QuestionDto(
                    grammarCategory = "VERB_TENSE_VOICE",
                    sentenceWithBlankEn = "The inspector will ------- the conveyor belt today.",
                    translationJa = "検査官は今日コンベヤーベルトを調整します。",
                    options = listOf(
                        Part5OptionDto("A", "recalibrate", "verb"),
                        Part5OptionDto("B", "recalibrates", "verb"),
                        Part5OptionDto("C", "recalibrating", "participle"),
                        Part5OptionDto("D", "recalibration", "noun")
                    ),
                    correctIndex = 0,
                    explanationJa = "助動詞の後は原形 recalibrate。",
                    distractorNotesJa = "活用形や名詞は不可。"
                )
            )
        )
        val counts = IntArray(4)
        val rng = kotlin.random.Random(42)
        repeat(400) {
            val mapped = GeminiQuestionMapper.mapPart5(
                basePart5Dto,
                ExamUnit.UNIT_1,
                0,
                1,
                DifficultyTier.TIER_3_INTERMEDIATE,
                rng
            ).first()
            counts[mapped.correctIndex]++
            assertEquals("recalibrate", mapped.options[mapped.correctIndex].textEn)
            assertEquals(listOf("A", "B", "C", "D"), mapped.options.map { it.label })
        }
        assertTrue("Expected all 4 slots distributed: ${counts.toList()}", counts.all { it >= 60 })
    }

    @Test
    fun optionRandomizer_part2_distributesAllThreeSlotsAndAlignsTranscript() {
        val part2Dto = Part2BatchResponseDto(
            questions = listOf(
                Part2QuestionDto(
                    questionType = "WH_QUESTION",
                    promptAccent = "US",
                    responseAccent = "UK",
                    promptEn = "Who locked the supply cabinet?",
                    promptJa = "誰が備品キャビネットに鍵をかけましたか？",
                    options = listOf(
                        Part2OptionDto("A", "Martin has the spare key.", "マーティンが予備鍵を持っています。", ""),
                        Part2OptionDto("B", "It is on the third shelf.", "3段目にあります。", "PLACE_MISMATCH"),
                        Part2OptionDto("C", "Yesterday afternoon.", "昨日の午後です。", "TIME_MISMATCH")
                    ),
                    correctIndex = 0,
                    explanationJa = "Martin has the spare key. が自然な間接応答。"
                )
            )
        )
        val part2Counts = IntArray(3)
        val rng = kotlin.random.Random(99)
        repeat(300) {
            val mapped = GeminiQuestionMapper.mapPart2(
                part2Dto,
                ExamUnit.UNIT_1,
                0,
                1,
                DifficultyTier.TIER_3_INTERMEDIATE,
                rng
            ).first()
            part2Counts[mapped.correctIndex]++
            assertEquals("Martin has the spare key.", mapped.options[mapped.correctIndex].textEn)
            assertEquals(listOf("A", "B", "C"), mapped.options.map { it.label })
            val optTranscript = mapped.listeningTurns[1].textEn
            val chosenLbl = mapped.options[mapped.correctIndex].label
            assertTrue(optTranscript.contains("($chosenLbl) Martin has the spare key."))
        }
        assertTrue("Expected all 3 Part 2 slots distributed: ${part2Counts.toList()}", part2Counts.all { it >= 60 })
    }

    private fun sampleQuestion(
        id: String,
        section: ExamSection,
        unit: ExamUnit,
        part: ToeicPart,
        correctIndex: Int
    ): ExamQuestion = ExamQuestion(
        questionId = id,
        setGroupId = "g_$id",
        section = section,
        unit = unit,
        part = part,
        indexInUnit = 0,
        globalNumber = 1,
        difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
        topic = "Office",
        promptEn = "Sample?",
        options = listOf("A", "B", "C", "D").map { QuestionOption(it, "Opt $it") },
        correctIndex = correctIndex,
        explanationJa = "Explanation"
    )
}
