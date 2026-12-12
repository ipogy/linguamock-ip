package com.linguamock.jp.data.remote.openrouter

import com.linguamock.jp.domain.gateway.AiModelConfig
import com.linguamock.jp.domain.gateway.AiProvider
import com.linguamock.jp.domain.model.EnglishAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenRouterTtsVoiceCatalogTest {
    private val qwen = "qwen/qwen-audio-3.1-tts-flash"

    @Test
    fun qwen_isSelectableAndDefaultForOpenRouter() {
        assertTrue(AiModelConfig.openRouterTtsCandidates.first() == qwen)
        assertEquals(
            qwen,
            AiModelConfig.defaultForProvider(AiProvider.OPEN_ROUTER).ttsConversationModel
        )
        assertEquals(
            qwen,
            AiModelConfig.defaultForProvider(AiProvider.OPEN_ROUTER).ttsSingleModel
        )
    }

    @Test
    fun qwen_usesAmericanEnglishVoicesForUsAccent() {
        assertEquals("Ava_v3.1", OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.US, true, 0))
        assertEquals("Beth_v3.1", OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.US, true, 1))
        assertEquals("Brian_v3.1", OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.US, false, 0))
        assertEquals("David_v3.1", OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.US, false, 1))
    }

    @Test
    fun qwen_usesBritishEnglishVoicesForUkAccent() {
        assertEquals("Emily_v3.1", OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.UK, true, 0))
        assertEquals("Eric_v3.1", OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.UK, false, 0))
    }

    @Test
    fun qwen_maleAndFemaleDiffer() {
        assertNotEquals(
            OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.US, false, 0),
            OpenRouterTtsVoiceCatalog.pickVoice(qwen, EnglishAccent.US, true, 0)
        )
    }

    @Test
    fun qwenProfileUsesMp3AndInstructions() {
        val profile = OpenRouterTtsVoiceCatalog.profileForModel(qwen)

        assertEquals("mp3", profile.format)
        assertTrue(profile.supportsInstructions)
    }
}
