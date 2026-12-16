package com.tuff.browser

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
