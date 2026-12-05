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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GameColors {
    val Ink = LudikoInkPrimary
    val Muted = LudikoInkSecondary
    val Purple = LudikoLilacPrimary
    val PurpleDepth = LudikoLilacDeep
    val Blue = LudikoTealSoft
    val BlueAccent = LudikoTealPrimary
    val BlueDepth = LudikoTealDeep
    val Lilac = LudikoLilacSoft
    val LilacSurface = LudikoLilacSurface
    val Mint = LudikoGreenSoft
    val Green = LudikoGreenStrong
    val GreenDepth = LudikoGreenDeep
    val Orange = LudikoOrange
    val OrangeDepth = LudikoOrangeShadow
    val Solar = LudikoStarSurface
    val AdultBlue = LudikoTealPrimary
}

@Composable
fun GameClayButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                   enabled: Boolean = true, showPlay: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val buttonShape = RoundedCornerShape(LudikoRadius.Card)
    Box(modifier.padding(bottom = LudikoElevation.ToyDepthLarge).background(
        if (enabled) GameColors.OrangeDepth else LudikoTealBorderSoft, buttonShape)) {
        Button(onClick = onClick, enabled = enabled, interactionSource = source,
            modifier = Modifier.fillMaxWidth().offset(y = if (pressed) LudikoElevation.ToyDepth else LudikoElevation.None).heightIn(min = 60.dp),
            shape = buttonShape,
            colors = ButtonDefaults.buttonColors(containerColor = GameColors.Orange,
                contentColor = GameColors.Ink, disabledContainerColor = LudikoDisabledSurface, disabledContentColor = GameColors.Muted),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
            if (showPlay) { Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(6.dp)) }
            Text(text, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
    }
}
