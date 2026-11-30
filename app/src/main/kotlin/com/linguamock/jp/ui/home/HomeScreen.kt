package com.linguamock.jp.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguamock.jp.R
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ToeicPart
import com.linguamock.jp.ui.components.LinguaMockTopBar
import com.linguamock.jp.ui.components.StartLaunchTargetPickerHost
import com.linguamock.jp.ui.components.StatusPill
import com.linguamock.jp.ui.components.TopBarIconButton
import com.linguamock.jp.ui.theme.AppColors
import com.linguamock.jp.ui.theme.TabularNumberStyle

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSession: (String) -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.refreshKeyStatus()
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreenContent(
        uiState = uiState,
        onOpenSettings = onOpenSettings,
        onOpenHistory = onOpenHistory,
        onStartIpMock = {
            if (!uiState.hasApiKey) {
                onOpenSettings()
            } else {
                viewModel.startNewIpMock(onOpenSession)
            }
        },
        onStartExistingIpMock = { viewModel.startExistingRandomIpMock(onOpenSession) },
        onResumeSession = { session -> onOpenSession(session.sessionId) },
        onStartPartPractice = { part ->
            if (!uiState.hasApiKey) {
                onOpenSettings()
            } else {
                viewModel.startPartPractice(part, onOpenSession)
            }
        },
        onStartExistingPartPractice = { part -> viewModel.startExistingRandomPartPractice(part, onOpenSession) }
    )
}

@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onStartIpMock: () -> Unit,
    onResumeSession: (com.linguamock.jp.domain.model.ExamSessionState) -> Unit,
    onStartPartPractice: (ToeicPart) -> Unit,
    onStartExistingIpMock: () -> Unit = {},
    onStartExistingPartPractice: (ToeicPart) -> Unit = {}
) {
    var launchTarget by remember { mutableStateOf<StartLaunchTarget?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        containerColor = AppColors.Background,
        topBar = {
            LinguaMockTopBar(
                title = "LinguaMock IP",
                subtitle = "TOEIC® IP形式 実戦模試",
                actions = {
                    TopBarIconButton(
                        ImageVector.vectorResource(com.linguamock.jp.R.drawable.ic_assessment),
                        stringResource(R.string.cd_history),
                        onOpenHistory
                    )
                    TopBarIconButton(Icons.Default.Settings, stringResource(R.string.cd_settings), onOpenSettings)
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.inProgressSession?.let { ResumeBannerCard(it) { onResumeSession(it) } }
            IpMockHeroCard { launchTarget = StartLaunchTarget.IpMock }
            LatestScoreCard(uiState.targetScore, uiState.latestCompletedSession)
            PartPracticeSection { part -> launchTarget = StartLaunchTarget.PartPractice(part) }
            ApiStatusBar(uiState.hasApiKey, uiState.activeModelName, onOpenSettings)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    StartLaunchTargetPickerHost(
        target = launchTarget,
        hasApiKey = uiState.hasApiKey,
        existingPool = uiState.existingPool,
        onStartNewIpMock = onStartIpMock,
        onStartExistingIpMock = onStartExistingIpMock,
        onStartNewPart = onStartPartPractice,
        onStartExistingPart = onStartExistingPartPractice,
        onDismiss = { launchTarget = null }
    )
}

@Composable
private fun ResumeBannerCard(session: com.linguamock.jp.domain.model.ExamSessionState, onResume: () -> Unit) {
    val detailText = when (session.stage) {
        ExamStage.LISTENING_U1 -> "Listening 前半 · 第${session.currentListeningIndexInUnit + 1}問"
        ExamStage.LISTENING_U2 -> "Listening 後半 · 第${session.currentListeningIndexInUnit + 1}問"
        ExamStage.READING_U1 ->
            "Reading 前半 · 第${session.currentReadingIndexInUnit + 1}問 (残り ${session.readingRemainingSeconds / 60}分)"
        ExamStage.READING_U2 ->
            "Reading 後半 · 第${session.currentReadingIndexInUnit + 1}問 (残り ${session.readingRemainingSeconds / 60}分)"
        else -> if (session.allQuestions().isNotEmpty()) {
            "準備完了 · タップしてスタート"
        } else {
            "バックグラウンドで問題を作成中..."
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onResume),
        shape = RoundedCornerShape(14.dp),
        color = AppColors.AmberBg,
        border = BorderStroke(1.2.dp, AppColors.AmberBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("中断中の模試を再開できます", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                Text(detailText, fontSize = 12.sp, color = AppColors.TextSecondary)
            }
            StatusPill(
                text = "再開",
                containerColor = AppColors.Amber,
                contentColor = AppColors.OnPrimary,
                icon = Icons.Default.PlayArrow
            )
        }
    }
}

@Composable
private fun IpMockHeroCard(onStartClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(AppColors.PrimaryDark, AppColors.PrimaryDeep)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroBadgeRow()
            Text(
                text = "オンライン IP 形式 模擬テスト",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.OnPrimary
            )
            Text(
                text = "Listening 45問と Reading 45問を出題。前半の正答率に合わせて後半の難易度が自動調整されます。",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = Color(0xFFE2E8F0)
            )
            HeroStartButton(onStartClick = onStartClick)
        }
    }
}

@Composable
private fun HeroBadgeRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusPill(
            text = "レベル自動調整",
            containerColor = Color(0xFF1E40AF),
            contentColor = Color(0xFFDBEAFE),
            borderColor = Color(0xFF60A5FA),
            icon = ImageVector.vectorResource(com.linguamock.jp.R.drawable.ic_auto_awesome)
        )
        StatusPill(
            text = "約60分 · 90問",
            containerColor = Color(0xFF064E3B),
            contentColor = Color(0xFFA7F3D0),
            borderColor = Color(0xFF34D399),
            icon = ImageVector.vectorResource(com.linguamock.jp.R.drawable.ic_schedule)
        )
    }
}

@Composable
private fun HeroStartButton(onStartClick: () -> Unit) {
    Button(
        onClick = onStartClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.Surface,
            contentColor = AppColors.PrimaryDark
        )
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = "模擬テストを始める",
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun LatestScoreCard(targetScore: Int, latestSession: com.linguamock.jp.domain.model.ExamSessionState?) {
    val summary = latestSession?.summary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.2.dp, AppColors.Border)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("最新の推定スコア", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.TextSecondary)
                StatusPill(
                    text = "目標 $targetScore",
                    containerColor = AppColors.PrimaryBg,
                    contentColor = AppColors.Primary,
                    useMonospace = true
                )
            }
            if (summary != null) {
                LatestScoreSummaryRow(summary = summary)
            } else {
                Text(
                    text = "まだ受験履歴がありません。最初の模試を始めてみましょう。",
                    fontSize = 12.sp,
                    color = AppColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun LatestScoreSummaryRow(summary: com.linguamock.jp.domain.model.EstimatedScoreSummary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "${summary.totalScore}",
                style = MaterialTheme.typography.headlineLarge,
                color = AppColors.PrimaryDark
            )
            Text(
                text = "(${summary.bandLow}-${summary.bandHigh})",
                fontSize = 12.sp,
                color = AppColors.TextMuted,
                style = TabularNumberStyle,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "L ${summary.listeningScore}",
                fontSize = 13.sp,
                color = AppColors.Teal,
                style = TabularNumberStyle
            )
            Text(
                text = "R ${summary.readingScore}",
                fontSize = 13.sp,
                color = AppColors.Primary,
                style = TabularNumberStyle
            )
        }
    }
}

@Composable
private fun PartPracticeSection(onStartPartPractice: (ToeicPart) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("パート別ミニ演習", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
            Text("短時間で弱点克服", fontSize = 12.sp, color = AppColors.TextMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PartPracticeTile("Part 1 写真", "3問 · 画像+音声", AppColors.Teal, {
                onStartPartPractice(ToeicPart.PART_1)
            }, Modifier.weight(1f))
            PartPracticeTile("Part 2 応答", "5問 · 3択音声", AppColors.Teal, {
                onStartPartPractice(ToeicPart.PART_2)
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PartPracticeTile("Part 3 会話", "9問 · 複数話者", AppColors.Teal, {
                onStartPartPractice(ToeicPart.PART_3)
            }, Modifier.weight(1f))
            PartPracticeTile("Part 4 説明文", "9問 · トーク", AppColors.Teal, {
                onStartPartPractice(ToeicPart.PART_4)
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PartPracticeTile("Part 5 短文穴埋", "7問 · 文法/語彙", AppColors.Primary, {
                onStartPartPractice(ToeicPart.PART_5)
            }, Modifier.weight(1f))
            PartPracticeTile("Part 6 長文穴埋", "8問 · 文挿入含む", AppColors.Primary, {
                onStartPartPractice(ToeicPart.PART_6)
            }, Modifier.weight(1f))
        }
        PartPracticeTile("Part 7 読解", "9問 · 長文読解", AppColors.Primary, {
            onStartPartPractice(ToeicPart.PART_7)
        }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun PartPracticeTile(
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentColor)
            Text(subtitle, fontSize = 12.sp, color = AppColors.TextMuted)
        }
    }
}

@Composable
private fun ApiStatusBar(hasApiKey: Boolean, modelName: String, onClick: () -> Unit) {
    val bg = if (hasApiKey) AppColors.TealBg else AppColors.RoseBg
    val border = if (hasApiKey) AppColors.TealBorder else AppColors.RoseBorder
    val iconColor = if (hasApiKey) AppColors.Teal else AppColors.Rose
    val label = if (hasApiKey) "AI設定済み ($modelName)" else "APIキー未設定（タップして入力）"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (hasApiKey) {
                        ImageVector.vectorResource(
                            com.linguamock.jp.R.drawable.ic_shield
                        )
                    } else {
                        Icons.Default.Warning
                    },
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = iconColor
            )
        }
    }
}
