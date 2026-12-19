# Sinh trang xem trước bộ icon kiểu nét + điểm nhấn (line duotone) cho app, để chụp lên Figma.
# Lưới 32x32, nét 2.2 bo tròn màu xanh đậm; mảng nhấn xanh lá hoặc xanh nhạt.
# Chỉ dùng path, nét và tô phẳng -> chuyển sang ImageVector/VectorDrawable được.
import pathlib

HERE = pathlib.Path(__file__).parent

LIGHT = dict(ink="#1D3FBF", green="#22C55E", sky="#BFD7FF", tile="#FFFFFF", page="#F4F6FB", card="#FFFFFF",
             text="#121826", muted="#5B6475", border="#EDF1F7")
DARK = dict(ink="#8AB4FF", green="#4ADE80", sky="#27406F", tile="#1F2430", page="#0E1117", card="#181C24",
            text="#EEF1F7", muted="#9AA4B5", border="#2A303C")


def rr(x, y, w, h, r):
    return (f"M{x+r} {y}h{w-2*r}a{r} {r} 0 0 1 {r} {r}v{h-2*r}a{r} {r} 0 0 1 -{r} {r}"
            f"h-{w-2*r}a{r} {r} 0 0 1 -{r} -{r}v-{h-2*r}a{r} {r} 0 0 1 {r} -{r}z")


def circ(cx, cy, r):
    return f"M{cx-r} {cy}a{r} {r} 0 1 0 {2*r} 0a{r} {r} 0 1 0 -{2*r} 0z"


# Phần tử: ("s", d) nét xanh đậm | ("g", d) nét xanh lá | ("G", d) mảng xanh lá
#          ("K", d) mảng xanh nhạt (vẽ trước nét) | ("I", d) mảng xanh đậm (chấm nhỏ)
def gear():
    import math
    teeth = []
    for k in range(8):
        a = math.radians(k * 45)
        teeth.append(f"M{16+8*math.cos(a):.2f} {16+8*math.sin(a):.2f}L{16+10.6*math.cos(a):.2f} {16+10.6*math.sin(a):.2f}")
    return [("S4", "".join(teeth)), ("K", circ(16, 16, 8.2)), ("s", circ(16, 16, 8.2)), ("G", circ(16, 16, 3.4))]


ICONS = [
    # ---- Danh mục ----
    ("restaurant", "Ăn uống", "cat", [
        ("g", "M18.5 4l-2.5 8.5M23 5l-4 7.5"),
        ("G", "M8.5 15a7.5 4.5 0 0 1 15 0z"),
        ("s", "M5 15h22c0 6.2-4.9 10.5-11 10.5S5 21.2 5 15z"), ("s", "M12 28h8")]),
    ("directions_car", "Di chuyển", "cat", [
        ("K", "M9.5 14l2.3-4.6a2 2 0 0 1 1.8-1.1h4.8a2 2 0 0 1 1.8 1.1l2.3 4.6z"),
        ("s", "M9 14l2.5-5a2 2 0 0 1 1.8-1.1h5.4a2 2 0 0 1 1.8 1.1L23 14"),
        ("s", "M5 22v-5a3 3 0 0 1 3-3h16a3 3 0 0 1 3 3v5"), ("s", "M5 22h22"),
        ("G", circ(10.5, 23, 2.8)), ("G", circ(21.5, 23, 2.8)), ("I", circ(8.5, 18, 1.1))]),
    ("shopping_bag", "Mua sắm", "cat", [
        ("K", "M8 12h16l-1.2 12.5a2 2 0 0 1-2 1.8H11.2a2 2 0 0 1-2-1.8z"),
        ("s", "M7 11h18l-1.3 14a2 2 0 0 1-2 1.8H10.3a2 2 0 0 1-2-1.8z"),
        ("s", "M12 14V9a4 4 0 0 1 8 0v5"), ("G", circ(16, 20, 2.6))]),
    ("bolt", "Hóa đơn", "cat", [
        ("s", rr(6, 4, 20, 24, 3)), ("G", "M17.5 8l-6 9h4.5l-1.5 7 6-9.5h-4.5z"),
        ("s", "M10 8h2")]),
    ("local_hospital", "Sức khỏe", "cat", [
        ("K", "M16 26.5C7 21 5 15.6 6 12.3c1.1-4 6.4-5.4 10-1.4 3.6-4 8.9-2.6 10 1.4 1 3.3-1 8.7-10 14.2z"),
        ("s", "M16 27C6 21 4 15.5 5 12c1.2-4.5 7-6 11-1.6 4-4.4 9.8-2.9 11 1.6 1 3.5-1 9-11 15z"),
        ("g", "M16 13.5v7M12.5 17h7")]),
    ("menu_book", "Giáo dục", "cat", [
        ("K", "M16 9c3-2 7-2.5 11-2v17c-4-.5-8 0-11 2z"),
        ("s", "M16 9c-3-2-7-2.5-11-2v17c4-.5 8 0 11 2 3-2 7-2.5 11-2V7c-4-.5-8 0-11 2z"), ("s", "M16 9v17"),
        ("g", "M8.5 12.5h4M8.5 16.5h4")]),
    ("payments", "Lương", "cat", [
        ("s", "M8 6.5h18a2.5 2.5 0 0 1 2.5 2.5v11"),
        ("K", rr(4, 10, 21, 15, 3)), ("s", rr(4, 10, 21, 15, 3)),
        ("G", circ(14.5, 17.5, 3.6)), ("I", circ(8, 14, 1.1)), ("I", circ(21, 21, 1.1))]),
    ("card_giftcard", "Quà tặng", "cat", [
        ("K", rr(4, 10.5, 24, 5.5, 2)),
        ("s", "M6 16v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-9"), ("s", rr(4, 10.5, 24, 5.5, 2)),
        ("g", "M16 10.5V27"),
        ("s", "M16 10.5c-1.5-4.5-6.5-5-6.5-2.3 0 2.3 3.6 2.3 6.5 2.3 2.9 0 6.5 0 6.5-2.3 0-2.7-5-2.2-6.5 2.3")]),
    ("swap_horiz", "Chuyển khoản", "cat", [
        ("s", "M6 11h19M20.5 6.5L25 11l-4.5 4.5"),
        ("g", "M26 21H7M11.5 16.5L7 21l4.5 4.5")]),
    # ---- Ví ----
    ("payments_cash", "Tiền mặt", "wallet", [
        ("K", rr(3.5, 8.5, 25, 15, 3)), ("s", rr(3, 8, 26, 16, 3)),
        ("G", circ(16, 16, 4)), ("I", circ(7.5, 12, 1.1)), ("I", circ(24.5, 20, 1.1))]),
    ("account_balance", "Ngân hàng", "wallet", [
        ("K", "M5 12L16 5.6 27 12z"), ("s", "M4 12.5L16 5l12 7.5z"),
        ("s", "M8 16v7M13 16v7M19 16v7M24 16v7"), ("s", "M4 27h24"), ("G", circ(16, 9.8, 1.6))]),
    ("account_balance_wallet", "Ví điện tử", "wallet", [
        ("s", "M6 9.5V8a3 3 0 0 1 3-3h13v4.5"),
        ("K", rr(4, 9.5, 24, 17.5, 3.5)), ("s", rr(4, 9.5, 24, 17.5, 3.5)),
        ("G", "M28 14.5h-5.5a3.7 3.7 0 0 0 0 7.4H28z"), ("I", circ(22.8, 18.2, 1.2))]),
    # ---- Tiện ích & cài đặt ----
    ("category", "Danh mục", "menu", [
        ("s", circ(10, 10, 5)), ("G", "M22 4.5l5.5 9.5h-11z"),
        ("s", rr(5, 18, 10, 10, 2.5)), ("K", circ(22, 23, 5)), ("s", circ(22, 23, 5))]),
    ("savings", "Kế hoạch", "menu", [
        ("G", circ(17, 4.6, 2.6)),
        ("K", "M6.5 17c0-4.7 4.2-7.5 9.5-7.5s9.5 2.8 9.5 7.5c0 2.4-1.1 4.3-2.9 5.7V25h-3v-1.8h-7.2V25H9.4v-2.3c-1.8-1.4-2.9-3.3-2.9-5.7z"),
        ("s", "M6 17c0-5 4.5-8 10-8s10 3 10 8c0 2.5-1.2 4.5-3 6v3h-3.5v-2h-7v2H9v-3c-1.8-1.5-3-3.5-3-6z"),
        ("s", "M13 13h5"), ("I", circ(21.5, 15.5, 1.2)), ("s", "M26 17h2")]),
    ("flag", "Mục tiêu", "menu", [
        ("G", "M8 5.5h14.5l-3 4.8 3 4.8H8z"), ("s", "M8 5h15l-3 5 3 5H8"), ("s", "M8 28V4")]),
    ("lock", "Bảo mật", "menu", [
        ("s", "M10.5 14v-3.5a5.5 5.5 0 0 1 11 0V14"),
        ("K", rr(6.5, 14, 19, 13.5, 3.5)), ("s", rr(6.5, 14, 19, 13.5, 3.5)), ("g", "M16 19v3.5")]),
    ("dark_mode", "Giao diện tối", "menu", [
        ("K", "M19.5 5.5a10.5 10.5 0 1 0 8 14.5 8.6 8.6 0 0 1-8-14.5z"),
        ("s", "M19.5 5a11 11 0 1 0 8.5 15 9 9 0 0 1-8.5-15z"), ("G", "M25 4l1 2.5 2.5 1-2.5 1-1 2.5-1-2.5-2.5-1 2.5-1z")]),
    ("fingerprint", "Vân tay", "menu", [
        ("s", "M7 20c.8-2.3.8-5 .8-7a8.2 8.2 0 0 1 16.4 0v3"),
        ("g", "M12.5 26c1.4-2.3 2-5 2-9.5a1.5 1.5 0 0 1 3 0c0 5-.8 8.4-2.7 11"),
        ("s", "M21 26.5c1-2.2 1.6-4.6 1.6-7.5"), ("s", "M11.2 21.5c.5-1.8.6-3.4.6-5")]),
    ("repeat", "Định kỳ", "menu", [
        ("s", "M6 16A10 10 0 0 1 23 9M23.5 4v5.5H18"),
        ("g", "M26 16a10 10 0 0 1-17 7M8.5 28v-5.5H14")]),
    ("group", "Nhóm", "menu", [
        ("G", circ(22.5, 11.5, 3.6)), ("g", "M19.5 19.5a7 7 0 0 1 9 6.5"),
        ("K", circ(12, 11, 4.5)), ("s", circ(12, 11, 4.5)), ("s", "M4 26.5a8 8 0 0 1 16 0")]),
    ("document_scanner", "Quét hóa đơn", "menu", [
        ("s", "M5 10V7.5A2.5 2.5 0 0 1 7.5 5H10M22 5h2.5A2.5 2.5 0 0 1 27 7.5V10M27 22v2.5a2.5 2.5 0 0 1-2.5 2.5H22M10 27H7.5A2.5 2.5 0 0 1 5 24.5V22"),
        ("s", "M11 10.5h10M11 21.5h7"), ("g", "M4 16h24")]),
    ("bar_chart", "Báo cáo", "menu", [
        ("s", rr(5, 17, 5.5, 10, 1.8)), ("G", rr(13.25, 11, 5.5, 16, 1.8)), ("s", rr(13.25, 11, 5.5, 16, 1.8)),
        ("s", rr(21.5, 5, 5.5, 22, 1.8))]),
    ("notifications", "Thông báo", "menu", [
        ("K", "M16 5a6.5 6.5 0 0 1 6.5 6.5v5l2.2 3.6H7.3l2.2-3.6v-5A6.5 6.5 0 0 1 16 5z"),
        ("s", "M16 4a7 7 0 0 1 7 7v5l2.5 4a1 1 0 0 1-.9 1.5H7.4a1 1 0 0 1-.9-1.5L9 16v-5a7 7 0 0 1 7-7z"),
        ("g", "M12.8 25.5a3.3 3.3 0 0 0 6.4 0")]),
    ("settings", "Cài đặt", "menu", gear()),
    # ---- Thanh điều hướng (không có ô) ----
    ("home", "Tổng quan", "nav", [
        ("K", "M6 14.5L16 6.5l10 8V25a1.5 1.5 0 0 1-1.5 1.5H7.5A1.5 1.5 0 0 1 6 25z"),
        ("s", "M5 14L16 5l11 9v11a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z"), ("G", rr(13, 19, 6, 8, 1.5))]),
    ("report", "Báo cáo", "nav", [("s", "M5 5v20a2 2 0 0 0 2 2h20"), ("g", "M10 21l5-6 4 3 7-9"),
                                  ("G", circ(26, 9, 2))]),
    ("receipt_long", "Giao dịch", "nav", [
        ("K", "M8.5 4.5h15V27l-2.6-1.8-2.6 1.8-2.3-1.8-2.3 1.8-2.6-1.8-2.6 1.8z"),
        ("s", "M8 4h16v24l-3-2-2.7 2-2.3-2-2.3 2-2.7-2-3 2z"), ("g", "M12 10h8M12 15h8M12 20h5")]),
    ("group_nav", "Nhóm", "nav", [("G", circ(22.5, 11.5, 3.6)), ("g", "M19.5 19.5a7 7 0 0 1 9 6.5"),
                                  ("s", circ(12, 11, 4.5)), ("s", "M4 26.5a8 8 0 0 1 16 0")]),
    ("person", "Tài khoản", "nav", [("K", circ(16, 11, 5)), ("s", circ(16, 11, 5)), ("s", "M6 27a10 10 0 0 1 20 0"),
                                    ("G", circ(24.5, 7, 2.2))]),
]


# ---------------- Bản B: màu nhấn theo từng loại, ô tròn pastel, lớp màu lệch ----------------
# (nền ô, màu nhấn, màu lớp lệch) — nền lấy đúng bảng pastel của app
HUE = {
    "amber": ("#FFF4CC", "#E39A00", "#FFDF7A"), "orange": ("#FFE8D6", "#F2711C", "#FFC59A"),
    "blue": ("#DCEBFF", "#2F7BF5", "#A9CBFF"), "violet": ("#EDE4FF", "#8B5CF6", "#CDB9FF"),
    "green": ("#DCF5E5", "#16A34A", "#9EE3B5"), "pink": ("#FDE2EC", "#E1488A", "#F9B3CF"),
    "teal": ("#D5F3F5", "#0EA5A4", "#94E0E2"), "red": ("#FDE2E1", "#E5484D", "#F8B0B0"),
    "slate": ("#E8ECF3", "#64748B", "#C9D2DF"),
    # Bản C: một tông theo màu giao diện (primaryDeep, primary, secondary nhạt)
    "theme": ("#E3ECFF", "#2563EB", "#B9CDFB"),
}
HUE_DARK = {k: (bg_d, ac_d, ti_d) for k, (bg_d, ac_d, ti_d) in {
    "amber": ("#3A2F12", "#FBBF24", "#6B5418"), "orange": ("#3B2415", "#FB923C", "#6E3C1C"),
    "blue": ("#17284A", "#60A5FA", "#27406F"), "violet": ("#2A2148", "#A78BFA", "#463478"),
    "green": ("#14301F", "#4ADE80", "#1F5634"), "pink": ("#3A1A29", "#F472B6", "#6A2B48"),
    "teal": ("#12302F", "#2DD4BF", "#1D5654"), "red": ("#3A1A1B", "#F87171", "#6A2A2C"),
    "slate": ("#232A36", "#94A3B8", "#3A4456"),
    "theme": ("#1B2A4A", "#8AB4FF", "#2F4A80"),
}.items()}
HUE_OF = {
    "restaurant": "orange", "directions_car": "blue", "shopping_bag": "pink", "bolt": "amber",
    "local_hospital": "red", "menu_book": "violet", "payments": "green", "card_giftcard": "pink",
    "swap_horiz": "teal", "payments_cash": "green", "account_balance": "blue", "account_balance_wallet": "violet",
    "category": "blue", "savings": "violet", "flag": "orange", "lock": "blue", "dark_mode": "amber",
    "fingerprint": "teal", "repeat": "green", "group": "teal", "document_scanner": "blue", "bar_chart": "violet",
    "notifications": "amber", "settings": "slate",
    "home": "blue", "report": "blue", "receipt_long": "blue", "group_nav": "blue", "person": "blue",
}
STYLE = "A"
by = {n: (lb, p) for n, lb, g, p in ICONS}
NAV_OFF = dict(LIGHT, ink="#5B6475", green="#9AA4B5", sky="#E8ECF3")


def hue_of(n):
    return "theme" if STYLE == "C" else HUE_OF[n]


def svg(n, pal=LIGHT, size=24, off=False):
    parts = by[n][1]
    ink, green, sky = pal["ink"], pal["green"], pal["sky"]
    shift = ""
    if STYLE in ("B", "C") and not off:
        bg, green, sky = (HUE_DARK if pal is DARK else HUE)[hue_of(n)]
        if STYLE == "C":
            ink = "#C9DAFF" if pal is DARK else "#1E3A8A"
        shift = ' transform="translate(1.8 1.8)"'  # lớp màu lệch xuống phải
    elif off:
        ink, green, sky = NAV_OFF["ink"], NAV_OFF["green"], NAV_OFF["sky"]
    out = []
    for kind, d in parts:
        if kind == "s":
            out.append(f'<path d="{d}" fill="none" stroke="{ink}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>')
        elif kind == "S4":
            out.append(f'<path d="{d}" fill="none" stroke="{ink}" stroke-width="4.6" stroke-linecap="round"/>')
        elif kind == "g":
            out.append(f'<path d="{d}" fill="none" stroke="{green}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>')
        elif kind == "G":
            out.append(f'<path d="{d}" fill="{green}"/>')
        elif kind == "K":
            out.append(f'<path d="{d}"{shift} fill="{sky}"/>')
        elif kind == "I":
            out.append(f'<path d="{d}" fill="{ink}"/>')
    return f'<svg viewBox="0 0 32 32" width="{size}" height="{size}">{"".join(out)}</svg>'


def tile(n, size=56, pal=LIGHT):
    if STYLE in ("B", "C"):
        bg = (HUE_DARK if pal is DARK else HUE)[hue_of(n)][0]
        return (f'<div class="tile" style="width:{size}px;height:{size}px;border-radius:50%;background:{bg}">'
                f'{svg(n, pal, round(size*0.56))}</div>')
    sh = "0 4px 12px rgba(29,63,191,.08)" if pal is LIGHT else "0 4px 12px rgba(0,0,0,.35)"
    return (f'<div class="tile" style="width:{size}px;height:{size}px;border-radius:{size*0.3:.0f}px;background:{pal["tile"]};'
            f'border:1px solid {pal["border"]};box-shadow:{sh}">{svg(n, pal, round(size*0.54))}</div>')


def cell(n, size=64):
    return f'<div class="cell">{tile(n, size)}<div class="lb">{by[n][0]}</div><div class="key">{n}</div></div>'


def lrow(n, title, sub, pal):
    return (f'<div class="lrow">{tile(n, 44, pal)}<div style="flex:1"><div class="lt" style="color:{pal["text"]}">{title}</div>'
            f'<div class="ls" style="color:{pal["muted"]}">{sub}</div></div><span style="color:{pal["muted"]};font-size:22px">›</span></div>')


def acc(pal):
    rows = [("account_balance_wallet", "Ví và tài khoản", "2 ví · 14.720.000 đ"), ("category", "Danh mục", "9 danh mục"),
            ("savings", "Kế hoạch", "Ngân sách và mục tiêu"), ("dark_mode", "Giao diện tối", "Theo hệ thống"),
            ("lock", "Bảo mật", "Chưa bật mã PIN")]
    return "".join(lrow(n, t, s, pal) for n, t, s in rows)


def txn():
    return "".join(
        f'<div class="lrow">{tile(n, 44)}<div style="flex:1"><div class="lt">{t}</div><div class="ls" style="color:#5B6475">{s}</div></div>'
        f'<b style="color:{c}">{a}</b></div>'
        for n, t, s, a, c in [("restaurant", "Bún chả", "Ăn uống · Tiền mặt", "−45.000 đ", "#C62828"),
                              ("directions_car", "Grab đi làm", "Di chuyển · Ví điện tử", "−32.000 đ", "#C62828"),
                              ("payments", "Lương tháng 12", "Lương · Ngân hàng", "+12.000.000 đ", "#15803D"),
                              ("shopping_bag", "Áo khoác", "Mua sắm · Ngân hàng", "−350.000 đ", "#C62828")])


def navbar():
    return "".join(f'<div class="nv">{svg(n, LIGHT, 26, off=i != 0)}'
                   f'<div class="nl" style="color:{"#1D3FBF" if i == 0 else "#5B6475"}">{by[n][0]}</div></div>'
                   for i, n in enumerate(["home", "report", "receipt_long", "group_nav", "person"]))


def overview():
    if STYLE == "A":
        quick = "".join(f'<div class="q">{svg(n, LIGHT, 34)}<div class="ql">{t}</div></div>'
                        for n, t in [("swap_horiz", "Chuyển tiền"), ("document_scanner", "Quét hóa đơn"),
                                     ("account_balance_wallet", "Ví"), ("savings", "Kế hoạch")])
        services = "".join(f'<div class="sv">{tile(n, 52)}<div class="ql">{t}</div></div>'
                           for n, t in [("bar_chart", "Báo cáo"), ("group", "Nhóm"), ("flag", "Mục tiêu"), ("category", "Danh mục"),
                                        ("bolt", "Hóa đơn"), ("repeat", "Định kỳ"), ("notifications", "Nhắc chi"), ("settings", "Cài đặt")])
        return (f'<div class="phone" style="background:linear-gradient(#EAF1FF,#F4F6FB 40%)"><div class="hd">Tổng quan</div>'
                f'<div class="quick">{quick}</div><div class="svc">{services}</div><div class="nav">{navbar()}</div></div>')
    # Bản B: thao tác chính nằm trong thẻ số dư xanh (icon trắng), bên dưới là danh sách giao dịch
    white = dict(LIGHT, ink="#FFFFFF")
    acts = "".join(
        f'<div class="q"><div style="width:48px;height:48px;border-radius:50%;background:rgba(255,255,255,.16);display:flex;align-items:center;justify-content:center">'
        f'{svg_white(n)}</div><div class="ql" style="color:#fff">{t}</div></div>'
        for n, t in [("swap_horiz", "Chuyển"), ("document_scanner", "Quét"), ("account_balance_wallet", "Ví"), ("savings", "Kế hoạch")])
    hero = (f'<div style="margin:0 16px;border-radius:28px;padding:20px 12px 16px;background:linear-gradient(135deg,#2360E6,#1D4ED8);color:#fff">'
            f'<div style="padding:0 8px;font-size:14px;opacity:.9">Tổng số dư</div><div style="padding:0 8px;font-size:30px;font-weight:700;margin:2px 0 16px">14.720.000 đ</div>'
            f'<div class="quick" style="padding:0">{acts}</div></div>')
    return (f'<div class="phone" style="background:#F4F6FB"><div class="hd">Tổng quan</div>{hero}'
            f'<div class="hd" style="padding-top:18px">Giao dịch gần đây</div><div class="card" style="background:#fff">{txn()}</div>'
            f'<div class="nav">{navbar()}</div></div>')


def svg_white(n):
    global STYLE
    keep, STYLE = STYLE, "A"
    s = svg(n, dict(LIGHT, ink="#FFFFFF", green="#86EFAC", sky="rgba(255,255,255,.22)"), 26)
    STYLE = keep
    return s


def compare():
    names = ["restaurant", "directions_car", "local_hospital", "payments", "account_balance_wallet", "savings", "lock", "bar_chart"]
    global STYLE
    keep = STYLE
    rows = []
    for st, title in (("A", "Bản A · giống ảnh mẫu"), ("B", "Bản B · màu theo loại"), ("C", "Bản C · một tông theo giao diện")):
        STYLE = st
        rows.append(f'<div style="margin-bottom:20px"><div class="lb" style="text-align:left;margin-bottom:12px">{title}</div>'
                    f'<div class="grid">{"".join(cell(n, 60) for n in names)}</div></div>')
    STYLE = keep
    return f'<section><h2>So sánh các bản</h2>{"".join(rows)}</section>'


def page():
    groups = [("cat", "Danh mục giao dịch"), ("wallet", "Loại ví"), ("menu", "Tiện ích và cài đặt")]
    sections = "".join(
        f'<section><h2>{t}</h2><div class="grid">{"".join(cell(n) for n, lb, gg, p in ICONS if gg == g)}</div></section>'
        for g, t in groups)
    sizes = "".join(f'<div class="cell">{tile("account_balance_wallet", s)}<div class="key">{s} dp</div></div>' for s in (40, 44, 52, 64))
    plain = "".join(f'<div class="cell"><div style="height:64px;display:flex;align-items:center">{svg(n, LIGHT, 32)}</div><div class="key">{n}</div></div>'
                    for n in ["home", "report", "receipt_long", "group_nav", "person"])
    if STYLE == "A":
        title, sub = "Bộ icon nét xanh · bản A", ("Icon nét bo tròn màu xanh đậm, mảng nhấn xanh lá và mảng nền xanh nhạt, đặt trong ô vuông bo góc nền trắng, bóng nhẹ.")
        notes = "<li>Ô vuông trắng bo 30%, viền mảnh, bóng nhẹ. Nhấn xanh lá chung cho mọi icon.</li>"
    elif STYLE == "C":
        title, sub = "Bộ icon nét xanh · bản C", ("Mọi icon dùng chung một tông xanh của giao diện: nét xanh đậm #1E3A8A, mảng nhấn xanh chủ đạo #2563EB, "
                                                  "lớp lệch xanh nhạt và ô tròn #E3ECFF (màu primaryDeep của app). Giữ ô tròn và lớp màu lệch làm dấu hiệu riêng; "
                                                  "thao tác chính nằm trong thẻ số dư.")
        notes = ("<li>Màu lấy từ theme hiện có: primaryDeep cho ô, primary cho mảng nhấn, secondary làm nhạt cho lớp lệch; chế độ tối dùng primaryDeep/primary của theme tối.</li>"
                 "<li>Các loại phân biệt bằng hình icon và nhãn chữ, không dựa vào màu.</li>")
    else:
        title, sub = "Bộ icon nét xanh · bản B", ("Nét xanh đậm giữ nguyên. Mỗi loại có màu nhấn riêng, trùng màu danh mục trong biểu đồ báo cáo. "
                                                  "Ô tròn tô pastel cùng tông, không viền, không bóng. Mảng màu nhạt lệch xuống phải như in hai lớp, làm dấu hiệu riêng của bộ icon. "
                                                  "Thao tác chính nằm trong thẻ số dư thay vì hàng icon rời.")
        notes = ("<li>Ô tròn pastel lấy đúng bảng màu hiện có của app; màu nhấn theo loại, nên cùng một danh mục có cùng màu ở danh sách, lưới chọn và biểu đồ.</li>"
                 "<li>Lớp lệch dịch 1.8 đơn vị trên lưới 32 (≈ 1.4 dp ở icon 24 dp).</li>")
    shared_notes = ("<li>44 dp trong danh sách, 52–64 dp ở lưới; nét 2.2 trên lưới 32.</li>"
                    "<li>Xanh đậm #1D3FBF trên nền trắng đạt 8.3:1; chế độ tối đổi nét sang #8AB4FF.</li>")
    return f"""<!DOCTYPE html><html lang="vi"><head><meta charset="utf-8"><title>{title}</title>
<script src="https://mcp.figma.com/mcp/html-to-design/capture.js" async></script>
<style>
@font-face{{font-family:BVP;src:url(../../app/src/main/res/font/be_vietnam_pro_regular.ttf)}}
@font-face{{font-family:BVP;font-weight:600;src:url(../../app/src/main/res/font/be_vietnam_pro_semibold.ttf)}}
@font-face{{font-family:BVP;font-weight:700;src:url(../../app/src/main/res/font/be_vietnam_pro_bold.ttf)}}
body{{margin:0;background:#F4F6FB;font-family:BVP,'Be Vietnam Pro',sans-serif;color:#121826}}
.page{{width:1440px;padding:56px 64px;box-sizing:border-box}}
h1{{font-size:40px;margin:0 0 8px}} .sub{{color:#5B6475;font-size:18px;margin:0 0 40px;max-width:960px;line-height:1.5}}
h2{{font-size:22px;margin:0 0 20px}}
section{{background:#fff;border-radius:28px;padding:32px;margin-bottom:28px}}
.grid{{display:flex;flex-wrap:wrap;gap:28px 8px}}
.cell{{width:140px;display:flex;flex-direction:column;align-items:center;gap:10px}}
.tile{{display:flex;align-items:center;justify-content:center;flex:none;box-sizing:border-box}}
.lb{{font-weight:500;font-size:15px;text-align:center}} .key{{font-size:12px;color:#8A93A3}}
.two{{display:flex;gap:28px;align-items:flex-start}}
.phone{{width:390px;border-radius:32px;overflow:hidden;box-sizing:border-box;border:1px solid #E3E8F1}}
.hd{{font-weight:600;padding:20px 20px 12px}}
.quick{{display:flex;justify-content:space-around;padding:8px 8px 20px}}
.q,.sv,.nv{{display:flex;flex-direction:column;align-items:center;gap:8px;width:84px}}
.ql{{font-size:14px;text-align:center}} .nl{{font-size:12px;font-weight:500}}
.svc{{background:#fff;border-radius:28px 28px 0 0;display:grid;grid-template-columns:repeat(4,1fr);gap:22px 0;padding:24px 8px;justify-items:center}}
.nav{{display:flex;justify-content:space-around;background:#fff;border-top:1px solid #EDF1F7;padding:10px 0 14px}}
.card{{border-radius:24px;padding:4px 0;margin:0 16px 16px}}
.lrow{{display:flex;align-items:center;gap:14px;padding:11px 18px}}
.lt{{font-size:16px;font-weight:500}} .ls{{font-size:13px;margin-top:2px}}
.notes li{{margin:6px 0;color:#3A4354;line-height:1.5}}
</style></head><body><div class="page">
<h1>{title}</h1><p class="sub">{sub}</p>
{compare() if STYLE != "A" else ""}
<section><h2>Trong màn hình</h2><div class="two">
{overview()}
<div class="phone" style="background:#F4F6FB"><div class="hd">Giao dịch gần đây</div><div class="card" style="background:#fff">{txn()}</div>
<div class="hd" style="padding-top:4px">Tài khoản</div><div class="card" style="background:#fff">{acc(LIGHT)}</div></div>
<div class="phone" style="background:{DARK['page']}"><div class="hd" style="color:{DARK['text']}">Tài khoản · tối</div>
<div class="card" style="background:{DARK['card']}">{acc(DARK)}</div></div>
</div></section>
{sections}
<section><h2>Thanh điều hướng (không ô)</h2><div class="grid">{plain}</div></section>
<section><h2>Kích thước</h2><div class="grid" style="align-items:flex-end">{sizes}</div>
<ul class="notes">{notes}{shared_notes}</ul></section>
</div></body></html>"""


for STYLE, fname in (("A", "index.html"), ("B", "index-b.html"), ("C", "index-c.html")):
    (HERE / fname).write_text(page(), encoding="utf-8")
print("ok", len(ICONS), "icons, 3 pages")
