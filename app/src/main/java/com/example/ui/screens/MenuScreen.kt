package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

    val motion = rememberInfiniteTransition(label = "menu_motion")
    val heroScale by motion.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_scale"
    )
    val heroPanX by motion.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_pan_x"
    )
    val playPulse by motion.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_pulse"
    )

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF060B12))) {
        // Golden hour Guatemala volcano highway hero art with gentle Ken Burns drift
        AsyncImage(
            model = R.drawable.img_menu_hero_1798143878513,
            contentDescription = "Autobús en carretera de Guatemala frente al Lago de Atitlán",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = heroScale
                    scaleY = heroScale
                    translationX = heroPanX
                }
        )

        // Cinematic dark gradient veil so left-side title & menu shine crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF2070E15),
                        0.48f to Color(0xB809121C),
                        1.0f to Color(0x4009121C)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x55060B11),
                        0.22f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to Color(0x88060B11)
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
                        color = CockpitPanel,
                        modifier = Modifier.border(1.dp, HighwayAmber.copy(alpha = 0.58f), RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = HighwayAmber, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Q${profile.credits}  •  Nvl ${profile.level}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = HighwayAmber
                            )
                        }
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
                        text = "Recorre 9 ciudades y fronteras de Guatemala con Antigua colonial, Tikal, Atitlán, Xela y emergencias reales, baja como conductor 3D y gestiona tu flota.",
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
                    Box(contentAlignment = Alignment.Center) {
                        // Subtle animated emerald halo behind primary play button
                        Box(
                            modifier = Modifier
                                .height(60.dp)
                                .width(190.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(RouteEmerald.copy(alpha = 0.22f * playPulse))
                        )
                        Button(
                            onClick = { onNavigate(GameScreen.PLAYING) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RouteEmerald,
                                contentColor = Color(0xFF041A0C)
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .width(182.dp)
                                .shadow(12.dp, RoundedCornerShape(14.dp), ambientColor = RouteEmerald, spotColor = RouteEmerald)
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f + 0.40f * playPulse), RoundedCornerShape(14.dp))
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
                    }

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(CockpitPanel, Color(0xEE0B1420))
                                )
                            )
                            .border(1.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = activeBus.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "${activeBus.category} • ${activeBus.seats} pasaj. • ${activeBus.maxSpeedKmh} km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        subtitle = "102 modelos 3D",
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
            .background(
                Brush.linearGradient(
                    listOf(CockpitPanel, Color(0xE8101C2A))
                )
            )
            .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.78f))
            )
        }
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            .background(
                Brush.horizontalGradient(
                    listOf(CockpitPanel, Color(0xE8101C2A))
                )
            )
            .border(1.dp, QuetzalCyan.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("menu_settings_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(QuetzalCyan.copy(alpha = 0.16f))
                .border(1.dp, QuetzalCyan.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = QuetzalCyan, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = QuetzalCyan,
            modifier = Modifier.size(22.dp)
        )
    }
}
