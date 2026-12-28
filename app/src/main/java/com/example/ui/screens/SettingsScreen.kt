package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ControlStyle
import com.example.data.model.GraphicsQuality
import com.example.data.model.SimSettings
import com.example.data.model.WeatherType
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VolcanicBg

@Composable
fun SettingsScreen(
    settings: SimSettings,
    currentTime: Float,
    currentWeather: WeatherType,
    onUpdateSettings: ((SimSettings) -> SimSettings) -> Unit,
    onSetTime: (Float) -> Unit,
    onSetWeather: (WeatherType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CockpitPanel)
                    .border(1.dp, QuetzalCyan.copy(alpha = 0.35f), CircleShape)
                    .testTag("settings_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
            }
            Column {
                Text("CONFIGURACIÓN DEL SIMULADOR", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Orientación horizontal 16:9 bloqueada permanentemente", style = MaterialTheme.typography.bodyMedium, color = QuetzalCyan)
            }
        }

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Controls & Graphics
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(CockpitPanel, Color(0xEE0B1420))))
                    .border(1.dp, QuetzalCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(QuetzalCyan, Color.Transparent)))
                )
                Text("SISTEMA DE DIRECCIÓN", style = MaterialTheme.typography.labelLarge, color = QuetzalCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlStyle.entries.forEach { st ->
                        OptionChip(st.label, settings.controlStyle == st, Modifier.weight(1f)) {
                            onUpdateSettings { it.copy(controlStyle = st) }
                        }
                    }
                }

                Text("CALIDAD GRÁFICA 3D", style = MaterialTheme.typography.labelLarge, color = QuetzalCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        OptionChip(q.label, settings.graphicsQuality == q, Modifier.weight(1f)) {
                            onUpdateSettings { it.copy(graphicsQuality = q) }
                        }
                    }
                }

                ToggleRow("Caja de cambios automática", settings.autoGearbox) { v ->
                    onUpdateSettings { it.copy(autoGearbox = v) }
                }
                ToggleRow("Mostrar minimapa GPS", settings.showMinimap) { v ->
                    onUpdateSettings { it.copy(showMinimap = v) }
                }
                ToggleRow("Espejos retrovisores en cabina", settings.showMirrors) { v ->
                    onUpdateSettings { it.copy(showMirrors = v) }
                }
            }

            // Right: Audio, Weather, Time
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(CockpitPanel, Color(0xEE0B1420))))
                    .border(1.dp, HighwayAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(HighwayAmber, Color.Transparent)))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VOLUMEN MAESTRO (${(settings.masterVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = HighwayAmber)
                    if (settings.masterVolume < 0.02f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SignalCrimson.copy(alpha = 0.22f),
                            modifier = Modifier.border(1.dp, SignalCrimson.copy(alpha = 0.6f), RoundedCornerShape(50))
                        ) {
                            Text("SILENCIADO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SignalCrimson, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
                Slider(
                    value = settings.masterVolume,
                    onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } },
                    colors = SliderDefaults.colors(thumbColor = HighwayAmber, activeTrackColor = HighwayAmber)
                )

                val phaseLabel = when {
                    currentTime < 6f || currentTime >= 19.5f -> "NOCHE"
                    currentTime < 8.5f -> "AMANECER"
                    currentTime >= 16.5f -> "ATARDECER"
                    else -> "DÍA"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("HORA DEL DÍA (${"%02d:00".format(currentTime.toInt())})", style = MaterialTheme.typography.labelLarge, color = HighwayAmber)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QuetzalCyan.copy(alpha = 0.2f),
                        modifier = Modifier.border(1.dp, QuetzalCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                    ) {
                        Text(phaseLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = QuetzalCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                Slider(
                    value = currentTime,
                    valueRange = 0f..23.5f,
                    onValueChange = onSetTime,
                    colors = SliderDefaults.colors(thumbColor = QuetzalCyan, activeTrackColor = QuetzalCyan)
                )

                Text("CLIMA DEL MUNDO", style = MaterialTheme.typography.labelLarge, color = HighwayAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeatherType.entries.forEach { w ->
                        OptionChip(w.label, currentWeather == w, Modifier.weight(1f)) {
                            onSetWeather(w)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CockpitCard.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, GlassBorder.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "Créditos 3D: Autobuses, vehículos, personajes, animales, árboles, edificios, mobiliario y monumentos culturales mundiales por vinish.dev (CC BY 4.0)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(QuetzalCyan, Color(0xFF0EA5B7)))
                else Brush.verticalGradient(listOf(CockpitCard, Color(0xFF0E1A26)))
            )
            .border(1.2.dp, if (selected) Color.White.copy(alpha = 0.7f) else GlassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF041418) else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CockpitCard.copy(alpha = 0.68f))
            .border(
                1.dp,
                if (checked) QuetzalCyan.copy(alpha = 0.35f) else GlassBorder.copy(alpha = 0.35f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF041418),
                checkedTrackColor = QuetzalCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF1A2838)
            )
        )
    }
}
