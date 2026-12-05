package com.example.apptcc.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
object LudikoRadius {
    val Micro = 4.dp
    val Small = 8.dp
    val Chip = 12.dp
    val Compact = 14.dp
    val Input = 16.dp
    val Button = 18.dp
    val Card = 20.dp
    val CardComfort = 22.dp
    val CardLarge = 24.dp
    val Hero = 26.dp
    val Modal = 28.dp
    val Stage = 30.dp
    val StageLarge = 32.dp
    val Pill = 999.dp
}

@Immutable
object LudikoElevation {
    val None = 0.dp
    val Subtle = 1.dp
    val Card = 2.dp
    val Action = 3.dp
    val Raised = 4.dp
    val Floating = 6.dp
    val Modal = 12.dp
    val ToyDepth = 4.dp
    val ToyDepthLarge = 5.dp
}

@Immutable
object LudikoBorders {
    val Hairline = 1.dp
    val Standard = 1.5.dp
    val Tactile = 2.dp
    val Emphasis = 2.5.dp
}

val LudikoPillShape = CircleShape

val LudikoShapes = Shapes(
    extraSmall = RoundedCornerShape(LudikoRadius.Chip),
    small = RoundedCornerShape(LudikoRadius.Input),
    medium = RoundedCornerShape(LudikoRadius.Card),
    large = RoundedCornerShape(LudikoRadius.CardLarge),
    extraLarge = RoundedCornerShape(LudikoRadius.Modal)
)
