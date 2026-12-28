package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveMissionState
import com.example.data.model.CameraMode
import com.example.data.model.CityDef
import com.example.data.model.ControlStyle
import com.example.data.model.GameScreen
import com.example.data.model.HudSnapshot
import com.example.data.model.InteractionKind
import com.example.data.model.PlayerMode
import com.example.data.model.SimSettings
import com.example.data.model.WeatherType
import com.example.engine.world.RoadSeg
import com.example.ui.SimViewModel
import com.example.ui.components.ArrowSteeringButtons
import com.example.ui.components.GuatemalaMinimap
import com.example.ui.components.PedalControl
import com.example.ui.components.RearViewMirrorHud
import com.example.ui.components.TouchSteeringWheel
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    credits: Int,
    settings: SimSettings,
    activeMission: ActiveMissionState?,
    isPaused: Boolean,
    roads: List<RoadSeg>,
    cities: List<CityDef>,
    vm: SimViewModel
) {
    var showEnvPanel by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle alternating red/blue top screen wash during active emergency response
        if (hud.emergencyActive) {
            val washColor = if (hud.signalBlinkOn) SignalCrimson else Color(0xFF1D4ED8)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            0.0f to washColor.copy(alpha = 0.28f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Cockpit rear-view mirrors when in Interior camera
        if (hud.playerMode == PlayerMode.DRIVING && hud.cameraMode == CameraMode.COCKPIT && settings.showMirrors) {
            RearViewMirrorHud(
                isLeft = true,
                hud = hud,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(bottom = 110.dp)
            )
            RearViewMirrorHud(
                isLeft = false,
                hud = hud,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(bottom = 110.dp)
            )
        }

        // Top Bar: Minimap / Telemetry / Quick Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Minimap + Mission badge
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (settings.showMinimap && hud.playerMode != PlayerMode.IN_INTERIOR) {
                    GuatemalaMinimap(
                        hud = hud,
                        roads = roads,
                        cities = cities,
                        modifier = Modifier.clickable { vm.navigateTo(GameScreen.WORLD_MAP) }
                    )
                } else if (hud.playerMode == PlayerMode.IN_INTERIOR) {
                    HudPill(
                        icon = Icons.Default.Home,
                        text = hud.interiorName.ifBlank { "Interior" },
                        accent = HighwayAmber
                    )
                }
                if (hud.playerMode != PlayerMode.IN_INTERIOR && hud.nearestCityName.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CockpitPanel)
                            .border(1.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(12.dp))
                        Text(hud.nearestCityName, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (activeMission != null) {
                    val mAccent = if (activeMission.passengersPickedUp) HighwayAmber else RouteEmerald
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CockpitPanel)
                            .border(1.dp, mAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (hud.signalBlinkOn) mAccent else mAccent.copy(alpha = 0.4f))
                        )
                        Icon(Icons.Default.People, contentDescription = null, tint = mAccent, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (activeMission.passengersPickedUp) {
                                "${activeMission.destinationCity.shortName} • ${hud.gpsDistanceM.toInt()} m"
                            } else {
                                "Abordar: ${hud.boardingProgress}/${activeMission.contract.passengers}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Center: Status Banner / Clock / Fuel / Damage / Credits
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xE8131E2B), Color(0xF00B121B))
                            )
                        )
                        .border(1.2.dp, QuetzalCyan.copy(alpha = 0.48f), RoundedCornerShape(50))
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val hr = hud.timeOfDay.toInt()
                    val mn = ((hud.timeOfDay - hr) * 60).toInt()
                    val isNightNow = hud.timeOfDay < 6.4f || hud.timeOfDay > 18.2f
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = if (isNightNow) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = if (isNightNow) Color(0xFF93C5FD) else HighwayAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "%02d:%02d".format(hr, mn),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("•", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = hud.weather.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = QuetzalCyan
                    )
                    Text("•", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "Q$credits",
                        style = MaterialTheme.typography.labelMedium,
                        color = HighwayAmber
                    )
                    if (hud.playerMode == PlayerMode.DRIVING) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.LocalGasStation, contentDescription = "Combustible", tint = if (hud.fuelRatio < 0.25f) SignalCrimson else HighwayAmber, modifier = Modifier.size(13.dp))
                            Text("${(hud.fuelRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        if (hud.passengerCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.testTag("hud_passenger_count")
                            ) {
                                Icon(Icons.Default.People, contentDescription = "Pasajeros a bordo", tint = RouteEmerald, modifier = Modifier.size(13.dp))
                                Text("${hud.passengerCount}", style = MaterialTheme.typography.labelSmall, color = RouteEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (hud.damageRatio > 0.02f) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.Build, contentDescription = "Daño", tint = SignalCrimson, modifier = Modifier.size(13.dp))
                                Text("${(hud.damageRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SignalCrimson)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = hud.statusBanner.isNotBlank(), enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        text = hud.statusBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xE00F1722))
                            .border(1.dp, QuetzalCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                if (hud.checkpointAlert) {
                    Text(
                        text = "CONTROL DE ADUANA • DETENTE E INTERACTÚA",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1A0900),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(HighwayAmber)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                if (hud.emergencyActive) {
                    val emColor = if (hud.signalBlinkOn) SignalCrimson else Color(0xFF1D4ED8)
                    Text(
                        text = hud.emergencyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(emColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("emergency_alert_badge")
                    )
                }
            }

            // Right: Utility buttons (Weather/Time, Camera, Map, Pause)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudIconCircle(
                    icon = Icons.Default.Cloud,
                    desc = "Clima y hora",
                    active = showEnvPanel,
                    accent = QuetzalCyan,
                    onClick = { showEnvPanel = !showEnvPanel },
                    tag = "hud_weather_button"
                )
                if (hud.playerMode == PlayerMode.DRIVING) {
                    HudIconCircle(
                        icon = Icons.Default.Cameraswitch,
                        desc = "Cambiar cámara",
                        active = hud.cameraMode == CameraMode.COCKPIT,
                        accent = HighwayAmber,
                        onClick = { vm.simulation.cycleCamera() },
                        tag = "hud_camera_button"
                    )
                }
                HudIconCircle(
                    icon = Icons.Default.Map,
                    desc = "Mapa",
                    active = false,
                    accent = RouteEmerald,
                    onClick = { vm.navigateTo(GameScreen.WORLD_MAP) },
                    tag = "hud_map_button"
                )
                HudIconCircle(
                    icon = Icons.Default.Pause,
                    desc = "Pausa",
                    active = isPaused,
                    accent = TextPrimary,
                    onClick = { vm.setPaused(true) },
                    tag = "hud_pause_button"
                )
            }
        }

        // Quick Environment Switcher Popover (Weather + Day/Night)
        AnimatedVisibility(
            visible = showEnvPanel,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 54.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(236.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xF2121F2F), CockpitPanel)))
                    .border(1.2.dp, QuetzalCyan.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(QuetzalCyan, HighwayAmber.copy(alpha = 0.65f), Color.Transparent)))
                )
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                Text("CLIMA DINÁMICO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WeatherType.entries.forEach { w ->
                        val sel = hud.weather == w
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) QuetzalCyan else Color(0xFF1E2D3D))
                                .border(
                                    width = if (sel) 1.5.dp else 1.dp,
                                    color = if (sel) Color.White.copy(alpha = 0.72f) else GlassBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { vm.setWeather(w) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = w.label.take(4),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) Color(0xFF061519) else TextPrimary,
                                textAlign = TextAlign.Center,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
                Text("HORA DEL DÍA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("06h" to 6.5f, "12h" to 12f, "17h" to 17.5f, "22h" to 22f).forEach { (lbl, h) ->
                        val activeTime = kotlin.math.abs(hud.timeOfDay - h) < 2.2f || (h == 22f && (hud.timeOfDay >= 20f || hud.timeOfDay < 4.5f))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (activeTime) HighwayAmber else Color(0xFF1E2D3D))
                                .border(
                                    width = if (activeTime) 1.5.dp else 1.dp,
                                    color = if (activeTime) Color.White.copy(alpha = 0.72f) else GlassBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { vm.setTimeOfDay(h) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeTime) Color(0xFF1E1000) else TextPrimary,
                                fontWeight = if (activeTime) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                }
            }
        }

        // Context Action Glowing Pill (Enter Building, Board Bus, Refuel, Repair, Aduana)
        if (hud.prompt.kind != InteractionKind.NONE) {
            Button(
                onClick = { vm.simulation.performContextAction() },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HighwayAmber,
                    contentColor = Color(0xFF1E1000)
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
                    .height(50.dp)
                    .border(1.5.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                    .testTag("context_action_button")
            ) {
                Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = hud.prompt.label + if (hud.prompt.cost > 0) " (Q${hud.prompt.cost})" else "",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (hud.prompt.detail.isNotBlank()) {
                        Text(hud.prompt.detail, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                    }
                }
            }
        }

        // Bottom Area: Driving Controls OR On-Foot / Interior Controls
        if (hud.playerMode == PlayerMode.DRIVING) {
            DrivingBottomControls(hud, settings, vm, modifier = Modifier.align(Alignment.BottomCenter))
        } else {
            OnFootBottomControls(hud, vm, modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Pause Overlay Dialog
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA060B11)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xF2121D2B), Color(0xF6090F17))
                            )
                        )
                        .border(1.5.dp, QuetzalCyan.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SIMULADOR EN PAUSA", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(hud.nearestCityName, style = MaterialTheme.typography.bodyMedium, color = QuetzalCyan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x880B141E))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Q$credits", style = MaterialTheme.typography.labelMedium, color = HighwayAmber, fontWeight = FontWeight.Bold)
                            Text("SALDO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(hud.fuelRatio * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = if (hud.fuelRatio < 0.25f) SignalCrimson else RouteEmerald, fontWeight = FontWeight.Bold)
                            Text("DIÉSEL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${hud.passengerCount}", style = MaterialTheme.typography.labelMedium, color = QuetzalCyan, fontWeight = FontWeight.Bold)
                            Text("PASAJ.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(hud.weather.label.take(6).uppercase(), style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text("CLIMA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = { vm.setPaused(false) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RouteEmerald, contentColor = Color(0xFF041A0C))
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("CONTINUAR", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { vm.navigateTo(GameScreen.GARAGE) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("GARAJE", style = MaterialTheme.typography.labelMedium) }
                        OutlinedButton(
                            onClick = { vm.navigateTo(GameScreen.SETTINGS) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("AJUSTES", style = MaterialTheme.typography.labelMedium) }
                    }
                    OutlinedButton(
                        onClick = { vm.navigateTo(GameScreen.MENU) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("MENÚ PRINCIPAL", style = MaterialTheme.typography.labelMedium, color = HighwayAmber) }
                }
            }
        }
    }
    }
}

@Composable
private fun DrivingBottomControls(
    hud: HudSnapshot,
    settings: SimSettings,
    vm: SimViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Steering Wheel / Arrow buttons + Turn signals
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudIconCircle(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    desc = "Direccional izquierda",
                    active = hud.leftSignal && hud.signalBlinkOn,
                    accent = HighwayAmber,
                    onClick = { vm.simulation.toggleLeftSignal() },
                    tag = "signal_left_button"
                )
                HudIconCircle(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    desc = "Direccional derecha",
                    active = hud.rightSignal && hud.signalBlinkOn,
                    accent = HighwayAmber,
                    onClick = { vm.simulation.toggleRightSignal() },
                    tag = "signal_right_button"
                )
                HudIconCircle(
                    icon = Icons.Default.Warning,
                    desc = "Intermitentes",
                    active = hud.hazardsOn,
                    accent = SignalCrimson,
                    onClick = { vm.simulation.toggleHazards() },
                    tag = "hazard_button"
                )
                HudIconCircle(
                    icon = Icons.Default.LightMode,
                    desc = "Faros",
                    active = hud.lightsOn,
                    accent = Color(0xFFFDE047),
                    onClick = { vm.simulation.toggleLights() },
                    tag = "lights_button"
                )
            }
            if (settings.controlStyle == ControlStyle.WHEEL) {
                TouchSteeringWheel(
                    currentSteer = hud.steerAngle,
                    onSteerChange = { vm.controls.steer = it }
                )
            } else {
                ArrowSteeringButtons(onSteerChange = { vm.controls.steer = it })
            }
        }

        // Center: Digital Speedometer + RPM + Gear + Quick Cabin Switches
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudIconCircle(
                    icon = Icons.Default.DoorSliding,
                    desc = "Abrir o cerrar puerta",
                    active = hud.doorOpen,
                    accent = RouteEmerald,
                    onClick = { vm.simulation.toggleDoor() },
                    tag = "door_button"
                )
                HudIconCircle(
                    icon = Icons.Default.WaterDrop,
                    desc = "Limpiaparabrisas",
                    active = hud.wipersOn,
                    accent = QuetzalCyan,
                    onClick = { vm.simulation.toggleWipers() },
                    tag = "wipers_button"
                )
                // Hold-to-honk horn button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (hud.hornActive) HighwayAmber else CockpitPanel)
                        .border(1.5.dp, if (hud.hornActive) Color.White else GlassBorder, CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    vm.controls.hornPressed = true
                                    tryAwaitRelease()
                                    vm.controls.hornPressed = false
                                }
                            )
                        }
                        .testTag("horn_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Campaign,
                        contentDescription = "Claxon",
                        tint = if (hud.hornActive) Color(0xFF1F1100) else TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                // Exit Bus to walk as 3D Driver!
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(QuetzalCyan.copy(alpha = 0.28f), Color(0xE00E2430))))
                        .border(1.5.dp, QuetzalCyan, RoundedCornerShape(50))
                        .clickable { vm.simulation.toggleEnterExitBus() }
                        .padding(horizontal = 12.dp)
                        .testTag("exit_bus_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = "Bajar del autobús", tint = QuetzalCyan, modifier = Modifier.size(18.dp))
                    Text("BAJAR", style = MaterialTheme.typography.labelMedium, color = QuetzalCyan, fontWeight = FontWeight.Bold)
                }
            }

            // Pro Digital-Analog Arc Instrument Cluster with dynamic status border
            val clusterBorderColor = when {
                hud.fuelRatio < 0.22f && hud.signalBlinkOn -> SignalCrimson.copy(alpha = 0.85f)
                hud.speedKmh > 75f -> QuetzalCyan.copy(alpha = 0.72f)
                else -> GlassBorder
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xE8131D2A), Color(0xF00B1119))
                        )
                    )
                    .border(1.5.dp, clusterBorderColor, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Glowing circular arc Speedometer + RPM Gauge with redline zone
                Box(
                    modifier = Modifier.size(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val rpmSweep = hud.rpmRatio.coerceIn(0f, 1f) * 240f
                    val gaugeColor = when {
                        hud.rpmRatio > 0.84f -> SignalCrimson
                        hud.rpmRatio > 0.62f -> HighwayAmber
                        else -> QuetzalCyan
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.5.dp.toPx()
                        val pad = stroke * 0.7f
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        drawArc(
                            color = Color(0xFF1E2B3A),
                            startAngle = 150f,
                            sweepAngle = 240f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        // Subtle tachometer redline zone (last 20% of sweep)
                        drawArc(
                            color = SignalCrimson.copy(alpha = 0.42f),
                            startAngle = 150f + 192f,
                            sweepAngle = 48f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        // Subtle glowing outer halo under active RPM arc
                        drawArc(
                            color = gaugeColor.copy(alpha = 0.30f),
                            startAngle = 150f,
                            sweepAngle = rpmSweep,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke + 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = gaugeColor,
                            startAngle = 150f,
                            sweepAngle = rpmSweep,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${hud.speedKmh.toInt()}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = TextPrimary
                        )
                        Text(
                            text = "KM/H",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = QuetzalCyan
                        )
                    }
                }
                Column(modifier = Modifier.width(72.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "◀",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if ((hud.leftSignal || hud.hazardsOn) && hud.signalBlinkOn) RouteEmerald else Color(0xFF2B3C4E),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = hud.cameraMode.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = HighwayAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "▶",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if ((hud.rightSignal || hud.hazardsOn) && hud.signalBlinkOn) RouteEmerald else Color(0xFF2B3C4E),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RPM ${(hud.rpmRatio * 3200).toInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (hud.lightsOn) Color(0xFFFDE047) else Color(0xFF243342))
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (hud.doorOpen) RouteEmerald else Color(0xFF243342))
                            )
                            if (hud.damageRatio > 0.08f) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (hud.damageRatio > 0.35f) SignalCrimson else HighwayAmber)
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { hud.fuelRatio.coerceIn(0f, 1f) },
                        color = if (hud.fuelRatio < 0.25f) SignalCrimson else RouteEmerald,
                        trackColor = Color(0xFF1F2B38),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
                // Gear badge (+ shift buttons if manual)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!settings.autoGearbox) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E2D3D))
                                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                                .clickable { vm.simulation.shiftGearDown() },
                            contentAlignment = Alignment.Center
                        ) { Text("-", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold) }
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hud.gear.label == "R") SignalCrimson else QuetzalCyan)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .testTag("gear_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = hud.gear.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF061519),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!settings.autoGearbox) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E2D3D))
                                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                                .clickable { vm.simulation.shiftGearUp() },
                            contentAlignment = Alignment.Center
                        ) { Text("+", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        // Right: Brake & Throttle Pedals
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PedalControl(
                label = "FRENO",
                isThrottle = false,
                onValueChange = { vm.controls.brake = it }
            )
            PedalControl(
                label = "ACEL.",
                isThrottle = true,
                onValueChange = { vm.controls.throttle = it }
            )
        }
    }
}

@Composable
private fun OnFootBottomControls(
    hud: HudSnapshot,
    vm: SimViewModel,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        VirtualJoystick(
            onMove = { x, y ->
                vm.controls.joyX = x
                vm.controls.joyY = y
            }
        )

        // Energy bar center
        val energyColor = if (hud.energyRatio < 0.30f) HighwayAmber else RouteEmerald
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xE8131E2B), CockpitPanel)))
                .border(1.dp, energyColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (hud.playerMode == PlayerMode.IN_INTERIOR) "EXPLORANDO INTERIOR" else "CONDUCTOR A PIE",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuetzalCyan,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(hud.energyRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = energyColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { hud.energyRatio.coerceIn(0f, 1f) },
                color = energyColor,
                trackColor = Color(0xFF1F2B38),
                modifier = Modifier.width(142.dp).height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            // Run hold button
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xEE2B2418), Color(0xF00E1520))
                        )
                    )
                    .border(2.dp, HighwayAmber, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                vm.controls.runPressed = true
                                tryAwaitRelease()
                                vm.controls.runPressed = false
                            }
                        )
                    }
                    .testTag("run_button"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.DirectionsRun, contentDescription = "Correr", tint = HighwayAmber, modifier = Modifier.size(24.dp))
                    Text("CORRER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = HighwayAmber)
                }
            }

            if (hud.playerMode == PlayerMode.ON_FOOT) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(RouteEmerald, Color(0xFF059669))
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                        .clickable { vm.simulation.toggleEnterExitBus() }
                        .testTag("board_bus_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.DirectionsBus, contentDescription = "Subir al autobús", tint = Color(0xFF041A0C), modifier = Modifier.size(26.dp))
                        Text("SUBIR", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF041A0C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudIconCircle(
    icon: ImageVector,
    desc: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.28f) else CockpitPanel)
            .border(1.5.dp, if (active) accent else GlassBorder, CircleShape)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) accent else TextPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun HudPill(icon: ImageVector, text: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CockpitPanel)
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}
