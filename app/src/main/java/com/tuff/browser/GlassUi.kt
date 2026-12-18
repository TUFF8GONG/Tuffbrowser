package com.tuff.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cam metin düğmesi (hap biçimli). */
@Composable
fun GlassPill(label: String, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 44.dp, onClick: () -> Unit) {
    Box(modifier.height(height).bubble(onClick = onClick).glass(PillShape).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Text(label, color = glassContent(), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Cam seçim çipi: seçiliyken vurgu rengiyle boyanır. */
@Composable
fun GlassChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(38.dp).bubble(onClick = onClick).glass(PillShape)
            .then(if (selected) Modifier.background(Accent.copy(alpha = 0.55f), PillShape) else Modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = glassContent(), fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** Cam anahtar (aç/kapa). */
@Composable
fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val x = animateDpAsState(if (checked) 22.dp else 0.dp, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "sw").value
    Box(
        Modifier.width(54.dp).height(32.dp).bubble { onChange(!checked) }.glass(PillShape)
            .then(if (checked) Modifier.background(Accent.copy(alpha = 0.6f), PillShape) else Modifier)
            .padding(3.dp)
    ) {
        Box(Modifier.offset(x = x).size(26.dp).clip(CircleShape).background(Color.White))
    }
}

/**
 * Baloncuk dokunuşu: basınca balon gibi basık/geniş olur, bırakınca yaylanıp aşırıya kaçarak yerine döner.
 * `glass(...)` gibi çizim değiştiricilerinden ÖNCE yazılmalı ki cam da birlikte esnesin.
 */
fun Modifier.bubble(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed = src.collectIsPressedAsState().value
    val spec = spring<Float>(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium)
    val sx = animateFloatAsState(if (pressed) 1.07f else 1f, spec, label = "bsx").value
    val sy = animateFloatAsState(if (pressed) 0.84f else 1f, spec, label = "bsy").value
    this.clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
        .graphicsLayer { scaleX = sx; scaleY = sy }
}

// ---------------------------------------------------------------- iOS tarzı hareket

/** iOS'un sayfa geçişlerindeki yumuşak "yavaşlayarak oturma" eğrisi. */
val IosEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
/** Hafif yaylanan genel geçiş (paneller, genişleyen bölümler). */
fun <T> iosSpring() = spring<T>(dampingRatio = 0.82f, stiffness = 380f)
/** Biraz aşırıya kaçıp oturan "pop" (menü, diyalog, baloncuk). */
fun <T> iosPop() = spring<T>(dampingRatio = 0.66f, stiffness = 420f)

/** iOS uyarı penceresi: ekrana 1.1x'ten küçülerek oturur, arka plan solarak kararır. */
@Composable
fun IosDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = null,
) {
    var shown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { shown = true }
    Dialog(onDismissRequest = { scope.launch { shown = false; delay(150); onDismissRequest() } }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(iosPop(), 1.12f),
            exit = fadeOut(tween(140)) + scaleOut(tween(150), 0.94f)
        ) {
            val dark = Store.effective != ThemeMode.LIGHT
            val fg = if (dark) Color.White else Color(0xFF111114)
            val bg = if (dark) androidx.compose.ui.graphics.lerp(themeBase(), Color.White, 0.09f) else Color(0xFFF7F7FA)
            CompositionLocalProvider(LocalContentColor provides fg) {
                Column(
                    Modifier.padding(horizontal = 32.dp).widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(26.dp)).background(bg)
                        .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.30f else 0.9f), Color.White.copy(alpha = 0.05f))), RoundedCornerShape(26.dp))
                        .padding(start = 22.dp, end = 14.dp, top = 22.dp, bottom = 10.dp)
                ) {
                    if (title != null) { androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold)) { title() }; Spacer(Modifier.height(10.dp)) }
                    if (text != null) { Box(Modifier.padding(end = 8.dp)) { text() }; Spacer(Modifier.height(8.dp)) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (dismissButton != null) dismissButton()
                        confirmButton()
                    }
                }
            }
        }
    }
}
