"""Build and audit all 12 LinguaMock IP Android UI screens into linguamock_ip.op."""

import json
import os
import re
from typing import Any

from mockup_core import (
    AMBER, AMBER_BG, AMBER_BORDER, BG, BORDER, BORDER_BRIGHT, FONT_EN, FONT_JP, FONT_NUM, H, MOCK,
    ON_PRIMARY, ON_TEAL, PRIMARY, PRIMARY_BG, PRIMARY_BORDER, PRIMARY_DARK, PRIMARY_DEEP, ROSE, ROSE_BG,
    ROSE_BORDER, SURFACE, SURFACE_ALT, SURFACE_DEEP, TEAL, TEAL_BG, TEAL_BORDER, TEXT_MUTED, TEXT_PRI,
    TEXT_SEC, VIOLET, VIOLET_BG, VIOLET_BORDER, W, X_STEP, Y_STEP, accuracy_bar_row, android_gesture_bar,
    android_status_bar, btn, card, choice_row, compose_table_card, en, frame, icon, icon_btn, lin_grad,
    load_photo_b64, num, pill, rect, score_trend_chart, screen_root, solid, sticky_footer, stroke,
    top_app_bar, txt, OUT_OP,
)


def build_01_home() -> dict[str, Any]:
    topbar = top_app_bar(
        "LinguaMock IP",
        subtitle="AI生成 TOEIC® IP形式 模試",
        back_btn=False,
        right_actions=[
            icon_btn("HomeHistBtn", "bar-chart-2", solid(SURFACE), BORDER, TEXT_PRI, size=48),
            icon_btn("HomeSetBtn", "settings", solid(SURFACE), BORDER, TEXT_PRI, size=48),
        ],
    )

    resume_banner = frame(
        name="ResumeSessionBtn",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        gap=10,
        padding=[10, 12],
        align="center",
        justify="space_between",
        radius=14,
        fill=solid(AMBER_BG),
        border=stroke(AMBER_BORDER, 1.3),
        children=[
            frame(
                name="ResLeft",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=2,
                children=[
                    txt("ResTitle", "中断中の模試を再開できます", size=13, color=TEXT_PRI, weight=700),
                    txt("ResMeta", "Reading Unit 1 · Q14/25（残り 11:20）", size=12, color=TEXT_SEC, weight=500),
                ],
            ),
            pill("ResActionPill", "再開", AMBER, ON_PRIMARY, glyph="play", pad=[6, 12]),
        ],
    )

    hero_card = frame(
        name="IpMockHeroCard",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=12,
        padding=16,
        radius=18,
        fill=lin_grad(135, [(0.0, PRIMARY_DARK), (1.0, PRIMARY_DEEP)]),
        children=[
            frame(
                name="HeroBadges",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=8,
                align="center",
                children=[
                    pill("HeroCatPill", "CAT 適応型", "#1E40AF", "#DBEAFE", glyph="sparkles", border_color="#60A5FA"),
                    pill("HeroTimePill", "約60分 · 90問", "#064E3B", "#A7F3D0", glyph="clock", border_color="#34D399"),
                ],
            ),
            txt("HeroTitle", "オンライン IP 形式 模擬テスト", size=20, color=ON_PRIMARY, weight=800, width="fill_container", growth="fixed-width"),
            txt(
                "HeroDesc",
                "Listening 45問（米/英/加/豪 AI音声）と Reading 45問を毎回新規生成。Unit 1 の結果で Unit 2 の難易度が最適化されます。",
                size=12,
                color="#E2E8F0",
                weight=500,
                width="fill_container",
                growth="fixed-width",
            ),
            btn("StartMockBtn", "AI模試を生成して開始", solid(SURFACE), PRIMARY_DARK, glyph="play", height=50, size=15, weight=800),
        ],
    )

    score_card = card(
        name="LatestScoreCard",
        gap=8,
        padding=14,
        children=[
            frame(
                name="ScoreTopRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("ScoreHdr", "最新の推定スコア", size=13, color=TEXT_SEC, weight=700),
                    pill("TargetPill", f"目標 {MOCK['target_score']}", PRIMARY_BG, PRIMARY, pad=[2, 8], family=FONT_NUM),
                ],
            ),
            frame(
                name="ScoreMainRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="end",
                children=[
                    frame(
                        name="ScoreBigWrap",
                        width="fit_content",
                        height="fit_content",
                        layout="horizontal",
                        gap=8,
                        align="end",
                        children=[
                            num("ScoreBigVal", str(MOCK["total_score"]), size=30, color=PRIMARY_DARK, weight=800),
                            txt("ScoreBand", f"({MOCK['band_low']}-{MOCK['band_high']})", size=12, color=TEXT_MUTED, family=FONT_NUM),
                        ],
                    ),
                    frame(
                        name="ScoreSplitWrap",
                        width="fit_content",
                        height="fit_content",
                        layout="horizontal",
                        gap=10,
                        children=[
                            num("ScoreL", f"L {MOCK['l_score']}", size=13, color=TEAL, weight=700),
                            num("ScoreR", f"R {MOCK['r_score']}", size=13, color=PRIMARY, weight=700),
                        ],
                    ),
                ],
            ),
        ],
    )

    def part_chip(cid: str, title: str, sub: str, accent_bg: str, accent_fg: str) -> dict[str, Any]:
        return frame(
            name=cid,
            width="fill_container",
            height=54,
            layout="vertical",
            gap=2,
            padding=[8, 10],
            justify="center",
            radius=12,
            fill=solid(SURFACE),
            border=stroke(BORDER, 1.2),
            children=[
                txt(f"{cid}_T", title, size=13, color=accent_fg, weight=700),
                txt(f"{cid}_S", sub, size=12, color=TEXT_MUTED, weight=500),
            ],
        )

    part_section = frame(
        name="PartPracticeSection",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=8,
        children=[
            frame(
                name="PartHdrRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("PartHdr", "パート別ミニ演習（10問〜）", size=14, color=TEXT_PRI, weight=700),
                    txt("PartHint", "生成高速・弱点対策", size=12, color=TEXT_MUTED, weight=500),
                ],
            ),
            frame(
                name="PartRow1",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=8,
                children=[
                    part_chip("Part12Btn", "Part 1 & 2", "写真・応答集中", TEAL_BG, TEAL),
                    part_chip("Part34Btn", "Part 3 & 4", "会話・説明文", TEAL_BG, TEAL),
                ],
            ),
            frame(
                name="PartRow2",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=8,
                children=[
                    part_chip("Part56Btn", "Part 5 & 6", "文法・穴埋め", PRIMARY_BG, PRIMARY),
                    part_chip("Part7Btn", "Part 7", "長文・マルチ文書", PRIMARY_BG, PRIMARY),
                ],
            ),
        ],
    )

    api_status_bar = frame(
        name="ApiStatusStripBtn",
        width="fill_container",
        height=48,
        layout="horizontal",
        padding=[0, 12],
        align="center",
        justify="space_between",
        radius=12,
        fill=solid(TEAL_BG),
        border=stroke(TEAL_BORDER, 1.0),
        children=[
            frame(
                name="ApiStL",
                width="fit_content",
                height="fit_content",
                layout="horizontal",
                gap=6,
                align="center",
                children=[
                    icon("ApiStIc", "shield-check", 16, TEAL),
                    txt("ApiStTxt", "Gemini API 接続済 (gemini-4-hydrogen)", size=12, color=TEXT_PRI, weight=600),
                ],
            ),
            icon("ApiStChv", "chevron-right", 16, TEAL),
        ],
    )

    body = frame(
        name="HomeBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=12,
        padding=[8, 16, 10, 16],
        children=[resume_banner, hero_card, score_card, part_section, api_status_bar],
    )
    return screen_root("01_Home_Dashboard", "/home", 0, 0, [android_status_bar(), topbar, body, android_gesture_bar()])


def build_02_settings() -> dict[str, Any]:
    topbar = top_app_bar("API・モデル設定", subtitle="Phase 1: Direct BYOK（将来バックエンド切替可）")

    key_card = card(
        name="ApiKeyCard",
        gap=8,
        padding=12,
        children=[
            frame(
                name="KeyHdr",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("KeyTitle", "Gemini API キー（ローカル暗号化保存）", size=13, color=TEXT_PRI, weight=700),
                    pill("KeyLockPill", "Keystore", PRIMARY_BG, PRIMARY, glyph="key", pad=[2, 8]),
                ],
            ),
            frame(
                name="KeyInputBox",
                width="fill_container",
                height=48,
                layout="horizontal",
                padding=[0, 12],
                align="center",
                justify="space_between",
                radius=10,
                fill=solid(SURFACE_ALT),
                border=stroke(BORDER_BRIGHT, 1.2),
                children=[
                    num("KeyMaskVal", "AIzaSy••••••••••••••••••••••••8XkQ", size=13, color=TEXT_PRI, weight=600),
                    txt("KeyEditLbl", "変更", size=12, color=PRIMARY, weight=700),
                ],
            ),
            frame(
                name="KeyTestRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=10,
                align="center",
                justify="space_between",
                children=[
                    btn("TestConnBtn", "接続テスト (models.list)", solid(PRIMARY_BG), PRIMARY, glyph="refresh-cw", height=48, width="fill_container", border_color=PRIMARY_BORDER, size=13),
                    pill("ConnOkPill", "接続OK · Paid", TEAL_BG, TEAL, glyph="check", pad=[6, 10]),
                ],
            ),
        ],
    )

    def model_row(rid: str, label: str, model_id: str, note: str) -> dict[str, Any]:
        return frame(
            name=rid,
            width="fill_container",
            height=48,
            layout="horizontal",
            gap=12,
            padding=[0, 10],
            align="center",
            justify="space_between",
            radius=10,
            fill=solid(SURFACE_ALT),
            children=[
                frame(
                    name=f"{rid}_L",
                    width="fill_container",
                    height="fit_content",
                    layout="vertical",
                    gap=1,
                    children=[
                        txt(f"{rid}_Lbl", label, size=12, color=TEXT_SEC, weight=600),
                        num(f"{rid}_Val", model_id, size=12, color=PRIMARY_DARK, weight=700),
                    ],
                ),
                frame(
                    name=f"{rid}_R",
                    width="fit_content",
                    height="fit_content",
                    layout="horizontal",
                    gap=4,
                    align="center",
                    children=[
                        txt(f"{rid}_Note", note, size=12, color=TEXT_MUTED),
                        icon(f"{rid}_Chv", "chevron-down", 16, TEXT_MUTED),
                    ],
                ),
            ],
        )

    def toggle_row(tid: str, title: str, sub: str, is_on: bool) -> dict[str, Any]:
        track_col = PRIMARY if is_on else BORDER_BRIGHT
        knob_x = 22.0 if is_on else 3.0
        switch = frame(
            name=f"{tid}_Sw",
            width=46,
            height=26,
            layout="none",
            radius=999,
            fill=solid(track_col),
            children=[frame(f"{tid}_Knob", 20, 20, "vertical", radius=999, fill=solid(SURFACE), x=knob_x, y=3)],
        )
        return frame(
            name=tid,
            width="fill_container",
            height=50,
            layout="horizontal",
            gap=10,
            align="center",
            justify="space_between",
            children=[
                frame(
                    name=f"{tid}_TxtCol",
                    width="fill_container",
                    height="fit_content",
                    layout="vertical",
                    gap=1,
                    children=[
                        txt(f"{tid}_T", title, size=13, color=TEXT_PRI, weight=600),
                        txt(f"{tid}_S", sub, size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width"),
                    ],
                ),
                switch,
            ],
        )

    models_card = card(
        name="ModelConfigCard",
        gap=8,
        padding=12,
        children=[
            txt("ModHdr", "Google AI モデル割当（変更・拡張可能）", size=13, color=TEXT_PRI, weight=700),
            model_row("ModelLlmBtn", "問題生成・JSON構造化・解説", "gemini-4-hydrogen", "Free対応"),
            model_row("ModelTtsBtn", "リスニング会話音声 (TTS)", "gemini-3.8-flash-tts", "2話者/4訛り"),
            model_row("ModelImgBtn", "Part 1 写真生成 (有料キー時)", "gemini-nano-banana-2.1", "Paidのみ"),
            rect("ModDiv", "fill_container", 1, solid(BORDER)),
            toggle_row("ToggleFallbackBtn", "Free Tier 時の同梱写真フォールバック", "課金不可時はアプリ内写真＋AI問題生成を使用", True),
            toggle_row("ToggleSolverBtn", "2段階品質検証（Solver クロスチェック）", "別リクエストで解かせて検証（生成時間・消費増）", False),
        ],
    )

    cache_card = card(
        name="CacheStorageCard",
        gap=8,
        padding=12,
        children=[
            frame(
                name="CacheTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("CacheTitle", "ローカル音声・画像キャッシュ", size=13, color=TEXT_PRI, weight=700),
                    num("CacheVal", f"{MOCK['cache_mb']} / {MOCK['cache_max_mb']} MB", size=12, color=TEXT_SEC, weight=700),
                ],
            ),
            frame(
                name="CacheBarTrack",
                width="fill_container",
                height=8,
                layout="none",
                radius=999,
                fill=solid(SURFACE_ALT),
                children=[rect("CacheBarFill", 104, 8, solid(PRIMARY), radius=999, x=0, y=0)],
            ),
            frame(
                name="CacheBtnRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("CacheNote", "上限超過時は古い音声から自動削除", size=12, color=TEXT_MUTED),
                    btn("ClearCacheBtn", "音声を削除", solid(ROSE_BG), ROSE, glyph="trash-2", height=48, width=136, border_color=ROSE_BORDER, size=12),
                ],
            ),
        ],
    )

    body = frame(
        name="SettingsBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=10,
        padding=[6, 16, 8, 16],
        children=[key_card, models_card, cache_card],
    )
    footer = sticky_footer([btn("SaveSettingsBtn", "設定を保存", solid(PRIMARY), ON_PRIMARY, glyph="check", height=48)])
    return screen_root("02_Settings_ApiAndModels", "/settings", X_STEP, 0, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_03_loading() -> dict[str, Any]:
    topbar = top_app_bar("模擬テストの準備中", subtitle="CAT 段階的生成パイプライン")

    progress_card = card(
        name="GenProgressCard",
        gap=10,
        padding=16,
        fill=lin_grad(145, [(0.0, PRIMARY_BG), (1.0, SURFACE)]),
        border_color=PRIMARY_BORDER,
        children=[
            frame(
                name="GenTopRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    pill("GenBadge", "Listening Unit 1 生成中", PRIMARY, ON_PRIMARY, glyph="sparkles"),
                    num("GenPct", "72%", size=18, color=PRIMARY_DARK, weight=800),
                ],
            ),
            txt("GenHeadline", "冒頭5問の音声準備ができ次第、自動で開始します", size=14, color=TEXT_PRI, weight=700, width="fill_container", growth="fixed-width"),
            frame(
                name="GenTrack",
                width="fill_container",
                height=10,
                layout="none",
                radius=999,
                fill=solid(SURFACE),
                border=stroke(PRIMARY_BORDER, 1.0),
                children=[rect("GenFill", 248, 10, solid(PRIMARY), radius=999, x=0, y=0)],
            ),
            txt("GenSubNote", "残りの問題と Reading Unit 1 は受験中に裏で先読みします", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
        ],
    )

    def step_row(sid: str, title: str, detail: str, status: str) -> dict[str, Any]:
        if status == "done":
            ic, col, bg = "check-circle", TEAL, TEAL_BG
        elif status == "running":
            ic, col, bg = "volume-2", PRIMARY, PRIMARY_BG
        else:
            ic, col, bg = "clock", TEXT_MUTED, SURFACE_ALT
        return frame(
            name=sid,
            width="fill_container",
            height="fit_content",
            layout="horizontal",
            gap=10,
            padding=[8, 10],
            align="center",
            radius=12,
            fill=solid(bg),
            children=[
                icon(f"{sid}_Ic", ic, 18, col),
                frame(
                    name=f"{sid}_Col",
                    width="fill_container",
                    height="fit_content",
                    layout="vertical",
                    gap=1,
                    children=[
                        txt(f"{sid}_T", title, size=13, color=TEXT_PRI, weight=700),
                        txt(f"{sid}_D", detail, size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
                    ],
                ),
            ],
        )

    steps_card = card(
        name="PipelineStepsCard",
        gap=8,
        padding=14,
        children=[
            txt("StepHdr", "生成ステップ状況", size=13, color=TEXT_PRI, weight=700),
            step_row("St1", "1. Listening Unit 1 JSON生成 (25問)", "gemini-4-hydrogen · スキーマ検証完了", "done"),
            step_row("St2", "2. Part 1 写真アセット準備 (3枚)", "gemini-nano-banana-2.1 · 画像整合チェック済", "done"),
            step_row("St3", "3. 冒頭音声合成 (Q1–Q5)", "gemini-3.8-flash-tts · US/UK/CA/AU 割当 (4/5)", "running"),
            step_row("St4", "4. Reading Unit 1 先行生成 (25問)", "Listening 受験中にバックグラウンド生成予定", "pending"),
        ],
    )

    rules_card = card(
        name="ExamRulesCard",
        gap=6,
        padding=14,
        fill=solid(SURFACE_ALT),
        children=[
            txt("RuleHdr", "オンライン IP テストの受験ルール", size=13, color=TEXT_PRI, weight=700),
            txt("Rule1", "• 試験は L Unit 1 (25問) → L Unit 2 (20問) → R Unit 1 (25問) → R Unit 2 (20問) の順で進行します。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
            txt("Rule2", "• Unit 2 へ進んだ後、前の Unit へ戻ることはできません。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
            txt("Rule3", "• Reading Unit 1 の余り時間は Unit 2 へ繰り越されません。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
        ],
    )

    body = frame(
        name="LoadingBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=12,
        padding=[10, 16, 10, 16],
        children=[progress_card, steps_card, rules_card],
    )
    footer = sticky_footer([btn("CancelGenBtn", "生成をキャンセル", solid(SURFACE), TEXT_SEC, glyph="x", height=48, border_color=BORDER_BRIGHT)])
    return screen_root("03_Generation_Loading", "/generating", X_STEP * 2, 0, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_04_listening_part1(photo_uri: str | None) -> dict[str, Any]:
    topbar = top_app_bar(
        "Listening · Unit 1",
        subtitle="本番モード · 音声は1回のみ再生",
        back_btn=False,
        right_actions=[
            pill("L1CountPill", "Q 2 / 25", PRIMARY_BG, PRIMARY, pad=[6, 10], family=FONT_NUM),
            icon_btn("L1PauseBtn", "pause", solid(SURFACE), BORDER, TEXT_PRI, size=48),
        ],
    )

    sub_row = frame(
        name="P1SubRow",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        justify="space_between",
        align="center",
        children=[
            pill("P1PartPill", "Part 1 · 写真描写", TEAL_BG, TEAL, glyph="headphones"),
            pill("P1AccPill", "UK Accent", VIOLET_BG, VIOLET, family=FONT_EN),
        ],
    )

    if photo_uri:
        photo_content: list[dict[str, Any]] = [
            {"type": "image", "id": "p1_photo_node", "name": "Part1PhotoImg", "x": 0.0, "y": 0.0, "width": 380.0, "height": 236.0, "objectFit": "crop", "src": photo_uri}
        ]
    else:
        photo_content = [
            frame(
                name="Part1PhotoFallback",
                width=380,
                height=236,
                layout="vertical",
                align="center",
                justify="center",
                fill=solid(SURFACE_ALT),
                children=[txt("PhotoPlaceholder", "Part 1 Photo (4:3)", size=14, color=TEXT_MUTED)],
            )
        ]

    photo_box = frame(
        name="Part1PhotoCard",
        width="fill_container",
        height=236,
        layout="none",
        radius=16,
        clip=True,
        border=stroke(BORDER, 1.2),
        children=photo_content,
    )

    wave_bars = [10, 18, 26, 16, 28, 22, 14, 24, 18, 12, 22, 16]
    wave_nodes = [rect(f"WBar{i}", 4, h, solid(PRIMARY if i < 7 else BORDER_BRIGHT), 2) for i, h in enumerate(wave_bars)]
    stmt_pills = [
        pill("SpkA", "(A)", SURFACE_ALT, TEXT_MUTED, pad=[3, 10], family=FONT_NUM),
        pill("SpkB", "(B)", SURFACE_ALT, TEXT_MUTED, pad=[3, 10], family=FONT_NUM),
        pill("SpkC", "(C) 再生中", PRIMARY, ON_PRIMARY, pad=[3, 10], family=FONT_NUM),
        pill("SpkD", "(D)", SURFACE_ALT, TEXT_MUTED, pad=[3, 10], family=FONT_NUM),
    ]

    audio_card = card(
        name="AudioStatusCard",
        gap=10,
        padding=12,
        fill=solid(PRIMARY_BG),
        border_color=PRIMARY_BORDER,
        children=[
            frame(
                name="AudioTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    frame(
                        name="AudioTopL",
                        width="fit_content",
                        height="fit_content",
                        layout="horizontal",
                        gap=8,
                        align="center",
                        children=[
                            icon("AudIc", "volume-2", 18, PRIMARY),
                            txt("AudTxt", "Statement (C) を再生中...", size=13, color=PRIMARY_DARK, weight=700),
                        ],
                    ),
                    frame("WaveGroup", "fit_content", 28, "horizontal", gap=3, align="center", children=wave_nodes),
                ],
            ),
            frame(
                name="StmtIndicatorRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=8,
                justify="space_between",
                children=stmt_pills,
            ),
        ],
    )

    choices = frame(
        name="Part1Choices",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=8,
        children=[
            txt("P1PromptHint", "写真の説明として最も適切な選択肢を選んでください", size=12, color=TEXT_SEC, weight=600),
            choice_row("P1OptA", "A", state="default"),
            choice_row("P1OptB", "B", state="default"),
            choice_row("P1OptC", "C", state="selected"),
            choice_row("P1OptD", "D", state="default"),
        ],
    )

    body = frame(
        name="P1Body",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=12,
        padding=[8, 16, 10, 16],
        children=[sub_row, photo_box, audio_card, choices],
    )
    return screen_root("04_Listening_Part1_Photo", "/exam/listening/part1", X_STEP * 3, 0, [android_status_bar(), topbar, body, android_gesture_bar()])


def build_05_listening_part3_graphic() -> dict[str, Any]:
    topbar = top_app_bar(
        "Listening · Unit 1",
        subtitle="Part 3 · 会話問題（図表あり）",
        back_btn=False,
        right_actions=[
            pill("L3CountPill", "Q 11–13 / 25", PRIMARY_BG, PRIMARY, pad=[6, 10], family=FONT_NUM),
            icon_btn("L3PauseBtn", "pause", solid(SURFACE), BORDER, TEXT_PRI, size=48),
        ],
    )

    audio_strip = frame(
        name="L3AudioStrip",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        padding=[8, 12],
        align="center",
        justify="space_between",
        radius=12,
        fill=solid(PRIMARY_BG),
        border=stroke(PRIMARY_BORDER, 1.2),
        children=[
            frame(
                name="L3AudL",
                width="fit_content",
                height="fit_content",
                layout="horizontal",
                gap=8,
                align="center",
                children=[
                    icon("L3AudIc", "volume-2", 16, PRIMARY),
                    txt("L3AudT", "会話再生中 (UK / US)", size=12, color=PRIMARY_DARK, weight=700),
                ],
            ),
            num("L3AudTime", "00:18 / 00:36", size=12, color=PRIMARY, weight=700),
        ],
    )

    graphic_table = compose_table_card(
        name="P3ScheduleTable",
        title="Conference Room Status",
        subtitle="Floor 4",
        headers=["Room", "Seats", "Status"],
        rows=[
            ["Room A", "8", "Booked (10:00-12:00)"],
            ["Room B", "10", "Under Maintenance"],
            ["Room C", "12", "Available All Day"],
        ],
    )

    q11_card = card(
        name="P3Q11Card",
        gap=6,
        padding=12,
        children=[
            en("Q11Title", "11. What problem does the man mention?", size=13, color=TEXT_PRI, weight=700),
            choice_row("Q11A", "A", "A projector is missing.", compact=True),
            choice_row("Q11B", "B", "A room is unavailable for use.", state="selected", compact=True),
            choice_row("Q11C", "C", "A client arrived early.", compact=True),
            choice_row("Q11D", "D", "The catering order was canceled.", compact=True),
        ],
    )

    q12_card = card(
        name="P3Q12Card",
        gap=6,
        padding=12,
        children=[
            en("Q12Title", "12. Look at the graphic. Which room will they reserve?", size=13, color=TEXT_PRI, weight=700),
            choice_row("Q12A", "A", "Room A", compact=True),
            choice_row("Q12B", "B", "Room B", compact=True),
            choice_row("Q12C", "C", "Room C", state="selected", compact=True),
            choice_row("Q12D", "D", "Lobby Lounge", compact=True),
        ],
    )

    q13_peek = frame(
        name="P3Q13Peek",
        width="fill_container",
        height=44,
        layout="horizontal",
        padding=[0, 12],
        align="center",
        justify="space_between",
        radius=12,
        fill=solid(SURFACE_ALT),
        border=stroke(BORDER, 1.0),
        children=[
            en("Q13PeekT", "13. What will the woman do next?", size=12, color=TEXT_SEC, weight=600, width="fit_content", growth="auto"),
            icon("Q13Down", "chevron-down", 16, TEXT_MUTED),
        ],
    )

    body = frame(
        name="L3Body",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=8,
        padding=[6, 14, 8, 14],
        children=[audio_strip, graphic_table, q11_card, q12_card, q13_peek],
    )
    return screen_root("05_Listening_Part3_Graphic", "/exam/listening/part3", 0, Y_STEP, [android_status_bar(), topbar, body, android_gesture_bar()])


def build_06_cat_bridge() -> dict[str, Any]:
    topbar = top_app_bar("Listening Unit 1 完了", subtitle="CAT 適応レベル判定と Unit 2 準備", back_btn=False)

    diag_card = card(
        name="CatDiagnosticCard",
        gap=12,
        padding=18,
        fill=lin_grad(155, [(0.0, TEAL_BG), (1.0, SURFACE)]),
        border_color=TEAL_BORDER,
        children=[
            frame(
                name="DiagHdrRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=10,
                align="center",
                children=[
                    icon("DiagChk", "check-circle", 24, TEAL),
                    txt("DiagTitle", "Unit 1（25問）の解答を集計しました", size=15, color=TEXT_PRI, weight=800),
                ],
            ),
            frame(
                name="TierBox",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=6,
                padding=12,
                radius=12,
                fill=solid(SURFACE),
                border=stroke(BORDER, 1.0),
                children=[
                    frame(
                        name="TierTop",
                        width="fill_container",
                        height="fit_content",
                        layout="horizontal",
                        justify="space_between",
                        align="center",
                        children=[
                            txt("TierLbl", "Unit 2 適応難易度", size=12, color=TEXT_MUTED, weight=600),
                            pill("TierBadge", "TIER 4 · Upper-Mid", VIOLET_BG, VIOLET, glyph="sparkles", border_color=VIOLET_BORDER, family=FONT_EN),
                        ],
                    ),
                    frame(
                        name="TierMeter",
                        width="fill_container",
                        height="fit_content",
                        layout="horizontal",
                        gap=6,
                        children=[
                            rect("T1", "fill_container", 10, solid(PRIMARY), 4),
                            rect("T2", "fill_container", 10, solid(PRIMARY), 4),
                            rect("T3", "fill_container", 10, solid(PRIMARY), 4),
                            rect("T4", "fill_container", 10, solid(VIOLET), 4),
                            rect("T5", "fill_container", 10, solid(SURFACE_ALT), 4),
                        ],
                    ),
                    txt("TierDesc", "Unit 1 の正答傾向に基づき、標準〜やや高難易度の問題セットを最適出題します。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
                ],
            ),
        ],
    )

    u2_gen_card = card(
        name="U2GenCard",
        gap=10,
        padding=16,
        border_color=PRIMARY_BORDER,
        children=[
            frame(
                name="U2GenTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("U2GenT", "Listening Unit 2（20問）生成中", size=14, color=PRIMARY_DARK, weight=700),
                    num("U2GenPct", "68%", size=15, color=PRIMARY, weight=800),
                ],
            ),
            frame(
                name="U2Track",
                width="fill_container",
                height=10,
                layout="none",
                radius=999,
                fill=solid(SURFACE_ALT),
                children=[rect("U2Fill", 232, 10, solid(PRIMARY), radius=999, x=0, y=0)],
            ),
            txt("U2Parts", "内訳: Part 2 (5問) · Part 3 (9問) · Part 4 (6問)  ※Part 1 なし", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width"),
        ],
    )

    notice_card = card(
        name="U2RuleNotice",
        gap=6,
        padding=14,
        fill=solid(AMBER_BG),
        border_color=AMBER_BORDER,
        children=[
            frame(
                name="U2NotTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=6,
                align="center",
                children=[
                    icon("U2WarnIc", "alert-triangle", 16, AMBER),
                    txt("U2WarnT", "Unit 移行に関する注意", size=13, color=TEXT_PRI, weight=700),
                ],
            ),
            txt("U2WarnB", "Unit 2 の音声準備が完了すると自動的に開始します。Unit 1 の問題へ戻ることはできません。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
        ],
    )

    body = frame(
        name="BridgeBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=14,
        padding=[18, 16, 16, 16],
        children=[diag_card, u2_gen_card, notice_card],
    )
    return screen_root("06_Cat_Bridge_Analysis", "/exam/cat-bridge", X_STEP, Y_STEP, [android_status_bar(), topbar, body, android_gesture_bar()])


def build_07_reading_part5() -> dict[str, Any]:
    topbar = top_app_bar(
        "Reading · Unit 1",
        subtitle="Part 5 · 短文穴埋め",
        back_btn=False,
        right_actions=[
            pill("R1TimerPill", "21:42", AMBER_BG, AMBER, glyph="clock", border_color=AMBER_BORDER, pad=[6, 10], family=FONT_NUM),
            icon_btn("R1FlagBtn", "flag", solid(AMBER_BG), AMBER_BORDER, AMBER, size=48),
            icon_btn("R1GridBtn", "layout-grid", solid(SURFACE), BORDER, TEXT_PRI, size=48),
        ],
    )

    prog_row = frame(
        name="R5ProgRow",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=6,
        children=[
            frame(
                name="R5ProgTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    num("R5QNum", "Q 3 / 25", size=13, color=PRIMARY_DARK, weight=800),
                    txt("R5RuleHint", "時間繰り越し不可 · 同一Unit内見直し可", size=12, color=TEXT_MUTED),
                ],
            ),
            frame(
                name="R5Track",
                width="fill_container",
                height=6,
                layout="none",
                radius=999,
                fill=solid(SURFACE_ALT),
                children=[rect("R5Fill", 46, 6, solid(PRIMARY), radius=999, x=0, y=0)],
            ),
        ],
    )

    sentence_card = card(
        name="Part5SentenceCard",
        gap=8,
        padding=16,
        children=[
            pill("P5Tag", "Question 3", PRIMARY_BG, PRIMARY, pad=[2, 8], family=FONT_EN),
            en(
                "P5Sentence",
                "Ms. Alvarez will ------- the revised quarterly budget carefully before submitting it to the board on Friday.",
                size=16,
                color=TEXT_PRI,
                weight=600,
                line_height=1.5,
            ),
        ],
    )

    options_wrap = frame(
        name="P5OptionsWrap",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=8,
        children=[
            frame(
                name="P5OptHdr",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("P5OptTitle", "解答を選択", size=12, color=TEXT_SEC, weight=700),
                    txt("P5StrikeTip", "右の × ボタンで誤答候補を消去", size=12, color=TEXT_MUTED),
                ],
            ),
            choice_row("P5OptA", "A", "review", state="selected", show_strike_btn=True),
            choice_row("P5OptB", "B", "reviews", state="eliminated", show_strike_btn=True),
            choice_row("P5OptC", "C", "reviewing", state="default", show_strike_btn=True),
            choice_row("P5OptD", "D", "reviewer", state="default", show_strike_btn=True),
        ],
    )

    body = frame(
        name="R5Body",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=12,
        padding=[8, 16, 10, 16],
        children=[prog_row, sentence_card, options_wrap],
    )
    footer = sticky_footer([
        frame(
            name="R5NavRow",
            width="fill_container",
            height=48,
            layout="horizontal",
            gap=10,
            children=[
                btn("R5PrevBtn", "前へ", solid(SURFACE), TEXT_PRI, glyph="arrow-left", height=48, border_color=BORDER_BRIGHT, width=130),
                btn("R5NextBtn", "次の問題 (Q4)", solid(PRIMARY), ON_PRIMARY, glyph="arrow-right", height=48, width="fill_container"),
            ],
        )
    ])
    return screen_root("07_Reading_Part5_Grammar", "/exam/reading/part5", X_STEP * 2, Y_STEP, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_08_reading_part7() -> dict[str, Any]:
    topbar = top_app_bar(
        "Reading · Unit 1",
        subtitle="Part 7 · Double Passage",
        back_btn=False,
        right_actions=[
            pill("R7TimerPill", "08:15", AMBER_BG, AMBER, glyph="clock", border_color=AMBER_BORDER, pad=[6, 10], family=FONT_NUM),
            icon_btn("R7FlagBtn", "flag", solid(SURFACE), BORDER, TEXT_MUTED, size=48),
            icon_btn("R7GridBtn", "layout-grid", solid(SURFACE), BORDER, TEXT_PRI, size=48),
        ],
    )

    doc_tabs = frame(
        name="P7DocTabs",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        gap=8,
        children=[
            pill("Doc1TabBtn", "Doc 1: E-mail", PRIMARY, ON_PRIMARY, pad=[6, 12], family=FONT_EN),
            pill("Doc2TabBtn", "Doc 2: Invoice Table", SURFACE_ALT, TEXT_SEC, border_color=BORDER, pad=[6, 12], family=FONT_EN),
        ],
    )

    passage_card = card(
        name="P7PassageCard",
        gap=8,
        padding=12,
        children=[
            doc_tabs,
            frame(
                name="EmailMetaBox",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=2,
                padding=[8, 10],
                radius=8,
                fill=solid(SURFACE_ALT),
                children=[
                    en("EmFrom", "From: Marcus Vance <m.vance@northstar.com>", size=12, color=TEXT_SEC, weight=600),
                    en("EmTo", "To: Purchasing Dept. <orders@apexsupply.com>", size=12, color=TEXT_SEC, weight=600),
                    en("EmSubj", "Subject: Urgent Revision to Order #448", size=12, color=PRIMARY_DARK, weight=700),
                ],
            ),
            en(
                "EmailBody",
                "Dear Purchasing Team, We placed order #448 on October 12 for twenty ergonomic office chairs. However, since our regional branch expanded this week, we need to increase the quantity to twenty-five units before the October 18 dispatch deadline. Please confirm whether the bulk discount tier applies to the updated total.",
                size=13,
                color=TEXT_PRI,
                weight=500,
                line_height=1.42,
            ),
        ],
    )

    splitter = frame(
        name="P7SplitterBar",
        width="fill_container",
        height=24,
        layout="horizontal",
        gap=8,
        align="center",
        justify="center",
        children=[
            rect("SplL", "fill_container", 1, solid(BORDER_BRIGHT)),
            pill("SplLbl", "設問 Q 19 / 25", SURFACE_ALT, TEXT_SEC, pad=[2, 10], family=FONT_NUM),
            rect("SplR", "fill_container", 1, solid(BORDER_BRIGHT)),
        ],
    )

    q19_card = card(
        name="P7Q19Card",
        gap=6,
        padding=12,
        children=[
            en("Q19Prompt", "19. What is indicated about Order #448 in the e-mail and invoice?", size=13, color=TEXT_PRI, weight=700),
            choice_row("Q19A", "A", "It was shipped early.", compact=True, show_strike_btn=True),
            choice_row("Q19B", "B", "Five more chairs were requested.", state="selected", compact=True, show_strike_btn=True),
            choice_row("Q19C", "C", "The invoice was already paid.", compact=True, show_strike_btn=True),
            choice_row("Q19D", "D", "The branch declined delivery.", compact=True, show_strike_btn=True),
        ],
    )

    body = frame(
        name="R7Body",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=8,
        padding=[6, 14, 8, 14],
        children=[passage_card, splitter, q19_card],
    )
    footer = sticky_footer([
        frame(
            name="R7NavRow",
            width="fill_container",
            height=48,
            layout="horizontal",
            gap=10,
            children=[
                btn("R7PrevBtn", "前へ", solid(SURFACE), TEXT_PRI, glyph="arrow-left", height=48, border_color=BORDER_BRIGHT, width=124),
                btn("R7NextBtn", "次へ (Q20)", solid(PRIMARY), ON_PRIMARY, glyph="arrow-right", height=48, width="fill_container"),
            ],
        )
    ])
    return screen_root("08_Reading_Part7_Passage", "/exam/reading/part7", X_STEP * 3, Y_STEP, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_09_question_grid() -> dict[str, Any]:
    topbar = top_app_bar(
        "Reading Unit 1 問題一覧",
        subtitle="タップで該当問題へジャンプ",
        back_btn=False,
        right_actions=[icon_btn("GridCloseBtn", "x", solid(SURFACE), BORDER, TEXT_PRI, size=48)],
    )

    stats_strip = card(
        name="GridStatsStrip",
        gap=8,
        padding=12,
        children=[
            frame(
                name="GridStatRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    pill("GridTime", "残り 04:18", ROSE_BG, ROSE, glyph="clock", border_color=ROSE_BORDER, family=FONT_NUM),
                    num("GridAnsCnt", "解答済 22 / 25", size=13, color=PRIMARY_DARK, weight=700),
                    pill("GridFlgCnt", "フラグ 3", AMBER_BG, AMBER, glyph="flag", border_color=AMBER_BORDER, family=FONT_NUM),
                ],
            ),
            frame(
                name="LegendRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=12,
                children=[
                    pill("LegAns", "解答済", PRIMARY_BG, PRIMARY, pad=[2, 8]),
                    pill("LegUn", "未解答", SURFACE_ALT, TEXT_MUTED, border_color=BORDER, pad=[2, 8]),
                    pill("LegFlg", "見直し", AMBER_BG, AMBER, glyph="flag", pad=[2, 8]),
                ],
            ),
        ],
    )

    unanswered = {23, 24, 25}
    flagged = {7, 14, 19}
    current_q = 19

    grid_rows: list[dict[str, Any]] = []
    for r in range(5):
        cells: list[dict[str, Any]] = []
        for c in range(5):
            q = r * 5 + c + 1
            if q == current_q:
                bg, brd, bw, fg = PRIMARY, PRIMARY_DARK, 2.0, ON_PRIMARY
            elif q in flagged:
                bg, brd, bw, fg = AMBER_BG, AMBER, 1.4, AMBER
            elif q in unanswered:
                bg, brd, bw, fg = SURFACE, BORDER_BRIGHT, 1.2, TEXT_MUTED
            else:
                bg, brd, bw, fg = PRIMARY_BG, PRIMARY_BORDER, 1.2, PRIMARY_DARK
            cell_kids = [num(f"GridQ{q}_Num", str(q), size=14, color=fg, weight=700, align="center")]
            if q in flagged and q != current_q:
                cell_kids.append(icon(f"GridQ{q}_Flg", "flag", 12, AMBER))
            cells.append(
                frame(
                    name=f"GridQ{q}_Btn",
                    width="fill_container",
                    height=48,
                    layout="horizontal",
                    gap=3,
                    align="center",
                    justify="center",
                    radius=10,
                    fill=solid(bg),
                    border=stroke(brd, bw),
                    children=cell_kids,
                )
            )
        grid_rows.append(frame(f"GridRow{r}", "fill_container", "fit_content", "horizontal", gap=8, children=cells))

    grid_card = card(name="QuestionGridCard", gap=8, padding=12, children=grid_rows)

    warn_card = card(
        name="SubmitWarnCard",
        gap=4,
        padding=12,
        fill=solid(AMBER_BG),
        border_color=AMBER_BORDER,
        children=[
            txt("WarnT", "未解答が 3 問あります（Q23, Q24, Q25）", size=13, color=TEXT_PRI, weight=700),
            txt("WarnB", "Unit 2 へ提出すると Unit 1 へは戻れません。余り時間の繰り越しも不可です。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
        ],
    )

    body = frame(
        name="GridBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=12,
        padding=[8, 16, 10, 16],
        children=[stats_strip, grid_card, warn_card],
    )
    footer = sticky_footer([btn("SubmitU1Btn", "Unit 1 を提出して Unit 2 へ進む", solid(PRIMARY), ON_PRIMARY, glyph="arrow-right", height=50)])
    return screen_root("09_Reading_QuestionGrid", "/exam/reading/grid", 0, Y_STEP * 2, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_10_result_summary() -> dict[str, Any]:
    topbar = top_app_bar(
        "模試結果サマリー",
        subtitle="IP形式 90問 完了",
        back_btn=False,
        right_actions=[icon_btn("ResHomeBtn", "home", solid(SURFACE), BORDER, TEXT_PRI, size=48)],
    )

    score_hero = card(
        name="ResultHeroCard",
        gap=8,
        padding=16,
        fill=lin_grad(135, [(0.0, PRIMARY_DARK), (1.0, PRIMARY_DEEP)]),
        border_color=PRIMARY_DARK,
        children=[
            frame(
                name="ResHeroTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("ResLbl", "推定総合スコア", size=13, color="#CBD5E1", weight=600),
                    pill("ResUnofficial", "AI推定値（非公式）", "#1E40AF", "#DBEAFE", pad=[2, 8]),
                ],
            ),
            frame(
                name="ResScoreRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="end",
                children=[
                    num("ResTotalVal", str(MOCK["total_score"]), size=36, color=ON_PRIMARY, weight=800),
                    frame(
                        name="ResSubWrap",
                        width="fit_content",
                        height="fit_content",
                        layout="vertical",
                        gap=2,
                        align="end",
                        children=[
                            num("ResBand", f"推定レンジ {MOCK['band_low']}–{MOCK['band_high']}", size=12, color="#93C5FD", weight=700),
                            num("ResAcc", f"正答 {MOCK['total_correct']} / {MOCK['total_q']}問 (76.7%)", size=12, color="#E2E8F0", weight=600),
                        ],
                    ),
                ],
            ),
        ],
    )

    lr_row = frame(
        name="LRSplitRow",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        gap=10,
        children=[
            card(
                name="LScoreCard",
                gap=3,
                padding=12,
                children=[
                    txt("LLbl", "Listening", size=12, color=TEAL, weight=700),
                    num("LVal", f"{MOCK['l_score']} / 495", size=18, color=TEXT_PRI, weight=800),
                    num("LCnt", "34/45問 · 75.6%", size=12, color=TEXT_SEC, weight=600),
                    num("LCat", "U1 19 · U2 15 (T4)", size=12, color=TEXT_MUTED, weight=500),
                ],
            ),
            card(
                name="RScoreCard",
                gap=3,
                padding=12,
                children=[
                    txt("RLbl", "Reading", size=12, color=PRIMARY, weight=700),
                    num("RVal", f"{MOCK['r_score']} / 495", size=18, color=TEXT_PRI, weight=800),
                    num("RCnt", "35/45問 · 77.8%", size=12, color=TEXT_SEC, weight=600),
                    num("RCat", "U1 18 · U2 17 (T3)", size=12, color=TEXT_MUTED, weight=500),
                ],
            ),
        ],
    )

    parts_card = card(
        name="PartBreakdownCard",
        gap=8,
        padding=14,
        children=[
            txt("PartBkTitle", "パート別正答率（計 69 / 90問）", size=13, color=TEXT_PRI, weight=700),
            accuracy_bar_row("AccP1", "Part 1（写真描写）", "3 / 3", 100, TEAL),
            accuracy_bar_row("AccP2", "Part 2（応答問題）", "7 / 9", 78, TEAL),
            accuracy_bar_row("AccP3", "Part 3（会話問題）", "13 / 18", 72, AMBER),
            accuracy_bar_row("AccP4", "Part 4（説明文）", "11 / 15", 73, AMBER),
            accuracy_bar_row("AccP5", "Part 5（短文穴埋め）", "10 / 12", 83, PRIMARY),
            accuracy_bar_row("AccP6", "Part 6（長文穴埋め）", "6 / 8", 75, PRIMARY),
            accuracy_bar_row("AccP7", "Part 7（読解問題）", "19 / 25", 76, PRIMARY),
        ],
    )

    body = frame(
        name="ResultBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=10,
        padding=[6, 16, 8, 16],
        children=[score_hero, lr_row, parts_card],
    )
    footer = sticky_footer([btn("GoReviewBtn", "解説・復習モードへ進む（誤答 21問）", solid(PRIMARY), ON_PRIMARY, glyph="book-open", height=50)])
    return screen_root("10_Exam_Result_Summary", "/result", X_STEP, Y_STEP * 2, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_11_review_detail() -> dict[str, Any]:
    topbar = top_app_bar(
        "復習・解説 (Q12 / 90)",
        subtitle="Part 3 · 会話（図表あり）",
        right_actions=[icon_btn("ReportRegenBtn", "refresh-cw", solid(SURFACE), BORDER, ROSE, size=48)],
    )

    filters = frame(
        name="ReviewFilterRow",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        gap=6,
        children=[
            pill("FltAllBtn", "すべて", SURFACE_ALT, TEXT_SEC, pad=[5, 10]),
            pill("FltWrongBtn", f"誤答のみ ({MOCK['wrong_count']})", PRIMARY, ON_PRIMARY, pad=[5, 10]),
            pill("FltFlagBtn", f"フラグ ({MOCK['flagged_count']})", AMBER_BG, AMBER, pad=[5, 10]),
            pill("FltPartBtn", "Part 3", SURFACE_ALT, TEXT_SEC, pad=[5, 10]),
        ],
    )

    player_card = card(
        name="ReviewAudioPlayer",
        gap=8,
        padding=10,
        fill=solid(PRIMARY_BG),
        border_color=PRIMARY_BORDER,
        children=[
            frame(
                name="PlRow",
                width="fill_container",
                height=48,
                layout="horizontal",
                gap=8,
                align="center",
                justify="space_between",
                children=[
                    icon_btn("RevPlayBtn", "play", solid(PRIMARY), None, ON_PRIMARY, size=48, radius=999),
                    frame(
                        name="PlTrackWrap",
                        width="fill_container",
                        height="fit_content",
                        layout="vertical",
                        gap=4,
                        children=[
                            frame(
                                name="PlTrack",
                                width="fill_container",
                                height=6,
                                layout="none",
                                radius=999,
                                fill=solid(SURFACE),
                                children=[rect("PlFill", 86, 6, solid(PRIMARY), radius=999, x=0, y=0)],
                            ),
                            num("PlTime", "00:14 / 00:36  ·  UK / US", size=12, color=PRIMARY_DARK, weight=600),
                        ],
                    ),
                    pill("RevSpdBtn", "1.0x", SURFACE, PRIMARY_DARK, border_color=PRIMARY_BORDER, pad=[6, 10], family=FONT_NUM),
                ],
            ),
        ],
    )

    qa_card = card(
        name="RevQuestionCard",
        gap=6,
        padding=12,
        children=[
            en("RevQText", "12. Look at the graphic. Which room will they reserve?", size=13, color=TEXT_PRI, weight=700),
            choice_row("RevAnsB", "B", "Room B (あなたの解答)", state="wrong", compact=True),
            choice_row("RevAnsC", "C", "Room C (正解)", state="correct", compact=True),
        ],
    )

    script_card = card(
        name="RevScriptCard",
        gap=6,
        padding=12,
        children=[
            frame(
                name="ScrHdr",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("ScrTitle", "スクリプト & 根拠箇所", size=13, color=TEXT_PRI, weight=700),
                    pill("ScrAcc", "UK / US", VIOLET_BG, VIOLET, pad=[2, 8], family=FONT_EN),
                ],
            ),
            frame(
                name="EvidenceQuoteBox",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=3,
                padding=8,
                radius=8,
                fill=solid(TEAL_BG),
                border=stroke(TEAL_BORDER, 1.0),
                children=[
                    en("EvEn", "Woman: Room B is under maintenance, so let's book the 12-seat room instead.", size=12, color=TEXT_PRI, weight=600),
                    txt("EvJa", "女性: B会議室は点検中なので、代わりに12席の部屋を予約しましょう。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
                ],
            ),
            txt("ExplTxt", "解説: 音声では部屋名を直接言わず「12席の部屋」と表現。図表の Seats=12 と照合し Room C が正解。Room B は点検中のため誤り。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
            frame(
                name="VocabRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=6,
                children=[
                    pill("Voc1", "maintenance 点検", SURFACE_ALT, TEXT_PRI, pad=[4, 8]),
                    pill("Voc2", "reserve 予約する", SURFACE_ALT, TEXT_PRI, pad=[4, 8]),
                ],
            ),
        ],
    )

    body = frame(
        name="ReviewBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=8,
        padding=[6, 14, 8, 14],
        children=[filters, player_card, qa_card, script_card],
    )
    footer = sticky_footer([
        frame(
            name="RevNavRow",
            width="fill_container",
            height=48,
            layout="horizontal",
            gap=10,
            children=[
                btn("RevPrevBtn", "前の問題", solid(SURFACE), TEXT_PRI, glyph="arrow-left", height=48, border_color=BORDER_BRIGHT, width=136),
                btn("RevNextBtn", "次の誤答へ", solid(PRIMARY), ON_PRIMARY, glyph="arrow-right", height=48, width="fill_container"),
            ],
        )
    ])
    return screen_root("11_Review_Detail_Listening", "/review/detail", X_STEP * 2, Y_STEP * 2, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_12_history() -> dict[str, Any]:
    topbar = top_app_bar(
        "学習履歴・スコア分析",
        subtitle="直近の成長と弱点パート",
        right_actions=[icon_btn("HistSetBtn", "settings", solid(SURFACE), BORDER, TEXT_PRI, size=48)],
    )

    trend_card = card(
        name="ScoreTrendCard",
        gap=8,
        padding=14,
        children=[
            frame(
                name="TrendTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("TrendTitle", "推定スコア推移（直近6回）", size=13, color=TEXT_PRI, weight=700),
                    pill("TrendDelta", "+130 点 UP", TEAL_BG, TEAL, pad=[3, 8], family=FONT_NUM),
                ],
            ),
            score_trend_chart(),
            frame(
                name="TrendLegend",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=14,
                children=[
                    pill("LegCurr", "推定スコア (765)", PRIMARY_BG, PRIMARY, pad=[2, 8]),
                    pill("LegTarget", "目標ライン (800)", TEAL_BG, TEAL, pad=[2, 8]),
                ],
            ),
        ],
    )

    weak_card = card(
        name="WeakPointCard",
        gap=8,
        padding=14,
        fill=solid(AMBER_BG),
        border_color=AMBER_BORDER,
        children=[
            frame(
                name="WeakTop",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt("WeakT", "最優先の弱点: Part 3 図表連携", size=13, color=TEXT_PRI, weight=700),
                    num("WeakPct", "正答率 72%", size=12, color=AMBER, weight=800),
                ],
            ),
            btn("WeakDrillBtn", "Part 3 集中演習（3セット）を開始", solid(AMBER), ON_PRIMARY, glyph="headphones", height=48, size=13),
        ],
    )

    def hist_row(hid: str, date_lbl: str, mode_lbl: str, score_lbl: str, detail_lbl: str) -> dict[str, Any]:
        return frame(
            name=hid,
            width="fill_container",
            height=58,
            layout="horizontal",
            padding=[0, 12],
            align="center",
            justify="space_between",
            radius=12,
            fill=solid(SURFACE),
            border=stroke(BORDER, 1.2),
            children=[
                frame(
                    name=f"{hid}_L",
                    width="fill_container",
                    height="fit_content",
                    layout="vertical",
                    gap=2,
                    children=[
                        txt(f"{hid}_M", f"{date_lbl} · {mode_lbl}", size=13, color=TEXT_PRI, weight=700),
                        txt(f"{hid}_D", detail_lbl, size=12, color=TEXT_MUTED),
                    ],
                ),
                frame(
                    name=f"{hid}_R",
                    width="fit_content",
                    height="fit_content",
                    layout="horizontal",
                    gap=6,
                    align="center",
                    children=[
                        num(f"{hid}_S", score_lbl, size=15, color=PRIMARY_DARK, weight=800),
                        icon(f"{hid}_Chv", "chevron-right", 16, TEXT_MUTED),
                    ],
                ),
            ],
        )

    past_list = frame(
        name="PastSessionsList",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=8,
        children=[
            txt("PastHdr", "過去の模試・演習履歴", size=13, color=TEXT_PRI, weight=700),
            hist_row("HistItem1Btn", "11/28", "IP模試 #6", "765 点", "L 395 / R 370 · 69/90問"),
            hist_row("HistItem2Btn", "11/22", "IP模試 #5", "740 点", "L 380 / R 360 · 66/90問"),
            hist_row("HistItem3Btn", "11/15", "IP模試 #4", "720 点", "L 375 / R 345 · 64/90問"),
        ],
    )

    body = frame(
        name="HistoryBody",
        width="fill_container",
        height="fill_container",
        layout="vertical",
        gap=12,
        padding=[8, 16, 10, 16],
        children=[trend_card, weak_card, past_list],
    )
    return screen_root("12_History_Analytics", "/history", X_STEP * 3, Y_STEP * 2, [android_status_bar(), topbar, body, android_gesture_bar()])


EMOJI_RE = re.compile(r"[\U0001F300-\U0001FAFF\u2600-\u27BF]")


def verify_domain_truth() -> None:
    """Assert TOEIC IP 90-question math and reconciled mock metrics across screens."""
    assert MOCK["l_u1_total"] + MOCK["l_u2_total"] == MOCK["l_total_q"] == 45
    assert MOCK["r_u1_total"] + MOCK["r_u2_total"] == MOCK["r_total_q"] == 45
    assert MOCK["l_total_q"] + MOCK["r_total_q"] == MOCK["total_q"] == 90
    assert (
        MOCK["l_u1_correct"] + MOCK["l_u2_correct"] + MOCK["r_u1_correct"] + MOCK["r_u2_correct"]
        == MOCK["total_correct"]
    )
    assert MOCK["total_q"] - MOCK["total_correct"] == MOCK["wrong_count"]
    assert MOCK["l_score"] + MOCK["r_score"] == MOCK["total_score"]
    # Part totals in Result screen: L(3+7+13+11=34) + R(10+6+19=35) = 69
    assert (3 + 7 + 13 + 11) == (MOCK["l_u1_correct"] + MOCK["l_u2_correct"])
    assert (10 + 6 + 19) == (MOCK["r_u1_correct"] + MOCK["r_u2_correct"])


def audit_doc(doc: dict[str, Any]) -> None:
    """Validate viewport sizes, min font >= 12, touch targets >= 48px, uniform strokes, and zero emojis."""
    verify_domain_truth()
    issues: list[str] = []
    screens = doc["children"]
    assert len(screens) == 12, f"Expected 12 screens, got {len(screens)}"
    interactive_re = re.compile(r"(Btn|RowBtn|StrikeBtn)$")

    def walk(node: dict[str, Any], root_name: str) -> None:
        t, nm = node.get("type"), node.get("name", "")
        if t == "text":
            fs, cnt = node.get("fontSize", 0), node.get("content", "")
            if fs < 12:
                issues.append(f"{root_name}/{nm}: fontSize {fs} < 12")
            if EMOJI_RE.search(cnt):
                issues.append(f"{root_name}/{nm}: emoji in '{cnt}'")
        st = node.get("stroke")
        if isinstance(st, dict) and not isinstance(st.get("thickness"), (int, float)):
            issues.append(f"{root_name}/{nm}: non-uniform stroke")
        if t == "frame" and interactive_re.search(nm):
            h, w = node.get("height"), node.get("width")
            if isinstance(h, (int, float)) and h < 48:
                issues.append(f"{root_name}/{nm}: height {h} < 48")
            if isinstance(w, (int, float)) and w < 48:
                issues.append(f"{root_name}/{nm}: width {w} < 48")
        for child in node.get("children", []):
            walk(child, root_name)

    for s in screens:
        if s["width"] != W or s["height"] != H:
            issues.append(f"{s['name']}: size != {W}x{H}")
        walk(s, s["name"])

    if issues:
        raise AssertionError("Design audit failed:\n  - " + "\n  - ".join(issues))
    print(f"Design audit PASSED: 12 screens ({W}x{H}), reconciled 90-question IP math, minFont>=12, touch>=48px.")


def main() -> None:
    photo_uri = load_photo_b64()
    screens = [
        build_01_home(),
        build_02_settings(),
        build_03_loading(),
        build_04_listening_part1(photo_uri),
        build_05_listening_part3_graphic(),
        build_06_cat_bridge(),
        build_07_reading_part5(),
        build_08_reading_part7(),
        build_09_question_grid(),
        build_10_result_summary(),
        build_11_review_detail(),
        build_12_history(),
    ]
    design_md = (
        "# LinguaMock IP — Android UI Architecture (v1)\n\n"
        "- Canvas: `412x915` Android Edge-to-Edge viewport across 12 specification screens.\n"
        "- Theme: Daylight Academic & Exam-Focus Paper UI (`#F8FAFC` bg, `#FFFFFF` cards, `#1D4ED8` cobalt primary, `#059669` teal, `#D97706` amber, `#E11D48` rose).\n"
        "- TOEIC IP Online (CAT) Flow: L Unit 1 (25) -> CAT Bridge -> L Unit 2 (20) -> R Unit 1 (25, 23m) -> R Unit 2 (20, 14m) -> Result & Bilingual Review.\n"
        "- Graphics: Part 3/4 visual graphics rendered as native Compose tables (`P3ScheduleTable`), Part 1 photos via Gemini Image or bundled fallback.\n"
    )
    doc = {
        "version": "1.0.0",
        "name": "linguamock_ip",
        "designMd": {"raw": design_md, "projectName": "LinguaMock IP", "visualTheme": design_md},
        "children": screens,
    }
    audit_doc(doc)
    with open(OUT_OP, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
    print(f"Wrote {OUT_OP} ({os.path.getsize(OUT_OP):,} bytes)")


if __name__ == "__main__":
    main()
