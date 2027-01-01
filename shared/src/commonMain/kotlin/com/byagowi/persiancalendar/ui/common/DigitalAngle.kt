package com.byagowi.persiancalendar.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
fun AngleDisplay(value: String, font: FontFamily, modifier: Modifier = Modifier, background: String = "888") {
    val style = TextStyle(fontFamily = font, fontSize = with(LocalDensity.current) { 20.dp.toSp() })
    val shape = RoundedCornerShape(4.dp)
    val glass = Brush.verticalGradient(0f to Color(0xff666666), .34f to Color.Black, 1f to Color.Black)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .clearAndSetSemantics { contentDescription = "$value°" }
                .height(36.dp)
                .border(1.dp, Color(0xff333333), shape)
                .background(glass, shape)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(background, color = Color(0x44ffffff), style = style)
            Text(value.padStart(background.length, '!'), color = Color.Green, style = style)
        }
    }
}
