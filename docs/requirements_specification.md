# 要件定義書：LinguaMock IP（AI生成型 TOEIC® 形式 IP 模擬テスト Android アプリ）

- **文書ステータス**: Approved v1.1（設計・UIデザイン確定版）
- **アプリ名（仮）**: **LinguaMock IP**
- **プロジェクト配置先**: `apps/linguamock-jp/`（パッケージ案：`com.linguamock.jp`）
- **最終更新**: 2026-11-28
- **対象プラットフォーム**: Android（Kotlin / Jetpack Compose / Material 3）
- **準拠開発ガイド**: [ANDROID_DEVELOPMENT_GUIDE.md](file:///c:/Users/sghar/Documents/apps/docs/ANDROID_DEVELOPMENT_GUIDE.md)

---

## 1. プロダクト概要とフェーズ戦略

### 1.1 コンセプト
毎回 AI によって新規生成される問題と高品質な AI 音声を用いて、**TOEIC L&R IPテスト（オンライン／CAT形式・約60分・90問）** と同等の体験で実戦演習・復習ができる Android アプリを開発する。

### 1.2 段階的リリース方針（BYOK → 一般公開バックエンド）
将来的な Google Play 一般公開を見据えつつ、開発初期から試験ロジックと AI 接続を切り離して設計する。

| フェーズ | 想定利用形態 | AI 接続・認証方式 | 課金・コスト制御 |
|---|---|---|---|
| **Phase 1（MVP）** | 開発・先行検証（BYOK） | アプリ内の設定画面からユーザーが自身の **Gemini API キー** を入力し、暗号化保存して Gemini REST API へ直接接続する | 利用者自身の API クォータ（Free Tier / Paid Tier 双方に配慮したフォールバックを備える） |
| **Phase 2（一般公開）** | Google Play ストア公開 | **自社バックエンド（Proxy API）** 経由。Firebase Auth + App Check により不正利用を防止し、アプリ内には API キーを保持しない | サーバー側での問題・音声プール再利用キャッシュ、回数制限／サブスクリプション／広告 |

---

## 2. テスト仕様（TOEIC L&R IP オンライン／CAT 準拠）

### 2.1 全体構成（約60分・全90問）
公開テスト（200問・約2時間）ではなく、オンライン IP テストの **2セクション × 各2 Unit（計4 Unit）** 構成を採用する。

```mermaid
flowchart LR
    L1["1. Listening Unit 1<br/>25問（共通）"] --> L2["2. Listening Unit 2<br/>20問（適応型）"]
    L2 --> R1["3. Reading Unit 1<br/>25問（共通・約23分）"]
    R1 --> R2["4. Reading Unit 2<br/>20問（適応型・約14分）"]
    R2 --> RES["結果・推定スコア<br/>復習画面"]
```

| セクション | Unit | 制限時間 | 問題数 | パート別問題数内訳 | 性質 |
|---|---|---|---|---|---|
| **Listening** | **Unit 1** | 音声連動<br>（L計 約25分） | **25問** | Part 1: 3問 / Part 2: 4問 / Part 3: 9問（3セット） / Part 4: 9問（3セット） | 全受験者共通（中立基準） |
| **Listening** | **Unit 2** | 音声連動 | **20問** | Part 1: 0問 / Part 2: 5問 / Part 3: 9問（3セット） / Part 4: 6問（2セット） | Unit 1 の結果に応じた適応型 |
| **Reading** | **Unit 1** | **23分** | **25問** | Part 5: 5問 / Part 6: 4問（1セット） / Part 7: 16問（複数パッセージ組合せ） | 全受験者共通（中立基準） |
| **Reading** | **Unit 2** | **14分** | **20問** | Part 5: 7問 / Part 6: 4問（1セット） / Part 7: 9問（複数パッセージ組合せ） | Unit 1 の結果に応じた適応型 |

> [!NOTE]
> **Part 7 のセット分割テンプレート例（合計問題の厳密保証）**
> - **Unit 1（16問）**: 例）シングル(2問) + シングル(3問) + シングル(4問) + ダブル(5問) + シングル(2問) 等、合計16問となる複数パターンからランダム選択。
> - **Unit 2（9問）**: 例）シングル(4問) + ダブル/トリプル(5問) 等、合計9問となるパターンから選択。

### 2.2 IPテスト特有の進行ルール
1. **時間繰り越し不可**: Reading Unit 1 が制限時間前に終了しても、余剰時間を Unit 2 へ加算しない。
2. **Unit 間の戻り不可**: 一度 Unit 2 へ遷移した後は Unit 1 の問題閲覧・解答変更を不可とする。
3. **同一 Unit 内の操作**:
   - **Listening**: 音声トラックに同期して自動進行。本番モードでは巻き戻し・一時停止・シークを禁止（中断レジューム除く）。Part 3・4 は会話開始前に「先読み時間」を設ける。
   - **Reading**: 同一 Unit 内であれば自由な前後移動、見直しフラグ付与、選択肢の消し込み（除外マーク）が可能。
4. **Part 2 の選択肢数**: TOEIC 本番に合わせ **3択（A / B / C）** とし、受験中は選択肢テキストを表示しない。

### 2.3 CAT（適応型分岐）と推定スコア仕様
本試験の IRT（項目応答理論）パラメータは非公開のため、本アプリ独自の再現仕様を定義する。

* **Unit 1 の評価と分岐**:
  * Unit 1（25問）は目標難易度ミックス（易 7問 / 標準 11問 / 難 7問 相当）で生成する。
  * Unit 1 終了時の正答率・重み付きスコアから、Unit 2 の難易度ティア（`TIER_1_FOUNDATION` 〜 `TIER_5_ADVANCED` の5段階）をセクションごと（Listening / Reading 独立）に決定する。
* **スコア算出表示**:
  * 各問題の難易度係数 × 正誤に基づき、**推定スコア（L: 5〜495点 / R: 5〜495点 / 合計: 10〜990点）** と推定バンド幅（例：`730 ± 35`）を算出する。
  * 公式 TOEIC スコアではない旨を結果画面に明記する。

### 2.4 学習・受験モード
1. **IP模試（本番準拠モード）**: 約60分・90問を通しで受験。時間制限・音声1回再生・先読みタイマー適用。
2. **Part別・ミニ演習モード**: 特定の Part（Part 1〜7）のみ、または短時間セット（例：10〜15問）を生成して演習。
3. **復習モード**: 受験完了後の問題について、解答・和訳・詳細解説・Part 7根拠箇所・音声リピート・再生速度変更（0.75x〜1.5x）・スクリプト同期表示を利用可能。

---

## 3. Google AI モデル構成と拡張性設計

### 3.1 最新モデルマッピング（2026年11月時点）
`ai.google.dev` の現行モデルを採用し、用途ごとにモデル設定を分離・オーバーライド可能にする。

| 責務 | 初期デフォルトモデルID | 代替・上位モデルID | 用途・設定方針 |
|---|---|---|---|
| **問題生成・JSON構造化・解説・検証** | `gemini-4-hydrogen` | `gemini-3.8-flash`（節約）<br>`gemini-4-argon`（高難度検証） | `generateContent` + `responseJsonSchema` + `thinkingConfig` を使用。Free Tier 対応。 |
| **会話音声生成（Part 3 / 複合アクセント）** | `gemini-3.8-flash-tts` | — | `multiSpeakerVoiceConfig`（2話者対話）および `speech_metadata` による米/英/加/豪アクセント表現。Free Tier 対応。 |
| **単話者音声生成（Part 1 / 2 / 4 / 設問）** | `gemini-3.8-flash-lite-tts` | `gemini-3.8-flash-tts` | 短文・モノローグの高速・低コスト生成。Free Tier 対応。 |
| **Part 1 写真生成（有料キー時）** | `gemini-nano-banana-2.1` | `gemini-3.1-flash-image`<br>`gemini-3-pro-image` | `generateContent`（`responseModalities: ["TEXT", "IMAGE"]`）。※**Free Tier 非対応**。 |

### 3.2 Part 1 画像のハイブリッド要件（Free Tier 救済）
画像生成モデルは Gemini API の Free Tier では利用できないため、Part 1（Listening Unit 1 の 3問）は以下の2モードを設定／自動フォールバックで切り替える。

1. **AI画像生成モード（Paid Tier キー向け）**:
   - `gemini-nano-banana-2.1` でリアルなビジネス・日常写真を生成 → **生成した画像そのものを `gemini-4-hydrogen` に入力し**、画像内容と完全に整合する正解1択・誤答3択を作らせる（画像と選択肢の矛盾を防止）。
2. **同梱／フリー写真フォールバックモード（Free Tier キー／節約モード向け）**:
   - アプリ同梱（または将来バックエンド配信）のライセンスフリー写真プール（カテゴリ別30〜50枚以上、重複出題回避管理付き）から写真を選び、`gemini-4-hydrogen` のマルチモーダル入力で毎回異なる角度の4択問題を新規生成する。

### 3.3 Part 3・4 図表（Graphic問題）の描画方式
画像生成 API のコスト・文字崩れ・Free Tier 制限を回避するため、Part 3・4 の図表は **JSON 内の構造化図表データとして生成し、Jetpack Compose でネイティブ描画** する。
- 対応図表種別：`TABLE`（スケジュール・料金表・在庫表）、`COUPON_OR_NOTICE`（クーポン・案内カード）、`BAR_CHART` / `PIE_SUMMARY`（簡易グラフ）、`FLOOR_MAP_GRID`（簡易案内図）。

### 3.4 アーキテクチャ境界（将来バックエンド＆他社AI対応）

```mermaid
flowchart TB
    UI["Compose UI / ViewModel<br/>(Navigation 3 / UiState)"] --> DOMAIN["Domain Layer<br/>ExamSessionManager / CatDifficultyEngine / Validator"]
    DOMAIN --> GW["ExamGenerationGateway (Interface)"]

    subgraph Phase1["Phase 1: ローカルBYOK実装"]
        GW -.-> DG["DirectGoogleAiGateway"]
        DG --> LLM_I["StructuredLlmClient<br/>(GoogleGeminiLlmClient)"]
        DG --> TTS_I["ListeningTtsClient<br/>(GoogleGeminiTtsClient)"]
        DG --> IMG_I["Part1PhotoClient<br/>(GeminiImage + BundledFallback)"]
    end

    subgraph Phase2["Phase 2: 公開用拡張（差し替え）"]
        GW -.-> BG["BackendProxyGateway<br/>(Firebase Auth + App Check + Cloud Run)"]
        LLM_I -.-> EXT_L["将来: OpenAI / Claude Adapter"]
        TTS_I -.-> EXT_T["将来: ElevenLabs / Cloud TTS Adapter"]
    end
```

* **AI クライアント抽象化**: LLM・TTS・画像生成の3つを独立したインターフェースで定義し、将来 TTS だけ別社 API に変更、あるいは特定パートだけ別モデルを使うといった差し替えを DI（依存性注入）のみで完結させる。
* **プロバイダ設定の動的性**: 設定画面に「接続テスト（`models.list` 疎通＋課金利用可否チェック）」および「詳細モデル設定（モデルIDオーバーライド・思考レベル調整）」を備える。

---

## 4. 生成パイプライン・品質保証・非機能要件

### 4.1 段階的生成（パイプライン）と待ち時間最小化
全90問＋音声を一括生成してユーザーを待たせるのではなく、Unit 構造に沿って非同期生成する。

| タイミング | 裏側で行う処理 | UX・待機時間目標 |
|---|---|---|
| **模試開始ボタン押下時** | **Listening Unit 1（25問）** のテキスト生成（Part別並列）→ Part 1 画像3枚準備 → **冒頭数問（Part 1〜2）の音声生成が完了した時点で即テスト開始** | **10〜20秒以内**に第1問へ遷移（残りの L-Unit 1 音声は再生中にプリフェッチ） |
| **Listening Unit 1 受験中** | バックグラウンドで **Reading Unit 1（25問）** のテキスト JSON を先行生成し Room DB へ保存 | 受験中の体感待ち時間 **ゼロ** |
| **Listening Unit 1 終了直後** | 即時採点・CAT ティア判定 → ブリッジ画面（「Listening Unit 1 分析中・Unit 2 を最適化しています…」）の間に **Listening Unit 2（20問）** テキスト＋冒頭音声を生成 | ブリッジ演出 **10〜20秒程度** で Unit 2 へ滑らかに移行 |
| **Reading Unit 1 終了直後** | 即時採点・CAT ティア判定 → **Reading Unit 2（20問）** テキストを生成（音声不要のため高速） | **3〜8秒程度** で Unit 2 開始 |

### 4.2 AI 品質保証（ハルシネーション・重複対策）
1. **Part 単位の分割スキーマ生成**: 全パート共通の巨大ポリモーフィック JSON（複雑 `anyOf`）は Gemini のスキーマ状態数上限（`400 INVALID_ARGUMENT`）を避けるため使わず、**Part 1〜7 ごとに独立・フラットな `responseJsonSchema`** を適用する。
2. **決定論的バリデーション**: JSON パース直後にアプリ側で以下を検証し、違反時は自動リトライ（最大2回）する。
   - 選択肢数（Part 2 は 3、他は 4）、`correctIndex` の範囲整合性。
   - Part 6・7 文挿入問題のマーカー（`[1]`〜`[4]`）と設問の整合性。
   - TTS 用スクリプト内の不適切記号・異常文字数チェック。
3. **2段階クロスチェック（Solver 検証オプション）**: **初期設定は OFF**（生成速度と Free Tier 消費を優先）とし、設定画面のトグルで ON に切り替え可能とする。有効時は、解答を隠した状態で別リクエスト（Solver）に解かせて「正解が1つに定まるか」を検証する。
4. **トピック・文法分散マトリクス**: 直近 N 回の受験履歴（業種・場面・文法カテゴリ・設問タイプ）をローカル DB に記録し、次回生成プロンプトの `avoidTopics` / `targetFocus` として渡すことで話題の重複を防ぐ。
5. **ユーザー報告＆局所再生成**: 復習画面から「問題の不備を報告・この問題セットを再生成」できる導線を設ける（Phase 2 ではサーバー側での問題品質スコアへ反映）。

### 4.3 音声生成・再生・ストレージ管理
* **音声フォーマット**: Gemini TTS の Unary 出力（`audio/wav`, 24kHz / 16-bit / Mono）を端末内アプリ専用キャッシュ領域へ保存。必要に応じて AAC/M4A へローカル圧縮（Android `MediaCodec`）または WAV 保持を選択可能とする。
* **ナレーションと本文の分離**:
  * 固定案内音声（「Directions: For each question...」や「Question 1.」等）はローカルでプリキャッシュ／再利用し、毎回 API を叩かないことでコストとレイテンシを削減する。
  * Part 3 会話（2話者）は `multiSpeakerVoiceConfig` を用いて1回の TTS 呼び出しで対話音声を生成し、4アクセント（US / UK / CA / AU）をバランスよく配分する。
* **再生エンジン（Media3 / ExoPlayer）**:
  * ポーズ（無音 WAV クリップ、例：設問間 5秒 / 選択肢間 1秒）と音声ファイルをプレイリスト結合して途切れなく再生。
  * Audio Focus 管理（電話着信・他アプリ再生時の一時停止）、試験中の `FLAG_KEEP_SCREEN_ON` 制御。
* **キャッシュ上限管理**: 音声キャッシュの上限（例：デフォルト 500MB、古い模試の音声から自動削除、テキスト・成績履歴は永続保持）を設定画面で管理可能にする。

### 4.4 状態永続化・中断レジューム・オフライン
* 受験状態（問題データ、ユーザーの解答選択、消し込み・フラグ状態、残り時間、再生中トラック位置）は操作ごとに **Room DB** へ永続化する。
* 通話・アプリキル・バックグラウンド移行が発生しても、直前の状態から再開（レジューム）できること。
* ダウンロード／生成完了済みの模試および復習データはオフライン環境でも閲覧・復習可能とする。

---

## 5. 画面構成（Screen Map）

Navigation 3 の型安全ルート（`NavKey`）をベースに以下の画面群を構成する。

| 画面名 | 主な役割・機能 |
|---|---|
| **ホーム画面 (`Home`)** | IP模試スタート（目標スコア・アクセント配分設定）、Part別演習選択、中断中テストの再開バナー、直近推定スコア表示 |
| **API・モデル設定画面 (`Settings`)** | Gemini API キー入力（マスク表示・Keystore暗号化保存）、疎通＆課金Tier確認、モデルID選択/上書き、Part 1 画像モード設定、キャッシュ容量確認/削除、将来のバックエンド切替フラグ（開発用） |
| **生成・CAT分析画面 (`TestPreparation` / `UnitBridge`)** | Unit 1 生成進捗表示、Unit 1 終了後の正答傾向フィードバック＋Unit 2 最適化待ち表示 |
| **リスニング受験画面 (`ListeningExam`)** | Unit/進捗・現在Part表示、Part 1 写真表示、Part 3/4 先読み設問・選択肢・Compose図表表示、音声波形/再生インジケータ、本番モード制御 |
| **リーディング受験画面 (`ReadingExam`)** | Unit残り時間カウントダウン、Part 5/6/7 パッセージと設問の分割UI（スマホ縦＝上下ドラッグ可変/タブ切替、大画面＝2ペイン）、選択肢消し込み、見直しフラグ、問題番号一覧シート |
| **試験結果画面 (`ExamResult`)** | 推定合計スコア（10〜990）・L/R内訳、Unit 1→2 難易度推移、Part別正答率グラフ、弱点分析、復習画面への導線 |
| **復習・解説画面 (`ReviewDetail`)** | 全問一覧フィルタ（誤答のみ／フラグのみ／Part別）、音声リピート＆速度変更、日英スクリプト同期、正解根拠と他選択肢の誤答理由、重要語彙カード、問題再生成ボタン |
| **受験履歴・学習統計画面 (`History`)** | 過去の模試スコア推移グラフ、Part別正答率トレンド、保存した単語・苦手問題一覧 |

---

## 6. 技術スタック・セキュリティ・法務要件

### 6.1 推奨技術スタック（モノレポ標準準拠）
[ANDROID_DEVELOPMENT_GUIDE.md](file:///c:/Users/sghar/Documents/apps/docs/ANDROID_DEVELOPMENT_GUIDE.md) の標準構成をベースに、本アプリ固有のライブラリを追加する。

* **基盤**: Kotlin `2.3.20` / AGP `9.0.1` / Gradle `9.1.0` / `compileSdk = 36` / `minSdk = 26`
* **UI / ナビゲーション**: Jetpack Compose BOM `2026.03.01` (Material 3) / Navigation 3 (`1.0.1`)
* **通信 / JSON**: `Ktor Client` (OkHttpエンジン) + `kotlinx-serialization-json`
* **永続化 / 暗号化**: `Room`（問題・履歴・統計） / `DataStore` + Android Keystore（または `EncryptedSharedPreferences` / Tink）による API キー暗号化
* **音声再生**: `androidx.media3:media3-exoplayer`
* **画像表示**: `Coil 3`（ローカル生成画像・同梱画像表示）
* **品質ゲート**: `ktlint` / `detekt` / `Android Lint` / `JUnit 4` + `kotlinx-coroutines-test` + `Robolectric`

### 6.2 セキュリティ要件（Phase 1 & Phase 2）
* API キーは平文の `SharedPreferences` やソースコード・ログに出力しない。Android Keystore で暗号化して保存し、ネットワークログ出力（Logging Interceptor）では `x-goog-api-key` ヘッダを必ずマスクする。
* Gemini API へのキー送信は URL クエリ（`?key=...`）ではなく HTTP ヘッダ（`x-goog-api-key`）を使用する。
* Phase 2 移行時はアプリバイナリから直接 API 呼び出しコードまたは直入力キー権限を切り離し、バックエンド＋App Check 検証を必須とする。

### 6.3 法務・規約・商標配慮
* **商標表記**: 「TOEIC」は ETS の登録商標であるため、アプリ内・ストア説明・アプリアイコンにおいて公式テストや ETS 提携と誤認されない名称・表現（「TOEIC® L&R IP形式のAI対策模試」「非公式アプリ」の明記）を採用する。
* **AI 生成物免責**: 問題・解説・推定スコアは AI により自動生成された学習支援コンテンツであり、実際の TOEIC スコアや公式出題を保証しない旨を明記する。
* **API 規約遵守**: Phase 2 で生成音声・問題を他ユーザーへ再配布する場合は、その時点で利用する AI/TTS モデルの商用・キャッシュ・再配布規約に適合するバックエンド運用設計とする。

---

## 7. UI デザイン成果物（OpenPencil）
* **デザインファイル**: [linguamock_ip.op](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/linguamock_ip.op)
* **生成スクリプト**: [build_mockups.py](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/build_mockups.py) / [mockup_core.py](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/mockup_core.py)
* **レンダリング済スクリーン**: 12画面 (`412x915` Android Edge-to-Edge) — [renders/](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders)
* **UI ショーケース**: [ui_design_showcase.md](file:///c:/Users/sghar/Documents/apps/linguamock-jp/docs/ui_design_showcase.md)
