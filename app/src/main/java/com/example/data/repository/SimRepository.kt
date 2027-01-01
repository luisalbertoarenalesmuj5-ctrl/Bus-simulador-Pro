package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.CompletedRouteEntity
import com.example.data.local.HiredDriverEntity
import com.example.data.local.OwnedBusEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SimDao
import com.example.data.model.BusSpec
import com.example.data.model.ControlStyle
import com.example.data.model.GraphicsQuality
import com.example.data.model.SimSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.simDataStore by preferencesDataStore(name = "bus_sim_settings")

class SimRepository(
    private val context: Context,
    private val dao: SimDao,
    private val config: ConfigRepository
) {
    private object Keys {
        val CONTROL_STYLE = stringPreferencesKey("control_style")
        val AUTO_GEARBOX = booleanPreferencesKey("auto_gearbox")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val SHOW_MINIMAP = booleanPreferencesKey("show_minimap")
        val SHOW_MIRRORS = booleanPreferencesKey("show_mirrors")
        val GT_LIVERY_ID = stringPreferencesKey("gt_livery_id")
        val GT_RACK_ENABLED = booleanPreferencesKey("gt_rack_enabled")
        val GT_EXHAUST_ENABLED = booleanPreferencesKey("gt_exhaust_enabled")
        val GT_BULLBAR_ENABLED = booleanPreferencesKey("gt_bullbar_enabled")
        val GT_NEON_ENABLED = booleanPreferencesKey("gt_neon_enabled")
    }

    val profileFlow: Flow<PlayerProfileEntity?> = dao.observeProfile()
    val ownedBusesFlow: Flow<List<OwnedBusEntity>> = dao.observeOwnedBuses()
    val driversFlow: Flow<List<HiredDriverEntity>> = dao.observeDrivers()
    val completedRoutesFlow: Flow<List<CompletedRouteEntity>> = dao.observeCompletedRoutes()

    val settingsFlow: Flow<SimSettings> = context.simDataStore.data.map { prefs ->
        SimSettings(
            controlStyle = runCatching {
                ControlStyle.valueOf(prefs[Keys.CONTROL_STYLE] ?: ControlStyle.WHEEL.name)
            }.getOrDefault(ControlStyle.WHEEL),
            autoGearbox = prefs[Keys.AUTO_GEARBOX] ?: true,
            graphicsQuality = runCatching {
                GraphicsQuality.valueOf(prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.ULTRA.name)
            }.getOrDefault(GraphicsQuality.ULTRA),
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.7f,
            showMinimap = prefs[Keys.SHOW_MINIMAP] ?: true,
            showMirrors = prefs[Keys.SHOW_MIRRORS] ?: true,
            gtLiveryId = prefs[Keys.GT_LIVERY_ID] ?: "raymundo",
            gtRackEnabled = prefs[Keys.GT_RACK_ENABLED] ?: true,
            gtExhaustEnabled = prefs[Keys.GT_EXHAUST_ENABLED] ?: true,
            gtBullbarEnabled = prefs[Keys.GT_BULLBAR_ENABLED] ?: true,
            gtNeonEnabled = prefs[Keys.GT_NEON_ENABLED] ?: true
        )
    }

    suspend fun ensureInitialized() {
        val existing = dao.getProfileOnce()
        val starter = config.getBus("urbano_gt42")
        if (existing == null) {
            dao.saveProfile(PlayerProfileEntity(activeBusId = starter.id))
            dao.upsertOwnedBus(
                OwnedBusEntity(
                    busId = starter.id,
                    primaryColorHex = starter.defaultPrimaryColor,
                    accentColorHex = starter.defaultAccentColor,
                    interiorTheme = "QUETZAL"
                )
            )
        } else {
            val oldRaymundo = dao.getOwnedBus("chicken_quetzal")
            val currentUrbano = dao.getOwnedBus(starter.id)
            if (currentUrbano == null) {
                dao.upsertOwnedBus(
                    OwnedBusEntity(
                        busId = starter.id,
                        primaryColorHex = oldRaymundo?.primaryColorHex ?: starter.defaultPrimaryColor,
                        accentColorHex = oldRaymundo?.accentColorHex ?: starter.defaultAccentColor,
                        interiorTheme = oldRaymundo?.interiorTheme ?: "QUETZAL",
                        engineLevel = oldRaymundo?.engineLevel ?: 1,
                        brakeLevel = oldRaymundo?.brakeLevel ?: 1,
                        fuelRatio = oldRaymundo?.fuelRatio ?: 0.92f,
                        damageRatio = oldRaymundo?.damageRatio ?: 0f
                    )
                )
            } else if (oldRaymundo != null) {
                // Preserve player upgrades/paint when migrating from deleted chicken_quetzal
                dao.upsertOwnedBus(
                    currentUrbano.copy(
                        primaryColorHex = oldRaymundo.primaryColorHex,
                        accentColorHex = oldRaymundo.accentColorHex,
                        interiorTheme = "QUETZAL",
                        engineLevel = maxOf(currentUrbano.engineLevel, oldRaymundo.engineLevel),
                        brakeLevel = maxOf(currentUrbano.brakeLevel, oldRaymundo.brakeLevel)
                    )
                )
            }
            if (oldRaymundo != null) {
                dao.reassignDriversBus("chicken_quetzal", starter.id)
                dao.deleteOwnedBus("chicken_quetzal")
            }
            if (existing.activeBusId == "chicken_quetzal" || config.buses.none { it.id == existing.activeBusId }) {
                dao.saveProfile(existing.copy(activeBusId = starter.id))
            }
        }
    }

    suspend fun saveProfile(profile: PlayerProfileEntity) = dao.saveProfile(profile)

    suspend fun updateCompanyName(name: String) {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.saveProfile(p.copy(companyName = name.trim().ifBlank { p.companyName }))
    }

    suspend fun setActiveBus(busId: String) {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.saveProfile(p.copy(activeBusId = busId))
    }

    suspend fun purchaseBus(spec: BusSpec): Boolean {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (p.credits < spec.price) return false
        dao.saveProfile(p.copy(credits = p.credits - spec.price, activeBusId = spec.id))
        dao.upsertOwnedBus(
            OwnedBusEntity(
                busId = spec.id,
                primaryColorHex = spec.defaultPrimaryColor,
                accentColorHex = spec.defaultAccentColor,
                interiorTheme = "CLASSIC"
            )
        )
        return true
    }

    suspend fun customizeBus(
        busId: String,
        primaryHex: String,
        accentHex: String,
        interiorTheme: String
    ) {
        val current = dao.getOwnedBus(busId) ?: return
        dao.upsertOwnedBus(
            current.copy(
                primaryColorHex = primaryHex,
                accentColorHex = accentHex,
                interiorTheme = interiorTheme
            )
        )
    }

    suspend fun upgradeBus(busId: String, isEngine: Boolean, cost: Int): Boolean {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        val current = dao.getOwnedBus(busId) ?: return false
        if (p.credits < cost) return false
        val updated = if (isEngine) {
            if (current.engineLevel >= 3) return false
            current.copy(engineLevel = current.engineLevel + 1)
        } else {
            if (current.brakeLevel >= 3) return false
            current.copy(brakeLevel = current.brakeLevel + 1)
        }
        dao.saveProfile(p.copy(credits = p.credits - cost))
        dao.upsertOwnedBus(updated)
        return true
    }

    suspend fun saveBusCondition(busId: String, fuelRatio: Float, damageRatio: Float) {
        val current = dao.getOwnedBus(busId) ?: return
        dao.upsertOwnedBus(
            current.copy(
                fuelRatio = fuelRatio.coerceIn(0f, 1f),
                damageRatio = damageRatio.coerceIn(0f, 1f)
            )
        )
    }

    suspend fun spendCredits(amount: Int): Boolean {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (p.credits < amount) return false
        dao.saveProfile(p.copy(credits = p.credits - amount))
        return true
    }

    suspend fun addCreditsAndXp(creditsDelta: Int, xpDelta: Int, kmDelta: Float = 0f, passengersDelta: Int = 0) {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        val newXp = p.xp + xpDelta
        val newLevel = 1 + (newXp / 400)
        dao.saveProfile(
            p.copy(
                credits = (p.credits + creditsDelta).coerceAtLeast(0),
                xp = newXp,
                level = newLevel,
                totalKm = p.totalKm + kmDelta,
                totalPassengers = p.totalPassengers + passengersDelta
            )
        )
    }

    suspend fun completeMission(
        missionId: String,
        title: String,
        reward: Int,
        xpReward: Int,
        passengers: Int,
        distanceKm: Float
    ) {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        val newXp = p.xp + xpReward
        val newLevel = 1 + (newXp / 400)
        dao.saveProfile(
            p.copy(
                credits = p.credits + reward,
                xp = newXp,
                level = newLevel,
                totalKm = p.totalKm + distanceKm,
                totalPassengers = p.totalPassengers + passengers,
                routesCompleted = p.routesCompleted + 1,
                reputation = (p.reputation + 0.04f).coerceAtMost(5.0f)
            )
        )
        dao.insertCompletedRoute(
            CompletedRouteEntity(
                missionId = missionId,
                title = title,
                reward = reward,
                passengers = passengers
            )
        )
    }

    suspend fun hireDriver(name: String, busId: String, skillLevel: Int, signBonus: Int): Boolean {
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (p.credits < signBonus) return false
        dao.saveProfile(p.copy(credits = p.credits - signBonus))
        dao.insertDriver(
            HiredDriverEntity(
                name = name,
                assignedBusId = busId,
                skillLevel = skillLevel,
                salaryPerTrip = 160 + skillLevel * 60
            )
        )
        return true
    }

    suspend fun collectDriverRevenue(driver: HiredDriverEntity, grossRevenue: Int) {
        val net = (grossRevenue - driver.salaryPerTrip).coerceAtLeast(180)
        dao.updateDriver(
            driver.copy(
                tripsCompleted = driver.tripsCompleted + 1,
                totalEarned = driver.totalEarned + net
            )
        )
        addCreditsAndXp(creditsDelta = net, xpDelta = 35, kmDelta = 3.2f, passengersDelta = 16)
    }

    suspend fun updateSettings(transform: (SimSettings) -> SimSettings) {
        context.simDataStore.edit { prefs ->
            val current = SimSettings(
                controlStyle = runCatching {
                    ControlStyle.valueOf(prefs[Keys.CONTROL_STYLE] ?: ControlStyle.WHEEL.name)
                }.getOrDefault(ControlStyle.WHEEL),
                autoGearbox = prefs[Keys.AUTO_GEARBOX] ?: true,
                graphicsQuality = runCatching {
                    GraphicsQuality.valueOf(prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.ULTRA.name)
                }.getOrDefault(GraphicsQuality.ULTRA),
                masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.7f,
                showMinimap = prefs[Keys.SHOW_MINIMAP] ?: true,
                showMirrors = prefs[Keys.SHOW_MIRRORS] ?: true,
                gtLiveryId = prefs[Keys.GT_LIVERY_ID] ?: "raymundo",
                gtRackEnabled = prefs[Keys.GT_RACK_ENABLED] ?: true,
                gtExhaustEnabled = prefs[Keys.GT_EXHAUST_ENABLED] ?: true,
                gtBullbarEnabled = prefs[Keys.GT_BULLBAR_ENABLED] ?: true,
                gtNeonEnabled = prefs[Keys.GT_NEON_ENABLED] ?: true
            )
            val next = transform(current)
            prefs[Keys.CONTROL_STYLE] = next.controlStyle.name
            prefs[Keys.AUTO_GEARBOX] = next.autoGearbox
            prefs[Keys.GRAPHICS_QUALITY] = next.graphicsQuality.name
            prefs[Keys.MASTER_VOLUME] = next.masterVolume
            prefs[Keys.SHOW_MINIMAP] = next.showMinimap
            prefs[Keys.SHOW_MIRRORS] = next.showMirrors
            prefs[Keys.GT_LIVERY_ID] = next.gtLiveryId
            prefs[Keys.GT_RACK_ENABLED] = next.gtRackEnabled
            prefs[Keys.GT_EXHAUST_ENABLED] = next.gtExhaustEnabled
            prefs[Keys.GT_BULLBAR_ENABLED] = next.gtBullbarEnabled
            prefs[Keys.GT_NEON_ENABLED] = next.gtNeonEnabled
        }
    }
}
