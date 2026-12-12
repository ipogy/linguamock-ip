package com.linguamock.jp.data.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.AiProvider
import com.linguamock.jp.domain.model.Part1PhotoPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "linguamock_settings")

/** User-configurable AI provider, models, and learning settings. */
data class AppSettings(
    val modelConfig: AiModelConfig = AiModelConfig(),
    val targetScore: Int = DEFAULT_TARGET_SCORE,
    val audioCacheLimitMb: Int = DEFAULT_CACHE_LIMIT_MB,
    val lastConnectionTierLabel: String = ""
) {
    companion object {
        const val DEFAULT_TARGET_SCORE = 800
        const val DEFAULT_CACHE_LIMIT_MB = 500
    }
}

/** Persistent DataStore repository for app preferences. */
class SettingsRepository(private val context: Context) {
    private val aiProviderKey = stringPreferencesKey("ai_provider")
    private val llmModelKey = stringPreferencesKey("llm_model")
    private val ttsConvModelKey = stringPreferencesKey("tts_conv_model")
    private val ttsSingleModelKey = stringPreferencesKey("tts_single_model")
    private val imageModelKey = stringPreferencesKey("image_model")
    private val part1PolicyKey = stringPreferencesKey("part1_policy")
    private val solverValidationKey = booleanPreferencesKey("solver_validation_enabled")
    private val targetScoreKey = intPreferencesKey("target_score")
    private val cacheLimitMbKey = intPreferencesKey("cache_limit_mb")
    private val lastTierLabelKey = stringPreferencesKey("last_tier_label")
    private val ttsQwenMigratedKey = booleanPreferencesKey("tts_qwen_migrated")

    val settingsFlow: Flow<AppSettings> =
        context.appSettingsDataStore.data.map { prefs ->
            val providerName = prefs[aiProviderKey]
            val provider = AiProvider.entries.firstOrNull { it.name == providerName } ?: AiProvider.GEMINI_DIRECT
            val policyName = prefs[part1PolicyKey]
            val policy = Part1PhotoPolicy.entries.firstOrNull { it.name == policyName }
                ?: Part1PhotoPolicy.AI_WITH_BUNDLED_FALLBACK
            val defaultLlm = if (provider == AiProvider.OPEN_ROUTER) {
                AiModelConfig.DEFAULT_OPENROUTER_LLM_MODEL
            } else {
                AiModelConfig.DEFAULT_LLM_MODEL
            }
            val defaultTts = if (provider == AiProvider.OPEN_ROUTER) {
                AiModelConfig.DEFAULT_OPENROUTER_TTS_MODEL
            } else {
                AiModelConfig.DEFAULT_TTS_CONVERSATION_MODEL
            }
            AppSettings(
                modelConfig = AiModelConfig(
                    provider = provider,
                    llmModel = prefs[llmModelKey] ?: defaultLlm,
                    ttsConversationModel = prefs[ttsConvModelKey] ?: defaultTts,
                    ttsSingleModel = prefs[ttsSingleModelKey] ?: defaultTts,
                    imageModel = prefs[imageModelKey] ?: AiModelConfig.DEFAULT_IMAGE_MODEL,
                    part1PhotoPolicy = policy,
                    solverValidationEnabled = prefs[solverValidationKey] ?: false
                ),
                targetScore = prefs[targetScoreKey] ?: AppSettings.DEFAULT_TARGET_SCORE,
                audioCacheLimitMb = prefs[cacheLimitMbKey] ?: AppSettings.DEFAULT_CACHE_LIMIT_MB,
                lastConnectionTierLabel = prefs[lastTierLabelKey] ?: ""
            )
        }

    suspend fun currentSettings(): AppSettings = settingsFlow.first()

    /**
     * 旧既定（Kokoro）のままの OpenRouter 利用者を Qwen Audio へ一度だけ移行する。
     * 移行後にユーザーが別モデルを選んだ場合は上書きしない。
     */
    suspend fun migrateLegacyOpenRouterTtsToQwen() {
        context.appSettingsDataStore.edit { prefs ->
            if (prefs[ttsQwenMigratedKey] == true) return@edit
            val provider = AiProvider.entries.firstOrNull { it.name == prefs[aiProviderKey] }
            if (provider == AiProvider.OPEN_ROUTER) {
                val legacy = AiModelConfig.LEGACY_OPENROUTER_TTS_MODEL
                val conversation = prefs[ttsConvModelKey]
                val single = prefs[ttsSingleModelKey]
                val untouched = (conversation == null || conversation == legacy) &&
                    (single == null || single == legacy)
                if (untouched) {
                    prefs[ttsConvModelKey] = AiModelConfig.DEFAULT_OPENROUTER_TTS_MODEL
                    prefs[ttsSingleModelKey] = AiModelConfig.DEFAULT_OPENROUTER_TTS_MODEL
                }
            }
            prefs[ttsQwenMigratedKey] = true
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[aiProviderKey] = settings.modelConfig.provider.name
            prefs[llmModelKey] = settings.modelConfig.llmModel
            prefs[ttsConvModelKey] = settings.modelConfig.ttsConversationModel
            prefs[ttsSingleModelKey] = settings.modelConfig.ttsSingleModel
            prefs[imageModelKey] = settings.modelConfig.imageModel
            prefs[part1PolicyKey] = settings.modelConfig.part1PhotoPolicy.name
            prefs[solverValidationKey] = settings.modelConfig.solverValidationEnabled
            prefs[targetScoreKey] = settings.targetScore
            prefs[cacheLimitMbKey] = settings.audioCacheLimitMb
            prefs[lastTierLabelKey] = settings.lastConnectionTierLabel
        }
    }

    suspend fun updateConnectionTierLabel(label: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[lastTierLabelKey] = label
        }
    }
}
