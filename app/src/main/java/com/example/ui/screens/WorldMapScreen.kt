package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import com.example.data.model.CityDef
import com.example.data.model.ContinentStage
import com.example.engine.world.RoadSeg
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VolcanicBg

@Composable
fun WorldMapScreen(
    stages: List<ContinentStage>,
    cities: List<CityDef>,
    roads: List<RoadSeg>,
    onTravelToCity: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showWorldView by remember { mutableStateOf(true) }
    var selectedStage by remember { mutableStateOf(stages.first()) }
    var selectedCity by remember { mutableStateOf(cities.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF0A1622),
                    0.5f to VolcanicBg,
                    1.0f to Color(0xFF060B11)
                )
            )
            .safeDrawingPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header with World / Guatemala switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CockpitPanel)
                        .border(1.dp, QuetzalCyan.copy(alpha = 0.35f), CircleShape)
                        .testTag("map_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Column {
                    Text(
                        text = if (showWorldView) "MAPA MUNDIAL (7 CONTINENTES)" else "GUATEMALA — ETAPA 1 JUGABLE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (showWorldView) "Solo Etapa 1 (Guatemala) está habilitada; Etapas 2–7 en hoja de ruta" else "Selecciona una ciudad o aduana para viajar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(CockpitCard)
                    .border(1.dp, GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .padding(4.dp)
            ) {
                MapSwitchChip("Mundo", showWorldView) { showWorldView = true }
                MapSwitchChip("Guatemala", !showWorldView) { showWorldView = false }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Stylized Interactive Vector Map Canvas
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            0.0f to Color(0xFF0E2C42),
                            0.7f to Color(0xFF0A1D2C),
                            1.0f to Color(0xFF06111B)
                        )
                    )
                    .border(1.5.dp, QuetzalCyan.copy(alpha = 0.48f), RoundedCornerShape(18.dp))
                    .padding(10.dp)
            ) {
                if (showWorldView) {
                    WorldContinentsCanvas(stages, selectedStage) { selectedStage = it }
                } else {
                    GuatemalaDetailCanvas(roads, cities, selectedCity) { selectedCity = it }
                }
            }

            // Right: Selected Stage / City Info & Action Panel
            Column(
                modifier = Modifier
                    .weight(0.75f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xF0101D2B), CockpitPanel)))
                    .border(1.dp, QuetzalCyan.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Brush.horizontalGradient(listOf(RouteEmerald, QuetzalCyan, Color.Transparent)))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                if (showWorldView) {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(stages, key = { it.stageNumber }) { st ->
                            val sel = st.stageNumber == selectedStage.stageNumber
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (sel) Brush.horizontalGradient(listOf(QuetzalCyan.copy(alpha = 0.24f), CockpitCard))
                                        else Brush.horizontalGradient(listOf(CockpitCard, Color(0xFF0C1722)))
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            st.playable -> RouteEmerald.copy(alpha = 0.65f)
                                            sel -> QuetzalCyan.copy(alpha = 0.72f)
                                            else -> GlassBorder.copy(alpha = 0.4f)
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedStage = st }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = if (sel || st.playable) FontWeight.Bold else FontWeight.Medium)
                                    Text(st.continent, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (st.playable) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = RouteEmerald.copy(alpha = 0.16f),
                                        modifier = Modifier.border(1.dp, RouteEmerald.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    ) {
                                        Text("ACTIVA", style = MaterialTheme.typography.labelSmall, color = RouteEmerald, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                    }
                                } else {
                                    Icon(Icons.Default.Lock, contentDescription = "Próximamente", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CockpitCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GlassBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(selectedStage.countries.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = HighwayAmber, fontWeight = FontWeight.SemiBold)
                            Text(selectedStage.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = { showWorldView = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedStage.playable) RouteEmerald else QuetzalCyan,
                            contentColor = Color(0xFF05180E)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .testTag("open_guatemala_map_button")
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (selectedStage.playable) "EXPLORAR GUATEMALA" else "VER ETAPA 1 ACTIVA", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cities, key = { it.id }) { c ->
                            val sel = c.id == selectedCity.id
                            val badgeColor = when {
                                c.id == "base_buses" -> RouteEmerald
                                c.hasBorderControl -> HighwayAmber
                                else -> QuetzalCyan
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (sel) Brush.horizontalGradient(listOf(badgeColor.copy(alpha = 0.22f), CockpitCard))
                                        else Brush.horizontalGradient(listOf(CockpitCard, Color(0xFF0C1722)))
                                    )
                                    .border(
                                        1.dp,
                                        if (sel) badgeColor else GlassBorder.copy(alpha = 0.4f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedCity = c }
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                                    Text(c.region, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (c.id == "base_buses" || c.hasBorderControl) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = badgeColor.copy(alpha = 0.16f),
                                            modifier = Modifier.border(1.dp, badgeColor.copy(alpha = 0.48f), RoundedCornerShape(50))
                                        ) {
                                            Text(
                                                text = if (c.id == "base_buses") "BASE" else "ADUANA",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CockpitCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GlassBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(selectedCity.region.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (selectedCity.hasBorderControl) HighwayAmber else QuetzalCyan, fontWeight = FontWeight.Bold)
                            Text(selectedCity.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = { onTravelToCity(selectedCity.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = RouteEmerald, contentColor = Color(0xFF041A0C)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .testTag("travel_city_button")
                    ) {
                        Text("VIAJAR A ${selectedCity.shortName.uppercase()}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MapSwitchChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (active) QuetzalCyan else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) Color(0xFF061519) else TextSecondary
        )
    }
}

private fun DrawScope.drawCompassRose(center: Offset, radius: Float) {
    drawCircle(Color(0xAA061420), radius = radius + 6f, center = center)
    drawCircle(QuetzalCyan.copy(alpha = 0.55f), radius = radius + 6f, center = center, style = Stroke(width = 1.6f))
    // Cardinal ticks
    drawLine(Color(0x66FFFFFF), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 1.4f)
    drawLine(Color(0x66FFFFFF), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 1.4f)
    // North red/cyan needle triangle
    val north = Path().apply {
        moveTo(center.x, center.y - radius * 0.92f)
        lineTo(center.x - radius * 0.28f, center.y)
        lineTo(center.x + radius * 0.28f, center.y)
        close()
    }
    val south = Path().apply {
        moveTo(center.x, center.y + radius * 0.92f)
        lineTo(center.x - radius * 0.28f, center.y)
        lineTo(center.x + radius * 0.28f, center.y)
        close()
    }
    drawPath(north, HighwayAmber)
    drawPath(south, Color(0xAA94A3B8))
    drawCircle(Color.White, radius = 2.6f, center = center)
}

@Composable
private fun WorldContinentsCanvas(
    stages: List<ContinentStage>,
    selected: ContinentStage,
    onSelect: (ContinentStage) -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "world_map_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_pulse"
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(stages) {
                    detectTapGestures { tap ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val nearest = stages.minByOrNull { st ->
                            hypot(st.mapX * w - tap.x, st.mapY * h - tap.y)
                        }
                        if (nearest != null && hypot(nearest.mapX * w - tap.x, nearest.mapY * h - tap.y) < 76f) {
                            onSelect(nearest)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // Subtle lat/lon graticule lines
            for (i in 1..5) {
                drawLine(Color(0x1E5EEAD4), Offset(0f, h * i / 6f), Offset(w, h * i / 6f), 1f)
                drawLine(Color(0x1E5EEAD4), Offset(w * i / 6f, 0f), Offset(w * i / 6f, h), 1f)
            }

            fun poly(pts: List<Pair<Float, Float>>, color: Color) {
                val p = Path()
                pts.forEachIndexed { idx, (px, py) ->
                    if (idx == 0) p.moveTo(px * w, py * h) else p.lineTo(px * w, py * h)
                }
                p.close()
                drawPath(p, color)
                drawPath(p, Color(0x44FFFFFF), style = Stroke(width = 1.5f))
            }

            // Stylized 7 continents
            poly(listOf(0.08f to 0.16f, 0.30f to 0.12f, 0.32f to 0.30f, 0.23f to 0.44f, 0.28f to 0.56f, 0.21f to 0.51f, 0.14f to 0.38f), Color(0xFF1F4E5F))
            poly(listOf(0.27f to 0.57f, 0.37f to 0.58f, 0.42f to 0.70f, 0.33f to 0.88f, 0.28f to 0.74f), Color(0xFF1B3A4B))
            poly(listOf(0.46f to 0.18f, 0.60f to 0.16f, 0.62f to 0.30f, 0.47f to 0.32f), Color(0xFF1B3A4B))
            poly(listOf(0.46f to 0.36f, 0.61f to 0.38f, 0.63f to 0.62f, 0.54f to 0.80f, 0.48f to 0.60f, 0.44f to 0.46f), Color(0xFF1B3A4B))
            poly(listOf(0.61f to 0.16f, 0.88f to 0.18f, 0.90f to 0.44f, 0.75f to 0.54f, 0.63f to 0.42f), Color(0xFF1B3A4B))
            poly(listOf(0.76f to 0.66f, 0.89f to 0.65f, 0.91f to 0.78f, 0.78f to 0.79f), Color(0xFF1B3A4B))
            poly(listOf(0.18f to 0.89f, 0.86f to 0.89f, 0.88f to 0.96f, 0.16f to 0.96f), Color(0xFF334155))

            // Dashed golden roadmap arcs connecting Stage 1 (Guatemala) to global stages
            val originStage = stages.firstOrNull { it.playable }
            if (originStage != null) {
                val p0 = Offset(originStage.mapX * w, originStage.mapY * h)
                val dash = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), -pulse * 32f)
                for (st in stages) {
                    if (st.stageNumber == originStage.stageNumber) continue
                    val p2 = Offset(st.mapX * w, st.mapY * h)
                    val mid = Offset((p0.x + p2.x) * 0.5f, minOf(p0.y, p2.y) - 42f)
                    val arc = Path().apply {
                        moveTo(p0.x, p0.y)
                        quadraticTo(mid.x, mid.y, p2.x, p2.y)
                    }
                    val isSelectedArc = st.stageNumber == selected.stageNumber
                    val arcColor = if (isSelectedArc) HighwayAmber.copy(alpha = 0.85f) else QuetzalCyan.copy(alpha = 0.25f)
                    drawPath(arc, arcColor, style = Stroke(width = if (isSelectedArc) 2.5f else 1.4f, pathEffect = dash))
                    // Animated telemetry pulse dot traveling along the selected route arc
                    if (isSelectedArc) {
                        val t = pulse
                        val inv = 1f - t
                        val bx = inv * inv * p0.x + 2f * inv * t * mid.x + t * t * p2.x
                        val by = inv * inv * p0.y + 2f * inv * t * mid.y + t * t * p2.y
                        drawCircle(HighwayAmber.copy(alpha = 0.35f), radius = 9f, center = Offset(bx, by))
                        drawCircle(Color.White, radius = 3.2f, center = Offset(bx, by))
                    }
                }
            }

            // Draw animated stage pins
            for (st in stages) {
                val c = Offset(st.mapX * w, st.mapY * h)
                val pinCol = if (st.playable) RouteEmerald else HighwayAmber.copy(alpha = 0.82f)
                if (st.playable) {
                    drawCircle(
                        color = RouteEmerald.copy(alpha = (1f - pulse) * 0.55f),
                        radius = 12f + pulse * 30f,
                        center = c,
                        style = Stroke(width = 2.4f)
                    )
                }
                if (st.stageNumber == selected.stageNumber) {
                    drawCircle(color = pinCol.copy(alpha = 0.28f), radius = 26f, center = c)
                    drawCircle(color = pinCol, radius = 26f, center = c, style = Stroke(width = 1.6f))
                }
                drawCircle(pinCol, radius = if (st.playable) 11.5f else 8.5f, center = c)
                drawCircle(Color.White, radius = 3.6f, center = c)
            }

            drawCompassRose(Offset(w - 38f, 38f), 20f)
        }
        Text(
            text = "N",
            style = MaterialTheme.typography.labelSmall,
            color = HighwayAmber,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 34.dp)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color(0xCC08131E), RoundedCornerShape(10.dp))
                .border(1.dp, GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot("Etapa 1 Activa (Guatemala)", RouteEmerald)
            LegendDot("Etapas 2–7 Próximamente", HighwayAmber)
        }
    }
}

@Composable
private fun GuatemalaDetailCanvas(
    roads: List<RoadSeg>,
    cities: List<CityDef>,
    selectedCity: CityDef,
    onSelectCity: (CityDef) -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "gt_map_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "city_pulse"
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(cities) {
                    detectTapGestures { tap ->
                        fun toMapLocal(wx: Float, wz: Float): Offset {
                            val u = ((wx + 590f) / 1140f).coerceIn(0f, 1f)
                            val v = ((wz + 380f) / 910f).coerceIn(0f, 1f)
                            return Offset(u * size.width, v * size.height)
                        }
                        val nearest = cities.minByOrNull { c ->
                            val p = toMapLocal(c.x, c.z)
                            hypot(p.x - tap.x, p.y - tap.y)
                        }
                        if (nearest != null) {
                            val p = toMapLocal(nearest.x, nearest.z)
                            if (hypot(p.x - tap.x, p.y - tap.y) < 72f) onSelectCity(nearest)
                        }
                    }
                }
        ) {
            fun toMap(wx: Float, wz: Float): Offset {
                val u = ((wx + 590f) / 1140f).coerceIn(0f, 1f)
                val v = ((wz + 380f) / 910f).coerceIn(0f, 1f)
                return Offset(u * size.width, v * size.height)
            }

            // Subtle topographic grid
            for (i in 1..6) {
                drawLine(Color(0x165EEAD4), Offset(0f, size.height * i / 7f), Offset(size.width, size.height * i / 7f), 1f)
                drawLine(Color(0x165EEAD4), Offset(size.width * i / 7f, 0f), Offset(size.width * i / 7f, size.height), 1f)
            }

            // Organic Lake Atitlán oval with bathymetric gradient sheen
            val lt = toMap(-525f, 0f)
            val lb = toMap(-335f, 240f)
            val lakeSize = Size(lb.x - lt.x, lb.y - lt.y)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0E6EA3), Color(0xFF0A4D7C), Color(0xFF072D4B)),
                    center = Offset(lt.x + lakeSize.width * 0.45f, lt.y + lakeSize.height * 0.45f),
                    radius = (lakeSize.width * 0.72f).coerceAtLeast(16f)
                ),
                topLeft = lt,
                size = lakeSize
            )
            drawOval(Color(0x7014B8A6), topLeft = Offset(lt.x + 6f, lt.y + 8f), size = Size((lakeSize.width - 12f).coerceAtLeast(4f), (lakeSize.height - 16f).coerceAtLeast(4f)), style = Stroke(width = 2.0f))

            // Highland volcanic peak silhouettes south of Lake Atitlán & Antigua
            val peaks = listOf(-460f to 275f, -380f to 285f, -65f to 250f)
            for ((px, pz) in peaks) {
                val base = toMap(px, pz)
                val tri = Path().apply {
                    moveTo(base.x, base.y - 14f)
                    lineTo(base.x - 11f, base.y + 6f)
                    lineTo(base.x + 11f, base.y + 6f)
                    close()
                }
                drawPath(tri, Color(0x88384858))
                drawPath(tri, Color(0x88CBD5E1), style = Stroke(width = 1.0f))
                drawCircle(Color(0xCCFB923C), radius = 1.9f, center = Offset(base.x, base.y - 11f))
            }

            // Base Central de Buses yard footprint
            val dTop = toMap(84f, -78f)
            val dBot = toMap(176f, -7f)
            drawRect(
                color = RouteEmerald.copy(alpha = 0.40f),
                topLeft = dTop,
                size = Size((dBot.x - dTop.x).coerceAtLeast(10f), (dBot.y - dTop.y).coerceAtLeast(8f))
            )
            drawRect(
                color = RouteEmerald,
                topLeft = dTop,
                size = Size((dBot.x - dTop.x).coerceAtLeast(10f), (dBot.y - dTop.y).coerceAtLeast(8f)),
                style = Stroke(width = 1.8f)
            )

            // Highway network casing + bright lane fill + dashed center line on major highways
            for (r in roads) {
                val s = toMap(r.x1, r.z1)
                val e = toMap(r.x2, r.z2)
                drawLine(Color(0xCC061018), start = s, end = e, strokeWidth = if (r.width >= 13f) 12.5f else 9.0f, cap = StrokeCap.Round)
            }
            for (r in roads) {
                val s = toMap(r.x1, r.z1)
                val e = toMap(r.x2, r.z2)
                drawLine(
                    color = if (r.isCobble) HighwayAmber else Color(0xFF7B93AB),
                    start = s,
                    end = e,
                    strokeWidth = if (r.width >= 13f) 8.0f else 5.2f,
                    cap = StrokeCap.Round
                )
            }
            val laneDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            for (r in roads) {
                if (!r.isCobble && r.width >= 13f) {
                    val s = toMap(r.x1, r.z1)
                    val e = toMap(r.x2, r.z2)
                    drawLine(
                        color = Color(0x99F8FAFC),
                        start = s,
                        end = e,
                        strokeWidth = 1.4f,
                        cap = StrokeCap.Round,
                        pathEffect = laneDash
                    )
                }
            }

            // City pins with animated selection ring
            for (c in cities) {
                val pt = toMap(c.x, c.z)
                val isSel = c.id == selectedCity.id
                val pinColor = when {
                    c.id == "base_buses" -> RouteEmerald
                    c.hasBorderControl -> HighwayAmber
                    isSel -> RouteEmerald
                    else -> QuetzalCyan
                }
                if (isSel) {
                    drawCircle(pinColor.copy(alpha = (1f - pulse) * 0.65f), radius = 12f + pulse * 26f, center = pt, style = Stroke(width = 2.4f))
                    drawCircle(pinColor.copy(alpha = 0.25f), radius = 20f, center = pt)
                }
                drawCircle(pinColor, radius = if (c.id == "base_buses") 11.5f else 9.5f, center = pt)
                drawCircle(Color.White, radius = 3.5f, center = pt)
            }

            drawCompassRose(Offset(size.width - 36f, 84f), 19f)
        }
        Text(
            text = "N",
            style = MaterialTheme.typography.labelSmall,
            color = HighwayAmber,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 56.dp, end = 32.dp)
        )
        LazyRow(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(Color(0xCC08131E), RoundedCornerShape(10.dp))
                .border(1.dp, GlassBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(cities, key = { it.id }) { c ->
                val sel = c.id == selectedCity.id
                val dotColor = when {
                    c.id == "base_buses" -> RouteEmerald
                    c.hasBorderControl -> HighwayAmber
                    else -> QuetzalCyan
                }
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) dotColor.copy(alpha = 0.20f) else Color.Transparent)
                        .clickable { onSelectCity(c) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                    Text(
                        text = c.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) dotColor else TextSecondary
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color(0xCC08131E), RoundedCornerShape(10.dp))
                .border(1.dp, GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot("Base", RouteEmerald)
            LegendDot("Aduana", HighwayAmber)
            LegendDot("Ciudad", QuetzalCyan)
            LegendDot("Asfalto", Color(0xFF7B93AB))
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
