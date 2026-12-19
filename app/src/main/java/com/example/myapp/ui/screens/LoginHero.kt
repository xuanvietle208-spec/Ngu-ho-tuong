package com.example.myapp.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.example.myapp.R
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import com.example.myapp.ui.theme.AppType
import androidx.compose.foundation.layout.fillMaxHeight
import com.example.myapp.ui.theme.AppTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Bố cục phần đầu: chiều cao, tỉ lệ k của nhóm nhân vật quanh tâm (135; cy), sao và đồng xu (x, y, cỡ) đều theo đơn vị thiết kế. */
class HeroSpec(
    val height: Float = 238.5f,
    val k: Float = 1f,
    val cy: Float = 112.5f,
    val sparkles: List<Triple<Float, Float, Float>> = listOf(Triple(69f, 55.5f, 9f), Triple(202.5f, 123f, 7.5f)),
    val coins: List<Triple<Float, Float, Float>> = listOf(Triple(34.5f, 88.5f, 19.5f), Triple(222f, 69f, 13.5f), Triple(229.5f, 160.5f, 10.5f)),
)

/** Bố cục màn chào (ảnh thiết kế 338 px rộng): hero cao 360, nhóm nhân vật to gấp 1,45 và tâm hạ xuống y = 177. */
val IntroHeroSpec = HeroSpec(
    height = 360f, k = 1.45f, cy = 177f,
    sparkles = listOf(Triple(55f, 110f, 9f), Triple(245f, 165f, 7.5f), Triple(177f, 311f, 7.5f)),
    coins = listOf(Triple(217f, 57f, 11f), Triple(32f, 157f, 13f), Triple(241f, 263f, 24f)),
)

/**
 * Phần đầu màn đăng nhập theo thiết kế Figma (khung 270 × 238,5, tỉ lệ 360 × 318 dp).
 * Mọi kích thước đo theo "đơn vị thiết kế" u = chiều rộng / 270 để co giãn theo màn hình.
 */
@Composable
fun LoginHero(modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) = HeroScene(HeroSpec(), modifier, onBack)

/** Phần đầu dùng chung cho đăng nhập và màn chào; `overlay` vẽ thêm phần tử nổi (nhận u) lên trên cùng. */
@Composable
fun HeroScene(
    spec: HeroSpec, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null,
    overlay: @Composable BoxScope.(u: Dp) -> Unit = {},
) {
    val c = AppTheme.colors
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val u = maxWidth / 270f
        Box(Modifier.fillMaxWidth().height(u * spec.height).clipToBounds()) {
            Canvas(Modifier.matchParentSize()) {
                drawHeroBackground(c.hero, c.heroEnd, spec.height)
                drawRings(spec)
                drawGlowDisc(spec)
                drawWave(c.bg, spec.height - 52.5f)
            }
            HeroIllustration(u, spec)
            HeroSparkles(u, spec)
            HeroCoins(u, spec)
            if (onBack != null) HeroBackButton(u, onBack)
            overlay(u)
        }
    }
}

/** Nền gradient xanh 162° kèm ba vệt sáng tròn như thiết kế. */
private fun DrawScope.drawHeroBackground(start: Color, end: Color, h: Float) {
    val s = size.width / 270f
    val angle = Math.toRadians(162.18)
    val dx = sin(angle).toFloat()
    val dy = (-cos(angle)).toFloat()
    val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val mid = Offset(size.width / 2f, size.height / 2f)
    drawRect(
        Brush.linearGradient(
            0.085f to start, 0.915f to end,
            start = Offset(mid.x - dx * half, mid.y - dy * half),
            end = Offset(mid.x + dx * half, mid.y + dy * half),
        ),
    )
    glow(Color(0xFF14389F).copy(alpha = 0.65f), Offset(108f * s, h * s), 158.6f * s)
    glow(Color(0xFF7896FF).copy(alpha = 0.55f), Offset(259.2f * s, 104.94f * s), 140f * s)
    glow(Color(0xFF60BEFF).copy(alpha = 0.55f), Offset(32.4f * s, 42.93f * s), 141.6f * s)
}

private fun DrawScope.glow(color: Color, center: Offset, radius: Float) {
    drawRect(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = radius))
}

// Hai lớp sóng ở chân phần đầu (khung 270 × 52,5 đặt tại y = 188,25 của thiết kế).
private val WaveBack = PathParser()
    .parsePathString("M0 25.5C45 2.99999 90 5.99999 142.5 22.5C195 39 232.5 43.5 270 16.5V52.5H0V25.5Z").toPath()
private val WaveFront = PathParser()
    .parsePathString("M0 36C52.5 16.5 97.5 22.5 150 36C202.5 49.5 232.5 49.5 270 30V52.5H0V36Z").toPath()

/** Lớp sóng sau mờ trắng 16%, lớp sóng trước trùng màu nền để phần đầu "chảy" vào thân trang. */
private fun DrawScope.drawWave(background: Color, top: Float) {
    val s = size.width / 270f
    withTransform({
        translate(0f, top * s)
        scale(s, s, pivot = Offset.Zero)
    }) {
        drawPath(WaveBack, Color.White.copy(alpha = 0.16f))
        drawPath(WaveFront, background)
    }
}

/** Hai vòng tròn đồng tâm sau minh họa: vòng ngoài nét đứt, vòng trong nét liền (tâm tại 135; 112,5). */
private fun DrawScope.drawRings(spec: HeroSpec) {
    val s = size.width / 270f
    val k = spec.k
    val center = Offset(135f * s, spec.cy * s)
    drawCircle(
        Color.White.copy(alpha = 0.16f), radius = 91.5f * k * s, center = center,
        style = Stroke(width = 0.6f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.4f * s, 2.4f * s))),
    )
    drawCircle(Color.White.copy(alpha = 0.22f), radius = 72.375f * k * s, center = center, style = Stroke(width = 0.6f * s))
}

/** Đĩa sáng mờ (đường kính 120) nằm sau nhóm nhân vật, đậm ở tâm và nhạt dần ra mép. */
private fun DrawScope.drawGlowDisc(spec: HeroSpec) {
    val s = size.width / 270f
    val center = Offset(135f * s, spec.cy * s)
    val r = 60f * spec.k * s
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.1f)), center = center, radius = r),
        radius = r, center = center,
    )
}

/** Năm bạn quanh đồng xu: ảnh 117,96 × 102,56 đặt tại (76,02; 62,92), có bóng xanh đậm phía dưới. */
@Composable
private fun HeroIllustration(u: Dp, spec: HeroSpec) {
    val k = spec.k
    Box(
        Modifier.offset(u * (135f - 55.247f * k), u * (spec.cy - 1.5f * k - 55.247f * k)).size(u * 110.494f * k)
            .shadow(u * 10f, CircleShape, ambientColor = Color.Transparent, spotColor = Color(0xFF0A1E64).copy(alpha = 0.38f))
            .background(Color(0xFFDCE7FE), CircleShape),
    )
    Image(
        painterResource(R.drawable.login_crew), contentDescription = null,
        modifier = Modifier.offset(u * (135f + (76.02f - 135f) * k), u * (spec.cy + (62.92f - 112.5f) * k)).size(u * 117.964f * k, u * 102.557f * k),
    )
}

/** Hai ngôi sao lấp lánh trắng (9 và 7,5) hai bên nhóm nhân vật. */
@Composable
private fun HeroSparkles(u: Dp, spec: HeroSpec) {
    for ((x, y, size) in spec.sparkles) Image(painterResource(R.drawable.login_sparkle), null, Modifier.offset(u * x, u * y).size(u * size))
}

/** Ba đồng xu vàng nổi (19,5 / 13,5 / 10,5) với bóng xanh đậm nhẹ. */
@Composable
private fun HeroCoins(u: Dp, spec: HeroSpec) {
    for ((x, y, size) in spec.coins) Coin(u, x, y, size)
}

@Composable
private fun Coin(u: Dp, x: Float, y: Float, size: Float) {
    Image(
        painterResource(R.drawable.login_coin), null,
        Modifier.offset(u * x, u * y).size(u * size)
            .shadow(u * (size / 6f), CircleShape, ambientColor = Color.Transparent, spotColor = Color(0xFF0A1E64).copy(alpha = 0.28f)),
    )
}

/** Nút quay lại tròn 30 mờ trắng 16% ở góc trên trái, chỉ hiện khi có màn trước để quay về. */
@Composable
private fun HeroBackButton(u: Dp, onBack: () -> Unit) {
    Box(
        Modifier.offset(u * 12f, u * 27f).size(u * 30f).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClickLabel = "Quay lại", role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.login_ic_back), "Quay lại", Modifier.size(u * 16.5f))
    }
}

/**
 * Phần đầu màn tạo tài khoản (hướng A): nền gradient như màn đăng nhập, tiêu đề trắng bên trái,
 * nhóm năm bạn trong vòng tròn bên phải, hai nhãn lợi ích bên dưới. Chừa `bottomSpace` để thẻ form nổi đè lên.
 * `fillHeight` (khi xoay ngang): phần đầu cao hết màn, tiêu đề và nhãn nằm giữa theo chiều dọc.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterHero(onBack: (() -> Unit)?, modifier: Modifier = Modifier, bottomSpace: Dp = 52.dp, fillHeight: Boolean = false) {
    val c = AppTheme.colors
    Box(
        modifier.fillMaxWidth().clipToBounds()
            .drawBehind { drawHeroBackground(c.hero, c.heroEnd, size.height / (size.width / 270f)) },
    ) {
        Column(Modifier.fillMaxWidth().then(if (fillHeight) Modifier.fillMaxHeight() else Modifier).padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bottomSpace)) {
            if (onBack != null) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClickLabel = "Quay lại", role = Role.Button, onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Image(painterResource(R.drawable.login_ic_back), "Quay lại", Modifier.size(22.dp)) }
            } else Spacer(Modifier.height(40.dp))
            if (fillHeight) Spacer(Modifier.weight(1f))
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tạo tài khoản", style = AppType.headline.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold), color = Color.White)
                    Text(
                        "Chỉ mất một phút để bắt đầu quản lý chi tiêu cùng bạn bè",
                        style = AppType.body.copy(fontSize = 13.sp, lineHeight = 18.sp), color = Color.White.copy(alpha = 0.85f),
                    )
                }
                CrewBadge(Modifier.padding(start = 16.dp, end = 8.dp))
            }
            FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HeroChip("Miễn phí")
                HeroChip("Dùng cả khi offline")
            }
            if (fillHeight) Spacer(Modifier.weight(1.4f))
        }
    }
}

/** Nhóm năm bạn trong đĩa tròn 76dp có bóng, quanh là hai vòng mờ, hai đồng xu và hai ngôi sao. */
@Composable
private fun CrewBadge(modifier: Modifier = Modifier) {
    val d = 76.dp
    Box(
        modifier.size(d).drawBehind {
            val r = size.minDimension
            drawCircle(Color.White.copy(alpha = 0.16f), radius = r * 0.61f)
            drawCircle(Color.White.copy(alpha = 0.24f), radius = r * 0.70f, style = Stroke(width = 1.dp.toPx()))
            drawCircle(
                Color.White.copy(alpha = 0.18f), radius = r * 0.90f,
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
            )
        },
    ) {
        Box(
            Modifier.matchParentSize()
                .shadow(10.dp, CircleShape, ambientColor = Color.Transparent, spotColor = Color(0xFF0A1E64).copy(alpha = 0.4f))
                .clip(CircleShape).background(Color(0xFFDCE7FE)),
        ) {
            Image(painterResource(R.drawable.login_crew), null, Modifier.align(Alignment.BottomCenter).offset(y = 2.dp).size(76.dp, 66.dp))
        }
        Image(painterResource(R.drawable.login_coin), null, Modifier.offset((-18).dp, (-28).dp).size(13.dp))
        Image(painterResource(R.drawable.login_coin), null, Modifier.offset(68.dp, 84.dp).size(10.dp))
        Image(painterResource(R.drawable.login_sparkle), null, Modifier.offset(62.dp, (-32).dp).size(8.dp))
        Image(painterResource(R.drawable.login_sparkle), null, Modifier.offset((-14).dp, 92.dp).size(7.dp))
    }
}

/** Nhãn lợi ích trên nền xanh: chữ trắng đậm, nền trắng mờ 16%, viền trắng mờ. */
@Composable
private fun HeroChip(text: String) {
    Text(
        text, style = AppType.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = Color.White,
        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
