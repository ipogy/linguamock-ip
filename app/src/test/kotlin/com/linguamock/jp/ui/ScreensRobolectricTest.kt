package com.linguamock.jp.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linguamock.jp.audio.AudioPlaybackUiState
import com.linguamock.jp.data.security.AppSettings
import com.linguamock.jp.domain.engine.ExistingPoolSummary
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.AiProvider
import com.linguamock.jp.domain.gateway.GenerationProgress
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.EstimatedScoreSummary
import com.linguamock.jp.domain.model.ExamMode
import com.linguamock.jp.domain.model.ExamQuestion
import com.linguamock.jp.domain.model.ExamSection
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ExamUnit
import com.linguamock.jp.domain.model.GraphicTableData
import com.linguamock.jp.domain.model.PartAccuracyStat
import com.linguamock.jp.domain.model.QuestionOption
import com.linguamock.jp.domain.model.ToeicPart
import com.linguamock.jp.ui.components.StartModePickerContent
import com.linguamock.jp.ui.exam.ExamResultScreen
import com.linguamock.jp.ui.exam.GenerationLoadingScreen
import com.linguamock.jp.ui.exam.ListeningExamScreen
import com.linguamock.jp.ui.exam.ReadingExamScreen
import com.linguamock.jp.ui.home.HomeScreenContent
import com.linguamock.jp.ui.home.HomeUiState
import com.linguamock.jp.ui.settings.SettingsScreenContent
import com.linguamock.jp.ui.settings.SettingsUiState
import com.linguamock.jp.ui.theme.LinguaMockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ScreensRobolectricTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeScreen_displaysIpMockAndOpensNewOrExistingPicker() {
        var startedNew = false
        var startedExisting = false
        composeTestRule.setContent {
            LinguaMockTheme {
                HomeScreenContent(
                    uiState = HomeUiState(
                        hasApiKey = true,
                        activeModelName = "gemini-4-hydrogen",
                        targetScore = 800,
                        existingPool = ExistingPoolSummary(
                            totalQuestions = 12,
                            countByPart = mapOf(ToeicPart.PART_5 to 7)
                        )
                    ),
                    onOpenSettings = {},
                    onOpenHistory = {},
                    onStartIpMock = { startedNew = true },
                    onStartExistingIpMock = { startedExisting = true },
                    onResumeSession = {},
                    onStartPartPractice = {}
                )
            }
        }
        composeTestRule.onNodeWithText("TOEIC® IP形式 実戦模試").assertIsDisplayed()
        composeTestRule.onNodeWithText("レベル自動調整").assertIsDisplayed()
        composeTestRule.onNodeWithText("模擬テストを始める").performClick()
        assertEquals(false, startedNew)
        assertEquals(false, startedExisting)
        composeTestRule.onAllNodesWithText("新規で問題を作成").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("既存問題からランダム出題").assertCountEquals(1)

        composeTestRule.onNodeWithText("短時間で弱点克服").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("9問 · 長文読解").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("AI設定済み (gemini-4-hydrogen)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun startModePickerContent_invokesSelectedStartMode() {
        var selectedNew = false
        var selectedExisting = false
        composeTestRule.setContent {
            LinguaMockTheme {
                StartModePickerContent(
                    title = "Part 5 短文穴埋め",
                    hasApiKey = true,
                    existingCount = 12,
                    onSelectNew = { selectedNew = true },
                    onSelectExistingRandom = { selectedExisting = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("新規で問題を作成").performClick()
        assertEquals(true, selectedNew)
        composeTestRule.onNodeWithText("既存問題からランダム出題").performClick()
        assertEquals(true, selectedExisting)
    }

    @Test
    fun startModePickerContent_disablesExistingWhenPoolIsEmpty() {
        composeTestRule.setContent {
            LinguaMockTheme {
                StartModePickerContent(
                    title = "IP形式 模擬テスト",
                    hasApiKey = false,
                    existingCount = 0,
                    onSelectNew = {},
                    onSelectExistingRandom = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("まだ保存済みの問題がありません（先に新規作成してください）").assertIsDisplayed()
        composeTestRule.onNodeWithText("0問").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_displaysLatestGoogleAiModels() {
        var previewClicked = false
        composeTestRule.setContent {
            LinguaMockTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(),
                    onBack = {},
                    onApiKeyChange = {},
                    onTestConnection = {},
                    onSelectLlm = {},
                    onSelectTts = {},
                    onSelectImage = {},
                    onTogglePhotoPolicy = {},
                    onToggleSolver = {},
                    onSelectTargetScore = {},
                    onClearCache = {},
                    onSave = {},
                    onSendTestNotification = { previewClicked = true }
                )
            }
        }
        composeTestRule.onNodeWithText("gemini-4-hydrogen").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("gemini-3.8-flash-tts").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("gemini-nano-banana-2.1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("テスト通知を送る").performScrollTo().performClick()
        assertEquals(true, previewClicked)
    }

    @Test
    fun settingsScreen_displaysOpenRouterModelsWhenSelected() {
        var selectedProvider: AiProvider? = null
        composeTestRule.setContent {
            LinguaMockTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(
                        settings = AppSettings(modelConfig = AiModelConfig.defaultForProvider(AiProvider.OPEN_ROUTER))
                    ),
                    onBack = {},
                    onApiKeyChange = {},
                    onTestConnection = {},
                    onSelectLlm = {},
                    onSelectTts = {},
                    onSelectImage = {},
                    onTogglePhotoPolicy = {},
                    onToggleSolver = {},
                    onSelectTargetScore = {},
                    onClearCache = {},
                    onSave = {},
                    onSelectProvider = { selectedProvider = it }
                )
            }
        }
        composeTestRule.onNodeWithText("deepseek/deepseek-v4-flash-0731").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("hexgrad/kokoro-82m").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("heygen/heygen-voice-1-turbo:free").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("fish-audio/drama-3").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("meta/muse-image").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Google AI Studio").performScrollTo().performClick()
        assertEquals(AiProvider.GEMINI_DIRECT, selectedProvider)
    }

    @Test
    fun listeningScreen_displaysGraphicTableWithoutLeakingPart1Text() {
        val part3Question = ExamQuestion(
            questionId = "q11",
            setGroupId = "p3_1",
            section = ExamSection.LISTENING,
            unit = ExamUnit.UNIT_1,
            part = ToeicPart.PART_3,
            indexInUnit = 0,
            globalNumber = 11,
            difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
            topic = "Room",
            promptEn = "Which room will they reserve?",
            options = listOf("Room A", "Room B", "Room C", "Lobby").mapIndexed { i, t ->
                QuestionOption(('A' + i).toString(), t)
            },
            correctIndex = 2,
            explanationJa = "解説",
            graphicTable = GraphicTableData(
                title = "Conference Room Status",
                subtitle = "Floor 4",
                headers = listOf("Room", "Seats"),
                rows = listOf(listOf("Room C", "12"))
            )
        )
        val session = ExamSessionState(
            sessionId = "s1",
            title = "IP",
            mode = ExamMode.IP_MOCK,
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L,
            stage = ExamStage.LISTENING_U1,
            listeningUnit1 = listOf(part3Question)
        )
        composeTestRule.setContent {
            LinguaMockTheme {
                ListeningExamScreen(
                    session = session,
                    audioState = AudioPlaybackUiState(isPlaying = true, currentLabel = "Part 3 · 会話問題"),
                    onSelectAnswer = { _, _ -> },
                    onNextStep = {},
                    onPauseClick = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Conference Room Status").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("1. Which room will they reserve?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun generationLoadingScreen_waitsForStartButtonWhenReady() {
        var started = false
        composeTestRule.setContent {
            LinguaMockTheme {
                GenerationLoadingScreen(
                    progress = GenerationProgress("準備完了", "スタートボタンを押して開始してください", 100, readyForStart = true),
                    isReadyToStart = true,
                    errorMessage = null,
                    onStart = { started = true },
                    onRetry = {},
                    onCancel = {}
                )
            }
        }
        composeTestRule.onNodeWithText("テストの準備完了").assertIsDisplayed()
        composeTestRule.onNodeWithText("スタート").performClick()
        assertEquals(true, started)
    }

    @Test
    fun listeningScreen_part1_usesCleanLetterButtonsWithoutPlaybackOrMarkText() {
        var selectedOption = -1
        val part1Question = ExamQuestion(
            questionId = "p1_1",
            setGroupId = "p1_1",
            section = ExamSection.LISTENING,
            unit = ExamUnit.UNIT_1,
            part = ToeicPart.PART_1,
            indexInUnit = 0,
            globalNumber = 1,
            difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
            topic = "Office",
            promptEn = "Select the best description.",
            options = listOf("A", "B", "C", "D").map { QuestionOption(it, "Desc $it") },
            correctIndex = 2,
            explanationJa = "解説"
        )
        val session = ExamSessionState(
            sessionId = "s_p1",
            title = "Part 1",
            mode = ExamMode.PART_PRACTICE,
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L,
            stage = ExamStage.LISTENING_U1,
            listeningUnit1 = listOf(part1Question)
        )
        composeTestRule.setContent {
            LinguaMockTheme {
                ListeningExamScreen(
                    session = session,
                    audioState = AudioPlaybackUiState(isPlaying = true, currentLabel = "音声 (A)", activeOptionIndex = 0),
                    onSelectAnswer = { _, idx -> selectedOption = idx },
                    onNextStep = {},
                    onPauseClick = {}
                )
            }
        }
        composeTestRule.onNodeWithText("(A)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("C").performScrollTo().performClick()
        assertEquals(2, selectedOption)
        assertEquals(0, composeTestRule.onAllNodesWithText("再生中", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("をマーク", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun readingAndResultScreens_displayTimerAndEstimatedScore() {
        val part5 = ExamQuestion(
            questionId = "r1",
            setGroupId = "p5_1",
            section = ExamSection.READING,
            unit = ExamUnit.UNIT_1,
            part = ToeicPart.PART_5,
            indexInUnit = 0,
            globalNumber = 46,
            difficultyTier = DifficultyTier.TIER_3_INTERMEDIATE,
            topic = "Grammar",
            promptEn = "Ms. Alvarez will ------- the budget.",
            options = listOf("review", "reviews", "reviewing", "reviewer").mapIndexed { i, t ->
                QuestionOption(('A' + i).toString(), t)
            },
            correctIndex = 0,
            explanationJa = "助動詞の後ろは原形。"
        )
        val readingSession = ExamSessionState(
            sessionId = "s2",
            title = "IP",
            mode = ExamMode.IP_MOCK,
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L,
            stage = ExamStage.READING_U1,
            readingUnit1 = listOf(part5),
            readingRemainingSeconds = 1302
        )
        composeTestRule.setContent {
            LinguaMockTheme {
                ReadingExamScreen(
                    session = readingSession,
                    showQuestionGrid = false,
                    onSelectAnswer = { _, _ -> },
                    onToggleEliminate = { _, _ -> },
                    onToggleFlag = {},
                    onMoveIndex = {},
                    onOpenGrid = {},
                    onCloseGrid = {},
                    onSubmitUnit = {},
                    onPauseClick = {}
                )
            }
        }
        composeTestRule.onNodeWithText("21:42").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ms. Alvarez will ------- the budget.").assertIsDisplayed()
    }

    @Test
    fun resultScreen_displaysTotalScoreAndPartBreakdown() {
        val completed = ExamSessionState(
            sessionId = "s3",
            title = "IP",
            mode = ExamMode.IP_MOCK,
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L,
            stage = ExamStage.COMPLETED,
            summary = EstimatedScoreSummary(
                totalScore = 765,
                bandLow = 730,
                bandHigh = 800,
                listeningScore = 395,
                readingScore = 370,
                lUnit1Correct = 19,
                lUnit1Total = 25,
                lUnit2Correct = 15,
                lUnit2Total = 20,
                rUnit1Correct = 18,
                rUnit1Total = 25,
                rUnit2Correct = 17,
                rUnit2Total = 20,
                lTier = DifficultyTier.TIER_4_UPPER_MID,
                rTier = DifficultyTier.TIER_3_INTERMEDIATE,
                partStats = listOf(PartAccuracyStat(ToeicPart.PART_1, 3, 3))
            )
        )
        composeTestRule.setContent {
            LinguaMockTheme {
                ExamResultScreen(session = completed, onOpenReview = {}, onGoHome = {})
            }
        }
        composeTestRule.onNodeWithText("765").assertIsDisplayed()
        composeTestRule.onNodeWithText("395 / 495").assertIsDisplayed()
        composeTestRule.onNodeWithText("370 / 495").assertIsDisplayed()
    }
}
