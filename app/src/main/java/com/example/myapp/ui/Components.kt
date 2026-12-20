package com.example.myapp.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import java.util.Calendar
import java.util.TimeZone
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.myapp.data.Category
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapp.data.Wallet
import com.example.myapp.domain.Catalog
import com.example.myapp.domain.FinanceDate
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.vnd
import com.example.myapp.data.vndSigned
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

enum class BtnStyle { Primary, Secondary, Tonal, Danger, Text }

/** Màu vùng chứa icon (M3 container roles). */
enum class Tone { Primary, Expense, Warning, Info, Accent, Plain }

/** Nút chính cao 56dp, dạng viên thuốc. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BtnStyle = BtnStyle.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    loading: Boolean = false,
) {
    val c = AppTheme.colors
    val shape = CircleShape
    val spec: Triple<Color, Color, Color?> = when (style) {
        BtnStyle.Primary -> Triple(c.primary, c.onPrimary, null)
        BtnStyle.Secondary -> Triple(Color.Transparent, c.primary, c.outlineStrong)
        BtnStyle.Tonal -> Triple(c.primaryTint, c.onTint, null)
        BtnStyle.Danger -> Triple(Color.Transparent, c.expense, c.outlineStrong)
        BtnStyle.Text -> Triple(Color.Transparent, c.primary, null)
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(shape)
            .background(spec.first)
            .then(if (spec.third != null) Modifier.border(1.dp, spec.third!!, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Spinner(spec.second)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, null, tint = spec.second, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = AppType.button, color = spec.second)
    }
}

/** Nút nhỏ 40dp (tonal hoặc viền), dùng trong thẻ. */
@Composable
fun SmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    outlined: Boolean = false,
    fill: Boolean = false,
) {
    val c = AppTheme.colors
    val fg = if (outlined) c.textMuted else c.onTint
    val shape = CircleShape
    Box(modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .then(if (fill) Modifier.fillMaxWidth() else Modifier)
                .height(40.dp)
                .clip(shape)
                .background(if (outlined) Color.Transparent else c.primaryTint)
                .then(if (outlined) Modifier.border(1.dp, c.outline, shape) else Modifier)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Text(text, style = AppType.labelLarge, color = fg)
        }
    }
}

/** Ô nhập M3 dạng viền, nhãn nổi bên trong viền. */
@Composable
fun AppField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    helper: String? = null,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    leading: ImageVector? = null,
    readOnly: Boolean = false,
) {
    val c = AppTheme.colors
    var show by remember { mutableStateOf(false) }
    val trailingContent: (@Composable () -> Unit)? = if (password) {
        {
            IconButton(onClick = { show = !show }) {
                Icon(
                    if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (show) "Ẩn mật khẩu" else "Hiện mật khẩu",
                    tint = c.textMuted,
                )
            }
        }
    } else trailing
    val msg = error ?: helper
    // Nhãn đặt phía trên ô; ô nền trắng bo 16dp, viền mảnh, đang nhập thì viền xanh.
    Column(modifier.fillMaxWidth().animateContentSize(tween(SELECT_MILLIS)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(label, style = AppType.labelLarge, color = if (error != null) c.expense else c.text)
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        placeholder = if (placeholder.isNotEmpty()) ({ Text(placeholder) }) else null,
        leadingIcon = leading?.let { { Icon(it, null) } },
        trailingIcon = trailingContent,
        supportingText = msg?.let { { Text(it) } },
        isError = error != null,
        singleLine = singleLine,
        readOnly = readOnly,
        shape = RoundedCornerShape(16.dp),
        textStyle = AppType.bodyStrong.copy(color = c.text),
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = c.card, unfocusedContainerColor = c.card, errorContainerColor = c.card, disabledContainerColor = c.card,
            focusedBorderColor = c.primary, unfocusedBorderColor = c.outline, errorBorderColor = c.expense,
        ),
    )
    }
}

/** Thẻ trắng bo mềm trên nền kem, không viền (viền chỉ bật khi truyền border = true). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    fill: Color? = null,
    border: Boolean = false,
    radius: Dp = 20.dp,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = AppTheme.colors
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (fill == c.hero) {
                    // Thẻ nổi bật: chuyển màu xanh + hai hình tròn trang trí mờ 6% (chữ trắng vẫn đạt 4.8:1)
                    Modifier.background(Brush.linearGradient(listOf(c.hero, c.heroEnd))).drawBehind {
                        drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * 0.42f, center = Offset(size.width, 0f))
                        drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * 0.28f, center = Offset(size.width * 0.82f, size.height))
                    }
                } else Modifier.background(fill ?: c.card),
            )
            .then(if (border) Modifier.border(1.dp, c.outline, shape) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun AppIconButton(icon: ImageVector, desc: String, onClick: () -> Unit, tint: Color? = null, filled: Boolean = false) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).then(if (filled) Modifier.clip(CircleShape).background(AppTheme.colors.card) else Modifier),
    ) {
        val key = brandKeyOf(icon)
        if (key != null) BrandIcon(key, size = 26.dp, modifier = Modifier.semantics { contentDescription = desc })
        else Icon(icon, contentDescription = desc, tint = tint ?: AppTheme.colors.textMuted)
    }
}

/**
 * Đầu màn. Màn tab (không có nút quay lại): tiêu đề lớn và đậm. Màn con: nút quay lại tròn trắng + tiêu đề.
 * Hành động bên phải nên dùng AppIconButton(filled = true) để thành nút tròn trắng.
 */
@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, navIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack, actions: @Composable RowScope.() -> Unit = {}) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 16.dp, top = if (onBack == null) 12.dp else 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            AppIconButton(navIcon, if (navIcon == Icons.AutoMirrored.Rounded.ArrowBack) "Quay lại" else "Đóng", onBack, tint = c.text, filled = true)
        }
        Text(
            title, style = if (onBack == null) AppType.headline else AppType.titleScreen, color = c.text,
            modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

/** Ô số liệu dạng khay trắng nằm trong thẻ nổi bật. Phân biệt bằng mũi tên và dấu +/−, không dựa vào màu. */
@Composable
fun HeroStat(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(c.card).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val key = brandKeyOf(icon)
            if (key != null) BrandIcon(key, size = 20.dp) else Icon(icon, null, tint = c.primary, modifier = Modifier.size(16.dp))
            Text(label, style = AppType.caption, color = c.textMuted, maxLines = 2)
        }
        Text(value, style = AppType.bodyBold, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Cặp màu nhạt cố định theo khóa (id danh mục, tên tiện ích), để cùng một mục luôn cùng màu. */
@Composable
fun pastelFor(key: String): Pair<Color, Color> {
    val p = AppTheme.colors.pastels
    return p[Math.floorMod(key.hashCode(), p.size)]
}

/** Biểu tượng tròn (danh mục, tiện ích): dùng bộ icon bản C nếu có, nếu không thì icon Material trên nền pastel. */
@Composable
fun PastelBadge(icon: ImageVector, key: String, size: Dp = 40.dp) {
    brandKeyOf(icon)?.let { IconTile(it, size = size); return }
    val (bg, fg) = pastelFor(key)
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(if (size >= 48.dp) 24.dp else 20.dp))
    }
}

/** Hai nút viên thuốc loại trừ nhau: đang chọn = nền xanh, chưa chọn = viền xanh. */
@Composable
fun PillToggle(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    Box(
        modifier.height(48.dp).clip(CircleShape)
            .background(selectColor(if (on) c.primary else c.primary.copy(alpha = 0f))).border(1.5.dp, c.primary, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = AppType.labelLarge, color = selectColor(if (on) c.onPrimary else c.primary), maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp)) }
}

/** Filter chip M3: cao 32dp, bo 8dp, chọn thì nền secondaryContainer kèm dấu tích. */
@Composable
fun AppChip(text: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = AppTheme.colors
    val shape = CircleShape
    val lead = if (selected) Icons.Rounded.Check else icon
    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Checkbox, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .height(32.dp)
                .clip(shape)
                .background(selectColor(if (selected) c.primary else c.card))
                .border(1.dp, selectColor(if (selected) c.primary else c.outline), shape)
                .animateContentSize(tween(SELECT_MILLIS))
                .padding(start = if (lead != null) 8.dp else 12.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (lead != null) Icon(lead, null, tint = if (selected) c.onPrimary else c.primary, modifier = Modifier.size(18.dp))
            Text(text, style = AppType.labelLarge, color = selectColor(if (selected) c.onPrimary else c.text))
        }
    }
}

/** Nhóm lựa chọn loại trừ nhau dạng viên thuốc (đang chọn tô xanh, còn lại viền xanh). */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o -> PillToggle(o, i == selected, Modifier.weight(1f)) { onSelect(i) } }
    }
}

/** Màu nền và màu icon cho từng tông. */
@Composable
fun toneColors(tone: Tone): Pair<Color, Color> {
    val c = AppTheme.colors
    return when (tone) {
        Tone.Primary -> c.primaryDeep to c.onDeep
        Tone.Expense -> c.errorContainer to c.onErrorContainer
        Tone.Warning -> c.warningBg to c.warningText
        Tone.Info -> c.primaryTint to c.onTint
        Tone.Accent -> c.tertiaryContainer to c.onTertiaryContainer
        Tone.Plain -> Color.Transparent to c.textMuted
    }
}

/** Vùng chứa icon tròn 40dp (leading của list item M3). */
@Composable
fun IconBadge(icon: ImageVector, tone: Tone = Tone.Primary, size: Dp = 40.dp) {
    if (tone == Tone.Plain) brandKeyOf(icon)?.let { BrandIcon(it, size = 28.dp); return }
    val (bg, fg) = toneColors(tone)
    Box(Modifier.size(if (tone == Tone.Plain) 24.dp else size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(if (tone == Tone.Plain || size >= 48.dp) 24.dp else 22.dp))
    }
}

/** Linear progress M3: cao 4dp, có khoảng hở và chấm dừng ở cuối track. */
@Composable
fun AppProgress(ratio: Float) {
    val c = AppTheme.colors
    val (bar, track) = when {
        ratio > 1f -> c.expense to c.errorContainer
        ratio >= 0.8f -> c.warningBar to c.warningBg
        else -> c.primary to c.primaryTint
    }
    val r = animatedRatio(ratio.coerceIn(0f, 1f)).coerceIn(0.02f, 1f)
    Row(Modifier.fillMaxWidth().height(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(r).fillMaxHeight().clip(CircleShape).background(bar))
        if (r < 1f) {
            Box(Modifier.weight(1f - r).fillMaxHeight().clip(CircleShape).background(track), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.size(4.dp).clip(CircleShape).background(bar))
            }
        }
    }
}

/** FAB màu nhấn đặc, dạng viên thuốc. Có label thì thành Extended FAB. */
@Composable
fun AppFab(onClick: () -> Unit, modifier: Modifier = Modifier, desc: String = "Thêm", label: String? = null, icon: ImageVector = Icons.Rounded.Add) {
    val c = AppTheme.colors
    val shape = CircleShape
    Row(
        modifier
            .shadow(6.dp, shape)
            .height(56.dp)
            .clip(shape)
            .background(c.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = if (label != null) 20.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, if (label == null) desc else null, tint = c.onPrimary)
        if (label != null) Text(label, style = AppType.button, color = c.onPrimary)
    }
}

/** Tiêu đề mục: Title Medium + nút chữ. */
@Composable
fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = AppType.titleCard, color = c.text, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action, style = AppType.labelLarge, color = c.primary,
                modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onAction).padding(horizontal = 12.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
fun Divider() = HorizontalDivider(color = AppTheme.colors.outline)

fun toneFor(t: Txn): Tone = when {
    t.type == TxType.INCOME -> Tone.Primary
    t.type == TxType.TRANSFER -> Tone.Info
    t.categoryId == "transport" -> Tone.Info
    t.categoryId == "shopping" -> Tone.Accent
    t.categoryId == "health" -> Tone.Expense
    else -> Tone.Warning
}

/** List item M3 3 phần cho một giao dịch: icon tròn, tiêu đề + dòng phụ, số tiền. */
@Composable
fun TxnRow(t: Txn, wallets: List<Wallet>, categories: List<Category> = Catalog.categories, hide: Boolean = false, onClick: () -> Unit = {}) {
    val c = AppTheme.colors
    val cat = categories.firstOrNull { it.id == t.categoryId } ?: Catalog.category(t.categoryId)
    fun walletName(id: String) = wallets.firstOrNull { it.id == id }?.name ?: "?"
    val meta = if (t.type == TxType.TRANSFER) {
        "${walletName(t.walletId)} → ${t.toWalletId?.let { walletName(it) } ?: "?"}"
    } else "${cat.name} · ${walletName(t.walletId)}"
    val (amountText, amountColor) = when (t.type) {
        TxType.EXPENSE -> t.amount.vndSigned(false) to c.expense
        TxType.INCOME -> t.amount.vndSigned(true) to c.income
        TxType.TRANSFER -> t.amount.vnd() to c.text
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(onClick = onClick).padding(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Icon danh mục nét phẳng một màu, cùng kiểu với tiện ích
        Icon(cat.icon, null, tint = c.primary, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, style = AppType.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = AppType.body, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            t.nextRepeatDay?.let { due ->
                val waiting = due <= rememberToday()
                val label = if (waiting) "Đang chờ" else "Lặp tháng"
                Text("$label · ${com.example.myapp.domain.FinanceDate.format(due)}",
                    style = AppType.caption, color = if (waiting) c.expense else c.primary)
            }
        }
        Text(if (hide) "••••" else amountText, style = AppType.bodyBold, color = if (hide) c.textMuted else amountColor)
    }
}

/** List item M3 chung (icon + tiêu đề + dòng phụ + phần bên phải). */
@Composable
fun ListRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tone: Tone = Tone.Primary,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = if (subtitle != null) 72.dp else 56.dp)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tone == Tone.Plain) IconBadge(icon, tone) else PastelBadge(icon, title)
        Column(Modifier.weight(1f)) {
            Text(title, style = AppType.bodyStrong, color = c.text)
            if (subtitle != null) Text(subtitle, style = AppType.body, color = c.textMuted)
        }
        trailing()
    }
}

private fun dateToUtcMillis(packedDate: Int): Long =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(FinanceDate.year(packedDate), FinanceDate.month(packedDate) - 1, FinanceDate.day(packedDate))
    }.timeInMillis

private fun utcMillisToDate(millis: Long): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
    return cal.get(Calendar.YEAR) * 10_000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)
}

@OptIn(ExperimentalMaterial3Api::class)
private object PastOrTodaySelectableDates : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcMillisToDate(utcTimeMillis) <= FinanceDate.today()

    override fun isSelectableYear(year: Int): Boolean =
        year <= FinanceDate.year(FinanceDate.today())
}

/** Hộp thoại chọn ngày chuẩn M3 cho phép chọn ngày, tháng, năm đến hiện tại (không chọn tương lai). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(
    initialDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val today = FinanceDate.today()
    val clampedInitial = minOf(initialDay, today)
    val initMillis = remember(clampedInitial) { dateToUtcMillis(clampedInitial) }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initMillis,
        initialDisplayedMonthMillis = initMillis,
        yearRange = 1900..FinanceDate.year(today),
        selectableDates = PastOrTodaySelectableDates,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onConfirm(utcMillisToDate(it)) } ?: onDismiss()
                },
            ) { Text("Chọn") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        },
    ) {
        DatePicker(state = state)
    }
}

/** Ô hiển thị số tiền (nhập bằng bàn phím số bên dưới hoặc thanh kéo). */
@Composable
fun AmountBox(
    text: String,
    isError: Boolean,
    color: Color = AppTheme.colors.text,
    big: Boolean = false,
    focused: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = AppTheme.colors
    Box(
        Modifier.fillMaxWidth().heightIn(min = if (big) 72.dp else 56.dp).clip(RoundedCornerShape(16.dp)).background(c.card)
            .border(
                if (isError || focused) 1.5.dp else 1.dp,
                when { isError -> c.expense; focused -> c.primary; else -> c.outline },
                RoundedCornerShape(16.dp),
            )
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Nhập số tiền", onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(text, style = if (big) AppType.amountL else AppType.titleCard, color = color, maxLines = 1) }
}

/** Bàn phím số riêng của màn: 1–9, 000, 0 và nút xóa. Mỗi phím cao 56dp. */
@Composable
fun NumberPad(keyHeight: Dp = 56.dp, onKey: (String) -> Unit) {
    val c = AppTheme.colors
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0", "⌫")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(c.container).padding(8.dp),
    ) {
        keys.chunked(3).forEach { row ->
            Row {
                row.forEach { k ->
                    Box(
                        Modifier.weight(1f).height(keyHeight).clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button, onClickLabel = if (k == "⌫") "Xóa một chữ số" else k) { onKey(k) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (k == "⌫") Icon(Icons.AutoMirrored.Rounded.Backspace, "Xóa một chữ số", tint = c.text)
                        else Text(k, style = AppType.titleScreen, color = c.text)
                    }
                }
            }
        }
    }
}

/** Một dòng trong bảng trượt từ dưới lên: biểu tượng, nhãn, mũi tên. */
@Composable
fun SheetRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val c = AppTheme.colors
    val tint = if (danger) c.expense else c.text
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, tint = tint)
        Text(label, style = AppType.bodyStrong, color = tint, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.textMuted)
    }
}


/** Phím [key] của [NumberPad] áp vào chuỗi chữ số [current] đang nhập. */
fun padInput(current: String, key: String): String = when (key) {
    "⌫" -> current.dropLast(1)
    "000" -> if (current.isEmpty()) "" else current + "000"
    else -> if (current.isEmpty() && key == "0") "" else current + key
}

/** Lưới danh mục 4 cột: hình tròn màu nhạt, đang chọn có vòng xanh bao ngoài và nhãn xanh. */
@Composable
fun CategoryGrid(categories: List<Category>, selectedId: String, onSelect: (String) -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        categories.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { cat ->
                    val on = cat.id == selectedId
                    val (bg, fg) = pastelFor(cat.id)
                    val brandKey = brandKeyOf(cat.icon)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .selectable(on, role = Role.RadioButton) { onSelect(cat.id) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.size(60.dp).border(2.5.dp, selectColor(if (on) c.primary else c.primary.copy(alpha = 0f)), CircleShape)
                                .padding(5.dp).clip(CircleShape).background(if (brandKey != null) c.primaryDeep else bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (brandKey != null) BrandIcon(brandKey, size = 28.dp) else Icon(cat.icon, null, tint = fg, modifier = Modifier.size(24.dp))
                        }
                        Text(
                            cat.name, style = if (on) AppType.labelLarge else AppType.labelMedium, color = if (on) c.primary else c.text,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Ô vuông bo tròn chuyển màu xanh chứa biểu tượng trắng (logo, đầu màn đăng nhập). */
@Composable
fun GradientMark(icon: ImageVector, size: Dp = 56.dp) {
    val c = AppTheme.colors
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(Brush.linearGradient(listOf(c.hero, c.heroEnd))),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = c.onHero, modifier = Modifier.size(size * 0.5f)) }
}
