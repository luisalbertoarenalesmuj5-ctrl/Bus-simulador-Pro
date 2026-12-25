package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.BusSpec
import com.example.data.model.GameScreen
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.RouteEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MenuScreen(
    profile: PlayerProfileEntity,
    activeBus: BusSpec,
    onNavigate: (GameScreen) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_hero_1798143878513)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        // Golden hour Guatemala volcano highway hero art
        AsyncImage(
            model = R.drawable.img_menu_hero_1798143878513,
            contentDescription = "Autobús en carretera de Guatemala frente al Lago de Atitlán",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic dark gradient veil so left-side title & menu shine crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF0080F16),
                        0.48f to Color(0xB809121C),
                        1.0f to Color(0x4509121C)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Hero Identity & Primary PLAY Action
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Stage badge + company balance
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(QuetzalCyan.copy(alpha = 0.22f))
                            .border(1.dp, QuetzalCyan, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = null,
                            tint = QuetzalCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "ETAPA 1 • GUATEMALA",
                            style = MaterialTheme.typography.labelMedium,
                            color = QuetzalCyan
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CockpitPanel
                    ) {
                        Text(
                            text = "Q${profile.credits}  •  Nvl ${profile.level}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HighwayAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "BUS SIMULATOR PRO",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 34.sp,
                            letterSpacing = 1.4.sp
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = "WORLD EDITION  •  ${profile.companyName.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = HighwayAmber
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Conduce por 6 ciudades y fronteras de Guatemala, baja del autobús como conductor 3D, explora edificios y gestiona tu flota.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.fillMaxWidth(0.92f)
                    )
                }

                // Active bus summary + huge PLAY CTA
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onNavigate(GameScreen.PLAYING) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RouteEmerald,
                            contentColor = Color(0xFF041A0C)
                        ),
                        modifier = Modifier
                            .height(54.dp)
                            .width(178.dp)
                            .testTag("menu_play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "JUGAR",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(CockpitPanel)
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(16.dp))
                            Text(activeBus.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        Text(
                            "${activeBus.category} • ${activeBus.seats} pasaj. • ${activeBus.maxSpeedKmh} km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.width(20.dp))

            // Right Landscape Navigation Grid (5 crisp glass tiles)
            Column(
                modifier = Modifier.weight(0.78f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MenuTile(
                        title = "VIAJES",
                        subtitle = "7 rutas activas",
                        icon = Icons.Default.Route,
                        accent = HighwayAmber,
                        tag = "menu_routes_button",
                        onClick = { onNavigate(GameScreen.ROUTES) },
                        modifier = Modifier.weight(1f)
                    )
                    MenuTile(
                        title = "GARAJE",
                        subtitle = "7 autobuses 3D",
                        icon = Icons.Default.Garage,
                        accent = QuetzalCyan,
                        tag = "menu_garage_button",
                        onClick = { onNavigate(GameScreen.GARAGE) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MenuTile(
                        title = "MAPA MUNDIAL",
                        subtitle = "7 continentes",
                        icon = Icons.Default.Map,
                        accent = RouteEmerald,
                        tag = "menu_map_button",
                        onClick = { onNavigate(GameScreen.WORLD_MAP) },
                        modifier = Modifier.weight(1f)
                    )
                    MenuTile(
                        title = "EMPRESA",
                        subtitle = "Flota y choferes",
                        icon = Icons.Default.Business,
                        accent = Color(0xFF38BDF8),
                        tag = "menu_company_button",
                        onClick = { onNavigate(GameScreen.COMPANY) },
                        modifier = Modifier.weight(1f)
                    )
                }
                MenuTileWide(
                    title = "AJUSTES DEL SIMULADOR",
                    subtitle = "Controles, caja de cambios, gráficos y sonido",
                    icon = Icons.Default.Settings,
                    onClick = { onNavigate(GameScreen.SETTINGS) }
                )
            }
        }
    }
}

@Composable
private fun MenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CockpitPanel)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(26.dp)
        )
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun MenuTileWide(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CockpitPanel)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("menu_settings_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = title, tint = TextSecondary, modifier = Modifier.size(22.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
