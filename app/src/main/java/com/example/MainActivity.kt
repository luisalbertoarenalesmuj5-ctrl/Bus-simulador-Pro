package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.GameScreen
import com.example.engine.gl.SimGLSurfaceView
import com.example.engine.gl.SimRenderer
import com.example.ui.SimViewModel
import com.example.ui.screens.CompanyScreen
import com.example.ui.screens.GameHudOverlay
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.RoutesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorldMapScreen
import com.example.ui.theme.BusSimulatorTheme

class MainActivity : ComponentActivity() {
    private val vm: SimViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enforce strict horizontal 16:9 landscape orientation forever
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            BusSimulatorTheme {
                BusSimulatorApp(vm)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun BusSimulatorApp(vm: SimViewModel) {
    val context = LocalContext.current
    val screen by vm.currentScreen.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val ownedBuses by vm.ownedBuses.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val history by vm.completedRoutes.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val activeMission by vm.activeMission.collectAsStateWithLifecycle()
    val isPaused by vm.showPauseDialog.collectAsStateWithLifecycle()
    val garageBusId by vm.garageSelectedBusId.collectAsStateWithLifecycle()

    val renderer = remember { SimRenderer(context, vm.simulation) }
    val glView = remember { SimGLSurfaceView(context, renderer, vm.controls) }

    // Manage GLSurfaceView lifecycle cleanly
    DisposableEffect(glView) {
        glView.onResume()
        onDispose {
            glView.onPause()
        }
    }

    // Keep live 3D garage turntable synced with selected bus & paint colors
    LaunchedEffect(screen, garageBusId, ownedBuses) {
        renderer.garagePreviewMode = (screen == GameScreen.GARAGE)
        val spec = vm.config.getBus(garageBusId)
        val owned = ownedBuses.firstOrNull { it.busId == garageBusId }
        renderer.garagePreviewBus = spec
        renderer.garagePreviewPrimaryHex = owned?.primaryColorHex ?: spec.defaultPrimaryColor
        renderer.garagePreviewAccentHex = owned?.accentColorHex ?: spec.defaultAccentColor
        if (screen != GameScreen.GARAGE) renderer.garageEngineView = false
    }
    val garageEngineView = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(screen) {
        if (screen != GameScreen.GARAGE) {
            garageEngineView.value = false
            renderer.garageEngineView = false
        }
    }

    val activeBusSpec = remember(profile.activeBusId) { vm.config.getBus(profile.activeBusId) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live OpenGL ES 3D Engine viewport behind active gameplay & garage showroom
        if (screen == GameScreen.PLAYING || screen == GameScreen.GARAGE) {
            AndroidView(
                factory = { glView },
                modifier = Modifier.fillMaxSize()
            )
        }

        when (screen) {
            GameScreen.MENU -> MenuScreen(
                profile = profile,
                activeBus = activeBusSpec,
                gtLiveryId = settings.gtLiveryId,
                roads = vm.world.roads,
                cities = vm.cities,
                onQuickChallenge = { vm.startQuickChallenge() },
                onNavigate = { vm.navigateTo(it) }
            )
            GameScreen.PLAYING -> GameHudOverlay(
                hud = hud,
                credits = profile.credits,
                settings = settings,
                activeMission = activeMission,
                isPaused = isPaused,
                roads = vm.world.roads,
                cities = vm.cities,
                vm = vm
            )
            GameScreen.GARAGE -> GarageScreen(
                buses = vm.buses,
                ownedBuses = ownedBuses,
                profile = profile,
                selectedBusId = garageBusId,
                gtLiveryId = settings.gtLiveryId,
                gtRackEnabled = settings.gtRackEnabled,
                gtExhaustEnabled = settings.gtExhaustEnabled,
                gtBullbarEnabled = settings.gtBullbarEnabled,
                gtNeonEnabled = settings.gtNeonEnabled,
                onSelectBus = { vm.selectGarageBus(it) },
                onPurchaseOrEquip = { vm.purchaseOrEquipBus(it) },
                onCustomize = { id, p, a, t -> vm.applyBusCustomization(id, p, a, t) },
                onSelectGtLivery = { vm.selectGtLivery(it) },
                onToggleGtPart = { vm.toggleGtModPart(it) },
                onUpgrade = { id, isEng -> vm.upgradeActiveBus(id, isEng) },
                engineView = garageEngineView.value,
                onToggleEngineView = {
                    garageEngineView.value = !garageEngineView.value
                    renderer.garageEngineView = garageEngineView.value
                },
                onBack = { vm.navigateTo(GameScreen.MENU) }
            )
            GameScreen.ROUTES -> RoutesScreen(
                missions = vm.missions,
                cities = vm.cities,
                credits = profile.credits,
                onStartMission = { vm.startMission(it) },
                onQuickChallenge = { vm.startQuickChallenge() },
                onBack = { vm.navigateTo(GameScreen.MENU) }
            )
            GameScreen.WORLD_MAP -> WorldMapScreen(
                stages = vm.stages,
                cities = vm.cities,
                roads = vm.world.roads,
                onTravelToCity = { vm.travelToCity(it) },
                onBack = { vm.navigateTo(if (vm.simulation.isPlaying) GameScreen.PLAYING else GameScreen.MENU) }
            )
            GameScreen.COMPANY -> CompanyScreen(
                profile = profile,
                ownedCount = ownedBuses.size,
                drivers = drivers,
                history = history,
                onUpdateCompanyName = { vm.updateCompanyName(it) },
                onHireDriver = { name, skill -> vm.hireNewDriver(name, skill) },
                onCollectDriverIncome = { vm.collectDriverIncome(it) },
                onBack = { vm.navigateTo(GameScreen.MENU) }
            )
            GameScreen.SETTINGS -> SettingsScreen(
                settings = settings,
                currentTime = hud.timeOfDay,
                currentWeather = hud.weather,
                onUpdateSettings = { vm.updateSettings(it) },
                onSetTime = { vm.setTimeOfDay(it) },
                onSetWeather = { vm.setWeather(it) },
                onBack = { vm.navigateTo(GameScreen.MENU) }
            )
        }
    }
}
