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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CityDef
import com.example.data.model.RouteContract
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VolcanicBg

@Composable
fun RoutesScreen(
    missions: List<RouteContract>,
    cities: List<CityDef>,
    credits: Int,
    onStartMission: (RouteContract) -> Unit,
    onQuickChallenge: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedDiff by remember { mutableStateOf("Todas") }
    var sortByReward by remember { mutableStateOf(false) }
    val filteredMissions = remember(missions, selectedDiff, sortByReward) {
        val base = if (selectedDiff == "Todas") missions else missions.filter { it.difficulty == selectedDiff }
        if (sortByReward) base.sortedByDescending { it.reward } else base.sortedBy { it.distanceKm }
    }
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CockpitPanel)
                        .border(1.dp, QuetzalCyan.copy(alpha = 0.35f), CircleShape)
                        .testTag("routes_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Column {
                    Text("VIAJES Y CONTRATOS — GUATEMALA", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Selecciona una ruta para iniciar con pasajeros, GPS y recompensa", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onQuickChallenge != null) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(SignalCrimson, HighwayAmber)))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .clickable { onQuickChallenge() }
                            .padding(horizontal = 14.dp)
                            .testTag("quick_challenge_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Iniciar desafío CA-1", tint = Color(0xFF1E0A00), modifier = Modifier.size(18.dp))
                        Text("DESAFÍO CA-1", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E0A00))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CockpitPanel,
                    modifier = Modifier.border(1.dp, HighwayAmber.copy(alpha = 0.55f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = HighwayAmber, modifier = Modifier.size(16.dp))
                        Text("Q$credits", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = HighwayAmber)
                    }
                }
            }
        }

        // Difficulty Filter Chips + Sort toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filters = listOf("Todas", "Fácil", "Media", "Difícil")
                filters.forEach { f ->
                    val count = if (f == "Todas") missions.size else missions.count { it.difficulty == f }
                    val active = selectedDiff == f
                    val chipAccent = when (f) {
                        "Fácil" -> RouteEmerald
                        "Media" -> HighwayAmber
                        "Difícil" -> SignalCrimson
                        else -> QuetzalCyan
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) chipAccent.copy(alpha = 0.24f) else CockpitPanel
                            )
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) chipAccent else GlassBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { selectedDiff = f }
                            .padding(horizontal = 14.dp)
                            .testTag("routes_filter_${f.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$f ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) chipAccent else TextSecondary
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (sortByReward) HighwayAmber.copy(alpha = 0.18f) else CockpitPanel)
                    .border(1.dp, if (sortByReward) HighwayAmber.copy(alpha = 0.6f) else GlassBorder, RoundedCornerShape(50))
                    .clickable { sortByReward = !sortByReward }
                    .padding(horizontal = 12.dp)
                    .testTag("routes_sort_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.SwapVert, contentDescription = "Ordenar rutas", tint = if (sortByReward) HighwayAmber else TextSecondary, modifier = Modifier.size(16.dp))
                Text(
                    text = if (sortByReward) "Mayor pago" else "Más corta",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sortByReward) HighwayAmber else TextSecondary
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredMissions, key = { it.id }) { m ->
                val origin = cities.firstOrNull { it.id == m.originId }?.shortName ?: m.originId
                val dest = cities.firstOrNull { it.id == m.destinationId }?.shortName ?: m.destinationId
                val diffColor = when (m.difficulty) {
                    "Fácil" -> RouteEmerald
                    "Media" -> HighwayAmber
                    else -> SignalCrimson
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(CockpitCard, Color(0xFF0D1B28))
                            )
                        )
                        .border(1.dp, diffColor.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(diffColor, diffColor.copy(alpha = 0.25f))))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = m.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = diffColor.copy(alpha = 0.22f),
                            modifier = Modifier.border(1.dp, diffColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        ) {
                            Text(m.difficulty, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = diffColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Route, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(16.dp))
                        Text(origin, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Text(dest, style = MaterialTheme.typography.labelMedium, color = QuetzalCyan, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF152536),
                                modifier = Modifier.border(0.8.dp, GlassBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            ) {
                                Text("${m.distanceKm} km", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF152536),
                                modifier = Modifier.border(0.8.dp, GlassBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            ) {
                                Text("~${m.estMinutes} min", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF152536),
                                modifier = Modifier.border(0.8.dp, QuetzalCyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.People, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(12.dp))
                                    Text("${m.passengers}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HighwayAmber.copy(alpha = 0.14f),
                            modifier = Modifier.border(0.8.dp, HighwayAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        ) {
                            Text(
                                "+Q${m.reward} • +${m.xpReward} XP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HighwayAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onStartMission(m) },
                        colors = ButtonDefaults.buttonColors(containerColor = RouteEmerald, contentColor = Color(0xFF041A0C)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .testTag("start_mission_${m.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("INICIAR RUTA", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
