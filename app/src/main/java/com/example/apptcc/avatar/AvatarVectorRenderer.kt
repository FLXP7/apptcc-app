package com.example.apptcc.avatar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val StageClipShape = RoundedCornerShape(30.dp)
private val InkOutlineColor = Color(0xFF262033)
private val RimLightWarm = Color(0x88FFFDF7)    ''
private val RimLightCool = Color(0x70E0F7FF)
private val OcclusionShadowColor = Color(0x30262033)
private val DeepOcclusionColor = Color(0x45262033)
private val DashStitchEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
private val ConstellationDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

private val BreathingAnimationSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)

private val PetBounceAnimationSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)

private val StagePropellerAnimationSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 950, easing = LinearEasing),
    repeatMode = RepeatMode.Restart
)

private val ThumbnailPropellerAnimationSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 1100, easing = LinearEasing),
    repeatMode = RepeatMode.Restart
)

private val FireflyForestSkyGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFCDEEE2), Color(0xFFE7F7DE), Color(0xFFFFF8DF))
)

private val GalaxyObservatorySkyGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF171336), Color(0xFF272159), Color(0xFF3E2D73))
)

private val StudyRoomWallGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFF8EB), Color(0xFFFCEFD9))
)

private val StudyRoomFloorGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFEBC99B), Color(0xFFDBA972))
)

private val GuardianCapeGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF1F9A6E), Color(0xFF0E684A))
)

private val GoldenCrownGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFEA70), Color(0xFFF5B82E), Color(0xFFD68612))
)

private val DragonAuraBrush = Brush.radialGradient(
    colors = listOf(Color(0x7067E8F9), Color(0x35C084FC), Color(0x00C084FC))
)

private val FireflyNormalizedPositions = arrayOf(
    Offset(0.16f, 0.24f),
    Offset(0.84f, 0.21f),
    Offset(0.75f, 0.45f),
    Offset(0.13f, 0.52f),
    Offset(0.54f, 0.14f),
    Offset(0.32f, 0.36f)
)

private val GalaxyStarPositions = arrayOf(
    Offset(0.12f, 0.14f),
    Offset(0.36f, 0.10f),
    Offset(0.62f, 0.13f),
    Offset(0.86f, 0.16f),
    Offset(0.24f, 0.38f),
    Offset(0.74f, 0.34f),
    Offset(0.90f, 0.46f),
    Offset(0.10f, 0.48f)
)

@Immutable
private data class ResolvedAvatarStageLayers(
    val backgroundKey: String,
    val characterLayers: List<String>,
    val hasGuardianCape: Boolean,
    val hasPet: Boolean,
    val hasPropellerHat: Boolean
)

@Immutable
private data class ThumbnailViewport(
    val zoom: Float,
    val focusX: Float,
    val focusY: Float
)

@Immutable
private data class UniformFrame(
    val unit: Float,
    val originX: Float,
    val originY: Float
) {
    fun x(nx: Float): Float = originX + unit * nx
    fun y(ny: Float): Float = originY + unit * ny
    fun dim(nd: Float): Float = unit * nd
    fun offset(nx: Float, ny: Float): Offset = Offset(x(nx), y(ny))
    fun size(nw: Float, nh: Float): Size = Size(dim(nw), dim(nh))
}

private fun Size.toUniformFrame(): UniformFrame {
    val u = minOf(width, height)
    return UniformFrame(
        unit = u,
        originX = (width - u) * 0.5f,
        originY = (height - u) * 0.5f
    )
}

private class AvatarGeometryCache(
    val frame: UniformFrame,
    val outlineStroke: Stroke,
    val thinOutlineStroke: Stroke,
    val stitchStroke: Stroke,
    val headSkinBrush: Brush,
    val teeBrush: Brush,
    val classicHairBrush: Brush,
    val explorerHairBrush: Brush,
    val wizardHatBrush: Brush,
    val starScratchPath: Path,
    val headPath: Path,
    val leftEarPath: Path,
    val rightEarPath: Path,
    val torsoPath: Path,
    val leftArmPath: Path,
    val rightArmPath: Path,
    val leftLegPath: Path,
    val rightLegPath: Path,
    val chinShadowPath: Path,
    val smilePath: Path,
    val happyMouthPath: Path,
    val leftSneakerPath: Path,
    val rightSneakerPath: Path,
    val leftCloudWingPath: Path,
    val rightCloudWingPath: Path,
    val teePath: Path?,
    val artistShirtPath: Path?,
    val artistOverallsPath: Path?,
    val astronautSuitPath: Path?,
    val guardianTunicPath: Path?,
    val capePath: Path?,
    val wizardHatPath: Path?,
    val goldenCrownPath: Path?,
    val crownBevelPath: Path?,
    val starLeftPath: Path?,
    val starRightPath: Path?,
    val foxBodyPath: Path?,
    val foxTailPath: Path?,
    val foxEarLeftPath: Path?,
    val foxEarRightPath: Path?,
    val owlBodyPath: Path?,
    val owlLeftTuftPath: Path?,
    val owlRightTuftPath: Path?,
    val owlBeakPath: Path?,
    val dragonWingLeftPath: Path?,
    val dragonWingRightPath: Path?,
    val dragonHornLeftPath: Path?,
    val dragonHornRightPath: Path?,
    val classicHairPath: Path?,
    val explorerHairPath: Path?,
    val explorerRibbonPath: Path?
)

@Composable
fun LudikoLayeredAvatarStage(
    equippedDrawableKeysOrderedByZIndex: List<String>,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    onAvatarTap: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val reactionScope = rememberCoroutineScope()
    val jumpOffset = remember { Animatable(0f) }
    val joyScaleX = remember { Animatable(1f) }
    val joyScaleY = remember { Animatable(1f) }
    val joyExpression = remember { Animatable(0f) }
    val sparkleWave = remember { Animatable(0f) }

    val resolvedLayers = remember(equippedDrawableKeysOrderedByZIndex) {
        val normalized = equippedDrawableKeysOrderedByZIndex.map(::canonicalAvatarDrawableKey)
        val backgroundKey = normalized.firstOrNull {
            it.startsWith("bg_stage_")
        } ?: "bg_stage_study_room_pastel"
        val characterLayers = normalized.filterNot {
            it.startsWith("bg_stage_")
        }
        ResolvedAvatarStageLayers(
            backgroundKey = backgroundKey,
            characterLayers = characterLayers,
            hasGuardianCape = characterLayers.contains("avatar_outfit_guardian_cape"),
            hasPet = characterLayers.any { it.startsWith("avatar_pet_") },
            hasPropellerHat = characterLayers.contains("avatar_hat_propeller_pastel")
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "avatar_stage_transition")

    val breathingOffsetState = infiniteTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = BreathingAnimationSpec,
        label = "breathing_offset"
    )

    val petBounceOffsetState: State<Float>? = if (resolvedLayers.hasPet) {
        infiniteTransition.animateFloat(
            initialValue = -8f,
            targetValue = 7f,
            animationSpec = PetBounceAnimationSpec,
            label = "pet_bounce"
        )
    } else {
        null
    }

    val propellerAngleState: State<Float>? = if (resolvedLayers.hasPropellerHat) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = StagePropellerAnimationSpec,
            label = "propeller_spin"
        )
    } else {
        null
    }

    val triggerJoyReaction = remember(interactive, onAvatarTap) {
        {
            if (interactive) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAvatarTap?.invoke()
                reactionScope.launch {
                    launch {
                        joyScaleX.animateTo(1.07f, tween(90))
                        joyScaleX.animateTo(0.95f, tween(130))
                        joyScaleX.animateTo(
                            1f,
                            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                    launch {
                        joyScaleY.animateTo(0.92f, tween(90))
                        joyScaleY.animateTo(1.07f, tween(130))
                        joyScaleY.animateTo(
                            1f,
                            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                    launch {
                        jumpOffset.animateTo(4f, tween(80))
                        jumpOffset.animateTo(-26f, tween(170, easing = FastOutSlowInEasing))
                        jumpOffset.animateTo(
                            0f,
                            spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                    launch {
                        joyExpression.animateTo(1f, tween(110))
                        joyExpression.animateTo(1f, tween(280))
                        joyExpression.animateTo(0f, tween(200))
                    }
                    launch {
                        sparkleWave.snapTo(0.01f)
                        sparkleWave.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                        sparkleWave.snapTo(0f)
                    }
                }
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val tapModifier = if (interactive) {
        Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = triggerJoyReaction
            )
            .semantics {
                role = Role.Button
                contentDescription = "Avatar do Ludiko no palco"
                stateDescription = "Toque para fazer o avatar pular e comemorar"
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(StageClipShape)
            .then(tapModifier)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val backgroundKey = resolvedLayers.backgroundKey
                    onDrawBehind {
                        drawStageBackground(backgroundKey)
                    }
                }
        )

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {}
                .drawWithCache {
                    val geometry = buildAvatarGeometryCache(
                        size = size,
                        activeKeys = resolvedLayers.characterLayers
                    )
                    onDrawBehind {
                        val breathingOffset = breathingOffsetState.value
                        val petBounceOffset = petBounceOffsetState?.value ?: 0f
                        val propellerAngle = propellerAngleState?.value ?: 0f
                        val jumpY = jumpOffset.value
                        val sx = joyScaleX.value
                        val sy = joyScaleY.value
                        val joy = joyExpression.value
                        val sparkle = sparkleWave.value
                        val f = geometry.frame

                        val shadowFactor = (1f + jumpY / 110f).coerceIn(0.68f, 1.06f)
                        drawGroundContactShadow(f, shadowFactor, resolvedLayers.hasPet)

                        withTransform({
                            translate(top = breathingOffset + jumpY)
                            scale(
                                scaleX = sx,
                                scaleY = sy,
                                pivot = f.offset(0.50f, 0.84f)
                            )
                        }) {
                            if (resolvedLayers.hasGuardianCape) {
                                drawGuardianBackCape(geometry)
                            }

                            drawBaseChildBody(geometry, joy)

                            val layers = resolvedLayers.characterLayers
                            for (index in layers.indices) {
                                val key = layers[index]
                                if (key.startsWith("avatar_pet_")) {
                                    withTransform({
                                        translate(top = petBounceOffset - breathingOffset - jumpY * 0.45f)
                                    }) {
                                        drawAvatarLayerWithCache(key, propellerAngle, geometry)
                                    }
                                } else {
                                    drawAvatarLayerWithCache(key, propellerAngle, geometry)
                                }
                            }
                        }

                        if (sparkle > 0.01f) {
                            drawJoySparkleWave(f, sparkle, geometry.starScratchPath)
                        }
                    }
                }
        )
    }
}

@Composable
fun LudikoAvatarPortraitBadge(
    equippedDrawableKeysOrderedByZIndex: List<String>,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    contentDescription: String = "Meu avatar"
) {
    val resolvedLayers = remember(equippedDrawableKeysOrderedByZIndex) {
        val sourceKeys = equippedDrawableKeysOrderedByZIndex.ifEmpty {
            resolveAvatarDrawableKeys(emptyMap())
        }
        val normalized = sourceKeys.map(::canonicalAvatarDrawableKey)
        val backgroundKey = normalized.firstOrNull {
            it.startsWith("bg_stage_")
        } ?: "bg_stage_study_room_pastel"
        val characterLayers = normalized.filterNot {
            it.startsWith("bg_stage_")
        }
        ResolvedAvatarStageLayers(
            backgroundKey = backgroundKey,
            characterLayers = characterLayers,
            hasGuardianCape = characterLayers.contains("avatar_outfit_guardian_cape"),
            hasPet = characterLayers.any { it.startsWith("avatar_pet_") },
            hasPropellerHat = characterLayers.contains("avatar_hat_propeller_pastel")
        )
    }

    Spacer(
        modifier = modifier
            .clip(shape)
            .semantics {
                this.contentDescription = contentDescription
            }
            .drawWithCache {
                val backgroundKey = resolvedLayers.backgroundKey
                val geometry = buildAvatarGeometryCache(
                    size = size,
                    activeKeys = resolvedLayers.characterLayers
                )
                val f = geometry.frame
                val zoom = 1.62f
                val focusX = 0.50f
                val focusY = 0.35f
                val translateLeft = (size.width * 0.5f) - (f.x(focusX) * zoom)
                val translateTop = (size.height * 0.5f) - (f.y(focusY) * zoom)
                onDrawBehind {
                    drawStageBackground(backgroundKey)
                    withTransform({
                        translate(left = translateLeft, top = translateTop)
                        scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
                    }) {
                        if (resolvedLayers.hasGuardianCape) {
                            drawGuardianBackCape(geometry)
                        }
                        drawBaseChildBody(geometry, 0f)
                        val layers = resolvedLayers.characterLayers
                        for (index in layers.indices) {
                            drawAvatarLayerWithCache(layers[index], 24f, geometry)
                        }
                    }
                }
            }
    )
}

@Composable
fun LudikoVectorThumbnail(
    drawableKey: String,
    modifier: Modifier = Modifier
) {
    val canonicalKey = remember(drawableKey) { canonicalAvatarDrawableKey(drawableKey) }
    val isPropeller = canonicalKey == "avatar_hat_propeller_pastel"
    val propellerAngleState: State<Float>? = if (isPropeller) {
        val spin = rememberInfiniteTransition(label = "thumb_propeller_spin")
        spin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = ThumbnailPropellerAnimationSpec,
            label = "thumb_propeller_angle"
        )
    } else {
        null
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                if (canonicalKey.startsWith("bg_stage_")) {
                    onDrawBehind {
                        drawStageBackground(canonicalKey)
                    }
                } else {
                    val viewport = resolveThumbnailViewport(canonicalKey)
                    val f = size.toUniformFrame()
                    val translateLeft = (size.width * 0.5f) - (f.x(viewport.focusX) * viewport.zoom)
                    val translateTop = (size.height * 0.5f) - (f.y(viewport.focusY) * viewport.zoom)
                    val needsCape = canonicalKey == "avatar_outfit_guardian_cape"
                    val geometry = buildAvatarGeometryCache(
                        size = size,
                        activeKeys = listOf(canonicalKey)
                    )
                    onDrawBehind {
                        val propellerAngle = propellerAngleState?.value ?: 24f
                        withTransform({
                            translate(left = translateLeft, top = translateTop)
                            scale(scaleX = viewport.zoom, scaleY = viewport.zoom, pivot = Offset.Zero)
                        }) {
                            if (needsCape) {
                                drawGuardianBackCape(geometry)
                            }
                            drawAvatarLayerWithCache(canonicalKey, propellerAngle, geometry)
                        }
                    }
                }
            }
    )
}

private fun resolveThumbnailViewport(canonicalKey: String): ThumbnailViewport = when {
    canonicalKey.startsWith("avatar_shoes_") -> ThumbnailViewport(2.55f, 0.50f, 0.82f)
    canonicalKey.startsWith("avatar_outfit_") -> ThumbnailViewport(2.05f, 0.50f, 0.59f)
    canonicalKey == "avatar_pet_crystal_dragon" -> ThumbnailViewport(2.65f, 0.80f, 0.63f)
    canonicalKey.startsWith("avatar_pet_") -> ThumbnailViewport(2.75f, 0.80f, 0.68f)
    canonicalKey.startsWith("avatar_glasses_") -> ThumbnailViewport(3.15f, 0.50f, 0.30f)
    canonicalKey.startsWith("avatar_hair_") -> ThumbnailViewport(2.25f, 0.50f, 0.23f)
    canonicalKey == "avatar_hat_syllable_wizard" -> ThumbnailViewport(2.05f, 0.50f, 0.14f)
    canonicalKey.startsWith("avatar_hat_") -> ThumbnailViewport(2.35f, 0.50f, 0.16f)
    else -> ThumbnailViewport(1.85f, 0.50f, 0.50f)
}

private fun buildAvatarGeometryCache(
    size: Size,
    activeKeys: Collection<String>
): AvatarGeometryCache {
    val f = size.toUniformFrame()
    val outlineWidth = (f.dim(0.0115f)).coerceIn(2.2f, 5.2f)
    val thinWidth = (f.dim(0.0075f)).coerceIn(1.5f, 3.6f)
    val stitchWidth = (f.dim(0.0055f)).coerceIn(1.2f, 2.6f)
    val needsTee = "avatar_outfit_cotton_candy_tee" in activeKeys
    val needsOveralls = "avatar_outfit_artist_overalls" in activeKeys
    val needsAstronaut = "avatar_outfit_pastel_astronaut" in activeKeys
    val needsCape = "avatar_outfit_guardian_cape" in activeKeys
    val needsFox = "avatar_pet_crystal_fox" in activeKeys
    val needsOwl = "avatar_pet_wise_owl" in activeKeys
    val needsDragon = "avatar_pet_crystal_dragon" in activeKeys
    val needsWizardHat = "avatar_hat_syllable_wizard" in activeKeys
    val needsGoldenCrown = "avatar_hat_golden_math_crown" in activeKeys
    val needsStarGlasses = "avatar_glasses_star_frames" in activeKeys
    val needsClassicHair = "avatar_hair_classic_short" in activeKeys
    val needsExplorerHair = "avatar_hair_explorer_band" in activeKeys
    return AvatarGeometryCache(
        frame = f,
        outlineStroke = Stroke(width = outlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
        thinOutlineStroke = Stroke(width = thinWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
        stitchStroke = Stroke(width = stitchWidth, cap = StrokeCap.Round, pathEffect = DashStitchEffect),
        headSkinBrush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD8B8), Color(0xFFFCC79D), Color(0xFFF6AE7E)),
            center = f.offset(0.455f, 0.270f),
            radius = f.dim(0.22f)
        ),
        teeBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFFBCFE8), Color(0xFFFFF1D6), Color(0xFFBAE6FD)),
            start = f.offset(0.34f, 0.47f),
            end = f.offset(0.66f, 0.65f)
        ),
        classicHairBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF475569), Color(0xFF2F3A4D)),
            startY = f.y(0.13f),
            endY = f.y(0.31f)
        ),
        explorerHairBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF8C4A27), Color(0xFF5D2D16)),
            startY = f.y(0.12f),
            endY = f.y(0.31f)
        ),
        wizardHatBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF473DA8), Color(0xFF282269)),
            startY = f.y(0.04f),
            endY = f.y(0.23f)
        ),
        starScratchPath = Path(),
        headPath = buildOrganicHeadPath(f),
        leftEarPath = buildEarPath(f, isLeft = true),
        rightEarPath = buildEarPath(f, isLeft = false),
        torsoPath = buildTorsoPath(f),
        leftArmPath = buildArmPath(f, isLeft = true),
        rightArmPath = buildArmPath(f, isLeft = false),
        leftLegPath = buildLegPath(f, isLeft = true),
        rightLegPath = buildLegPath(f, isLeft = false),
        chinShadowPath = buildChinShadowPath(f),
        smilePath = buildAsymmetricSmilePath(f),
        happyMouthPath = buildHappyOpenMouthPath(f),
        leftSneakerPath = buildSneakerPath(f, isLeft = true),
        rightSneakerPath = buildSneakerPath(f, isLeft = false),
        leftCloudWingPath = buildCloudWingPath(f, isLeft = true),
        rightCloudWingPath = buildCloudWingPath(f, isLeft = false),
        teePath = if (needsTee) buildCottonCandyTeePath(f) else null,
        artistShirtPath = if (needsOveralls) buildArtistShirtPath(f) else null,
        artistOverallsPath = if (needsOveralls) buildArtistOverallsPath(f) else null,
        astronautSuitPath = if (needsAstronaut) buildAstronautSuitPath(f) else null,
        guardianTunicPath = if (needsCape) buildGuardianTunicPath(f) else null,
        capePath = if (needsCape) buildGuardianCapePath(f) else null,
        wizardHatPath = if (needsWizardHat) buildWizardHatPath(f) else null,
        goldenCrownPath = if (needsGoldenCrown) buildGoldenCrownPath(f) else null,
        crownBevelPath = if (needsGoldenCrown) buildCrownBevelPath(f) else null,
        starLeftPath = if (needsStarGlasses) buildStarPath(f.offset(0.438f, 0.298f), f.dim(0.056f), f.dim(0.028f)) else null,
        starRightPath = if (needsStarGlasses) buildStarPath(f.offset(0.562f, 0.298f), f.dim(0.056f), f.dim(0.028f)) else null,
        foxBodyPath = if (needsFox) buildFoxBodyPath(f) else null,
        foxTailPath = if (needsFox) buildFoxTailPath(f) else null,
        foxEarLeftPath = if (needsFox) buildFoxEarPath(f, isLeft = true) else null,
        foxEarRightPath = if (needsFox) buildFoxEarPath(f, isLeft = false) else null,
        owlBodyPath = if (needsOwl) buildOwlBodyPath(f) else null,
        owlLeftTuftPath = if (needsOwl) buildOwlTuftPath(f, isLeft = true) else null,
        owlRightTuftPath = if (needsOwl) buildOwlTuftPath(f, isLeft = false) else null,
        owlBeakPath = if (needsOwl) buildOwlBeakPath(f) else null,
        dragonWingLeftPath = if (needsDragon) buildDragonWingPath(f, isLeft = true) else null,
        dragonWingRightPath = if (needsDragon) buildDragonWingPath(f, isLeft = false) else null,
        dragonHornLeftPath = if (needsDragon) buildDragonHornPath(f, isLeft = true) else null,
        dragonHornRightPath = if (needsDragon) buildDragonHornPath(f, isLeft = false) else null,
        classicHairPath = if (needsClassicHair) buildClassicHairPath(f) else null,
        explorerHairPath = if (needsExplorerHair) buildExplorerHairPath(f) else null,
        explorerRibbonPath = if (needsExplorerHair) buildExplorerRibbonPath(f) else null
    )
}

private fun buildSneakerPath(f: UniformFrame, isLeft: Boolean): Path {
    val sx = if (isLeft) 0.376f else 0.514f
    return Path().apply {
        moveTo(f.x(sx + 0.014f), f.y(0.790f))
        lineTo(f.x(sx + 0.096f), f.y(0.790f))
        cubicTo(f.x(sx + 0.114f), f.y(0.806f), f.x(sx + 0.114f), f.y(0.838f), f.x(sx + 0.098f), f.y(0.848f))
        lineTo(f.x(sx + 0.012f), f.y(0.848f))
        cubicTo(f.x(sx - 0.004f), f.y(0.838f), f.x(sx - 0.004f), f.y(0.806f), f.x(sx + 0.014f), f.y(0.790f))
        close()
    }
}

private fun buildCloudWingPath(f: UniformFrame, isLeft: Boolean): Path {
    val cx = if (isLeft) 0.368f else 0.632f
    val dir = if (isLeft) -1f else 1f
    return Path().apply {
        moveTo(f.x(cx), f.y(0.818f))
        cubicTo(f.x(cx + dir * 0.044f), f.y(0.812f), f.x(cx + dir * 0.056f), f.y(0.778f), f.x(cx + dir * 0.022f), f.y(0.774f))
        cubicTo(f.x(cx + dir * 0.028f), f.y(0.756f), f.x(cx + dir * 0.004f), f.y(0.758f), f.x(cx - dir * 0.004f), f.y(0.790f))
        close()
    }
}

private fun buildCottonCandyTeePath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.415f), f.y(0.460f))
    quadraticTo(f.x(0.500f), f.y(0.486f), f.x(0.585f), f.y(0.460f))
    lineTo(f.x(0.668f), f.y(0.516f))
    lineTo(f.x(0.640f), f.y(0.568f))
    lineTo(f.x(0.614f), f.y(0.556f))
    lineTo(f.x(0.622f), f.y(0.648f))
    quadraticTo(f.x(0.500f), f.y(0.664f), f.x(0.378f), f.y(0.648f))
    lineTo(f.x(0.386f), f.y(0.556f))
    lineTo(f.x(0.360f), f.y(0.568f))
    lineTo(f.x(0.332f), f.y(0.516f))
    close()
}

private fun buildArtistShirtPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.412f), f.y(0.460f))
    quadraticTo(f.x(0.500f), f.y(0.484f), f.x(0.588f), f.y(0.460f))
    lineTo(f.x(0.666f), f.y(0.518f))
    lineTo(f.x(0.636f), f.y(0.568f))
    lineTo(f.x(0.612f), f.y(0.556f))
    lineTo(f.x(0.612f), f.y(0.640f))
    lineTo(f.x(0.388f), f.y(0.640f))
    lineTo(f.x(0.388f), f.y(0.556f))
    lineTo(f.x(0.364f), f.y(0.568f))
    lineTo(f.x(0.334f), f.y(0.518f))
    close()
}

private fun buildArtistOverallsPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.404f), f.y(0.520f))
    lineTo(f.x(0.596f), f.y(0.520f))
    lineTo(f.x(0.616f), f.y(0.736f))
    lineTo(f.x(0.516f), f.y(0.736f))
    lineTo(f.x(0.500f), f.y(0.680f))
    lineTo(f.x(0.484f), f.y(0.736f))
    lineTo(f.x(0.384f), f.y(0.736f))
    close()
}

private fun buildAstronautSuitPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.405f), f.y(0.456f))
    quadraticTo(f.x(0.500f), f.y(0.478f), f.x(0.595f), f.y(0.456f))
    lineTo(f.x(0.684f), f.y(0.528f))
    lineTo(f.x(0.664f), f.y(0.625f))
    lineTo(f.x(0.620f), f.y(0.612f))
    lineTo(f.x(0.628f), f.y(0.742f))
    lineTo(f.x(0.518f), f.y(0.742f))
    lineTo(f.x(0.500f), f.y(0.686f))
    lineTo(f.x(0.482f), f.y(0.742f))
    lineTo(f.x(0.372f), f.y(0.742f))
    lineTo(f.x(0.380f), f.y(0.612f))
    lineTo(f.x(0.336f), f.y(0.625f))
    lineTo(f.x(0.316f), f.y(0.528f))
    close()
}

private fun buildGuardianTunicPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.405f), f.y(0.460f))
    quadraticTo(f.x(0.500f), f.y(0.484f), f.x(0.595f), f.y(0.460f))
    lineTo(f.x(0.654f), f.y(0.522f))
    lineTo(f.x(0.626f), f.y(0.568f))
    lineTo(f.x(0.610f), f.y(0.560f))
    lineTo(f.x(0.626f), f.y(0.728f))
    quadraticTo(f.x(0.500f), f.y(0.752f), f.x(0.374f), f.y(0.728f))
    lineTo(f.x(0.390f), f.y(0.560f))
    lineTo(f.x(0.374f), f.y(0.568f))
    lineTo(f.x(0.346f), f.y(0.522f))
    close()
}

private fun buildOwlTuftPath(f: UniformFrame, isLeft: Boolean): Path {
    val cx = 0.80f
    val cy = 0.695f
    val s = if (isLeft) -1f else 1f
    return Path().apply {
        moveTo(f.x(cx + s * 0.052f), f.y(cy - 0.062f))
        lineTo(f.x(cx + s * 0.068f), f.y(cy - 0.100f))
        lineTo(f.x(cx + s * 0.026f), f.y(cy - 0.078f))
        close()
    }
}

private fun buildOwlBeakPath(f: UniformFrame): Path {
    val cx = 0.80f
    val cy = 0.695f
    return Path().apply {
        moveTo(f.x(cx - 0.012f), f.y(cy - 0.010f))
        lineTo(f.x(cx + 0.012f), f.y(cy - 0.010f))
        lineTo(f.x(cx), f.y(cy + 0.008f))
        close()
    }
}

private fun buildDragonHornPath(f: UniformFrame, isLeft: Boolean): Path {
    val cx = 0.80f
    val cy = 0.635f
    val s = if (isLeft) -1f else 1f
    return Path().apply {
        moveTo(f.x(cx + s * 0.032f), f.y(cy - 0.050f))
        lineTo(f.x(cx + s * 0.048f), f.y(cy - 0.092f))
        lineTo(f.x(cx + s * 0.012f), f.y(cy - 0.062f))
        close()
    }
}

private fun buildExplorerRibbonPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.640f), f.y(0.226f))
    quadraticTo(f.x(0.692f), f.y(0.242f), f.x(0.698f), f.y(0.282f))
    lineTo(f.x(0.668f), f.y(0.274f))
    quadraticTo(f.x(0.662f), f.y(0.250f), f.x(0.632f), f.y(0.242f))
    close()
}

private fun buildCrownBevelPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.376f), f.y(0.202f))
    lineTo(f.x(0.368f), f.y(0.134f))
    lineTo(f.x(0.436f), f.y(0.166f))
    lineTo(f.x(0.500f), f.y(0.106f))
    lineTo(f.x(0.500f), f.y(0.204f))
    close()
}

private fun buildOrganicHeadPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.50f), f.y(0.175f))
    cubicTo(f.x(0.605f), f.y(0.175f), f.x(0.655f), f.y(0.232f), f.x(0.652f), f.y(0.312f))
    cubicTo(f.x(0.650f), f.y(0.376f), f.x(0.602f), f.y(0.422f), f.x(0.50f), f.y(0.426f))
    cubicTo(f.x(0.398f), f.y(0.422f), f.x(0.350f), f.y(0.376f), f.x(0.348f), f.y(0.312f))
    cubicTo(f.x(0.345f), f.y(0.232f), f.x(0.395f), f.y(0.175f), f.x(0.50f), f.y(0.175f))
    close()
}

private fun buildEarPath(f: UniformFrame, isLeft: Boolean): Path = Path().apply {
    if (isLeft) {
        moveTo(f.x(0.354f), f.y(0.288f))
        cubicTo(f.x(0.318f), f.y(0.285f), f.x(0.316f), f.y(0.346f), f.x(0.356f), f.y(0.344f))
        close()
    } else {
        moveTo(f.x(0.646f), f.y(0.288f))
        cubicTo(f.x(0.682f), f.y(0.285f), f.x(0.684f), f.y(0.346f), f.x(0.644f), f.y(0.344f))
        close()
    }
}

private fun buildTorsoPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.405f), f.y(0.465f))
    cubicTo(f.x(0.455f), f.y(0.452f), f.x(0.545f), f.y(0.452f), f.x(0.595f), f.y(0.465f))
    cubicTo(f.x(0.630f), f.y(0.525f), f.x(0.625f), f.y(0.625f), f.x(0.608f), f.y(0.695f))
    cubicTo(f.x(0.550f), f.y(0.710f), f.x(0.450f), f.y(0.710f), f.x(0.392f), f.y(0.695f))
    cubicTo(f.x(0.375f), f.y(0.625f), f.x(0.370f), f.y(0.525f), f.x(0.405f), f.y(0.465f))
    close()
}

private fun buildArmPath(f: UniformFrame, isLeft: Boolean): Path = Path().apply {
    if (isLeft) {
        moveTo(f.x(0.395f), f.y(0.478f))
        cubicTo(f.x(0.342f), f.y(0.496f), f.x(0.304f), f.y(0.562f), f.x(0.308f), f.y(0.632f))
        cubicTo(f.x(0.312f), f.y(0.662f), f.x(0.354f), f.y(0.664f), f.x(0.366f), f.y(0.632f))
        cubicTo(f.x(0.374f), f.y(0.590f), f.x(0.390f), f.y(0.552f), f.x(0.404f), f.y(0.530f))
        close()
    } else {
        moveTo(f.x(0.605f), f.y(0.478f))
        cubicTo(f.x(0.658f), f.y(0.496f), f.x(0.696f), f.y(0.562f), f.x(0.692f), f.y(0.632f))
        cubicTo(f.x(0.688f), f.y(0.662f), f.x(0.646f), f.y(0.664f), f.x(0.634f), f.y(0.632f))
        cubicTo(f.x(0.626f), f.y(0.590f), f.x(0.610f), f.y(0.552f), f.x(0.596f), f.y(0.530f))
        close()
    }
}

private fun buildLegPath(f: UniformFrame, isLeft: Boolean): Path = Path().apply {
    val leftX = if (isLeft) 0.412f else 0.526f
    val rightX = if (isLeft) 0.474f else 0.588f
    moveTo(f.x(leftX), f.y(0.676f))
    lineTo(f.x(rightX), f.y(0.676f))
    cubicTo(f.x(rightX + 0.004f), f.y(0.742f), f.x(rightX - 0.004f), f.y(0.790f), f.x(rightX - 0.008f), f.y(0.822f))
    lineTo(f.x(leftX + 0.008f), f.y(0.822f))
    cubicTo(f.x(leftX + 0.004f), f.y(0.790f), f.x(leftX - 0.004f), f.y(0.742f), f.x(leftX), f.y(0.676f))
    close()
}

private fun buildChinShadowPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.456f), f.y(0.418f))
    cubicTo(f.x(0.482f), f.y(0.448f), f.x(0.518f), f.y(0.448f), f.x(0.544f), f.y(0.418f))
    lineTo(f.x(0.544f), f.y(0.452f))
    cubicTo(f.x(0.514f), f.y(0.464f), f.x(0.486f), f.y(0.464f), f.x(0.456f), f.y(0.452f))
    close()
}

private fun buildAsymmetricSmilePath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.458f), f.y(0.362f))
    cubicTo(f.x(0.480f), f.y(0.386f), f.x(0.524f), f.y(0.384f), f.x(0.546f), f.y(0.354f))
}

private fun buildHappyOpenMouthPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.456f), f.y(0.356f))
    quadraticTo(f.x(0.502f), f.y(0.364f), f.x(0.546f), f.y(0.352f))
    cubicTo(f.x(0.542f), f.y(0.396f), f.x(0.466f), f.y(0.398f), f.x(0.456f), f.y(0.356f))
    close()
}

private fun buildGuardianCapePath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.380f), f.y(0.465f))
    lineTo(f.x(0.620f), f.y(0.465f))
    cubicTo(f.x(0.675f), f.y(0.585f), f.x(0.722f), f.y(0.715f), f.x(0.735f), f.y(0.818f))
    quadraticTo(f.x(0.620f), f.y(0.848f), f.x(0.500f), f.y(0.822f))
    quadraticTo(f.x(0.380f), f.y(0.848f), f.x(0.265f), f.y(0.818f))
    cubicTo(f.x(0.278f), f.y(0.715f), f.x(0.325f), f.y(0.585f), f.x(0.380f), f.y(0.465f))
    close()
}

private fun buildWizardHatPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.345f), f.y(0.212f))
    cubicTo(f.x(0.385f), f.y(0.132f), f.x(0.465f), f.y(0.068f), f.x(0.562f), f.y(0.044f))
    cubicTo(f.x(0.548f), f.y(0.088f), f.x(0.605f), f.y(0.145f), f.x(0.652f), f.y(0.212f))
    quadraticTo(f.x(0.500f), f.y(0.232f), f.x(0.345f), f.y(0.212f))
    close()
}

private fun buildGoldenCrownPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.368f), f.y(0.214f))
    lineTo(f.x(0.355f), f.y(0.118f))
    quadraticTo(f.x(0.408f), f.y(0.168f), f.x(0.440f), f.y(0.156f))
    lineTo(f.x(0.500f), f.y(0.090f))
    lineTo(f.x(0.560f), f.y(0.156f))
    quadraticTo(f.x(0.592f), f.y(0.168f), f.x(0.645f), f.y(0.118f))
    lineTo(f.x(0.632f), f.y(0.214f))
    quadraticTo(f.x(0.500f), f.y(0.230f), f.x(0.368f), f.y(0.214f))
    close()
}

private fun buildStarPath(center: Offset, outerRadius: Float, innerRadius: Float): Path = Path().apply {
    val step = PI / 5.0
    var angle = -PI / 2.0
    for (index in 0 until 10) {
        val radius = if (index % 2 == 0) outerRadius else innerRadius
        val px = center.x + (cos(angle) * radius).toFloat()
        val py = center.y + (sin(angle) * radius).toFloat()
        if (index == 0) moveTo(px, py) else lineTo(px, py)
        angle += step
    }
    close()
}

private fun buildOwlBodyPath(f: UniformFrame): Path {
    val cx = 0.80f
    val cy = 0.695f
    return Path().apply {
        moveTo(f.x(cx), f.y(cy - 0.082f))
        cubicTo(f.x(cx + 0.055f), f.y(cy - 0.085f), f.x(cx + 0.078f), f.y(cy - 0.030f), f.x(cx + 0.072f), f.y(cy + 0.025f))
        cubicTo(f.x(cx + 0.068f), f.y(cy + 0.076f), f.x(cx + 0.032f), f.y(cy + 0.090f), f.x(cx), f.y(cy + 0.088f))
        cubicTo(f.x(cx - 0.032f), f.y(cy + 0.090f), f.x(cx - 0.068f), f.y(cy + 0.076f), f.x(cx - 0.072f), f.y(cy + 0.025f))
        cubicTo(f.x(cx - 0.078f), f.y(cy - 0.030f), f.x(cx - 0.055f), f.y(cy - 0.085f), f.x(cx), f.y(cy - 0.082f))
        close()
    }
}

private fun buildFoxBodyPath(f: UniformFrame): Path {
    val cx = 0.80f
    val cy = 0.705f
    return Path().apply {
        moveTo(f.x(cx), f.y(cy - 0.058f))
        cubicTo(f.x(cx + 0.064f), f.y(cy - 0.054f), f.x(cx + 0.074f), f.y(cy + 0.015f), f.x(cx + 0.056f), f.y(cy + 0.064f))
        quadraticTo(f.x(cx), f.y(cy + 0.082f), f.x(cx - 0.056f), f.y(cy + 0.064f))
        cubicTo(f.x(cx - 0.074f), f.y(cy + 0.015f), f.x(cx - 0.064f), f.y(cy - 0.054f), f.x(cx), f.y(cy - 0.058f))
        close()
    }
}

private fun buildFoxTailPath(f: UniformFrame): Path {
    val cx = 0.80f
    val cy = 0.705f
    return Path().apply {
        moveTo(f.x(cx + 0.042f), f.y(cy + 0.052f))
        cubicTo(f.x(cx + 0.118f), f.y(cy + 0.058f), f.x(cx + 0.128f), f.y(cy - 0.035f), f.x(cx + 0.084f), f.y(cy - 0.052f))
        cubicTo(f.x(cx + 0.072f), f.y(cy - 0.014f), f.x(cx + 0.056f), f.y(cy + 0.012f), f.x(cx + 0.038f), f.y(cy + 0.022f))
        close()
    }
}

private fun buildFoxEarPath(f: UniformFrame, isLeft: Boolean): Path {
    val cx = 0.80f
    val cy = 0.705f
    val sign = if (isLeft) -1f else 1f
    return Path().apply {
        moveTo(f.x(cx + sign * 0.054f), f.y(cy - 0.032f))
        cubicTo(f.x(cx + sign * 0.064f), f.y(cy - 0.078f), f.x(cx + sign * 0.046f), f.y(cy - 0.106f), f.x(cx + sign * 0.036f), f.y(cy - 0.104f))
        cubicTo(f.x(cx + sign * 0.024f), f.y(cy - 0.082f), f.x(cx + sign * 0.016f), f.y(cy - 0.064f), f.x(cx + sign * 0.012f), f.y(cy - 0.048f))
        close()
    }
}

private fun buildDragonWingPath(f: UniformFrame, isLeft: Boolean): Path {
    val cx = 0.80f
    val cy = 0.635f
    val sign = if (isLeft) -1f else 1f
    return Path().apply {
        moveTo(f.x(cx + sign * 0.036f), f.y(cy - 0.012f))
        cubicTo(f.x(cx + sign * 0.105f), f.y(cy - 0.064f), f.x(cx + sign * 0.122f), f.y(cy - 0.008f), f.x(cx + sign * 0.098f), f.y(cy + 0.026f))
        quadraticTo(f.x(cx + sign * 0.076f), f.y(cy + 0.010f), f.x(cx + sign * 0.066f), f.y(cy + 0.032f))
        quadraticTo(f.x(cx + sign * 0.052f), f.y(cy + 0.014f), f.x(cx + sign * 0.036f), f.y(cy + 0.022f))
        close()
    }
}

private fun buildClassicHairPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.342f), f.y(0.305f))
    cubicTo(f.x(0.324f), f.y(0.220f), f.x(0.382f), f.y(0.146f), f.x(0.495f), f.y(0.148f))
    cubicTo(f.x(0.514f), f.y(0.128f), f.x(0.556f), f.y(0.132f), f.x(0.568f), f.y(0.156f))
    cubicTo(f.x(0.635f), f.y(0.172f), f.x(0.674f), f.y(0.232f), f.x(0.658f), f.y(0.305f))
    cubicTo(f.x(0.642f), f.y(0.268f), f.x(0.618f), f.y(0.236f), f.x(0.585f), f.y(0.232f))
    quadraticTo(f.x(0.548f), f.y(0.252f), f.x(0.516f), f.y(0.228f))
    quadraticTo(f.x(0.464f), f.y(0.255f), f.x(0.418f), f.y(0.230f))
    cubicTo(f.x(0.384f), f.y(0.238f), f.x(0.358f), f.y(0.268f), f.x(0.342f), f.y(0.305f))
    close()
}

private fun buildExplorerHairPath(f: UniformFrame): Path = Path().apply {
    moveTo(f.x(0.336f), f.y(0.312f))
    cubicTo(f.x(0.310f), f.y(0.235f), f.x(0.356f), f.y(0.150f), f.x(0.448f), f.y(0.142f))
    quadraticTo(f.x(0.484f), f.y(0.118f), f.x(0.525f), f.y(0.140f))
    quadraticTo(f.x(0.576f), f.y(0.124f), f.x(0.606f), f.y(0.160f))
    cubicTo(f.x(0.668f), f.y(0.184f), f.x(0.686f), f.y(0.248f), f.x(0.664f), f.y(0.312f))
    cubicTo(f.x(0.642f), f.y(0.268f), f.x(0.620f), f.y(0.244f), f.x(0.585f), f.y(0.240f))
    quadraticTo(f.x(0.535f), f.y(0.256f), f.x(0.495f), f.y(0.236f))
    quadraticTo(f.x(0.444f), f.y(0.258f), f.x(0.405f), f.y(0.238f))
    cubicTo(f.x(0.372f), f.y(0.248f), f.x(0.354f), f.y(0.275f), f.x(0.336f), f.y(0.312f))
    close()
}

internal fun canonicalAvatarDrawableKey(rawKey: String): String = when (rawKey.trim()) {
    "avatar_bg_garden" -> "bg_stage_firefly_forest"
    "avatar_bg_galaxy" -> "bg_stage_galaxy_observatory"
    "avatar_shoes_cloud" -> "avatar_shoes_cloud_wings"
    "avatar_shoes_rocket" -> "avatar_shoes_rocket_boots"
    "avatar_outfit_ludiko" -> "avatar_outfit_cotton_candy_tee"
    "avatar_outfit_solar_astro" -> "avatar_outfit_pastel_astronaut"
    "avatar_hair_explorer" -> "avatar_hair_classic_short"
    "avatar_hair_starlight" -> "avatar_hair_explorer_band"
    "avatar_glasses_inventor" -> "avatar_glasses_mint_round"
    "avatar_head_syllable_crown" -> "avatar_hat_golden_math_crown"
    "avatar_pet_owl" -> "avatar_pet_wise_owl"
    "avatar_pet_mini_bot" -> "avatar_pet_crystal_dragon"
    else -> rawKey.trim()
}

internal fun DrawScope.drawStageBackground(drawableKey: String) {
    val w = size.width
    val h = size.height
    val u = minOf(w, h)
    val lineStroke = Stroke(width = (u * 0.008f).coerceIn(1.5f, 3.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (drawableKey) {
        "bg_stage_firefly_forest" -> {
            drawRect(brush = FireflyForestSkyGradient)

            drawOval(
                color = Color(0x88FFFDF7),
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = Size(w * 0.28f, h * 0.10f)
            )
            drawOval(
                color = Color(0x88FFFDF7),
                topLeft = Offset(w * 0.62f, h * 0.11f),
                size = Size(w * 0.26f, h * 0.09f)
            )

            val farHill = Path().apply {
                moveTo(0f, h * 0.68f)
                cubicTo(w * 0.25f, h * 0.56f, w * 0.52f, h * 0.60f, w * 0.78f, h * 0.66f)
                quadraticTo(w * 0.90f, h * 0.68f, w, h * 0.64f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(farHill, Color(0xFF9CD8B8))

            drawStylizedTree(Offset(w * 0.14f, h * 0.66f), u * 0.16f, Color(0xFF6BBF92), Color(0xFF8C6245))
            drawStylizedTree(Offset(w * 0.87f, h * 0.67f), u * 0.19f, Color(0xFF5FB588), Color(0xFF7D543B))

            val midHill = Path().apply {
                moveTo(0f, h * 0.74f)
                cubicTo(w * 0.28f, h * 0.69f, w * 0.64f, h * 0.77f, w, h * 0.71f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(midHill, Color(0xFF7AD09B))
            drawPath(midHill, Color(0x45262033), style = lineStroke)

            val frontMeadow = Path().apply {
                moveTo(0f, h * 0.80f)
                quadraticTo(w * 0.50f, h * 0.75f, w, h * 0.81f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(frontMeadow, Color(0xFF5DBE82))

            drawOval(
                color = Color(0x40FFFDF7),
                topLeft = Offset(w * 0.20f, h * 0.84f),
                size = Size(w * 0.14f, h * 0.032f)
            )
            drawOval(
                color = Color(0x40FFFDF7),
                topLeft = Offset(w * 0.68f, h * 0.87f),
                size = Size(w * 0.12f, h * 0.028f)
            )

            drawLittleMushroom(Offset(w * 0.17f, h * 0.83f), u * 0.045f)
            drawLittleMushroom(Offset(w * 0.84f, h * 0.85f), u * 0.038f)

            for (index in FireflyNormalizedPositions.indices) {
                val normalized = FireflyNormalizedPositions[index]
                val pos = Offset(w * normalized.x, h * normalized.y)
                drawCircle(color = Color(0x55FEF08A), radius = u * 0.044f, center = pos)
                drawCircle(color = Color(0xAAFEF08A), radius = u * 0.024f, center = pos)
                drawCircle(color = Color(0xFFFFFCE0), radius = u * 0.011f, center = pos)
            }
        }

        "bg_stage_galaxy_observatory" -> {
            drawRect(brush = GalaxyObservatorySkyGradient)

            drawOval(
                color = Color(0x28A78BFA),
                topLeft = Offset(-w * 0.10f, h * 0.16f),
                size = Size(w * 0.72f, h * 0.34f)
            )
            drawOval(
                color = Color(0x2438BDF8),
                topLeft = Offset(w * 0.42f, h * 0.28f),
                size = Size(w * 0.66f, h * 0.30f)
            )

            val constellationStroke = Stroke(width = 2f, pathEffect = ConstellationDashEffect)
            drawLine(
                color = Color(0x66E9D5FF),
                start = Offset(w * 0.12f, h * 0.14f),
                end = Offset(w * 0.36f, h * 0.10f),
                strokeWidth = 2f,
                pathEffect = ConstellationDashEffect
            )
            drawLine(
                color = Color(0x66E9D5FF),
                start = Offset(w * 0.36f, h * 0.10f),
                end = Offset(w * 0.62f, h * 0.13f),
                strokeWidth = 2f,
                pathEffect = ConstellationDashEffect
            )

            for (index in GalaxyStarPositions.indices) {
                val p = GalaxyStarPositions[index]
                drawFourPointStar(
                    center = Offset(w * p.x, h * p.y),
                    radius = if (index % 2 == 0) u * 0.022f else u * 0.014f,
                    color = if (index % 3 == 0) Color(0xFFFDE68A) else Color(0xFFFFFDF7)
                )
            }

            val saturnCenter = Offset(w * 0.19f, h * 0.25f)
            drawCircle(color = Color(0xFFF6C667), radius = u * 0.088f, center = saturnCenter)
            drawCircle(
                color = Color(0x55FFFDF7),
                radius = u * 0.036f,
                center = Offset(saturnCenter.x - u * 0.026f, saturnCenter.y - u * 0.028f)
            )
            drawCircle(color = InkOutlineColor, radius = u * 0.088f, center = saturnCenter, style = lineStroke)
            rotate(degrees = -18f, pivot = saturnCenter) {
                drawArc(
                    color = Color(0xFFF9A8D4),
                    startAngle = -15f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(saturnCenter.x - u * 0.145f, saturnCenter.y - u * 0.038f),
                    size = Size(u * 0.29f, u * 0.076f),
                    style = Stroke(width = (u * 0.018f).coerceIn(4f, 8f), cap = StrokeCap.Round)
                )
            }

            val moonCenter = Offset(w * 0.83f, h * 0.24f)
            drawCircle(color = Color(0xFFA5F3FC), radius = u * 0.056f, center = moonCenter)
            drawCircle(color = Color(0x55272159), radius = u * 0.016f, center = Offset(moonCenter.x + u * 0.016f, moonCenter.y - u * 0.010f))
            drawCircle(color = Color(0x45272159), radius = u * 0.011f, center = Offset(moonCenter.x - u * 0.018f, moonCenter.y + u * 0.016f))
            drawCircle(color = InkOutlineColor, radius = u * 0.056f, center = moonCenter, style = lineStroke)

            val domeArch = Path().apply {
                moveTo(0f, h * 0.76f)
                quadraticTo(w * 0.50f, h * 0.70f, w, h * 0.76f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(domeArch, Color(0xFF332663))
            drawPath(domeArch, Color(0x88C4B5FD), style = lineStroke)

            drawOval(
                color = Color(0xFF473682),
                topLeft = Offset(w * 0.12f, h * 0.78f),
                size = Size(w * 0.76f, h * 0.17f)
            )
            drawOval(
                color = Color(0x66FDE68A),
                topLeft = Offset(w * 0.16f, h * 0.80f),
                size = Size(w * 0.68f, h * 0.13f),
                style = constellationStroke
            )
        }

        else -> {
            drawRect(brush = StudyRoomWallGradient)

            val stripeCount = 8
            val stripeW = w / stripeCount
            for (i in 0 until stripeCount step 2) {
                drawRect(
                    color = Color(0x38F5DEC0),
                    topLeft = Offset(i * stripeW, 0f),
                    size = Size(stripeW * 0.45f, h * 0.77f)
                )
            }

            val winLeft = w * 0.67f
            val winTop = h * 0.11f
            val winW = w * 0.24f
            val winH = h * 0.34f
            drawRoundRect(
                color = Color(0xFFCEEBF9),
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winW * 0.45f, winW * 0.45f)
            )
            drawOval(
                color = Color(0xCCFFFDF7),
                topLeft = Offset(winLeft + winW * 0.18f, winTop + winH * 0.25f),
                size = Size(winW * 0.52f, winH * 0.18f)
            )
            drawRoundRect(
                color = Color(0xFFB98256),
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winW * 0.45f, winW * 0.45f),
                style = Stroke(width = (u * 0.016f).coerceIn(3f, 6f))
            )
            drawLine(
                color = Color(0xFFB98256),
                start = Offset(winLeft + winW * 0.5f, winTop + 4f),
                end = Offset(winLeft + winW * 0.5f, winTop + winH - 4f),
                strokeWidth = (u * 0.010f).coerceIn(2f, 4f)
            )
            drawLine(
                color = Color(0xFFB98256),
                start = Offset(winLeft + 4f, winTop + winH * 0.56f),
                end = Offset(winLeft + winW - 4f, winTop + winH * 0.56f),
                strokeWidth = (u * 0.010f).coerceIn(2f, 4f)
            )

            val sunbeam = Path().apply {
                moveTo(winLeft + winW * 0.15f, winTop + winH)
                lineTo(winLeft + winW, winTop + winH)
                lineTo(w * 0.56f, h * 0.85f)
                lineTo(w * 0.24f, h * 0.85f)
                close()
            }
            drawPath(sunbeam, Color(0x28FFF3B0))

            rotate(degrees = -2.5f, pivot = Offset(w * 0.19f, h * 0.28f)) {
                drawRoundRect(
                    color = Color(0xFFC98B5B),
                    topLeft = Offset(w * 0.07f, h * 0.27f),
                    size = Size(w * 0.25f, h * 0.036f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = InkOutlineColor,
                    topLeft = Offset(w * 0.07f, h * 0.27f),
                    size = Size(w * 0.25f, h * 0.036f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = lineStroke
                )
                drawBookOnShelf(Offset(w * 0.095f, h * 0.165f), Size(w * 0.044f, h * 0.105f), Color(0xFFEC729C), lineStroke)
                drawBookOnShelf(Offset(w * 0.145f, h * 0.148f), Size(w * 0.048f, h * 0.122f), Color(0xFF5FA8E8), lineStroke)
                rotate(degrees = 11f, pivot = Offset(w * 0.22f, h * 0.27f)) {
                    drawBookOnShelf(Offset(w * 0.205f, h * 0.174f), Size(w * 0.042f, h * 0.096f), Color(0xFF79C99E), lineStroke)
                }
            }

            drawRect(
                brush = StudyRoomFloorGradient,
                topLeft = Offset(0f, h * 0.77f),
                size = Size(w, h * 0.23f)
            )
            drawRect(
                color = Color(0xFFFFFAF0),
                topLeft = Offset(0f, h * 0.752f),
                size = Size(w, h * 0.022f)
            )
            drawLine(
                color = Color(0x55262033),
                start = Offset(0f, h * 0.774f),
                end = Offset(w, h * 0.774f),
                strokeWidth = 2f
            )
            drawLine(
                color = Color(0x308C5B32),
                start = Offset(0f, h * 0.86f),
                end = Offset(w, h * 0.86f),
                strokeWidth = 1.6f
            )
            drawLine(
                color = Color(0x308C5B32),
                start = Offset(0f, h * 0.94f),
                end = Offset(w, h * 0.94f),
                strokeWidth = 1.6f
            )

            drawOval(
                color = Color(0xFFE7D9FA),
                topLeft = Offset(w * 0.18f, h * 0.80f),
                size = Size(w * 0.64f, h * 0.135f)
            )
            drawOval(
                color = Color(0x807E57C2),
                topLeft = Offset(w * 0.205f, h * 0.812f),
                size = Size(w * 0.59f, h * 0.11f),
                style = Stroke(width = 2f, pathEffect = DashStitchEffect)
            )
            drawOval(
                color = Color(0x55262033),
                topLeft = Offset(w * 0.18f, h * 0.80f),
                size = Size(w * 0.64f, h * 0.135f),
                style = lineStroke
            )
        }
    }
}

private fun DrawScope.drawBookOnShelf(
    topLeft: Offset,
    size: Size,
    color: Color,
    stroke: Stroke
) {
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawLine(
        color = Color(0x99FFFDF7),
        start = Offset(topLeft.x + size.width * 0.25f, topLeft.y + size.height * 0.18f),
        end = Offset(topLeft.x + size.width * 0.75f, topLeft.y + size.height * 0.18f),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = InkOutlineColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(5f, 5f),
        style = stroke
    )
}

private fun DrawScope.drawStylizedTree(
    baseCenter: Offset,
    scale: Float,
    foliageColor: Color,
    trunkColor: Color
) {
    drawRoundRect(
        color = trunkColor,
        topLeft = Offset(baseCenter.x - scale * 0.12f, baseCenter.y - scale * 0.45f),
        size = Size(scale * 0.24f, scale * 0.50f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawCircle(color = foliageColor, radius = scale * 0.44f, center = Offset(baseCenter.x, baseCenter.y - scale * 0.68f))
    drawCircle(color = foliageColor, radius = scale * 0.32f, center = Offset(baseCenter.x - scale * 0.26f, baseCenter.y - scale * 0.50f))
    drawCircle(color = foliageColor, radius = scale * 0.30f, center = Offset(baseCenter.x + scale * 0.26f, baseCenter.y - scale * 0.52f))
    drawCircle(color = Color(0x38FFFDF7), radius = scale * 0.18f, center = Offset(baseCenter.x - scale * 0.14f, baseCenter.y - scale * 0.80f))
}

private fun DrawScope.drawLittleMushroom(base: Offset, scale: Float) {
    drawRoundRect(
        color = Color(0xFFFFF5E1),
        topLeft = Offset(base.x - scale * 0.24f, base.y - scale * 0.45f),
        size = Size(scale * 0.48f, scale * 0.55f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawArc(
        color = Color(0xFFEF6C6C),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(base.x - scale * 0.58f, base.y - scale * 0.88f),
        size = Size(scale * 1.16f, scale * 0.90f)
    )
    drawCircle(color = Color(0xFFFFFDF7), radius = scale * 0.10f, center = Offset(base.x - scale * 0.20f, base.y - scale * 0.62f))
    drawCircle(color = Color(0xFFFFFDF7), radius = scale * 0.08f, center = Offset(base.x + scale * 0.18f, base.y - scale * 0.56f))
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
    scratchPath: Path? = null
) {
    val path = (scratchPath?.apply { reset() } ?: Path()).apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawGroundContactShadow(
    f: UniformFrame,
    shadowFactor: Float,
    hasPet: Boolean
) {
    val mainW = f.dim(0.36f * shadowFactor)
    val mainH = f.dim(0.056f * shadowFactor)
    drawOval(
        color = Color(0x28262033),
        topLeft = Offset(f.x(0.50f) - mainW * 0.5f, f.y(0.842f) - mainH * 0.5f),
        size = Size(mainW, mainH)
    )
    val coreW = mainW * 0.62f
    val coreH = mainH * 0.55f
    drawOval(
        color = Color(0x20262033),
        topLeft = Offset(f.x(0.50f) - coreW * 0.5f, f.y(0.844f) - coreH * 0.5f),
        size = Size(coreW, coreH)
    )
    if (hasPet) {
        drawOval(
            color = Color(0x20262033),
            topLeft = f.offset(0.735f, 0.832f),
            size = f.size(0.13f, 0.032f)
        )
    }
}

private fun DrawScope.drawJoySparkleWave(
    f: UniformFrame,
    progress: Float,
    scratchPath: Path
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val ringRadius = f.dim(0.16f + progress * 0.30f)
    drawCircle(
        color = Color(0xFFF6C644).copy(alpha = alpha * 0.45f),
        radius = ringRadius,
        center = f.offset(0.50f, 0.44f),
        style = Stroke(width = f.dim(0.010f) * (1.2f - progress * 0.6f))
    )
    for (index in 0 until 8) {
        val angle = (index * 45.0 + progress * 24.0) * PI / 180.0
        val dist = f.dim(0.18f + progress * 0.28f)
        val cx = f.x(0.50f) + (cos(angle) * dist).toFloat()
        val cy = f.y(0.42f) + (sin(angle) * dist).toFloat()
        val starSize = f.dim(if (index % 2 == 0) 0.028f else 0.018f) * (1f - progress * 0.35f)
        drawFourPointStar(
            center = Offset(cx, cy),
            radius = starSize,
            color = (if (index % 2 == 0) Color(0xFFF6C644) else Color(0xFFFFFDF7)).copy(alpha = alpha),
            scratchPath = scratchPath
        )
    }
}

private fun DrawScope.drawBaseChildBody(
    geometry: AvatarGeometryCache,
    joyExpression: Float
) {
    val f = geometry.frame
    val skinBase = Color(0xFFFCC79D)
    val skinWarm = Color(0xFFF6AE7E)
    val skinNeckShadow = Color(0xFFE09263)

    drawPath(geometry.leftLegPath, skinBase)
    drawPath(geometry.leftLegPath, InkOutlineColor, style = geometry.outlineStroke)
    drawPath(geometry.rightLegPath, skinBase)
    drawPath(geometry.rightLegPath, InkOutlineColor, style = geometry.outlineStroke)

    drawPath(geometry.leftArmPath, skinBase)
    drawPath(geometry.leftArmPath, InkOutlineColor, style = geometry.outlineStroke)
    drawPath(geometry.rightArmPath, skinBase)
    drawPath(geometry.rightArmPath, InkOutlineColor, style = geometry.outlineStroke)

    drawPath(geometry.torsoPath, skinBase)
    drawPath(geometry.torsoPath, InkOutlineColor, style = geometry.outlineStroke)

    drawRoundRect(
        color = skinWarm,
        topLeft = f.offset(0.456f, 0.405f),
        size = f.size(0.088f, 0.070f),
        cornerRadius = CornerRadius(f.dim(0.025f), f.dim(0.025f))
    )
    drawPath(geometry.chinShadowPath, skinNeckShadow)
    drawRoundRect(
        color = InkOutlineColor,
        topLeft = f.offset(0.456f, 0.405f),
        size = f.size(0.088f, 0.070f),
        cornerRadius = CornerRadius(f.dim(0.025f), f.dim(0.025f)),
        style = geometry.thinOutlineStroke
    )

    drawPath(geometry.leftEarPath, skinBase)
    drawArc(
        color = skinNeckShadow,
        startAngle = 110f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = f.offset(0.330f, 0.302f),
        size = f.size(0.024f, 0.028f),
        style = geometry.thinOutlineStroke
    )
    drawPath(geometry.leftEarPath, InkOutlineColor, style = geometry.outlineStroke)

    drawPath(geometry.rightEarPath, skinBase)
    drawArc(
        color = skinNeckShadow,
        startAngle = -80f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = f.offset(0.646f, 0.302f),
        size = f.size(0.024f, 0.028f),
        style = geometry.thinOutlineStroke
    )
    drawPath(geometry.rightEarPath, InkOutlineColor, style = geometry.outlineStroke)

    drawPath(
        path = geometry.headPath,
        brush = geometry.headSkinBrush
    )
    drawArc(
        color = RimLightWarm,
        startAngle = 195f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = f.offset(0.362f, 0.190f),
        size = f.size(0.276f, 0.220f),
        style = Stroke(width = f.dim(0.011f), cap = StrokeCap.Round)
    )
    drawPath(geometry.headPath, InkOutlineColor, style = geometry.outlineStroke)

    drawOval(
        color = Color(0x88F98F8E),
        topLeft = f.offset(0.376f, 0.330f),
        size = f.size(0.056f, 0.032f)
    )
    drawOval(
        color = Color(0x88F98F8E),
        topLeft = f.offset(0.568f, 0.330f),
        size = f.size(0.056f, 0.032f)
    )
    drawCircle(color = Color(0x80FFFDF7), radius = f.dim(0.006f), center = f.offset(0.394f, 0.340f))
    drawCircle(color = Color(0x80FFFDF7), radius = f.dim(0.006f), center = f.offset(0.586f, 0.340f))

    val browLift = joyExpression * 0.012f
    drawArc(
        color = Color(0xFF4A312C),
        startAngle = 205f,
        sweepAngle = 125f,
        useCenter = false,
        topLeft = f.offset(0.408f, 0.248f - browLift),
        size = f.size(0.060f, 0.026f),
        style = geometry.thinOutlineStroke
    )
    drawArc(
        color = Color(0xFF4A312C),
        startAngle = 210f,
        sweepAngle = 125f,
        useCenter = false,
        topLeft = f.offset(0.532f, 0.248f - browLift),
        size = f.size(0.060f, 0.026f),
        style = geometry.thinOutlineStroke
    )

    if (joyExpression > 0.35f) {
        drawArc(
            color = InkOutlineColor,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = f.offset(0.412f, 0.282f),
            size = f.size(0.056f, 0.038f),
            style = geometry.outlineStroke
        )
        drawArc(
            color = InkOutlineColor,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = f.offset(0.532f, 0.282f),
            size = f.size(0.056f, 0.038f),
            style = geometry.outlineStroke
        )
    } else {
        drawExpressiveEye(f, centerX = 0.440f, centerY = 0.298f, isLeft = true, stroke = geometry.thinOutlineStroke)
        drawExpressiveEye(f, centerX = 0.560f, centerY = 0.298f, isLeft = false, stroke = geometry.thinOutlineStroke)
    }

    drawArc(
        color = Color(0xFFD98759),
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = f.offset(0.488f, 0.324f),
        size = f.size(0.024f, 0.015f),
        style = geometry.thinOutlineStroke
    )
    drawCircle(color = RimLightWarm, radius = f.dim(0.0045f), center = f.offset(0.496f, 0.326f))

    if (joyExpression > 0.35f) {
        drawPath(geometry.happyMouthPath, Color(0xFF9F3A38))
        drawArc(
            color = Color(0xFFF48FB1),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = true,
            topLeft = f.offset(0.480f, 0.372f),
            size = f.size(0.044f, 0.026f)
        )
        drawPath(geometry.happyMouthPath, InkOutlineColor, style = geometry.thinOutlineStroke)
    } else {
        drawPath(geometry.smilePath, InkOutlineColor, style = geometry.outlineStroke)
        drawArc(
            color = InkOutlineColor,
            startAngle = 290f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = f.offset(0.540f, 0.348f),
            size = f.size(0.016f, 0.014f),
            style = geometry.thinOutlineStroke
        )
    }
}

private fun DrawScope.drawExpressiveEye(
    f: UniformFrame,
    centerX: Float,
    centerY: Float,
    isLeft: Boolean,
    stroke: Stroke
) {
    drawOval(
        color = Color(0xFFFFFDF7),
        topLeft = f.offset(centerX - 0.026f, centerY - 0.025f),
        size = f.size(0.052f, 0.050f)
    )
    drawCircle(
        color = Color(0xFF473359),
        radius = f.dim(0.0205f),
        center = f.offset(centerX, centerY + 0.002f)
    )
    drawCircle(
        color = InkOutlineColor,
        radius = f.dim(0.0125f),
        center = f.offset(centerX, centerY + 0.002f)
    )
    drawCircle(
        color = Color(0xFFFFFDF7),
        radius = f.dim(0.0068f),
        center = f.offset(centerX - 0.007f, centerY - 0.006f)
    )
    drawCircle(
        color = Color(0xDDFFFDF7),
        radius = f.dim(0.0032f),
        center = f.offset(centerX + 0.008f, centerY + 0.008f)
    )
    val lashStart = if (isLeft) 190f else 185f
    drawArc(
        color = InkOutlineColor,
        startAngle = lashStart,
        sweepAngle = 165f,
        useCenter = false,
        topLeft = f.offset(centerX - 0.028f, centerY - 0.026f),
        size = f.size(0.056f, 0.044f),
        style = stroke
    )
}

private fun DrawScope.drawGuardianBackCape(geometry: AvatarGeometryCache) {
    val capePath = geometry.capePath ?: buildGuardianCapePath(geometry.frame)
    val f = geometry.frame
    drawPath(path = capePath, brush = GuardianCapeGradient)
    drawLine(
        color = Color(0x38052E16),
        start = f.offset(0.39f, 0.56f),
        end = f.offset(0.34f, 0.81f),
        strokeWidth = f.dim(0.012f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0x38052E16),
        start = f.offset(0.61f, 0.56f),
        end = f.offset(0.66f, 0.81f),
        strokeWidth = f.dim(0.012f),
        cap = StrokeCap.Round
    )
    drawPath(
        path = capePath,
        color = Color(0xFFF6C644),
        style = Stroke(width = f.dim(0.016f), join = StrokeJoin.Round)
    )
    drawPath(path = capePath, color = InkOutlineColor, style = geometry.outlineStroke)
}

internal fun DrawScope.drawAvatarLayer(drawableKey: String, propellerAngle: Float) {
    val cache = buildAvatarGeometryCache(
        size = size,
        activeKeys = listOf(drawableKey)
    )
    drawAvatarLayerWithCache(drawableKey, propellerAngle, cache)
}

private fun DrawScope.drawAvatarLayerWithCache(
    drawableKey: String,
    propellerAngle: Float,
    geometry: AvatarGeometryCache
) {
    val f = geometry.frame
    val outline = geometry.outlineStroke
    val thin = geometry.thinOutlineStroke
    val stitch = geometry.stitchStroke
    val starScratch = geometry.starScratchPath

    when (drawableKey) {
        "avatar_shoes_basic_white" -> {
            drawSneakerPair(geometry, Color(0xFFFFFDF7), Color(0xFFE7DFCF), Color(0xFF60A5FA))
        }

        "avatar_shoes_cloud_wings" -> {
            drawPath(geometry.leftCloudWingPath, Color(0xFFFFFDF7))
            drawPath(geometry.leftCloudWingPath, InkOutlineColor, style = thin)
            drawPath(geometry.rightCloudWingPath, Color(0xFFFFFDF7))
            drawPath(geometry.rightCloudWingPath, InkOutlineColor, style = thin)
            drawSneakerPair(geometry, Color(0xFF7DD3FC), Color(0xFFFFFDF7), Color(0xFFF6C644))
        }

        "avatar_shoes_rocket_boots" -> {
            for (side in 0..1) {
                val bx = if (side == 0) 0.382f else 0.514f
                drawOval(
                    color = Color(0xAAFB923C),
                    topLeft = f.offset(bx + 0.022f, 0.842f),
                    size = f.size(0.058f, 0.024f)
                )
                drawRoundRect(
                    color = Color(0xFFFA8A3B),
                    topLeft = f.offset(bx, 0.742f),
                    size = f.size(0.104f, 0.108f),
                    cornerRadius = CornerRadius(f.dim(0.026f), f.dim(0.026f))
                )
                drawRoundRect(
                    color = Color(0xFFFFE066),
                    topLeft = f.offset(bx + 0.004f, 0.778f),
                    size = f.size(0.096f, 0.020f),
                    cornerRadius = CornerRadius(f.dim(0.008f), f.dim(0.008f))
                )
                drawRoundRect(
                    color = Color(0xFF3E3552),
                    topLeft = f.offset(bx, 0.828f),
                    size = f.size(0.104f, 0.024f),
                    cornerRadius = CornerRadius(f.dim(0.012f), f.dim(0.012f))
                )
                drawLine(
                    color = RimLightWarm,
                    start = f.offset(bx + 0.018f, 0.754f),
                    end = f.offset(bx + 0.018f, 0.816f),
                    strokeWidth = f.dim(0.009f),
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = InkOutlineColor,
                    topLeft = f.offset(bx, 0.742f),
                    size = f.size(0.104f, 0.108f),
                    cornerRadius = CornerRadius(f.dim(0.026f), f.dim(0.026f)),
                    style = outline
                )
            }
        }

        "avatar_outfit_cotton_candy_tee" -> {
            drawRoundRect(
                color = Color(0xFF70A4E8),
                topLeft = f.offset(0.392f, 0.625f),
                size = f.size(0.216f, 0.102f),
                cornerRadius = CornerRadius(f.dim(0.026f), f.dim(0.026f))
            )
            drawLine(
                color = Color(0x66262033),
                start = f.offset(0.500f, 0.665f),
                end = f.offset(0.500f, 0.725f),
                strokeWidth = f.dim(0.009f),
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = InkOutlineColor,
                topLeft = f.offset(0.392f, 0.625f),
                size = f.size(0.216f, 0.102f),
                cornerRadius = CornerRadius(f.dim(0.026f), f.dim(0.026f)),
                style = outline
            )

            val teePath = geometry.teePath ?: buildCottonCandyTeePath(f)
            drawPath(path = teePath, brush = geometry.teeBrush)
            drawLine(
                color = Color(0x55262033),
                start = f.offset(0.415f, 0.618f),
                end = f.offset(0.468f, 0.628f),
                strokeWidth = f.dim(0.006f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0x70FFFFFF),
                start = f.offset(0.395f, 0.638f),
                end = f.offset(0.605f, 0.638f),
                strokeWidth = f.dim(0.006f),
                pathEffect = DashStitchEffect
            )
            drawPath(teePath, InkOutlineColor, style = outline)
            drawArc(
                color = Color(0xFFF472B6),
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = f.offset(0.440f, 0.448f),
                size = f.size(0.120f, 0.044f),
                style = Stroke(width = f.dim(0.012f), cap = StrokeCap.Round)
            )
        }

        "avatar_outfit_artist_overalls" -> {
            val shirtPath = geometry.artistShirtPath ?: buildArtistShirtPath(f)
            drawPath(shirtPath, Color(0xFFFDE68A))
            drawPath(shirtPath, InkOutlineColor, style = outline)

            val overallsPath = geometry.artistOverallsPath ?: buildArtistOverallsPath(f)
            drawPath(overallsPath, Color(0xFF4F8CD6))
            drawPath(overallsPath, Color(0x99FFFDF7), style = stitch)
            drawRoundRect(
                color = Color(0xFF4F8CD6),
                topLeft = f.offset(0.410f, 0.462f),
                size = f.size(0.036f, 0.072f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f))
            )
            drawRoundRect(
                color = Color(0xFF4F8CD6),
                topLeft = f.offset(0.554f, 0.462f),
                size = f.size(0.036f, 0.072f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f))
            )
            drawRoundRect(
                color = InkOutlineColor,
                topLeft = f.offset(0.410f, 0.462f),
                size = f.size(0.036f, 0.072f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f)),
                style = thin
            )
            drawRoundRect(
                color = InkOutlineColor,
                topLeft = f.offset(0.554f, 0.462f),
                size = f.size(0.036f, 0.072f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f)),
                style = thin
            )

            drawLine(
                color = Color(0xFFFB7185),
                start = f.offset(0.470f, 0.548f),
                end = f.offset(0.456f, 0.506f),
                strokeWidth = f.dim(0.012f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF34D399),
                start = f.offset(0.528f, 0.548f),
                end = f.offset(0.542f, 0.508f),
                strokeWidth = f.dim(0.011f),
                cap = StrokeCap.Round
            )

            drawRoundRect(
                color = Color(0xFF3B77C2),
                topLeft = f.offset(0.442f, 0.545f),
                size = f.size(0.116f, 0.068f),
                cornerRadius = CornerRadius(f.dim(0.018f), f.dim(0.018f))
            )
            drawRoundRect(
                color = Color(0xBBFFFDF7),
                topLeft = f.offset(0.448f, 0.551f),
                size = f.size(0.104f, 0.056f),
                cornerRadius = CornerRadius(f.dim(0.014f), f.dim(0.014f)),
                style = stitch
            )
            drawCircle(color = Color(0xFFF6C644), radius = f.dim(0.012f), center = f.offset(0.428f, 0.530f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.012f), center = f.offset(0.428f, 0.530f), style = thin)
            drawCircle(color = Color(0xFFF6C644), radius = f.dim(0.012f), center = f.offset(0.572f, 0.530f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.012f), center = f.offset(0.572f, 0.530f), style = thin)

            drawCircle(color = Color(0xFFF43F5E), radius = f.dim(0.013f), center = f.offset(0.432f, 0.656f))
            drawCircle(color = Color(0xFFFBBF24), radius = f.dim(0.010f), center = f.offset(0.562f, 0.672f))
            drawPath(overallsPath, InkOutlineColor, style = outline)
        }

        "avatar_outfit_pastel_astronaut" -> {
            val suitPath = geometry.astronautSuitPath ?: buildAstronautSuitPath(f)
            drawPath(suitPath, Color(0xFFF8F5FF))
            drawRoundRect(
                color = Color(0xFFC084FC),
                topLeft = f.offset(0.378f, 0.596f),
                size = f.size(0.244f, 0.036f),
                cornerRadius = CornerRadius(f.dim(0.012f), f.dim(0.012f))
            )
            drawRoundRect(
                color = Color(0xFFF6C644),
                topLeft = f.offset(0.474f, 0.592f),
                size = f.size(0.052f, 0.044f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f))
            )
            drawRoundRect(
                color = Color(0xFFE0F2FE),
                topLeft = f.offset(0.448f, 0.506f),
                size = f.size(0.104f, 0.068f),
                cornerRadius = CornerRadius(f.dim(0.016f), f.dim(0.016f))
            )
            drawRoundRect(
                color = InkOutlineColor,
                topLeft = f.offset(0.448f, 0.506f),
                size = f.size(0.104f, 0.068f),
                cornerRadius = CornerRadius(f.dim(0.016f), f.dim(0.016f)),
                style = thin
            )
            drawCircle(color = Color(0xFF38BDF8), radius = f.dim(0.015f), center = f.offset(0.480f, 0.540f))
            drawFourPointStar(center = f.offset(0.524f, 0.540f), radius = f.dim(0.016f), color = Color(0xFFF59E0B), scratchPath = starScratch)
            drawArc(
                color = Color(0xFFA78BFA),
                startAngle = 12f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = f.offset(0.412f, 0.442f),
                size = f.size(0.176f, 0.046f),
                style = Stroke(width = f.dim(0.016f), cap = StrokeCap.Round)
            )
            drawPath(suitPath, InkOutlineColor, style = outline)
        }

        "avatar_outfit_guardian_cape" -> {
            val tunicPath = geometry.guardianTunicPath ?: buildGuardianTunicPath(f)
            drawPath(tunicPath, Color(0xFF0E684A))
            drawRoundRect(
                color = Color(0xFFF6C644),
                topLeft = f.offset(0.382f, 0.602f),
                size = f.size(0.236f, 0.032f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f))
            )
            drawLine(
                color = Color(0xAAFFFDF7),
                start = f.offset(0.396f, 0.714f),
                end = f.offset(0.604f, 0.714f),
                strokeWidth = f.dim(0.008f),
                pathEffect = DashStitchEffect
            )
            drawCircle(color = Color(0xFFF6C644), radius = f.dim(0.034f), center = f.offset(0.500f, 0.528f))
            drawCircle(color = Color(0xFFFFF3C7), radius = f.dim(0.018f), center = f.offset(0.495f, 0.522f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.034f), center = f.offset(0.500f, 0.528f), style = thin)
            drawPath(tunicPath, InkOutlineColor, style = outline)
        }

        "avatar_pet_wise_owl" -> {
            val cx = 0.80f
            val cy = 0.695f
            val body = geometry.owlBodyPath ?: buildOwlBodyPath(f)
            val leftTuft = geometry.owlLeftTuftPath ?: buildOwlTuftPath(f, true)
            val rightTuft = geometry.owlRightTuftPath ?: buildOwlTuftPath(f, false)
            val beak = geometry.owlBeakPath ?: buildOwlBeakPath(f)

            drawPath(body, Color(0xFF9E7EE6))
            drawOval(
                color = Color(0xFFEDE5FF),
                topLeft = f.offset(cx - 0.044f, cy + 0.002f),
                size = f.size(0.088f, 0.072f)
            )
            for (row in 0..2) {
                val vy = cy + 0.022f + row * 0.018f
                for (col in -1..1) {
                    val vx = cx + col * 0.022f
                    drawArc(
                        color = Color(0xFF8363CC),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = f.offset(vx - 0.010f, vy),
                        size = f.size(0.020f, 0.012f),
                        style = thin
                    )
                }
            }
            drawPath(leftTuft, Color(0xFF8363CC))
            drawPath(leftTuft, InkOutlineColor, style = thin)
            drawPath(rightTuft, Color(0xFF8363CC))
            drawPath(rightTuft, InkOutlineColor, style = thin)

            drawRoundRect(
                color = Color(0xFFE55959),
                topLeft = f.offset(cx - 0.058f, cy + 0.002f),
                size = f.size(0.116f, 0.028f),
                cornerRadius = CornerRadius(f.dim(0.014f), f.dim(0.014f))
            )
            drawRoundRect(
                color = Color(0xFFE55959),
                topLeft = f.offset(cx + 0.026f, cy + 0.018f),
                size = f.size(0.026f, 0.048f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f))
            )
            drawLine(
                color = Color(0xFFF6C644),
                start = f.offset(cx - 0.046f, cy + 0.016f),
                end = f.offset(cx + 0.046f, cy + 0.016f),
                strokeWidth = f.dim(0.007f),
                pathEffect = DashStitchEffect
            )
            drawRoundRect(
                color = InkOutlineColor,
                topLeft = f.offset(cx - 0.058f, cy + 0.002f),
                size = f.size(0.116f, 0.028f),
                cornerRadius = CornerRadius(f.dim(0.014f), f.dim(0.014f)),
                style = thin
            )

            drawCircle(color = Color(0xFFFFFDF7), radius = f.dim(0.026f), center = f.offset(cx - 0.026f, cy - 0.026f))
            drawCircle(color = Color(0xFFFFFDF7), radius = f.dim(0.026f), center = f.offset(cx + 0.026f, cy - 0.026f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.026f), center = f.offset(cx - 0.026f, cy - 0.026f), style = thin)
            drawCircle(color = InkOutlineColor, radius = f.dim(0.026f), center = f.offset(cx + 0.026f, cy - 0.026f), style = thin)
            drawCircle(color = InkOutlineColor, radius = f.dim(0.012f), center = f.offset(cx - 0.024f, cy - 0.024f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.012f), center = f.offset(cx + 0.024f, cy - 0.024f))
            drawCircle(color = Color.White, radius = f.dim(0.0045f), center = f.offset(cx - 0.028f, cy - 0.028f))
            drawCircle(color = Color.White, radius = f.dim(0.0045f), center = f.offset(cx + 0.020f, cy - 0.028f))

            drawPath(beak, Color(0xFFF59E0B))
            drawPath(beak, InkOutlineColor, style = thin)
            drawPath(body, InkOutlineColor, style = outline)
        }

        "avatar_pet_crystal_fox" -> {
            val cx = 0.80f
            val cy = 0.705f
            val tail = geometry.foxTailPath ?: buildFoxTailPath(f)
            val body = geometry.foxBodyPath ?: buildFoxBodyPath(f)
            val earL = geometry.foxEarLeftPath ?: buildFoxEarPath(f, true)
            val earR = geometry.foxEarRightPath ?: buildFoxEarPath(f, false)

            drawPath(tail, Color(0xFFFB7185))
            drawCircle(color = Color(0xFFFFF5F7), radius = f.dim(0.024f), center = f.offset(cx + 0.096f, cy - 0.028f))
            drawPath(tail, InkOutlineColor, style = outline)

            drawPath(earL, Color(0xFFF43F5E))
            drawPath(earL, InkOutlineColor, style = thin)
            drawPath(earR, Color(0xFFF43F5E))
            drawPath(earR, InkOutlineColor, style = thin)

            drawPath(body, Color(0xFFFB7185))
            drawOval(
                color = Color(0xFFFFF5F7),
                topLeft = f.offset(cx - 0.044f, cy + 0.002f),
                size = f.size(0.088f, 0.056f)
            )
            drawFourPointStar(center = f.offset(cx, cy - 0.036f), radius = f.dim(0.016f), color = Color(0xFF67E8F9), scratchPath = starScratch)
            drawCircle(color = InkOutlineColor, radius = f.dim(0.010f), center = f.offset(cx - 0.024f, cy - 0.010f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.010f), center = f.offset(cx + 0.024f, cy - 0.010f))
            drawCircle(color = Color.White, radius = f.dim(0.004f), center = f.offset(cx - 0.027f, cy - 0.013f))
            drawCircle(color = Color.White, radius = f.dim(0.004f), center = f.offset(cx + 0.021f, cy - 0.013f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.008f), center = f.offset(cx, cy + 0.008f))
            drawPath(body, InkOutlineColor, style = outline)
        }

        "avatar_pet_crystal_dragon" -> {
            val cx = 0.80f
            val cy = 0.635f
            drawCircle(
                brush = DragonAuraBrush,
                radius = f.dim(0.135f),
                center = f.offset(cx, cy)
            )
            val wingL = geometry.dragonWingLeftPath ?: buildDragonWingPath(f, true)
            val wingR = geometry.dragonWingRightPath ?: buildDragonWingPath(f, false)
            val hornL = geometry.dragonHornLeftPath ?: buildDragonHornPath(f, true)
            val hornR = geometry.dragonHornRightPath ?: buildDragonHornPath(f, false)

            drawPath(wingL, Color(0xAA38BDF8))
            drawPath(wingL, InkOutlineColor, style = thin)
            drawPath(wingR, Color(0xAA38BDF8))
            drawPath(wingR, InkOutlineColor, style = thin)

            drawPath(hornL, Color(0xFFF6C644))
            drawPath(hornL, InkOutlineColor, style = thin)
            drawPath(hornR, Color(0xFFF6C644))
            drawPath(hornR, InkOutlineColor, style = thin)

            drawOval(
                color = Color(0xFF2DD4BF),
                topLeft = f.offset(cx - 0.064f, cy - 0.062f),
                size = f.size(0.128f, 0.124f)
            )
            drawOval(
                color = Color(0xFFA7F3D0),
                topLeft = f.offset(cx - 0.038f, cy + 0.002f),
                size = f.size(0.076f, 0.052f)
            )
            drawArc(
                color = RimLightCool,
                startAngle = 200f,
                sweepAngle = 75f,
                useCenter = false,
                topLeft = f.offset(cx - 0.054f, cy - 0.052f),
                size = f.size(0.108f, 0.100f),
                style = Stroke(width = f.dim(0.008f), cap = StrokeCap.Round)
            )
            drawCircle(color = InkOutlineColor, radius = f.dim(0.011f), center = f.offset(cx - 0.022f, cy - 0.014f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.011f), center = f.offset(cx + 0.022f, cy - 0.014f))
            drawCircle(color = Color.White, radius = f.dim(0.0045f), center = f.offset(cx - 0.025f, cy - 0.018f))
            drawCircle(color = Color.White, radius = f.dim(0.0045f), center = f.offset(cx + 0.019f, cy - 0.018f))
            drawOval(
                color = InkOutlineColor,
                topLeft = f.offset(cx - 0.064f, cy - 0.062f),
                size = f.size(0.128f, 0.124f),
                style = outline
            )
            drawFourPointStar(center = f.offset(cx - 0.090f, cy - 0.068f), radius = f.dim(0.016f), color = Color(0xFFFDE047), scratchPath = starScratch)
            drawFourPointStar(center = f.offset(cx + 0.096f, cy - 0.054f), radius = f.dim(0.013f), color = Color(0xFFE0F2FE), scratchPath = starScratch)
        }

        "avatar_glasses_mint_round" -> {
            val mint = Color(0xFF149E72)
            val lensFill = Color(0x38D1FAE5)
            val r = f.dim(0.044f)
            val frameStroke = Stroke(width = f.dim(0.016f), cap = StrokeCap.Round)

            drawCircle(color = OcclusionShadowColor, radius = r, center = f.offset(0.440f, 0.308f), style = frameStroke)
            drawCircle(color = OcclusionShadowColor, radius = r, center = f.offset(0.560f, 0.308f), style = frameStroke)

            drawCircle(color = lensFill, radius = r, center = f.offset(0.440f, 0.298f))
            drawCircle(color = lensFill, radius = r, center = f.offset(0.560f, 0.298f))

            drawLine(color = Color(0x99FFFFFF), start = f.offset(0.420f, 0.282f), end = f.offset(0.438f, 0.270f), strokeWidth = f.dim(0.008f), cap = StrokeCap.Round)
            drawLine(color = Color(0x99FFFFFF), start = f.offset(0.540f, 0.282f), end = f.offset(0.558f, 0.270f), strokeWidth = f.dim(0.008f), cap = StrokeCap.Round)

            drawCircle(color = mint, radius = r, center = f.offset(0.440f, 0.298f), style = frameStroke)
            drawCircle(color = mint, radius = r, center = f.offset(0.560f, 0.298f), style = frameStroke)
            drawCircle(color = InkOutlineColor, radius = r + f.dim(0.006f), center = f.offset(0.440f, 0.298f), style = thin)
            drawCircle(color = InkOutlineColor, radius = r + f.dim(0.006f), center = f.offset(0.560f, 0.298f), style = thin)

            drawArc(
                color = mint,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = f.offset(0.480f, 0.286f),
                size = f.size(0.040f, 0.022f),
                style = Stroke(width = f.dim(0.014f), cap = StrokeCap.Round)
            )
            drawLine(color = InkOutlineColor, start = f.offset(0.354f, 0.292f), end = f.offset(0.396f, 0.296f), strokeWidth = f.dim(0.010f), cap = StrokeCap.Round)
            drawLine(color = InkOutlineColor, start = f.offset(0.604f, 0.296f), end = f.offset(0.646f, 0.292f), strokeWidth = f.dim(0.010f), cap = StrokeCap.Round)
        }

        "avatar_glasses_star_frames" -> {
            val starLeft = geometry.starLeftPath ?: buildStarPath(f.offset(0.438f, 0.298f), f.dim(0.056f), f.dim(0.028f))
            val starRight = geometry.starRightPath ?: buildStarPath(f.offset(0.562f, 0.298f), f.dim(0.056f), f.dim(0.028f))
            val starFill = Color(0x45E9D5FF)
            val starStroke = Stroke(width = f.dim(0.016f), join = StrokeJoin.Round)

            drawPath(starLeft, starFill)
            drawPath(starRight, starFill)
            drawPath(starLeft, Color(0xFF9333EA), style = starStroke)
            drawPath(starRight, Color(0xFF9333EA), style = starStroke)
            drawPath(starLeft, InkOutlineColor, style = thin)
            drawPath(starRight, InkOutlineColor, style = thin)

            drawLine(
                color = Color(0xFFF6C644),
                start = f.offset(0.484f, 0.296f),
                end = f.offset(0.516f, 0.296f),
                strokeWidth = f.dim(0.016f),
                cap = StrokeCap.Round
            )
            drawFourPointStar(center = f.offset(0.396f, 0.264f), radius = f.dim(0.013f), color = Color(0xFFFDE047), scratchPath = starScratch)
            drawFourPointStar(center = f.offset(0.604f, 0.264f), radius = f.dim(0.013f), color = Color(0xFFFDE047), scratchPath = starScratch)
        }

        "avatar_hair_classic_short" -> {
            val hairPath = geometry.classicHairPath ?: buildClassicHairPath(f)
            drawArc(
                color = OcclusionShadowColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = f.offset(0.368f, 0.228f),
                size = f.size(0.264f, 0.052f),
                style = Stroke(width = f.dim(0.016f), cap = StrokeCap.Round)
            )
            drawPath(path = hairPath, brush = geometry.classicHairBrush)
            drawArc(
                color = Color(0x55FFFFFF),
                startAngle = 210f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = f.offset(0.388f, 0.168f),
                size = f.size(0.224f, 0.095f),
                style = Stroke(width = f.dim(0.012f), cap = StrokeCap.Round)
            )
            drawPath(hairPath, InkOutlineColor, style = outline)
        }

        "avatar_hair_explorer_band" -> {
            val hairPath = geometry.explorerHairPath ?: buildExplorerHairPath(f)
            val tailRibbon = geometry.explorerRibbonPath ?: buildExplorerRibbonPath(f)
            drawArc(
                color = OcclusionShadowColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = f.offset(0.366f, 0.232f),
                size = f.size(0.268f, 0.054f),
                style = Stroke(width = f.dim(0.016f), cap = StrokeCap.Round)
            )
            drawPath(path = hairPath, brush = geometry.explorerHairBrush)
            drawPath(hairPath, InkOutlineColor, style = outline)

            drawPath(tailRibbon, Color(0xFFA855F7))
            drawPath(tailRibbon, InkOutlineColor, style = thin)

            drawRoundRect(
                color = Color(0xFFB884F8),
                topLeft = f.offset(0.352f, 0.208f),
                size = f.size(0.296f, 0.036f),
                cornerRadius = CornerRadius(f.dim(0.016f), f.dim(0.016f))
            )
            drawLine(
                color = Color(0x99FFFDF7),
                start = f.offset(0.372f, 0.226f),
                end = f.offset(0.628f, 0.226f),
                strokeWidth = f.dim(0.006f),
                pathEffect = DashStitchEffect
            )
            drawRoundRect(
                color = InkOutlineColor,
                topLeft = f.offset(0.352f, 0.208f),
                size = f.size(0.296f, 0.036f),
                cornerRadius = CornerRadius(f.dim(0.016f), f.dim(0.016f)),
                style = thin
            )
            drawFourPointStar(center = f.offset(0.500f, 0.226f), radius = f.dim(0.014f), color = Color(0xFFFDE047), scratchPath = starScratch)
        }

        "avatar_hat_propeller_pastel" -> {
            drawHeadAccessoryShadow(f, y = 0.214f)

            drawArc(
                color = Color(0xFF4BB6EE),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = f.offset(0.352f, 0.128f),
                size = f.size(0.296f, 0.176f)
            )
            drawArc(
                color = Color(0xFFFCD34D),
                startAngle = 235f,
                sweepAngle = 70f,
                useCenter = true,
                topLeft = f.offset(0.352f, 0.128f),
                size = f.size(0.296f, 0.176f)
            )
            drawArc(
                color = InkOutlineColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = f.offset(0.352f, 0.128f),
                size = f.size(0.296f, 0.176f),
                style = outline
            )

            drawOval(
                color = Color(0xFF288CC4),
                topLeft = f.offset(0.340f, 0.200f),
                size = f.size(0.320f, 0.036f)
            )
            drawOval(
                color = InkOutlineColor,
                topLeft = f.offset(0.340f, 0.200f),
                size = f.size(0.320f, 0.036f),
                style = thin
            )

            drawLine(
                color = Color(0xFFF6C644),
                start = f.offset(0.500f, 0.130f),
                end = f.offset(0.500f, 0.090f),
                strokeWidth = f.dim(0.018f),
                cap = StrokeCap.Round
            )
            rotate(degrees = propellerAngle, pivot = f.offset(0.500f, 0.090f)) {
                drawRoundRect(
                    color = Color(0xFFFB5B72),
                    topLeft = f.offset(0.405f, 0.078f),
                    size = f.size(0.190f, 0.024f),
                    cornerRadius = CornerRadius(f.dim(0.014f), f.dim(0.014f))
                )
                drawRoundRect(
                    color = InkOutlineColor,
                    topLeft = f.offset(0.405f, 0.078f),
                    size = f.size(0.190f, 0.024f),
                    cornerRadius = CornerRadius(f.dim(0.014f), f.dim(0.014f)),
                    style = thin
                )
            }
            drawCircle(color = Color(0xFFF6C644), radius = f.dim(0.016f), center = f.offset(0.500f, 0.090f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.016f), center = f.offset(0.500f, 0.090f), style = thin)
        }

        "avatar_hat_syllable_wizard" -> {
            drawHeadAccessoryShadow(f, y = 0.220f)
            val hatPath = geometry.wizardHatPath ?: buildWizardHatPath(f)

            drawOval(
                color = Color(0xFF3E3591),
                topLeft = f.offset(0.285f, 0.192f),
                size = f.size(0.430f, 0.056f)
            )
            drawOval(
                color = InkOutlineColor,
                topLeft = f.offset(0.285f, 0.192f),
                size = f.size(0.430f, 0.056f),
                style = outline
            )

            drawPath(path = hatPath, brush = geometry.wizardHatBrush)
            drawArc(
                color = Color(0xFFF6C644),
                startAngle = 12f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = f.offset(0.362f, 0.180f),
                size = f.size(0.276f, 0.034f),
                style = Stroke(width = f.dim(0.018f), cap = StrokeCap.Round)
            )
            drawFourPointStar(center = f.offset(0.495f, 0.132f), radius = f.dim(0.022f), color = Color(0xFFFDE047), scratchPath = starScratch)
            drawFourPointStar(center = f.offset(0.440f, 0.168f), radius = f.dim(0.014f), color = Color(0xFFBAE6FD), scratchPath = starScratch)
            drawFourPointStar(center = f.offset(0.562f, 0.166f), radius = f.dim(0.014f), color = Color(0xFFFDE047), scratchPath = starScratch)
            drawPath(hatPath, InkOutlineColor, style = outline)
        }

        "avatar_hat_golden_math_crown" -> {
            drawHeadAccessoryShadow(f, y = 0.214f)
            val crownPath = geometry.goldenCrownPath ?: buildGoldenCrownPath(f)
            val bevelHighlight = geometry.crownBevelPath ?: buildCrownBevelPath(f)

            drawPath(path = crownPath, brush = GoldenCrownGradient)
            drawPath(bevelHighlight, Color(0x45FFFDF7))
            drawRoundRect(
                color = Color(0xFFB91C1C),
                topLeft = f.offset(0.372f, 0.196f),
                size = f.size(0.256f, 0.022f),
                cornerRadius = CornerRadius(f.dim(0.010f), f.dim(0.010f))
            )
            drawPath(crownPath, InkOutlineColor, style = outline)

            drawCircle(color = Color(0xFFEF4444), radius = f.dim(0.018f), center = f.offset(0.500f, 0.168f))
            drawCircle(color = Color(0xCCFFFDF7), radius = f.dim(0.006f), center = f.offset(0.495f, 0.163f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.018f), center = f.offset(0.500f, 0.168f), style = thin)

            drawCircle(color = Color(0xFF38BDF8), radius = f.dim(0.013f), center = f.offset(0.418f, 0.178f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.013f), center = f.offset(0.418f, 0.178f), style = thin)

            drawCircle(color = Color(0xFF38BDF8), radius = f.dim(0.013f), center = f.offset(0.582f, 0.178f))
            drawCircle(color = InkOutlineColor, radius = f.dim(0.013f), center = f.offset(0.582f, 0.178f), style = thin)

            drawFourPointStar(center = f.offset(0.500f, 0.088f), radius = f.dim(0.018f), color = Color(0xFFFFFCE0), scratchPath = starScratch)
        }
    }
}

private fun DrawScope.drawHeadAccessoryShadow(f: UniformFrame, y: Float) {
    drawOval(
        color = DeepOcclusionColor,
        topLeft = f.offset(0.356f, y),
        size = f.size(0.288f, 0.036f)
    )
}

private fun DrawScope.drawSneakerPair(
    geometry: AvatarGeometryCache,
    upperColor: Color,
    soleColor: Color,
    accentColor: Color
) {
    val f = geometry.frame
    val outline = geometry.outlineStroke
    val thin = geometry.thinOutlineStroke
    for (side in 0..1) {
        val sx = if (side == 0) 0.376f else 0.514f
        val shoePath = if (side == 0) geometry.leftSneakerPath else geometry.rightSneakerPath
        drawPath(shoePath, upperColor)
        drawRoundRect(
            color = soleColor,
            topLeft = f.offset(sx + 0.002f, 0.832f),
            size = f.size(0.106f, 0.018f),
            cornerRadius = CornerRadius(f.dim(0.008f), f.dim(0.008f))
        )
        drawLine(
            color = accentColor,
            start = f.offset(sx + 0.034f, 0.806f),
            end = f.offset(sx + 0.076f, 0.806f),
            strokeWidth = f.dim(0.009f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentColor,
            start = f.offset(sx + 0.038f, 0.820f),
            end = f.offset(sx + 0.072f, 0.820f),
            strokeWidth = f.dim(0.008f),
            cap = StrokeCap.Round
        )
        drawPath(shoePath, InkOutlineColor, style = outline)
        drawLine(
            color = InkOutlineColor,
            start = f.offset(sx + 0.006f, 0.832f),
            end = f.offset(sx + 0.104f, 0.832f),
            strokeWidth = thin.width
        )
    }
}
