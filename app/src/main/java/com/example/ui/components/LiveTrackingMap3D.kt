package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OrderStatus
import com.example.ui.theme.KkOrangeBright
import com.example.ui.theme.KkOrangePrimary
import com.example.ui.theme.KkOrangeSoftContainer
import com.example.ui.theme.KkPureWhite
import com.example.ui.theme.KkVegGreen
import kotlin.math.pow

@Composable
fun LiveTrackingMap3D(
    hotelName: String,
    deliveryAddress: String,
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    var isometric3D by remember { mutableStateOf(true) }
    val depthFactor by animateFloatAsState(
        targetValue = if (isometric3D) 1f else 0.18f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "map_3d_depth",
    )

    val infinite = rememberInfiniteTransition(label = "live_map_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beacon_pulse",
    )
    val dashOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "route_dash",
    )
    val liveGlide by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rider_glide",
    )

    val baseProgress = when (status) {
        OrderStatus.PLACED -> 0.08f
        OrderStatus.ACCEPTED -> 0.22f
        OrderStatus.PREPARING -> 0.36f
        OrderStatus.OUT_FOR_DELIVERY -> 0.54f + liveGlide * 0.32f
        OrderStatus.DELIVERED -> 1f
        OrderStatus.CANCELLED -> 0f
    }

    val etaText = when (status) {
        OrderStatus.PLACED -> "Confirming • ~26 min"
        OrderStatus.ACCEPTED -> "Rider assigned • ~22 min"
        OrderStatus.PREPARING -> "Cooking hot • ~18 min"
        OrderStatus.OUT_FOR_DELIVERY -> "Arriving • ~${(11 - liveGlide * 5).toInt()} min"
        OrderStatus.DELIVERED -> "Delivered"
        OrderStatus.CANCELLED -> "Cancelled"
    }

    val statusColor = when (status) {
        OrderStatus.DELIVERED -> KkVegGreen
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
        else -> KkOrangePrimary
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFFFF7ED))
            .testTag("live_tracking_map_3d"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        ) {
            // 3D Isometric Madurai Live Delivery Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Sky-warm map base gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFDE6CC), Color(0xFFFFF1E6), Color(0xFFFEE4D0))
                    ),
                    size = size,
                )

                // Subtle isometric city block grid
                drawIsometricGrid(w, h)

                // Winding Vaigai River turquoise channel cutting across Madurai
                val riverPath = Path().apply {
                    moveTo(-20f, h * 0.42f)
                    cubicTo(w * 0.28f, h * 0.28f, w * 0.62f, h * 0.66f, w + 20f, h * 0.48f)
                }
                drawPath(
                    riverPath,
                    color = Color(0xFF7DD3FC).copy(alpha = 0.72f),
                    style = Stroke(width = h * 0.14f, cap = StrokeCap.Round),
                )
                drawPath(
                    riverPath,
                    color = Color(0xFFBAE6FD).copy(alpha = 0.65f),
                    style = Stroke(width = h * 0.06f, cap = StrokeCap.Round),
                )

                // Main arterial asphalt avenues
                val road1 = Path().apply {
                    moveTo(w * 0.05f, h * 0.88f)
                    lineTo(w * 0.94f, h * 0.14f)
                }
                val road2 = Path().apply {
                    moveTo(w * 0.08f, h * 0.18f)
                    lineTo(w * 0.92f, h * 0.82f)
                }
                drawPath(road1, color = Color(0xFF475569), style = Stroke(width = 20f, cap = StrokeCap.Round))
                drawPath(
                    road1,
                    color = Color(0xFFFFFBEB).copy(alpha = 0.6f),
                    style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))),
                )
                drawPath(road2, color = Color(0xFF475569), style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawPath(
                    road2,
                    color = Color(0xFFFFFBEB).copy(alpha = 0.5f),
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f))),
                )

                // 3D Extruded Madurai buildings & temple landmark
                val bScale = depthFactor
                drawIsoBuilding(w * 0.14f, h * 0.30f, 34f, 24f, 28f * bScale, Color(0xFFFED7AA), Color(0xFFFB923C), Color(0xFFEA580C))
                drawIsoBuilding(w * 0.30f, h * 0.22f, 28f, 20f, 36f * bScale, Color(0xFFFECACA), Color(0xFFF87171), Color(0xFFDC2626))
                drawIsoBuilding(w * 0.48f, h * 0.34f, 36f, 26f, 48f * bScale, Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)) // Temple tower accent
                drawIsoBuilding(w * 0.72f, h * 0.26f, 30f, 22f, 32f * bScale, Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF94A3B8))
                drawIsoBuilding(w * 0.88f, h * 0.34f, 28f, 20f, 24f * bScale, Color(0xFFFED7AA), Color(0xFFF97316), Color(0xFFC2410C))
                drawIsoBuilding(w * 0.20f, h * 0.68f, 32f, 22f, 26f * bScale, Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFF94A3B8))
                drawIsoBuilding(w * 0.40f, h * 0.76f, 38f, 24f, 30f * bScale, Color(0xFFFFEDD5), Color(0xFFFB923C), Color(0xFFEA580C))
                drawIsoBuilding(w * 0.64f, h * 0.74f, 28f, 20f, 22f * bScale, Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF64748B))
                drawIsoBuilding(w * 0.82f, h * 0.66f, 34f, 24f, 34f * bScale, Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFD97706))

                // Delivery Route Curve (Hotel Kitchen -> Customer Doorstep)
                val p0 = Offset(w * 0.16f, h * 0.72f)
                val p1 = Offset(w * 0.38f, h * 0.32f)
                val p2 = Offset(w * 0.62f, h * 0.60f)
                val p3 = Offset(w * 0.84f, h * 0.28f)

                val routePath = Path().apply {
                    moveTo(p0.x, p0.y)
                    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                }

                // Soft glowing route shadow underneath
                drawPath(
                    routePath,
                    color = Color(0xFFEA580C).copy(alpha = 0.22f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                // Dashed remaining route line
                drawPath(
                    routePath,
                    color = Color(0xFF64748B).copy(alpha = 0.55f),
                    style = Stroke(
                        width = 6f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), phase = -dashOffset),
                    ),
                )

                // Completed bright orange trail up to current scooter position
                val completedPath = Path().apply {
                    val steps = 28
                    val maxStep = (steps * baseProgress).toInt().coerceAtLeast(1)
                    moveTo(p0.x, p0.y)
                    for (i in 1..maxStep) {
                        val t = i.toFloat() / steps
                        val pt = cubicBezierPoint(p0, p1, p2, p3, t)
                        lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    completedPath,
                    brush = Brush.linearGradient(listOf(KkOrangePrimary, KkOrangeBright, KkVegGreen)),
                    style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Hotel Kitchen Pin (3D base shadow + pin halo)
                drawCircle(color = Color.Black.copy(alpha = 0.22f), radius = 14f, center = Offset(p0.x, p0.y + 4f))
                drawCircle(color = KkOrangePrimary, radius = 16f, center = p0)
                drawCircle(color = KkPureWhite, radius = 11f, center = p0)
                drawCircle(color = KkOrangePrimary, radius = 5f, center = p0)

                // Customer Home Destination Pin (pulsing radar ring)
                val destRingR = 16f + pulse * 18f
                drawCircle(
                    color = KkVegGreen.copy(alpha = (1f - pulse) * 0.45f),
                    radius = destRingR,
                    center = p3,
                )
                drawCircle(color = Color.Black.copy(alpha = 0.2f), radius = 14f, center = Offset(p3.x, p3.y + 4f))
                drawCircle(color = KkVegGreen, radius = 16f, center = p3)
                drawCircle(color = KkPureWhite, radius = 10f, center = p3)
                drawCircle(color = KkVegGreen, radius = 4.5f, center = p3)

                // Live animated Delivery Scooter Marker on route
                if (status != OrderStatus.CANCELLED) {
                    val riderPos = cubicBezierPoint(p0, p1, p2, p3, baseProgress.coerceIn(0f, 1f))
                    val haloR = 20f + pulse * 16f
                    drawCircle(
                        color = statusColor.copy(alpha = (1f - pulse) * 0.35f),
                        radius = haloR,
                        center = riderPos,
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.26f),
                        radius = 16f,
                        center = Offset(riderPos.x, riderPos.y + 6f),
                    )
                    drawCircle(color = KkPureWhite, radius = 18f, center = riderPos)
                    drawCircle(color = statusColor, radius = 14f, center = riderPos)
                    // Minimal scooter icon dot cluster inside marker
                    drawCircle(color = KkPureWhite, radius = 4.5f, center = Offset(riderPos.x - 4f, riderPos.y + 2f))
                    drawCircle(color = KkPureWhite, radius = 4.5f, center = Offset(riderPos.x + 5f, riderPos.y + 2f))
                    drawLine(
                        color = KkPureWhite,
                        start = Offset(riderPos.x - 5f, riderPos.y - 3f),
                        end = Offset(riderPos.x + 5f, riderPos.y - 3f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Top-left LIVE + ETA pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color(0xFF18181B).copy(alpha = 0.86f),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (status == OrderStatus.CANCELLED) MaterialTheme.colorScheme.error else Color(0xFF22C55E)),
                        )
                        Text(
                            text = if (status == OrderStatus.DELIVERED) "ARRIVED" else "3D LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = KkPureWhite,
                        )
                    }
                }

                Surface(
                    color = KkPureWhite.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(50),
                    shadowElevation = 2.dp,
                ) {
                    Text(
                        text = etaText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Top-right 3D Tilt Toggle (48dp minimum touch target)
            Surface(
                onClick = { isometric3D = !isometric3D },
                color = KkPureWhite.copy(alpha = 0.92f),
                shape = CircleShape,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .testTag("toggle_3d_map_button"),
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = if (isometric3D) "Switch to flat view" else "Switch to 3D view",
                        tint = if (isometric3D) KkOrangePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Small pin labels at bottom corners
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(color = KkPureWhite.copy(alpha = 0.92f), shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = KkOrangePrimary, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = hotelName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(color = KkPureWhite.copy(alpha = 0.92f), shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = KkVegGreen, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = deliveryAddress.substringBefore(",").take(16).ifBlank { "Home" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Crisp Rider Status Bar below map
        Surface(
            color = KkPureWhite,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (status == OrderStatus.DELIVERED) Color(0xFFDCFCE7) else KkOrangeSoftContainer,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (status == OrderStatus.DELIVERED) Icons.Rounded.CheckCircle else Icons.Rounded.DeliveryDining,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (status) {
                            OrderStatus.PLACED -> "Waiting for kitchen confirmation"
                            OrderStatus.ACCEPTED -> "KK Express Rider assigned"
                            OrderStatus.PREPARING -> "Freshly cooking your Madurai order"
                            OrderStatus.OUT_FOR_DELIVERY -> "Rider is on the way near Madurai main road"
                            OrderStatus.DELIVERED -> "Order delivered safely!"
                            OrderStatus.CANCELLED -> "Order cancelled"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isometric3D) "3D isometric Madurai route view" else "Flat route view • tap cube for 3D",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawIsometricGrid(w: Float, h: Float) {
    val gridColor = Color(0xFFD6B89A).copy(alpha = 0.28f)
    val step = 42f
    var x = -h
    while (x < w + h) {
        drawLine(gridColor, Offset(x, 0f), Offset(x + h * 0.7f, h), strokeWidth = 1.2f)
        drawLine(gridColor, Offset(x, h), Offset(x + h * 0.7f, 0f), strokeWidth = 1.2f)
        x += step
    }
}

private fun DrawScope.drawIsoBuilding(
    cx: Float,
    by: Float,
    halfW: Float,
    halfD: Float,
    height: Float,
    roofColor: Color,
    leftColor: Color,
    rightColor: Color,
) {
    val shadow = Path().apply {
        moveTo(cx, by + halfD * 0.5f)
        lineTo(cx + halfW + 10f, by + 6f)
        lineTo(cx + halfW + 4f, by + halfD + 8f)
        lineTo(cx - 4f, by + halfD + 10f)
        close()
    }
    drawPath(shadow, color = Color(0xFF7C2D12).copy(alpha = 0.14f))

    val baseLeft = Offset(cx - halfW, by)
    val baseFront = Offset(cx, by + halfD * 0.65f)
    val baseRight = Offset(cx + halfW, by)
    val topLeft = Offset(baseLeft.x, baseLeft.y - height)
    val topFront = Offset(baseFront.x, baseFront.y - height)
    val topRight = Offset(baseRight.x, baseRight.y - height)
    val topBack = Offset(cx, by - halfD * 0.65f - height)

    // Left sunlit wall
    drawPath(
        Path().apply {
            moveTo(baseLeft.x, baseLeft.y)
            lineTo(baseFront.x, baseFront.y)
            lineTo(topFront.x, topFront.y)
            lineTo(topLeft.x, topLeft.y)
            close()
        },
        color = leftColor,
    )

    // Right shaded wall
    drawPath(
        Path().apply {
            moveTo(baseFront.x, baseFront.y)
            lineTo(baseRight.x, baseRight.y)
            lineTo(topRight.x, topRight.y)
            lineTo(topFront.x, topFront.y)
            close()
        },
        color = rightColor,
    )

    // Top roof diamond
    drawPath(
        Path().apply {
            moveTo(topBack.x, topBack.y)
            lineTo(topRight.x, topRight.y)
            lineTo(topFront.x, topFront.y)
            lineTo(topLeft.x, topLeft.y)
            close()
        },
        color = roofColor,
    )

    // Subtle tiny roof highlight stroke
    drawLine(
        color = KkPureWhite.copy(alpha = 0.45f),
        start = topLeft,
        end = topFront,
        strokeWidth = 1.6f,
    )
    if (height > 18f) {
        drawRect(
            color = Color(0xFFFEF08A).copy(alpha = 0.55f),
            topLeft = Offset(cx - halfW * 0.55f, baseFront.y - height * 0.65f),
            size = Size(5f, 5f),
        )
        drawRect(
            color = Color(0xFFFEF08A).copy(alpha = 0.4f),
            topLeft = Offset(cx + halfW * 0.25f, baseFront.y - height * 0.55f),
            size = Size(5f, 5f),
        )
    }
}

private fun cubicBezierPoint(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    val x = uuu * p0.x + 3 * uu * t * p1.x + 3 * u * tt * p2.x + ttt * p3.x
    val y = uuu * p0.y + 3 * uu * t * p1.y + 3 * u * tt * p2.y + ttt * p3.y
    return Offset(x, y)
}
