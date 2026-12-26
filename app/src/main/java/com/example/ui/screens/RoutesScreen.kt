package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
                        .testTag("routes_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Column {
                    Text("VIAJES Y CONTRATOS — GUATEMALA", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Selecciona una ruta para iniciar con pasajeros, GPS y recompensa", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = CockpitPanel,
                modifier = Modifier.border(1.dp, HighwayAmber.copy(alpha = 0.55f), RoundedCornerShape(50))
            ) {
                Text("Q$credits", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = HighwayAmber, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(missions, key = { it.id }) { m ->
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
                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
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
                        Text(origin, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Text(dest, style = MaterialTheme.typography.labelMedium, color = QuetzalCyan, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF152536)) {
                                Text("${m.distanceKm} km", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF152536)) {
                                Text("~${m.estMinutes} min", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF152536)) {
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
                        Text("+Q${m.reward}  •  +${m.xpReward} XP", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = HighwayAmber)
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
