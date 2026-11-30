package com.linguamock.jp.data.remote.gemini

/**
 * Per-Part responseJsonSchema templates for Gemini Structured Outputs.
 * Kept flat per Part to stay well within Gemini FSM schema complexity limits.
 */
object GeminiJsonSchemas {
    fun part1ScenesSchema(expectedCount: Int): String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["scenes"],
          "properties": {
            "scenes": {
              "type": "array",
              "minItems": $expectedCount,
              "maxItems": $expectedCount,
              "items": { "type": "string" }
            }
          }
        }
    """.trimIndent()

    val part1QuestionSchema: String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["sceneSummary", "accent", "statements", "correctIndex", "explanationJa", "vocabulary"],
          "properties": {
            "sceneSummary": { "type": "string" },
            "accent": { "type": "string", "enum": ["US", "UK", "CA", "AU"] },
            "statements": {
              "type": "array",
              "minItems": 4,
              "maxItems": 4,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["label", "textEn", "translationJa", "distractorReasonJa"],
                "properties": {
                  "label": { "type": "string", "enum": ["A", "B", "C", "D"] },
                  "textEn": { "type": "string" },
                  "translationJa": { "type": "string" },
                  "distractorReasonJa": { "type": "string" }
                }
              }
            },
            "correctIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
            "explanationJa": { "type": "string" },
            "vocabulary": {
              "type": "array",
              "minItems": 2,
              "maxItems": 4,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["word", "meaningJa"],
                "properties": {
                  "word": { "type": "string" },
                  "meaningJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    fun part2BatchSchema(expectedCount: Int): String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["questions"],
          "properties": {
            "questions": {
              "type": "array",
              "minItems": $expectedCount,
              "maxItems": $expectedCount,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["questionType", "promptAccent", "responseAccent", "promptEn", "promptJa", "options", "correctIndex", "explanationJa"],
                "properties": {
                  "questionType": { "type": "string", "enum": ["WH_QUESTION", "YES_NO_QUESTION", "CHOICE_QUESTION", "STATEMENT", "TAG_OR_NEGATIVE", "INDIRECT_REQUEST"] },
                  "promptAccent": { "type": "string", "enum": ["US", "UK", "CA", "AU"] },
                  "responseAccent": { "type": "string", "enum": ["US", "UK", "CA", "AU"] },
                  "promptEn": { "type": "string" },
                  "promptJa": { "type": "string" },
                  "options": {
                    "type": "array",
                    "minItems": 3,
                    "maxItems": 3,
                    "items": {
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["label", "textEn", "translationJa", "distractorTrapType"],
                      "properties": {
                        "label": { "type": "string", "enum": ["A", "B", "C"] },
                        "textEn": { "type": "string" },
                        "translationJa": { "type": "string" },
                        "distractorTrapType": { "type": "string", "enum": ["CORRECT_DIRECT", "CORRECT_INDIRECT", "SOUND_ALIKE", "WORD_REPETITION", "WRONG_WH_TARGET", "WRONG_TENSE_OR_SUBJECT", "CONTEXT_MISMATCH"] }
                      }
                    }
                  },
                  "correctIndex": { "type": "integer", "minimum": 0, "maximum": 2 },
                  "explanationJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    val part3SetSchema: String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["topic", "speakers", "turns", "hasGraphic", "graphic", "questions", "vocabulary"],
          "properties": {
            "topic": { "type": "string" },
            "speakers": {
              "type": "array",
              "minItems": 2,
              "maxItems": 2,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["speakerId", "roleName", "gender", "accent"],
                "properties": {
                  "speakerId": { "type": "string", "enum": ["SPEAKER_A", "SPEAKER_B"] },
                  "roleName": { "type": "string" },
                  "gender": { "type": "string", "enum": ["FEMALE", "MALE"] },
                  "accent": { "type": "string", "enum": ["US", "UK", "CA", "AU"] }
                }
              }
            },
            "turns": {
              "type": "array",
              "minItems": 6,
              "maxItems": 12,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["speakerId", "textEn", "ttsStyleHint", "translationJa"],
                "properties": {
                  "speakerId": { "type": "string", "enum": ["SPEAKER_A", "SPEAKER_B"] },
                  "textEn": { "type": "string" },
                  "ttsStyleHint": { "type": "string" },
                  "translationJa": { "type": "string" }
                }
              }
            },
            "hasGraphic": { "type": "boolean" },
            "graphic": {
              "type": ["object", "null"],
              "additionalProperties": false,
              "required": ["graphicType", "title", "subtitle", "headers", "rows", "footnote"],
              "properties": {
                "graphicType": { "type": "string", "enum": ["TABLE", "SCHEDULE", "PRICE_LIST", "COUPON", "BAR_DATA"] },
                "title": { "type": "string" },
                "subtitle": { "type": "string" },
                "headers": { "type": "array", "items": { "type": "string" } },
                "rows": { "type": "array", "items": { "type": "array", "items": { "type": "string" } } },
                "footnote": { "type": "string" }
              }
            },
            "questions": {
              "type": "array",
              "minItems": 3,
              "maxItems": 3,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["questionCategory", "questionEn", "questionJa", "options", "correctIndex", "evidenceQuoteEn", "explanationJa"],
                "properties": {
                  "questionCategory": { "type": "string", "enum": ["MAIN_TOPIC", "DETAIL", "INTENTION_QUOTE", "GRAPHIC_SYNTHESIS", "NEXT_ACTION"] },
                  "questionEn": { "type": "string" },
                  "questionJa": { "type": "string" },
                  "options": {
                    "type": "array",
                    "minItems": 4,
                    "maxItems": 4,
                    "items": {
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["label", "textEn", "translationJa"],
                      "properties": {
                        "label": { "type": "string", "enum": ["A", "B", "C", "D"] },
                        "textEn": { "type": "string" },
                        "translationJa": { "type": "string" }
                      }
                    }
                  },
                  "correctIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
                  "evidenceQuoteEn": { "type": "string" },
                  "explanationJa": { "type": "string" }
                }
              }
            },
            "vocabulary": {
              "type": "array",
              "minItems": 3,
              "maxItems": 6,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["word", "meaningJa"],
                "properties": {
                  "word": { "type": "string" },
                  "meaningJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    val part4SetSchema: String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["topic", "speaker", "segments", "hasGraphic", "graphic", "questions", "vocabulary"],
          "properties": {
            "topic": { "type": "string" },
            "speaker": {
              "type": "object",
              "additionalProperties": false,
              "required": ["roleName", "gender", "accent", "speechCategory"],
              "properties": {
                "roleName": { "type": "string" },
                "gender": { "type": "string", "enum": ["FEMALE", "MALE"] },
                "accent": { "type": "string", "enum": ["US", "UK", "CA", "AU"] },
                "speechCategory": { "type": "string", "enum": ["VOICEMAIL", "ANNOUNCEMENT", "BROADCAST", "TOUR_GUIDE", "MEETING_EXCERPT", "TALK"] }
              }
            },
            "segments": {
              "type": "array",
              "minItems": 3,
              "maxItems": 8,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["textEn", "ttsStyleHint", "translationJa"],
                "properties": {
                  "textEn": { "type": "string" },
                  "ttsStyleHint": { "type": "string" },
                  "translationJa": { "type": "string" }
                }
              }
            },
            "hasGraphic": { "type": "boolean" },
            "graphic": {
              "type": ["object", "null"],
              "additionalProperties": false,
              "required": ["graphicType", "title", "subtitle", "headers", "rows", "footnote"],
              "properties": {
                "graphicType": { "type": "string", "enum": ["TABLE", "SCHEDULE", "PRICE_LIST", "COUPON", "BAR_DATA"] },
                "title": { "type": "string" },
                "subtitle": { "type": "string" },
                "headers": { "type": "array", "items": { "type": "string" } },
                "rows": { "type": "array", "items": { "type": "array", "items": { "type": "string" } } },
                "footnote": { "type": "string" }
              }
            },
            "questions": {
              "type": "array",
              "minItems": 3,
              "maxItems": 3,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["questionCategory", "questionEn", "questionJa", "options", "correctIndex", "evidenceQuoteEn", "explanationJa"],
                "properties": {
                  "questionCategory": { "type": "string", "enum": ["MAIN_TOPIC", "DETAIL", "INTENTION_QUOTE", "GRAPHIC_SYNTHESIS", "NEXT_ACTION"] },
                  "questionEn": { "type": "string" },
                  "questionJa": { "type": "string" },
                  "options": {
                    "type": "array",
                    "minItems": 4,
                    "maxItems": 4,
                    "items": {
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["label", "textEn", "translationJa"],
                      "properties": {
                        "label": { "type": "string", "enum": ["A", "B", "C", "D"] },
                        "textEn": { "type": "string" },
                        "translationJa": { "type": "string" }
                      }
                    }
                  },
                  "correctIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
                  "evidenceQuoteEn": { "type": "string" },
                  "explanationJa": { "type": "string" }
                }
              }
            },
            "vocabulary": {
              "type": "array",
              "minItems": 3,
              "maxItems": 6,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["word", "meaningJa"],
                "properties": {
                  "word": { "type": "string" },
                  "meaningJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    fun part5BatchSchema(expectedCount: Int): String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["questions"],
          "properties": {
            "questions": {
              "type": "array",
              "minItems": $expectedCount,
              "maxItems": $expectedCount,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["grammarCategory", "sentenceWithBlankEn", "translationJa", "options", "correctIndex", "explanationJa", "distractorNotesJa"],
                "properties": {
                  "grammarCategory": { "type": "string", "enum": ["PART_OF_SPEECH", "VERB_TENSE_VOICE", "PRONOUN", "PREPOSITION", "CONJUNCTION", "VOCABULARY_MEANING", "COLLOCATION", "RELATIVE_CLAUSE", "COMPARISON"] },
                  "sentenceWithBlankEn": { "type": "string" },
                  "translationJa": { "type": "string" },
                  "options": {
                    "type": "array",
                    "minItems": 4,
                    "maxItems": 4,
                    "items": {
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["label", "textEn", "partOfSpeech"],
                      "properties": {
                        "label": { "type": "string", "enum": ["A", "B", "C", "D"] },
                        "textEn": { "type": "string" },
                        "partOfSpeech": { "type": "string" }
                      }
                    }
                  },
                  "correctIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
                  "explanationJa": { "type": "string" },
                  "distractorNotesJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    val part6SetSchema: String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["documentType", "headerLines", "passageWithMarkersEn", "translationJa", "questions", "vocabulary"],
          "properties": {
            "documentType": { "type": "string", "enum": ["EMAIL", "MEMO", "NOTICE", "ARTICLE", "LETTER", "ADVERTISEMENT"] },
            "headerLines": { "type": "array", "items": { "type": "string" } },
            "passageWithMarkersEn": { "type": "string" },
            "translationJa": { "type": "string" },
            "questions": {
              "type": "array",
              "minItems": 4,
              "maxItems": 4,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["markerNumber", "blankType", "options", "correctIndex", "explanationJa"],
                "properties": {
                  "markerNumber": { "type": "integer", "minimum": 1, "maximum": 4 },
                  "blankType": { "type": "string", "enum": ["GRAMMAR", "VOCABULARY", "SENTENCE_INSERTION"] },
                  "options": {
                    "type": "array",
                    "minItems": 4,
                    "maxItems": 4,
                    "items": {
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["label", "textEn"],
                      "properties": {
                        "label": { "type": "string", "enum": ["A", "B", "C", "D"] },
                        "textEn": { "type": "string" }
                      }
                    }
                  },
                  "correctIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
                  "explanationJa": { "type": "string" }
                }
              }
            },
            "vocabulary": {
              "type": "array",
              "minItems": 3,
              "maxItems": 5,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["word", "meaningJa"],
                "properties": {
                  "word": { "type": "string" },
                  "meaningJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    fun part7SetSchema(passageCount: Int, questionCount: Int): String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["passageSetType", "documents", "questions", "vocabulary"],
          "properties": {
            "passageSetType": { "type": "string", "enum": ["SINGLE", "DOUBLE", "TRIPLE"] },
            "documents": {
              "type": "array",
              "minItems": $passageCount,
              "maxItems": $passageCount,
              "items": ${part7DocumentSchema()}
            },
            "questions": {
              "type": "array",
              "minItems": $questionCount,
              "maxItems": $questionCount,
              "items": ${part7QuestionSchema(passageCount)}
            },
            "vocabulary": {
              "type": "array",
              "minItems": 3,
              "maxItems": 6,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["word", "meaningJa"],
                "properties": {
                  "word": { "type": "string" },
                  "meaningJa": { "type": "string" }
                }
              }
            }
          }
        }
    """.trimIndent()

    private fun part7DocumentSchema(): String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["docLabel", "docType", "titleOrSubject", "metadataPairs", "bodyTextEn", "tableData", "translationJa"],
          "properties": {
            "docLabel": { "type": "string" },
            "docType": { "type": "string", "enum": ["EMAIL", "CHAT_THREAD", "ARTICLE", "NOTICE", "INVOICE_OR_FORM", "WEBPAGE", "SCHEDULE_OR_TABLE"] },
            "titleOrSubject": { "type": "string" },
            "metadataPairs": {
              "type": "array",
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["key", "value"],
                "properties": { "key": { "type": "string" }, "value": { "type": "string" } }
              }
            },
            "bodyTextEn": { "type": "string" },
            "tableData": {
              "type": ["object", "null"],
              "additionalProperties": false,
              "required": ["headers", "rows"],
              "properties": {
                "headers": { "type": "array", "items": { "type": "string" } },
                "rows": { "type": "array", "items": { "type": "array", "items": { "type": "string" } } }
              }
            },
            "translationJa": { "type": "string" }
          }
        }
    """.trimIndent()

    private fun part7QuestionSchema(passageCount: Int): String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["questionType", "questionEn", "questionJa", "options", "correctIndex", "evidenceDocIndex", "evidenceQuoteEn", "explanationJa"],
          "properties": {
            "questionType": { "type": "string", "enum": ["DETAIL", "NOT_TRUE", "INFERENCE", "PURPOSE", "SYNONYM_IN_CONTEXT", "SENTENCE_INSERTION", "CROSS_DOCUMENT"] },
            "questionEn": { "type": "string" },
            "questionJa": { "type": "string" },
            "options": {
              "type": "array",
              "minItems": 4,
              "maxItems": 4,
              "items": {
                "type": "object",
                "additionalProperties": false,
                "required": ["label", "textEn", "translationJa"],
                "properties": {
                  "label": { "type": "string", "enum": ["A", "B", "C", "D"] },
                  "textEn": { "type": "string" },
                  "translationJa": { "type": "string" }
                }
              }
            },
            "correctIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
            "evidenceDocIndex": { "type": "integer", "minimum": 0, "maximum": ${passageCount - 1} },
            "evidenceQuoteEn": { "type": "string" },
            "explanationJa": { "type": "string" }
          }
        }
    """.trimIndent()

    val solverCheckSchema: String = """
        {
          "type": "object",
          "additionalProperties": false,
          "required": ["selectedIndex", "isUnambiguous", "reason"],
          "properties": {
            "selectedIndex": { "type": "integer", "minimum": 0, "maximum": 3 },
            "isUnambiguous": { "type": "boolean" },
            "reason": { "type": "string" }
          }
        }
    """.trimIndent()
}
