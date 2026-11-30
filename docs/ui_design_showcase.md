# LinguaMock IP — UI デザインレビュー（全12画面）

OpenPencil にて `412x915`（Android Edge-to-Edge）の画面仕様を作成・レンダリング・視覚検証しました。

- **デザインソース**: [linguamock_ip.op](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/linguamock_ip.op)
- **生成スクリプト**: [build_mockups.py](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/build_mockups.py) / [mockup_core.py](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/mockup_core.py)
- **関連仕様書**: [requirements_specification.md](file:///c:/Users/sghar/Documents/apps/linguamock-jp/docs/requirements_specification.md) / [json_schema_and_prompts.md](file:///c:/Users/sghar/Documents/apps/linguamock-jp/docs/json_schema_and_prompts.md)
- **検証結果**:
  - 全12画面 `412x915` 統一、最小フォントサイズ `>= 12sp`、タッチターゲット `>= 48px`
  - OpenPencil `get_design_quality` にてアイコン・レイアウト・構造・ナビゲーションエラー `0` 件、通常コンテナの文字コントラスト比 WCAG AA（`>= 4.5:1`）クリア
  - 90問 IP テスト数値整合性（`L 45 + R 45 = 90`, `395 + 370 = 765`, パート合計 `69/90`）検証済

---

## 画面一覧（全12画面）

| # | 画面名 | 主な役割 | レンダー画像 |
|---|---|---|---|
| 01 | `01_Home_Dashboard` | IP模試開始・中断再開・最新推定スコア・パート別ミニ演習 | [01-Home_Dashboard.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/01-Home_Dashboard.png) |
| 02 | `02_Settings_ApiAndModels` | BYOK暗号化キー・疎通テスト・モデル選択・Free Tierフォールバック・キャッシュ管理 | [02-Settings_ApiAndModels.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/02-Settings_ApiAndModels.png) |
| 03 | `03_Generation_Loading` | 段階的生成パイプライン待機画面（冒頭音声完了で即開始） | [03-Generation_Loading.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/03-Generation_Loading.png) |
| 04 | `04_Listening_Part1_Photo` | Part 1 写真描写画面（4:3写真＋A〜D音声進捗＋テキスト非表示マークUI） | [04-Listening_Part1_Photo.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/04-Listening_Part1_Photo.png) |
| 05 | `05_Listening_Part3_Graphic` | Part 3 会話（Compose ネイティブ表描画＋設問カード） | [05-Listening_Part3_Graphic.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/05-Listening_Part3_Graphic.png) |
| 06 | `06_Cat_Bridge_Analysis` | CAT ブリッジ画面（Unit 1 集計→Tier 4 判定＆Unit 2 生成中） | [06-Cat_Bridge_Analysis.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/06-Cat_Bridge_Analysis.png) |
| 07 | `07_Reading_Part5_Grammar` | Part 5 短文穴埋め（残りタイマー・見直しフラグ・選択肢消し込み） | [07-Reading_Part5_Grammar.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/07-Reading_Part5_Grammar.png) |
| 08 | `08_Reading_Part7_Passage` | Part 7 読解問題（文書タブ切替・分割スプリッター・消し込み対応選択肢） | [08-Reading_Part7_Passage.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/08-Reading_Part7_Passage.png) |
| 09 | `09_Reading_QuestionGrid` | Reading Unit 問題一覧シート（未解答/フラグ状況＆Unit提出確認） | [09-Reading_QuestionGrid.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/09-Reading_QuestionGrid.png) |
| 10 | `10_Exam_Result_Summary` | 模試結果サマリー（推定スコア765・L/R内訳・CAT推移・Part 1〜7正答率バー） | [10-Exam_Result_Summary.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/10-Exam_Result_Summary.png) |
| 11 | `11_Review_Detail_Listening` | 復習・解説画面（誤答フィルタ・再生速度調整・スクリプト根拠ハイライト・語彙・再生成報告） | [11-Review_Detail_Listening.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/11-Review_Detail_Listening.png) |
| 12 | `12_History_Analytics` | 学習履歴・スコア分析（スコア推移チャート・弱点Part集中ドリル導線・過去履歴） | [12-History_Analytics.png](file:///c:/Users/sghar/Documents/apps/linguamock-jp/design/renders/12-History_Analytics.png) |

---

## デザインシステム（Compose `Theme.kt` 実装用トークン）

| トークン | Hex | 用途 |
|---|---|---|
| `Background` | `#F8FAFC` | 画面ベース背景（長文読解の疲労を抑えるペーパーホワイト） |
| `Surface` | `#FFFFFF` | カード・設問コンテナ |
| `SurfaceVariant` | `#F1F5F9` | 補助入力枠・テーブルヘッダ・非選択バッジ |
| `Primary` / `PrimaryDark` | `#1D4ED8` / `#1E3A8A` | 主要 CTA・選択状態・スコアヘッダグラデーション |
| `Teal` / `TealBg` | `#047857` / `#ECFDF5` | 正解・完了・接続OK・Listening 識別 |
| `Amber` / `AmberBg` | `#B45309` / `#FFFBEB` | 見直しフラグ・タイマー注意・中断再開 |
| `Rose` / `RoseBg` | `#BE123C` / `#FFF1F2` | 誤答・削除・残り時間警告 |
| `TextPrimary` / `TextSecondary` / `TextMuted` | `#0F172A` / `#334155` / `#475569` | 本文・解説・補助ラベル |
| フォント役割 | `Noto Sans JP` / `Inter` / `DM Mono` | 日本語UI / 英語本文・設問 / スコア・タイマー等幅数字 |
