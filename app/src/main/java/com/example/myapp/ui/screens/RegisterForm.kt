package com.example.myapp.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.R
import com.example.myapp.ui.Icon
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

private val Success = Color(0xFF16A34A)
private val SuccessText = Color(0xFF15803D)
private val SuccessBg = Color(0xFFE7F7EC)
private val SuccessBorder = Color(0xFFBBE5C8)

/** Nhãn nhóm ô nhập: chữ in hoa nhỏ đậm, màu mờ. */
@Composable
fun FormSection(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = AppType.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
        color = AppTheme.colors.textMuted, modifier = modifier.padding(start = 4.dp, top = 4.dp),
    )
}

/**
 * Ô nhập màn tạo tài khoản: nền xám xanh có viền mảnh, icon trong ô vuông bo xanh nhạt.
 * Đang nhập: nền trắng, viền xanh kèm quầng sáng. Hợp lệ: viền xanh lá và dấu tích. Lỗi: viền đỏ và dòng báo lỗi.
 */
@Composable
fun RegisterField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    valid: Boolean = false,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    val c = AppTheme.colors
    var show by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val shape = RoundedCornerShape(18.dp)
    val border by animateColorAsState(
        when {
            error != null -> c.expense
            focused -> c.primary
            valid -> SuccessBorder
            else -> c.outline
        }, label = "border",
    )
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .then(if (focused) Modifier.border(4.dp, c.primary.copy(alpha = 0.12f), RoundedCornerShape(22.dp)).padding(4.dp) else Modifier.padding(4.dp))
                .heightIn(min = 56.dp).clip(shape).background(if (focused) c.card else c.container)
                .border(1.2.dp, border, shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focus.requestFocus() }
                .padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.primaryDeep), contentAlignment = Alignment.Center) {
                Image(painterResource(icon), null, Modifier.size(18.dp), colorFilter = ColorFilter.tint(c.primary))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    label, style = AppType.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = when { error != null -> c.expense; focused -> c.primary; else -> c.textMuted },
                )
                Box {
                    if (value.isEmpty()) Text(placeholder, style = AppType.body.copy(fontSize = 15.sp, lineHeight = 20.sp), color = c.textMuted.copy(alpha = 0.75f))
                    BasicTextField(
                        value = value, onValueChange = onChange, singleLine = true,
                        textStyle = AppType.body.copy(fontSize = 15.sp, lineHeight = 20.sp, color = c.text),
                        cursorBrush = SolidColor(c.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
                        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }
                            .semantics { contentDescription = label; if (valid) stateDescription = "Hợp lệ" },
                    )
                }
            }
            if (valid && error == null) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(Success), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
            if (password) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = if (show) "Ẩn mật khẩu" else "Hiện mật khẩu") { show = !show },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(if (show) R.drawable.login_ic_eye_off else R.drawable.login_ic_eye), null,
                        Modifier.size(20.dp), colorFilter = ColorFilter.tint(c.textMuted),
                    )
                }
            }
        }
        if (error != null) Text(error, style = AppType.caption, color = c.expense, modifier = Modifier.padding(start = 14.dp, top = 2.dp))
    }
}

/** Ba nhãn điều kiện mật khẩu (8 ký tự, chữ cái, chữ số): xanh lá có dấu tích khi đạt, xám khi chưa. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordRules(rules: List<Boolean>, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    val labels = listOf("Ít nhất 8 ký tự", "Có chữ cái", "Có chữ số")
    FlowRow(modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.zip(rules).forEach { (text, ok) ->
            Row(
                Modifier.heightIn(min = 24.dp).clip(CircleShape).background(if (ok) SuccessBg else c.containerHigh)
                    .semantics { stateDescription = if (ok) "Đã đạt" else "Chưa đạt" }
                    .padding(start = 5.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(if (ok) Success else c.outlineStrong.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(10.dp))
                }
                Text(text, style = AppType.caption.copy(fontSize = 11.sp, lineHeight = 14.sp), color = if (ok) SuccessText else c.textMuted)
            }
        }
    }
}

/** Ô đồng ý điều khoản: ô vuông bo 7dp tô xanh khi chọn, tên điều khoản đậm màu chính, báo lỗi đỏ bên dưới. */
@Composable
fun TermsCheck(checked: Boolean, onChange: (Boolean) -> Unit, error: Boolean, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    var policy by remember { mutableStateOf<Policy?>(null) }
    policy?.let { PolicyDialog(it) { policy = null } }
    val linkStyle = TextLinkStyles(SpanStyle(color = c.primary, fontWeight = FontWeight.SemiBold))
    val box = RoundedCornerShape(7.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier.size(22.dp).clip(box).background(if (checked) c.primary else c.card)
                    .then(if (checked) Modifier else Modifier.border(1.6.dp, if (error) c.expense else c.outlineStrong.copy(alpha = 0.6f), box)),
                contentAlignment = Alignment.Center,
            ) { if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
            Text(
                buildAnnotatedString {
                    append("Tôi đồng ý với ")
                    withLink(LinkAnnotation.Clickable("terms", linkStyle) { policy = Policy.TERMS }) {
                        append(Policy.TERMS.title)
                    }
                    append(" và ")
                    withLink(LinkAnnotation.Clickable("privacy", linkStyle) { policy = Policy.PRIVACY }) {
                        append(Policy.PRIVACY.title)
                    }
                },
                style = AppType.body.copy(fontSize = 12.5.sp, lineHeight = 18.sp), color = c.textMuted, modifier = Modifier.weight(1f),
            )
        }
        if (error) Text("Bạn cần đồng ý điều khoản để tiếp tục", style = AppType.caption, color = c.expense, modifier = Modifier.padding(start = 37.dp))
    }
}
