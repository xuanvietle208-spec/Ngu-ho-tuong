package com.example.myapp.ui.screens

import com.example.myapp.ui.Spinner
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.semantics.Role
import com.example.myapp.R
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

/** Tiêu đề giữa trang: "Chào bạn trở lại" đậm 25sp và dòng phụ 13sp (18,75 / 9,75 của thiết kế ×4/3). */
@Composable
fun LoginTitle(
    modifier: Modifier = Modifier,
    title: String = "Chào bạn trở lại",
    subtitle: String = "Đăng nhập để tiếp tục",
) {
    val c = AppTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            title,
            style = AppType.headline.copy(fontSize = 25.sp, lineHeight = 33.sp),
            color = c.text, textAlign = TextAlign.Center,
        )
        Text(
            subtitle,
            style = AppType.body.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = c.textMuted, textAlign = TextAlign.Center,
        )
    }
}

/** Thẻ trắng chứa form: bo 30dp, đệm 16dp, bóng xanh đậm nhạt (22,5 / 12 của thiết kế ×4/3). */
@Composable
fun LoginCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = AppTheme.colors
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier.fillMaxWidth()
            .shadow(16.dp, shape, ambientColor = Color.Transparent, spotColor = Color(0xFF14389F).copy(alpha = 0.36f))
            .background(c.card, shape)
            .padding(16.dp),
    ) { content() }
}

/**
 * Ô nhập kiểu Figma: nền xám xanh nhạt, bo 20dp, cao 62dp; bên trái là ô tròn trắng chứa icon xanh,
 * giữa là nhãn nhỏ đậm phía trên giá trị. Viền xanh khi đang nhập, đỏ khi có lỗi.
 */
@Composable
fun LoginField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    val c = AppTheme.colors
    var show by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val shape = RoundedCornerShape(20.dp)
    val borderColor = when {
        error != null -> c.expense
        focused -> c.primary
        else -> Color.Transparent
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 62.dp)
                .clip(shape).background(c.container)
                .border(BorderStroke(1.dp, borderColor), shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focus.requestFocus() }
                .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(c.card), contentAlignment = Alignment.Center) {
                Image(painterResource(icon), null, Modifier.size(19.dp), colorFilter = ColorFilter.tint(c.primary))
            }
            Column(Modifier.weight(1f)) {
                Text(label, style = AppType.caption.copy(fontSize = 11.sp, lineHeight = 15.sp), color = if (error != null) c.expense else c.text)
                Box {
                    if (value.isEmpty()) Text(placeholder, style = AppType.body.copy(fontSize = 15.sp, lineHeight = 20.sp), color = c.textMuted)
                    BasicTextField(
                        value = value, onValueChange = onChange, singleLine = true,
                        textStyle = AppType.body.copy(fontSize = 15.sp, lineHeight = 20.sp, color = c.text),
                        cursorBrush = SolidColor(c.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
                        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }
                            .semantics { contentDescription = label },
                    )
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
        if (error != null) Text(error, style = AppType.caption, color = c.expense, modifier = Modifier.padding(start = 12.dp, top = 4.dp))
    }
}

/**
 * Nút "Đăng nhập" dạng viên thuốc cao 54dp, nền gradient xanh 134° có bóng xanh, chữ trắng đậm 16sp
 * và một ô tròn mờ chứa mũi tên → sát mép phải.
 */
@Composable
fun LoginButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
    val shape = CircleShape
    Box(
        modifier.fillMaxWidth().heightIn(min = 54.dp).alpha(if (enabled) 1f else 0.38f)
            .shadow(10.dp, shape, ambientColor = Color.Transparent, spotColor = Color(0xFF2563EB).copy(alpha = 0.38f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF3B7BFF), Color(0xFF1D4ED8)), Offset.Zero, Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppType.button.copy(fontWeight = FontWeight.Bold), color = Color.White)
        Box(
            Modifier.align(Alignment.CenterEnd).padding(end = 7.dp).size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            // Mũi tên vẽ bằng vector (không dùng ký tự "→") để luôn nằm chính giữa vòng tròn, không lệch theo dòng chữ của phông.
            if (loading) Spinner(Color.White) else Image(painterResource(R.drawable.login_ic_arrow), null, Modifier.size(20.dp))
        }
    }
}

/** Chân trang: dòng mời đăng ký (14sp, "Đăng ký" xanh đậm). Không có dòng ghi chú đồng bộ vì app chỉ hỗ trợ sao lưu thủ công. */
@Composable
fun LoginFooter(
    onRegister: () -> Unit,
    modifier: Modifier = Modifier,
    prompt: String = "Chưa có tài khoản? ",
    action: String = "Đăng ký",
) {
    val c = AppTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 24.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(prompt, style = AppType.body, color = c.textMuted, modifier = Modifier.weight(1f, fill = false))
            Text(
                action, style = AppType.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.primary, softWrap = false,
                modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onRegister).padding(horizontal = 6.dp, vertical = 8.dp),
            )
        }
    }
}
