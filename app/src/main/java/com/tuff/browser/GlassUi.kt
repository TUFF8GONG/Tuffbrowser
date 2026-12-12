package com.tuff.browser

import androidx.compose.animation.core.animateDpAsState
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
    Box(modifier.height(height).glass(PillShape).clickable(onClick = onClick).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Text(label, color = glassContent(), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Cam seçim çipi: seçiliyken vurgu rengiyle boyanır. */
@Composable
fun GlassChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(38.dp).glass(PillShape)
            .then(if (selected) Modifier.background(Accent.copy(alpha = 0.55f), PillShape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = glassContent(), fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** Cam anahtar (aç/kapa). */
@Composable
fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val x = animateDpAsState(if (checked) 22.dp else 0.dp, label = "sw").value
    Box(
        Modifier.width(54.dp).height(32.dp).glass(PillShape)
            .then(if (checked) Modifier.background(Accent.copy(alpha = 0.6f), PillShape) else Modifier)
            .clickable { onChange(!checked) }.padding(3.dp)
    ) {
        Box(Modifier.offset(x = x).size(26.dp).clip(CircleShape).background(Color.White))
    }
}
