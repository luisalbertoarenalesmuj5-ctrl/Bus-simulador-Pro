package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OwnedBusEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.BusSpec
import com.example.data.model.InteriorTheme
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val PAINT_SWATCHES = listOf(
    "#18C5B8", "#0284C7", "#F59E0B", "#DC2626", "#22C55E",
    "#FACC15", "#1E293B", "#E2E8F0", "#7C3AED", "#0F766E"
)

@Composable
fun GarageScreen(
    buses: List<BusSpec>,
    ownedBuses: List<OwnedBusEntity>,
    profile: PlayerProfileEntity,
    selectedBusId: String,
    onSelectBus: (String) -> Unit,
    onPurchaseOrEquip: (BusSpec) -> Unit,
    onCustomize: (String, String, String, InteriorTheme) -> Unit,
    onUpgrade: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) } // 0=Flota, 1=Pintura/Interior, 2=Mejoras
    val selected = buses.firstOrNull { it.id == selectedBusId } ?: buses.first()
    val owned = ownedBuses.firstOrNull { it.busId == selected.id }
    val isActive = profile.activeBusId == selected.id

    // Transparent left showroom so live 3D GL turntable shines cleanly!
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.50f to Color(0x55080E15),
                    0.56f to Color(0xEE0B121B),
                    1.0f to Color(0xF60B121B)
                )
            )
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Side: Header & floating bus badge above live 3D turntable
        Column(
            modifier = Modifier
                .weight(1.0f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CockpitPanel)
                        .testTag("garage_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Column {
                    Text("GARAJE 3D", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Q${profile.credits} disponibles  •  ${ownedBuses.size}/${buses.size} unidades", style = MaterialTheme.typography.labelSmall, color = HighwayAmber)
                }
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(CockpitPanel, Color(0xF0081018))))
                    .border(1.2.dp, QuetzalCyan.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(selected.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(6.dp), color = QuetzalCyan.copy(alpha = 0.22f)) {
                        Text(selected.category, style = MaterialTheme.typography.labelSmall, color = QuetzalCyan, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    if (owned != null) {
                        Surface(shape = RoundedCornerShape(6.dp), color = HighwayAmber.copy(alpha = 0.18f)) {
                            Text("M${owned.engineLevel} • F${owned.brakeLevel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = HighwayAmber, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                Text(selected.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBar("Velocidad", "${selected.maxSpeedKmh} km/h", (selected.maxSpeedKmh / 140f).coerceIn(0.15f, 1f), QuetzalCyan, Modifier.weight(1f))
                    StatBar("Asientos", "${selected.seats}", (selected.seats / 72f).coerceIn(0.15f, 1f), RouteEmerald, Modifier.weight(1f))
                    StatBar("Tanque", "${selected.fuelTankL.toInt()} L", (selected.fuelTankL / 420f).coerceIn(0.15f, 1f), HighwayAmber, Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        // Right Side: Tabbed Garage Manager
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .background(CockpitPanel)
                .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GarageTab("Flota", Icons.Default.DirectionsBus, tab == 0, { tab = 0 }, Modifier.weight(1f))
                GarageTab("Pintura", Icons.Default.Palette, tab == 1, { tab = 1 }, Modifier.weight(1f))
                GarageTab("Mejoras", Icons.Default.Build, tab == 2, { tab = 2 }, Modifier.weight(1f))
            }

            when (tab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(buses, key = { it.id }) { bus ->
                            val isOwned = ownedBuses.any { it.busId == bus.id }
                            val isSel = bus.id == selected.id
                            val activeHere = profile.activeBusId == bus.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) QuetzalCyan.copy(alpha = 0.20f) else CockpitCard)
                                    .border(1.2.dp, if (isSel) QuetzalCyan else if (activeHere) RouteEmerald.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { onSelectBus(bus.id) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("garage_bus_${bus.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bus.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${bus.category} • ${bus.seats} asientos • ${bus.maxSpeedKmh} km/h", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when {
                                        activeHere -> RouteEmerald.copy(alpha = 0.2f)
                                        isOwned -> QuetzalCyan.copy(alpha = 0.16f)
                                        else -> HighwayAmber.copy(alpha = 0.18f)
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            activeHere -> "ACTIVO"
                                            isOwned -> "EN GARAJE"
                                            else -> "Q${bus.price}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (activeHere) RouteEmerald else if (isOwned) QuetzalCyan else HighwayAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onPurchaseOrEquip(selected) },
                        enabled = !isActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (owned != null) QuetzalCyan else HighwayAmber,
                            contentColor = Color(0xFF061519)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, if (!isActive) Color.White.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(50))
                            .testTag("garage_action_button")
                    ) {
                        Text(
                            text = when {
                                isActive -> "AUTOBÚS EQUIPADO"
                                owned != null -> "EQUIPAR ${selected.name.uppercase()}"
                                else -> "COMPRAR POR Q${selected.price}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                1 -> {
                    if (owned == null) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Compra este autobús para personalizar su pintura e interior.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("COLOR PRINCIPAL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(
                                selectedHex = owned.primaryColorHex,
                                onPick = { onCustomize(owned.busId, it, owned.accentColorHex, runCatching { InteriorTheme.valueOf(owned.interiorTheme) }.getOrDefault(InteriorTheme.CLASSIC)) }
                            )
                            Text("FRANJA SECUNDARIA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(
                                selectedHex = owned.accentColorHex,
                                onPick = { onCustomize(owned.busId, owned.primaryColorHex, it, runCatching { InteriorTheme.valueOf(owned.interiorTheme) }.getOrDefault(InteriorTheme.CLASSIC)) }
                            )
                            Text("TAPICERÍA E INTERIOR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InteriorTheme.entries.forEach { t ->
                                    val sel = owned.interiorTheme == t.name
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) QuetzalCyan else CockpitCard)
                                            .border(1.dp, if (sel) Color.White.copy(alpha = 0.6f) else GlassBorder, RoundedCornerShape(10.dp))
                                            .clickable { onCustomize(owned.busId, owned.primaryColorHex, owned.accentColorHex, t) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = t.label.split(" ").first(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) Color(0xFF061519) else TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (owned == null) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Adquiere esta unidad para instalar mejoras mecánicas.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            UpgradeCard(
                                title = "Motor Diésel Turbo",
                                desc = "+12% aceleración y +8% velocidad máxima",
                                level = owned.engineLevel,
                                icon = Icons.Default.Speed,
                                onUpgrade = { onUpgrade(owned.busId, true) }
                            )
                            UpgradeCard(
                                title = "Frenos Neumáticos ABS",
                                desc = "+14% potencia de frenado y estabilidad",
                                level = owned.brakeLevel,
                                icon = Icons.Default.Build,
                                onUpgrade = { onUpgrade(owned.busId, false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GarageTab(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(QuetzalCyan, Color(0xFF0EA5B7)))
                else Brush.verticalGradient(listOf(CockpitCard, Color(0xFF0E1A26)))
            )
            .border(1.2.dp, if (selected) Color.White.copy(alpha = 0.65f) else GlassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) Color(0xFF041418) else TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) Color(0xFF041418) else TextPrimary)
    }
}

@Composable
private fun ColorSwatchRow(selectedHex: String, onPick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        PAINT_SWATCHES.take(8).forEach { hex ->
            val col = Color(android.graphics.Color.parseColor(hex))
            val sel = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(col)
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else GlassBorder, CircleShape)
                    .clickable { onPick(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (sel) Icon(Icons.Default.Check, contentDescription = "Seleccionado", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun UpgradeCard(title: String, desc: String, level: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onUpgrade: () -> Unit) {
    val cost = 1200 * level
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(CockpitCard, Color(0xFF0D1A26))))
            .border(1.dp, QuetzalCyan.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = HighwayAmber, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text("Nvl $level / 3", style = MaterialTheme.typography.labelMedium, color = QuetzalCyan, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (step in 1..3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (step <= level) QuetzalCyan else Color(0x33FFFFFF))
                )
            }
        }
        Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Button(
            onClick = onUpgrade,
            enabled = level < 3,
            colors = ButtonDefaults.buttonColors(containerColor = HighwayAmber, contentColor = Color(0xFF1F1100)),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (level >= 3) "NIVEL MÁXIMO" else "MEJORAR • Q$cost", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatBar(label: String, value: String, ratio: Float, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x28FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
        }
    }
}
