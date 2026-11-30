package com.linguamock.jp.data.remote.openrouter

import com.linguamock.jp.domain.gateway.RemoteModelDescriptor
import java.io.IOException
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Typed exception thrown by OpenRouter REST calls without leaking raw API keys. */
class OpenRouterApiException(
    val statusCode: Int,
    message: String,
    val isAuthError: Boolean = false,
    val isBillingOrQuotaError: Boolean = false,
    val isSchemaOrParamError: Boolean = false
) : IOException(message)

/** Internal wire codec building OpenRouter Chat Completions & Speech payloads and decoding replies. */
internal object OpenRouterWireCodec {
    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403
    private const val HTTP_PAYMENT_REQUIRED = 402
    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val HTTP_BAD_REQUEST = 400
    private const val HTTP_UNPROCESSABLE = 422
    private val authKeywords = listOf("api key", "unauthorized", "invalid auth")
    private val billingKeywords = listOf("credit", "insufficient", "rate limit")
    private val schemaKeywords = listOf("json_schema", "response_format", "reasoning", "structured", "temperature")
    private const val CREATIVE_TEMPERATURE = 0.9

    /** Returns true only for model IDs known to accept multimodal `image_url` user parts. */
    fun supportsImageInput(modelId: String): Boolean {
        val normalized = modelId.lowercase()
        val isDeepSeekTextOnly = normalized.contains("deepseek-v4-flash-0731")
        return !isDeepSeekTextOnly &&
            (
                normalized.startsWith("google/") ||
                    normalized.contains("v4.1") ||
                    normalized.contains("gpt-4o") ||
                    normalized.contains("claude")
                )
    }

    fun buildChatPayload(
        json: Json,
        modelId: String,
        systemInstruction: String,
        userPrompt: String,
        responseJsonSchema: String,
        thinkingLevel: String,
        useStrictJsonSchema: Boolean,
        imageBytes: ByteArray?,
        imageMimeType: String
    ): JsonObject = buildJsonObject {
        put("model", modelId)
        val systemText = if (useStrictJsonSchema) {
            systemInstruction
        } else {
            "$systemInstruction\n\nOutput strictly valid JSON matching this JSON Schema:\n$responseJsonSchema"
        }
        put(
            "messages",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("role", "system")
                        put("content", systemText)
                    }
                )
                add(buildUserMessage(userPrompt, modelId, imageBytes, imageMimeType))
            }
        )
        if (useStrictJsonSchema) {
            val schemaElement = json.parseToJsonElement(responseJsonSchema)
            put("temperature", CREATIVE_TEMPERATURE)
            put(
                "response_format",
                buildJsonObject {
                    put("type", "json_schema")
                    put(
                        "json_schema",
                        buildJsonObject {
                            put("name", "toeic_output")
                            put("strict", true)
                            put("schema", schemaElement)
                        }
                    )
                }
            )
            val effort = mapReasoningEffort(thinkingLevel)
            if (effort != null) {
                put("reasoning", buildJsonObject { put("effort", effort) })
            }
        } else {
            put("response_format", buildJsonObject { put("type", "json_object") })
        }
    }

    private fun buildUserMessage(
        userPrompt: String,
        modelId: String,
        imageBytes: ByteArray?,
        imageMimeType: String
    ): JsonObject = buildJsonObject {
        put("role", "user")
        if (imageBytes != null && imageBytes.isNotEmpty() && supportsImageInput(modelId)) {
            val encoded = Base64.getEncoder().encodeToString(imageBytes)
            put(
                "content",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("type", "text")
                            put("text", userPrompt)
                        }
                    )
                    add(
                        buildJsonObject {
                            put("type", "image_url")
                            put(
                                "image_url",
                                buildJsonObject { put("url", "data:$imageMimeType;base64,$encoded") }
                            )
                        }
                    )
                }
            )
        } else {
            put("content", userPrompt)
        }
    }

    fun buildSpeechPayload(
        modelId: String,
        text: String,
        voice: String,
        responseFormat: String,
        instructions: String?
    ): JsonObject = buildJsonObject {
        put("model", modelId)
        put("input", text)
        if (voice.isNotBlank()) {
            put("voice", voice)
        }
        put("response_format", responseFormat)
        if (!instructions.isNullOrBlank()) {
            put("instructions", instructions)
        }
    }

    fun buildImagePayload(modelId: String, prompt: String): JsonObject = buildJsonObject {
        put("model", modelId)
        put("prompt", prompt)
        put("aspect_ratio", "4:3")
        put("response_format", "b64_json")
        if (!modelId.lowercase().contains("mai-image")) {
            put("output_format", "jpeg")
        }
    }

    fun extractImageResult(json: Json, responseBody: String): Pair<ByteArray?, String?> {
        val root = json.parseToJsonElement(responseBody).jsonObject
        val first = root["data"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: throw OpenRouterApiException(HTTP_BAD_REQUEST, "OpenRouter から画像データが返されませんでした。")
        val b64 = first["b64_json"]?.jsonPrimitive?.contentOrNull
        val url = first["url"]?.jsonPrimitive?.contentOrNull
        val bytes = b64?.takeIf { it.isNotBlank() }?.let { Base64.getDecoder().decode(it) }
        return if (bytes != null || !url.isNullOrBlank()) {
            bytes to url
        } else {
            throw OpenRouterApiException(HTTP_BAD_REQUEST, "OpenRouter の画像応答にデータが含まれていません。")
        }
    }

    fun extractChatContent(json: Json, responseBody: String): String {
        val root = json.parseToJsonElement(responseBody).jsonObject
        val msg = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
        val raw = when (val contentElement = msg?.get("content")) {
            is JsonPrimitive -> contentElement.contentOrNull.orEmpty()
            is JsonArray -> contentElement.mapNotNull { part ->
                part.jsonObject["text"]?.jsonPrimitive?.contentOrNull
            }.joinToString("")
            else -> ""
        }
        return if (raw.isNotBlank()) {
            stripMarkdownCodeFences(raw)
        } else {
            throw OpenRouterApiException(HTTP_BAD_REQUEST, "OpenRouter から有効な JSON テキストが返されませんでした。")
        }
    }

    fun stripMarkdownCodeFences(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("```")) {
            val withoutOpen = trimmed.substringAfter('\n', trimmed)
            val closeIdx = withoutOpen.lastIndexOf("```")
            val body = if (closeIdx >= 0) withoutOpen.substring(0, closeIdx) else withoutOpen
            body.trim()
        } else {
            trimmed
        }
    }

    fun parseModelsList(json: Json, body: String): List<RemoteModelDescriptor> {
        val root = json.parseToJsonElement(body).jsonObject
        val data = root["data"]?.jsonArray ?: JsonArray(emptyList())
        return data.mapNotNull { element ->
            val obj = element.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val display = obj["name"]?.jsonPrimitive?.contentOrNull ?: id
            RemoteModelDescriptor(id = id, displayName = display)
        }
    }

    fun buildApiException(json: Json, statusCode: Int, rawBody: String): OpenRouterApiException {
        val errorMsg = runCatching {
            val root = json.parseToJsonElement(rawBody).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull().orEmpty().ifBlank { "OpenRouter API エラー (HTTP $statusCode)" }

        val lower = errorMsg.lowercase()
        val isAuth = statusCode in setOf(HTTP_UNAUTHORIZED, HTTP_FORBIDDEN) || authKeywords.any(lower::contains)
        val isBilling = statusCode in setOf(HTTP_PAYMENT_REQUIRED, HTTP_TOO_MANY_REQUESTS) ||
            billingKeywords.any(lower::contains)
        val isSchemaParam = statusCode in setOf(HTTP_BAD_REQUEST, HTTP_UNPROCESSABLE) &&
            schemaKeywords.any(lower::contains)
        return OpenRouterApiException(
            statusCode = statusCode,
            message = errorMsg,
            isAuthError = isAuth,
            isBillingOrQuotaError = isBilling,
            isSchemaOrParamError = isSchemaParam
        )
    }

    private fun mapReasoningEffort(thinkingLevel: String): String? = when (thinkingLevel.lowercase()) {
        "minimal", "low" -> "low"
        "high" -> "high"
        "medium" -> "medium"
        else -> null
    }
}
