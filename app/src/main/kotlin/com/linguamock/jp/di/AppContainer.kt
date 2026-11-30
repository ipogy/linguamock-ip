package com.linguamock.jp.di

import android.content.Context
import com.linguamock.jp.audio.ListeningAudioController
import com.linguamock.jp.audio.Media3ListeningAudioController
import com.linguamock.jp.data.local.AudioCacheManager
import com.linguamock.jp.data.local.ExamRepository
import com.linguamock.jp.data.local.LinguaMockDatabase
import com.linguamock.jp.data.remote.RoutingExamGateway
import com.linguamock.jp.data.remote.gemini.DirectGoogleAiGateway
import com.linguamock.jp.data.remote.gemini.GeminiRestClient
import com.linguamock.jp.data.remote.gemini.GoogleGeminiLlmClient
import com.linguamock.jp.data.remote.gemini.GoogleGeminiPart1PhotoClient
import com.linguamock.jp.data.remote.gemini.GoogleGeminiTtsClient
import com.linguamock.jp.data.remote.openrouter.OpenRouterExamGateway
import com.linguamock.jp.data.remote.openrouter.OpenRouterRestClient
import com.linguamock.jp.data.security.AndroidKeystoreApiKeyStore
import com.linguamock.jp.data.security.SettingsRepository
import com.linguamock.jp.domain.gateway.ApiKeyProvider
import com.linguamock.jp.domain.gateway.ExamGenerationGateway
import com.linguamock.jp.domain.gateway.ExamNotifier
import com.linguamock.jp.notifications.AndroidExamNotifier
import com.linguamock.jp.service.AndroidGenerationForegroundController
import com.linguamock.jp.service.ExamGenerationManager
import com.linguamock.jp.service.GenerationForegroundController
import kotlinx.coroutines.CoroutineScope

/** Manual dependency container decoupling UI/ViewModels from concrete AI and persistence implementations. */
class AppContainer(private val context: Context) {
    val apiKeyProvider: ApiKeyProvider by lazy {
        AndroidKeystoreApiKeyStore(context)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(context)
    }

    val database: LinguaMockDatabase by lazy {
        LinguaMockDatabase.build(context)
    }

    val examRepository: ExamRepository by lazy {
        ExamRepository(database.examSessionDao())
    }

    val audioCacheManager: AudioCacheManager by lazy {
        AudioCacheManager(context)
    }

    val examNotifier: ExamNotifier by lazy {
        AndroidExamNotifier(context)
    }

    private val sharedHttpClient by lazy {
        GeminiRestClient.defaultOkHttpClient()
    }

    private val geminiRestClient: GeminiRestClient by lazy {
        GeminiRestClient(apiKeyProvider = apiKeyProvider, httpClient = sharedHttpClient)
    }

    private val openRouterRestClient: OpenRouterRestClient by lazy {
        OpenRouterRestClient(apiKeyProvider = apiKeyProvider, httpClient = sharedHttpClient)
    }

    private val geminiGateway: DirectGoogleAiGateway by lazy {
        DirectGoogleAiGateway(
            restClient = geminiRestClient,
            llmClient = GoogleGeminiLlmClient(geminiRestClient),
            ttsClient = GoogleGeminiTtsClient(geminiRestClient),
            photoClient = GoogleGeminiPart1PhotoClient(geminiRestClient, audioCacheManager),
            cacheManager = audioCacheManager,
            settingsRepository = settingsRepository
        )
    }

    private val openRouterGateway: OpenRouterExamGateway by lazy {
        OpenRouterExamGateway(
            restClient = openRouterRestClient,
            cacheManager = audioCacheManager,
            settingsRepository = settingsRepository
        )
    }

    val examGateway: ExamGenerationGateway by lazy {
        RoutingExamGateway(
            settingsRepository = settingsRepository,
            geminiGateway = geminiGateway,
            openRouterGateway = openRouterGateway
        )
    }

    val generationForegroundController: GenerationForegroundController by lazy {
        AndroidGenerationForegroundController(context)
    }

    val examGenerationManager: ExamGenerationManager by lazy {
        ExamGenerationManager(
            examRepository = examRepository,
            gateway = examGateway,
            cacheManager = audioCacheManager,
            settingsRepository = settingsRepository,
            examNotifier = examNotifier,
            foregroundController = generationForegroundController
        )
    }

    fun createAudioController(scope: CoroutineScope): ListeningAudioController =
        Media3ListeningAudioController(context, scope)
}
