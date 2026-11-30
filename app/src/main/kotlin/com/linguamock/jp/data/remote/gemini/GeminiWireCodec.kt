package com.linguamock.jp.data.remote.gemini

import android.util.Base64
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

/** Request payload builders and response extractors for [GeminiRestClient]. */
internal object GeminiWireCodec {
    private const val HTTP_BAD_REQUEST = 400
    private const val HTTP_FORBIDDEN = 403
    private const val HTTP_UNAUTHORIZED = 401
    private const val DEFAULT_TEMPERATURE = 0.95

    fun buildStructuredPayload(
        json: Json,
        systemInstruction: String,
        userPrompt: String,
        responseJsonSchema: String,
        thinkingLevel: String,
        imageBytes: ByteArray?,
        imageMimeType: String
    ): JsonObject {
        val schemaElement = json.parseToJsonElement(responseJsonSchema)
        val userParts = buildJsonArray {
            if (imageBytes != null) {
                add(
                    buildJsonObject {
                        put(
                            "inlineData",
                            buildJsonObject {
                                put("mimeType", imageMimeType)
                                put("data", Base64.encodeToString(imageBytes, Base64.NO_WRAP))
                            }
                        )
                    }
                )
            }
            add(buildJsonObject { put("text", userPrompt) })
        }
        return buildJsonObject {
            put(
                "systemInstruction",
                buildJsonObject {
                    put("parts", buildJsonArray { add(buildJsonObject { put("text", systemInstruction) }) })
                }
            )
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("parts", userParts)
                        }
                    )
                }
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("temperature", DEFAULT_TEMPERATURE)
                    put("responseMimeType", "application/json")
                    put("responseJsonSchema", schemaElement)
                    put("thinkingConfig", buildJsonObject { put("thinkingLevel", thinkingLevel) })
                }
            )
        }
    }

    fun buildAudioPayload(speechParts: JsonArray, speechConfig: JsonObject): JsonObject = buildJsonObject {
        put(
            "contents",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("role", "user")
                        put("parts", speechParts)
                    }
                )
            }
        )
        put(
            "generationConfig",
            buildJsonObject {
                put("responseModalities", buildJsonArray { add(JsonPrimitive("AUDIO")) })
                put("speechConfig", speechConfig)
            }
        )
    }

    fun buildImagePayload(prompt: String): JsonObject = buildJsonObject {
        put(
            "contents",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("role", "user")
                        put("parts", buildJsonArray { add(buildJsonObject { put("text", prompt) }) })
                    }
                )
            }
        )
        put(
            "generationConfig",
            buildJsonObject {
                put(
                    "responseModalities",
                    buildJsonArray {
                        add(JsonPrimitive("TEXT"))
                        add(JsonPrimitive("IMAGE"))
                    }
                )
                put(
                    "imageConfig",
                    buildJsonObject {
                        put("aspectRatio", "4:3")
                        put("imageSize", "1K")
                    }
                )
            }
        )
    }

    fun extractFirstTextPart(json: Json, responseJson: String): String {
        val parts = extractCandidateParts(json, responseJson, "Gemini response contained no candidate parts.")
        val text = parts.firstNotNullOfOrNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
        return text ?: throw GeminiApiException(0, "Gemini response contained no JSON text.")
    }

    fun extractFirstInlineData(json: Json, responseJson: String): Pair<ByteArray, String> {
        val parts = extractCandidateParts(json, responseJson, "Gemini response contained no media parts.")
        return parts.firstNotNullOfOrNull { element ->
            val inline = element.jsonObject["inlineData"]?.jsonObject
            val b64 = inline?.get("data")?.jsonPrimitive?.contentOrNull
            if (b64 != null) {
                val mime = inline["mimeType"]?.jsonPrimitive?.contentOrNull ?: "application/octet-stream"
                Base64.decode(b64, Base64.DEFAULT) to mime
            } else {
                null
            }
        } ?: throw GeminiApiException(0, "Gemini response did not include inline binary data.")
    }

    fun buildApiException(json: Json, code: Int, rawBody: String): GeminiApiException {
        val parsedMsg = try {
            json.parseToJsonElement(rawBody).jsonObject["error"]?.jsonObject
                ?.get("message")?.jsonPrimitive?.contentOrNull
        } catch (_: IllegalArgumentException) {
            null
        } ?: "HTTP $code"
        val isAuth = code == HTTP_UNAUTHORIZED ||
            (code == HTTP_BAD_REQUEST && parsedMsg.contains("API key", ignoreCase = true))
        val isBilling = code == HTTP_FORBIDDEN ||
            parsedMsg.contains("billing", ignoreCase = true) ||
            parsedMsg.contains("free tier", ignoreCase = true) ||
            parsedMsg.contains("quota", ignoreCase = true)
        return GeminiApiException(
            statusCode = code,
            message = "Gemini API error ($code): $parsedMsg",
            isAuthError = isAuth,
            isBillingOrQuotaError = isBilling
        )
    }

    private fun extractCandidateParts(json: Json, responseJson: String, emptyMessage: String): JsonArray {
        val root = json.parseToJsonElement(responseJson).jsonObject
        return root["candidates"]?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray
            ?: throw GeminiApiException(0, emptyMessage)
    }
}
