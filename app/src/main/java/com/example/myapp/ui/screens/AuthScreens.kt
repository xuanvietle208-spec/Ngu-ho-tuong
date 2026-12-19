package com.example.myapp.ui.screens

import com.example.myapp.ui.GradientMark
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import android.content.res.Configuration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Savings
import com.example.myapp.ui.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.example.myapp.R
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.ui.viewmodel.LoginViewModel
import com.example.myapp.ui.viewmodel.RegisterViewModel
import com.example.myapp.ui.viewmodel.ForgotViewModel
import com.example.myapp.ui.viewmodel.LockViewModel
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.AppField
import com.example.myapp.ui.BtnStyle
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

/** Màn chào: hero 5 bạn quanh đồng xu với ba nhãn nổi, tiêu đề hai dòng, nút "Tạo tài khoản" và nút nhạt "Tôi đã có tài khoản". */
@Composable
fun IntroScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = if (maxWidth > maxHeight) 340.dp else 420.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HeroScene(IntroHeroSpec) { u ->
                // Giữ nhãn gọn khi chữ hệ thống quá lớn để không đè lên nhân vật.
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = minOf(d.fontScale, 1.15f))) {
                    IntroChip(Icons.Rounded.Savings, "Ngân sách", u, Modifier.align(Alignment.TopStart).offset(u * 8f, u * 54f))
                    IntroChip(Icons.Rounded.Groups, "Chia nhóm", u, Modifier.align(Alignment.TopEnd).offset(-u * 9f, u * 84f))
                    IntroChip(Icons.Rounded.CloudDone, "Ngoại tuyến", u, Modifier.align(Alignment.TopStart).offset(u * 11f, u * 292f))
                }
            }
            Column(
                Modifier.padding(horizontal = 24.dp).padding(top = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val head = AppType.headline.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tiền của mình,", style = head, color = c.text)
                    Text("quỹ của cả nhóm", style = head, color = c.primary)
                }
                Text(
                    "Ghi chép nhanh, đặt ngân sách,${if (LocalDensity.current.fontScale <= 1.15f) "\n" else " "}chia tiền với bạn bè thật dễ.",
                    style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.weight(1f))
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LoginButton("Tạo tài khoản", { nav.push(Route.Register) })
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(CircleShape).background(c.primaryDeep)
                        .clickable(role = Role.Button) { nav.push(Route.Login) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Tôi đã có tài khoản", style = AppType.button.copy(fontWeight = FontWeight.Bold), color = c.primary)
                }
            }
        }
    }
}

/** Nhãn nổi trắng bo tròn trên hero: ô icon bản C bên trái và tên tính năng đậm. */
@Composable
private fun IntroChip(icon: ImageVector, label: String, u: Dp, modifier: Modifier) {
    val c = AppTheme.colors
    Row(
        modifier.shadow(u * 6f, CircleShape, ambientColor = Color.Transparent, spotColor = Color(0xFF0A1E64).copy(alpha = 0.28f))
            .clip(CircleShape).background(c.card).padding(start = u * 4f, end = u * 10f, top = u * 4f, bottom = u * 4f),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 6f),
    ) {
        Box(Modifier.size(u * 24f).clip(CircleShape).background(c.primaryDeep), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(u * 15f))
        }
        Text(label, style = AppType.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = c.text, maxLines = 1)
    }
}

@Composable
fun LoginScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { LoginViewModel(auth) }
    val back = if (nav.stack.size > 1) ({ nav.pop() }) else null
    // Hướng màn hình lấy từ cấu hình máy, không suy từ kích thước: bàn phím hiện làm chiều cao co lại
    // và trên màn nhỏ (360 × 640) sẽ khiến "rộng hơn cao", bố cục bị đổi giữa chừng và bàn phím tự đóng.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg).imePadding()) {
        if (landscape) {
            // Xoay ngang: hero một nửa bên trái, biểu mẫu cuộn được bên phải để hero không chiếm hết màn hình.
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight()) { LoginHero(onBack = back) }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    LoginFormBody(vm)
                    Spacer(Modifier.weight(1f))
                    LoginFooter(onRegister = { nav.push(Route.Register) })
                }
            }
        } else {
            // Dọc: rộng tối đa 420dp để hero không giãn; cuộn được khi bàn phím mở; chân trang bám đáy khi nội dung ngắn.
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 420.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)) {
                LoginHero(onBack = back)
                LoginFormBody(vm)
                Spacer(Modifier.weight(1f))
                LoginFooter(onRegister = { nav.push(Route.Register) })
            }
        }
    }
}

/** Tiêu đề và thẻ biểu mẫu đăng nhập, dùng chung cho bố cục dọc và ngang. */
@Composable
private fun LoginFormBody(vm: LoginViewModel) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    LoginTitle()
    LoginCard(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LoginField("Email", vm.email, { vm.email = it }, "ten@email.com", R.drawable.login_ic_mail, error = vm.emailError, keyboardType = KeyboardType.Email)
            LoginField("Mật khẩu", vm.password, vm::onPassword, "Nhập mật khẩu", R.drawable.login_ic_lock, error = vm.passwordError, password = true)
            Text(
                "Quên mật khẩu?", style = AppType.labelLarge.copy(fontSize = 13.sp), color = c.primary,
                modifier = Modifier.align(Alignment.End).clip(CircleShape).clickable(role = Role.Button) { nav.push(Route.Forgot) }.padding(horizontal = 6.dp, vertical = 8.dp),
            )
            LoginButton(if (vm.busy) "Đang đăng nhập…" else "Đăng nhập", { vm.login { nav.reset(Route.Main) } }, enabled = !vm.busy)
        }
    }
}

/**
 * Màn tạo tài khoản (hướng A): phần đầu xanh có tiêu đề, thẻ form trắng nổi đè lên mép dưới,
 * ô nhập chia hai nhóm, mật khẩu có nhãn điều kiện, chân trang mời đăng nhập.
 */
@Composable
fun RegisterScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { RegisterViewModel(auth) }
    // Về màn đăng nhập: quay lại nếu vừa đi từ đó, nếu không thì mở mới.
    val toLogin = {
        if (nav.stack.getOrNull(nav.stack.lastIndex - 1)?.route == Route.Login) nav.pop() else nav.push(Route.Login)
    }
    val back = if (nav.stack.size > 1) ({ nav.pop() }) else null
    // Hướng màn hình lấy từ cấu hình máy, không suy từ kích thước: bàn phím hiện làm chiều cao co lại
    // và trên màn nhỏ (360 × 640) sẽ khiến "rộng hơn cao", bố cục bị đổi giữa chừng và bàn phím tự đóng.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg).imePadding()) {
        if (landscape) {
            // Xoay ngang: phần đầu bên trái, thẻ form cuộn được bên phải.
            Row(Modifier.fillMaxSize()) {
                RegisterHero(back, Modifier.weight(1f).fillMaxHeight(), bottomSpace = 24.dp, fillHeight = true)
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    RegisterCard(vm, Modifier.padding(horizontal = 14.dp).padding(top = 14.dp))
                    Spacer(Modifier.weight(1f))
                    LoginFooter(onRegister = toLogin, prompt = "Đã có tài khoản? ", action = "Đăng nhập")
                }
            }
        } else {
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 420.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)) {
                RegisterHero(back)
                RegisterCard(vm, Modifier.padding(horizontal = 14.dp).pullUp(36.dp))
                Spacer(Modifier.weight(1f))
                LoginFooter(onRegister = toLogin, prompt = "Đã có tài khoản? ", action = "Đăng nhập")
            }
        }
    }
}

/** Kéo phần tử lên `by` (đè lên phần phía trên) và bớt đúng chừng đó chiều cao để không để lại khoảng trống bên dưới. */
private fun Modifier.pullUp(by: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val o = by.roundToPx()
    layout(p.width, (p.height - o).coerceAtLeast(0)) { p.place(0, -o) }
}

/** Thẻ form trắng: nhóm "Thông tin của bạn", nhóm "Bảo mật", ô đồng ý điều khoản và nút tạo tài khoản. */
@Composable
private fun RegisterCard(vm: RegisterViewModel, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = Color.Transparent, spotColor = Color(0xFF14389F).copy(alpha = 0.3f))
            .background(c.card, shape).padding(horizontal = 10.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FormSection("Thông tin của bạn")
        RegisterField("Họ và tên", vm.name, { vm.name = it }, "Nguyễn Văn An", R.drawable.login_ic_user, valid = vm.nameOk, error = vm.nameError)
        RegisterField(
            "Email", vm.email, vm::onEmail, "ten@email.com", R.drawable.login_ic_mail,
            valid = vm.emailOk, error = vm.emailError, keyboardType = KeyboardType.Email,
        )
        FormSection("Bảo mật", Modifier.padding(top = 6.dp))
        RegisterField(
            "Mật khẩu", vm.password, { vm.password = it }, "Tối thiểu 8 ký tự", R.drawable.login_ic_lock,
            valid = vm.passwordRules.all { it }, error = vm.passwordError, password = true,
        )
        if (vm.password.isNotEmpty() || vm.passwordError != null) PasswordRules(vm.passwordRules)
        RegisterField(
            "Nhập lại mật khẩu", vm.confirm, { vm.confirm = it }, "Nhập lại mật khẩu", R.drawable.login_ic_lock,
            valid = vm.confirmOk, error = vm.confirmError, password = true,
        )
        TermsCheck(vm.agree, { vm.agree = it }, vm.agreeError, Modifier.padding(top = 2.dp))
        LoginButton(
            if (vm.busy) "Đang tạo…" else "Tạo tài khoản", { vm.register { nav.reset(Route.Main) } },
            Modifier.padding(horizontal = 4.dp).padding(top = 4.dp), enabled = !vm.busy,
        )
    }
}

@Composable
fun ForgotScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { ForgotViewModel(auth) }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Quên mật khẩu", onBack = { nav.pop() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GradientMark(Icons.Rounded.Mail, 80.dp)
            Text("Đặt lại mật khẩu", style = AppType.headline, color = c.text)
            Text("Nhập email đã đăng ký. Chúng tôi sẽ gửi liên kết đặt lại mật khẩu vào hộp thư của bạn.", style = AppType.body, color = c.textMuted)
            AppField("Email", vm.email, vm::onEmail, placeholder = "ten@email.com", keyboardType = KeyboardType.Email,
                error = vm.emailError)
            AppCard(fill = c.warningBg) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = c.warningText, modifier = Modifier.size(20.dp))
                    Text(
                        if (vm.sent) "Nếu ${vm.email} đã đăng ký, liên kết đã được gửi tới đó. Kiểm tra cả thư mục Spam."
                        else "Liên kết có hiệu lực trong 60 phút. Kiểm tra cả thư mục Spam nếu không thấy email.",
                        style = AppType.body, color = c.warningText,
                    )
                }
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(if (vm.busy) "Đang gửi…" else "Gửi liên kết", vm::send, enabled = !vm.busy)
            AppButton("Quay lại đăng nhập", { nav.pop() }, style = BtnStyle.Text)
        }
    }
}

/** S05: màn hình nhập PIN (demo: mã đúng là 1234). */
@Composable
fun LockScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { LockViewModel(auth) }
    Column(
        Modifier.fillMaxSize().background(c.bg).padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        GradientMark(Icons.Rounded.Lock, 72.dp)
        Spacer(Modifier.height(16.dp))
        Text("Nhập mã PIN", style = AppType.titleScreen.copy(fontSize = 24.sp, lineHeight = 32.sp), color = c.text)
        Spacer(Modifier.height(8.dp))
        Text(
            if (vm.wrong) "Sai mã PIN, thử lại (demo: 1234)" else "Xin chào ${vm.firstName}, nhập PIN để mở ứng dụng",
            style = AppType.body, color = if (vm.wrong) c.expense else c.textMuted, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            for (i in 0 until 4) {
                Box(
                    Modifier.size(16.dp).clip(CircleShape)
                        .background(if (i < vm.pin.length) c.primary else Color.Transparent)
                        .then(if (i < vm.pin.length) Modifier else Modifier.border(2.dp, c.outlineStrong, CircleShape)),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (r in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("fp", "0", "del"))) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (k in r) {
                        Box(
                            Modifier.size(76.dp).clip(CircleShape)
                                .background(if (k == "fp" || k == "del") Color.Transparent else c.card)
                                .clickable {
                                    when (k) {
                                        "del" -> vm.delete()
                                        "fp" -> nav.pop()
                                        else -> vm.press(k) { nav.pop() }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                "fp" -> Icon(Icons.Rounded.Fingerprint, "Dùng vân tay", tint = c.primary, modifier = Modifier.size(32.dp))
                                "del" -> Icon(Icons.AutoMirrored.Rounded.Backspace, "Xóa", tint = c.textMuted)
                                else -> Text(k, style = AppType.headline, color = c.text, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Quên mã PIN? Đăng nhập lại", style = AppType.labelLarge, color = c.primary, modifier = Modifier.clip(CircleShape).clickable { nav.reset(Route.Login) }.padding(horizontal = 12.dp, vertical = 12.dp))
    }
}
