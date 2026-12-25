package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
            .background(VolcanicBg)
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
                    modifier = Modifier.clip(CircleShape).background(CockpitPanel).testTag("map_back_button")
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
                    .background(Color(0xFF0A1D2C))
                    .border(1.5.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                    .background(CockpitPanel)
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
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
                                    .background(if (sel) QuetzalCyan.copy(alpha = 0.2f) else CockpitCard)
                                    .border(1.dp, if (st.playable) RouteEmerald.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(10.dp))
                                    .clickable { selectedStage = st }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text(st.continent, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (st.playable) {
                                    Text("ACTIVA", style = MaterialTheme.typography.labelSmall, color = RouteEmerald, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.Lock, contentDescription = "Próximamente", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = CockpitCard, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(selectedStage.countries.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = HighwayAmber)
                            Text(selectedStage.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = { showWorldView = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedStage.playable) RouteEmerald else QuetzalCyan,
                            contentColor = Color(0xFF05180E)
                        ),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_guatemala_map_button")
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (selectedStage.playable) "EXPLORAR GUATEMALA" else "VER ETAPA 1 ACTIVA", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cities, key = { it.id }) { c ->
                            val sel = c.id == selectedCity.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) QuetzalCyan.copy(alpha = 0.22f) else CockpitCard)
                                    .clickable { selectedCity = c }
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(c.region, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = if (c.hasBorderControl) HighwayAmber else QuetzalCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text(selectedCity.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = { onTravelToCity(selectedCity.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = RouteEmerald, contentColor = Color(0xFF041A0C)),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("travel_city_button")
                    ) {
                        Text("VIAJAR A ${selectedCity.shortName.uppercase()}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MapSwitchChip(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (active) Color(0xFF061519) else TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) QuetzalCyan else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

@Composable
private fun WorldContinentsCanvas(
    stages: List<ContinentStage>,
    selected: ContinentStage,
    onSelect: (ContinentStage) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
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
            // North America + Central America
            poly(listOf(0.08f to 0.16f, 0.30f to 0.12f, 0.32f to 0.30f, 0.23f to 0.44f, 0.28f to 0.56f, 0.21f to 0.51f, 0.14f to 0.38f), Color(0xFF1F4E5F))
            // South America
            poly(listOf(0.27f to 0.57f, 0.37f to 0.58f, 0.42f to 0.70f, 0.33f to 0.88f, 0.28f to 0.74f), Color(0xFF1B3A4B))
            // Europe
            poly(listOf(0.46f to 0.18f, 0.60f to 0.16f, 0.62f to 0.30f, 0.47f to 0.32f), Color(0xFF1B3A4B))
            // Africa
            poly(listOf(0.46f to 0.36f, 0.61f to 0.38f, 0.63f to 0.62f, 0.54f to 0.80f, 0.48f to 0.60f, 0.44f to 0.46f), Color(0xFF1B3A4B))
            // Asia
            poly(listOf(0.61f to 0.16f, 0.88f to 0.18f, 0.90f to 0.44f, 0.75f to 0.54f, 0.63f to 0.42f), Color(0xFF1B3A4B))
            // Oceania
            poly(listOf(0.76f to 0.66f, 0.89f to 0.65f, 0.91f to 0.78f, 0.78f to 0.79f), Color(0xFF1B3A4B))
            // Antarctica
            poly(listOf(0.18f to 0.89f, 0.86f to 0.89f, 0.88f to 0.96f, 0.16f to 0.96f), Color(0xFF334155))

            // Draw stage pins
            for (st in stages) {
                val c = Offset(st.mapX * w, st.mapY * h)
                val pinCol = if (st.playable) RouteEmerald else HighwayAmber.copy(alpha = 0.75f)
                if (st.stageNumber == selected.stageNumber) {
                    drawCircle(color = pinCol.copy(alpha = 0.3f), radius = 26f, center = c)
                }
                drawCircle(color = pinCol, radius = if (st.playable) 11f else 8f, center = c)
                drawCircle(color = Color.White, radius = 3.5f, center = c)
            }
        }
        // Interactive invisible stage tap overlays + stage tags
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color(0xAA08131E), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("● Etapa 1 Activa (Guatemala)", style = MaterialTheme.typography.labelSmall, color = RouteEmerald)
            Text("● Etapas 2–7 Próximamente", style = MaterialTheme.typography.labelSmall, color = HighwayAmber)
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
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun toMap(wx: Float, wz: Float): Offset {
                val u = ((wx + 590f) / 1140f).coerceIn(0f, 1f)
                val v = ((wz + 380f) / 910f).coerceIn(0f, 1f)
                return Offset(u * size.width, v * size.height)
            }

            // Lake Atitlán
            val lt = toMap(-525f, 0f)
            val lb = toMap(-335f, 240f)
            drawRect(Color(0xFF0E6BA8), topLeft = lt, size = Size(lb.x - lt.x, lb.y - lt.y))

            // Base Central de Buses yard footprint
            val dTop = toMap(84f, -78f)
            val dBot = toMap(176f, -7f)
            drawRect(
                color = RouteEmerald.copy(alpha = 0.55f),
                topLeft = dTop,
                size = Size((dBot.x - dTop.x).coerceAtLeast(10f), (dBot.y - dTop.y).coerceAtLeast(8f))
            )

            // Highway network
            for (r in roads) {
                drawLine(
                    color = if (r.isCobble) HighwayAmber else Color(0xFF64748B),
                    start = toMap(r.x1, r.z1),
                    end = toMap(r.x2, r.z2),
                    strokeWidth = if (r.width >= 13f) 8.5f else 5.8f,
                    cap = StrokeCap.Round
                )
            }

            // City pins
            for (c in cities) {
                val pt = toMap(c.x, c.z)
                val isSel = c.id == selectedCity.id
                if (isSel) drawCircle(QuetzalCyan.copy(alpha = 0.3f), radius = 24f, center = pt)
                val pinColor = when {
                    c.id == "base_buses" -> RouteEmerald
                    c.hasBorderControl -> HighwayAmber
                    isSel -> RouteEmerald
                    else -> QuetzalCyan
                }
                drawCircle(pinColor, radius = if (c.id == "base_buses") 11.5f else 9.5f, center = pt)
                drawCircle(Color.White, radius = 3.5f, center = pt)
            }
        }
        LazyRow(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(Color(0xAA08131E), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(cities, key = { it.id }) { c ->
                Text(
                    text = c.shortName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (c.id == selectedCity.id) RouteEmerald else TextSecondary,
                    modifier = Modifier.clickable { onSelectCity(c) }
                )
            }
        }
    }
}
