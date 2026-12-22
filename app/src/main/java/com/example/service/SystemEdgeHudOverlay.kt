package com.example.service

import android.accessibilityservice.AccessibilityService
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.TextPaint
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.example.core.HudAnimationStyle
import com.example.core.HudGlyphStyle
import com.example.core.HudPalette
import com.example.core.HudPlacement
import com.example.core.HudSettings
import com.example.core.HudTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Real system-wide TYPE_ACCESSIBILITY_OVERLAY Edge HUD.
 * Optimized for low battery/GPU impact:
 * - Zero BlurMaskFilter allocations (uses RadialGradient shader cached per size/color)
 * - View is removed from WindowManager immediately after exit animation (zero idle work)
 */
internal class SystemEdgeHudOverlay(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var hudView: CapsuleOverlayView? = null
    private var isAttached = false

    private val dismissRunnable = Runnable {
        hudView?.animateOut {
            detach()
        }
    }

    fun show(
        label: String,
        theme: HudTheme,
        settings: HudSettings,
        isError: Boolean = false,
        actionId: String = ""
    ) {
        handler.post {
            handler.removeCallbacks(dismissRunnable)
            val view = hudView ?: CapsuleOverlayView(service).also { hudView = it }
            view.configure(label, theme, settings, isError, actionId)

            if (!isAttached && windowManager != null) {
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                }
                runCatching {
                    windowManager.addView(view, params)
                    isAttached = true
                }
            }
            view.animateIn(settings)
            val holdMs = settings.durationMs.toLong().coerceIn(300L, 4500L)
            handler.postDelayed(dismissRunnable, holdMs)
        }
    }

    fun hide() {
        handler.post {
            handler.removeCallbacks(dismissRunnable)
            detach()
        }
    }

    private fun detach() {
        val view = hudView ?: return
        if (isAttached && windowManager != null) {
            runCatching { windowManager.removeView(view) }
            isAttached = false
        }
    }

    private class CapsuleOverlayView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 13f * density
        }
        private val capsuleRect = RectF()
        private val bridgeRect = RectF()

        private var labelText = ""
        private var currentActionId = ""
        private var settings = HudSettings()
        private var theme = com.example.core.FreedomThemePresets.default
        private var isError = false
        private var progress = 0f
        private var animator: ValueAnimator? = null

        private var cachedGlowShader: Shader? = null
        private var cachedGlowKey = 0

        fun configure(label: String, nextTheme: HudTheme, nextSettings: HudSettings, error: Boolean, actionId: String) {
            labelText = label
            currentActionId = actionId
            theme = nextTheme
            settings = nextSettings
            isError = error
            cachedGlowKey = 0
            invalidate()
        }

        fun animateIn(next: HudSettings) {
            animator?.cancel()
            val tension = next.springTension.coerceIn(0.4f, 2.5f)
            val interpolator = when (next.animationStyle) {
                HudAnimationStyle.ELASTIC_POP -> OvershootInterpolator(1.3f * tension)
                HudAnimationStyle.SPRING_SLIDE -> OvershootInterpolator(0.95f * tension)
                HudAnimationStyle.PULSE_EXPAND -> OvershootInterpolator(1.1f * tension)
                HudAnimationStyle.MINIMAL_FADE -> DecelerateInterpolator()
            }
            animator = ValueAnimator.ofFloat(progress.coerceIn(0f, 1f), 1f).apply {
                duration = if (next.animationStyle == HudAnimationStyle.MINIMAL_FADE) 180L else 280L
                this.interpolator = interpolator
                addUpdateListener {
                    progress = (it.animatedValue as Float)
                    invalidate()
                }
                start()
            }
        }

        fun animateOut(onDone: () -> Unit) {
            animator?.cancel()
            animator = ValueAnimator.ofFloat(progress.coerceIn(0f, 1f), 0f).apply {
                duration = 200L
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    progress = (it.animatedValue as Float)
                    invalidate()
                }
                addListener(object : AnimatorListenerAdapter() {
                    private var cancelled = false
                    override fun onAnimationCancel(animation: Animator) { cancelled = true }
                    override fun onAnimationEnd(animation: Animator) {
                        if (!cancelled) onDone()
                    }
                })
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val p = progress.coerceIn(0f, 1.25f)
            val alphaFactor = p.coerceIn(0f, 1f)
            if (alphaFactor <= 0.01f) return

            val isLeft = settings.placement == HudPlacement.LEFT
            val capW = (if (settings.showActionLabel) max(settings.widthDp, 148) else settings.widthDp) * density
            val capH = settings.heightDp * density
            val edgeInset = settings.edgeOffsetDp * density
            val corner = HudPalette.effectiveRadius(settings) * density
            val glowR = HudPalette.effectiveGlowRadius(settings) * density
            val centerY = height * (settings.verticalPositionPct / 100f)

            val slideDir = if (isLeft) -1f else 1f
            val slideOffset = when (settings.animationStyle) {
                HudAnimationStyle.SPRING_SLIDE -> slideDir * (1f - p) * (capW + 40f * density)
                HudAnimationStyle.PULSE_EXPAND -> slideDir * (1f - p) * 14f * density
                else -> 0f
            }

            val capLeft = (if (isLeft) edgeInset else (width - edgeInset - capW)) + slideOffset
            val capTop = centerY - capH / 2f
            capsuleRect.set(capLeft, capTop, capLeft + capW, capTop + capH)

            val fillRgb = theme.fillArgb.toInt() and 0x00FFFFFF
            val fillAlpha = (HudPalette.clampOpacityAlpha(settings.opacityPct) * alphaFactor).roundToInt()
            val accentColor = if (isError) 0xFFFF3B44.toInt() else theme.accentArgb.toInt()
            val glowColor = if (isError) 0xFFFF3B44.toInt() else theme.glowArgb.toInt()
            val textColor = theme.textArgb.toInt()

            // Cached radial glow shader (rebuilt only when geometry/color changes)
            if (glowR > 1f) {
                val cx = if (isLeft) capsuleRect.left + capW * 0.45f else capsuleRect.right - capW * 0.45f
                val totalR = max(capW, capH) * 0.6f + glowR
                val key = (cx.roundToInt() * 31 + centerY.roundToInt()) * 31 + glowColor
                if (cachedGlowShader == null || cachedGlowKey != key) {
                    val innerA = ((120 * (settings.glowIntensityPct / 100f)).roundToInt().coerceIn(0, 255) shl 24) or (glowColor and 0x00FFFFFF)
                    val midA = ((36 * (settings.glowIntensityPct / 100f)).roundToInt().coerceIn(0, 255) shl 24) or (glowColor and 0x00FFFFFF)
                    cachedGlowShader = RadialGradient(
                        cx, centerY, totalR.coerceAtLeast(1f),
                        intArrayOf(innerA, midA, Color.TRANSPARENT),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    cachedGlowKey = key
                }
                glowPaint.shader = cachedGlowShader
                glowPaint.alpha = (255 * alphaFactor).roundToInt()
                canvas.drawCircle(cx, centerY, totalR, glowPaint)
            }

            // Gooey edge bridge
            if (settings.gooeySoftness > 0.05f) {
                val bridgeH = capH * (0.45f + settings.gooeySoftness * 0.35f)
                val bridgeW = edgeInset + 8f * density
                val bx = if (isLeft) 0f else width - bridgeW
                bridgeRect.set(bx, centerY - bridgeH / 2f, bx + bridgeW, centerY + bridgeH / 2f)
                dotPaint.color = accentColor
                dotPaint.alpha = (72 * settings.gooeySoftness * alphaFactor).roundToInt()
                canvas.drawRoundRect(bridgeRect, bridgeH / 2f, bridgeH / 2f, dotPaint)
            }

            val scale = when (settings.animationStyle) {
                HudAnimationStyle.ELASTIC_POP -> 0.68f + 0.32f * p
                HudAnimationStyle.PULSE_EXPAND -> 0.86f + 0.14f * p
                else -> 0.94f + 0.06f * p
            }

            canvas.save()
            canvas.scale(scale, scale, capsuleRect.centerX(), capsuleRect.centerY())

            // Capsule body + rim stroke
            fillPaint.color = (fillAlpha shl 24) or fillRgb
            canvas.drawRoundRect(capsuleRect, corner, corner, fillPaint)

            borderPaint.strokeWidth = 1.2f * density
            borderPaint.color = accentColor
            borderPaint.alpha = (190 * alphaFactor).roundToInt()
            canvas.drawRoundRect(capsuleRect, corner, corner, borderPaint)

            // Dotted E / minimal dot icon
            val minSideDp = minOf(settings.widthDp, settings.heightDp)
            val isVerticalOval = !settings.showActionLabel && settings.heightDp > settings.widthDp * 1.35f
            val showTrail = settings.particleTrail && settings.showActionIcon && !settings.showActionLabel && settings.widthDp >= 46 && !isVerticalOval
            val iconSize = HudPalette.effectiveIconSize(settings).coerceIn(8, (minSideDp - 8).coerceAtLeast(8)) * density
            val glyphCx = if (settings.showActionLabel && settings.showActionIcon) {
                capsuleRect.left + 20f * density
            } else {
                capsuleRect.centerX() - if (showTrail) 5f * density else 0f
            }

            if (settings.showActionIcon) {
                when (settings.glyphStyle) {
                    HudGlyphStyle.MINIMAL_DOT -> {
                        dotPaint.color = accentColor
                        dotPaint.alpha = (255 * alphaFactor).roundToInt()
                        canvas.drawCircle(glyphCx, capsuleRect.centerY(), (iconSize * 0.28f).coerceAtLeast(3f * density), dotPaint)
                    }
                    HudGlyphStyle.MATERIAL -> {
                        ActionOverlayIconRenderer.drawActionIcon(
                            context = context,
                            canvas = canvas,
                            rawActionId = currentActionId,
                            cx = glyphCx,
                            cy = capsuleRect.centerY(),
                            sizePx = iconSize * 0.9f,
                            tintColor = textColor,
                            alphaFactor = alphaFactor
                        )
                    }
                    HudGlyphStyle.DOTTED_E -> {
                        drawDottedE(canvas, glyphCx, capsuleRect.centerY(), iconSize * 0.8f, textColor, accentColor, alphaFactor)
                    }
                }
            }

            if (showTrail) {
                val baseX = glyphCx + iconSize * 0.52f
                val alphas = floatArrayOf(0.85f, 0.5f, 0.25f)
                val offsets = floatArrayOf(-3.5f, 0f, 3.5f)
                for (i in 0..2) {
                    dotPaint.color = accentColor
                    dotPaint.alpha = (255 * alphas[i] * alphaFactor).roundToInt()
                    canvas.drawCircle(
                        baseX + i * 3.2f * density,
                        capsuleRect.centerY() + offsets[i] * density,
                        (2f - i * 0.45f) * density,
                        dotPaint
                    )
                }
            }

            if (settings.showActionLabel) {
                textPaint.color = textColor
                textPaint.alpha = (255 * alphaFactor).roundToInt()
                val textStart = capsuleRect.left + if (settings.showActionIcon) 38f * density else 12f * density
                val maxWidth = max(20f, capsuleRect.right - textStart - 10f * density)
                val ellipsized = TextUtils.ellipsize(labelText, textPaint, maxWidth, TextUtils.TruncateAt.END)
                val baseline = capsuleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(ellipsized, 0, ellipsized.length, textStart, baseline, textPaint)
            }

            canvas.restore()
        }

        private fun drawDottedE(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            size: Float,
            dotColor: Int,
            accentColor: Int,
            alphaFactor: Float
        ) {
            val cols = 5
            val rows = 7
            val cellW = size / cols
            val cellH = size / rows
            val radius = minOf(cellW, cellH) * 0.34f
            val startX = cx - size / 2f
            val startY = cy - size / 2f
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val draw = (r == 0 || r == 6 || c == 0 || (r == 3 && c < 4))
                    if (!draw) continue
                    val isAccent = r == 3 && c == 0
                    dotPaint.color = if (isAccent) accentColor else dotColor
                    dotPaint.alpha = (255 * alphaFactor).roundToInt()
                    canvas.drawCircle(
                        startX + c * cellW + cellW / 2f,
                        startY + r * cellH + cellH / 2f,
                        radius,
                        dotPaint
                    )
                }
            }
        }
    }
}
