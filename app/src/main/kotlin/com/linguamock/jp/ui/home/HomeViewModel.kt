package com.linguamock.jp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.linguamock.jp.data.local.ExamRepository
import com.linguamock.jp.data.security.AppSettings
import com.linguamock.jp.data.security.SettingsRepository
import com.linguamock.jp.domain.engine.ExistingPoolSummary
import com.linguamock.jp.domain.engine.ExistingQuestionBankEngine
import com.linguamock.jp.domain.gateway.ApiKeyProvider
import com.linguamock.jp.domain.model.ExamMode
import com.linguamock.jp.domain.model.ExamSessionState
import com.linguamock.jp.domain.model.ExamStage
import com.linguamock.jp.domain.model.ToeicPart
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Launch target represented by the Home New-vs-Existing mode picker. */
sealed interface StartLaunchTarget {
    data object IpMock : StartLaunchTarget
    data class PartPractice(val part: ToeicPart) : StartLaunchTarget
}

/** UI state for the Home Dashboard screen. */
data class HomeUiState(
    val hasApiKey: Boolean = false,
    val activeModelName: String = "",
    val targetScore: Int = AppSettings.DEFAULT_TARGET_SCORE,
    val inProgressSession: ExamSessionState? = null,
    val latestCompletedSession: ExamSessionState? = null,
    val existingPool: ExistingPoolSummary = ExistingPoolSummary()
)

/** ViewModel driving Home screen summary and exam session initialization. */
class HomeViewModel(
    private val apiKeyProvider: ApiKeyProvider,
    private val settingsRepository: SettingsRepository,
    private val examRepository: ExamRepository
) : ViewModel() {
    private val hasApiKeyFlow = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> =
        combine(
            hasApiKeyFlow,
            settingsRepository.settingsFlow,
            examRepository.observeLatestInProgress(),
            examRepository.observeCompletedSessions(),
            examRepository.observeAllSessions()
        ) { hasKey, settings, inProgress, completed, allSessions ->
            HomeUiState(
                hasApiKey = hasKey,
                activeModelName = "${settings.modelConfig.provider.displayName} · ${settings.modelConfig.llmModel}",
                targetScore = settings.targetScore,
                inProgressSession = inProgress,
                latestCompletedSession = completed.firstOrNull(),
                existingPool = ExistingQuestionBankEngine.summarizePool(allSessions)
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = HomeUiState()
        )

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                hasApiKeyFlow.value =
                    !apiKeyProvider.getApiKeyForProvider(settings.modelConfig.provider).isNullOrBlank()
            }
        }
        refreshKeyStatus()
    }

    fun refreshKeyStatus() {
        viewModelScope.launch {
            val activeProvider = settingsRepository.currentSettings().modelConfig.provider
            hasApiKeyFlow.value = !apiKeyProvider.getApiKeyForProvider(activeProvider).isNullOrBlank()
        }
    }

    fun startNewIpMock(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val session = ExamSessionState(
                sessionId = UUID.randomUUID().toString(),
                title = "IP形式 模擬テスト",
                mode = ExamMode.IP_MOCK,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                stage = ExamStage.GENERATING_L_U1
            )
            examRepository.saveSession(session)
            onReady(session.sessionId)
        }
    }

    fun startPartPractice(part: ToeicPart, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val session = ExamSessionState(
                sessionId = UUID.randomUUID().toString(),
                title = "${part.labelJa} 集中演習",
                mode = ExamMode.PART_PRACTICE,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                stage = ExamStage.GENERATING_L_U1,
                practicePart = part
            )
            examRepository.saveSession(session)
            onReady(session.sessionId)
        }
    }

    fun startExistingRandomIpMock(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val sessions = examRepository.getAllSessions()
            val built = ExistingQuestionBankEngine.buildRandomIpMockSession(
                sessions = sessions,
                nowMs = System.currentTimeMillis()
            ) ?: return@launch
            examRepository.saveSession(built)
            onReady(built.sessionId)
        }
    }

    fun startExistingRandomPartPractice(part: ToeicPart, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val sessions = examRepository.getAllSessions()
            val built = ExistingQuestionBankEngine.buildRandomPartPracticeSession(
                part = part,
                sessions = sessions,
                nowMs = System.currentTimeMillis()
            ) ?: return@launch
            examRepository.saveSession(built)
            onReady(built.sessionId)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L

        fun factory(
            apiKeyProvider: ApiKeyProvider,
            settingsRepository: SettingsRepository,
            examRepository: ExamRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(apiKeyProvider, settingsRepository, examRepository) as T
        }
    }
}
