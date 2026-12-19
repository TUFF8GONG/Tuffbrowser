package com.tuff.browser

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

val LocalIsDark = staticCompositionLocalOf { true }
/** Cam yüzeylerin örnekleyeceği arka plan (web içeriği). Cam yüzeyler bu katmanın KARDEŞİ olmalı, içinde değil. */
val LocalBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
/** Uzun kaydırılan listelerde (Ayarlar, Geçmiş…) yüzlerce bulanıklık yerine düz yarı saydam cam çizilir: kaydırma akıcı kalır. */
val LocalLiteGlass = staticCompositionLocalOf { false }

val Accent: Color get() = when (Store.effective) {
    ThemeMode.RED -> Color(0xFFFF6B6B)
    ThemeMode.YELLOW -> Color(0xFFD4B14E)
    ThemeMode.AMOLED -> Color(0xFF64B5F6)
    ThemeMode.LIGHT -> Color(0xFF1E88E5)
    else -> Color(0xFF7C5CFF)
}

/** Temaya göre sayfa/zemin rengi (cam yüzeylerin örneklediği taban). */
fun themeBase(): Color = when (Store.effective) {
    ThemeMode.RED -> Color(0xFF140204)
    ThemeMode.YELLOW -> Color(0xFF13100A)
    ThemeMode.AMOLED -> Color.Black
    ThemeMode.LIGHT -> Color.White
    else -> Color(0xFF0B0D2A)
}

/** Panellerin ve başlangıç sayfasının duvar kâğıdı; AMOLED'de düz siyah. */
@Composable
fun Wallpaper(land: Boolean) {
    val res: Int? = when (Store.effective) {
        ThemeMode.RED -> if (land) R.drawable.bg_red_land else R.drawable.bg_red_port
        ThemeMode.YELLOW -> if (land) R.drawable.bg_yellow_land else R.drawable.bg_yellow_port
        ThemeMode.AMOLED -> null
        else -> if (land) R.drawable.bg_glass_land else R.drawable.bg_glass_port
    }
    if (res != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(res), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    else Box(Modifier.fillMaxSize().background(Color.Black))
}

/** iOS "liquid glass" yüzey: gerçek bulanıklık + mercek (Android 12+ / 13+); efekt kapalıysa yarı saydam düz cam. */
@Composable
fun Modifier.glass(shape: CornerBasedShape = CircleShape): Modifier {
    val dark = LocalIsDark.current
    val bd = LocalBackdrop.current
    val tint = if (dark) when (Store.effective) {
        ThemeMode.RED -> Color(0xFF2A0508)
        ThemeMode.YELLOW -> Color(0xFF241B05)
        ThemeMode.AMOLED -> Color(0xFF1C1C1E)
        else -> Color(0xFF1C1C24)
    } else Color(0xFFF7F7FA)
    val edgeTop = if (dark) Color.White.copy(alpha = 0.40f) else Color.White
    val edgeBottom = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
    val real = bd != null && Store.lens && Build.VERSION.SDK_INT >= 31 && !LocalLiteGlass.current
    return if (real) {
        this.drawBackdrop(
            backdrop = bd!!,
            shape = { shape },
            effects = {
                vibrancy()
                blur(10.dp.toPx())
                if (Build.VERSION.SDK_INT >= 33) lens(10.dp.toPx(), 16.dp.toPx(), true, true)
            },
            onDrawSurface = { drawRect(tint.copy(alpha = if (dark) 0.34f else 0.42f)) }
        ).border(0.8.dp, Brush.verticalGradient(listOf(edgeTop, edgeBottom)), shape)
    } else {
        this
            .shadow(if (dark) 0.dp else 10.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .clip(shape)
            .background(tint.copy(alpha = if (dark) 0.86f else 0.88f))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.5f), Color.Transparent)))
            .border(0.8.dp, Brush.verticalGradient(listOf(edgeTop, edgeBottom)), shape)
    }
}

@Composable
fun glassContent(): Color = if (LocalIsDark.current) Color.White else Color(0xFF111114)

@Composable
fun GlassButton(icon: ImageVector, desc: String, size: Dp = 48.dp, enabled: Boolean = true, aspect: Float = 1.4f, onClick: () -> Unit) {
    Box(
        Modifier.width(size * aspect).height(size).bubble(enabled = enabled, onClick = onClick).glass(PillShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = glassContent().copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(size * 0.46f))
    }
}

val PillShape: CornerBasedShape = RoundedCornerShape(50)
val CardShape: CornerBasedShape = RoundedCornerShape(22.dp)
