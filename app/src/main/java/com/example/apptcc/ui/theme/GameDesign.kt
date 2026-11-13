package com.example.apptcc.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GameColors {
    val Ink = Color(0xFF1E293B)
    val Muted = Color(0xFF475569)
    val Purple = IdentidadeRoxo
    val PurpleDepth = IdentidadeRoxoForte
    val Blue = Color(0xFFDBEAFE)
    val BlueAccent = IdentidadeAzul
    val BlueDepth = Color(0xFF2563EB)
    val Lilac = Color(0xFFE4D7FF)
    val LilacSurface = Color(0xFFF5F0FF)
    val Mint = Color(0xFFDCFCE7)
    val Green = IdentidadeVerde
    val GreenDepth = IdentidadeVerdeForte
    val Orange = IdentidadeLaranja
    val OrangeDepth = IdentidadeLaranjaForte
    val Solar = Color(0xFFFFE6A7)
    val AdultBlue = Color(0xFF2563EB)
}

@Composable
fun GameClayButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                   enabled: Boolean = true, showPlay: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(modifier.padding(bottom = 5.dp).background(
        if (enabled) GameColors.OrangeDepth else Color(0xFFDDE3E8), RoundedCornerShape(20.dp))) {
        Button(onClick = onClick, enabled = enabled, interactionSource = source,
            modifier = Modifier.fillMaxWidth().offset(y = if (pressed) 4.dp else 0.dp).heightIn(min = 60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GameColors.Orange,
                contentColor = Color.White, disabledContainerColor = Color(0xFFE8EDF0), disabledContentColor = GameColors.Muted),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
            if (showPlay) { Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(6.dp)) }
            Text(text, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
    }
}
