package com.tuff.browser

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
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

val Accent = Color(0xFF7C5CFF)

/** iOS "liquid glass" yüzey: gerçek bulanıklık + mercek (Android 12+ / 13+); efekt kapalıysa yarı saydam düz cam. */
@Composable
fun Modifier.glass(shape: CornerBasedShape = CircleShape): Modifier {
    val dark = LocalIsDark.current
    val bd = LocalBackdrop.current
    val tint = if (dark) Color(0xFF1C1C24) else Color(0xFFF7F7FA)
    val edgeTop = if (dark) Color.White.copy(alpha = 0.40f) else Color.White
    val edgeBottom = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
    val real = bd != null && Store.lens && Build.VERSION.SDK_INT >= 31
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
        Modifier.width(size * aspect).height(size).glass(PillShape)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = glassContent().copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(size * 0.46f))
    }
}

val PillShape: CornerBasedShape = RoundedCornerShape(50)
val CardShape: CornerBasedShape = RoundedCornerShape(22.dp)
