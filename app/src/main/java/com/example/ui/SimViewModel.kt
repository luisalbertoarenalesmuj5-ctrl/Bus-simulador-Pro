package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CompletedRouteEntity
import com.example.data.local.HiredDriverEntity
import com.example.data.local.OwnedBusEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SimDatabase
import com.example.data.model.ActiveMissionState
import com.example.data.model.BusSpec
import com.example.data.model.CityDef
import com.example.data.model.ContinentStage
import com.example.data.model.GameScreen
import com.example.data.model.HudSnapshot
import com.example.data.model.InteriorTheme
import com.example.data.model.RouteContract
import com.example.data.model.SimSettings
import com.example.data.model.WeatherType
import com.example.data.repository.ConfigRepository
import com.example.data.repository.SimRepository
import com.example.engine.audio.SimAudioEngine
import com.example.engine.world.GuatemalaWorld
import com.example.engine.world.SimControls
import com.example.engine.world.SimWorldSimulation
import com.example.engine.world.SimulationCallbacks
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SimViewModel(application: Application) : AndroidViewModel(application) {
    val config = ConfigRepository(application)
    private val db = SimDatabase.getInstance(application)
    val repo = SimRepository(application, db.simDao(), config)

    val controls = SimControls()
    val audio = SimAudioEngine()
    val world = GuatemalaWorld(config.cities)

    val profile: StateFlow<PlayerProfileEntity> = repo.profileFlow
        .combine(MutableStateFlow(Unit)) { p, _ -> p ?: PlayerProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity())

    val ownedBuses: StateFlow<List<OwnedBusEntity>> = repo.ownedBusesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val drivers: StateFlow<List<HiredDriverEntity>> = repo.driversFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val completedRoutes: StateFlow<List<CompletedRouteEntity>> = repo.completedRoutesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val settings: StateFlow<SimSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SimSettings())

    private val _currentScreen = MutableStateFlow(GameScreen.MENU)
    val currentScreen: StateFlow<GameScreen> = _currentScreen.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _activeMission = MutableStateFlow<ActiveMissionState?>(null)
    val activeMission: StateFlow<ActiveMissionState?> = _activeMission.asStateFlow()

    private val _showPauseDialog = MutableStateFlow(false)
    val showPauseDialog: StateFlow<Boolean> = _showPauseDialog.asStateFlow()

    private val _lastToast = MutableStateFlow("")
    val lastToast: StateFlow<String> = _lastToast.asStateFlow()

    private val _garageSelectedBusId = MutableStateFlow("urbano_gt42")
    val garageSelectedBusId: StateFlow<String> = _garageSelectedBusId.asStateFlow()

    val buses: List<BusSpec> = config.buses
    val stages: List<ContinentStage> = config.stages
    val cities: List<CityDef> = config.cities
    val missions: List<RouteContract> = config.missions

    val simulation: SimWorldSimulation

    init {
        val callbacks = object : SimulationCallbacks {
            override fun onMissionBoarded(count: Int) {
                val m = _activeMission.value ?: return
                _activeMission.value = m.copy(boardedCount = count)
            }

            override fun onMissionCompleted(mission: ActiveMissionState, netReward: Int, bonusTip: Int) {
                viewModelScope.launch {
                    repo.completeMission(
                        missionId = mission.contract.id,
                        title = mission.contract.title,
                        reward = netReward,
                        xpReward = mission.contract.xpReward,
                        passengers = mission.contract.passengers,
                        distanceKm = mission.contract.distanceKm
                    )
                    _activeMission.value = null
                    _lastToast.value = "Ruta completada • +Q$netReward (Propina Q$bonusTip)"
                }
            }

            override fun onSpendRequest(cost: Int, onApproved: () -> Unit) {
                viewModelScope.launch {
                    if (repo.spendCredits(cost)) {
                        onApproved()
                    } else {
                        simulation.showBanner("Fondos insuficientes (requiere Q$cost)")
                    }
                }
            }

            override fun onBannerMessage(message: String) {
                _lastToast.value = message
            }

            override fun onConditionPersist(busId: String, fuelRatio: Float, damageRatio: Float) {
                viewModelScope.launch {
                    repo.saveBusCondition(busId, fuelRatio, damageRatio)
                }
            }

            override fun onTicketDeskOpened() {
                navigateTo(GameScreen.ROUTES)
            }

            override fun onGarageOpened() {
                navigateTo(GameScreen.GARAGE)
            }

            override fun onFareCollected(amount: Int, passengerCount: Int) {
                viewModelScope.launch {
                    repo.addCreditsAndXp(creditsDelta = amount, xpDelta = 2, kmDelta = 0f, passengersDelta = passengerCount)
                }
            }
        }

        simulation = SimWorldSimulation(world, controls, audio, callbacks)
        audio.start()

        viewModelScope.launch {
            repo.ensureInitialized()
        }

        // Keep simulation synced with Room profile, active bus, and DataStore settings
        viewModelScope.launch {
            combine(profile, ownedBuses, settings) { p, owned, s ->
                Triple(p, owned, s)
            }.collect { (p, owned, s) ->
                simulation.settings = s
                val spec = config.getBus(p.activeBusId)
                val ob = owned.firstOrNull { it.busId == p.activeBusId }
                val theme = runCatching {
                    InteriorTheme.valueOf(ob?.interiorTheme ?: "CLASSIC")
                }.getOrDefault(InteriorTheme.CLASSIC)
                simulation.fleetColors = owned.associate { it.busId to it.primaryColorHex }
                simulation.applyBusState(
                    spec = spec,
                    primary = ob?.primaryColorHex ?: spec.defaultPrimaryColor,
                    accent = ob?.accentColorHex ?: spec.defaultAccentColor,
                    theme = theme,
                    engLvl = ob?.engineLevel ?: 1,
                    brkLvl = ob?.brakeLevel ?: 1,
                    fuel = ob?.fuelRatio ?: 0.92f,
                    damage = ob?.damageRatio ?: 0f
                )
            }
        }

        // Poll HUD snapshot at ~20Hz so Compose UI stays crisp without starving the GL thread
        viewModelScope.launch {
            while (isActive) {
                _hud.value = simulation.snapshot()
                delay(50L)
            }
        }
    }

    fun navigateTo(screen: GameScreen) {
        _currentScreen.value = screen
        simulation.isPlaying = (screen == GameScreen.PLAYING)
        simulation.isPaused = false
        _showPauseDialog.value = false
        if (screen == GameScreen.GARAGE) {
            _garageSelectedBusId.value = profile.value.activeBusId
        }
    }

    fun setPaused(paused: Boolean) {
        _showPauseDialog.value = paused
        simulation.isPaused = paused
    }

    fun selectGarageBus(busId: String) {
        _garageSelectedBusId.value = busId
    }

    fun purchaseOrEquipBus(spec: BusSpec) {
        viewModelScope.launch {
            val isOwned = ownedBuses.value.any { it.busId == spec.id }
            if (isOwned) {
                repo.setActiveBus(spec.id)
                _lastToast.value = "${spec.name} seleccionado como autobús activo"
            } else {
                val ok = repo.purchaseBus(spec)
                _lastToast.value = if (ok) {
                    audio.triggerChime()
                    "¡Compraste ${spec.name}!"
                } else {
                    "Fondos insuficientes para ${spec.name} (Q${spec.price})"
                }
            }
        }
    }

    fun applyBusCustomization(busId: String, primaryHex: String, accentHex: String, theme: InteriorTheme) {
        viewModelScope.launch {
            repo.customizeBus(busId, primaryHex, accentHex, theme.name)
            _lastToast.value = "Personalización guardada en el garaje"
        }
    }

    fun selectGtLivery(presetId: String) {
        val preset = com.example.data.model.findGtLivery(presetId)
        viewModelScope.launch {
            repo.updateSettings { it.copy(gtLiveryId = preset.id) }
            val ob = ownedBuses.value.firstOrNull { it.busId == "chicken_quetzal" }
            if (ob != null) {
                repo.customizeBus("chicken_quetzal", preset.primaryHex, preset.accentHex, ob.interiorTheme)
            }
            audio.triggerChime()
            _lastToast.value = "Librea ${preset.name} (${preset.route}) aplicada"
        }
    }

    fun toggleGtModPart(part: String) {
        viewModelScope.launch {
            repo.updateSettings { s ->
                when (part) {
                    "rack" -> s.copy(gtRackEnabled = !s.gtRackEnabled)
                    "exhaust" -> s.copy(gtExhaustEnabled = !s.gtExhaustEnabled)
                    "bullbar" -> s.copy(gtBullbarEnabled = !s.gtBullbarEnabled)
                    "neon" -> s.copy(gtNeonEnabled = !s.gtNeonEnabled)
                    else -> s
                }
            }
            audio.triggerChime()
        }
    }

    fun upgradeActiveBus(busId: String, isEngine: Boolean) {
        viewModelScope.launch {
            val ob = ownedBuses.value.firstOrNull { it.busId == busId } ?: return@launch
            val lvl = if (isEngine) ob.engineLevel else ob.brakeLevel
            val cost = 1200 * lvl
            val ok = repo.upgradeBus(busId, isEngine, cost)
            _lastToast.value = if (ok) {
                audio.triggerChime()
                if (isEngine) "Motor mejorado a Nivel ${lvl + 1}" else "Frenos mejorados a Nivel ${lvl + 1}"
            } else {
                if (lvl >= 3) "Nivel máximo alcanzado" else "Necesitas Q$cost para esta mejora"
            }
        }
    }

    fun startMission(contract: RouteContract) {
        val origin = config.getCity(contract.originId)
        val dest = config.getCity(contract.destinationId)
        val state = ActiveMissionState(contract = contract, originCity = origin, destinationCity = dest)
        _activeMission.value = state
        simulation.startMission(state)
        navigateTo(GameScreen.PLAYING)
    }

    fun startQuickChallenge() {
        val contract = missions.firstOrNull { it.id == "r_expreso_ca1" }
            ?: missions.firstOrNull { it.id == "r_desafio_cumbres" }
            ?: missions.firstOrNull()
            ?: return
        val origin = config.getCity(contract.originId)
        val dest = config.getCity(contract.destinationId)
        val state = ActiveMissionState(contract = contract, originCity = origin, destinationCity = dest)
        _activeMission.value = state
        simulation.startQuickHighwayChallenge(state)
        navigateTo(GameScreen.PLAYING)
    }

    fun travelToCity(cityId: String) {
        simulation.teleportToCity(cityId)
        navigateTo(GameScreen.PLAYING)
    }

    fun updateCompanyName(name: String) {
        viewModelScope.launch {
            repo.updateCompanyName(name)
            _lastToast.value = "Nombre de empresa actualizado"
        }
    }

    fun hireNewDriver(name: String, skillLevel: Int) {
        viewModelScope.launch {
            val activeBus = profile.value.activeBusId
            val bonus = 800 + skillLevel * 350
            val ok = repo.hireDriver(name, activeBus, skillLevel, bonus)
            _lastToast.value = if (ok) {
                audio.triggerChime()
                "$name contratado para tu empresa"
            } else {
                "Necesitas Q$bonus para contratar a $name"
            }
        }
    }

    fun collectDriverIncome(driver: HiredDriverEntity) {
        viewModelScope.launch {
            val gross = 420 + driver.skillLevel * 145
            repo.collectDriverRevenue(driver, gross)
            audio.triggerChime()
            _lastToast.value = "${driver.name} completó una ruta regional"
        }
    }

    fun setWeather(weather: WeatherType) {
        simulation.weather = weather
        simulation.showBanner("Clima cambiado a: ${weather.label}")
    }

    fun setTimeOfDay(hour: Float) {
        simulation.timeOfDay = hour.coerceIn(0f, 23.9f)
        simulation.autoTime = false
    }

    fun toggleAutoTime() {
        simulation.autoTime = !simulation.autoTime
    }

    fun updateSettings(transform: (SimSettings) -> SimSettings) {
        viewModelScope.launch {
            repo.updateSettings(transform)
        }
    }

    fun clearToast() {
        _lastToast.value = ""
    }

    override fun onCleared() {
        audio.stop()
        super.onCleared()
    }
}
