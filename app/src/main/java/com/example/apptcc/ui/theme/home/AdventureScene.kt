package com.example.apptcc.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp

/** Cenário vetorial que acompanha a largura disponível, sem imagens esticadas. */
@Composable
internal fun AdventureScene(category: String, emoji: String, modifier: Modifier = Modifier) {
    val letters = category.contains("portug", true)
    Box(modifier.background(Color(0xFFE6F3F8)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            drawCircle(Color(0xFFFFE7A0), h * .18f, Offset(w * .82f, h * .32f))
            drawCircle(Color.White.copy(alpha = .8f), h * .07f, Offset(w * .24f, h * .25f))
            val hill = Path().apply {
                moveTo(0f, h * .88f); cubicTo(w * .25f, h * .7f, w * .57f, h * .89f, w, h * .83f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(hill, Color(0xFFBDE6CF))
            fun tree(x: Float, scale: Float) {
                drawRoundRect(Color(0xFFAC8B66), Offset(x - h * .023f, h * .43f), Size(h * .046f, h * .49f), CornerRadius(h * .025f))
                drawCircle(Color(0xFF4D9C80), h * .23f * scale, Offset(x + h * .035f, h * .39f))
                drawCircle(Color(0xFF65BC99), h * .23f * scale, Offset(x, h * .38f))
            }
            tree(w * .13f, 1f); tree(w * .88f, .78f)
            if (letters) {
                val unit = h * .017f; val x = w * .4f; val y = h * .55f
                drawRoundRect(Color(0xFF298C7A), Offset(x, y), Size(unit * 18f, unit * 9f), CornerRadius(unit * 2f))
                drawRoundRect(Color(0xFF3D9B84), Offset(x + unit * 15f, y - unit * 8f), Size(unit * 12f, unit * 17f), CornerRadius(unit))
                drawRoundRect(Color(0xFF48307A), Offset(x + unit * 14f, y - unit * 10f), Size(unit * 15f, unit * 3f), CornerRadius(unit))
                drawRoundRect(Color(0xFFBDE0EB), Offset(x + unit * 19f, y - unit * 6f), Size(unit * 5f, unit * 7f), CornerRadius(unit))
                drawRoundRect(Color(0xFFFFD462), Offset(x + unit * 2f, y - unit * 5f), Size(unit * 4f, unit * 7f), CornerRadius(unit))
                drawRoundRect(Color(0xFFD45540), Offset(x + unit * 1f, y - unit * 9f), Size(unit * 4f, unit * 3f), CornerRadius(unit))
                drawLine(Color(0xFFFFD462), Offset(x - unit, y + unit * 7f), Offset(x + unit * 27f, y + unit * 7f), unit * 1.5f)
                listOf(5f, 14f, 23f).forEach { n ->
                    val center = Offset(x + unit * n, y + unit * 10f)
                    drawCircle(Color(0xFFD45540), unit * 4f, center)
                    drawCircle(Color(0xFFFFD462), unit * 3f, center, style = Stroke(unit))
                    drawCircle(Color(0xFFFFD462), unit, center)
                }
                listOf(Offset(x + unit * 4f, y - unit * 14f), Offset(x + unit * 9f, y - unit * 18f), Offset(x + unit * 15f, y - unit * 19f)).forEach {
                    drawCircle(Color(0xFF57BCB9), unit * 2.5f, it)
                }
            }
        }
        if (!letters) Text(emoji, fontSize = 58.sp)
    }
}
