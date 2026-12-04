package com.piecer.app.ui.screens.wrapped

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.piecer.app.ui.theme.Ink
import com.piecer.app.ui.theme.White
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PieShapeSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusFraction: Float,
    val alpha: Float,
    val initialAngle: Float,
    val speedMultiplier: Float
)

private val PIE_SHAPES = listOf(
    PieShapeSpec(0.16f, 0.20f, 0.20f, 0.08f, 15f, 1f),
    PieShapeSpec(0.84f, 0.26f, 0.16f, 0.10f, 110f, -1.2f),
    PieShapeSpec(0.76f, 0.78f, 0.24f, 0.06f, 210f, 0.8f),
    PieShapeSpec(0.20f, 0.74f, 0.15f, 0.11f, 300f, -0.9f),
    PieShapeSpec(0.52f, 0.48f, 0.28f, 0.05f, 45f, 0.6f)
)

/**
 * Latar bergerak "Aurora Pie" di atas dasar Ink:
 * - 2-3 cahaya radial lembut berwarna aksen kartu yang berpindah pelan (1 saat mode ringan)
 * - 5 bentuk potongan pie bergaris tipis (sektor 270° + irisan kuartal) berputar lambat (2 saat mode ringan)
 * - Vinyet halus di tepi
 * - Satu InfiniteTransition untuk semua, dibaca di tahap gambar, tanpa blur/shadow/RenderEffect/offscreen layer,
 *   dan nol alokasi per frame.
 */
@Composable
fun StoryBackground(
    accentColor: Color,
    reduceMotion: Boolean,
    lightMode: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 600),
        label = "storyAccentColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "auroraPieTransition")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPiePhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val minDim = size.minDimension

                val glowRadius1 = minDim * 0.75f
                val glowRadius2 = minDim * 0.65f
                val glowRadius3 = minDim * 0.55f

                val glowBrush1 = Brush.radialGradient(
                    colors = listOf(animatedAccent.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset.Zero,
                    radius = glowRadius1.coerceAtLeast(1f)
                )
                val glowBrush2 = Brush.radialGradient(
                    colors = listOf(animatedAccent.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset.Zero,
                    radius = glowRadius2.coerceAtLeast(1f)
                )
                val glowBrush3 = Brush.radialGradient(
                    colors = listOf(White.copy(alpha = 0.07f), Color.Transparent),
                    center = Offset.Zero,
                    radius = glowRadius3.coerceAtLeast(1f)
                )

                val vignetteBrush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Ink.copy(alpha = 0.65f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = (size.maxDimension * 0.78f).coerceAtLeast(1f)
                )

                val stroke = Stroke(width = 1.25.dp.toPx())
                val shapeCount = if (lightMode) 2 else PIE_SHAPES.size

                onDrawBehind {
                    drawRect(color = Ink)

                    val p = if (reduceMotion) 0.15f else phase
                    val angleRad = p * 2f * PI.toFloat()

                    // Cahaya radial 1 (selalu tampil)
                    val cx1 = w * (0.30f + 0.18f * cos(angleRad))
                    val cy1 = h * (0.26f + 0.12f * sin(angleRad))
                    translate(left = cx1, top = cy1) {
                        drawCircle(brush = glowBrush1, radius = glowRadius1, center = Offset.Zero)
                    }

                    if (!lightMode) {
                        val cx2 = w * (0.72f + 0.16f * sin(angleRad * 0.9f))
                        val cy2 = h * (0.72f + 0.14f * cos(angleRad * 0.9f))
                        translate(left = cx2, top = cy2) {
                            drawCircle(brush = glowBrush2, radius = glowRadius2, center = Offset.Zero)
                        }

                        val cx3 = w * (0.50f + 0.14f * cos(angleRad + 2.1f))
                        val cy3 = h * (0.48f + 0.16f * sin(angleRad + 2.1f))
                        translate(left = cx3, top = cy3) {
                            drawCircle(brush = glowBrush3, radius = glowRadius3, center = Offset.Zero)
                        }
                    }

                    // Bentuk potongan pie bergaris tipis (sektor 270° + irisan kuartal)
                    for (i in 0 until shapeCount) {
                        val spec = PIE_SHAPES[i]
                        val centerX = w * spec.xFraction
                        val centerY = h * spec.yFraction
                        val r = minDim * spec.radiusFraction
                        val rotationDeg = spec.initialAngle + (if (reduceMotion) 0f else p * 360f * spec.speedMultiplier)
                        val shapeColor = if (i % 2 == 0) {
                            animatedAccent.copy(alpha = spec.alpha)
                        } else {
                            White.copy(alpha = spec.alpha)
                        }

                        rotate(degrees = rotationDeg, pivot = Offset(centerX, centerY)) {
                            // Sektor utama 270 derajat
                            val mainSize = Size(r * 2f, r * 2f)
                            drawArc(
                                color = shapeColor,
                                startAngle = 0f,
                                sweepAngle = 270f,
                                useCenter = true,
                                topLeft = Offset(centerX - r, centerY - r),
                                size = mainSize,
                                style = stroke
                            )
                            // Irisan kuartal terpisah (gaya ikon PIECER)
                            val sliceR = r * 0.94f
                            val offset = r * 0.20f
                            drawArc(
                                color = shapeColor,
                                startAngle = -90f,
                                sweepAngle = 90f,
                                useCenter = true,
                                topLeft = Offset(centerX + offset - sliceR, centerY - offset - sliceR),
                                size = Size(sliceR * 2f, sliceR * 2f),
                                style = stroke
                            )
                        }
                    }

                    // Vinyet halus di tepi
                    drawRect(brush = vignetteBrush)
                }
            }
    )
}

/**
 * Fungsi gambar latar Aurora Pie statis untuk digunakan bersama oleh StoryShareRenderer (CanvasDrawScope).
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAuroraPieStatic(
    accentColor: Color,
    strokeWidthPx: Float
) {
    val w = size.width
    val h = size.height
    val minDim = size.minDimension

    drawRect(color = Ink)

    val glowRadius1 = minDim * 0.75f
    val glowBrush1 = Brush.radialGradient(
        colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
        center = Offset.Zero,
        radius = glowRadius1.coerceAtLeast(1f)
    )
    translate(left = w * 0.36f, top = h * 0.28f) {
        drawCircle(brush = glowBrush1, radius = glowRadius1, center = Offset.Zero)
    }

    val glowRadius2 = minDim * 0.65f
    val glowBrush2 = Brush.radialGradient(
        colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
        center = Offset.Zero,
        radius = glowRadius2.coerceAtLeast(1f)
    )
    translate(left = w * 0.74f, top = h * 0.74f) {
        drawCircle(brush = glowBrush2, radius = glowRadius2, center = Offset.Zero)
    }

    val stroke = Stroke(width = strokeWidthPx)
    PIE_SHAPES.forEachIndexed { i, spec ->
        val centerX = w * spec.xFraction
        val centerY = h * spec.yFraction
        val r = minDim * spec.radiusFraction
        val shapeColor = if (i % 2 == 0) accentColor.copy(alpha = spec.alpha) else White.copy(alpha = spec.alpha)
        rotate(degrees = spec.initialAngle, pivot = Offset(centerX, centerY)) {
            drawArc(
                color = shapeColor,
                startAngle = 0f,
                sweepAngle = 270f,
                useCenter = true,
                topLeft = Offset(centerX - r, centerY - r),
                size = Size(r * 2f, r * 2f),
                style = stroke
            )
            val sliceR = r * 0.94f
            val offset = r * 0.20f
            drawArc(
                color = shapeColor,
                startAngle = -90f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(centerX + offset - sliceR, centerY - offset - sliceR),
                size = Size(sliceR * 2f, sliceR * 2f),
                style = stroke
            )
        }
    }

    val vignetteBrush = Brush.radialGradient(
        colors = listOf(Color.Transparent, Ink.copy(alpha = 0.65f)),
        center = Offset(w * 0.5f, h * 0.5f),
        radius = (size.maxDimension * 0.78f).coerceAtLeast(1f)
    )
    drawRect(brush = vignetteBrush)
}
