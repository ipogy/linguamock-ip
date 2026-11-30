"""Shared OpenPencil design tokens, primitives, and chart/table helpers for LinguaMock IP."""

import base64
import os
from typing import Any

OUT_OP = r"c:\Users\sghar\Documents\apps\linguamock-jp\design\linguamock_ip.op"
PART1_PHOTO = r"c:\Users\sghar\Documents\apps\linguamock-jp\design\assets\part1_sample_photo.jpg"

W = 412
H = 915
X_STEP = W + 40
Y_STEP = H + 60

# Daylight Academic & Exam-Focus Palette (Material 3 compatible)
BG = "#F8FAFC"
SURFACE = "#FFFFFF"
SURFACE_ALT = "#F1F5F9"
SURFACE_DEEP = "#FFFFFF"
BORDER = "#E2E8F0"
BORDER_BRIGHT = "#CBD5E1"

TEXT_PRI = "#0F172A"
TEXT_SEC = "#334155"
TEXT_MUTED = "#475569"

PRIMARY = "#1D4ED8"
PRIMARY_DARK = "#1E3A8A"
PRIMARY_DEEP = "#172554"
PRIMARY_BG = "#EFF6FF"
PRIMARY_BORDER = "#93C5FD"
ON_PRIMARY = "#FFFFFF"

TEAL = "#047857"
TEAL_BAR = "#059669"
TEAL_BG = "#ECFDF5"
TEAL_BORDER = "#6EE7B7"
ON_TEAL = "#FFFFFF"

AMBER = "#B45309"
AMBER_BAR = "#D97706"
AMBER_BG = "#FFFBEB"
AMBER_BORDER = "#FCD34D"

ROSE = "#BE123C"
ROSE_BG = "#FFF1F2"
ROSE_BORDER = "#FDA4AF"

VIOLET = "#6D28D9"
VIOLET_BG = "#F5F3FF"
VIOLET_BORDER = "#C4B5FD"

FONT_JP = "Noto Sans JP"
FONT_EN = "Inter"
FONT_NUM = "DM Mono"

# Single Source of Truth Metrics (Reconciled across all 12 screens)
MOCK: dict[str, Any] = {
    "total_q": 90,
    "l_total_q": 45,
    "r_total_q": 45,
    "l_u1_total": 25,
    "l_u2_total": 20,
    "r_u1_total": 25,
    "r_u2_total": 20,
    "l_u1_correct": 19,
    "l_u2_correct": 15,
    "r_u1_correct": 18,
    "r_u2_correct": 17,
    "total_correct": 69,
    "l_score": 395,
    "r_score": 370,
    "total_score": 765,
    "band_low": 730,
    "band_high": 800,
    "target_score": 800,
    "wrong_count": 21,
    "flagged_count": 5,
    "cache_mb": 142,
    "cache_max_mb": 500,
}

_id_counter = 0


def nid(prefix: str = "n") -> str:
    """Return a deterministic unique node ID."""
    global _id_counter
    _id_counter += 1
    return f"{prefix}{_id_counter}"


def solid(color: str) -> list[dict[str, Any]]:
    return [{"type": "solid", "color": color}]


def lin_grad(angle: float, stops: list[tuple[float, str]]) -> list[dict[str, Any]]:
    return [
        {
            "type": "linear_gradient",
            "angle": float(angle),
            "stops": [{"offset": float(o), "color": c} for o, c in stops],
        }
    ]


def stroke(color: str, thickness: float = 1.2) -> dict[str, Any]:
    return {"thickness": float(thickness), "align": "inside", "fill": solid(color)}


def frame(
    name: str,
    width: Any = "fill_container",
    height: Any = "fit_content",
    layout: str = "vertical",
    gap: float = 0,
    padding: Any = 0,
    fill: Any = None,
    border: dict[str, Any] | None = None,
    radius: float = 0,
    align: str = "start",
    justify: str = "start",
    clip: bool = False,
    children: list[dict[str, Any]] | None = None,
    x: float | None = None,
    y: float | None = None,
    role: str | None = None,
    screen: str | None = None,
    opacity: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "frame",
        "id": nid("f"),
        "name": name,
        "width": width,
        "height": height,
        "layout": layout,
        "gap": gap,
        "padding": padding,
        "alignItems": align,
        "justifyContent": justify,
        "fill": fill if fill is not None else [],
        "children": children or [],
    }
    if border is not None:
        node["stroke"] = border
    if radius:
        node["cornerRadius"] = radius
    if clip:
        node["clipContent"] = True
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    if role is not None:
        node["role"] = role
    if screen is not None:
        node["screen"] = screen
    if opacity is not None:
        node["opacity"] = float(opacity)
    return node


def rect(
    name: str,
    width: Any,
    height: Any,
    fill: Any,
    radius: float = 0,
    border: dict[str, Any] | None = None,
    x: float | None = None,
    y: float | None = None,
    opacity: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "rectangle",
        "id": nid("r"),
        "name": name,
        "width": width,
        "height": height,
        "fill": fill,
    }
    if radius:
        node["cornerRadius"] = radius
    if border is not None:
        node["stroke"] = border
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    if opacity is not None:
        node["opacity"] = float(opacity)
    return node


def ellipse(
    name: str,
    width: float,
    height: float,
    fill: Any,
    border: dict[str, Any] | None = None,
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "ellipse",
        "id": nid("e"),
        "name": name,
        "width": width,
        "height": height,
        "fill": fill,
    }
    if border is not None:
        node["stroke"] = border
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def path(
    name: str,
    d: str,
    width: float,
    height: float,
    stroke_color: str | None = None,
    stroke_width: float = 2.0,
    fill_color: str | None = None,
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "path",
        "id": nid("p"),
        "name": name,
        "d": d,
        "width": float(width),
        "height": float(height),
        "fill": solid(fill_color) if fill_color else [],
    }
    if stroke_color:
        node["stroke"] = {"thickness": float(stroke_width), "fill": solid(stroke_color)}
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def txt(
    name: str,
    content: str,
    size: float = 13,
    color: str = TEXT_PRI,
    weight: int = 500,
    family: str = FONT_JP,
    width: Any = "fit_content",
    growth: str = "auto",
    align: str = "left",
    line_height: float = 1.35,
    x: float | None = None,
    y: float | None = None,
    letter_spacing: float = 0,
) -> dict[str, Any]:
    assert size >= 12, f"Font size {size} < 12 on {name}: {content}"
    node: dict[str, Any] = {
        "type": "text",
        "id": nid("t"),
        "name": name,
        "content": str(content),
        "fontFamily": family,
        "fontSize": float(size),
        "fontWeight": int(weight),
        "lineHeight": float(line_height),
        "letterSpacing": float(letter_spacing),
        "textAlign": align,
        "textGrowth": growth,
        "width": width,
        "fill": solid(color),
    }
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def en(
    name: str,
    content: str,
    size: float = 14,
    color: str = TEXT_PRI,
    weight: int = 500,
    width: Any = "fill_container",
    growth: str = "fixed-width",
    align: str = "left",
    line_height: float = 1.42,
) -> dict[str, Any]:
    """English passage/question text using Inter font with fixed-width wrap."""
    return txt(
        name=name,
        content=content,
        size=size,
        color=color,
        weight=weight,
        family=FONT_EN,
        width=width,
        growth=growth,
        align=align,
        line_height=line_height,
    )


def num(
    name: str,
    content: str,
    size: float = 14,
    color: str = TEXT_PRI,
    weight: int = 700,
    align: str = "left",
    width: Any = "fit_content",
    growth: str = "auto",
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    return txt(
        name=name,
        content=content,
        size=size,
        color=color,
        weight=weight,
        family=FONT_NUM,
        width=width,
        growth=growth,
        align=align,
        line_height=1.18,
        x=x,
        y=y,
    )


def icon(
    name: str,
    glyph: str,
    size: float = 20,
    color: str = TEXT_PRI,
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "icon_font",
        "id": nid("i"),
        "name": name,
        "iconFontName": glyph,
        "iconFontFamily": "lucide",
        "width": float(size),
        "height": float(size),
        "fill": solid(color),
    }
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def icon_btn(
    name: str,
    glyph: str,
    bg: Any = None,
    border_color: str | None = BORDER,
    icon_color: str = TEXT_PRI,
    size: float = 48,
    icon_size: float = 20,
    radius: float = 12,
) -> dict[str, Any]:
    return frame(
        name=name,
        width=size,
        height=size,
        layout="horizontal",
        align="center",
        justify="center",
        radius=radius,
        fill=bg if bg is not None else solid(SURFACE),
        border=stroke(border_color, 1.2) if border_color else None,
        children=[icon(f"{name}_ic", glyph, icon_size, icon_color)],
    )


def pill(
    name: str,
    label: str,
    bg: str,
    fg: str,
    glyph: str | None = None,
    border_color: str | None = None,
    size: float = 12,
    pad: list[int] | None = None,
    height: Any = "fit_content",
    radius: float = 999,
    family: str = FONT_JP,
) -> dict[str, Any]:
    kids = []
    if glyph:
        kids.append(icon(f"{name}_ic", glyph, 14, fg))
    kids.append(txt(f"{name}_lbl", label, size=size, color=fg, weight=700, family=family))
    return frame(
        name=name,
        width="fit_content",
        height=height,
        layout="horizontal",
        gap=5,
        padding=pad or [3, 10],
        align="center",
        justify="center",
        radius=radius,
        fill=solid(bg),
        border=stroke(border_color, 1.2) if border_color else None,
        children=kids,
    )


def btn(
    name: str,
    label: str,
    bg: Any,
    fg: str,
    glyph: str | None = None,
    height: float = 50,
    width: Any = "fill_container",
    radius: float = 14,
    border_color: str | None = None,
    size: float = 14,
    weight: int = 700,
) -> dict[str, Any]:
    kids = []
    if glyph:
        kids.append(icon(f"{name}_ic", glyph, 18, fg))
    kids.append(txt(f"{name}_txt", label, size=size, color=fg, weight=weight, align="center"))
    return frame(
        name=name,
        width=width,
        height=height,
        layout="horizontal",
        gap=8,
        padding=[0, 14],
        align="center",
        justify="center",
        radius=radius,
        fill=bg,
        border=stroke(border_color, 1.4) if border_color else None,
        children=kids,
    )


def card(
    name: str,
    children: list[dict[str, Any]],
    gap: float = 10,
    padding: Any = 14,
    radius: float = 16,
    fill: Any = None,
    border_color: str = BORDER,
    border_width: float = 1.2,
) -> dict[str, Any]:
    return frame(
        name=name,
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=gap,
        padding=padding,
        radius=radius,
        fill=fill if fill is not None else solid(SURFACE),
        border=stroke(border_color, border_width),
        children=children,
    )


def android_status_bar(bg: Any = None, dark_content: bool = True) -> dict[str, Any]:
    """Android 32px status bar with x=186..226 center punch-hole safe zone."""
    fg = "#1E293B" if dark_content else "#F8FAFC"
    muted = "#64748B" if dark_content else "#CBD5E1"
    signal_bars = frame(
        name="AndroidSignalBars",
        width=18,
        height=12,
        layout="horizontal",
        gap=2,
        align="end",
        justify="center",
        children=[
            rect("sb1", 3, 4, solid(fg), 1),
            rect("sb2", 3, 6, solid(fg), 1),
            rect("sb3", 3, 9, solid(fg), 1),
            rect("sb4", 3, 12, solid(fg), 1),
        ],
    )
    battery = frame(
        name="AndroidBattery",
        width=24,
        height=12,
        layout="horizontal",
        gap=1,
        align="center",
        children=[
            frame(
                name="BatShell",
                width=20,
                height=12,
                layout="horizontal",
                padding=[2, 2],
                align="center",
                radius=3,
                border=stroke(muted, 1.2),
                children=[rect("BatFill", 13, 8, solid(TEAL), 1)],
            ),
            rect("BatCap", 2, 6, solid(muted), 1),
        ],
    )
    return frame(
        name="AndroidStatusBar",
        width="fill_container",
        height=32,
        layout="horizontal",
        padding=[0, 18],
        align="center",
        justify="space_between",
        fill=bg if bg is not None else solid(BG),
        children=[
            num("SysTime", "13:55", size=13, color=fg, weight=600),
            frame("CenterPunchHoleSafeZone", width=40, height=12, layout="horizontal"),
            frame(
                name="StatusRight",
                width="fit_content",
                height="fit_content",
                layout="horizontal",
                gap=8,
                align="center",
                children=[
                    num("Net5G", "5G", size=12, color=muted, weight=700),
                    signal_bars,
                    icon("SysWifi", "wifi", 14, fg),
                    battery,
                    num("BatPct", "88%", size=12, color=muted, weight=600),
                ],
            ),
        ],
    )


def android_gesture_bar(bg: Any = None) -> dict[str, Any]:
    return frame(
        name="AndroidGestureBar",
        width="fill_container",
        height=24,
        layout="horizontal",
        align="center",
        justify="center",
        fill=bg if bg is not None else solid(BG),
        children=[rect("GestureHandle", 112, 4, solid("#94A3B8"), 2)],
    )


def top_app_bar(
    title: str,
    subtitle: str | None = None,
    back_btn: bool = True,
    right_actions: list[dict[str, Any]] | None = None,
    bg: str = BG,
) -> dict[str, Any]:
    kids: list[dict[str, Any]] = []
    if back_btn:
        back = icon_btn("NavBackBtn", "arrow-left", solid(SURFACE), BORDER, TEXT_PRI, size=48)
        back["events"] = {"onTap": [{"pop": None}]}
        kids.append(back)
    mid_kids = [txt("TopTitle", title, size=16, color=TEXT_PRI, weight=700)]
    if subtitle:
        mid_kids.append(txt("TopSub", subtitle, size=12, color=TEXT_MUTED, weight=500))
    kids.append(
        frame(
            name="TopTitleWrap",
            width="fill_container",
            height="fit_content",
            layout="vertical",
            gap=1,
            align="start",
            children=mid_kids,
        )
    )
    if right_actions:
        kids.append(
            frame(
                name="TopRightWrap",
                width="fit_content",
                height=48,
                layout="horizontal",
                gap=8,
                align="center",
                children=right_actions,
            )
        )
    return frame(
        name="TopAppBar",
        width="fill_container",
        height=56,
        layout="horizontal",
        gap=10,
        padding=[0, 14],
        align="center",
        justify="space_between",
        fill=solid(bg),
        children=kids,
    )


def sticky_footer(children: list[dict[str, Any]], bg: str = SURFACE_DEEP) -> dict[str, Any]:
    return frame(
        name="StickyFooter",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=0,
        padding=0,
        fill=solid(bg),
        children=[
            rect("StickyFooterDivider", "fill_container", 1, solid(BORDER)),
            frame(
                name="StickyFooterPad",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=8,
                padding=[10, 16, 10, 16],
                children=children,
            ),
        ],
    )


def screen_root(
    name: str,
    route: str,
    x_pos: float,
    y_pos: float,
    children: list[dict[str, Any]],
    bg: str = BG,
) -> dict[str, Any]:
    return frame(
        name=name,
        width=W,
        height=H,
        layout="vertical",
        gap=0,
        padding=0,
        fill=solid(bg),
        clip=True,
        x=x_pos,
        y=y_pos,
        screen=route,
        children=children,
    )


def choice_row(
    prefix: str,
    label: str,
    text_en: str | None = None,
    state: str = "default",
    show_strike_btn: bool = False,
    compact: bool = False,
) -> dict[str, Any]:
    """Render an A/B/C/D answer option with 48px+ touch target and optional strike-out button."""
    if state == "selected":
        bg, brd, bcol, tcol, pfx_bg, pfx_fg = PRIMARY_BG, PRIMARY, 1.8, PRIMARY_DARK, PRIMARY, ON_PRIMARY
    elif state == "correct":
        bg, brd, bcol, tcol, pfx_bg, pfx_fg = TEAL_BG, TEAL, 1.8, TEXT_PRI, TEAL, ON_TEAL
    elif state == "wrong":
        bg, brd, bcol, tcol, pfx_bg, pfx_fg = ROSE_BG, ROSE, 1.8, ROSE, ROSE, ON_PRIMARY
    elif state == "eliminated":
        bg, brd, bcol, tcol, pfx_bg, pfx_fg = SURFACE_ALT, BORDER, 1.0, TEXT_MUTED, BORDER_BRIGHT, TEXT_MUTED
    else:
        bg, brd, bcol, tcol, pfx_bg, pfx_fg = SURFACE, BORDER, 1.2, TEXT_PRI, SURFACE_ALT, TEXT_SEC

    badge = frame(
        name=f"{prefix}_Badge",
        width=30 if not compact else 26,
        height=30 if not compact else 26,
        layout="horizontal",
        align="center",
        justify="center",
        radius=999,
        fill=solid(pfx_bg),
        children=[num(f"{prefix}_Lbl", label, size=13, color=pfx_fg, weight=700, align="center")],
    )
    kids: list[dict[str, Any]] = [badge]
    if text_en is not None:
        kids.append(
            en(
                f"{prefix}_Txt",
                text_en,
                size=13 if compact else 14,
                color=tcol,
                weight=600 if state == "selected" else 500,
                line_height=1.32,
            )
        )
    else:
        kids.append(
            txt(
                f"{prefix}_MarkTxt",
                f"選択肢 ({label}) をマーク",
                size=14,
                color=tcol,
                weight=600 if state == "selected" else 500,
                width="fill_container",
                growth="fixed-width",
            )
        )
    if show_strike_btn:
        kids.append(
            icon_btn(
                f"{prefix}_StrikeBtn",
                "x" if state != "eliminated" else "rotate-ccw",
                solid(SURFACE_ALT),
                BORDER,
                TEXT_MUTED,
                size=48 if not compact else 48,
                icon_size=15,
                radius=10,
            )
        )

    return frame(
        name=f"{prefix}_RowBtn",
        width="fill_container",
        height="fit_content" if text_en and len(text_en) > 36 else (48 if compact else 52),
        layout="horizontal",
        gap=10,
        padding=[6, 10] if show_strike_btn else [8, 12],
        align="center",
        radius=12,
        fill=solid(bg),
        border=stroke(brd, bcol),
        opacity=0.68 if state == "eliminated" else None,
        children=kids,
    )


def compose_table_card(
    name: str,
    title: str,
    subtitle: str,
    headers: list[str],
    rows: list[list[str]],
) -> dict[str, Any]:
    """Native Compose-style crisp table card for Part 3/4 graphic questions and Part 7 invoices."""
    hdr_cells = [
        txt(f"{name}_H{i}", h, size=12, color=TEXT_SEC, weight=700, family=FONT_EN, width="fill_container", growth="fixed-width")
        for i, h in enumerate(headers)
    ]
    tbl_rows = [
        frame(
            name=f"{name}_HdrRow",
            width="fill_container",
            height="fit_content",
            layout="horizontal",
            gap=8,
            padding=[6, 10],
            fill=solid(SURFACE_ALT),
            children=hdr_cells,
        )
    ]
    for r_idx, row in enumerate(rows):
        cells = [
            txt(
                f"{name}_R{r_idx}C{c_idx}",
                val,
                size=12,
                color=TEXT_PRI if c_idx == 0 else TEXT_SEC,
                weight=600 if c_idx == 0 else 500,
                family=FONT_EN,
                width="fill_container",
                growth="fixed-width",
            )
            for c_idx, val in enumerate(row)
        ]
        tbl_rows.append(
            frame(
                name=f"{name}_Row{r_idx}",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                gap=8,
                padding=[6, 10],
                fill=solid(SURFACE if r_idx % 2 == 0 else "#FAFCFF"),
                border=stroke(BORDER, 0.8),
                children=cells,
            )
        )
    return card(
        name=name,
        gap=6,
        padding=10,
        radius=12,
        border_color=PRIMARY_BORDER,
        children=[
            frame(
                name=f"{name}_TitleRow",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    en(f"{name}_Title", title, size=13, color=PRIMARY_DARK, weight=700, width="fit_content", growth="auto"),
                    pill(f"{name}_Badge", subtitle, PRIMARY_BG, PRIMARY, pad=[2, 8], family=FONT_EN),
                ],
            ),
            frame(
                name=f"{name}_Grid",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=0,
                radius=8,
                clip=True,
                border=stroke(BORDER, 1.0),
                children=tbl_rows,
            ),
        ],
    )


def accuracy_bar_row(name: str, part_label: str, detail: str, pct: int, color: str) -> dict[str, Any]:
    bar_w = 352.0
    fill_w = max(8.0, round(bar_w * pct / 100.0, 1))
    return frame(
        name=name,
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=4,
        children=[
            frame(
                name=f"{name}_Top",
                width="fill_container",
                height="fit_content",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    txt(f"{name}_Lbl", part_label, size=12, color=TEXT_PRI, weight=600),
                    num(f"{name}_Pct", f"{detail} ({pct}%)", size=12, color=color, weight=700),
                ],
            ),
            frame(
                name=f"{name}_Track",
                width="fill_container",
                height=8,
                layout="none",
                radius=999,
                fill=solid(SURFACE_ALT),
                children=[rect(f"{name}_Fill", fill_w, 8, solid(color), radius=999, x=0, y=0)],
            ),
        ],
    )


def score_trend_chart(name: str = "ScoreTrendChart") -> dict[str, Any]:
    """Equal-interval Y-axis chart (500 / 700 / 900) ending at current 765."""
    # Plot box x=14..300 (w=286), y=14..102 (h=88) -> 500 at y=102, 700 at y=58, 900 at y=14
    def sy(score: int) -> float:
        return round(102.0 - ((score - 500.0) / 400.0) * 88.0, 1)

    pts = [(20.0, sy(635)), (76.0, sy(670)), (132.0, sy(695)), (188.0, sy(720)), (244.0, sy(740)), (294.0, sy(765))]
    min_x, max_x = min(p[0] for p in pts), max(p[0] for p in pts)
    min_y, max_y = min(p[1] for p in pts), max(p[1] for p in pts)
    d = "M " + " L ".join(f"{px - min_x:.1f} {py - min_y:.1f}" for px, py in pts)

    layers: list[dict[str, Any]] = [
        rect("Grid900", 286, 1, solid(BORDER), x=14, y=14),
        num("Y900", "900", size=12, color=TEXT_MUTED, x=308, y=6),
        rect("Grid700", 286, 1, solid(BORDER), x=14, y=58),
        num("Y700", "700", size=12, color=TEXT_MUTED, x=308, y=50),
        rect("Grid500", 286, 1, solid(BORDER), x=14, y=102),
        num("Y500", "500", size=12, color=TEXT_MUTED, x=308, y=94),
        rect("TargetLine", 286, 1.5, solid(TEAL_BORDER), x=14, y=sy(800)),
        path("ScoreLine", d, max_x - min_x, max(4.0, max_y - min_y), PRIMARY, 2.8, x=min_x, y=min_y),
    ]
    for i, (px, py) in enumerate(pts):
        is_last = i == len(pts) - 1
        layers.append(
            ellipse(
                f"Pt_{i}",
                10 if is_last else 7,
                10 if is_last else 7,
                solid(PRIMARY if is_last else SURFACE),
                stroke(PRIMARY, 2.0),
                x=px - (5 if is_last else 3.5),
                y=py - (5 if is_last else 3.5),
            )
        )
    x_labels = [("10/18", 12), ("11/02", 120), ("11/15", 216), ("11/28", 272)]
    for lbl, lx in x_labels:
        layers.append(num(f"XL_{lbl}", lbl, size=12, color=TEXT_MUTED, x=lx, y=114))

    return frame(name, role="chart", width="fill_container", height=136, layout="none", fill=solid(SURFACE_ALT), radius=12, children=layers)


def load_photo_b64(image_path: str = PART1_PHOTO) -> str | None:
    if not os.path.exists(image_path):
        return None
    mime = "image/png" if image_path.lower().endswith(".png") else "image/jpeg"
    with open(image_path, "rb") as f:
        return f"data:{mime};base64," + base64.b64encode(f.read()).decode("ascii")
