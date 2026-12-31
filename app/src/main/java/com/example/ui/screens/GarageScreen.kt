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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OwnedBusEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.BusSpec
import com.example.data.model.GUATEMALAN_LIVERIES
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
    "#F4EDD0", "#C8102E", "#18C5B8", "#0284C7", "#F59E0B", "#DC2626",
    "#22C55E", "#FACC15", "#1E293B", "#E2E8F0", "#7C3AED", "#0F766E"
)

@Composable
fun GarageScreen(
    buses: List<BusSpec>,
    ownedBuses: List<OwnedBusEntity>,
    profile: PlayerProfileEntity,
    selectedBusId: String,
    gtLiveryId: String,
    gtRackEnabled: Boolean = true,
    gtExhaustEnabled: Boolean = true,
    gtBullbarEnabled: Boolean = true,
    gtNeonEnabled: Boolean = true,
    onSelectBus: (String) -> Unit,
    onPurchaseOrEquip: (BusSpec) -> Unit,
    onCustomize: (String, String, String, InteriorTheme) -> Unit,
    onSelectGtLivery: (String) -> Unit,
    onToggleGtPart: (String) -> Unit = {},
    onUpgrade: (String, Boolean) -> Unit,
    engineView: Boolean = false,
    onToggleEngineView: () -> Unit = {},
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
            val selectedPrimary = parseHexColor(owned?.primaryColorHex ?: selected.defaultPrimaryColor, QuetzalCyan)
            val selectedAccent = parseHexColor(owned?.accentColorHex ?: selected.defaultAccentColor, HighwayAmber)
            val effectiveSpeedKmh = if (owned != null) {
                (selected.maxSpeedKmh * (1f + (owned.engineLevel - 1) * 0.08f)).toInt()
            } else {
                selected.maxSpeedKmh
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CockpitPanel)
                        .border(1.dp, QuetzalCyan.copy(alpha = 0.35f), CircleShape)
                        .testTag("garage_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("GARAJE 3D", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(HighwayAmber.copy(alpha = 0.16f))
                                .border(1.dp, HighwayAmber.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = HighwayAmber, modifier = Modifier.size(13.dp))
                            Text("Q${profile.credits}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = HighwayAmber)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(QuetzalCyan.copy(alpha = 0.14f))
                                .border(1.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(13.dp))
                            Text("${ownedBuses.size}/${buses.size} flota", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = QuetzalCyan)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (engineView) HighwayAmber.copy(alpha = 0.28f) else CockpitPanel)
                        .border(1.5.dp, if (engineView) HighwayAmber else QuetzalCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .clickable(onClick = onToggleEngineView)
                        .padding(horizontal = 12.dp)
                        .testTag("garage_engine_view_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = if (engineView) "Ver autobús" else "Ver motor 3D diésel",
                        tint = if (engineView) HighwayAmber else QuetzalCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (engineView) "VER BUS" else "MOTOR 3D",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (engineView) HighwayAmber else QuetzalCyan
                    )
                }
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(CockpitPanel, Color(0xF2081018))))
                    .border(1.2.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Live paint livery accent strip reflecting selected/customized bus colors
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(selectedPrimary, selectedAccent, selectedPrimary.copy(alpha = 0.4f))))
                )
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(selectedPrimary)
                                .border(1.5.dp, selectedAccent, CircleShape)
                        )
                        Text(
                            text = selected.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = QuetzalCyan.copy(alpha = 0.18f),
                            modifier = Modifier.border(1.dp, QuetzalCyan.copy(alpha = 0.42f), RoundedCornerShape(6.dp))
                        ) {
                            Text(selected.category, style = MaterialTheme.typography.labelSmall, color = QuetzalCyan, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        if (owned != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = HighwayAmber.copy(alpha = 0.16f),
                                modifier = Modifier.border(1.dp, HighwayAmber.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            ) {
                                Text("M${owned.engineLevel} • F${owned.brakeLevel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = HighwayAmber, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(selected.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBar("Velocidad", "$effectiveSpeedKmh km/h", (effectiveSpeedKmh / 160f).coerceIn(0.15f, 1f), QuetzalCyan, Modifier.weight(1f))
                        StatBar("Asientos", "${selected.seats}", (selected.seats / 72f).coerceIn(0.15f, 1f), RouteEmerald, Modifier.weight(1f))
                        StatBar("Tanque", "${selected.fuelTankL.toInt()} L", (selected.fuelTankL / 420f).coerceIn(0.15f, 1f), HighwayAmber, Modifier.weight(1f))
                    }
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
                .background(Brush.verticalGradient(listOf(Color(0xF0101D2B), CockpitPanel)))
                .border(1.dp, QuetzalCyan.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Brush.horizontalGradient(listOf(QuetzalCyan, HighwayAmber.copy(alpha = 0.7f), Color.Transparent)))
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GarageTab("Flota", Icons.Default.DirectionsBus, tab == 0, { tab = 0 }, Modifier.weight(1f).testTag("garage_tab_fleet"))
                GarageTab("Pintura", Icons.Default.Palette, tab == 1, { tab = 1 }, Modifier.weight(1f).testTag("garage_tab_paint"))
                GarageTab("Mejoras", Icons.Default.Build, tab == 2, { tab = 2 }, Modifier.weight(1f).testTag("garage_tab_upgrades"))
            }

            when (tab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(buses, key = { it.id }) { bus ->
                            val ownedEntry = ownedBuses.firstOrNull { it.busId == bus.id }
                            val isOwned = ownedEntry != null
                            val isSel = bus.id == selected.id
                            val activeHere = profile.activeBusId == bus.id
                            val primarySwatch = parseHexColor(ownedEntry?.primaryColorHex ?: bus.defaultPrimaryColor, QuetzalCyan)
                            val accentSwatch = parseHexColor(ownedEntry?.accentColorHex ?: bus.defaultAccentColor, HighwayAmber)
                            val statusColor = when {
                                activeHere -> RouteEmerald
                                isOwned -> QuetzalCyan
                                else -> HighwayAmber
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSel) Brush.horizontalGradient(listOf(QuetzalCyan.copy(alpha = 0.24f), CockpitCard))
                                        else Brush.horizontalGradient(listOf(CockpitCard, Color(0xFF0C1722)))
                                    )
                                    .border(
                                        1.2.dp,
                                        when {
                                            isSel -> QuetzalCyan
                                            activeHere -> RouteEmerald.copy(alpha = 0.48f)
                                            else -> GlassBorder.copy(alpha = 0.45f)
                                        },
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectBus(bus.id) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("garage_bus_${bus.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(primarySwatch)
                                        .border(2.5.dp, accentSwatch, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bus.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = if (isSel || activeHere) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (!isOwned && bus.unlockLevel > profile.level) {
                                        "${bus.category} • ${bus.seats} asientos • Nvl ${bus.unlockLevel}"
                                    } else {
                                        "${bus.category} • ${bus.seats} asientos • ${bus.maxSpeedKmh} km/h"
                                    }
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusColor.copy(alpha = 0.17f),
                                    modifier = Modifier.border(1.dp, statusColor.copy(alpha = 0.50f), RoundedCornerShape(50))
                                ) {
                                    Text(
                                        text = when {
                                            activeHere -> "ACTIVO"
                                            isOwned -> "EN GARAJE"
                                            else -> "Q${bus.price}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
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
                        val currentTheme = runCatching { InteriorTheme.valueOf(owned.interiorTheme) }.getOrDefault(InteriorTheme.CLASSIC)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CockpitCard)
                                    .border(1.dp, GlassBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Vista previa de librea", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(parseHexColor(owned.primaryColorHex, QuetzalCyan))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(parseHexColor(owned.accentColorHex, HighwayAmber))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    )
                                }
                            }
                            if (selected.bodyStyle == "CHICKEN" || selected.id == "chicken_quetzal") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("LIBREAS DE GUATEMALA (${GUATEMALAN_LIVERIES.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = HighwayAmber)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = QuetzalCyan.copy(alpha = 0.16f),
                                        modifier = Modifier.border(1.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    ) {
                                        Text("KIT CHROME GT PRO", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    GUATEMALAN_LIVERIES.chunked(2).forEach { pair ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            pair.forEach { preset ->
                                                val isSel = preset.id == gtLiveryId
                                                val pCol = parseHexColor(preset.primaryHex, QuetzalCyan)
                                                val aCol = parseHexColor(preset.accentHex, HighwayAmber)
                                                val sCol = parseHexColor(preset.stripeHex, Color.White)
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isSel) QuetzalCyan.copy(alpha = 0.18f) else CockpitCard)
                                                        .border(
                                                            if (isSel) 1.6.dp else 1.dp,
                                                            if (isSel) QuetzalCyan else GlassBorder.copy(alpha = 0.65f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable { onSelectGtLivery(preset.id) }
                                                        .testTag("gt_livery_${preset.id}")
                                                ) {
                                                    // Authentic tri-stripe livery preview bar
                                                    Row(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                                                        Box(Modifier.weight(1.4f).fillMaxHeight().background(pCol))
                                                        Box(Modifier.weight(1f).fillMaxHeight().background(aCol))
                                                        Box(Modifier.weight(0.6f).fillMaxHeight().background(sCol))
                                                    }
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = preset.shortName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSel) QuetzalCyan else TextPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (isSel) {
                                                                Icon(Icons.Default.CheckCircle, contentDescription = "Activa", tint = RouteEmerald, modifier = Modifier.size(14.dp))
                                                            }
                                                        }
                                                        Text(
                                                            text = "${preset.route} • ${preset.plateText}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text("PIEZAS 3D GT (TUNING)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = QuetzalCyan)
                                val modParts = listOf(
                                    Triple("rack", "Parrilla Techo", gtRackEnabled),
                                    Triple("exhaust", "Doble Escape", gtExhaustEnabled),
                                    Triple("bullbar", "Mataburros + Luz", gtBullbarEnabled),
                                    Triple("neon", "Neón LED Noct.", gtNeonEnabled)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    modParts.chunked(2).forEach { pair ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            pair.forEach { (partKey, label, enabled) ->
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (enabled) RouteEmerald.copy(alpha = 0.16f) else CockpitCard)
                                                        .border(
                                                            if (enabled) 1.4.dp else 1.dp,
                                                            if (enabled) RouteEmerald else GlassBorder.copy(alpha = 0.6f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable { onToggleGtPart(partKey) }
                                                        .padding(horizontal = 10.dp)
                                                        .testTag("gt_mod_$partKey"),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (enabled) TextPrimary else TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (enabled) RouteEmerald.copy(alpha = 0.25f) else Color(0x28FFFFFF)
                                                    ) {
                                                        Text(
                                                            text = if (enabled) "ON" else "OFF",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (enabled) RouteEmerald else TextSecondary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Text("COLOR PRINCIPAL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(
                                selectedHex = owned.primaryColorHex,
                                onPick = { onCustomize(owned.busId, it, owned.accentColorHex, currentTheme) }
                            )
                            Text("FRANJA SECUNDARIA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(
                                selectedHex = owned.accentColorHex,
                                onPick = { onCustomize(owned.busId, owned.primaryColorHex, it, currentTheme) }
                            )
                            Text("TAPICERÍA E INTERIOR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InteriorTheme.entries.forEach { t ->
                                    val sel = owned.interiorTheme == t.name
                                    val themeDot = Color(t.seatHex)
                                    val themeRing = Color(t.trimHex)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (sel) Brush.horizontalGradient(listOf(QuetzalCyan, Color(0xFF0EA5B7)))
                                                else Brush.verticalGradient(listOf(CockpitCard, Color(0xFF0D1824)))
                                            )
                                            .border(1.2.dp, if (sel) Color.White.copy(alpha = 0.65f) else GlassBorder, RoundedCornerShape(10.dp))
                                            .clickable { onCustomize(owned.busId, owned.primaryColorHex, owned.accentColorHex, t) }
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(themeDot)
                                                .border(1.dp, if (sel) Color(0xFF061519) else themeRing, CircleShape)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = t.label.split(" ").first(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) Color(0xFF061519) else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        PAINT_SWATCHES.chunked(6).forEach { rowSwatches ->
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                rowSwatches.forEach { hex ->
                    val col = parseHexColor(hex, QuetzalCyan)
                    val sel = hex.equals(selectedHex, ignoreCase = true)
                    val checkTint = if (col.luminance() > 0.52f) Color(0xFF08121B) else Color.White
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else GlassBorder, CircleShape)
                            .clickable { onPick(hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) Icon(Icons.Default.Check, contentDescription = "Seleccionado", tint = checkTint, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(title: String, desc: String, level: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onUpgrade: () -> Unit) {
    val cost = 1200 * level
    val isMax = level >= 3
    val badgeColor = if (isMax) RouteEmerald else QuetzalCyan
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(CockpitCard, Color(0xFF0D1A26))))
            .border(1.dp, badgeColor.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(HighwayAmber.copy(alpha = 0.16f))
                        .border(1.dp, HighwayAmber.copy(alpha = 0.42f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = HighwayAmber, modifier = Modifier.size(18.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.16f),
                modifier = Modifier.border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isMax) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RouteEmerald, modifier = Modifier.size(13.dp))
                    }
                    Text(if (isMax) "MÁX" else "Nvl $level / 3", style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (step in 1..3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (step <= level) {
                                Brush.horizontalGradient(
                                    if (isMax) listOf(RouteEmerald, QuetzalCyan) else listOf(QuetzalCyan, Color(0xFF0EA5B7))
                                )
                            } else {
                                Brush.horizontalGradient(listOf(Color(0x28FFFFFF), Color(0x20FFFFFF)))
                            }
                        )
                )
            }
        }
        Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Button(
            onClick = onUpgrade,
            enabled = !isMax,
            colors = ButtonDefaults.buttonColors(
                containerColor = HighwayAmber,
                contentColor = Color(0xFF1F1100),
                disabledContainerColor = RouteEmerald.copy(alpha = 0.18f),
                disabledContentColor = RouteEmerald
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .border(
                    1.dp,
                    if (isMax) RouteEmerald.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.35f),
                    RoundedCornerShape(50)
                )
        ) {
            Text(if (isMax) "NIVEL MÁXIMO INSTALADO" else "MEJORAR • Q$cost", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.65f), accent)))
            )
        }
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}
