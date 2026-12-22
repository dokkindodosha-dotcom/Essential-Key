package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.ActionBindingCodec
import com.example.core.ActionCatalog
import com.example.core.AppLanguage
import com.example.core.HudAnimationStyle
import com.example.core.HudGlyphStyle
import com.example.core.HudPalette
import com.example.core.HudPlacement
import com.example.core.HudSettings
import com.example.core.HudTheme
import com.example.ui.HudOverlayEvent
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TitaniumMuted
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * High-performance Edge HUD Capsule renderer.
 * Optimization: uses GPU-accelerated radial gradients rather than per-frame BlurMaskFilter
 * allocations, and runs animations strictly on demand (zero continuous work when idle).
 */
@Composable
fun FreedomHudCapsuleCanvas(
    theme: HudTheme,
    settings: HudSettings,
    actionId: String,
    label: String,
    isError: Boolean = false,
    progress: Float = 1f,
    modifier: Modifier = Modifier
) {
    val fillBase = remember(theme.fillArgb, settings.opacityPct) {
        val rgb = theme.fillArgb.toInt() and 0x00FFFFFF
        val alpha = HudPalette.clampOpacityAlpha(settings.opacityPct)
        Color((alpha shl 24) or rgb)
    }
    val glowBase = remember(theme.glowArgb, isError) {
        if (isError) Color(0xFFFF3B44) else Color(theme.glowArgb.toInt())
    }
    val accentColor = remember(theme.accentArgb, isError) {
        if (isError) Color(0xFFFF5C63) else Color(theme.accentArgb.toInt())
    }
    val textColor = remember(theme.textArgb) { Color(theme.textArgb.toInt()) }

    val capsuleWidth = if (settings.showActionLabel) {
        maxOf(settings.widthDp, 148)
    } else {
        settings.widthDp
    }
    val capsuleHeight = settings.heightDp
    val cornerRadius = HudPalette.effectiveRadius(settings).dp
    val glowDp = HudPalette.effectiveGlowRadius(settings).dp
    val minSide = minOf(capsuleWidth, capsuleHeight)
    val isVerticalOval = !settings.showActionLabel && capsuleHeight > capsuleWidth * 1.35f
    val showHorizontalTrail = settings.particleTrail && settings.showActionIcon && !settings.showActionLabel && capsuleWidth >= 46 && !isVerticalOval
    val iconSize = HudPalette.effectiveIconSize(settings).coerceIn(8, (minSide - 8).coerceAtLeast(8)).dp
    val isLeft = settings.placement == HudPlacement.LEFT

    val translateFactor = when (settings.animationStyle) {
        HudAnimationStyle.SPRING_SLIDE -> if (isLeft) -1f else 1f
        HudAnimationStyle.ELASTIC_POP -> 0f
        HudAnimationStyle.MINIMAL_FADE -> 0f
        HudAnimationStyle.PULSE_EXPAND -> if (isLeft) -0.35f else 0.35f
    }
    val scaleVal = when (settings.animationStyle) {
        HudAnimationStyle.ELASTIC_POP -> 0.65f + 0.35f * progress
        HudAnimationStyle.PULSE_EXPAND -> 0.85f + 0.15f * progress
        HudAnimationStyle.MINIMAL_FADE -> 0.96f + 0.04f * progress
        HudAnimationStyle.SPRING_SLIDE -> 0.92f + 0.08f * progress
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                scaleX = scaleVal
                scaleY = scaleVal
                translationX = translateFactor * (1f - progress) * (capsuleWidth.dp.toPx() + 48f)
            },
        contentAlignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        // GPU-friendly radial glow + subtle gooey edge bridge (zero BlurMaskFilter churn)
        if (glowDp.value > 1f || settings.gooeySoftness > 0.05f) {
            val glowPad = glowDp * 0.85f
            Canvas(
                modifier = Modifier
                    .width(capsuleWidth.dp + glowPad * 2)
                    .height(capsuleHeight.dp + glowPad * 2)
            ) {
                val center = Offset(
                    x = if (isLeft) glowPad.toPx() + capsuleWidth.dp.toPx() * 0.42f
                    else size.width - glowPad.toPx() - capsuleWidth.dp.toPx() * 0.42f,
                    y = size.height / 2f
                )
                val radius = (maxOf(capsuleWidth, capsuleHeight).dp.toPx() * 0.65f + glowDp.toPx())
                    .coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowBase.copy(alpha = 0.48f * (settings.glowIntensityPct / 100f)),
                            glowBase.copy(alpha = 0.14f * (settings.glowIntensityPct / 100f)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                if (settings.gooeySoftness > 0.05f) {
                    val bridgeW = (settings.edgeOffsetDp.dp.toPx() + 6f).coerceAtLeast(4f)
                    val bridgeH = capsuleHeight.dp.toPx() * (0.45f + settings.gooeySoftness * 0.35f)
                    val bridgeX = if (isLeft) 0f else size.width - bridgeW
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.28f * settings.gooeySoftness),
                        topLeft = Offset(bridgeX, (size.height - bridgeH) / 2f),
                        size = Size(bridgeW, bridgeH),
                        cornerRadius = CornerRadius(bridgeH / 2f, bridgeH / 2f)
                    )
                }
            }
        }

        // Glass capsule body
        val capsulePadding = if (glowDp.value > 1f) glowDp * 0.85f else 0.dp
        Box(
            modifier = Modifier
                .padding(horizontal = capsulePadding)
                .width(capsuleWidth.dp)
                .height(capsuleHeight.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(fillBase)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.8f),
                            Color.White.copy(alpha = 0.18f)
                        )
                    ),
                    shape = RoundedCornerShape(cornerRadius)
                )
                .padding(horizontal = if (settings.showActionLabel) 10.dp else if (capsuleWidth <= 28) 2.dp else 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (settings.showActionIcon) {
                    val context = LocalContext.current
                    val launchPkg = remember(actionId) { ActionBindingCodec.extractLaunchPackage(actionId) }
                    val appIconBmp = remember(launchPkg) {
                        launchPkg?.let { rememberAppIconBitmap(context.packageManager, it, 64) }
                    }
                    when (settings.glyphStyle) {
                        HudGlyphStyle.DOTTED_E -> DottedEMark(
                            modifier = Modifier.size(iconSize * 0.86f),
                            dotColor = textColor,
                            accentDotColor = accentColor
                        )
                        HudGlyphStyle.MATERIAL -> if (appIconBmp != null) {
                            Image(
                                bitmap = appIconBmp,
                                contentDescription = label,
                                modifier = Modifier
                                    .size(iconSize * 0.96f)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        } else {
                            Icon(
                                imageVector = actionIconFor(ActionBindingCodec.baseActionId(actionId)),
                                contentDescription = label,
                                tint = textColor,
                                modifier = Modifier.size(iconSize * 0.9f)
                            )
                        }
                        HudGlyphStyle.MINIMAL_DOT -> Box(
                            modifier = Modifier
                                .size((iconSize * 0.55f).coerceAtLeast(8.dp))
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }

                if (showHorizontalTrail) {
                    Spacer(Modifier.width(4.dp))
                    Canvas(modifier = Modifier.width(10.dp).height(14.dp)) {
                        val alphas = floatArrayOf(0.85f, 0.52f, 0.28f)
                        val ys = floatArrayOf(size.height * 0.25f, size.height * 0.5f, size.height * 0.75f)
                        for (i in 0..2) {
                            drawCircle(
                                color = accentColor.copy(alpha = alphas[i]),
                                radius = (2.1f - i * 0.45f).dp.toPx().coerceAtLeast(1f),
                                center = Offset(x = (i * 3.2f + 1.5f).dp.toPx(), y = ys[i])
                            )
                        }
                    }
                }

                if (settings.showActionLabel) {
                    if (settings.showActionIcon) Spacer(Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Interactive phone-bezel HUD preview for the Studio & Home screens.
 */
@Composable
fun FreedomHudPreviewCard(
    theme: HudTheme,
    settings: HudSettings,
    actionId: String,
    lang: AppLanguage,
    replayToken: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val label = remember(actionId, lang) {
        val pkg = ActionBindingCodec.extractLaunchPackage(actionId)
        if (pkg != null) resolveAppLabel(context.packageManager, pkg)
        else ActionCatalog.find(actionId)?.title(lang) ?: actionId
    }
    val anim = remember { Animatable(1f) }

    LaunchedEffect(replayToken, settings.animationStyle, settings.springTension) {
        if (replayToken > 0) {
            anim.snapTo(0f)
            val stiffness = (settings.springTension * 240f).coerceIn(100f, 700f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = when (settings.animationStyle) {
                    HudAnimationStyle.MINIMAL_FADE -> tween(220, easing = FastOutSlowInEasing)
                    HudAnimationStyle.ELASTIC_POP -> spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = stiffness
                    )
                    HudAnimationStyle.PULSE_EXPAND -> spring(
                        dampingRatio = 0.58f,
                        stiffness = stiffness
                    )
                    HudAnimationStyle.SPRING_SLIDE -> spring(
                        dampingRatio = 0.68f,
                        stiffness = stiffness
                    )
                }
            )
            delay(settings.durationMs.toLong().coerceIn(300L, 4000L))
            anim.animateTo(1f, tween(180))
        }
    }

    val isLeft = settings.placement == HudPlacement.LEFT
    val edgeInset = settings.edgeOffsetDp.dp
    val glowPad = (HudPalette.effectiveGlowRadius(settings) * 0.85f).dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0D), OledBlack, Color(0xFF0E0E13))
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        val containerHeightPx = constraints.maxHeight.toFloat()

        // Subtle dot-matrix grid wallpaper backdrop so transparency & glow stand out
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 18.dp.toPx()
            val dotColor = Color.White.copy(alpha = 0.055f)
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                    x += step
                }
                y += step
            }
            // Hardware side rail accent marker
            val railX = if (isLeft) 3.dp.toPx() else size.width - 3.dp.toPx()
            drawLine(
                color = Color(theme.accentArgb.toInt()).copy(alpha = 0.55f),
                start = Offset(railX, size.height * 0.28f),
                end = Offset(railX, size.height * 0.72f),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Dimensions badge top-end/opposite side
        Text(
            text = "${settings.widthDp}×${settings.heightDp} dp · R${HudPalette.effectiveRadius(settings)} · ${settings.opacityPct}% · ${settings.durationMs}ms",
            style = MaterialTheme.typography.labelSmall,
            color = TitaniumMuted,
            modifier = Modifier
                .align(if (isLeft) Alignment.TopEnd else Alignment.TopStart)
                .padding(14.dp)
        )

        // Vertical anchor indicator
        val yOffsetPx = ((settings.verticalPositionPct / 100f) - 0.5f) * (containerHeightPx * 0.55f)

        Box(
            modifier = Modifier
                .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .offset { IntOffset(0, yOffsetPx.roundToInt()) }
                .padding(
                    start = if (isLeft) (edgeInset - glowPad).coerceAtLeast(0.dp) else 0.dp,
                    end = if (!isLeft) (edgeInset - glowPad).coerceAtLeast(0.dp) else 0.dp
                )
        ) {
            FreedomHudCapsuleCanvas(
                theme = theme,
                settings = settings,
                actionId = actionId,
                label = label,
                progress = anim.value
            )
        }

        Text(
            text = if (isLeft) "LEFT EDGE · ${settings.edgeOffsetDp}dp" else "RIGHT EDGE · ${settings.edgeOffsetDp}dp",
            style = MaterialTheme.typography.labelSmall,
            color = TitaniumMuted,
            modifier = Modifier
                .align(if (isLeft) Alignment.BottomEnd else Alignment.BottomStart)
                .padding(14.dp)
                .alpha(0.85f)
        )
    }
}

/**
 * Root-level Edge Overlay Simulator.
 * Only enters composition when [event] != null -> zero idle CPU/GPU cost!
 */
@Composable
fun LiveEdgeOverlayLayer(
    event: HudOverlayEvent?,
    theme: HudTheme,
    settings: HudSettings,
    modifier: Modifier = Modifier
) {
    if (event == null) return

    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        val stiffness = (settings.springTension * 240f).coerceIn(100f, 700f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = when (settings.animationStyle) {
                HudAnimationStyle.MINIMAL_FADE -> tween(180, easing = FastOutSlowInEasing)
                HudAnimationStyle.ELASTIC_POP -> spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = stiffness
                )
                HudAnimationStyle.PULSE_EXPAND -> spring(dampingRatio = 0.58f, stiffness = stiffness)
                HudAnimationStyle.SPRING_SLIDE -> spring(dampingRatio = 0.68f, stiffness = stiffness)
            }
        )
        val hold = (settings.durationMs - 340).coerceAtLeast(180).toLong()
        delay(hold)
        progress.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
    }

    val isLeft = settings.placement == HudPlacement.LEFT
    val edgeInset = settings.edgeOffsetDp.dp
    val glowPad = (HudPalette.effectiveGlowRadius(settings) * 0.85f).dp

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val yFraction = (settings.verticalPositionPct / 100f) - 0.5f
        val yOffset = (constraints.maxHeight * yFraction).roundToInt()
        Box(
            modifier = Modifier
                .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .offset { IntOffset(0, yOffset) }
                .padding(
                    start = if (isLeft) (edgeInset - glowPad).coerceAtLeast(0.dp) else 0.dp,
                    end = if (!isLeft) (edgeInset - glowPad).coerceAtLeast(0.dp) else 0.dp
                )
        ) {
            FreedomHudCapsuleCanvas(
                theme = theme,
                settings = settings,
                actionId = event.actionId,
                label = event.label,
                isError = event.isError,
                progress = progress.value
            )
        }
    }
}
