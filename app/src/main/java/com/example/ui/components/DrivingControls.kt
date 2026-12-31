package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CityDef
import com.example.data.model.Gear
import com.example.data.model.HudSnapshot
import com.example.data.model.WeatherType
import com.example.engine.world.RoadSeg
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun TouchSteeringWheel(
    currentSteer: Float,
    onSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var visualAngle by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(144.dp)
            .testTag("steering_wheel")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                    },
                    onDragEnd = {
                        dragging = false
                        visualAngle = 0f
                        onSteerChange(0f)
                    },
                    onDragCancel = {
                        dragging = false
                        visualAngle = 0f
                        onSteerChange(0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        visualAngle = (visualAngle + dragAmount.x * 1.15f).coerceIn(-125f, 125f)
                        onSteerChange((visualAngle / 108f).coerceIn(-1f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val rot = if (dragging || visualAngle != 0f) visualAngle else currentSteer * 104f
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.43f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer ambient glow + soft recessed drop shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (dragging) QuetzalCyan.copy(alpha = 0.28f) else Color(0x66060C12),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r + 18f
                ),
                radius = r + 18f,
                center = center
            )

            // Fixed subtle steering degree ticks along top housing
            for (deg in -120..120 step 30) {
                val rad = (deg - 90f) * (PI / 180.0).toFloat()
                val p1 = Offset(center.x + cos(rad) * (r + 13f), center.y + sin(rad) * (r + 13f))
                val p2 = Offset(center.x + cos(rad) * (r + 17f), center.y + sin(rad) * (r + 17f))
                drawLine(
                    color = if (deg == 0) HighwayAmber.copy(alpha = 0.85f) else Color(0x44CBD5E1),
                    start = p1,
                    end = p2,
                    strokeWidth = if (deg == 0) 3.5f else 2f,
                    cap = StrokeCap.Round
                )
            }
            // Live glowing turn-angle arc tracking current deflection from center
            if (kotlin.math.abs(rot) > 2f) {
                drawArc(
                    color = if (dragging) RouteEmerald.copy(alpha = 0.88f) else QuetzalCyan.copy(alpha = 0.65f),
                    startAngle = -90f,
                    sweepAngle = rot.coerceIn(-120f, 120f),
                    useCenter = false,
                    topLeft = Offset(center.x - (r + 15f), center.y - (r + 15f)),
                    size = Size((r + 15f) * 2f, (r + 15f) * 2f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }

            rotate(degrees = rot, pivot = center) {
                // Thick leather-wrapped wheel rim with depth bevel
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0E141C), Color(0xFF283444), Color(0xFF131A24)),
                        center = center,
                        radius = r + 12f
                    ),
                    radius = r,
                    center = center,
                    style = Stroke(width = 27f)
                )
                // Inner grip stitch highlight
                drawCircle(
                    color = if (dragging) QuetzalCyan.copy(alpha = 0.82f) else Color(0xFF475569),
                    radius = r + 10f,
                    center = center,
                    style = Stroke(width = 3.2f)
                )
                drawCircle(
                    color = Color(0x33FFFFFF),
                    radius = r - 10f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
                // Top center motorsport amber alignment band
                drawArc(
                    color = HighwayAmber,
                    startAngle = -97f,
                    sweepAngle = 14f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 26f, cap = StrokeCap.Butt)
                )
                // Brushed aluminum sporty 3-spoke core
                val spokeBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF64748B), Color(0xFF2C3A4C), Color(0xFF475569))
                )
                drawLine(spokeBrush, center, Offset(center.x - r * 0.90f, center.y + 4f), strokeWidth = 19f, cap = StrokeCap.Round)
                drawLine(spokeBrush, center, Offset(center.x + r * 0.90f, center.y + 4f), strokeWidth = 19f, cap = StrokeCap.Round)
                drawLine(spokeBrush, center, Offset(center.x, center.y + r * 0.90f), strokeWidth = 21f, cap = StrokeCap.Round)
                // Ergonomic thumb grip accents
                drawArc(
                    color = if (dragging) QuetzalCyan else Color(0x5594A3B8),
                    startAngle = 158f,
                    sweepAngle = 44f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (dragging) QuetzalCyan else Color(0x5594A3B8),
                    startAngle = -22f,
                    sweepAngle = 44f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                // Center metallic hub & glowing ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1E293B), Color(0xFF0A1018)),
                        center = center,
                        radius = 28f
                    ),
                    radius = 28f,
                    center = center
                )
                drawCircle(color = if (dragging) RouteEmerald else QuetzalCyan, radius = 28f, center = center, style = Stroke(width = 3.5f))
                drawCircle(color = HighwayAmber, radius = 8f, center = center)
                drawCircle(color = Color(0xFF061519), radius = 3.5f, center = center)
            }
        }
    }
}

@Composable
fun ArrowSteeringButtons(
    onSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SteerButton(
            isLeft = true,
            onPress = { onSteerChange(-1f) },
            onRelease = { onSteerChange(0f) }
        )
        SteerButton(
            isLeft = false,
            onPress = { onSteerChange(1f) },
            onRelease = { onSteerChange(0f) }
        )
    }
}

@Composable
private fun SteerButton(isLeft: Boolean, onPress: () -> Unit, onRelease: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 85),
        label = "steer_scale"
    )
    Box(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    if (pressed) listOf(QuetzalCyan, Color(0xFF0E7490))
                    else listOf(Color(0xEE1F2E40), Color(0xEE0C141E))
                )
            )
            .border(
                width = if (pressed) 2.5.dp else 1.6.dp,
                color = if (pressed) Color.White else QuetzalCyan.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPress()
                        tryAwaitRelease()
                        pressed = false
                        onRelease()
                    }
                )
            }
            .testTag(if (isLeft) "steer_left_button" else "steer_right_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isLeft) "Girar izquierda" else "Girar derecha",
            tint = if (pressed) Color(0xFF041418) else TextPrimary,
            modifier = Modifier.size(42.dp)
        )
    }
}

@Composable
fun PedalControl(
    label: String,
    isThrottle: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 75),
        label = "pedal_scale"
    )
    val accent = if (isThrottle) RouteEmerald else SignalCrimson
    val height = if (isThrottle) 128.dp else 94.dp
    val width = if (isThrottle) 62.dp else 72.dp

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (pressed) 4f else 0f
            }
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(accent.copy(alpha = 0.92f), accent.copy(alpha = 0.50f))
                    else listOf(Color(0xEE263547), Color(0xEE101925))
                )
            )
            .border(
                width = if (pressed) 2.5.dp else 1.5.dp,
                color = if (pressed) Color.White.copy(alpha = 0.9f) else accent.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onValueChange(1f)
                        tryAwaitRelease()
                        pressed = false
                        onValueChange(0f)
                    }
                )
            }
            .testTag(if (isThrottle) "throttle_pedal" else "brake_pedal"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Glowing active top LED strip
            Box(
                modifier = Modifier
                    .width(width - 20.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (pressed) Color.White else accent)
            )
            repeat(if (isThrottle) 4 else 3) {
                Box(
                    modifier = Modifier
                        .width(width - 20.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (pressed) Color.White.copy(alpha = 0.88f) else Color(0xFF475569))
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) Color.White else TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobFrac by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(136.dp)
            .clip(CircleShape)
            .background(Color(0x99101A26))
            .border(2.dp, GlassBorder, CircleShape)
            .pointerInput(Unit) {
                val maxPx = (size.width.coerceAtLeast(1) * 0.34f)
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val rel = startOffset - c
                        val d = sqrt(rel.x * rel.x + rel.y * rel.y)
                        val clamped = if (d > maxPx) Offset(rel.x / d * maxPx, rel.y / d * maxPx) else rel
                        knobFrac = Offset(clamped.x / maxPx, clamped.y / maxPx)
                        onMove(knobFrac.x, knobFrac.y)
                    },
                    onDragEnd = {
                        knobFrac = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobFrac = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = Offset(knobFrac.x * maxPx + dragAmount.x, knobFrac.y * maxPx + dragAmount.y)
                        val dist = sqrt(raw.x * raw.x + raw.y * raw.y)
                        val clamped = if (dist > maxPx) Offset(raw.x / dist * maxPx, raw.y / dist * maxPx) else raw
                        knobFrac = Offset(clamped.x / maxPx, clamped.y / maxPx)
                        onMove(knobFrac.x, knobFrac.y)
                    }
                )
            }
            .testTag("driver_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val travel = size.minDimension * 0.28f
            val active = (knobFrac.x * knobFrac.x + knobFrac.y * knobFrac.y) > 0.01f
            // Recessed radial thumbstick well
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x5518C5B8), Color(0x4406121C)),
                    center = c,
                    radius = travel + size.minDimension * 0.14f
                ),
                radius = travel + size.minDimension * 0.14f,
                center = c
            )
            // Outer active feedback halo ring
            if (active) {
                drawCircle(
                    color = RouteEmerald.copy(alpha = 0.55f),
                    radius = travel + size.minDimension * 0.16f,
                    center = c,
                    style = Stroke(width = 2.6f)
                )
            }
            // Subtle cardinal ticks
            val tick = travel + size.minDimension * 0.08f
            drawLine(Color(0x44FFFFFF), Offset(c.x, c.y - tick), Offset(c.x, c.y - tick + 8f), 2f)
            drawLine(Color(0x44FFFFFF), Offset(c.x, c.y + tick - 8f), Offset(c.x, c.y + tick), 2f)
            drawLine(Color(0x44FFFFFF), Offset(c.x - tick, c.y), Offset(c.x - tick + 8f, c.y), 2f)
            drawLine(Color(0x44FFFFFF), Offset(c.x + tick - 8f, c.y), Offset(c.x + tick, c.y), 2f)

            val knob = Offset(c.x + knobFrac.x * travel, c.y + knobFrac.y * travel)
            val knobR = size.minDimension * 0.17f
            if (active) {
                drawLine(QuetzalCyan.copy(alpha = 0.65f), c, knob, strokeWidth = 4f, cap = StrokeCap.Round)
            }
            drawCircle(color = if (active) RouteEmerald else QuetzalCyan, radius = knobR, center = knob)
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = knobR, center = knob, style = Stroke(width = 2.2f))
            drawCircle(color = Color.White.copy(alpha = 0.72f), radius = knobR * 0.44f, center = knob)
        }
    }
}

@Composable
fun GuatemalaMinimap(
    hud: HudSnapshot,
    roads: List<RoadSeg>,
    cities: List<CityDef>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 168.dp, height = 116.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE80C1724), Color(0xF008101A))
                )
            )
            .border(1.5.dp, QuetzalCyan.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .padding(5.dp)
            .testTag("gps_minimap")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle tactical radar grid
            for (g in 1..3) {
                drawLine(Color(0x185EEAD4), Offset(size.width * g / 4f, 0f), Offset(size.width * g / 4f, size.height), 1f)
                drawLine(Color(0x185EEAD4), Offset(0f, size.height * g / 4f), Offset(size.width, size.height * g / 4f), 1f)
            }

            // Map expanded world coords [-590..550] x [-380..530] into minimap
            fun toMap(wx: Float, wz: Float): Offset {
                val u = ((wx + 590f) / 1140f).coerceIn(0f, 1f)
                val v = ((wz + 380f) / 910f).coerceIn(0f, 1f)
                return Offset(u * size.width, v * size.height)
            }

            // Stylized emerald Guatemala landmass silhouette for rich GPS terrain depth
            val land = Path().apply {
                moveTo(size.width * 0.06f, size.height * 0.26f)
                lineTo(size.width * 0.32f, size.height * 0.10f)
                lineTo(size.width * 0.68f, size.height * 0.08f)
                lineTo(size.width * 0.90f, size.height * 0.28f)
                lineTo(size.width * 0.94f, size.height * 0.58f)
                lineTo(size.width * 0.74f, size.height * 0.84f)
                lineTo(size.width * 0.42f, size.height * 0.92f)
                lineTo(size.width * 0.12f, size.height * 0.76f)
                lineTo(size.width * 0.04f, size.height * 0.48f)
                close()
            }
            drawPath(
                land,
                Brush.radialGradient(
                    colors = listOf(Color(0x55135C4C), Color(0x380E3834), Color(0x18092024)),
                    center = Offset(size.width * 0.48f, size.height * 0.48f),
                    radius = size.width * 0.55f
                )
            )
            drawPath(land, RouteEmerald.copy(alpha = 0.36f), style = Stroke(width = 1.1f))

            // Organic Lake Atitlán oval with shoreline highlight
            val lTop = toMap(-525f, 0f)
            val lBot = toMap(-335f, 240f)
            val lSize = Size(lBot.x - lTop.x, lBot.y - lTop.y)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xBB22D3EE), Color(0xAA0E7490)),
                    center = Offset(lTop.x + lSize.width * 0.5f, lTop.y + lSize.height * 0.5f),
                    radius = maxOf(lSize.width, lSize.height) * 0.65f
                ),
                topLeft = lTop,
                size = lSize
            )
            drawOval(
                color = Color(0x557DD3FC),
                topLeft = lTop,
                size = lSize,
                style = Stroke(width = 1.4f)
            )

            // Base Central de Buses yard rectangle
            val dTop = toMap(84f, -78f)
            val dBot = toMap(176f, -7f)
            drawRect(
                color = RouteEmerald.copy(alpha = 0.76f),
                topLeft = dTop,
                size = Size((dBot.x - dTop.x).coerceAtLeast(6f), (dBot.y - dTop.y).coerceAtLeast(5f))
            )

            // Roads: dark casing pass then crisp inner fill pass
            for (r in roads) {
                drawLine(
                    color = Color(0xBB0B131E),
                    start = toMap(r.x1, r.z1),
                    end = toMap(r.x2, r.z2),
                    strokeWidth = if (r.width >= 13f) 6.6f else 4.6f,
                    cap = StrokeCap.Round
                )
            }
            for (r in roads) {
                drawLine(
                    color = if (r.isCobble) HighwayAmber.copy(alpha = 0.90f) else Color(0xFF94A3B8),
                    start = toMap(r.x1, r.z1),
                    end = toMap(r.x2, r.z2),
                    strokeWidth = if (r.width >= 13f) 4.2f else 2.6f,
                    cap = StrokeCap.Round
                )
            }

            // Subtle highland volcanic peak contour dots
            for ((vx, vz) in listOf(-460f to 275f, -380f to 285f, -65f to 250f, -230f to 15f)) {
                val vp = toMap(vx, vz)
                drawCircle(Color(0x2834D399), radius = 7f, center = vp, style = Stroke(width = 0.9f))
                drawCircle(Color(0x88FB923C), radius = 1.8f, center = vp)
            }

            // GPS guide line with soft outer glow & target beacon ring
            if (hud.gpsTargetX != null && hud.gpsTargetZ != null) {
                val pBus = toMap(hud.busX, hud.busZ)
                val pDst = toMap(hud.gpsTargetX, hud.gpsTargetZ)
                drawLine(
                    color = QuetzalCyan.copy(alpha = 0.35f),
                    start = pBus,
                    end = pDst,
                    strokeWidth = 6.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = QuetzalCyan,
                    start = pBus,
                    end = pDst,
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                )
                drawCircle(color = RouteEmerald.copy(alpha = 0.24f), radius = 13f, center = pDst)
                drawCircle(color = RouteEmerald.copy(alpha = 0.55f), radius = 9.5f, center = pDst, style = Stroke(width = 1.2f))
                drawCircle(color = RouteEmerald, radius = 5.6f, center = pDst)
                drawCircle(color = Color.White, radius = 2.2f, center = pDst)
            }

            // City pins (emerald halo for Base Central de Buses)
            for (c in cities) {
                val pt = toMap(c.x, c.z)
                if (c.id == "base_buses") {
                    drawCircle(color = RouteEmerald.copy(alpha = 0.34f), radius = 8.8f, center = pt)
                }
                drawCircle(
                    color = if (c.id == "base_buses") RouteEmerald else HighwayAmber,
                    radius = if (c.id == "base_buses") 4.4f else 3.2f,
                    center = pt
                )
                drawCircle(color = Color(0xCC06111B), radius = if (c.id == "base_buses") 4.4f else 3.2f, center = pt, style = Stroke(width = 1f))
            }

            // Player directional chevron with automotive forward vision cone & crisp cyan border
            val px = if (hud.playerMode.name == "DRIVING") hud.busX else hud.playerX
            val pz = if (hud.playerMode.name == "DRIVING") hud.busZ else hud.playerZ
            val pCenter = toMap(px, pz)
            val hdgDeg = (hud.busHeadingRad * 180f / PI.toFloat())
            rotate(degrees = 180f - hdgDeg, pivot = pCenter) {
                val cone = Path().apply {
                    moveTo(pCenter.x, pCenter.y)
                    lineTo(pCenter.x - 16f, pCenter.y - 34f)
                    lineTo(pCenter.x + 16f, pCenter.y - 34f)
                    close()
                }
                drawPath(
                    cone,
                    brush = Brush.verticalGradient(
                        0.0f to QuetzalCyan.copy(alpha = 0.0f),
                        1.0f to QuetzalCyan.copy(alpha = 0.32f),
                        startY = pCenter.y - 34f,
                        endY = pCenter.y
                    )
                )
                drawCircle(color = QuetzalCyan.copy(alpha = 0.25f), radius = 13f, center = pCenter, style = Stroke(width = 1.2f))
                val arrow = Path().apply {
                    moveTo(pCenter.x, pCenter.y - 8.5f)
                    lineTo(pCenter.x + 6.5f, pCenter.y + 6.5f)
                    lineTo(pCenter.x, pCenter.y + 3f)
                    lineTo(pCenter.x - 6.5f, pCenter.y + 6.5f)
                    close()
                }
                drawPath(arrow, color = QuetzalCyan, style = Stroke(width = 2.6f))
                drawPath(arrow, color = Color.White)
            }
        }
        // Subtle North compass badge
        Text(
            text = "N",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
            color = HighwayAmber,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .background(Color(0xCC08111B), CircleShape)
                .border(0.8.dp, HighwayAmber.copy(alpha = 0.55f), CircleShape)
                .padding(horizontal = 4.dp, vertical = 1.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color(0xCC0A121C), RoundedCornerShape(6.dp))
                .border(0.8.dp, QuetzalCyan.copy(alpha = 0.42f), RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (hud.gpsTargetLabel.isNotBlank()) "GPS: ${hud.gpsDistanceM.toInt()} m" else hud.nearestCityName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                color = QuetzalCyan,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RearViewMirrorHud(
    isLeft: Boolean,
    hud: HudSnapshot,
    modifier: Modifier = Modifier,
    busFlankColor: Color = Color(0xFF18C5B8)
) {
    val blink = ((if (isLeft) hud.leftSignal else hud.rightSignal) || hud.hazardsOn) && hud.signalBlinkOn
    val chromeBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFCBD5E1), Color(0xFF475569))
    )
    Box(
        modifier = modifier
            .size(width = 78.dp, height = 114.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xEE0B1520))
            .border(
                width = 2.4.dp,
                brush = if (blink) Brush.linearGradient(listOf(HighwayAmber, Color(0xFFFEF08A))) else chromeBrush,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Sky top gradient (day / sunset / night) + receding asphalt road
            val splitY = size.height * 0.72f
            val horizon = splitY * 0.50f
            val isNight = hud.timeOfDay < 6.4f || hud.timeOfDay > 18.2f
            val isSunset = (hud.timeOfDay in 5.5f..7.2f) || (hud.timeOfDay in 16.4f..18.5f)
            val skyBrush = when {
                isNight -> Brush.verticalGradient(listOf(Color(0xFF061020), Color(0xFF13243B)), 0f, horizon)
                isSunset -> Brush.verticalGradient(listOf(Color(0xFF334E88), Color(0xFFE07B39)), 0f, horizon)
                else -> Brush.verticalGradient(listOf(Color(0xFF1B5DA8), Color(0xFF7CB4E8)), 0f, horizon)
            }
            drawRect(brush = skyBrush, size = Size(size.width, horizon))
            // Distant mountain silhouette along horizon
            val ridge = Path().apply {
                moveTo(0f, horizon)
                lineTo(size.width * 0.25f, horizon - 9f)
                lineTo(size.width * 0.52f, horizon - 4f)
                lineTo(size.width * 0.78f, horizon - 12f)
                lineTo(size.width, horizon - 4f)
                lineTo(size.width, horizon)
                close()
            }
            drawPath(ridge, color = if (isNight) Color(0xFF0A1424) else Color(0x662C4663))
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1F2933), Color(0xFF2D3946)), horizon, size.height),
                topLeft = Offset(0f, horizon),
                size = Size(size.width, size.height - horizon)
            )
            val laneX = if (isLeft) size.width * 0.65f else size.width * 0.35f
            drawLine(
                color = HighwayAmber.copy(alpha = 0.78f),
                start = Offset(size.width * 0.5f, horizon),
                end = Offset(laneX, splitY),
                strokeWidth = 2.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            // Lower convex blind-spot wide-angle mirror lane curve
            drawLine(
                color = HighwayAmber.copy(alpha = 0.62f),
                start = Offset(size.width * 0.5f, splitY + 2f),
                end = Offset(if (isLeft) size.width * 0.78f else size.width * 0.22f, size.height),
                strokeWidth = 2.0f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
            )
            // White reverse backing wash reflected on wet/dark asphalt
            if (hud.gear == Gear.R) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x44F8FAFC)), horizon, size.height),
                    topLeft = Offset(0f, horizon),
                    size = Size(size.width, size.height - horizon)
                )
            }
            // Subtle trailing vehicle headlight glints at night
            if (isNight) {
                val glintX = if (isLeft) size.width * 0.42f else size.width * 0.58f
                drawCircle(color = Color(0x99FEF08A), radius = 3.0f, center = Offset(glintX - 4f, horizon + 12f))
                drawCircle(color = Color(0x99FEF08A), radius = 3.0f, center = Offset(glintX + 4f, horizon + 12f))
            }
            // Bus flank silhouette on inner edge matching the active bus livery color!
            val flankX = if (isLeft) size.width - 10f else 0f
            drawRect(
                color = busFlankColor,
                topLeft = Offset(flankX, horizon - 10f),
                size = Size(10f, size.height - horizon + 10f)
            )
            if (hud.lightsOn) {
                val markerX = if (isLeft) size.width - 10f else 10f
                drawCircle(
                    color = HighwayAmber.copy(alpha = 0.85f),
                    radius = 3.2f,
                    center = Offset(markerX, horizon + 18f)
                )
            }
            // Subtle rain droplets on mirror glass during rain/storm
            if (hud.weather == WeatherType.RAIN || hud.weather == WeatherType.STORM) {
                val drops = listOf(
                    Offset(size.width * 0.22f, size.height * 0.24f),
                    Offset(size.width * 0.66f, size.height * 0.36f),
                    Offset(size.width * 0.35f, size.height * 0.58f),
                    Offset(size.width * 0.72f, size.height * 0.78f),
                    Offset(size.width * 0.18f, size.height * 0.84f)
                )
                drops.forEach { d ->
                    drawCircle(color = Color(0x66BAE6FD), radius = 2.3f, center = d)
                }
            }
            // Sleek brushed-chrome horizontal divider separating flat & convex spot mirror
            drawLine(
                color = Color(0xCC94A3B8),
                start = Offset(0f, splitY),
                end = Offset(size.width, splitY),
                strokeWidth = 2.4f
            )
            // Subtle glass diagonal specular sheen
            drawLine(
                color = Color(0x28FFFFFF),
                start = Offset(4f, 0f),
                end = Offset(size.width - 8f, size.height * 0.65f),
                strokeWidth = 5.5f
            )
            // Automotive glass inner bezel outline & heated-mirror indicator dot at speed
            drawRect(color = Color(0x38E2E8F0), style = Stroke(width = 1.1f))
            if (hud.speedKmh > 12f) {
                val dotX = if (isLeft) 10f else size.width - 10f
                drawCircle(color = QuetzalCyan.copy(alpha = 0.72f), radius = 2.5f, center = Offset(dotX, 10f))
            }
        }
        if (blink) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(HighwayAmber)
                    .border(1.dp, Color.White, CircleShape)
            )
        }
        Text(
            text = if (isLeft) "IZQ" else "DER",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = TextSecondary,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
