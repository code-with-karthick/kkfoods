package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KkOrangeBright
import com.example.ui.theme.KkOrangePrimary
import com.example.ui.theme.KkPureWhite
import com.example.ui.theme.SplashGopuramDark
import com.example.ui.theme.SplashGopuramMid
import com.example.ui.theme.SplashRoad
import com.example.ui.theme.SplashSkyGlow
import com.example.ui.theme.SplashSkyMid
import com.example.ui.theme.SplashSkyTop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SPLASH_DURATION_MS = 2800

@Composable
fun MaduraiSplashScreen(
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.32f) }
    val textAlpha = remember { Animatable(0f) }
    val scooterEntry = remember { Animatable(-0.25f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loop")
    val scrollPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scroll_phase",
    )
    val wheelAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wheel_spin",
    )
    val bouncePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 640, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bounce_phase",
    )
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_phase",
    )
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_phase",
    )

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = 240f),
            )
        }
        launch {
            delay(160)
            textAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            scooterEntry.animateTo(
                targetValue = 0.48f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 110f),
            )
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = SPLASH_DURATION_MS, easing = FastOutSlowInEasing),
        )
        delay(100)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF9A3412), SplashSkyTop, SplashSkyMid, SplashSkyGlow)
                )
            )
            .clickable(onClick = onFinished)
            .testTag("splash_screen")
    ) {
        // Atmospheric radial glow, floating bokeh particles, Madurai gopuram skyline & scooter
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val roadY = h * 0.73f

            // Fiery Swiggy/Zomato-style spotlight radial aura behind logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFEDD5).copy(alpha = 0.36f),
                        Color(0xFFFB923C).copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.25f),
                    radius = w * 0.62f,
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.5f, h * 0.25f),
            )

            // Floating warm bokeh / aroma particles rising smoothly
            val particles = listOf(
                Triple(0.12f, 0.14f, 10f),
                Triple(0.88f, 0.19f, 14f),
                Triple(0.24f, 0.34f, 8f),
                Triple(0.76f, 0.32f, 12f),
                Triple(0.38f, 0.11f, 7f),
                Triple(0.64f, 0.12f, 9f),
                Triple(0.08f, 0.44f, 11f),
                Triple(0.92f, 0.46f, 8f),
            )
            particles.forEachIndexed { idx, (px, py, radius) ->
                val driftY = sin(bouncePhase * 0.6f + idx * 1.1f) * 18f
                val alpha = 0.12f + 0.12f * ((sin(bouncePhase + idx) + 1f) / 2f)
                drawCircle(
                    color = Color(0xFFFFF7ED).copy(alpha = alpha),
                    radius = radius,
                    center = Offset(w * px, h * py + driftY),
                )
            }

            // Glowing Madurai sunset sun behind gopurams
            val sunCenter = Offset(w * 0.72f, roadY - h * 0.15f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFBEB).copy(alpha = 0.95f),
                        Color(0xFFFED7AA).copy(alpha = 0.32f),
                        Color.Transparent,
                    ),
                    center = sunCenter,
                    radius = w * 0.36f,
                ),
                radius = w * 0.36f,
                center = sunCenter,
            )

            // Soft parallax clouds
            val cloudOffset = (scrollPhase * w * 0.65f)
            drawCloud(Offset(((w * 0.2f - cloudOffset) % w + w) % w, h * 0.42f), w * 0.08f)
            drawCloud(Offset(((w * 0.85f - cloudOffset) % w + w) % w, h * 0.38f), w * 0.068f)

            // Far Madurai gopuram silhouettes
            val farShift = (scrollPhase * w) % w
            for (copy in -1..2) {
                val baseX = copy * w * 0.95f - farShift * 0.95f
                drawTempleGopuram(
                    centerX = baseX + w * 0.24f,
                    baseY = roadY,
                    width = w * 0.24f,
                    height = h * 0.27f,
                    tiers = 5,
                    color = SplashGopuramMid.copy(alpha = 0.56f),
                )
                drawTempleGopuram(
                    centerX = baseX + w * 0.70f,
                    baseY = roadY,
                    width = w * 0.20f,
                    height = h * 0.21f,
                    tiers = 4,
                    color = SplashGopuramMid.copy(alpha = 0.45f),
                )
            }

            // Near Madurai gopuram + palms (faster parallax)
            val nearShift = (scrollPhase * w * 1.45f) % w
            for (copy in -1..2) {
                val baseX = copy * w - nearShift
                drawTempleGopuram(
                    centerX = baseX + w * 0.48f,
                    baseY = roadY,
                    width = w * 0.22f,
                    height = h * 0.19f,
                    tiers = 4,
                    color = SplashGopuramDark.copy(alpha = 0.88f),
                )
                drawPalmSilhouette(Offset(baseX + w * 0.15f, roadY), h * 0.11f, SplashGopuramDark)
                drawPalmSilhouette(Offset(baseX + w * 0.85f, roadY), h * 0.095f, SplashGopuramDark)
            }

            // Glossy dark asphalt road surface
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(SplashRoad, Color(0xFF1A0A04)),
                    startY = roadY,
                    endY = h,
                ),
                topLeft = Offset(0f, roadY),
                size = Size(w, h - roadY),
            )
            // Warm sunset curb rim
            drawLine(
                color = Color(0xFFFDBA74).copy(alpha = 0.6f),
                start = Offset(0f, roadY),
                end = Offset(w, roadY),
                strokeWidth = 5f,
            )

            // Scrolling lane markings
            val dashSpacing = w * 0.18f
            val dashOffset = (scrollPhase * dashSpacing * 5f) % dashSpacing
            var x = -dashOffset
            while (x < w + dashSpacing) {
                drawRoundRect(
                    color = Color(0xFFFFF4EA).copy(alpha = 0.58f),
                    topLeft = Offset(x, roadY + h * 0.044f),
                    size = Size(dashSpacing * 0.46f, 8f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                x += dashSpacing
            }

            // Delivery scooter blasting in smoothly from the left
            val bounceY = sin(bouncePhase) * 6.5f
            val scooterCenterX = w * scooterEntry.value
            val wheelRadius = (w * 0.056f).coerceIn(22f, 44f)
            val groundY = roadY + h * 0.022f

            drawDeliveryScooter(
                centerX = scooterCenterX,
                groundY = groundY,
                wheelRadius = wheelRadius,
                wheelAngle = wheelAngle,
                bounceY = bounceY,
                wavePhase = bouncePhase,
                roadRightX = w,
            )
        }

        // Top-right Skip button with >= 48dp touch target
        Surface(
            onClick = onFinished,
            color = KkPureWhite.copy(alpha = 0.22f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, end = 16.dp)
                .testTag("skip_splash_button"),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = KkPureWhite,
                )
            }
        }

        // Bold Swiggy/Zomato-style centered emblem reveal with pulsing sonic rings
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(152.dp),
            ) {
                // Expanding concentric ripple rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val r1 = maxR * (0.58f + pulsePhase * 0.42f)
                    val a1 = (1f - pulsePhase) * 0.45f
                    drawCircle(color = KkPureWhite.copy(alpha = a1), radius = r1, center = c, style = Stroke(width = 3.5f))

                    val p2 = (pulsePhase + 0.5f) % 1f
                    val r2 = maxR * (0.58f + p2 * 0.42f)
                    val a2 = (1f - p2) * 0.35f
                    drawCircle(color = Color(0xFFFDE68A).copy(alpha = a2), radius = r2, center = c, style = Stroke(width = 3f))
                }

                Surface(
                    shape = CircleShape,
                    color = KkPureWhite,
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .size(96.dp)
                        .scale(logoScale.value),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DeliveryDining,
                            contentDescription = "KK Foods Logo",
                            tint = KkOrangePrimary,
                            modifier = Modifier.size(54.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Shimmer-lit hero brand title
            Text(
                text = "KK Foods",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp,
                    brush = Brush.linearGradient(
                        colors = listOf(KkPureWhite, Color(0xFFFEF08A), KkPureWhite),
                        start = Offset(shimmerPhase * 420f - 120f, 0f),
                        end = Offset(shimmerPhase * 420f + 120f, 80f),
                    ),
                ),
                modifier = Modifier.scale(logoScale.value),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = KkPureWhite.copy(alpha = 0.2f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.alpha(textAlpha.value),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Color(0xFFFEF08A),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "HOT IN 25 MINS • MADURAI",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = KkPureWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Biryani • Kothu Parotta • Ghee Dosa • Jigarthanda",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFFFF4EA).copy(alpha = 0.92f),
                modifier = Modifier.alpha(textAlpha.value),
            )
        }

        // Sleek bottom progress capsule
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .fillMaxWidth()
                .padding(horizontal = 42.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KkPureWhite.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(KkOrangeBright, Color(0xFFFEF08A), KkPureWhite)
                            )
                        ),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Simmakkal • KK Nagar • Melur • Usilampatti • Thirumangalam",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFEDE0).copy(alpha = 0.9f),
            )
        }
    }
}

private fun DrawScope.drawCloud(center: Offset, radius: Float) {
    val c = Color(0xFFFFF4EA).copy(alpha = 0.14f)
    drawCircle(c, radius = radius * 0.72f, center = Offset(center.x - radius * 0.7f, center.y))
    drawCircle(c, radius = radius, center = center)
    drawCircle(c, radius = radius * 0.65f, center = Offset(center.x + radius * 0.72f, center.y + radius * 0.08f))
}

private fun DrawScope.drawTempleGopuram(
    centerX: Float,
    baseY: Float,
    width: Float,
    height: Float,
    tiers: Int,
    color: Color,
) {
    val tierHeight = height / (tiers + 0.65f)
    for (i in 0 until tiers) {
        val ratio = 1f - (i.toFloat() / (tiers + 1.4f)) * 0.68f
        val tw = width * ratio
        val bottomY = baseY - i * tierHeight
        val topY = bottomY - tierHeight * 0.86f
        val path = Path().apply {
            moveTo(centerX - tw * 0.5f, bottomY)
            lineTo(centerX - tw * 0.44f, topY)
            lineTo(centerX + tw * 0.44f, topY)
            lineTo(centerX + tw * 0.5f, bottomY)
            close()
        }
        drawPath(path, color = color)
        drawRoundRect(
            color = color,
            topLeft = Offset(centerX - tw * 0.52f, topY - 4f),
            size = Size(tw * 1.04f, 6f),
            cornerRadius = CornerRadius(3f, 3f),
        )
    }

    val crownY = baseY - tiers * tierHeight
    val crownW = width * 0.34f
    val crownH = tierHeight * 0.62f
    drawRoundRect(
        color = color,
        topLeft = Offset(centerX - crownW / 2f, crownY - crownH),
        size = Size(crownW, crownH),
        cornerRadius = CornerRadius(crownH * 0.55f, crownH * 0.55f),
    )

    val spireCount = 5
    for (s in 0 until spireCount) {
        val sx = centerX - crownW * 0.36f + s * (crownW * 0.72f / (spireCount - 1))
        drawCircle(
            color = Color(0xFFFDE68A).copy(alpha = 0.78f),
            radius = 3.2f,
            center = Offset(sx, crownY - crownH - 4f),
        )
    }

    drawRoundRect(
        color = SplashSkyGlow.copy(alpha = 0.16f),
        topLeft = Offset(centerX - width * 0.11f, baseY - height * 0.22f),
        size = Size(width * 0.22f, height * 0.22f),
        cornerRadius = CornerRadius(width * 0.11f, width * 0.11f),
    )
}

private fun DrawScope.drawPalmSilhouette(base: Offset, height: Float, color: Color) {
    val trunkTop = Offset(base.x + height * 0.12f, base.y - height)
    val trunk = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(base.x + height * 0.16f, base.y - height * 0.5f, trunkTop.x, trunkTop.y)
    }
    drawPath(trunk, color = color, style = Stroke(width = 7f, cap = StrokeCap.Round))
    val angles = listOf(-155, -120, -70, -30, 10, 45)
    for (deg in angles) {
        val rad = deg * PI / 180.0
        val tip = Offset(
            trunkTop.x + (cos(rad) * height * 0.44f).toFloat(),
            trunkTop.y + (sin(rad) * height * 0.34f).toFloat() + 10f,
        )
        val ctrl = Offset((trunkTop.x + tip.x) / 2f, trunkTop.y - height * 0.14f)
        val frond = Path().apply {
            moveTo(trunkTop.x, trunkTop.y)
            quadraticTo(ctrl.x, ctrl.y, tip.x, tip.y)
        }
        drawPath(frond, color = color, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawDeliveryScooter(
    centerX: Float,
    groundY: Float,
    wheelRadius: Float,
    wheelAngle: Float,
    bounceY: Float,
    wavePhase: Float,
    roadRightX: Float,
) {
    val wheelY = groundY - wheelRadius
    val backWheelX = centerX - wheelRadius * 1.95f
    val frontWheelX = centerX + wheelRadius * 2.05f
    val bodyY = wheelY + bounceY

    // Ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.4f),
        topLeft = Offset(backWheelX - wheelRadius * 1.2f, groundY - 5f),
        size = Size(wheelRadius * 6.5f, 14f),
    )

    // Orange speed energy streaks trailing behind rider
    val speedOffsets = listOf(-wheelRadius * 3.8f, -wheelRadius * 4.7f, -wheelRadius * 3.2f)
    val speedYs = listOf(bodyY - wheelRadius * 2.1f, bodyY - wheelRadius * 1.15f, bodyY - wheelRadius * 0.35f)
    for (i in speedOffsets.indices) {
        val pulseShift = (sin(wavePhase + i * 1.7f) * 16f)
        drawLine(
            color = if (i == 1) Color(0xFFFEF08A).copy(alpha = 0.72f) else KkPureWhite.copy(alpha = 0.62f - i * 0.12f),
            start = Offset(centerX + speedOffsets[i] - wheelRadius * 1.8f + pulseShift, speedYs[i]),
            end = Offset(centerX + speedOffsets[i] + pulseShift, speedYs[i]),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round,
        )
    }

    // Sweeping headlight beam cone
    val headlampPos = Offset(frontWheelX + wheelRadius * 0.55f, bodyY - wheelRadius * 1.55f)
    val beamPath = Path().apply {
        moveTo(headlampPos.x, headlampPos.y - 6f)
        lineTo(roadRightX, headlampPos.y - wheelRadius * 1.45f)
        lineTo(roadRightX, groundY + 12f)
        lineTo(headlampPos.x, headlampPos.y + 8f)
        close()
    }
    drawPath(
        path = beamPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFEF3C7).copy(alpha = 0.58f), Color.Transparent),
            startX = headlampPos.x,
            endX = roadRightX,
        ),
    )

    drawSpokedWheel(Offset(backWheelX, wheelY), wheelRadius, wheelAngle)
    drawSpokedWheel(Offset(frontWheelX, wheelY), wheelRadius, wheelAngle)

    val deckPath = Path().apply {
        moveTo(backWheelX - wheelRadius * 0.5f, bodyY - wheelRadius * 0.3f)
        lineTo(frontWheelX - wheelRadius * 0.2f, bodyY - wheelRadius * 0.3f)
        lineTo(frontWheelX + wheelRadius * 0.18f, bodyY - wheelRadius * 1.7f)
        lineTo(frontWheelX + wheelRadius * 0.62f, bodyY - wheelRadius * 1.55f)
        lineTo(frontWheelX + wheelRadius * 0.48f, bodyY - wheelRadius * 0.45f)
        lineTo(frontWheelX + wheelRadius * 0.9f, bodyY - wheelRadius * 0.1f)
        lineTo(backWheelX - wheelRadius * 0.7f, bodyY - wheelRadius * 0.1f)
        close()
    }
    drawPath(deckPath, color = KkPureWhite)

    drawRoundRect(
        color = KkOrangePrimary,
        topLeft = Offset(backWheelX - wheelRadius * 0.2f, bodyY - wheelRadius * 0.85f),
        size = Size(wheelRadius * 2.8f, wheelRadius * 0.34f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(
        color = Color(0xFF431407),
        topLeft = Offset(backWheelX - wheelRadius * 0.3f, bodyY - wheelRadius * 1.48f),
        size = Size(wheelRadius * 1.95f, wheelRadius * 0.42f),
        cornerRadius = CornerRadius(12f, 12f),
    )
    drawLine(
        color = Color(0xFF431407),
        start = Offset(frontWheelX + wheelRadius * 0.28f, bodyY - wheelRadius * 1.65f),
        end = Offset(frontWheelX + wheelRadius * 0.05f, bodyY - wheelRadius * 2.15f),
        strokeWidth = 8f,
        cap = StrokeCap.Round,
    )
    drawCircle(color = Color(0xFFFEF08A), radius = wheelRadius * 0.22f, center = headlampPos)

    val riderTorso = Path().apply {
        moveTo(centerX - wheelRadius * 0.45f, bodyY - wheelRadius * 1.45f)
        lineTo(centerX + wheelRadius * 0.55f, bodyY - wheelRadius * 2.55f)
        lineTo(centerX + wheelRadius * 1.05f, bodyY - wheelRadius * 2.35f)
        lineTo(centerX + wheelRadius * 0.35f, bodyY - wheelRadius * 1.4f)
        close()
    }
    drawPath(riderTorso, color = Color(0xFF1F1612))

    drawLine(
        color = Color(0xFF1F1612),
        start = Offset(centerX + wheelRadius * 0.72f, bodyY - wheelRadius * 2.35f),
        end = Offset(frontWheelX + wheelRadius * 0.1f, bodyY - wheelRadius * 2.12f),
        strokeWidth = 10f,
        cap = StrokeCap.Round,
    )

    val scarfWave = sin(wavePhase * 1.8f) * 14f
    val scarfPath = Path().apply {
        moveTo(centerX + wheelRadius * 0.62f, bodyY - wheelRadius * 2.52f)
        quadraticTo(
            centerX - wheelRadius * 0.35f,
            bodyY - wheelRadius * 2.65f + scarfWave,
            centerX - wheelRadius * 1.25f,
            bodyY - wheelRadius * 2.42f - scarfWave * 0.6f,
        )
    }
    drawPath(scarfPath, color = KkPureWhite, style = Stroke(width = 8f, cap = StrokeCap.Round))
    drawPath(scarfPath, color = KkOrangeBright, style = Stroke(width = 4f, cap = StrokeCap.Round))

    val headCenter = Offset(centerX + wheelRadius * 0.85f, bodyY - wheelRadius * 2.9f)
    drawCircle(color = KkOrangePrimary, radius = wheelRadius * 0.48f, center = headCenter)
    drawCircle(color = KkPureWhite, radius = wheelRadius * 0.48f, center = headCenter, style = Stroke(width = 3f))
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(headCenter.x + wheelRadius * 0.08f, headCenter.y - wheelRadius * 0.16f),
        size = Size(wheelRadius * 0.38f, wheelRadius * 0.24f),
        cornerRadius = CornerRadius(6f, 6f),
    )

    val boxLeft = backWheelX - wheelRadius * 1.05f
    val boxTop = bodyY - wheelRadius * 2.75f
    val boxSize = wheelRadius * 1.5f
    drawRoundRect(
        color = KkOrangePrimary,
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxSize, boxSize),
        cornerRadius = CornerRadius(12f, 12f),
    )
    drawRoundRect(
        color = KkPureWhite,
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxSize, boxSize),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 4f),
    )
    drawRect(
        color = KkPureWhite.copy(alpha = 0.9f),
        topLeft = Offset(boxLeft + boxSize * 0.16f, boxTop + boxSize * 0.36f),
        size = Size(boxSize * 0.68f, boxSize * 0.28f),
    )

    for (i in 0..2) {
        val sx = boxLeft + boxSize * (0.28f + i * 0.22f)
        val drift = sin(wavePhase + i * 1.4f) * 6f
        val steam = Path().apply {
            moveTo(sx, boxTop - 6f)
            quadraticTo(sx - 8f + drift, boxTop - 24f, sx + 5f - drift, boxTop - 42f)
        }
        drawPath(
            path = steam,
            color = KkPureWhite.copy(alpha = 0.75f - i * 0.1f),
            style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawSpokedWheel(center: Offset, radius: Float, angle: Float) {
    drawCircle(color = Color(0xFF17100D), radius = radius, center = center)
    drawCircle(color = Color(0xFFE5E7EB), radius = radius * 0.64f, center = center)
    rotate(degrees = angle, pivot = center) {
        for (i in 0 until 6) {
            val rad = (i * 60.0) * PI / 180.0
            drawLine(
                color = KkOrangePrimary,
                start = center,
                end = Offset(
                    center.x + (cos(rad) * radius * 0.6f).toFloat(),
                    center.y + (sin(rad) * radius * 0.6f).toFloat(),
                ),
                strokeWidth = 3.5f,
            )
        }
    }
    drawCircle(color = Color(0xFF1F1612), radius = radius * 0.2f, center = center)
}
