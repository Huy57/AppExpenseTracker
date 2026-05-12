package com.hello.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.hello.expensetracker.ui.theme.LocalGlassColors

/**
 * Color set for glass effects.
 */
data class GlassColorSet(
    val glassStart: Color,
    val glassEnd: Color,
    val borderHighlight: Color,
    val borderShadow: Color,
    val shadow: Color
)

/**
 * Main glass effect modifier - for large cards (Summary, Chart, QuickAdd).
 * Multi-layer approach:
 * 1. Soft shadow behind
 * 2. Semi-transparent gradient fill
 * 3. Specular highlight border (bright top-left → dim bottom-right)
 * 4. Inner top highlight line (simulates light reflection)
 */
fun Modifier.glassEffect(
    shape: Shape = RoundedCornerShape(24.dp),
    colors: GlassColorSet
): Modifier = this
    .drawBehind {
        // Layer 1: soft shadow for depth
        drawRoundRect(
            color = colors.shadow,
            topLeft = Offset(0f, 6f),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(24.dp.toPx())
        )
    }
    .clip(shape)
    .background(
        brush = Brush.linearGradient(
            colors = listOf(colors.glassStart, colors.glassEnd),
            start = Offset(0f, 0f),
            end = Offset(size300, size300)
        ),
        shape = shape
    )
    .border(
        width = 1.5.dp,
        brush = Brush.linearGradient(
            colors = listOf(colors.borderHighlight, colors.borderShadow),
            start = Offset(0f, 0f),
            end = Offset(size300, size300)
        ),
        shape = shape
    )
    .drawBehind {
        // Layer 4: inner top specular highlight line
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.25f),
                    Color.Transparent
                ),
                startX = size.width * 0.15f,
                endX = size.width * 0.85f
            ),
            topLeft = Offset(size.width * 0.1f, 2f),
            size = Size(size.width * 0.8f, 3f),
            cornerRadius = CornerRadius(2f)
        )
    }

// Constant to avoid Offset(Infinity) issues with pre-calculated gradient endpoints
private const val size300 = 800f

/**
 * Lighter glass card - for smaller items (transactions, list items).
 */
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(16.dp),
    colors: GlassColorSet
): Modifier = this
    .drawBehind {
        drawRoundRect(
            color = colors.shadow,
            topLeft = Offset(0f, 4f),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(16.dp.toPx())
        )
    }
    .clip(shape)
    .background(
        brush = Brush.linearGradient(
            colors = listOf(colors.glassStart, colors.glassEnd),
            start = Offset(0f, 0f),
            end = Offset(size300, size300)
        ),
        shape = shape
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(colors.borderHighlight, colors.borderShadow),
            start = Offset(0f, 0f),
            end = Offset(size300, size300)
        ),
        shape = shape
    )

/**
 * Glass pill for chips, badges, small buttons.
 */
fun Modifier.glassPill(
    colors: GlassColorSet
): Modifier = glassCard(
    shape = RoundedCornerShape(50),
    colors = colors
)

@Composable
fun glassColors(): GlassColorSet = LocalGlassColors.current

@Composable
fun Modifier.themedGlassEffect(
    shape: Shape = RoundedCornerShape(24.dp)
): Modifier = glassEffect(shape = shape, colors = glassColors())

@Composable
fun Modifier.themedGlassCard(
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier = glassCard(shape = shape, colors = glassColors())

@Composable
fun Modifier.themedGlassPill(): Modifier = glassPill(colors = glassColors())
