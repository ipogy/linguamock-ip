# Part 1〜7 対応 JSON スキーマ＆プロンプト設計書

- **対象 API**: Gemini Developer API (`v1beta` `generateContent`)
- **関連文書**: [requirements_specification.md](file:///c:/Users/sghar/Documents/apps/linguamock-jp/docs/requirements_specification.md)

---

## 1. スキーマ設計の重要原則

Gemini API の Structured Outputs（`responseMimeType: "application/json"` + `responseJsonSchema`）は、スキーマを有限状態機械（FSM）へコンパイルしてトークン制約を行うため、以下を設計ルールとする。

1. **Part 単位の分割スキーマ（巨大 `anyOf` の回避）**:
   - 全 Part を1つの巨大なポリモーフィック JSON で一度に生成すると、深いネストと `anyOf` 分岐により `400 INVALID_ARGUMENT`（スキーマ複雑度超過）や品質低下を招く。
   - **Part 1〜7 ごとに独立・フラットな `responseJsonSchema` と専用プロンプト** で生成し、Part 単位の並列呼び出し＆リトライを可能にする。
2. **表示用テキストと TTS 用テキストの分離**:
   - リスニング問題では画面用の自然表記（例：`Mr. Sato`, `$1,250`, `Q32`）と、TTS が誤読しない読み上げ用台本（例：話者タグ、間・スタイル指示）を別フィールドに分ける。
3. **Part 1 の「画像ファースト」生成**:
   - テキスト先行で画像を生成すると「誤答に書いた物が偶然写真に写り込む」矛盾が起きるため、**①画像を用意（生成またはストック選択）→ ②画像を `gemini-4-hydrogen` に渡して4択を生成** する。
4. **図表（Part 3・4）は Compose 描画用の構造化データ**:
   - 画像生成 API ではなく、型付きテーブル・クーポン・簡易グラフ・案内図の JSON として生成し、アプリ側で鮮明に描画する。

---

## 2. 共通生成パラメータ（プロンプト注入コンテキスト）

各 Part の生成リクエスト前に、アプリ側の出題エンジンが以下を決定してプロンプトへ埋め込む。

```json
{
  "unit": "UNIT_1",
  "difficultyTier": "TIER_3_INTERMEDIATE",
  "targetCefr": "B1-B2 (TOEIC 550-780)",
  "itemCount": 4,
  "assignedAccents": ["US", "UK"],
  "assignedDomain": "Logistics / Warehouse Operations",
  "grammarOrTypeMatrix": ["Indirect question", "Time/Place WH-question"],
  "avoidTopics": ["Office meeting rescheduling", "Flight delay"]
}
```

### API リクエスト共通設定（問題生成用）
- **Endpoint**: `POST https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent`
- **Header**: `x-goog-api-key: <USER_GEMINI_API_KEY>`
- **thinkingLevel の使い分け**:
  - Part 2 / Part 5（短文）: `"low"`（高速・低コスト）
  - Part 1 / Part 3 / Part 4 / Part 6: `"medium"`
  - Part 7 / 品質クロスチェック検証: `"high"`

---

## 3. Part 別 `responseJsonSchema` とプロンプト設計

### 3.1 Part 1：写真描写問題（3問 × 1問あたり4択）

#### ステップ 1：写真準備（Paid時は画像生成、Free時は同梱写真プール）
```json
// POST .../models/gemini-nano-banana-2.1:generateContent
{
  "contents": [
    {
      "parts": [
        {
          "text": "Generate a realistic candid photograph suitable for a TOEIC Part 1 listening test. Scene: A technician inspecting equipment in a bright modern laboratory, wearing safety glasses, holding a tablet. Natural lighting, no overlaid text, no watermarks, realistic photography style."
        }
      ]
    }
  ],
  "generationConfig": {
    "responseModalities": ["TEXT", "IMAGE"],
    "imageConfig": {
      "aspectRatio": "4:3",
      "imageSize": "1K"
    }
  }
}
```

#### ステップ 2：画像を入力して Part 1 問題 JSON を生成
- `contents[0].parts` に `inlineData`（写真 Base64）とプロンプトテキストを同梱する。

**`responseJsonSchema` (Part 1 1問分)**:
```json
{
  "type": "object",
  "additionalProperties": false,
  "required": ["sceneSummary", "accent", "statements", "correctIndex", "explanationJa", "vocabulary"],
  "properties": {
    "sceneSummary": { "type": "string", "description": "Objective description of what is visible in the photo." },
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
          "textEn": { "type": "string", "description": "Short spoken statement (6-13 words). No label prefix like (A)." },
          "translationJa": { "type": "string" },
          "distractorReasonJa": { "type": "string", "description": "Why this choice matches or contradicts the photo." }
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
```

**プロンプト要点**:
- 「写真に**確実に写っている動作・状態**だけを正解1つにし、他の3つは明確な誤り（別動作、写っていない物体、誤った位置関係、類似音トラップ）にすること。推測でしか言えない描写を正解にしないこと。」

---

### 3.2 Part 2：応答問題（Unit 1: 4問 / Unit 2: 5問、**3択 A/B/C**）

**`responseJsonSchema` (バッチ生成用)**:
```json
{
  "type": "object",
  "additionalProperties": false,
  "required": ["questions"],
  "properties": {
    "questions": {
      "type": "array",
      "minItems": 4,
      "maxItems": 5,
      "items": {
        "type": "object",
        "additionalProperties": false,
        "required": ["questionType", "promptAccent", "responseAccent", "promptEn", "promptJa", "options", "correctIndex", "explanationJa"],
        "properties": {
          "questionType": {
            "type": "string",
            "enum": ["WH_QUESTION", "YES_NO_QUESTION", "CHOICE_QUESTION", "STATEMENT", "TAG_OR_NEGATIVE", "INDIRECT_REQUEST"]
          },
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
                "distractorTrapType": {
                  "type": "string",
                  "enum": ["CORRECT_DIRECT", "CORRECT_INDIRECT", "SOUND_ALIKE", "WORD_REPETITION", "WRONG_WH_TARGET", "WRONG_TENSE_OR_SUBJECT", "CONTEXT_MISMATCH"]
                }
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
```

**プロンプト要点**:
- 「TOEIC Part 2 準拠の**3択（A, B, C）**を生成する。高難度ティアでは、間接応答（例：`Who...` に `"I think Sarah knows."` / `"The schedule hasn't been posted yet."`）を意図的に混ぜ、類似音や語句繰り返しの誤答トラップを作ること。」

---

### 3.3 Part 3：会話問題（セット単位：会話1本＋設問3問、任意で図表）

1セットずつ（または2〜3セットを並列）生成する。`multiSpeakerVoiceConfig` の安定上限に合わせ、標準会話は **2話者（`SPEAKER_A`, `SPEAKER_B`）** とする。

**`responseJsonSchema` (Part 3 1セット＝3問)**:
```json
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
          "roleName": { "type": "string", "description": "e.g. Store Manager, Customer" },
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
          "ttsStyleHint": { "type": "string", "description": "Short English delivery cue e.g. 'polite and slightly concerned'" },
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
        "rows": {
          "type": "array",
          "items": {
            "type": "array",
            "items": { "type": "string" }
          }
        },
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
          "questionCategory": {
            "type": "string",
            "enum": ["MAIN_TOPIC", "DETAIL", "INTENTION_QUOTE", "GRAPHIC_SYNTHESIS", "NEXT_ACTION"]
          },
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
```

**プロンプト要点**:
- 「`speakers` は必ず男女別、または声質の異なる2名構成にすること。`hasGraphic: true` を指定した場合は、設問3問のうち1問を `GRAPHIC_SYNTHESIS`（会話内では直接商品名や金額を言わず、時間・部屋番号・条件などの手がかりと図表を照合して解くTOEIC特有の形式）にすること。」
- 「`INTENTION_QUOTE`（意図問題：`What does the woman mean when she says, "..."?`）を出す場合は、会話本文のセリフと一字一句一致する引用文を含めること。」

---

### 3.4 Part 4：説明文問題（セット単位：モノローグ1本＋設問3問、任意で図表）

Part 3 とほぼ同型だが、話者は1名（`speaker` 単一オブジェクト）とし、種別（留守電・社内アナウンス・ラジオ広告・ツアー案内・会議抜粋）を指定する。

**`responseJsonSchema` 主要差分 (Part 4 1セット＝3問)**:
- `speakers` 配列ではなく単一 `speaker`（`roleName`, `gender`, `accent`, `speechCategory` [`VOICEMAIL`, `ANNOUNCEMENT`, `BROADCAST`, `TOUR_GUIDE`, `MEETING_EXCERPT`, `TALK`]）。
- `scriptParagraphs`（発話セグメント配列：`textEn`, `ttsStyleHint`, `translationJa`）。
- `hasGraphic` / `graphic` / `questions`（3問×4択）/ `vocabulary` は Part 3 と同構造（共通 Compose 描画コンポーネントを再利用可能）。

---

### 3.5 Part 5：短文穴埋め問題（Unit 1: 5問 / Unit 2: 7問）

**`responseJsonSchema` (バッチ生成用)**:
```json
{
  "type": "object",
  "additionalProperties": false,
  "required": ["questions"],
  "properties": {
    "questions": {
      "type": "array",
      "minItems": 5,
      "maxItems": 7,
      "items": {
        "type": "object",
        "additionalProperties": false,
        "required": ["grammarCategory", "sentenceWithBlankEn", "translationJa", "options", "correctIndex", "explanationJa", "distractorNotesJa"],
        "properties": {
          "grammarCategory": {
            "type": "string",
            "enum": ["PART_OF_SPEECH", "VERB_TENSE_VOICE", "PRONOUN", "PREPOSITION", "CONJUNCTION", "VOCABULARY_MEANING", "COLLOCATION", "RELATIVE_CLAUSE", "COMPARISON"]
          },
          "sentenceWithBlankEn": {
            "type": "string",
            "description": "Single sentence containing exactly one blank token '-------'."
          },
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
          "distractorNotesJa": { "type": "string", "description": "Brief explanation of why each of the other 3 options is wrong." }
        }
      }
    }
  }
}
```

**プロンプト要点**:
- 「空欄 `-------` は文中に**必ず1回だけ**出現させること。`PART_OF_SPEECH`（品詞問題）では同一語幹の派生語4つを並べ、`VOCABULARY_MEANING`（語彙問題）では同じ品詞で意味が異なる4語を並べること。正解以外の3択が文脈的・文法的に絶対に成立しないよう厳密に設計すること。」

---

### 3.6 Part 6：長文穴埋め問題（1パッセージ＋4問セット）

**`responseJsonSchema` (Part 6 1セット＝4問)**:
```json
{
  "type": "object",
  "additionalProperties": false,
  "required": ["documentType", "headerLines", "passageWithMarkersEn", "translationJa", "questions", "vocabulary"],
  "properties": {
    "documentType": { "type": "string", "enum": ["EMAIL", "MEMO", "NOTICE", "ARTICLE", "LETTER", "ADVERTISEMENT"] },
    "headerLines": {
      "type": "array",
      "items": { "type": "string" },
      "description": "Metadata lines such as From/To/Subject or Title/Date."
    },
    "passageWithMarkersEn": {
      "type": "string",
      "description": "Business passage containing exact inline blank markers [1], [2], [3], and [4] in ascending order."
    },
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
```

**プロンプト要点**:
- 「本文 `passageWithMarkersEn` に `[1]`, `[2]`, `[3]`, `[4]` を必ず各1回ずつ含め、**うち1問（通常 `[2]`〜`[4]` のいずれか）を `SENTENCE_INSERTION`（文挿入問題：1文まるごと4択）** にすること。文挿入問題は前後の接続詞・代名詞（`However`, `They`, `This policy` 等）で文脈的に一意に決まるように作成すること。」

---

### 3.7 Part 7：読解問題（Single / Double / Triple パッセージ・可変設問数）

IPテスト Unit 1（計16問）および Unit 2（計9問）にピタリと合わせるため、生成時に `passageCount`（1〜3）と `questionCount`（2〜5）を指定する。

**`responseJsonSchema` (Part 7 1セット)**:
```json
{
  "type": "object",
  "additionalProperties": false,
  "required": ["passageSetType", "documents", "questions", "vocabulary"],
  "properties": {
    "passageSetType": { "type": "string", "enum": ["SINGLE", "DOUBLE", "TRIPLE"] },
    "documents": {
      "type": "array",
      "minItems": 1,
      "maxItems": 3,
      "items": {
        "type": "object",
        "additionalProperties": false,
        "required": ["docLabel", "docType", "titleOrSubject", "metadataPairs", "bodyTextEn", "tableData", "translationJa"],
        "properties": {
          "docLabel": { "type": "string", "description": "e.g. Document 1: E-mail" },
          "docType": { "type": "string", "enum": ["EMAIL", "CHAT_THREAD", "ARTICLE", "NOTICE", "INVOICE_OR_FORM", "WEBPAGE", "SCHEDULE_OR_TABLE"] },
          "titleOrSubject": { "type": "string" },
          "metadataPairs": {
            "type": "array",
            "items": {
              "type": "object",
              "additionalProperties": false,
              "required": ["key", "value"],
              "properties": {
                "key": { "type": "string" },
                "value": { "type": "string" }
              }
            }
          },
          "bodyTextEn": {
            "type": "string",
            "description": "Use [1], [2], [3], [4] markers ONLY if a SENTENCE_INSERTION question is included in this document."
          },
          "tableData": {
            "type": ["object", "null"],
            "additionalProperties": false,
            "required": ["headers", "rows"],
            "properties": {
              "headers": { "type": "array", "items": { "type": "string" } },
              "rows": {
                "type": "array",
                "items": { "type": "array", "items": { "type": "string" } }
              }
            }
          },
          "translationJa": { "type": "string" }
        }
      }
    },
    "questions": {
      "type": "array",
      "minItems": 2,
      "maxItems": 5,
      "items": {
        "type": "object",
        "additionalProperties": false,
        "required": ["questionType", "questionEn", "questionJa", "options", "correctIndex", "evidenceDocIndex", "evidenceQuoteEn", "explanationJa"],
        "properties": {
          "questionType": {
            "type": "string",
            "enum": ["DETAIL", "NOT_TRUE", "INFERENCE", "PURPOSE", "SYNONYM_IN_CONTEXT", "SENTENCE_INSERTION", "CROSS_DOCUMENT"]
          },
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
          "evidenceDocIndex": { "type": "integer", "minimum": 0, "maximum": 2 },
          "evidenceQuoteEn": { "type": "string", "description": "Exact substring from the document proving the answer." },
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
```

**プロンプト要点**:
- 「`DOUBLE` / `TRIPLE` セットでは、必ず **文書間の情報統合（`CROSS_DOCUMENT`）** を最低1問含めること（例：文書1のメールの注文日や顧客条件と、文書2の料金表・割引規定を突き合わせて正解が導かれる構造）。」
- 「正解の選択肢は本文の単語をそのままコピーせず、TOEIC 特有の **言い換え（Paraphrase）** を使うこと。`NOT_TRUE` 問題では選択肢のうち3つが本文内容と一致し、1つだけが矛盾または未記載であること。」

---

## 4. リスニング TTS API 連携設計（`gemini-3.8-flash-tts`）

### 4.1 話者・アクセント割り当てテーブル
TOEIC 4アクセント（US / UK / CA / AU）をランダムかつ偏りなく割り当てる。

| パート | 利用モデル | 呼び出し方式 | アクセント / 話者制御方法 |
|---|---|---|---|
| **固定ナレーション**<br>（Directions / `Number 1.` 等） | `gemini-3.8-flash-lite-tts` | 初回生成して永続キャッシュ（再生成不要） | `US` 標準アナウンサー声（例：`Kore` 等） |
| **Part 1**（4文） | `gemini-3.8-flash-lite-tts` | 1問分を4ターン分割または短いポーズ文字区切りで生成 | `speech_metadata.style` にアクセント（例：`clear British accent, neutral test narrator pace`）を指定 |
| **Part 2**（質問＋A/B/C） | `gemini-3.8-flash-tts` | `multiSpeakerVoiceConfig`（質問者＋応答者の2話者） | 質問者・応答者へ異なるプリセット声＆異なる地域アクセントを割り当て |
| **Part 3**（会話本文） | `gemini-3.8-flash-tts` | `multiSpeakerVoiceConfig`（`SPEAKER_A`, `SPEAKER_B` の2話者） | 男女・役割別の声 + `speech_metadata` で各話者のアクセントと感情トーン指定 |
| **Part 3 / 4 設問読み上げ** | `gemini-3.8-flash-lite-tts` | 単話者ナレーション（設問1〜3をポーズ付きで順次生成） | 本番同様の中立ナレーター声 |
| **Part 4**（モノローグ） | `gemini-3.8-flash-tts` | 単話者 (`voiceConfig`) + セグメント別 `speech_metadata` | 留守電・放送・ツアーなどの場面指示＋地域アクセント指定 |

### 4.2 Part 3 マルチスピーカー REST リクエスト例
```json
// POST https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-tts:generateContent
// Header: x-goog-api-key: <USER_GEMINI_API_KEY>
{
  "contents": [
    {
      "role": "user",
      "parts": [
        {
          "text": "Good morning, I'm calling about the conference room reservation for Friday.",
          "speech_metadata": {
            "speaker": "SPEAKER_A",
            "style": "clear professional American English accent, polite phone inquiry"
          }
        },
        {
          "text": "Certainly. Could you give me the name on the booking? <short pause> Let me pull up our system.",
          "speech_metadata": {
            "speaker": "SPEAKER_B",
            "style": "clear British English accent, helpful receptionist tone"
          }
        }
      ]
    }
  ],
  "generationConfig": {
    "responseModalities": ["AUDIO"],
    "speechConfig": {
      "multiSpeakerVoiceConfig": {
        "speakerVoiceConfigs": [
          {
            "speaker": "SPEAKER_A",
            "voiceConfig": { "prebuiltVoiceConfig": { "voiceName": "Puck" } }
          },
          {
            "speaker": "SPEAKER_B",
            "voiceConfig": { "prebuiltVoiceConfig": { "voiceName": "Kore" } }
          }
        ]
      }
    }
  }
}
```
> [!TIP]
> **プリセット音声の動的取得**: アプリ初回接続時または設定画面で `GET /v1beta/voices` を取得・キャッシュしておけば、`voiceName` の性別・言語コード（`en-US`, `en-GB` 等）に合わせた自動割り当てが可能です。

### 4.3 再生タイムライン（本番モードの標準ポーズ間隔）
* **Part 1**: 写真表示（5秒先読み）→ 案内「Look at the picture...」→ `(A)` → 1.5秒 → `(B)` → 1.5秒 → `(C)` → 1.5秒 → `(D)` → **5秒回答待ち**
* **Part 2**: 質問文 → 1.5秒 → `(A)` → 1秒 → `(B)` → 1秒 → `(C)` → **5秒回答待ち**
* **Part 3 / 4**: **先読み時間（10秒：設問3つ＋選択肢表示）** → 会話/説明文再生 → 設問1読み上げ → 8秒待ち → 設問2読み上げ → 8秒待ち → 設問3読み上げ → 8秒待ち

---

## 5. アプリ側バリデーション＆2段階品質ゲート

JSON Schema 通過後でも起こり得る意味破綻を防ぐため、以下の検証を Kotlin 側で自動実行する。

### 5.1 決定論的チェック（即時・コストゼロ）
| Part | 検証ルール（失敗時は該当Part/セットのみ自動再生成） |
|---|---|
| **全Part共通** | `correctIndex` が有効範囲（Part 2 は `0..2`、他は `0..3`）／選択肢テキストに `(A)` 等の重複ラベル混入なし／空文字なし |
| **Part 5** | `sentenceWithBlankEn` 内の `-------` の出現回数が **厳密に1回**／4選択肢すべてが異なる文字列 |
| **Part 6** | `passageWithMarkersEn` 内に `[1]`, `[2]`, `[3]`, `[4]` が各1回存在／`questions` の `markerNumber` が `1,2,3,4` と一致 |
| **Part 7** | `documents.size` が指定セット種別（`SINGLE=1`, `DOUBLE=2`, `TRIPLE=3`）と一致／`questions.size` が指定数と一致／`evidenceDocIndex < documents.size`／`SENTENCE_INSERTION` がある場合のみ該当文書に `[1]〜[4]` が存在 |
| **Part 3 / 4** | `hasGraphic == true` のとき `graphic != null` かつ `rows` の列数が `headers.size` と整合／`turns` 内に未定義の `speakerId` が存在しない |

### 5.2 LLM 2段階品質チェック（Solver 検証）
設定で「高精度検証（追加トークン消費）」が有効な場合、または Unit 1 の重要問題に対し、生成された問題 JSON から **`correctIndex` と `explanationJa` を抜いた問題データ** を `gemini-4-hydrogen`（`thinkingLevel: "high"`）に渡して解かせる。
- **判定**: Solver の回答が `correctIndex` と不一致、または「複数解・根拠不足」と判定された場合、そのセットを破棄して1回再生成する。
