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
    val Ink = Color(0xFF2D3748)
    val Muted = Color(0xFF585656)
    val Blue = Color(0xFFBDE0EB)
    val BlueDepth = Color(0xFF80AFC0)
    val Lilac = Color(0xFFE0CCEF)
    val LilacSurface = Color(0xFFF7F1FB)
    val Mint = Color(0xFFCBE6B4)
    val Solar = Color(0xFFFFE6A7)
    val AdultBlue = Color(0xFF527786)
}

@Composable
fun GameClayButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                   enabled: Boolean = true, showPlay: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(modifier.padding(bottom = 5.dp).background(
        if (enabled) GameColors.BlueDepth else Color(0xFFDDE3E8), RoundedCornerShape(20.dp))) {
        Button(onClick = onClick, enabled = enabled, interactionSource = source,
            modifier = Modifier.fillMaxWidth().offset(y = if (pressed) 4.dp else 0.dp).heightIn(min = 60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GameColors.Blue,
                contentColor = GameColors.Ink, disabledContainerColor = Color(0xFFE8EDF0), disabledContentColor = GameColors.Muted),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
            if (showPlay) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)) }
            Text(text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}
