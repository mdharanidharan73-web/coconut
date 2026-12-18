package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.CoconutGreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.HuskBrown
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.util.FormatUtils
import kotlinx.coroutines.delay

/**
 * Minimal geometric coconut vector emblem — recognizable at small sizes (header, invoice, splash).
 */
@Composable
fun CoconutBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    darkSurface: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle leaf / straw accent behind top-right
        val strawColor = if (darkSurface) Color(0xFFD8EFE2) else HuskBrown
        drawLine(
            color = strawColor,
            start = Offset(w * 0.56f, h * 0.34f),
            end = Offset(w * 0.74f, h * 0.11f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )

        // Outer tender coconut body
        val bodyColor = if (darkSurface) CoconutGreen else ForestGreen
        drawOval(
            color = bodyColor,
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.66f)
        )

        // Trimmed cream top crown
        drawOval(
            color = CoconutCream,
            topLeft = Offset(w * 0.24f, h * 0.22f),
            size = Size(w * 0.52f, h * 0.20f)
        )

        // Inner coconut water ring
        drawOval(
            color = if (darkSurface) ForestGreen else AccentTeal,
            topLeft = Offset(w * 0.33f, h * 0.27f),
            size = Size(w * 0.34f, h * 0.10f)
        )

        // Minimal highlight arc on shell
        drawArc(
            color = Color.White.copy(alpha = 0.28f),
            startAngle = 125f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.36f),
            size = Size(w * 0.58f, h * 0.48f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Lightweight 2D splash screen with subtle logo fade-in and gentle coconut glide.
 */
@Composable
fun BrandedSplashOverlay(
    businessName: String,
    businessTagline: String,
    onFinished: () -> Unit
) {
    var started by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )
    val slideOffset by animateFloatAsState(
        targetValue = if (started) 0f else 18f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "splash_slide"
    )

    LaunchedEffect(Unit) {
        started = true
        delay(1150)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(32.dp)
                .alpha(alpha)
                .offset(y = slideOffset.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CoconutCream,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier.padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CoconutBrandLogo(size = 76.dp)
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = businessName.ifBlank { "MADESH TENDER COCONUT" },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = ForestGreen
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = businessTagline.ifBlank { "COCONUT CATERING SERVICES" },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                ),
                color = HuskBrown
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Tap anywhere to continue",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        }
    }
}

@Composable
fun AnimatedCurrencyText(
    targetValue: Double,
    currencySymbol: String = "₹",
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedInt by animateIntAsState(
        targetValue = targetValue.toInt(),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "currency_counter"
    )
    Text(
        text = FormatUtils.formatCurrencyCompact(animatedInt.toDouble(), currencySymbol),
        style = style,
        color = color,
        modifier = modifier
    )
}

@Composable
fun AnimatedCountText(
    targetValue: Int,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedInt by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "int_counter"
    )
    Text(
        text = FormatUtils.formatNumber(animatedInt),
        style = style,
        color = color,
        modifier = modifier
    )
}

/**
 * Lightweight 2D animated checkmark overlay on order/payment completion.
 */
@Composable
fun PaymentSuccessOverlay(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        val progress = remember { Animatable(0f) }
        LaunchedEffect(visible) {
            if (visible) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PrimaryText.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        drawCircle(color = ForestGreen.copy(alpha = 0.12f))
                        val p = progress.value
                        val start = Offset(size.width * 0.28f, size.height * 0.52f)
                        val mid = Offset(size.width * 0.44f, size.height * 0.68f)
                        val end = Offset(size.width * 0.73f, size.height * 0.35f)
                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            if (p <= 0.45f) {
                                val t = p / 0.45f
                                lineTo(
                                    start.x + (mid.x - start.x) * t,
                                    start.y + (mid.y - start.y) * t
                                )
                            } else {
                                lineTo(mid.x, mid.y)
                                val t = (p - 0.45f) / 0.55f
                                lineTo(
                                    mid.x + (end.x - mid.x) * t,
                                    mid.y + (end.y - mid.y) * t
                                )
                            }
                        }
                        drawPath(
                            path = path,
                            color = ForestGreen,
                            style = Stroke(
                                width = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText
                    )
                }
            }
        }
    }
}
