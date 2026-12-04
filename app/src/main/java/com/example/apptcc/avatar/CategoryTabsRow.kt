package com.example.apptcc.avatar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoError
import com.example.apptcc.ui.theme.LudikoGreen
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoGreenStrong
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoOrange
import com.example.apptcc.ui.theme.LudikoOrangeShadow
import com.example.apptcc.ui.theme.LudikoOrangeSoft
import com.example.apptcc.ui.theme.LudikoRose
import com.example.apptcc.ui.theme.LudikoRoseDeep
import com.example.apptcc.ui.theme.LudikoRoseSurface
import com.example.apptcc.ui.theme.LudikoSage
import com.example.apptcc.ui.theme.LudikoStarBorder
import com.example.apptcc.ui.theme.LudikoStarGold
import com.example.apptcc.ui.theme.LudikoStarSurface
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealDeep
import com.example.apptcc.ui.theme.LudikoTealHover
import com.example.apptcc.ui.theme.LudikoTealPrimary
import com.example.apptcc.ui.theme.LudikoTealSoft
import com.example.apptcc.ui.theme.LudikoTealSurface

private val BinderTabShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomStart = 12.dp,
    bottomEnd = 12.dp
)

@Immutable
internal data class CategoryTabVisual(
    val category: AvatarCategory,
    val shortLabel: String,
    val activeFill: Color,
    val activeShadow: Color,
    val iconFill: Color
)

private val OrderedCategoryTabs: List<CategoryTabVisual> = listOf(
    CategoryTabVisual(
        category = AvatarCategory.ROUPA,
        shortLabel = "Roupas",
        activeFill = LudikoLilacSoft,
        activeShadow = LudikoLilacPrimary,
        iconFill = LudikoLilac
    ),
    CategoryTabVisual(
        category = AvatarCategory.ACESSORIO_CABECA,
        shortLabel = "Chapéus",
        activeFill = LudikoStarSurface,
        activeShadow = LudikoStarGold,
        iconFill = LudikoStarBorder
    ),
    CategoryTabVisual(
        category = AvatarCategory.OCULOS,
        shortLabel = "Óculos",
        activeFill = LudikoTealSurface,
        activeShadow = LudikoTealPrimary,
        iconFill = LudikoTealHover
    ),
    CategoryTabVisual(
        category = AvatarCategory.CABELO,
        shortLabel = "Cabelos",
        activeFill = LudikoRoseSurface,
        activeShadow = LudikoRoseDeep,
        iconFill = LudikoRose
    ),
    CategoryTabVisual(
        category = AvatarCategory.CALCADO,
        shortLabel = "Calçados",
        activeFill = LudikoOrangeSoft,
        activeShadow = LudikoOrangeShadow,
        iconFill = LudikoOrange
    ),
    CategoryTabVisual(
        category = AvatarCategory.PET,
        shortLabel = "Pets",
        activeFill = LudikoGreenSoft,
        activeShadow = LudikoGreenStrong,
        iconFill = LudikoSage
    ),
    CategoryTabVisual(
        category = AvatarCategory.CENARIO,
        shortLabel = "Cenários",
        activeFill = LudikoTealSoft,
        activeShadow = LudikoTealDeep,
        iconFill = LudikoTeal
    )
)

@Composable
fun CategoryTabsRow(
    selectedCategory: AvatarCategory,
    previewCategories: Set<AvatarCategory>,
    onSelectCategory: (AvatarCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("avatar-category-tabs"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = OrderedCategoryTabs,
            key = { it.category.name },
            contentType = { "avatar_category_tab" }
        ) { tab ->
            val isSelected = tab.category == selectedCategory
            val hasPreview = tab.category in previewCategories
            CategoryTabChip(
                tab = tab,
                isSelected = isSelected,
                hasPreview = hasPreview,
                onClick = { onSelectCategory(tab.category) }
            )
        }
    }
}

@Composable
private fun CategoryTabChip(
    tab: CategoryTabVisual,
    isSelected: Boolean,
    hasPreview: Boolean,
    onClick: () -> Unit
) {
    val liftScale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "categoryTabScale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) tab.activeFill else AvatarDesignTokens.PaperCream,
        animationSpec = tween(durationMillis = 180),
        label = "categoryTabBg"
    )
    val shadowColor by animateColorAsState(
        targetValue = if (isSelected) tab.activeShadow else AvatarDesignTokens.PlumShadowSoft,
        animationSpec = tween(durationMillis = 180),
        label = "categoryTabShadow"
    )

    val tabStateText = when {
        isSelected && hasPreview -> "Selecionada, com item no provador"
        isSelected -> "Selecionada"
        hasPreview -> "Com item no provador"
        else -> "Disponível"
    }

    TactileToySurface(
        shape = BinderTabShape,
        containerColor = containerColor,
        borderColor = AvatarDesignTokens.PlumInk,
        shadowColor = shadowColor,
        baseDepth = if (isSelected) 4.dp else 3.dp,
        pressedDepth = 1.dp,
        role = Role.Tab,
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(
                minWidth = AvatarDesignTokens.MinTouchTarget,
                minHeight = AvatarDesignTokens.MinTouchTarget
            )
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
            }
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = "Categoria ${tab.shortLabel}"
                stateDescription = tabStateText
            }
            .testTag("category-tab-${tab.category.name}")
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = AvatarDesignTokens.MinTouchTarget - 4.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) tab.activeShadow else AvatarDesignTokens.WarmParchment)
                    .border(BorderStroke(1.dp, AvatarDesignTokens.PlumInk), CircleShape)
            )

            CategoryVectorIcon(
                category = tab.category,
                accentFill = tab.iconFill,
                isSelected = isSelected,
                modifier = Modifier.size(22.dp)
            )

            Text(
                text = tab.shortLabel,
                color = if (isSelected) AvatarDesignTokens.PlumInk else AvatarDesignTokens.PlumInkMuted,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )

            if (hasPreview) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(AvatarDesignTokens.TangerineToy)
                        .border(BorderStroke(1.2.dp, AvatarDesignTokens.PlumInk), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun CategoryVectorIcon(
    category: AvatarCategory,
    accentFill: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val fill = if (isSelected) accentFill else accentFill.copy(alpha = 0.65f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val ink = AvatarDesignTokens.PlumInk
        val stroke = Stroke(width = (w * 0.085f).coerceIn(1.8f, 3.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thin = Stroke(width = (w * 0.06f).coerceIn(1.3f, 2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (category) {
            AvatarCategory.ROUPA -> drawShirtIcon(w, h, fill, ink, stroke, thin)
            AvatarCategory.ACESSORIO_CABECA -> drawHatCrownIcon(w, h, fill, ink, stroke)
            AvatarCategory.OCULOS -> drawGlassesIcon(w, h, fill, ink, stroke)
            AvatarCategory.CABELO -> drawHairIcon(w, h, fill, ink, stroke, thin)
            AvatarCategory.CALCADO -> drawShoeIcon(w, h, fill, ink, stroke, thin)
            AvatarCategory.PET -> drawPetIcon(w, h, fill, ink, stroke)
            AvatarCategory.CENARIO -> drawSceneIcon(w, h, fill, ink, stroke)
        }
    }
}

private fun DrawScope.drawShirtIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke,
    thin: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.34f, h * 0.18f)
        quadraticTo(w * 0.50f, h * 0.30f, w * 0.66f, h * 0.18f)
        lineTo(w * 0.90f, h * 0.34f)
        lineTo(w * 0.78f, h * 0.54f)
        lineTo(w * 0.70f, h * 0.48f)
        lineTo(w * 0.72f, h * 0.86f)
        lineTo(w * 0.28f, h * 0.86f)
        lineTo(w * 0.30f, h * 0.48f)
        lineTo(w * 0.22f, h * 0.54f)
        lineTo(w * 0.10f, h * 0.34f)
        close()
    }
    drawPath(path, fill)
    drawPath(path, ink, style = stroke)
    drawLine(ink, Offset(w * 0.38f, h * 0.72f), Offset(w * 0.62f, h * 0.72f), strokeWidth = thin.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawHatCrownIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.16f, h * 0.78f)
        lineTo(w * 0.12f, h * 0.30f)
        lineTo(w * 0.36f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.18f)
        lineTo(w * 0.64f, h * 0.50f)
        lineTo(w * 0.88f, h * 0.30f)
        lineTo(w * 0.84f, h * 0.78f)
        close()
    }
    drawPath(path, fill)
    drawPath(path, ink, style = stroke)
    drawCircle(LudikoError, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.62f))
}

private fun DrawScope.drawGlassesIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke
) {
    val r = w * 0.19f
    drawCircle(fill, radius = r, center = Offset(w * 0.28f, h * 0.54f))
    drawCircle(fill, radius = r, center = Offset(w * 0.72f, h * 0.54f))
    drawCircle(Color.White.copy(alpha = 0.75f), radius = r * 0.35f, center = Offset(w * 0.23f, h * 0.48f))
    drawCircle(Color.White.copy(alpha = 0.75f), radius = r * 0.35f, center = Offset(w * 0.67f, h * 0.48f))
    drawCircle(ink, radius = r, center = Offset(w * 0.28f, h * 0.54f), style = stroke)
    drawCircle(ink, radius = r, center = Offset(w * 0.72f, h * 0.54f), style = stroke)
    drawArc(
        color = ink,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.44f, h * 0.46f),
        size = Size(w * 0.12f, h * 0.12f),
        style = stroke
    )
}

private fun DrawScope.drawHairIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke,
    thin: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.18f, h * 0.76f)
        cubicTo(w * 0.10f, h * 0.40f, w * 0.30f, h * 0.14f, w * 0.56f, h * 0.18f)
        cubicTo(w * 0.78f, h * 0.20f, w * 0.90f, h * 0.44f, w * 0.82f, h * 0.76f)
        quadraticTo(w * 0.66f, h * 0.54f, w * 0.50f, h * 0.62f)
        quadraticTo(w * 0.34f, h * 0.50f, w * 0.18f, h * 0.76f)
        close()
    }
    drawPath(path, fill)
    drawPath(path, ink, style = stroke)
    drawArc(
        color = Color.White.copy(alpha = 0.75f),
        startAngle = 210f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(w * 0.28f, h * 0.26f),
        size = Size(w * 0.42f, h * 0.28f),
        style = thin
    )
}

private fun DrawScope.drawShoeIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke,
    thin: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.16f, h * 0.34f)
        lineTo(w * 0.42f, h * 0.34f)
        quadraticTo(w * 0.52f, h * 0.54f, w * 0.78f, h * 0.56f)
        cubicTo(w * 0.90f, h * 0.58f, w * 0.90f, h * 0.78f, w * 0.78f, h * 0.80f)
        lineTo(w * 0.16f, h * 0.80f)
        close()
    }
    drawPath(path, fill)
    drawPath(path, ink, style = stroke)
    drawLine(ink, Offset(w * 0.16f, h * 0.70f), Offset(w * 0.84f, h * 0.70f), strokeWidth = thin.width)
}

private fun DrawScope.drawPetIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke
) {
    val body = Path().apply {
        moveTo(w * 0.24f, h * 0.42f)
        lineTo(w * 0.18f, h * 0.16f)
        lineTo(w * 0.40f, h * 0.30f)
        lineTo(w * 0.60f, h * 0.30f)
        lineTo(w * 0.82f, h * 0.16f)
        lineTo(w * 0.76f, h * 0.42f)
        cubicTo(w * 0.86f, h * 0.68f, w * 0.70f, h * 0.86f, w * 0.50f, h * 0.86f)
        cubicTo(w * 0.30f, h * 0.86f, w * 0.14f, h * 0.68f, w * 0.24f, h * 0.42f)
        close()
    }
    drawPath(body, fill)
    drawPath(body, ink, style = stroke)
    drawCircle(ink, radius = w * 0.06f, center = Offset(w * 0.38f, h * 0.54f))
    drawCircle(ink, radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.54f))
    drawCircle(LudikoStarBorder, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.66f))
}

private fun DrawScope.drawSceneIcon(
    w: Float,
    h: Float,
    fill: Color,
    ink: Color,
    stroke: Stroke
) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.12f, h * 0.16f),
        size = Size(w * 0.76f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )
    val hill = Path().apply {
        moveTo(w * 0.14f, h * 0.74f)
        quadraticTo(w * 0.40f, h * 0.44f, w * 0.60f, h * 0.68f)
        quadraticTo(w * 0.74f, h * 0.52f, w * 0.86f, h * 0.74f)
        lineTo(w * 0.86f, h * 0.82f)
        lineTo(w * 0.14f, h * 0.82f)
        close()
    }
    drawPath(hill, LudikoGreen)
    drawCircle(LudikoStarBorder, radius = w * 0.10f, center = Offset(w * 0.68f, h * 0.36f))
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.12f, h * 0.16f),
        size = Size(w * 0.76f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = stroke
    )
}
