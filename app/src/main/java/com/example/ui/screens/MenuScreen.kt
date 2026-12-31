package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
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
import com.example.data.model.CityDef
import com.example.data.model.GameScreen
import com.example.engine.world.RoadSeg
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
    gtLiveryId: String = "raymundo",
    roads: List<RoadSeg> = emptyList(),
    cities: List<CityDef> = emptyList(),
    onQuickChallenge: (() -> Unit)? = null,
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
                        modifier = Modifier.fillMaxWidth(0.94f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            "9 ciudades" to QuetzalCyan,
                            "14 rutas" to HighwayAmber,
                            "102 modelos 3D" to RouteEmerald,
                            "Ayudante ON" to Color(0xFF38BDF8),
                            "Motor I6 • Jake" to Color(0xFFFB923C)
                        ).forEach { (txt, accent) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xB8091522))
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = txt,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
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

                    if (onQuickChallenge != null) {
                        Button(
                            onClick = onQuickChallenge,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HighwayAmber,
                                contentColor = Color(0xFF1F1000)
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .border(1.2.dp, Color.White.copy(alpha = 0.52f), RoundedCornerShape(14.dp))
                                .testTag("menu_challenge_button")
                        ) {
                            Text(
                                text = "CA-1",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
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
                        val isGtBus = activeBus.bodyStyle == "CHICKEN" || activeBus.id == "chicken_quetzal"
                        val gtLabel = if (isGtBus) {
                            val p = com.example.data.model.findGtLivery(gtLiveryId)
                            "${p.shortName} • ${p.plateText}"
                        } else {
                            "${activeBus.category} • ${activeBus.seats} pasaj. • ${activeBus.maxSpeedKmh} km/h"
                        }
                        Text(
                            text = gtLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGtBus) HighwayAmber else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(20.dp))

            // Right Landscape Navigation Grid + live interactive Guatemala mini-map card
            Column(
                modifier = Modifier.weight(0.80f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuGuatemalaMiniMapCard(
                    roads = roads,
                    cities = cities,
                    pulse = playPulse,
                    onClick = { onNavigate(GameScreen.WORLD_MAP) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuTile(
                        title = "VIAJES",
                        subtitle = "14 rutas activas",
                        icon = Icons.Default.Route,
                        accent = HighwayAmber,
                        tag = "menu_routes_button",
                        onClick = { onNavigate(GameScreen.ROUTES) },
                        modifier = Modifier.weight(1f)
                    )
                    MenuTile(
                        title = "GARAJE",
                        subtitle = "12 libreas GT • 7 buses",
                        icon = Icons.Default.Garage,
                        accent = QuetzalCyan,
                        tag = "menu_garage_button",
                        onClick = { onNavigate(GameScreen.GARAGE) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun MenuGuatemalaMiniMapCard(
    roads: List<RoadSeg>,
    cities: List<CityDef>,
    pulse: Float,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xEE0F3146), Color(0xF5081927), Color(0xF7050F18))
                )
            )
            .border(1.3.dp, RouteEmerald.copy(alpha = 0.62f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("menu_live_minimap_card")
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
            val w = size.width
            val h = size.height
            fun toMap(wx: Float, wz: Float): Offset {
                val u = ((wx + 590f) / 1140f).coerceIn(0f, 1f)
                val v = ((wz + 380f) / 910f).coerceIn(0f, 1f)
                return Offset(u * w, v * h)
            }
            // Subtle topographic grid
            for (i in 1..4) {
                drawLine(Color(0x165EEAD4), Offset(0f, h * i / 5f), Offset(w, h * i / 5f), 0.9f)
                drawLine(Color(0x165EEAD4), Offset(w * i / 5f, 0f), Offset(w * i / 5f, h), 0.9f)
            }
            // Stylized emerald Guatemala landmass silhouette
            val land = Path().apply {
                moveTo(w * 0.08f, h * 0.24f)
                lineTo(w * 0.34f, h * 0.10f)
                lineTo(w * 0.66f, h * 0.08f)
                lineTo(w * 0.88f, h * 0.26f)
                lineTo(w * 0.94f, h * 0.56f)
                lineTo(w * 0.72f, h * 0.82f)
                lineTo(w * 0.42f, h * 0.92f)
                lineTo(w * 0.14f, h * 0.76f)
                lineTo(w * 0.05f, h * 0.48f)
                close()
            }
            drawPath(
                land,
                Brush.radialGradient(
                    colors = listOf(Color(0x70165B4E), Color(0x50113B38), Color(0x300A2326)),
                    center = Offset(w * 0.48f, h * 0.48f),
                    radius = w * 0.52f
                )
            )
            drawPath(land, RouteEmerald.copy(alpha = 0.45f), style = Stroke(width = 1.4f))

            // Lake Atitlán shimmer oval
            val lt = toMap(-525f, 0f)
            val lb = toMap(-335f, 240f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A84BC), Color(0xFF0B4E7A)),
                    center = Offset((lt.x + lb.x) * 0.5f, (lt.y + lb.y) * 0.5f),
                    radius = ((lb.x - lt.x) * 0.65f).coerceAtLeast(10f)
                ),
                topLeft = lt,
                size = Size((lb.x - lt.x).coerceAtLeast(8f), (lb.y - lt.y).coerceAtLeast(8f))
            )

            // Subtle Lake Atitlán shoreline glint
            drawOval(
                color = QuetzalCyan.copy(alpha = 0.55f),
                topLeft = lt,
                size = Size((lb.x - lt.x).coerceAtLeast(8f), (lb.y - lt.y).coerceAtLeast(8f)),
                style = Stroke(width = 1.2f)
            )

            // Highway network casing + glowing amber/slate roads
            for (r in roads) {
                val s = toMap(r.x1, r.z1)
                val e = toMap(r.x2, r.z2)
                drawLine(
                    color = if (r.isCobble) HighwayAmber.copy(alpha = 0.86f) else QuetzalCyan.copy(alpha = 0.70f),
                    start = s,
                    end = e,
                    strokeWidth = if (r.width >= 13f) 3.4f else 2.2f,
                    cap = StrokeCap.Round
                )
            }

            // Subtle Sierra Madre mountain crest line connecting highland volcanoes
            val ridge = Path().apply {
                val p0 = toMap(-480f, 255f)
                val p1 = toMap(-355f, 270f)
                val p2 = toMap(-210f, 325f)
                val p3 = toMap(-50f, 240f)
                val p4 = toMap(90f, 150f)
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
            }
            drawPath(ridge, Color(0x6694A3B8), style = Stroke(width = 1.4f, cap = StrokeCap.Round))

            // Dual-tone 3D-shaded volcano cones with glowing lava craters
            val peaks = listOf(-460f to 275f, -380f to 285f, -220f to 340f, -65f to 250f, -230f to 15f)
            for ((px, pz) in peaks) {
                val b = toMap(px, pz)
                val leftTri = Path().apply {
                    moveTo(b.x, b.y - 6.8f)
                    lineTo(b.x - 5.6f, b.y + 3.4f)
                    lineTo(b.x, b.y + 3.4f)
                    close()
                }
                val rightTri = Path().apply {
                    moveTo(b.x, b.y - 6.8f)
                    lineTo(b.x + 5.6f, b.y + 3.4f)
                    lineTo(b.x, b.y + 3.4f)
                    close()
                }
                drawPath(leftTri, Color(0xE664748B))
                drawPath(rightTri, Color(0xE6334155))
                drawCircle(Color(0x66FB923C), radius = 3.2f, center = Offset(b.x, b.y - 5.6f))
                drawCircle(Color(0xFFFB923C), radius = 1.5f, center = Offset(b.x, b.y - 5.6f))
            }

            // City pins + pulsing beacon at Capital / Base Central
            for (c in cities) {
                val pt = toMap(c.x, c.z)
                val isHub = c.id == "guatemala_city" || c.id == "base_buses"
                val pinCol = when {
                    c.id == "base_buses" -> RouteEmerald
                    c.hasBorderControl -> HighwayAmber
                    else -> QuetzalCyan
                }
                if (isHub) {
                    drawCircle(
                        color = pinCol.copy(alpha = 0.48f * (1f - pulse * 0.55f)),
                        radius = 5.5f + pulse * 9f,
                        center = pt,
                        style = Stroke(width = 1.6f)
                    )
                }
                drawCircle(pinCol, radius = if (isHub) 4.2f else 2.8f, center = pt)
                drawCircle(Color.White, radius = if (isHub) 1.6f else 1.0f, center = pt)
            }
            // Subtle animated route shimmer sweep + moving glowing bus dot across Guatemala
            if (cities.size >= 2) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), -pulse * 20f)
                val c0 = toMap(cities.first().x, cities.first().z)
                val c1 = toMap(cities.last().x, cities.last().z)
                val mid = Offset((c0.x + c1.x) * 0.5f, minOf(c0.y, c1.y) - 18f)
                val arc = Path().apply {
                    moveTo(c0.x, c0.y)
                    quadraticTo(mid.x, mid.y, c1.x, c1.y)
                }
                drawPath(arc, RouteEmerald.copy(alpha = 0.65f), style = Stroke(width = 1.6f, pathEffect = dash))
                val t = pulse
                val inv = 1f - t
                val bx = inv * inv * c0.x + 2f * inv * t * mid.x + t * t * c1.x
                val by = inv * inv * c0.y + 2f * inv * t * mid.y + t * t * c1.y
                drawCircle(HighwayAmber.copy(alpha = 0.35f), radius = 6.8f, center = Offset(bx, by))
                drawCircle(HighwayAmber, radius = 3.2f, center = Offset(bx, by))
                drawCircle(Color.White, radius = 1.3f, center = Offset(bx, by))
            }

            // Crisp radar scan glow sweeping left-to-right
            val scanX = w * pulse
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, RouteEmerald.copy(alpha = 0.22f), Color.Transparent),
                    startX = scanX - 24f,
                    endX = scanX + 24f
                ),
                start = Offset(scanX, 0f),
                end = Offset(scanX, h),
                strokeWidth = 22f
            )

            // Painted highway codes & key city labels for GPS authenticity
            val nc = drawContext.canvas.nativeCanvas
            val lblPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(220, 248, 250, 252)
                textSize = 13f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = android.graphics.Paint.Align.CENTER
                setShadowLayer(2.5f, 0f, 1f, android.graphics.Color.BLACK)
            }
            for (c in cities) {
                if (c.id == "guatemala_city" || c.id == "antigua" || c.id == "quetzaltenango" || c.id == "atitlan" || c.id == "tikal") {
                    val pt = toMap(c.x, c.z)
                    nc.drawText(c.shortName, pt.x, pt.y - 6.5f, lblPaint)
                }
            }
            val codePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(254, 240, 138)
                textSize = 11f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = android.graphics.Paint.Align.CENTER
            }
            for ((sx, sz, code) in listOf(Triple(-250f, 70f, "CA-1"), Triple(220f, -15f, "CA-9"))) {
                val sp = toMap(sx, sz)
                drawRoundRect(
                    color = Color(0xDD071722),
                    topLeft = Offset(sp.x - 16f, sp.y - 7.5f),
                    size = Size(32f, 14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                nc.drawText(code, sp.x, sp.y + 3.2f, codePaint)
            }

            // Mini compass rose (top-right inside mini-map)
            val cc = Offset(w - 16f, 16f)
            drawCircle(Color(0xAA071622), radius = 10f, center = cc)
            drawCircle(QuetzalCyan.copy(alpha = 0.55f), radius = 10f, center = cc, style = Stroke(width = 1.1f))
            val nTri = Path().apply {
                moveTo(cc.x, cc.y - 7.5f)
                lineTo(cc.x - 2.6f, cc.y + 1.5f)
                lineTo(cc.x + 2.6f, cc.y + 1.5f)
                close()
            }
            drawPath(nTri, HighwayAmber)
            drawCircle(Color.White, radius = 1.3f, center = cc)
        }
        // Top-left live status pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xCC06131E))
                .border(1.dp, RouteEmerald.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(RouteEmerald.copy(alpha = 0.55f + 0.45f * pulse))
            )
            Text(
                text = "MAPA EN VIVO • ${cities.size} CIUDADES",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = RouteEmerald,
                fontWeight = FontWeight.Bold
            )
        }
        // Bottom-right subtle tap hint
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xCC06131E))
                .border(1.dp, QuetzalCyan.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = "ABRIR MAPA",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = QuetzalCyan,
                fontWeight = FontWeight.Bold
            )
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
    Box(
        modifier = modifier
            .height(76.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xEE152436), Color(0xF00B1420))
                )
            )
            .border(1.2.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.12f))))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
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
            .height(48.dp)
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
