package com.example.ui.components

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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CityDef
import com.example.data.model.HudSnapshot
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
            val r = size.minDimension * 0.44f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer ambient glow
            drawCircle(
                color = if (dragging) QuetzalCyan.copy(alpha = 0.22f) else Color(0x550A1017),
                radius = r + 11f,
                center = center
            )

            rotate(degrees = rot, pivot = center) {
                // Rim
                drawCircle(
                    color = Color(0xFF1F2A37),
                    radius = r,
                    center = center,
                    style = Stroke(width = 25f)
                )
                drawCircle(
                    color = if (dragging) QuetzalCyan.copy(alpha = 0.7f) else Color(0xFF3A4B60),
                    radius = r + 8f,
                    center = center,
                    style = Stroke(width = 3.5f)
                )
                // Top center amber alignment stripe
                drawArc(
                    color = HighwayAmber,
                    startAngle = -98f,
                    sweepAngle = 16f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 25f, cap = StrokeCap.Butt)
                )
                // Three sporty spokes
                drawLine(Color(0xFF283546), center, Offset(center.x - r * 0.92f, center.y + 4f), strokeWidth = 18f, cap = StrokeCap.Round)
                drawLine(Color(0xFF283546), center, Offset(center.x + r * 0.92f, center.y + 4f), strokeWidth = 18f, cap = StrokeCap.Round)
                drawLine(Color(0xFF283546), center, Offset(center.x, center.y + r * 0.92f), strokeWidth = 20f, cap = StrokeCap.Round)
                // Cyan inner accent ring
                drawCircle(color = Color(0xFF0E1722), radius = 26f, center = center)
                drawCircle(color = QuetzalCyan, radius = 26f, center = center, style = Stroke(width = 3.5f))
                drawCircle(color = HighwayAmber, radius = 7f, center = center)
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
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(if (pressed) QuetzalCyan.copy(alpha = 0.92f) else CockpitPanel)
            .border(if (pressed) 2.5.dp else 1.5.dp, if (pressed) Color.White else GlassBorder, CircleShape)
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
            tint = if (pressed) Color(0xFF061519) else TextPrimary,
            modifier = Modifier.size(40.dp)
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
    val accent = if (isThrottle) RouteEmerald else SignalCrimson
    val height = if (isThrottle) 128.dp else 94.dp
    val width = if (isThrottle) 62.dp else 72.dp

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(accent.copy(alpha = 0.88f), accent.copy(alpha = 0.45f))
                    else listOf(Color(0xDD1E2A38), Color(0xDD0F1722))
                )
            )
            .border(2.dp, if (pressed) accent else GlassBorder, RoundedCornerShape(14.dp))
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
            repeat(if (isThrottle) 4 else 3) {
                Box(
                    modifier = Modifier
                        .width(width - 22.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (pressed) Color.White.copy(alpha = 0.85f) else accent.copy(alpha = 0.55f))
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) Color.White else TextSecondary,
                fontWeight = FontWeight.Bold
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
            drawCircle(color = QuetzalCyan.copy(alpha = 0.16f), radius = travel + size.minDimension * 0.10f, center = c)
            val knob = Offset(c.x + knobFrac.x * travel, c.y + knobFrac.y * travel)
            val knobR = size.minDimension * 0.17f
            drawCircle(color = QuetzalCyan, radius = knobR, center = knob)
            drawCircle(color = Color.White.copy(alpha = 0.72f), radius = knobR * 0.46f, center = knob)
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
            .size(width = 164.dp, height = 114.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD90B141E))
            .border(1.5.dp, QuetzalCyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(5.dp)
            .testTag("gps_minimap")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Map expanded world coords [-590..550] x [-380..530] into minimap
            fun toMap(wx: Float, wz: Float): Offset {
                val u = ((wx + 590f) / 1140f).coerceIn(0f, 1f)
                val v = ((wz + 380f) / 910f).coerceIn(0f, 1f)
                return Offset(u * size.width, v * size.height)
            }

            // Lake Atitlán water blot
            val lTop = toMap(-525f, 0f)
            val lBot = toMap(-335f, 240f)
            drawRect(
                color = Color(0x88189AB4),
                topLeft = lTop,
                size = Size(lBot.x - lTop.x, lBot.y - lTop.y)
            )

            // Base Central de Buses yard rectangle
            val dTop = toMap(84f, -78f)
            val dBot = toMap(176f, -7f)
            drawRect(
                color = RouteEmerald.copy(alpha = 0.72f),
                topLeft = dTop,
                size = Size((dBot.x - dTop.x).coerceAtLeast(6f), (dBot.y - dTop.y).coerceAtLeast(5f))
            )

            // Roads
            for (r in roads) {
                drawLine(
                    color = if (r.isCobble) HighwayAmber.copy(alpha = 0.85f) else Color(0xFF6B8096),
                    start = toMap(r.x1, r.z1),
                    end = toMap(r.x2, r.z2),
                    strokeWidth = if (r.width >= 13f) 4.4f else 2.9f,
                    cap = StrokeCap.Round
                )
            }

            // GPS straight guide line
            if (hud.gpsTargetX != null && hud.gpsTargetZ != null) {
                val pBus = toMap(hud.busX, hud.busZ)
                val pDst = toMap(hud.gpsTargetX, hud.gpsTargetZ)
                drawLine(
                    color = QuetzalCyan,
                    start = pBus,
                    end = pDst,
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = RouteEmerald, radius = 6.5f, center = pDst)
            }

            // City pins (emerald for Base Central de Buses)
            for (c in cities) {
                val pt = toMap(c.x, c.z)
                drawCircle(
                    color = if (c.id == "base_buses") RouteEmerald else HighwayAmber,
                    radius = if (c.id == "base_buses") 4.2f else 3.2f,
                    center = pt
                )
            }

            // Player directional chevron
            val px = if (hud.playerMode.name == "DRIVING") hud.busX else hud.playerX
            val pz = if (hud.playerMode.name == "DRIVING") hud.busZ else hud.playerZ
            val pCenter = toMap(px, pz)
            val hdgDeg = (hud.busHeadingRad * 180f / PI.toFloat())
            rotate(degrees = 180f - hdgDeg, pivot = pCenter) {
                val arrow = Path().apply {
                    moveTo(pCenter.x, pCenter.y - 8f)
                    lineTo(pCenter.x + 6f, pCenter.y + 6f)
                    lineTo(pCenter.x, pCenter.y + 3f)
                    lineTo(pCenter.x - 6f, pCenter.y + 6f)
                    close()
                }
                drawPath(arrow, color = Color.White)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color(0x990A121C), RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (hud.gpsTargetLabel.isNotBlank()) "GPS: ${hud.gpsDistanceM.toInt()} m" else hud.nearestCityName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 74.dp, height = 104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC0D1824))
            .border(2.dp, Color(0xFF475569), RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Sky top + road receding bottom
            val horizon = size.height * 0.42f
            val isNight = hud.timeOfDay < 6.4f || hud.timeOfDay > 18.2f
            drawRect(
                color = if (isNight) Color(0xFF0A1628) else Color(0xFF2B6CB0),
                size = Size(size.width, horizon)
            )
            drawRect(
                color = Color(0xFF26303B),
                topLeft = Offset(0f, horizon),
                size = Size(size.width, size.height - horizon)
            )
            val laneX = if (isLeft) size.width * 0.65f else size.width * 0.35f
            drawLine(
                color = HighwayAmber.copy(alpha = 0.7f),
                start = Offset(size.width * 0.5f, horizon),
                end = Offset(laneX, size.height),
                strokeWidth = 2.5f
            )
            // Bus flank silhouette on inner edge
            val flankX = if (isLeft) size.width - 10f else 0f
            drawRect(
                color = Color(0xFF18C5B8),
                topLeft = Offset(flankX, horizon - 12f),
                size = Size(10f, size.height - horizon + 12f)
            )
        }
        val blink = (if (isLeft) hud.leftSignal else hud.rightSignal || hud.hazardsOn) && hud.signalBlinkOn
        if (blink) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(HighwayAmber)
            )
        }
        Text(
            text = if (isLeft) "IZQ" else "DER",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = TextSecondary,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
