# LinguaMock IP

AI が生成する問題と AI 音声で、**TOEIC® L&R IP テスト（オンライン・CAT 形式）** の受験体験を再現する Android アプリです。
問題文・解説・リスニング音声をその場で生成するため、同じ模試が二度と出題されません。

> 本アプリは ETS / IIBC とは関係のない個人開発アプリです。表示されるスコアは本試験のスコアではなく、独自ロジックによる推定値です。

## 主な機能

- **IP 形式 模擬テスト**
  - Listening Unit 1（25問）→ Unit 2（20問）→ Reading Unit 1（25問）→ Unit 2（20問）
  - Unit 1 の正答状況から Unit 2 の難易度を決める CAT（適応型）進行
  - Reading の制限時間、Unit 間の戻り不可など IP テスト特有のルールを再現
- **Part 別演習** — Part 1〜7 を単体で集中演習
- **新規生成 / 既存問題からランダム出題**
  - ボタンから出題方法を選択するシートを表示
  - 保存済みの問題を重複排除してランダムに再出題（API 消費なしで即開始）
- **バックグラウンド生成** — アプリを切り替えても Foreground Service で問題・音声の生成を継続
- **復習** — 和訳・解説・根拠箇所、音声のリピート再生・速度変更（0.75x〜1.5x）
- **学習履歴** — 推定スコア推移、Part 別正答率、弱点パートのドリル
- **モデル選択** — Google Gemini 直接接続 / OpenRouter を切り替え可能（BYOK）

## スクリーンショット

| Home | 問題生成 | Listening Part 1 |
|---|---|---|
| ![Home](design/renders/01-Home_Dashboard.png) | ![Generation](design/renders/03-Generation_Loading.png) | ![Part1](design/renders/04-Listening_Part1_Photo.png) |

| CAT ブリッジ | Reading | 結果 |
|---|---|---|
| ![Bridge](design/renders/06-Cat_Bridge_Analysis.png) | ![Reading](design/renders/08-Reading_Part7_Passage.png) | ![Result](design/renders/10-Exam_Result_Summary.png) |

## 動作環境

- Android 8.0（API 26）以上 / targetSdk 36
- ビルド: JDK 21、Android SDK Platform 36
- API キー: Google AI Studio の Gemini API キー、または OpenRouter の API キー（アプリ内の設定画面で入力）

API キーは Android Keystore で暗号化して端末内に保存され、リポジトリには含まれません。

## ビルド

`local.properties` に SDK パスを設定してからビルドします。

```properties
sdk.dir=C\:\\path\\to\\Android\\Sdk
```

```powershell
# 静的解析・テスト・APK ビルド
.\gradlew.bat ktlintCheck detekt lintDevDebug testDevDebugUnitTest assembleDevDebug

# 出力: app/build/outputs/apk/dev/debug/app-dev-debug.apk
```

| フレーバー | applicationId | 用途 |
|---|---|---|
| `dev` | `com.linguamock.jp.dev` | 開発・動作確認 |
| `prod` | `com.linguamock.jp` | 本番 |

リリース署名は `keystore.properties`（gitignore 対象）で設定します。詳細は `keystore.properties.example` を参照してください。

## 技術スタック

- Kotlin 2.3 / Jetpack Compose（Material 3）/ Navigation 3
- AGP 9.0.1 / Gradle 9.1.0
- Room（セッション・回答の永続化）
- Media3 ExoPlayer（リスニング音声再生）
- OkHttp + kotlinx.serialization（Gemini / OpenRouter REST）
- Robolectric + Compose UI Test / JUnit4
- ktlint / detekt / Android Lint

## ディレクトリ構成

```text
app/src/main/kotlin/com/linguamock/jp/
├── data/        # Room, API クライアント, 設定・キーストア
├── domain/      # モデル, 問題生成エンジン, ゲートウェイ
├── service/     # バックグラウンド生成マネージャ / Foreground Service
├── notifications/
└── ui/          # home, exam, history, settings, components
```

`docs/` に要件定義・JSON スキーマ・UI デザイン資料を置いています。

## 既知の制約

- 問題・音声・画像の生成は利用する AI モデルと API プランに依存します（無料枠のレート制限・利用不可モデルあり）。
- OS によるプロセス強制終了時は生成を自動再開しません。生成済みの内容は保存され、再度開くと続きから再開できます。
- 推定スコアは本試験の採点方式（IRT）とは異なる独自計算です。

## ライセンス

ライセンスは現時点で未設定です（All rights reserved）。無断での再配布はご遠慮ください。

TOEIC is a registered trademark of ETS. This application is not endorsed or approved by ETS.
