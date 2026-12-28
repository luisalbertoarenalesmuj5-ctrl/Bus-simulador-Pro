package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CompletedRouteEntity
import com.example.data.local.HiredDriverEntity
import com.example.data.local.PlayerProfileEntity
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VolcanicBg

private val CANDIDATES = listOf(
    "Mateo López" to 1,
    "Sofía Hernández" to 2,
    "Jorge Morales" to 2,
    "Diego Castillo" to 3
)

@Composable
fun CompanyScreen(
    profile: PlayerProfileEntity,
    ownedCount: Int,
    drivers: List<HiredDriverEntity>,
    history: List<CompletedRouteEntity>,
    onUpdateCompanyName: (String) -> Unit,
    onHireDriver: (String, Int) -> Unit,
    onCollectDriverIncome: (HiredDriverEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var companyInput by remember(profile.companyName) { mutableStateOf(profile.companyName) }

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
                        .testTag("company_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Column {
                    Text("EMPRESA DE TRANSPORTE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Administra tu marca, conductores contratados y ganancias", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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
                    Text(
                        "Q${profile.credits}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HighwayAmber
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Company Profile & Stats
            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xF0101D2B), CockpitPanel)))
                    .border(1.dp, QuetzalCyan.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Brush.horizontalGradient(listOf(QuetzalCyan, RouteEmerald.copy(alpha = 0.7f), Color.Transparent)))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = companyInput,
                        onValueChange = { companyInput = it },
                        label = { Text("Nombre de la empresa") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = QuetzalCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedLabelColor = QuetzalCyan,
                            cursorColor = QuetzalCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onUpdateCompanyName(companyInput) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RouteEmerald)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar", tint = Color(0xFF041A0C))
                    }
                }

                // Company Level XP Progress Strip
                val xpInLevel = (profile.xp % 1000).coerceIn(0, 1000)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("PROGRESO NIVEL ${profile.level}", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan, fontWeight = FontWeight.Bold)
                        Text("$xpInLevel / 1000 XP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    LinearProgressIndicator(
                        progress = { xpInLevel / 1000f },
                        color = RouteEmerald,
                        trackColor = Color(0xFF172434),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("Nivel", "${profile.level}", QuetzalCyan, Modifier.weight(1f))
                    MetricBox("Flota", "$ownedCount buses", HighwayAmber, Modifier.weight(1f))
                    MetricBox("Rutas", "${profile.routesCompleted}", RouteEmerald, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("Distancia", "${profile.totalKm.toInt()} km", TextPrimary, Modifier.weight(1f))
                    MetricBox("Pasajeros", "${profile.totalPassengers}", QuetzalCyan, Modifier.weight(1f))
                    MetricBox("Calificación", "%.1f ★".format(profile.reputation), HighwayAmber, Modifier.weight(1f))
                }

                Text("HISTORIAL RECIENTE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                if (history.isEmpty()) {
                    Text("Aún no completas rutas. Ve a Viajes para iniciar tu primer contrato.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(history.take(4), key = { it.id }) { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CockpitCard)
                                    .border(1.dp, RouteEmerald.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(RouteEmerald))
                                    Text(h.title, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                }
                                Text("+Q${h.reward}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RouteEmerald)
                            }
                        }
                    }
                }
                }
            }

            // Right: Hired Drivers & Recruiting
            Column(
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xF0101D2B), CockpitPanel)))
                    .border(1.dp, HighwayAmber.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Brush.horizontalGradient(listOf(HighwayAmber, QuetzalCyan.copy(alpha = 0.5f), Color.Transparent)))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                Text("CONDUCTORES CONTRATADOS (${drivers.size})", style = MaterialTheme.typography.labelLarge, color = QuetzalCyan, fontWeight = FontWeight.Bold)
                if (drivers.isEmpty()) {
                    Text("Contrata conductores para que operen rutas regionales y generen ingresos.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                } else {
                    LazyColumn(modifier = Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(drivers, key = { it.id }) { d ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.horizontalGradient(listOf(CockpitCard, Color(0xFF0F2030))))
                                    .border(1.dp, RouteEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(QuetzalCyan.copy(alpha = 0.22f))
                                            .border(1.dp, QuetzalCyan, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            d.name.split(" ").take(2).mapNotNull { it.firstOrNull() }.joinToString(""),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = QuetzalCyan
                                        )
                                    }
                                    Column {
                                        Text(d.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                        Text("Nvl ${d.skillLevel} • ${d.tripsCompleted} viajes • Ganado Q${d.totalEarned}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                Button(
                                    onClick = { onCollectDriverIncome(d) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RouteEmerald, contentColor = Color(0xFF041A0C)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                                ) {
                                    Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("COBRAR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Text("CONTRATAR PERSONAL", style = MaterialTheme.typography.labelLarge, color = HighwayAmber, fontWeight = FontWeight.Bold)
                LazyColumn(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CANDIDATES) { (name, skill) ->
                        val cost = 800 + skill * 350
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(CockpitCard, Color(0xFF151E28))))
                                .border(1.dp, HighwayAmber.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(HighwayAmber.copy(alpha = 0.16f))
                                        .border(1.dp, HighwayAmber.copy(alpha = 0.52f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = HighwayAmber, modifier = Modifier.size(16.dp))
                                }
                                Column {
                                    Text(name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    Text("Experiencia Nvl $skill • Bono Q$cost", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                            Button(
                                onClick = { onHireDriver(name, skill) },
                                colors = ButtonDefaults.buttonColors(containerColor = HighwayAmber, contentColor = Color(0xFF1F1100)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CONTRATAR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CockpitCard, Color(0xFF0C1824))
                )
            )
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
