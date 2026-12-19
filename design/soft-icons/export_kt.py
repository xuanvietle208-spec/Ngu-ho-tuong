# Xuất icon bản C (29 icon gốc + extra_icons.py) từ gen.py sang app/src/main/java/com/example/myapp/ui/BrandIcons.kt
import pathlib, runpy

HERE = pathlib.Path(__file__).parent
ns = runpy.run_path(str(HERE / "gen.py"))  # gen.py cũng sinh lại 3 trang HTML, không sao
extra = runpy.run_path(str(HERE / "extra_icons.py"), init_globals={"rr": ns["rr"], "circ": ns["circ"]})
ICONS = ns["ICONS"] + extra["EXTRA"]
OUT = HERE.parents[1] / "app/src/main/java/com/example/myapp/ui/BrandIcons.kt"
KIND = {"s": "Line", "S4": "Thick", "g": "AccentLine", "G": "Accent", "K": "Shift", "I": "Dot"}

entries = []
for name, label, group, parts in ICONS:
    rows = ",\n".join(f'        P(K.{KIND[k]}, "{d}")' for k, d in parts)
    entries.append(f'    "{name}" to listOf(\n{rows},\n    ), // {label}')

kt = '''package com.example.myapp.ui

// File sinh tự động từ design/soft-icons/export_kt.py (bộ icon bản C). Sửa hình ở gen.py rồi chạy lại.

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
__EXTRA_IMPORTS__
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapp.ui.theme.AppTheme

/** Cách tô một phần của icon. */
private enum class K { Line, Thick, AccentLine, Accent, Shift, Dot }

private class P(val kind: K, val d: String) {
    val path: Path by lazy { PathParser().parsePathString(d).toPath() }
}

/** Màu của icon: Brand (mặc định), Muted (tab chưa chọn), OnHero (trên thẻ xanh). */
enum class IconTone { Brand, Muted, OnHero }

private val SHAPES: Map<String, List<P>> = mapOf(
%s
)

/** Khóa icon bản C cho một ImageVector Material đang dùng trong app; null nếu bộ mới chưa có. */
fun brandKeyOf(icon: ImageVector): String? = when (icon) {
    Icons.Rounded.Restaurant -> "restaurant"
    Icons.Rounded.DirectionsCar -> "directions_car"
    Icons.Rounded.ShoppingBag -> "shopping_bag"
    Icons.Rounded.Bolt -> "bolt"
    Icons.Rounded.LocalHospital -> "local_hospital"
    Icons.Rounded.MenuBook, Icons.AutoMirrored.Rounded.MenuBook -> "menu_book"
    Icons.Rounded.Payments -> "payments"
    Icons.Rounded.CardGiftcard -> "card_giftcard"
    Icons.Rounded.SwapHoriz -> "swap_horiz"
    Icons.Rounded.AccountBalance -> "account_balance"
    Icons.Rounded.AccountBalanceWallet -> "account_balance_wallet"
    Icons.Rounded.Category -> "category"
    Icons.Rounded.Savings -> "savings"
    Icons.Rounded.Flag -> "flag"
    Icons.Rounded.Lock -> "lock"
    Icons.Rounded.DarkMode -> "dark_mode"
    Icons.Rounded.Fingerprint -> "fingerprint"
    Icons.Rounded.Repeat -> "repeat"
    Icons.Rounded.Groups, Icons.Rounded.Group -> "group"
    Icons.Rounded.DocumentScanner -> "document_scanner"
    Icons.Rounded.BarChart -> "bar_chart"
    Icons.Rounded.Notifications -> "notifications"
    Icons.Rounded.Settings -> "settings"
    Icons.Rounded.Home -> "home"
    Icons.AutoMirrored.Rounded.ShowChart -> "report"
    Icons.AutoMirrored.Rounded.ReceiptLong, Icons.Rounded.Receipt -> "receipt_long"
    Icons.Rounded.Person -> "person"
__EXTRA_MAP__
    else -> null
}

/**
 * Icon nét bản C trên lưới 32: nét xanh đậm, mảng nhấn màu primary, lớp nhạt lệch xuống phải.
 * Mọi màu lấy từ theme nên tự đổi theo chế độ sáng/tối.
 */
@Composable
fun BrandIcon(key: String, size: Dp = 24.dp, tone: IconTone = IconTone.Brand, modifier: Modifier = Modifier) {
    val shapes = SHAPES[key] ?: return
    val c = AppTheme.colors
    val ink: Color
    val accent: Color
    val shift: Color
    val shifted: Boolean
    when (tone) {
        IconTone.Brand -> {
            ink = c.onDeep; accent = c.primary
            shift = lerp(c.primaryDeep, c.secondary, if (c.isDark) 0.25f else 0.45f); shifted = true
        }
        IconTone.Muted -> {
            ink = c.textMuted; accent = c.textMuted.copy(alpha = 0.75f); shift = c.containerHigh; shifted = false
        }
        IconTone.OnHero -> {
            ink = c.onHero; accent = c.onHero.copy(alpha = 0.8f); shift = c.onHero.copy(alpha = 0.22f); shifted = false
        }
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 32f, pivot = Offset.Zero) {
            val line = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (p in shapes) when (p.kind) {
                K.Shift -> translate(if (shifted) 1.8f else 0f, if (shifted) 1.8f else 0f) { drawPath(p.path, shift) }
                K.Line -> drawPath(p.path, ink, style = line)
                K.Thick -> drawPath(p.path, ink, style = Stroke(4.6f, cap = StrokeCap.Round))
                K.AccentLine -> drawPath(p.path, accent, style = line)
                K.Accent -> drawPath(p.path, accent)
                K.Dot -> drawPath(p.path, ink)
            }
        }
    }
}

/** Ô tròn nền primaryDeep chứa icon bản C (icon chiếm 56%% ô). */
@Composable
fun IconTile(key: String, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(AppTheme.colors.primaryDeep), contentAlignment = Alignment.Center) {
        BrandIcon(key, size * 0.56f)
    }
}
''' % "\n".join(entries)
def _imp(ref):
    parts = ref.split(".")[1:]  # bỏ "Icons"
    pkg = "androidx.compose.material.icons." + ".".join(x.lower() if i < len(parts) - 1 else "" for i, x in enumerate(parts)).rstrip(".")
    return "import androidx.compose.material.icons." + ".".join(x.lower() for x in parts[:-1]) + "." + parts[-1]


refs = [r for v in extra["EXTRA_MAP"].values() for r in v]
imports = "\n".join(sorted(set(_imp(r) for r in refs)))
mapping = "\n".join(f'    {", ".join(v)} -> "{k}"' for k, v in extra["EXTRA_MAP"].items())
kt = kt.replace("__EXTRA_IMPORTS__", imports).replace("__EXTRA_MAP__", mapping)
OUT.write_text(kt, encoding="utf-8")
print("wrote", OUT, len(ICONS))
