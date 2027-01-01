package com.example.engine.gl

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.model.BusSpec
import com.example.data.model.CameraMode
import com.example.data.model.PlayerMode
import com.example.data.model.WeatherType
import com.example.engine.world.BuildingStyle
import com.example.engine.world.InteriorType
import com.example.engine.world.SimWorldSimulation
import com.example.engine.world.TrafficKind
import com.example.engine.world.TreeType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class SimRenderer(
    private val context: Context,
    private val sim: SimWorldSimulation
) : GLSurfaceView.Renderer {

    @Volatile var garagePreviewMode: Boolean = false
    @Volatile var garageEngineView: Boolean = false
    @Volatile var garagePreviewBus: BusSpec? = null
    @Volatile var garagePreviewPrimaryHex: String = "#18C5B8"
    @Volatile var garagePreviewAccentHex: String = "#F5F7FA"
    private var garageOrbitDeg: Float = 28f

    private lateinit var worldShader: WorldShaderProgram
    private lateinit var skyShader: SkyShaderProgram
    private lateinit var skinnedShader: SkinnedShaderProgram
    private val textures = TextureAtlas()
    private var busShelterModel: GlbModel? = null
    private var activeBusModel: GlbModel? = null
    private var activeBusModelPath: String = ""
    private var garageBusModel: GlbModel? = null
    private var garageBusModelPath: String = ""
    private val depotBusModels = mutableMapOf<String, GlbModel>()
    private var depotLoadedCount = 0

    // Traffic GLBs
    private var sedanModel: GlbModel? = null
    private var taxiModel: GlbModel? = null
    private var suvModel: GlbModel? = null
    private var hatchbackModel: GlbModel? = null
    private var sportsCarModel: GlbModel? = null
    private var pickupModel: GlbModel? = null
    private var boxTruckModel: GlbModel? = null
    private var policeCarModel: GlbModel? = null
    private var deliveryVanModel: GlbModel? = null
    private var cargoTruck6x6Model: GlbModel? = null
    private var mrapModel: GlbModel? = null
    private var trafficCityBusModel: GlbModel? = null
    private var trafficCoachModel: GlbModel? = null
    private var trafficMinibusModel: GlbModel? = null

    // Environment & Prop GLBs
    private var pineTreeModel: GlbModel? = null
    private var oakTreeModel: GlbModel? = null
    private var fanPalmModel: GlbModel? = null
    private var roundBushModel: GlbModel? = null
    private var floweringShrubModel: GlbModel? = null
    private var streetLightModel: GlbModel? = null
    private var utilityPoleModel: GlbModel? = null
    private var stopSignModel: GlbModel? = null
    private var speedLimitSignModel: GlbModel? = null
    private var roadBarrierModel: GlbModel? = null
    private var roadWorksSignModel: GlbModel? = null
    private var trafficSignalModel: GlbModel? = null
    private var foodCartModel: GlbModel? = null
    private var vendingMachineModel: GlbModel? = null
    private var litterBinModel: GlbModel? = null
    private var dumpsterModel: GlbModel? = null
    private var billboardModel: GlbModel? = null
    private var fireHydrantModel: GlbModel? = null
    private var cornerCafeModel: GlbModel? = null
    private var familyHouseModel: GlbModel? = null
    private var mediterraneanVillaModel: GlbModel? = null
    private var townhousesModel: GlbModel? = null
    private var apartmentBlockModel: GlbModel? = null
    private var apartmentBlock02Model: GlbModel? = null
    private var supermarketModel: GlbModel? = null
    private var fountainPlazaModel: GlbModel? = null

    // World & Guatemala Cultural Landmark GLBs (CC BY 4.0, vinish.dev)
    private var colonialArcadeModel: GlbModel? = null
    private var plazaBandstandModel: GlbModel? = null
    private var paperBannersModel: GlbModel? = null
    private var trajineraBoatModel: GlbModel? = null
    private var stoneRuinHouseModel: GlbModel? = null
    private var llamaModel: GlbModel? = null
    private var classicCarModel: GlbModel? = null
    private var eiffelTowerModel: GlbModel? = null
    private var triumphalArchModel: GlbModel? = null
    private var acropolisTempleModel: GlbModel? = null
    private var romanForumModel: GlbModel? = null
    private var greekTheatreModel: GlbModel? = null
    private var brandenburgGateModel: GlbModel? = null
    private var greatWallTowerModel: GlbModel? = null
    private var cherryTreeModel: GlbModel? = null
    private var tukTukModel: GlbModel? = null
    private var greatPyramidModel: GlbModel? = null
    private var sphinxStatueModel: GlbModel? = null
    private var camelModel: GlbModel? = null
    private var medinaGateModel: GlbModel? = null
    private var petraFacadeModel: GlbModel? = null
    private var sydneyBridgeModel: GlbModel? = null
    private var harbourYachtModel: GlbModel? = null

    // Custom Guatemalan "Transportes Raymundo" mod kit + HD cockpit displays
    private val guatemalanBusMod = GuatemalanBusMod()
    private val gtCockpitArt = GuatemalanCockpitArt()
    private val gtCabinMesh = GuatemalanCabinMesh()

    // Rural Animal GLBs
    private var cowModel: GlbModel? = null
    private var horseModel: GlbModel? = null
    private var sheepModel: GlbModel? = null

    // Newly downloaded Realistic Houses, Playground & Extra Cars (CC BY 4.0, vinish.dev)
    private var modernHouseModel: GlbModel? = null
    private var bungalowModel: GlbModel? = null
    private var beachHouseModel: GlbModel? = null
    private var stoneCottageModel: GlbModel? = null
    private var victorianHouseModel: GlbModel? = null
    private var tinyHouseModel: GlbModel? = null
    private var logCabinModel: GlbModel? = null
    private var aFrameCabinModel: GlbModel? = null
    private var containerHomeModel: GlbModel? = null
    private var playgroundModel: GlbModel? = null
    private var raceCarModel: GlbModel? = null
    private var rallyCarModel: GlbModel? = null

    // Newly downloaded Pro Emergency Vehicles & Rigged Responders (CC BY 4.0, vinish.dev)
    private var ambulanceProModel: GlbModel? = null
    private var policeCarProModel: GlbModel? = null

    // Newly downloaded Colonial & Guatemalan Cultural GLBs (CC BY 4.0, vinish.dev)
    private var colonialHouseModel: GlbModel? = null
    private var flowerShopModel: GlbModel? = null
    private var clockTowerModel: GlbModel? = null
    private var townBandstandModel: GlbModel? = null

    // GPU-Skinned Animated Human Character GLBs (Idle / Walk / Run)
    private var driverModel: GlbSkinnedModel? = null
    private var casualWomanModel: GlbSkinnedModel? = null
    private var businessManModel: GlbSkinnedModel? = null
    private var soldierModel: GlbSkinnedModel? = null
    private var doctorModel: GlbSkinnedModel? = null
    private var businessWomanModel: GlbSkinnedModel? = null
    private var constructionWorkerModel: GlbSkinnedModel? = null
    private var runnerWomanModel: GlbSkinnedModel? = null
    private var patrolOfficerModel: GlbSkinnedModel? = null
    private var trafficOfficerModel: GlbSkinnedModel? = null
    private var fireCaptainModel: GlbSkinnedModel? = null
    private var stationFirefighterModel: GlbSkinnedModel? = null
    private var grandfatherModel: GlbSkinnedModel? = null
    private var retiredGardenerModel: GlbSkinnedModel? = null
    private var childModel: GlbSkinnedModel? = null
    private var oldManModel: GlbSkinnedModel? = null

    private var prevAyudanteZ: Float = 1.2f
    private var ayudanteFacingDeg: Float = 180f

    private var frameTimeSec: Float = 0f
    private var activeFogStart: Float = 60f
    private var activeFogEnd: Float = 260f
    private var viewportAspect: Float = 16f / 9f
    private var currentFovDeg: Float = 56f
    private var currentWorldWetness: Float = 0f
    private var lastObservedGear: com.example.data.model.Gear? = null
    private var shiftHandTimer: Float = 0f
    private var lastCockpitFrameNs: Long = 0L

    private fun glbPathForBus(busId: String): String = when (busId) {
        "urbano_gt42" -> "models/vintage_bus.glb"
        "microbus_atitlan" -> "models/minibus.glb"
        "escolar_amarillo" -> "models/school_bus.glb"
        "turistico_colonial" -> "models/touring_coach.glb"
        "pullman_intercity" -> "models/electric_bus.glb"
        "world_liner_vip" -> "models/double_decker_bus.glb"
        else -> "models/electric_bus.glb"
    }

    private fun ensureActiveBusModel(busId: String): GlbModel? {
        val path = glbPathForBus(busId)
        if (path != activeBusModelPath) {
            if (path == garageBusModelPath && garageBusModel != null) {
                val old = activeBusModel
                activeBusModel = garageBusModel
                activeBusModelPath = path
                garageBusModel = null
                garageBusModelPath = ""
                if (old !== activeBusModel) old?.release()
            } else {
                val old = activeBusModel
                if (old !== garageBusModel) old?.release()
                activeBusModel = GlbModel.loadFromAssets(context, path)
                activeBusModelPath = path
            }
        }
        return activeBusModel
    }

    private fun ensureGarageBusModel(busId: String): GlbModel? {
        val path = glbPathForBus(busId)
        if (path == activeBusModelPath && activeBusModel != null) return activeBusModel
        if (path != garageBusModelPath) {
            if (garageBusModel !== activeBusModel) garageBusModel?.release()
            garageBusModel = GlbModel.loadFromAssets(context, path)
            garageBusModelPath = path
        }
        return garageBusModel
    }

    // Reusable static meshes
    private lateinit var groundMesh: MeshData
    private lateinit var lakeMesh: MeshData
    private lateinit var asphaltRoadsMesh: MeshData
    private lateinit var cobbleRoadsMesh: MeshData
    private lateinit var sidewalksMesh: MeshData
    private lateinit var crosswalksMesh: MeshData
    private lateinit var modernBuildingsMesh: MeshData
    private lateinit var colonialBuildingsMesh: MeshData
    private lateinit var solidPropsMesh: MeshData
    private lateinit var emissiveBulbsMesh: MeshData
    private lateinit var unitBoxMesh: MeshData
    private lateinit var wheelMesh: MeshData
    private lateinit var shadowPlaneMesh: MeshData
    private lateinit var rainQuadMesh: MeshData
    private lateinit var skyQuadBuf: FloatBuffer

    // Matrices & scratch buffers (zero per-frame allocations)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val skyTop = FloatArray(3)
    private val skyHorizon = FloatArray(3)
    private val sunColor = FloatArray(3)
    private val ambientColor = FloatArray(3)
    private val fogColor = FloatArray(3)
    private val lightDir = FloatArray(3)
    private val camPos = FloatArray(3)
    private var camFwdX: Float = 0f
    private var camFwdZ: Float = -1f
    private var lastTimeNs = 0L

    private fun isVisible(x: Float, z: Float, maxDist: Float, pad: Float = 14f): Boolean {
        val dx = x - camPos[0]
        val dz = z - camPos[2]
        val dSq = dx * dx + dz * dz
        if (dSq > maxDist * maxDist) return false
        if (dSq < pad * pad) return true
        return (dx * camFwdX + dz * camFwdZ) > -pad
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(0.08f, 0.14f, 0.22f, 1f)

        // Clear all cached GL handles before reloading after any EGL context loss/recreation
        guatemalanBusMod.resetAfterContextLoss()
        gtCockpitArt.resetAfterContextLoss()
        gtCabinMesh.release()
        depotBusModels.clear()
        depotLoadedCount = 0

        worldShader = WorldShaderProgram()
        skyShader = SkyShaderProgram()
        skinnedShader = SkinnedShaderProgram()
        textures.createAll()
        guatemalanBusMod.load(context)
        gtCabinMesh.ensureBuilt()
        gtCockpitArt.ensureLoaded(sim.settings.gtLiveryId, context)

        buildSkyQuad()
        buildStaticWorldMeshes()
        buildDynamicPrimitiveMeshes()
        busShelterModel = GlbModel.loadFromAssets(context, "models/bus_shelter_with_light_box.glb")

        // Traffic vehicles (lightweight ~94-108 KB each)
        sedanModel = GlbModel.loadFromAssets(context, "models/sedan_01.glb")
        taxiModel = GlbModel.loadFromAssets(context, "models/taxi_01.glb")
        suvModel = GlbModel.loadFromAssets(context, "models/suv_01.glb")
        hatchbackModel = GlbModel.loadFromAssets(context, "models/hatchback_01.glb")
        sportsCarModel = GlbModel.loadFromAssets(context, "models/sports_car_01.glb")
        pickupModel = GlbModel.loadFromAssets(context, "models/pickup_truck_01.glb")
        boxTruckModel = GlbModel.loadFromAssets(context, "models/box_truck_01.glb")
        policeCarModel = GlbModel.loadFromAssets(context, "models/police_car_01.glb")
        deliveryVanModel = GlbModel.loadFromAssets(context, "models/delivery_van_01.glb")
        cargoTruck6x6Model = GlbModel.loadFromAssets(context, "models/cargo_truck_6x6.glb")
        mrapModel = GlbModel.loadFromAssets(context, "models/mrap_4x4.glb")
        trafficCityBusModel = GlbModel.loadFromAssets(context, "models/city_bus.glb")
        trafficCoachModel = GlbModel.loadFromAssets(context, "models/touring_coach.glb")
        trafficMinibusModel = GlbModel.loadFromAssets(context, "models/minibus.glb")

        // Environment, trees, street props & landmark buildings
        pineTreeModel = GlbModel.loadFromAssets(context, "models/pine_tree.glb")
        oakTreeModel = GlbModel.loadFromAssets(context, "models/oak_tree.glb")
        fanPalmModel = GlbModel.loadFromAssets(context, "models/fan_palm.glb")
        roundBushModel = GlbModel.loadFromAssets(context, "models/round_bush.glb")
        floweringShrubModel = GlbModel.loadFromAssets(context, "models/flowering_shrub.glb")
        streetLightModel = GlbModel.loadFromAssets(context, "models/street_light.glb")
        utilityPoleModel = GlbModel.loadFromAssets(context, "models/utility_pole.glb")
        stopSignModel = GlbModel.loadFromAssets(context, "models/stop_sign.glb")
        speedLimitSignModel = GlbModel.loadFromAssets(context, "models/speed_limit_sign.glb")
        roadBarrierModel = GlbModel.loadFromAssets(context, "models/road_barrier.glb")
        roadWorksSignModel = GlbModel.loadFromAssets(context, "models/road_works_sign.glb")
        trafficSignalModel = GlbModel.loadFromAssets(context, "models/traffic_signal.glb")
        foodCartModel = GlbModel.loadFromAssets(context, "models/food_cart.glb")
        vendingMachineModel = GlbModel.loadFromAssets(context, "models/vending_machine.glb")
        litterBinModel = GlbModel.loadFromAssets(context, "models/litter_bin.glb")
        dumpsterModel = GlbModel.loadFromAssets(context, "models/dumpster.glb")
        billboardModel = GlbModel.loadFromAssets(context, "models/billboard.glb")
        fireHydrantModel = GlbModel.loadFromAssets(context, "models/fire_hydrant.glb")
        cornerCafeModel = GlbModel.loadFromAssets(context, "models/corner_cafe.glb")
        familyHouseModel = GlbModel.loadFromAssets(context, "models/family_house.glb")
        mediterraneanVillaModel = GlbModel.loadFromAssets(context, "models/mediterranean_villa.glb")
        townhousesModel = GlbModel.loadFromAssets(context, "models/townhouses.glb")
        apartmentBlockModel = GlbModel.loadFromAssets(context, "models/apartment_block_01.glb")
        apartmentBlock02Model = GlbModel.loadFromAssets(context, "models/apartment_block_02.glb")
        supermarketModel = GlbModel.loadFromAssets(context, "models/supermarket.glb")
        fountainPlazaModel = GlbModel.loadFromAssets(context, "models/fountain_plaza.glb")

        // World & Guatemala cultural landmarks (all continents, CC BY 4.0)
        colonialArcadeModel = GlbModel.loadFromAssets(context, "models/colonial_arcade.glb")
        plazaBandstandModel = GlbModel.loadFromAssets(context, "models/plaza_bandstand.glb")
        paperBannersModel = GlbModel.loadFromAssets(context, "models/paper_banners.glb")
        trajineraBoatModel = GlbModel.loadFromAssets(context, "models/trajinera_boat.glb")
        stoneRuinHouseModel = GlbModel.loadFromAssets(context, "models/stone_ruin_house.glb")
        llamaModel = GlbModel.loadFromAssets(context, "models/llama.glb")
        classicCarModel = GlbModel.loadFromAssets(context, "models/classic_car.glb")
        eiffelTowerModel = GlbModel.loadFromAssets(context, "models/eiffel_tower.glb")
        triumphalArchModel = GlbModel.loadFromAssets(context, "models/triumphal_arch.glb")
        acropolisTempleModel = GlbModel.loadFromAssets(context, "models/acropolis_temple.glb")
        romanForumModel = GlbModel.loadFromAssets(context, "models/roman_forum.glb")
        greekTheatreModel = GlbModel.loadFromAssets(context, "models/greek_theatre.glb")
        brandenburgGateModel = GlbModel.loadFromAssets(context, "models/brandenburg_gate.glb")
        greatWallTowerModel = GlbModel.loadFromAssets(context, "models/great_wall_tower.glb")
        cherryTreeModel = GlbModel.loadFromAssets(context, "models/cherry_tree.glb")
        tukTukModel = GlbModel.loadFromAssets(context, "models/tuk_tuk.glb")
        greatPyramidModel = GlbModel.loadFromAssets(context, "models/great_pyramid.glb")
        sphinxStatueModel = GlbModel.loadFromAssets(context, "models/sphinx_statue.glb")
        camelModel = GlbModel.loadFromAssets(context, "models/camel.glb")
        medinaGateModel = GlbModel.loadFromAssets(context, "models/medina_gate.glb")
        petraFacadeModel = GlbModel.loadFromAssets(context, "models/petra_facade.glb")
        sydneyBridgeModel = GlbModel.loadFromAssets(context, "models/sydney_bridge.glb")
        harbourYachtModel = GlbModel.loadFromAssets(context, "models/harbour_yacht.glb")

        // Rural animals
        cowModel = GlbModel.loadFromAssets(context, "models/cow.glb")
        horseModel = GlbModel.loadFromAssets(context, "models/horse.glb")
        sheepModel = GlbModel.loadFromAssets(context, "models/sheep.glb")

        // Expanded realistic residential houses, cabins, playgrounds & sporty traffic cars
        modernHouseModel = GlbModel.loadFromAssets(context, "models/modern_house.glb")
        bungalowModel = GlbModel.loadFromAssets(context, "models/bungalow.glb")
        beachHouseModel = GlbModel.loadFromAssets(context, "models/beach_house.glb")
        stoneCottageModel = GlbModel.loadFromAssets(context, "models/stone_cottage.glb")
        victorianHouseModel = GlbModel.loadFromAssets(context, "models/victorian_house.glb")
        tinyHouseModel = GlbModel.loadFromAssets(context, "models/tiny_house.glb")
        logCabinModel = GlbModel.loadFromAssets(context, "models/log_cabin.glb")
        aFrameCabinModel = GlbModel.loadFromAssets(context, "models/a_frame_cabin.glb")
        containerHomeModel = GlbModel.loadFromAssets(context, "models/container_home.glb")
        playgroundModel = GlbModel.loadFromAssets(context, "models/playground.glb")
        raceCarModel = GlbModel.loadFromAssets(context, "models/race_car_01.glb")
        rallyCarModel = GlbModel.loadFromAssets(context, "models/rally_car_01.glb")

        // Pro Emergency Vehicles (realistic interior ambulance & pursuit police car!)
        ambulanceProModel = GlbModel.loadFromAssets(context, "models/ambulance_pro.glb")
        policeCarProModel = GlbModel.loadFromAssets(context, "models/police_car_pro.glb")

        // Colonial & Guatemalan Cultural GLBs (Antigua, Xela, Cobán, Capital, Plazas)
        colonialHouseModel = GlbModel.loadFromAssets(context, "models/colonial_house.glb")
        flowerShopModel = GlbModel.loadFromAssets(context, "models/flower_shop.glb")
        clockTowerModel = GlbModel.loadFromAssets(context, "models/clock_tower.glb")
        townBandstandModel = GlbModel.loadFromAssets(context, "models/town_bandstand.glb")

        // Animated human characters (Idle / Walk / Run skeletal animations)
        driverModel = GlbSkinnedModel.loadFromAssets(context, "models/casual_man.glb")
        casualWomanModel = GlbSkinnedModel.loadFromAssets(context, "models/casual_woman.glb")
        businessManModel = GlbSkinnedModel.loadFromAssets(context, "models/business_man.glb")
        soldierModel = GlbSkinnedModel.loadFromAssets(context, "models/soldier.glb")
        doctorModel = GlbSkinnedModel.loadFromAssets(context, "models/doctor.glb")
        businessWomanModel = GlbSkinnedModel.loadFromAssets(context, "models/business_woman.glb")
        constructionWorkerModel = GlbSkinnedModel.loadFromAssets(context, "models/construction_worker.glb")
        runnerWomanModel = GlbSkinnedModel.loadFromAssets(context, "models/runner_woman.glb")
        patrolOfficerModel = GlbSkinnedModel.loadFromAssets(context, "models/patrol_officer.glb")
        trafficOfficerModel = GlbSkinnedModel.loadFromAssets(context, "models/traffic_officer.glb")
        fireCaptainModel = GlbSkinnedModel.loadFromAssets(context, "models/fire_captain.glb")
        stationFirefighterModel = GlbSkinnedModel.loadFromAssets(context, "models/station_firefighter.glb")
        grandfatherModel = GlbSkinnedModel.loadFromAssets(context, "models/grandfather_with_cane.glb")
        retiredGardenerModel = GlbSkinnedModel.loadFromAssets(context, "models/retired_gardener.glb")
        childModel = GlbSkinnedModel.loadFromAssets(context, "models/child.glb")
        oldManModel = GlbSkinnedModel.loadFromAssets(context, "models/old_man.glb")

        val startId = sim.activeBusSpec?.id ?: "urbano_gt42"
        activeBusModelPath = ""
        garageBusModelPath = ""
        activeBusModel = null
        garageBusModel = null
        ensureActiveBusModel(startId)
        lastTimeNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportAspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, currentFovDeg, viewportAspect, 0.35f, 900f)
    }

    private fun buildSkyQuad() {
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuadBuf = ByteBuffer.allocateDirect(quad.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        skyQuadBuf.put(quad)
        skyQuadBuf.position(0)
    }

    private fun buildDynamicPrimitiveMeshes() {
        unitBoxMesh = MeshBuilder(1024).apply {
            addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
        }.build()

        wheelMesh = MeshBuilder(2048).apply {
            addWheelX(radius = 0.52f, width = 0.36f, segments = 12)
        }.build()

        shadowPlaneMesh = MeshBuilder(256).apply {
            addPlaneY(0f, 0.04f, 0f, 1f, 1f, 1f, 1f, 1f)
        }.build()

        rainQuadMesh = MeshBuilder(128).apply {
            quad(-0.025f, 0f, 0f, 0f, 0f, 0.025f, 0f, 0f, 1f, 0f, 0.025f, 1.4f, 0f, 1f, 1f, -0.025f, 1.4f, 0f, 0f, 1f, 0f, 0f, 1f, 0.78f, 0.88f, 1f)
        }.build()
    }

    private fun buildStaticWorldMeshes() {
        val w = sim.world

        // Terrain covering expanded Guatemala world
        groundMesh = MeshBuilder(512).apply {
            addPlaneY(-20f, 0f, 70f, 2400f, 2400f, 0.92f, 0.98f, 0.88f, 108f, 108f)
        }.build()

        // Lake Atitlán
        lakeMesh = MeshBuilder(512).apply {
            addPlaneY(w.lakeX, 0.02f, w.lakeZ, w.lakeW, w.lakeD, 0.95f, 1f, 1f, 10f, 12f)
        }.build()

        // Roads separated by texture with subtle Y-stagger to completely eliminate intersection z-fighting!
        val asphaltMb = MeshBuilder(24576)
        val cobbleMb = MeshBuilder(4096)
        val sidewalkMb = MeshBuilder(16384)
        val crosswalkMb = MeshBuilder(16384)

        w.roads.forEachIndexed { idx, r ->
            val yStagger = 0.030f + (idx % 7) * 0.0009f
            if (r.isCobble) {
                cobbleMb.addRoadSegment(r.x1, r.z1, r.x2, r.z2, r.width, yStagger + 0.002f, 1f, 1f, 1f, 9f)
            } else {
                asphaltMb.addRoadSegment(r.x1, r.z1, r.x2, r.z2, r.width, yStagger, 1f, 1f, 1f, 12f)
            }
        }
        // Smooth octagonal junction caps seal every corner & diagonal curve seamlessly
        for (j in w.junctions) {
            val target = if (j.isCobble) cobbleMb else asphaltMb
            target.addCylinderY(j.x, 0.022f, j.z, j.radius, 0.017f, 10, 0.24f, 0.26f, 0.29f)
        }
        // Raised concrete sidewalks along city streets (visual pedestrian safe zones!)
        for (sw in w.sidewalks) {
            val dx = sw.x2 - sw.x1
            val dz = sw.z2 - sw.z1
            val len = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
            val ux = dx / len
            val uz = dz / len
            val nx = -uz * (sw.width * 0.5f)
            val nz = ux * (sw.width * 0.5f)
            val yTop = 0.095f
            sidewalkMb.quad(
                sw.x1 - nx, yTop, sw.z1 - nz, 0f, 0f,
                sw.x1 + nx, yTop, sw.z1 + nz, 1f, 0f,
                sw.x2 + nx, yTop, sw.z2 + nz, 1f, len / 6f,
                sw.x2 - nx, yTop, sw.z2 - nz, 0f, len / 6f,
                0f, 1f, 0f, 0.72f, 0.74f, 0.76f
            )
            // Subtle curb strips on both edges
            val cx1 = -uz * (sw.width * 0.52f)
            val cz1 = ux * (sw.width * 0.52f)
            sidewalkMb.quad(sw.x1 - cx1, 0.01f, sw.z1 - cz1, 0f, 0f, sw.x1 - cx1, yTop, sw.z1 - cz1, 0f, 1f, sw.x2 - cx1, yTop, sw.z2 - cz1, 1f, 1f, sw.x2 - cx1, 0.01f, sw.z2 - cz1, 1f, 0f, -nx, 0f, -nz, 0.55f, 0.57f, 0.60f)
            sidewalkMb.quad(sw.x2 + cx1, 0.01f, sw.z2 + cz1, 0f, 0f, sw.x2 + cx1, yTop, sw.z2 + cz1, 0f, 1f, sw.x1 + cx1, yTop, sw.z1 + cz1, 1f, 1f, sw.x1 + cx1, 0.01f, sw.z1 + cz1, 1f, 0f, nx, 0f, nz, 0.55f, 0.57f, 0.60f)
        }
        // Raised concrete boarding pads & yellow-charcoal no-parking curb markings under EVERY off-road bus shelter
        for (sh in w.busShelters) {
            val isSide = abs(sh.rotYDeg) == 90f
            val pw = if (isSide) 4.4f else 7.2f
            val pd = if (isSide) 7.2f else 4.4f
            sidewalkMb.addBox(sh.x, 0.055f, sh.z, pw, 0.09f, pd, 0.68f, 0.72f, 0.76f)
            // Alternating crisp yellow/charcoal curb safety blocks along the roadside edge of the boarding pad
            val segCount = 6
            val segLen = 7.2f / segCount
            val roadEdgeDir = if (sh.rotYDeg == 180f) -1f else if (sh.rotYDeg == 0f) 1f else if (sh.rotYDeg == -90f) -1f else 1f
            for (k in 0 until segCount) {
                val isYellow = (k % 2 == 0)
                val cr = if (isYellow) 0.94f else 0.19f
                val cg = if (isYellow) 0.74f else 0.21f
                val cb = if (isYellow) 0.14f else 0.24f
                val along = -3.6f + segLen * (k + 0.5f)
                if (isSide) {
                    sidewalkMb.addBox(sh.x + roadEdgeDir * 2.18f, 0.068f, sh.z + along, 0.16f, 0.11f, segLen * 0.98f, cr, cg, cb)
                } else {
                    sidewalkMb.addBox(sh.x + along, 0.068f, sh.z + roadEdgeDir * 2.18f, segLen * 0.98f, 0.11f, 0.16f, cr, cg, cb)
                }
            }
        }
        // Zebra crosswalk stripes & stop lines at every signalized intersection
        for (cw in w.crosswalks) {
            val stripes = 5
            val step = (cw.roadWidth - 1.6f) / stripes
            for (s in 0 until stripes) {
                val off = -cw.roadWidth * 0.5f + 1.4f + s * step
                if (cw.axis == "NS") {
                    crosswalkMb.addBox(cw.x + off, 0.046f, cw.z, 0.68f, 0.02f, 2.5f, 0.96f, 0.97f, 0.98f)
                } else {
                    crosswalkMb.addBox(cw.x, 0.046f, cw.z + off, 2.5f, 0.02f, 0.68f, 0.96f, 0.97f, 0.98f)
                }
            }
            // Yellow curb tactile warning bar on each side of crosswalk
            val half = cw.roadWidth * 0.5f + 0.3f
            if (cw.axis == "NS") {
                crosswalkMb.addBox(cw.x - half, 0.052f, cw.z, 0.45f, 0.03f, 2.7f, 0.95f, 0.78f, 0.16f)
                crosswalkMb.addBox(cw.x + half, 0.052f, cw.z, 0.45f, 0.03f, 2.7f, 0.95f, 0.78f, 0.16f)
            } else {
                crosswalkMb.addBox(cw.x, 0.052f, cw.z - half, 2.7f, 0.03f, 0.45f, 0.95f, 0.78f, 0.16f)
                crosswalkMb.addBox(cw.x, 0.052f, cw.z + half, 2.7f, 0.03f, 0.45f, 0.95f, 0.78f, 0.16f)
            }
        }
        // Central terminal apron + gas pads
        asphaltMb.addPlaneY(10f, 0.020f, -8f, 34f, 22f, 0.85f, 0.86f, 0.88f, 2f, 2f)
        asphaltMb.addPlaneY(14f, 0.020f, 44f, 18f, 16f, 0.85f, 0.86f, 0.88f, 1f, 1f)
        // Base Central de Buses paved courtyard & entrance apron
        asphaltMb.addPlaneY(130f, 0.021f, -42.5f, 92f, 71f, 0.82f, 0.85f, 0.88f, 6f, 5f)
        asphaltMb.addPlaneY(130f, 0.021f, -5.5f, 34f, 11f, 0.82f, 0.85f, 0.88f, 2f, 1f)
        asphaltRoadsMesh = asphaltMb.build()
        cobbleRoadsMesh = cobbleMb.build()
        sidewalksMesh = sidewalkMb.build()
        crosswalksMesh = crosswalkMb.build()

        // Buildings grouped by facade texture
        val modMb = MeshBuilder(16384)
        val colMb = MeshBuilder(16384)
        val propsMb = MeshBuilder(65536)
        val bulbsMb = MeshBuilder(8192)

        for (b in w.buildings) {
            // Skip primitive boxes for landmarks rendered with detailed real GLB models
            if (b.id == "gt_cafe" || b.id == "ant_house1" || b.id == "ant_house2" || b.id == "ant_house3" ||
                b.id == "pan_cafe" || b.id == "chiq_t1" ||
                b.id == "gt_t1" || b.id == "gt_t2" || b.id == "gt_t3" || b.id == "gt_t4" ||
                b.id == "ant_market" || b.id == "esc_market"
            ) {
                if (b.explorable) {
                    bulbsMb.addBox(
                        b.x + b.doorOffsetX, 2.75f, b.z + b.doorOffsetZ,
                        1.8f, 0.28f, 0.48f,
                        0.12f, 0.92f, 0.85f
                    )
                }
                continue
            }
            val targetMb = when (b.style) {
                BuildingStyle.MODERN_TOWER, BuildingStyle.TERMINAL, BuildingStyle.BORDER_BOOTH -> modMb
                BuildingStyle.COLONIAL_HOUSE, BuildingStyle.MARKET, BuildingStyle.SCHOOL -> colMb
                else -> propsMb
            }
            targetMb.addBox(
                b.x, b.h * 0.5f, b.z, b.w, b.h, b.d,
                b.r, b.g, b.b,
                uScale = (b.w / 8f).coerceAtLeast(1f),
                vScale = (b.h / 8f).coerceAtLeast(1f)
            )
            // Roof cap / overhang
            propsMb.addBox(b.x, b.h + 0.45f, b.z, b.w + 0.9f, 0.9f, b.d + 0.9f, b.roofR, b.roofG, b.roofB)

            // Gas station canopy overhang
            if (b.style == BuildingStyle.GAS_STATION) {
                propsMb.addBox(b.x - 7f, 4.8f, b.z, 9.5f, 0.65f, 10.5f, 0.95f, 0.58f, 0.12f)
                propsMb.addBox(b.x - 10.2f, 2.4f, b.z - 3.6f, 0.55f, 4.8f, 0.55f, 0.85f, 0.88f, 0.90f)
                propsMb.addBox(b.x - 10.2f, 2.4f, b.z + 3.6f, 0.55f, 4.8f, 0.55f, 0.85f, 0.88f, 0.90f)
                // Fuel pumps
                propsMb.addBox(b.x - 7.5f, 0.95f, b.z, 1.0f, 1.9f, 0.7f, 0.85f, 0.16f, 0.16f)
                propsMb.addBox(b.x - 7.5f, 0.95f, b.z + 3f, 1.0f, 1.9f, 0.7f, 0.12f, 0.62f, 0.56f)
            }

            // Door frame marker for explorable buildings
            if (b.explorable) {
                propsMb.addBox(
                    b.x + b.doorOffsetX, 1.25f, b.z + b.doorOffsetZ,
                    1.6f, 2.5f, 0.45f,
                    0.34f, 0.22f, 0.12f
                )
                bulbsMb.addBox(
                    b.x + b.doorOffsetX, 2.75f, b.z + b.doorOffsetZ,
                    1.8f, 0.28f, 0.48f,
                    0.12f, 0.92f, 0.85f
                )
            }
        }

        // Photo-accurate Antigua Guatemala & ALL Guatemalan Cultural Landmarks (batched, zero extra draw calls!)
        GuatemalaArchitectureBuilder.buildAll(w, colMb, propsMb, bulbsMb)

        // Border checkpoint canopy at Pedro de Alvarado (220, 310)
        propsMb.addBox(220f, 5.8f, 310f, 6.2f, 0.7f, 16f, 0.12f, 0.36f, 0.54f)
        propsMb.addBox(220f, 2.9f, 303f, 0.8f, 5.8f, 0.8f, 0.86f, 0.88f, 0.90f)
        propsMb.addBox(220f, 2.9f, 317f, 0.8f, 5.8f, 0.8f, 0.86f, 0.88f, 0.90f)

        // Panajachel wooden pier into Lake Atitlán
        propsMb.addBox(-382f, 0.5f, 120f, 28f, 0.4f, 4.8f, 0.52f, 0.35f, 0.20f)

        // Base Central de Buses — Cochera Principal (perimeter walls, entrance arch, 7-bay hangar canopy & lane stripes)
        // Perimeter concrete walls with wide 32m open entrance gate (x = 114..146, z = -9)
        propsMb.addBox(84f, 1.4f, -43.5f, 0.9f, 2.8f, 70f, 0.66f, 0.70f, 0.74f)   // West wall
        propsMb.addBox(176f, 1.4f, -43.5f, 0.9f, 2.8f, 70f, 0.66f, 0.70f, 0.74f)  // East wall
        propsMb.addBox(130f, 1.8f, -78f, 93f, 3.6f, 1.1f, 0.56f, 0.60f, 0.64f)    // North wall
        propsMb.addBox(99f, 1.2f, -9f, 30f, 2.4f, 0.8f, 0.66f, 0.70f, 0.74f)      // Front-left wall
        propsMb.addBox(161f, 1.2f, -9f, 30f, 2.4f, 0.8f, 0.66f, 0.70f, 0.74f)     // Front-right wall
        // Entrance arch & illuminated signage beam
        propsMb.addBox(114f, 4.0f, -9f, 1.6f, 8.0f, 1.6f, 0.14f, 0.20f, 0.28f)
        propsMb.addBox(146f, 4.0f, -9f, 1.6f, 8.0f, 1.6f, 0.14f, 0.20f, 0.28f)
        propsMb.addBox(130f, 7.6f, -9f, 34f, 1.8f, 2.2f, 0.08f, 0.36f, 0.44f)
        bulbsMb.addBox(130f, 7.6f, -7.75f, 26f, 0.7f, 0.25f, 0.12f, 0.95f, 0.88f)
        bulbsMb.addBox(130f, 7.6f, -10.25f, 26f, 0.7f, 0.25f, 0.12f, 0.95f, 0.88f)
        // Grand covered hangar roof over the 7 bus parking bays (z = -58, 6.8m clear height!)
        propsMb.addBox(130f, 7.2f, -58f, 88f, 0.75f, 23f, 0.16f, 0.24f, 0.32f)
        propsMb.addBox(130f, 7.68f, -46.8f, 88f, 0.55f, 0.7f, 0.09f, 0.64f, 0.58f) // Teal fascia trim
        val hangarPillarsX = floatArrayOf(87f, 112f, 136f, 160f, 173f)
        for (px in hangarPillarsX) {
            propsMb.addBox(px, 3.6f, -47.5f, 0.7f, 7.2f, 0.7f, 0.78f, 0.82f, 0.86f)
            propsMb.addBox(px, 3.6f, -68.5f, 0.7f, 7.2f, 0.7f, 0.78f, 0.82f, 0.86f)
        }
        // Emissive ceiling strips + yellow bay floor lines for all 7 bus bays
        for (bay in w.depotBays) {
            propsMb.addBox(bay.x - 4.8f, 0.05f, -58f, 0.28f, 0.04f, 16.5f, 0.95f, 0.74f, 0.14f)
            propsMb.addBox(bay.x + 4.8f, 0.05f, -58f, 0.28f, 0.04f, 16.5f, 0.95f, 0.74f, 0.14f)
            propsMb.addBox(bay.x, 0.05f, -66.5f, 4.2f, 0.04f, 0.45f, 0.95f, 0.74f, 0.14f)
            bulbsMb.addBox(bay.x, 6.72f, -58f, 0.55f, 0.16f, 8.5f, 0.96f, 0.96f, 0.88f)
        }

        // Volcano silhouettes
        for (v in w.volcanoes) {
            propsMb.addCone(v.x, -2f, v.z, v.radius, v.height, 14, 0.24f, 0.34f, 0.28f)
            if (v.activeGlow) {
                bulbsMb.addCone(v.x, v.height - 6f, v.z, 12f, 8f, 10, 0.98f, 0.36f, 0.08f)
            } else {
                // Mist cap / dark rocky cone peak
                propsMb.addCone(v.x, v.height - 20f, v.z, v.radius * 0.20f, 20f, 12, 0.34f, 0.36f, 0.42f)
            }
        }

        // Trees, street lamps, and STOP/SPEED_LIMIT signs are rendered as real 3D GLBs in drawWorldProps()
        // Keep simple painted boards only for CITY_SIGN and CHECKPOINT markers
        // STOP, SPEED_LIMIT, DIRECTION, and WARNING are rendered dynamically in 3D in drawWorldGlbProps()
        for (s in w.signs) {
            if (s.kind.name == "STOP" || s.kind.name == "SPEED_LIMIT" ||
                s.kind.name == "DIRECTION" || s.kind.name == "WARNING"
            ) continue
            propsMb.addCylinderY(s.x, 0f, s.z, 0.08f, 3.2f, 6, 0.65f, 0.68f, 0.72f)
            val sr = if (s.kind.name == "CHECKPOINT") 0.96f else 0.09f
            val sg = if (s.kind.name == "CHECKPOINT") 0.68f else 0.58f
            val sb = if (s.kind.name == "CHECKPOINT") 0.12f else 0.42f
            propsMb.addBox(s.x, 3.3f, s.z, 1.4f, 0.9f, 0.16f, sr, sg, sb)
        }

        modernBuildingsMesh = modMb.build()
        colonialBuildingsMesh = colMb.build()
        solidPropsMesh = propsMb.build()
        emissiveBulbsMesh = bulbsMb.build()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastTimeNs = now

        if (garagePreviewMode) {
            garageOrbitDeg = (garageOrbitDeg + dt * 22f) % 360f
            drawGaragePreview()
            return
        }

        sim.step(dt)

        computeLightingAndSky()
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (sim.playerMode == PlayerMode.IN_INTERIOR) {
            drawInteriorScene()
            return
        }

        drawSkyDome()
        setupCamera()
        // Dynamic speed-sensitive FOV kick for exhilarating highway realism
        val speedNorm = if (sim.isPlaying && sim.playerMode == PlayerMode.DRIVING) {
            (kotlin.math.abs(sim.speedMs) / 28f).coerceIn(0f, 1f)
        } else 0f
        val inCockpit = sim.playerMode == PlayerMode.DRIVING && (sim.cameraMode == CameraMode.COCKPIT || sim.cameraMode == CameraMode.PASSENGER || sim.inBusAisle)
        val targetFov = when {
            sim.isPlaying && sim.playerMode == PlayerMode.DRIVING && sim.cameraMode == CameraMode.CHASE -> 55f + speedNorm * 8.0f
            sim.isPlaying && sim.playerMode == PlayerMode.DRIVING && sim.cameraMode == CameraMode.CINEMATIC -> 50f + speedNorm * 4.5f
            sim.playerMode == PlayerMode.DRIVING && sim.cameraMode == CameraMode.PASSENGER -> 64f + speedNorm * 2.5f
            inCockpit -> 70f + speedNorm * 4.0f
            else -> 56f
        }
        currentFovDeg += (targetFov - currentFovDeg) * 0.08f
        val nearPlane = if (inCockpit) 0.12f else 0.35f
        Matrix.perspectiveM(projMatrix, 0, currentFovDeg, viewportAspect, nearPlane, 900f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        worldShader.use()
        GLES20.glUniform3fv(worldShader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3fv(worldShader.uLightColor, 1, sunColor, 0)
        GLES20.glUniform3fv(worldShader.uAmbientColor, 1, ambientColor, 0)
        GLES20.glUniform3fv(worldShader.uFogColor, 1, fogColor, 0)
        val drawDist = sim.settings.graphicsQuality.drawDistance
        val fogFactor = if (sim.weather == WeatherType.FOG) 0.42f else if (sim.weather == WeatherType.STORM) 0.62f else 1f
        activeFogStart = drawDist * 0.25f * fogFactor
        activeFogEnd = drawDist * fogFactor
        frameTimeSec = (now / 1_000_000_000.0).toFloat()
        GLES20.glUniform1f(worldShader.uFogStart, activeFogStart)
        GLES20.glUniform1f(worldShader.uFogEnd, activeFogEnd)
        GLES20.glUniform3fv(worldShader.uCameraPos, 1, camPos, 0)
        val wetness = when (sim.weather) {
            WeatherType.STORM -> 1.0f
            WeatherType.RAIN -> 0.85f
            WeatherType.FOG -> 0.22f
            WeatherType.SUNNY -> 0.0f
        }
        val ultraFactor = when (sim.settings.graphicsQuality) {
            com.example.data.model.GraphicsQuality.ULTRA -> 1.0f
            com.example.data.model.GraphicsQuality.HIGH -> 0.72f
            com.example.data.model.GraphicsQuality.MEDIUM -> 0.35f
            com.example.data.model.GraphicsQuality.LOW -> 0.0f
        }
        currentWorldWetness = wetness
        GLES20.glUniform1f(worldShader.uWetness, wetness)
        GLES20.glUniform1f(worldShader.uUltraQuality, ultraFactor)
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
        GLES20.glUniform1i(worldShader.uTex, 0)

        // Draw static textured world (layered to prevent z-fighting)
        drawMesh(groundMesh, textures.grassId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(lakeMesh, textures.waterId, useTex = true, emissive = 0.08f, alpha = 0.94f)
        drawMesh(asphaltRoadsMesh, textures.asphaltId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(cobbleRoadsMesh, textures.cobbleId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(sidewalksMesh, 0, useTex = false, emissive = 0f, alpha = 1f)
        drawMesh(crosswalksMesh, 0, useTex = false, emissive = 0.08f, alpha = 1f)
        drawLakeShimmerAndRoadReflectors(sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f)
        drawMesh(modernBuildingsMesh, textures.modernFacadeId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(colonialBuildingsMesh, textures.colonialFacadeId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(solidPropsMesh, 0, useTex = false, emissive = 0f, alpha = 1f)

        val isDark = sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f
        drawMesh(emissiveBulbsMesh, 0, useTex = false, emissive = if (isDark) 0.95f else 0.22f, alpha = 1f)

        // Draw border gate barrier arm (animated!)
        drawBorderGateArm()

        // Draw live synchronized traffic lights at major intersections
        drawTrafficSignals()

        // Draw imported 3D bus shelters with illuminated light boxes
        drawBusShelters(isDark)

        // Draw 3D street benches, commercial storefront signs/awnings & warm nocturnal streetlamp pools
        drawUrbanStreetLife(isDark)

        // Draw imported 3D buildings, houses, trees, street lamps, signs, barriers & food carts
        drawWorldGlbProps(isDark)

        // Draw all parked fleet buses inside Base Central de Buses (lazy-loaded near the depot!)
        drawDepotParkedBuses(isDark)

        // Draw glowing service zone / GPS markers
        drawZoneAndGpsMarkers(frameTimeSec)

        // Draw AI traffic vehicles
        drawTrafficVehicles(isDark)

        // Draw active accident emergency dispatches (Police + Ambulance + flashing sirens + responders!)
        drawEmergencyAccidents(isDark)

        // Draw pedestrians & rural animals
        drawPedestriansAndAnimals()

        // Draw player's bus using the REAL imported electric_bus.glb (exterior, cockpit, & top-down!)
        val busSpec = sim.activeBusSpec
        if (busSpec != null) {
            drawBusModel(
                spec = busSpec,
                x = sim.busX,
                z = sim.busZ,
                headingRad = sim.busHeadingRad,
                primaryHex = sim.busPrimaryHex,
                accentHex = sim.busAccentHex,
                lightsOn = sim.lightsOn || isDark,
                braking = sim.brakeLightsActive,
                leftBlink = (sim.leftSignal || sim.hazardsOn) && sim.signalBlinkOn,
                rightBlink = (sim.rightSignal || sim.hazardsOn) && sim.signalBlinkOn,
                doorAnim = sim.doorAnim,
                wheelSpin = sim.wheelSpinRad,
                steerVisual = sim.steerVisual,
                pitchDeg = sim.bodyPitchDeg,
                rollDeg = sim.bodyRollDeg
            )
            if (sim.playerMode == PlayerMode.DRIVING && (sim.cameraMode == CameraMode.COCKPIT || sim.cameraMode == CameraMode.PASSENGER || sim.inBusAisle)) {
                drawCockpitInterior(busSpec)
            }
        }

        // Draw controllable 3D Human Driver when on foot
        if (sim.playerMode == PlayerMode.ON_FOOT) {
            drawHumanCharacter(
                x = sim.playerX,
                z = sim.playerZ,
                headingRad = sim.playerHeadingRad,
                walkPhase = sim.playerWalkPhase,
                moveSpeed = sim.playerSpeed,
                shirtR = 0.09f, shirtG = 0.72f, shirtB = 0.68f,
                hasCap = true
            )
        }

        // Draw 3D falling rain streaks & atmospheric volcano/tire spray FX
        drawAtmosphericFx()
        if (sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM) {
            drawRain()
        }
    }

    private fun drawAtmosphericFx() {
        val isDuskOrNight = sim.timeOfDay < 6.4f || sim.timeOfDay > 17.6f
        // Soft glowing crater lava halo, ash plume & rising embers over active volcanoes (Fuego & Pacaya)
        for (v in sim.world.volcanoes) {
            if (!v.activeGlow) continue
            if (VecMath.dist2D(v.x, v.z, camPos[0], camPos[2]) > 560f) continue
            val lavaPulse = 0.72f + 0.28f * sin(frameTimeSec * 2.4f + v.x * 0.01f)
            if (isDuskOrNight || sim.weather == WeatherType.STORM) {
                drawBoxTransformed(v.x, v.height + 1.5f, v.z, 22f, 5.5f, 22f, 0f, 0f, 0f, 1.0f, 0.34f, 0.08f, emissive = 0.95f, alpha = 0.36f * lavaPulse)
            }
            for (s in 0 until 2) {
                val sph = ((frameTimeSec * 0.14f + s * 0.5f) % 1.0f)
                val sx = v.x + sph * 28f + sin(frameTimeSec * 0.4f + s * 2f) * 6f
                val sy = v.height + 8f + sph * 52f
                val sz = v.z + cos(frameTimeSec * 0.35f + s * 1.5f) * 8f
                val ss = 12f + sph * 24f
                drawBoxTransformed(sx, sy, sz, ss, ss * 0.52f, ss, frameTimeSec * 6f, 0f, 0f, 0.24f, 0.22f, 0.24f, emissive = 0.1f, alpha = (1f - sph) * 0.24f)
            }
            for (k in 0 until 3) {
                val ph = ((frameTimeSec * 0.35f + k * 0.33f) % 1.0f)
                val ex = v.x + sin(frameTimeSec * 0.9f + k * 2.1f) * (6f + ph * 10f)
                val ey = v.height + 2f + ph * 34f
                val ez = v.z + cos(frameTimeSec * 0.7f + k * 1.7f) * (6f + ph * 9f)
                val sz = 3.5f + ph * 6.5f
                drawBoxTransformed(ex, ey, ez, sz, sz * 0.7f, sz, frameTimeSec * 18f, 0f, 0f, 0.98f, 0.42f - ph * 0.2f, 0.14f, emissive = 0.85f, alpha = (1f - ph) * 0.42f)
            }
        }
        // Subtle warm tropical fireflies drifting around the player at dusk/night in clear weather
        if (isDuskOrNight && sim.weather != WeatherType.STORM && sim.isPlaying) {
            val baseX = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerX else sim.busX
            val baseZ = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerZ else sim.busZ
            for (i in 0 until 8) {
                val ang = i * 0.785f + frameTimeSec * (0.22f + (i % 3) * 0.08f)
                val rad = 11f + (i % 4) * 4.5f
                val fx = baseX + cos(ang) * rad
                val fz = baseZ + sin(ang) * rad
                val fy = 1.6f + sin(frameTimeSec * 1.6f + i * 1.3f) * 0.9f + (i % 2) * 0.7f
                val blink = ((sin(frameTimeSec * 3.8f + i * 2.4f) + 1f) * 0.5f)
                if (blink > 0.35f) {
                    drawBoxTransformed(fx, fy, fz, 0.16f, 0.16f, 0.16f, 0f, 0f, 0f, 0.96f, 0.94f, 0.42f, emissive = 1.0f, alpha = (blink - 0.35f) * 0.9f)
                }
            }
        } else if (sim.weather == WeatherType.SUNNY && sim.isPlaying) {
            // Subtle warm golden sunlit pollen/dust motes drifting gently across highland air
            val baseX = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerX else sim.busX
            val baseZ = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerZ else sim.busZ
            for (i in 0 until 6) {
                val ang = i * 1.047f + frameTimeSec * 0.16f
                val rad = 9f + (i % 3) * 4.5f
                val mx = baseX + cos(ang) * rad
                val mz = baseZ + sin(ang) * rad
                val my = 1.8f + sin(frameTimeSec * 0.9f + i * 1.7f) * 0.8f + (i % 2) * 0.9f
                drawBoxTransformed(mx, my, mz, 0.12f, 0.12f, 0.12f, frameTimeSec * 12f, 0f, 0f, 1.0f, 0.92f, 0.68f, emissive = 0.72f, alpha = 0.38f)
            }
        } else if (sim.weather == WeatherType.FOG && sim.isPlaying) {
            // Soft low-lying mist ribbons hugging the asphalt in foggy weather
            val baseX = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerX else sim.busX
            val baseZ = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerZ else sim.busZ
            for (i in 0 until 4) {
                val ph = ((frameTimeSec * 0.18f + i * 0.25f) % 1.0f)
                val fx = baseX + sin(frameTimeSec * 0.22f + i * 1.9f) * 18f
                val fz = baseZ + (ph - 0.5f) * 38f
                drawBoxTransformed(fx, 1.15f, fz, 10.5f, 1.1f, 5.2f, i * 28f, 0f, 0f, 0.82f, 0.88f, 0.94f, emissive = 0.12f, alpha = sin(ph * Math.PI.toFloat()) * 0.14f)
            }
        }
        // Wet tire spray mist behind bus rear wheels when driving fast in rain/storm
        if ((sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM) &&
            sim.playerMode == PlayerMode.DRIVING && kotlin.math.abs(sim.speedMs) > 6f
        ) {
            val spec = sim.activeBusSpec ?: return
            val sinH = sin(sim.busHeadingRad)
            val cosH = cos(sim.busHeadingRad)
            val rearDist = spec.length * 0.52f
            val sideOff = spec.width * 0.42f
            val intensity = (kotlin.math.abs(sim.speedMs) / 22f).coerceIn(0.25f, 1.0f)
            for (side in floatArrayOf(-1f, 1f)) {
                for (p in 0 until 2) {
                    val ph = ((frameTimeSec * 3.8f + p * 0.5f + if (side > 0f) 0.25f else 0f) % 1.0f)
                    val wx = sim.busX - sinH * (rearDist + ph * 3.2f) + cosH * (side * sideOff)
                    val wz = sim.busZ - cosH * (rearDist + ph * 3.2f) - sinH * (side * sideOff)
                    val s = 0.65f + ph * 1.45f
                    drawBoxTransformed(wx, 0.42f + ph * 0.85f, wz, s, s * 0.65f, s, frameTimeSec * 40f, 0f, 0f, 0.78f, 0.86f, 0.94f, emissive = 0.22f, alpha = (1f - ph) * 0.30f * intensity)
                }
            }
        }
        // Subtle soaring highland birds circling lazily overhead during clear daytime skies
        if (!isDuskOrNight && sim.weather != WeatherType.STORM && sim.weather != WeatherType.RAIN && sim.isPlaying) {
            val baseX = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerX else sim.busX
            val baseZ = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerZ else sim.busZ
            for (b in 0 until 5) {
                val ang = frameTimeSec * (0.14f + b * 0.015f) + b * 1.25f
                val rad = 36f + (b % 3) * 18f
                val bx = baseX + cos(ang) * rad
                val bz = baseZ + sin(ang) * rad
                val by = 24f + (b % 3) * 6.5f + sin(frameTimeSec * 1.1f + b) * 1.2f
                val flap = sin(frameTimeSec * 5.2f + b * 1.7f) * 24f
                val hdg = (-ang * VecMath.RAD_TO_DEG)
                drawBoxTransformed(bx - 0.55f, by, bz, 1.1f, 0.06f, 0.34f, hdg, 0f, flap, 0.14f, 0.16f, 0.20f, alpha = 0.85f)
                drawBoxTransformed(bx + 0.55f, by, bz, 1.1f, 0.06f, 0.34f, hdg, 0f, -flap, 0.14f, 0.16f, 0.20f, alpha = 0.85f)
            }
        }
        // Subtle blue-white lightning ground reflection across the road during storm bolts
        if (sim.lightningFlash > 0.12f && sim.weather == WeatherType.STORM) {
            val lx = if (sim.playerMode == PlayerMode.DRIVING) sim.busX else sim.playerX
            val lz = if (sim.playerMode == PlayerMode.DRIVING) sim.busZ else sim.playerZ
            drawBoxTransformed(lx, 0.14f, lz, 42f, 0.02f, 42f, 0f, 0f, 0f, 0.80f, 0.88f, 1.0f, emissive = 1.0f, alpha = sim.lightningFlash * 0.16f)
        }
    }

    private fun drawSkyDome() {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyShader.programId)
        skyQuadBuf.position(0)
        GLES20.glEnableVertexAttribArray(skyShader.aPos)
        GLES20.glVertexAttribPointer(skyShader.aPos, 2, GLES20.GL_FLOAT, false, 8, skyQuadBuf)
        GLES20.glUniform3fv(skyShader.uTopColor, 1, skyTop, 0)
        GLES20.glUniform3fv(skyShader.uHorizonColor, 1, skyHorizon, 0)
        GLES20.glUniform3fv(skyShader.uSunColor, 1, sunColor, 0)
        val sunElev = sin((sim.timeOfDay - 6f) / 12f * Math.PI).toFloat().coerceIn(0f, 1f)
        val sunAz = (0.16f + ((sim.timeOfDay - 6f) / 12f).coerceIn(0f, 1f) * 0.68f)
        val nightFactor = (1f - VecMath.smoothstep(5.4f, 7.6f, sim.timeOfDay) * (1f - VecMath.smoothstep(17.2f, 19.8f, sim.timeOfDay))).coerceIn(0f, 1f)
        val cloudDensity = when (sim.weather) {
            WeatherType.STORM -> 0.96f
            WeatherType.RAIN -> 0.80f
            WeatherType.FOG -> 0.65f
            WeatherType.SUNNY -> 0.32f
        }
        GLES20.glUniform1f(skyShader.uSunHeight, 0.35f + sunElev * 0.48f)
        GLES20.glUniform1f(skyShader.uSunAzimuth, sunAz)
        GLES20.glUniform1f(skyShader.uTime, frameTimeSec)
        GLES20.glUniform1f(skyShader.uCloudDensity, cloudDensity)
        GLES20.glUniform1f(skyShader.uNightFactor, nightFactor)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun computeLightingAndSky() {
        val h = sim.timeOfDay
        val nightTop = floatArrayOf(0.03f, 0.06f, 0.14f)
        val nightHor = floatArrayOf(0.08f, 0.12f, 0.22f)
        val dawnTop = floatArrayOf(0.20f, 0.34f, 0.62f)
        val dawnHor = floatArrayOf(0.98f, 0.58f, 0.28f)
        val dayTop = floatArrayOf(0.14f, 0.46f, 0.84f)
        val dayHor = floatArrayOf(0.68f, 0.85f, 0.98f)

        val dayFactor = VecMath.smoothstep(5.5f, 8.2f, h) * (1f - VecMath.smoothstep(16.8f, 19.6f, h))
        val golden = (VecMath.smoothstep(5.0f, 6.8f, h) * (1f - VecMath.smoothstep(6.8f, 8.8f, h))) +
            (VecMath.smoothstep(15.8f, 17.6f, h) * (1f - VecMath.smoothstep(17.6f, 19.5f, h)))

        VecMath.blendRgb(nightTop, dayTop, dayFactor, skyTop)
        VecMath.blendRgb(nightHor, dayHor, dayFactor, skyHorizon)
        VecMath.blendRgb(skyTop, dawnTop, golden.coerceIn(0f, 1f) * 0.68f, skyTop)
        VecMath.blendRgb(skyHorizon, dawnHor, golden.coerceIn(0f, 1f) * 0.90f, skyHorizon)

        // Storm / rain / fog atmospheric mood
        val weatherDim = when (sim.weather) {
            WeatherType.SUNNY -> 1.0f
            WeatherType.FOG -> 0.78f
            WeatherType.RAIN -> 0.65f
            WeatherType.STORM -> 0.45f
        }
        val stormColor = floatArrayOf(0.18f, 0.22f, 0.28f)
        val fogTint = floatArrayOf(0.64f, 0.70f, 0.74f)
        if (sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM) {
            VecMath.blendRgb(skyTop, stormColor, 0.70f, skyTop)
            VecMath.blendRgb(skyHorizon, stormColor, 0.65f, skyHorizon)
        } else if (sim.weather == WeatherType.FOG) {
            VecMath.blendRgb(skyHorizon, fogTint, 0.60f, skyHorizon)
        }

        // Lightning flash boost
        if (sim.lightningFlash > 0.01f) {
            val f = sim.lightningFlash * 0.85f
            skyTop[0] = (skyTop[0] + f).coerceAtMost(1f)
            skyTop[1] = (skyTop[1] + f).coerceAtMost(1f)
            skyTop[2] = (skyTop[2] + f).coerceAtMost(1f)
            skyHorizon[0] = (skyHorizon[0] + f).coerceAtMost(1f)
            skyHorizon[1] = (skyHorizon[1] + f).coerceAtMost(1f)
            skyHorizon[2] = (skyHorizon[2] + f).coerceAtMost(1f)
        }

        val sunAngle = (h - 6f) / 12f * Math.PI.toFloat()
        val sy = sin(sunAngle).coerceAtLeast(0.18f)
        val sx = cos(sunAngle)
        val norm = VecMath.normalize(sx * 0.7f, sy, 0.42f)
        lightDir[0] = norm[0]; lightDir[1] = norm[1]; lightDir[2] = norm[2]

        val warm = golden.coerceIn(0f, 1f)
        sunColor[0] = (VecMath.lerp(0.28f, 1.06f, dayFactor) + warm * 0.24f) * weatherDim + sim.lightningFlash * 0.9f
        sunColor[1] = (VecMath.lerp(0.32f, 0.98f, dayFactor) - warm * 0.10f) * weatherDim + sim.lightningFlash * 0.9f
        sunColor[2] = (VecMath.lerp(0.52f, 0.92f, dayFactor) - warm * 0.26f) * weatherDim + sim.lightningFlash

        ambientColor[0] = VecMath.lerp(0.21f, 0.54f, dayFactor) * weatherDim + sim.lightningFlash * 0.4f
        ambientColor[1] = VecMath.lerp(0.25f, 0.58f, dayFactor) * weatherDim + sim.lightningFlash * 0.4f
        ambientColor[2] = VecMath.lerp(0.40f, 0.68f, dayFactor) * weatherDim + sim.lightningFlash * 0.5f

        fogColor[0] = skyHorizon[0]; fogColor[1] = skyHorizon[1]; fogColor[2] = skyHorizon[2]
    }

    private fun setupCamera() {
        val eyeX: Float; val eyeY: Float; val eyeZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float

        if (!sim.isPlaying) {
            // Cinematic rotating camera around the starter bus in Guatemala City
            val angle = (System.nanoTime() / 6_000_000_000.0).toFloat()
            eyeX = sim.busX + sin(angle) * 18f
            eyeY = 6.2f
            eyeZ = sim.busZ + cos(angle) * 18f
            lookX = sim.busX; lookY = 2.0f; lookZ = sim.busZ
        } else if (sim.playerMode == PlayerMode.ON_FOOT) {
            // Independent third-person camera yaw so turning the human never spins the camera!
            val yaw = sim.onFootCamYaw
            val pitchRad = sim.camPitchDeg.coerceIn(5f, 34f) * VecMath.DEG_TO_RAD
            val dist = 6.8f
            eyeX = sim.playerX - sin(yaw) * cos(pitchRad) * dist
            eyeY = 2.25f + sin(pitchRad) * dist * 0.65f
            eyeZ = sim.playerZ - cos(yaw) * cos(pitchRad) * dist
            lookX = sim.playerX
            lookY = 1.65f
            lookZ = sim.playerZ
        } else if (sim.playerMode == PlayerMode.DRIVING && sim.inBusAisle) {
            // Walkable camera right inside the diamond-plate center aisle looking toward passengers & rear salon!
            val h = sim.busHeadingRad
            val az = sim.aisleZ
            val lookYaw = h + Math.PI.toFloat() + sim.camYawOffset
            val pitchRad = sim.camPitchDeg.coerceIn(-12f, 22f) * VecMath.DEG_TO_RAD
            eyeX = sim.busX + sin(h) * az
            eyeY = 1.98f
            eyeZ = sim.busZ + cos(h) * az
            lookX = eyeX + sin(lookYaw) * cos(pitchRad) * 14f
            lookY = eyeY + sin(pitchRad) * 14f - 0.8f
            lookZ = eyeZ + cos(lookYaw) * cos(pitchRad) * 14f
        } else if (sim.playerMode == PlayerMode.DRIVING && sim.hoodOpen) {
            // Front hood-open inspection camera framing the spinning 3D Cummins/DT466 diesel engine bay!
            val h = sim.busHeadingRad
            val lenH = sim.activeBusSpec?.length ?: 10.6f
            val noseZ = lenH * 0.5f
            val camDist = noseZ + 3.4f
            eyeX = sim.busX + sin(h) * camDist + cos(h) * 1.45f
            eyeY = 2.85f
            eyeZ = sim.busZ + cos(h) * camDist - sin(h) * 1.45f
            lookX = sim.busX + sin(h) * (noseZ - 0.8f)
            lookY = 1.65f
            lookZ = sim.busZ + cos(h) * (noseZ - 0.8f)
        } else {
            val h = sim.busHeadingRad
            val yaw = h + sim.camYawOffset
            when (sim.cameraMode) {
                CameraMode.CHASE -> {
                    val baseDist = (sim.activeBusSpec?.length ?: 10f) * 1.48f
                    val dist = baseDist + sim.camLagOffset + (kotlin.math.abs(sim.speedMs) * 0.032f).coerceAtMost(0.95f)
                    val pitchRad = sim.camPitchDeg.coerceIn(6f, 32f) * VecMath.DEG_TO_RAD
                    val swayShift = (sim.bodyRollDeg * 0.06f).coerceIn(-0.28f, 0.28f)
                    eyeX = sim.busX - sin(yaw) * cos(pitchRad) * dist + cos(h) * swayShift
                    eyeY = 3.8f + sin(pitchRad) * dist * 0.55f + sim.suspHeaveY * 0.25f
                    eyeZ = sim.busZ - cos(yaw) * cos(pitchRad) * dist - sin(h) * swayShift
                    lookX = sim.busX + sin(h) * 6f
                    lookY = 2.1f + sim.suspHeaveY * 0.18f
                    lookZ = sim.busZ + cos(h) * 6f
                }
                CameraMode.COCKPIT -> {
                    val sw = activeBusModel?.steeringWheelPos
                    val isGtCab = sim.activeBusSpec?.let { it.id == "urbano_gt42" || it.bodyStyle == "CHICKEN" } == true
                    val frontOff = if (sw != null) sw[2] - (if (isGtCab) 0.76f else 0.64f) else 4.30f
                    val driverSideX = sw?.get(0) ?: 0.52f
                    val seatBounceY = sim.suspHeaveY * 0.34f
                    val seatTiltPitch = (-sim.bodyPitchDeg * 0.14f).coerceIn(-0.6f, 0.6f)
                    val eyeHeight = (if (sw != null) sw[1] + (if (isGtCab) 0.40f else 0.44f) else 1.80f) + seatBounceY
                    eyeX = sim.busX + sin(h) * frontOff + cos(h) * driverSideX
                    eyeY = eyeHeight
                    eyeZ = sim.busZ + cos(h) * frontOff - sin(h) * driverSideX
                    lookX = eyeX + sin(yaw) * 28f
                    lookY = eyeY - (if (isGtCab) 3.05f else 2.4f) + seatTiltPitch
                    lookZ = eyeZ + cos(yaw) * 28f
                }
                CameraMode.PASSENGER -> {
                    val specP = sim.activeBusSpec
                    val lenP = specP?.length ?: 10.4f
                    val widP = specP?.width ?: 2.5f
                    val seatYP = when {
                        specP?.bodyStyle == "MICRO" -> 1.12f
                        specP?.bodyStyle == "DOUBLE_DECK" -> 1.32f
                        else -> 1.38f
                    }
                    // Seated passenger window-seat eye view looking across the salon, driver & road ahead
                    val sidePx = -(widP * 0.28f).coerceAtMost(0.74f)
                    val seatPz = lenP * 0.18f - 1.48f
                    val eyePitch = sim.camPitchDeg.coerceIn(-12f, 18f) * VecMath.DEG_TO_RAD
                    val pYaw = h + sim.camYawOffset * 1.15f + 0.12f
                    eyeX = sim.busX + sin(h) * seatPz + cos(h) * sidePx
                    eyeY = seatYP + 0.74f + sim.suspHeaveY * 0.32f
                    eyeZ = sim.busZ + cos(h) * seatPz - sin(h) * sidePx
                    lookX = eyeX + sin(pYaw) * cos(eyePitch) * 18f
                    lookY = eyeY - 0.62f + sin(eyePitch) * 10f - (sim.bodyPitchDeg * 0.08f).coerceIn(-0.4f, 0.4f)
                    lookZ = eyeZ + cos(pYaw) * cos(eyePitch) * 18f
                }
                CameraMode.CINEMATIC -> {
                    val lenC = sim.activeBusSpec?.length ?: 10.4f
                    val sweep = (System.nanoTime() / 4_800_000_000.0).toFloat()
                    val orbitAngle = h + sin(sweep * 0.72f) * 1.38f + 0.55f
                    val distC = lenC * (1.28f + 0.22f * cos(sweep * 0.55f))
                    val elevC = 2.45f + 1.35f * (0.5f + 0.5f * sin(sweep * 0.92f))
                    eyeX = sim.busX + sin(orbitAngle) * distC
                    eyeY = elevC
                    eyeZ = sim.busZ + cos(orbitAngle) * distC
                    lookX = sim.busX + sin(h) * 1.4f
                    lookY = 1.75f
                    lookZ = sim.busZ + cos(h) * 1.4f
                }
                CameraMode.TOP_DOWN -> {
                    eyeX = sim.busX - sin(h) * 14f
                    eyeY = 36f
                    eyeZ = sim.busZ - cos(h) * 14f
                    lookX = sim.busX + sin(h) * 8f
                    lookY = 0f
                    lookZ = sim.busZ + cos(h) * 8f
                }
            }
        }
        var shakeX = 0f
        var shakeY = 0f
        if (sim.isPlaying) {
            // Soft damped low-frequency air-ride vibration (tactile feedback with zero dizziness!)
            val amp = (sim.cameraShake * 0.30f + sim.cobbleVib * 0.085f).coerceAtMost(0.28f)
            if (amp > 0.002f) {
                val t = (System.nanoTime() / 1_000_000_000.0).toFloat()
                shakeX = sin(t * 18.0f) * amp * 0.45f
                shakeY = cos(t * 23.0f) * amp * 0.75f
            }
        }
        camPos[0] = eyeX + shakeX; camPos[1] = eyeY + shakeY; camPos[2] = eyeZ
        val fdx = lookX - eyeX
        val fdz = lookZ - eyeZ
        val fLen = kotlin.math.sqrt(fdx * fdx + fdz * fdz).coerceAtLeast(0.001f)
        camFwdX = fdx / fLen
        camFwdZ = fdz / fLen
        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX + shakeX, eyeY + shakeY, eyeZ,
            lookX + shakeX * 0.35f, lookY + shakeY * 0.45f, lookZ,
            0f, 1f, 0f
        )
    }

    private fun drawMesh(
        mesh: MeshData,
        texId: Int,
        useTex: Boolean,
        emissive: Float,
        alpha: Float,
        tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(worldShader.uColorTint, tintR, tintG, tintB)
        GLES20.glUniform1f(worldShader.uAlpha, alpha)
        GLES20.glUniform1f(worldShader.uUseTex, if (useTex) 1f else 0f)
        GLES20.glUniform1f(worldShader.uEmissive, emissive)
        if (useTex) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        }
        mesh.draw(worldShader)
    }

    private fun drawBoxTransformed(
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float, rotXDeg: Float = 0f, rotZDeg: Float = 0f,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f, alpha: Float = 1f
    ) {
        VecMath.buildModelMatrix(modelMatrix, tx, ty, tz, rotYDeg, rotXDeg, rotZDeg, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
        GLES20.glUniform1f(worldShader.uAlpha, alpha)
        GLES20.glUniform1f(worldShader.uUseTex, 0f)
        GLES20.glUniform1f(worldShader.uEmissive, emissive)
        unitBoxMesh.draw(worldShader)
    }

    private fun drawShadowBlob(x: Float, z: Float, w: Float, d: Float, rotYDeg: Float, alpha: Float = 0.72f, yOffset: Float = 0.05f) {
        VecMath.buildModelMatrix(modelMatrix, x, yOffset, z, rotYDeg, 0f, 0f, w, 1f, d)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(worldShader.uColorTint, 1f, 1f, 1f)
        GLES20.glUniform1f(worldShader.uAlpha, alpha)
        GLES20.glUniform1f(worldShader.uUseTex, 1f)
        GLES20.glUniform1f(worldShader.uEmissive, 0.9f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.shadowBlobId)
        shadowPlaneMesh.draw(worldShader)
    }

    private fun drawLakeShimmerAndRoadReflectors(isDark: Boolean) {
        // Animated Lake Atitlán specular sun/moon glints & subtle turquoise shoreline ripples
        val lx = sim.world.lakeX
        val lz = sim.world.lakeZ
        val lw = sim.world.lakeW
        val ld = sim.world.lakeD
        if (VecMath.dist2D(lx, lz, camPos[0], camPos[2]) < 460f) {
            val gR = if (isDark) 0.72f else 1.0f
            val gG = if (isDark) 0.86f else 0.96f
            val gB = if (isDark) 1.0f else 0.86f
            for (i in 0 until 18) {
                val fi = i.toFloat()
                val sx = lx + sin(fi * 2.13f + frameTimeSec * 0.25f) * (lw * 0.36f)
                val sz = lz + cos(fi * 1.71f - frameTimeSec * 0.19f) * (ld * 0.38f)
                val twinkle = (0.5f + 0.5f * sin(frameTimeSec * 2.8f + fi * 1.9f))
                val len = 3.2f + twinkle * 6.5f
                drawBoxTransformed(sx, 0.14f, sz, len, 0.025f, 0.42f, 12f + (i % 5) * 6f, 0f, 0f, gR, gG, gB, emissive = 0.92f, alpha = 0.14f + twinkle * 0.24f)
            }
            // Subtle shoreline turquoise foam edge markers along the eastern Atitlán highway bank
            val shoreX = lx + lw * 0.43f
            for (k in 0 until 10) {
                val wave = sin(frameTimeSec * 1.7f + k * 0.9f) * 0.85f
                val sz = lz - ld * 0.40f + k * (ld * 0.088f)
                drawBoxTransformed(shoreX + wave, 0.13f, sz, 1.35f, 0.02f, 7.2f, 0f, 0f, 0f, 0.72f, 0.96f, 0.96f, emissive = 0.45f, alpha = 0.24f)
            }
        }

        // Reflective highway cat's-eye studs (vialetas) along asphalt corridors at dusk, night, rain or fog
        val lowVis = isDark || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM || sim.weather == WeatherType.FOG
        if (!lowVis) return
        val maxStudDist = 135f
        val studAlpha = if (isDark) 0.78f else 0.48f
        for (r in sim.world.roads) {
            if (r.isCobble || r.width < 11f) continue
            val dx = r.x2 - r.x1
            val dz = r.z2 - r.z1
            val segLen = kotlin.math.sqrt(dx * dx + dz * dz)
            if (segLen < 12f) continue
            val nx = dx / segLen
            val nz = dz / segLen
            val heading = kotlin.math.atan2(dx.toDouble(), dz.toDouble()).toFloat() * VecMath.RAD_TO_DEG
            val steps = (segLen / 18f).toInt().coerceIn(1, 32)
            for (s in 1 until steps) {
                val d = s * 18f
                val px = r.x1 + nx * d
                val pz = r.z1 + nz * d
                if (VecMath.dist2D(px, pz, camPos[0], camPos[2]) > maxStudDist) continue
                drawBoxTransformed(px, 0.075f, pz, 0.24f, 0.03f, 0.34f, heading, 0f, 0f, 1.0f, 0.78f, 0.16f, emissive = 0.98f, alpha = studAlpha)
            }
        }
    }

    private fun drawBorderGateArm() {
        val armAngle = sim.borderGateOpenAnim * 78f
        val approved = sim.borderGateOpenAnim > 0.35f
        // Sturdy yellow/black customs pedestal & baseplate
        drawBoxTransformed(220f, 0.12f, 304f, 1.1f, 0.24f, 1.1f, 0f, 0f, 0f, 0.16f, 0.18f, 0.22f)
        drawBoxTransformed(220f, 1.28f, 304f, 0.64f, 2.3f, 0.64f, 0f, 0f, 0f, 0.94f, 0.62f, 0.12f)
        drawBoxTransformed(220f, 0.85f, 304f, 0.68f, 0.28f, 0.68f, 0f, 0f, 0f, 0.12f, 0.14f, 0.16f)
        // Live red/green customs approval beacon lamp on top of pedestal + ground glow pool
        val bR = if (approved) 0.12f else 1.0f
        val bG = if (approved) 0.95f else 0.16f
        val bB = if (approved) 0.44f else 0.12f
        drawBoxTransformed(220f, 2.66f, 304f, 0.44f, 0.40f, 0.44f, 0f, 0f, 0f, bR, bG, bB, emissive = 1.0f)
        drawBoxTransformed(220f, 2.66f, 304f, 0.96f, 0.86f, 0.96f, 0f, 0f, 0f, bR, bG, bB, emissive = 1.0f, alpha = 0.22f)
        drawBoxTransformed(220f, 0.08f, 306.5f, 4.4f, 0.03f, 6.2f, 0f, 0f, 0f, bR, bG, bB, emissive = 0.8f, alpha = 0.18f)
        // Live LED stop/go asphalt strip spanning the customs gate lane
        val stripPulse = if (approved) 0.92f else 0.58f + 0.42f * sin(frameTimeSec * 4.8f)
        drawBoxTransformed(220f, 0.09f, 309.4f, 0.34f, 0.03f, 10.6f, 0f, 0f, 0f, bR, bG, bB, emissive = 0.95f, alpha = 0.72f * stripPulse)
        // Opposite catch post on far edge of lane with hazard collar
        drawBoxTransformed(220f, 0.95f, 314.8f, 0.46f, 1.9f, 0.46f, 0f, 0f, 0f, 0.94f, 0.62f, 0.12f)
        drawBoxTransformed(220f, 0.68f, 314.8f, 0.50f, 0.24f, 0.50f, 0f, 0f, 0f, 0.12f, 0.14f, 0.16f)
        drawBoxTransformed(220f, 1.96f, 314.8f, 0.56f, 0.18f, 0.56f, 0f, 0f, 0f, 0.16f, 0.18f, 0.22f)

        // Barrier boom arm with alternating red & white reflective stripes
        for (i in 0 until 6) {
            val isRed = (i % 2 == 0)
            VecMath.buildModelMatrix(modelMatrix, 220f, 1.92f, 304f, 0f, armAngle, 0f, 1f, 1f, 1f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.9f + i * 1.72f)
            Matrix.scaleM(modelMatrix, 0, 0.28f, 0.24f, 1.72f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            if (isRed) {
                GLES20.glUniform3f(worldShader.uColorTint, 0.96f, 0.18f, 0.14f)
            } else {
                GLES20.glUniform3f(worldShader.uColorTint, 0.96f, 0.97f, 0.99f)
            }
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, if (isRed) 0.38f else 0.55f)
            unitBoxMesh.draw(worldShader)
        }
    }

    private fun drawTrafficSignals() {
        val maxDist = minOf(sim.settings.graphicsQuality.drawDistance, 220f)
        for (sig in sim.world.trafficSignals) {
            if (!isVisible(sig.x, sig.z, maxDist, 12f)) continue
            val phase = sim.trafficLightPhase(sig.id)
            val nsR = phase == com.example.engine.world.TrafficLightPhase.EW_GREEN || phase == com.example.engine.world.TrafficLightPhase.EW_YELLOW
            val nsY = phase == com.example.engine.world.TrafficLightPhase.NS_YELLOW
            val nsG = phase == com.example.engine.world.TrafficLightPhase.NS_GREEN
            val ewR = phase == com.example.engine.world.TrafficLightPhase.NS_GREEN || phase == com.example.engine.world.TrafficLightPhase.NS_YELLOW
            val ewY = phase == com.example.engine.world.TrafficLightPhase.EW_YELLOW
            val ewG = phase == com.example.engine.world.TrafficLightPhase.EW_GREEN

            // Two diagonally opposite corner poles (strictly on the outer curb corners!)
            val corner = 8.4f
            val posts = arrayOf(
                floatArrayOf(sig.x + corner, sig.z + corner, 0f),
                floatArrayOf(sig.x - corner, sig.z - corner, 180f)
            )
            val isReflective = sim.timeOfDay < 6.5f || sim.timeOfDay > 18.2f || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM
            for (p in posts) {
                val px = p[0]; val pz = p[1]
                // Grounded octagonal curb collar & base flange
                drawBoxTransformed(px, 0.16f, pz, 0.68f, 0.32f, 0.68f, 0f, 0f, 0f, 0.26f, 0.29f, 0.34f)
                drawBoxTransformed(px, 0.44f, pz, 0.38f, 0.24f, 0.38f, 0f, 0f, 0f, 0.94f, 0.72f, 0.16f)
                drawBoxTransformed(px, 2.8f, pz, 0.24f, 5.6f, 0.24f, 0f, 0f, 0f, 0.20f, 0.23f, 0.27f)
                // NS facing light box
                drawBoxTransformed(px, 5.2f, pz, 0.62f, 1.48f, 0.44f, 0f, 0f, 0f, 0.12f, 0.14f, 0.16f)
                drawBoxTransformed(px, 5.66f, pz + 0.25f, 0.28f, 0.28f, 0.08f, 0f, 0f, 0f, if (nsR) 1f else 0.22f, 0.08f, 0.06f, emissive = if (nsR) 1f else 0.05f)
                drawBoxTransformed(px, 5.20f, pz + 0.25f, 0.28f, 0.28f, 0.08f, 0f, 0f, 0f, if (nsY) 1f else 0.24f, if (nsY) 0.78f else 0.18f, 0.04f, emissive = if (nsY) 1f else 0.05f)
                drawBoxTransformed(px, 4.74f, pz + 0.25f, 0.28f, 0.28f, 0.08f, 0f, 0f, 0f, 0.08f, if (nsG) 0.96f else 0.20f, if (nsG) 0.36f else 0.08f, emissive = if (nsG) 1f else 0.05f)
                // Reverse NS face
                drawBoxTransformed(px, 5.66f, pz - 0.25f, 0.28f, 0.28f, 0.08f, 0f, 0f, 0f, if (nsR) 1f else 0.22f, 0.08f, 0.06f, emissive = if (nsR) 1f else 0.05f)
                drawBoxTransformed(px, 5.20f, pz - 0.25f, 0.28f, 0.28f, 0.08f, 0f, 0f, 0f, if (nsY) 1f else 0.24f, if (nsY) 0.78f else 0.18f, 0.04f, emissive = if (nsY) 1f else 0.05f)
                drawBoxTransformed(px, 4.74f, pz - 0.25f, 0.28f, 0.28f, 0.08f, 0f, 0f, 0f, 0.08f, if (nsG) 0.96f else 0.20f, if (nsG) 0.36f else 0.08f, emissive = if (nsG) 1f else 0.05f)
                // EW facing light box
                drawBoxTransformed(px, 5.2f, pz, 0.44f, 1.48f, 0.62f, 0f, 0f, 0f, 0.12f, 0.14f, 0.16f)
                drawBoxTransformed(px + 0.25f, 5.66f, pz, 0.08f, 0.28f, 0.28f, 0f, 0f, 0f, if (ewR) 1f else 0.22f, 0.08f, 0.06f, emissive = if (ewR) 1f else 0.05f)
                drawBoxTransformed(px + 0.25f, 5.20f, pz, 0.08f, 0.28f, 0.28f, 0f, 0f, 0f, if (ewY) 1f else 0.24f, if (ewY) 0.78f else 0.18f, 0.04f, emissive = if (ewY) 1f else 0.05f)
                drawBoxTransformed(px + 0.25f, 4.74f, pz, 0.08f, 0.28f, 0.28f, 0f, 0f, 0f, 0.08f, if (ewG) 0.96f else 0.20f, if (ewG) 0.36f else 0.08f, emissive = if (ewG) 1f else 0.05f)
                drawBoxTransformed(px - 0.25f, 5.66f, pz, 0.08f, 0.28f, 0.28f, 0f, 0f, 0f, if (ewR) 1f else 0.22f, 0.08f, 0.06f, emissive = if (ewR) 1f else 0.05f)
                drawBoxTransformed(px - 0.25f, 5.20f, pz, 0.08f, 0.28f, 0.28f, 0f, 0f, 0f, if (ewY) 1f else 0.24f, if (ewY) 0.78f else 0.18f, 0.04f, emissive = if (ewY) 1f else 0.05f)
                drawBoxTransformed(px - 0.25f, 4.74f, pz, 0.08f, 0.28f, 0.28f, 0f, 0f, 0f, 0.08f, if (ewG) 0.96f else 0.20f, if (ewG) 0.36f else 0.08f, emissive = if (ewG) 1f else 0.05f)
                // Subtle active lamp glow halo for crisp long-range intersection readability
                if (nsR) drawBoxTransformed(px, 5.66f, pz, 0.56f, 0.52f, 0.72f, 0f, 0f, 0f, 1f, 0.16f, 0.12f, emissive = 1f, alpha = 0.24f)
                if (nsY) drawBoxTransformed(px, 5.20f, pz, 0.56f, 0.52f, 0.72f, 0f, 0f, 0f, 1f, 0.78f, 0.12f, emissive = 1f, alpha = 0.24f)
                if (nsG) drawBoxTransformed(px, 4.74f, pz, 0.56f, 0.52f, 0.72f, 0f, 0f, 0f, 0.12f, 0.96f, 0.42f, emissive = 1f, alpha = 0.24f)
                if (ewR) drawBoxTransformed(px, 5.66f, pz, 0.72f, 0.52f, 0.56f, 0f, 0f, 0f, 1f, 0.16f, 0.12f, emissive = 1f, alpha = 0.24f)
                if (ewY) drawBoxTransformed(px, 5.20f, pz, 0.72f, 0.52f, 0.56f, 0f, 0f, 0f, 1f, 0.78f, 0.12f, emissive = 1f, alpha = 0.24f)
                if (ewG) drawBoxTransformed(px, 4.74f, pz, 0.72f, 0.52f, 0.56f, 0f, 0f, 0f, 0.12f, 0.96f, 0.42f, emissive = 1f, alpha = 0.24f)
                // Crisp color-accurate separate NS & EW wet-asphalt reflection pools at night or during rain/storm
                if (isReflective) {
                    val nsRr = if (nsR || nsY) 0.96f else 0.12f
                    val nsRg = if (nsY) 0.76f else if (nsG) 0.94f else 0.14f
                    val nsRb = if (nsG) 0.38f else 0.10f
                    drawBoxTransformed(px, 0.08f, pz + 1.8f, 3.2f, 0.02f, 2.8f, 0f, 0f, 0f, nsRr, nsRg, nsRb, emissive = 0.78f, alpha = 0.14f)
                    val ewRr = if (ewR || ewY) 0.96f else 0.12f
                    val ewRg = if (ewY) 0.76f else if (ewG) 0.94f else 0.14f
                    val ewRb = if (ewG) 0.38f else 0.10f
                    drawBoxTransformed(px + 1.8f, 0.08f, pz, 2.8f, 0.02f, 3.2f, 0f, 0f, 0f, ewRr, ewRg, ewRb, emissive = 0.78f, alpha = 0.14f)
                }

                // Live 3D Pedestrian Crossing Signal Heads (semáforos peatonales) at eye level, LOD-culled
                val dPole = VecMath.dist2D(px, pz, camPos[0], camPos[2])
                if (dPole < 108f) {
                    val blinkPed = ((System.nanoTime() / 240_000_000L) % 2L) == 0L
                    val walkNSRem = sim.pedestrianGreenRemainingSec(sig.id, "NS")
                    val walkEWRem = sim.pedestrianGreenRemainingSec(sig.id, "EW")
                    val walkNS = sim.canPedestrianCross(sig.id, "NS") && (walkNSRem > 2.4f || blinkPed)
                    val walkEW = sim.canPedestrianCross(sig.id, "EW") && (walkEWRem > 2.4f || blinkPed)
                    val pedY = 2.68f
                    // Signal box facing pedestrians crossing NS road (along EW crosswalks)
                    drawBoxTransformed(px, pedY, pz, 0.44f, 0.74f, 0.32f, 0f, 0f, 0f, 0.11f, 0.13f, 0.16f)
                    drawBoxTransformed(px, pedY + 0.17f, pz + 0.18f, 0.24f, 0.24f, 0.05f, 0f, 0f, 0f, if (!walkNS) 1.0f else 0.22f, 0.10f, 0.08f, emissive = if (!walkNS) 0.96f else 0.05f)
                    drawBoxTransformed(px, pedY - 0.17f, pz + 0.18f, 0.24f, 0.24f, 0.05f, 0f, 0f, 0f, 0.08f, if (walkNS) 0.96f else 0.18f, if (walkNS) 0.48f else 0.08f, emissive = if (walkNS) 0.96f else 0.05f)
                    drawBoxTransformed(px, pedY + 0.17f, pz - 0.18f, 0.24f, 0.24f, 0.05f, 0f, 0f, 0f, if (!walkNS) 1.0f else 0.22f, 0.10f, 0.08f, emissive = if (!walkNS) 0.96f else 0.05f)
                    drawBoxTransformed(px, pedY - 0.17f, pz - 0.18f, 0.24f, 0.24f, 0.05f, 0f, 0f, 0f, 0.08f, if (walkNS) 0.96f else 0.18f, if (walkNS) 0.48f else 0.08f, emissive = if (walkNS) 0.96f else 0.05f)
                    // Signal box facing pedestrians crossing EW road (along NS crosswalks)
                    drawBoxTransformed(px, pedY, pz, 0.32f, 0.74f, 0.44f, 0f, 0f, 0f, 0.11f, 0.13f, 0.16f)
                    drawBoxTransformed(px + 0.18f, pedY + 0.17f, pz, 0.05f, 0.24f, 0.24f, 0f, 0f, 0f, if (!walkEW) 1.0f else 0.22f, 0.10f, 0.08f, emissive = if (!walkEW) 0.96f else 0.05f)
                    drawBoxTransformed(px + 0.18f, pedY - 0.17f, pz, 0.05f, 0.24f, 0.24f, 0f, 0f, 0f, 0.08f, if (walkEW) 0.96f else 0.18f, if (walkEW) 0.48f else 0.08f, emissive = if (walkEW) 0.96f else 0.05f)
                    drawBoxTransformed(px - 0.18f, pedY + 0.17f, pz, 0.05f, 0.24f, 0.24f, 0f, 0f, 0f, if (!walkEW) 1.0f else 0.22f, 0.10f, 0.08f, emissive = if (!walkEW) 0.96f else 0.05f)
                    drawBoxTransformed(px - 0.18f, pedY - 0.17f, pz, 0.05f, 0.24f, 0.24f, 0f, 0f, 0f, 0.08f, if (walkEW) 0.96f else 0.18f, if (walkEW) 0.48f else 0.08f, emissive = if (walkEW) 0.96f else 0.05f)
                    // Minimalist glowing walking-person / stop-hand silhouette bars on close poles
                    if (dPole < 54f) {
                        val figColorR = if (walkNS) 0.85f else 1f
                        val figColorG = if (walkNS) 1.0f else 0.82f
                        val figColorB = if (walkNS) 0.92f else 0.78f
                        drawBoxTransformed(px, pedY + (if (walkNS) -0.17f else 0.17f), pz + 0.21f, 0.06f, 0.13f, 0.02f, 0f, 0f, if (walkNS) -14f else 0f, figColorR, figColorG, figColorB, emissive = 1f)
                        drawBoxTransformed(px, pedY + (if (walkNS) -0.17f else 0.17f), pz - 0.21f, 0.06f, 0.13f, 0.02f, 0f, 0f, if (walkNS) 14f else 0f, figColorR, figColorG, figColorB, emissive = 1f)
                        val figEwR = if (walkEW) 0.85f else 1f
                        val figEwG = if (walkEW) 1.0f else 0.82f
                        val figEwB = if (walkEW) 0.92f else 0.78f
                        drawBoxTransformed(px + 0.21f, pedY + (if (walkEW) -0.17f else 0.17f), pz, 0.02f, 0.13f, 0.06f, 0f, if (walkEW) -14f else 0f, 0f, figEwR, figEwG, figEwB, emissive = 1f)
                        drawBoxTransformed(px - 0.21f, pedY + (if (walkEW) -0.17f else 0.17f), pz, 0.02f, 0.13f, 0.06f, 0f, if (walkEW) 14f else 0f, 0f, figEwR, figEwG, figEwB, emissive = 1f)
                    }
                }
            }
        }
    }

    private fun drawBusShelters(isDark: Boolean) {
        val model = busShelterModel ?: return
        val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else if (sim.weather == WeatherType.RAIN || sim.weather == WeatherType.FOG) 0.55f else 0.15f
        val maxDist = minOf(sim.settings.graphicsQuality.drawDistance, 260f)
        for (s in sim.world.busShelters) {
            if (!isVisible(s.x, s.z, maxDist, 14f)) continue
            drawShadowBlob(s.x, s.z, 5.2f, 3.2f, s.rotYDeg)
            model.draw(
                shader = worldShader,
                worldX = s.x,
                worldY = 0.02f,
                worldZ = s.z,
                rotYDeg = s.rotYDeg,
                scale = 1.0f,
                vpMatrix = vpMatrix,
                scratchModel = modelMatrix,
                scratchMvp = mvpMatrix,
                nightFactor = nightFactor
            )
            // Warm glowing transit shelter canopy light & pavement spill pool at dusk/night/storm
            val m = sim.activeMission
            val isMissionStop = m != null && (
                (!m.passengersPickedUp && VecMath.dist2D(s.x, s.z, m.originCity.x, m.originCity.z) < 60f) ||
                    (m.passengersPickedUp && VecMath.dist2D(s.x, s.z, m.destinationCity.x, m.destinationCity.z) < 60f)
                )
            if (isDark || sim.weather == WeatherType.STORM || sim.weather == WeatherType.RAIN || isMissionStop) {
                val pulse = if (isMissionStop) 0.78f + 0.22f * sin(frameTimeSec * 4.2f) else 1.0f
                val glowAlpha = (if (isDark) 0.24f else 0.14f) * pulse
                drawBoxTransformed(s.x, 2.76f, s.z, 2.8f, 0.09f, 0.55f, s.rotYDeg, 0f, 0f, 1.0f, 0.90f, 0.66f, emissive = 0.95f, alpha = 0.78f * pulse)
                drawBoxTransformed(s.x, 0.42f, s.z, 2.2f, 0.06f, 0.22f, s.rotYDeg, 0f, 0f, 1.0f, 0.74f, 0.30f, emissive = 0.85f, alpha = 0.60f * pulse)
                drawBoxTransformed(s.x, 0.06f, s.z, 6.2f, 0.02f, 4.2f, s.rotYDeg, 0f, 0f, 1.0f, 0.84f, 0.50f, emissive = 0.85f, alpha = glowAlpha)
            }
            // Crisp cyan-emerald illuminated transit stop sign bar + vertical mission totem beacon
            val signGlow = if (isMissionStop) 0.98f else if (isDark) 0.82f else 0.45f
            drawBoxTransformed(s.x, 2.94f, s.z, 1.6f, 0.12f, 0.12f, s.rotYDeg, 0f, 0f, 0.10f, 0.90f, 0.84f, emissive = signGlow, alpha = if (isMissionStop) 0.95f else 0.72f)
            if (isMissionStop) {
                val totemPulse = 0.70f + 0.30f * sin(frameTimeSec * 4.5f)
                drawBoxTransformed(s.x + 2.3f, 1.65f, s.z, 0.22f, 3.3f, 0.22f, s.rotYDeg, 0f, 0f, 0.08f, 0.94f, 0.84f, emissive = 0.95f, alpha = 0.86f * totemPulse)
                drawBoxTransformed(s.x + 2.3f, 3.45f, s.z, 0.42f, 0.26f, 0.42f, s.rotYDeg, 0f, 0f, 1.0f, 0.72f, 0.14f, emissive = 1.0f, alpha = 0.95f)
            }
        }
    }

    /**
     * Renders 3D wooden/wrought-iron street benches (bancas), illuminated commercial storefront
     * signs & awnings (rótulos comerciales), and warm nocturnal streetlamp pavement light pools,
     * all distance-culled for consistent Android FPS.
     */
    private fun drawUrbanStreetLife(isDark: Boolean) {
        val maxDist = sim.settings.graphicsQuality.drawDistance
        val benchDist = minOf(maxDist * 0.40f, 102f)
        val signDist = minOf(maxDist * 0.48f, 138f)
        val lampPoolDist = minOf(maxDist * 0.44f, 120f)

        // 1. 3D Wooden & Wrought-Iron Street Benches beside every bus shelter and urban plaza
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.72f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.18f)
        for (s in sim.world.busShelters) {
            val isSide = abs(s.rotYDeg) == 90f
            val bx = if (isSide) s.x else s.x + 2.95f
            val bz = if (isSide) s.z + 2.95f else s.z
            if (sim.world.roadClearance(bx, bz) < 1.8f || !isVisible(bx, bz, benchDist, 6f)) continue
            drawStreetBench3D(bx, bz, s.rotYDeg)
        }
        val plazaBenches = arrayOf(
            floatArrayOf(15.5f, -18.5f, 180f),
            floatArrayOf(-15.5f, 18.5f, 0f),
            floatArrayOf(-190f, -29.5f, 180f),
            floatArrayOf(-346f, 134f, -90f),
            floatArrayOf(-188f, 268f, 0f)
        )
        for (pb in plazaBenches) {
            if (sim.world.roadClearance(pb[0], pb[1]) >= 1.8f && isVisible(pb[0], pb[1], benchDist, 6f)) {
                drawStreetBench3D(pb[0], pb[1], pb[2])
            }
        }

        // 2. Illuminated Commercial Storefront Signs & Striped Awnings (rótulos comerciales)
        val signEmissive = if (isDark) 0.88f else 0.18f
        val awningPalette = arrayOf(
            floatArrayOf(0.84f, 0.22f, 0.18f), // café / bakery crimson
            floatArrayOf(0.10f, 0.56f, 0.48f), // pharmacy / market emerald
            floatArrayOf(0.16f, 0.44f, 0.80f), // mini-super / travel cobalt
            floatArrayOf(0.92f, 0.58f, 0.14f)  // tienda / comedor amber
        )
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.42f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.22f)
        sim.world.buildings.forEachIndexed { idx, b ->
            if (!b.explorable) return@forEachIndexed
            val sx = b.x + b.doorOffsetX
            val sz = b.z + b.doorOffsetZ
            if (!isVisible(sx, sz, signDist, 10f)) return@forEachIndexed
            val tint = awningPalette[idx % awningPalette.size]
            val isSideDoor = abs(b.doorOffsetX) > abs(b.doorOffsetZ)
            val rotY = if (isSideDoor) (if (b.doorOffsetX > 0f) 90f else -90f) else (if (b.doorOffsetZ > 0f) 0f else 180f)
            val ryRad = Math.toRadians(rotY.toDouble()).toFloat()
            val fx = sin(ryRad)
            val fz = cos(ryRad)
            // Striped fabric storefront awning tilted slightly downward
            drawBoxTransformed(sx + fx * 0.72f, 2.95f, sz + fz * 0.72f, 3.2f, 0.10f, 1.45f, rotY, 16f, 0f, tint[0], tint[1], tint[2])
            drawBoxTransformed(sx + fx * 0.72f, 2.98f, sz + fz * 0.72f, 0.62f, 0.10f, 1.46f, rotY, 16f, 0f, 0.96f, 0.95f, 0.92f)
            // Framed commercial neon/LED fascia signboard
            drawBoxTransformed(sx + fx * 0.24f, 3.72f, sz + fz * 0.24f, 3.6f, 0.76f, 0.22f, rotY, 0f, 0f, 0.14f, 0.16f, 0.20f)
            drawBoxTransformed(
                sx + fx * 0.36f, 3.72f, sz + fz * 0.36f,
                3.28f, 0.56f, 0.06f, rotY, 0f, 0f,
                tint[0] * 0.95f + 0.05f, tint[1] * 0.95f + 0.05f, tint[2] * 0.95f + 0.05f,
                emissive = signEmissive
            )
            // Subtle warm sidewalk glow spill outside active shops at dusk/night/rain
            if (isDark || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM) {
                drawBoxTransformed(
                    sx + fx * 1.45f, 0.075f, sz + fz * 1.45f,
                    3.8f, 0.02f, 2.6f, rotY, 0f, 0f,
                    1.0f, 0.88f, 0.64f, emissive = 0.78f, alpha = if (isDark) 0.16f else 0.09f
                )
            }
        }
        // Reset default PBR state
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)

        // 3. Warm Nocturnal Streetlamp Pavement Light Pools (lively night avenues!)
        if (isDark || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM) {
            val poolAlpha = if (isDark) 0.13f else 0.07f
            for (l in sim.world.lamps) {
                if (!isVisible(l.x, l.z, lampPoolDist, 10f)) continue
                drawBoxTransformed(l.x, 0.058f, l.z, 5.2f, 0.015f, 5.2f, 0f, 0f, 0f, 1.0f, 0.86f, 0.54f, emissive = 0.82f, alpha = poolAlpha)
            }
        }
    }

    private fun drawStreetBench3D(bx: Float, bz: Float, rotYDeg: Float) {
        val ryRad = Math.toRadians(rotYDeg.toDouble()).toFloat()
        val rx = cos(ryRad)
        val rz = -sin(ryRad)
        val fx = sin(ryRad)
        val fz = cos(ryRad)
        // Wrought-iron end legs & armrest frames
        for (side in floatArrayOf(-0.68f, 0.68f)) {
            val lx = bx + rx * side
            val lz = bz + rz * side
            drawBoxTransformed(lx, 0.24f, lz, 0.08f, 0.46f, 0.56f, rotYDeg, 0f, 0f, 0.16f, 0.18f, 0.21f)
            drawBoxTransformed(lx - fx * 0.22f, 0.62f, lz - fz * 0.22f, 0.08f, 0.44f, 0.08f, rotYDeg, -10f, 0f, 0.16f, 0.18f, 0.21f)
            drawBoxTransformed(lx, 0.58f, lz, 0.07f, 0.06f, 0.54f, rotYDeg, 0f, 0f, 0.18f, 0.20f, 0.23f)
        }
        // Hardwood seat slats
        drawBoxTransformed(bx + fx * 0.14f, 0.45f, bz + fz * 0.14f, 1.56f, 0.06f, 0.16f, rotYDeg, 0f, 0f, 0.54f, 0.34f, 0.18f)
        drawBoxTransformed(bx, 0.45f, bz, 1.56f, 0.06f, 0.16f, rotYDeg, 0f, 0f, 0.48f, 0.30f, 0.15f)
        drawBoxTransformed(bx - fx * 0.14f, 0.45f, bz - fz * 0.14f, 1.56f, 0.06f, 0.16f, rotYDeg, 0f, 0f, 0.52f, 0.32f, 0.17f)
        // Hardwood backrest slats
        drawBoxTransformed(bx - fx * 0.24f, 0.68f, bz - fz * 0.24f, 1.56f, 0.13f, 0.06f, rotYDeg, -10f, 0f, 0.52f, 0.32f, 0.17f)
        drawBoxTransformed(bx - fx * 0.27f, 0.85f, bz - fz * 0.27f, 1.56f, 0.13f, 0.06f, rotYDeg, -10f, 0f, 0.48f, 0.30f, 0.15f)
    }

    private fun drawWorldGlbProps(isDark: Boolean) {
        val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else if (sim.weather == WeatherType.RAIN || sim.weather == WeatherType.FOG) 0.5f else 0.08f
        val blinkOn = ((System.nanoTime() / 420_000_000L) % 2L) == 0L
        val maxDist = sim.settings.graphicsQuality.drawDistance
        val treeDist = minOf(maxDist * 0.56f, 180f)
        val propDist = minOf(maxDist * 0.44f, 125f)
        val lampDist = minOf(maxDist * 0.58f, 185f)

        // Real 3D landmark buildings — REAL-LIFE LARGE PROPORTIONS!
        cornerCafeModel?.let { m ->
            if (VecMath.dist2D(-22f, 24f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, -22f, 0.02f, 24f, 180f, 1.06f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        familyHouseModel?.let { m ->
            if (VecMath.dist2D(-164f, -20f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, -164f, 0.02f, -20f, 180f, 1.08f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        mediterraneanVillaModel?.let { m ->
            val villas = arrayOf(
                floatArrayOf(-342f, 116f, -90f, 0.92f)
            )
            for (v in villas) {
                if (VecMath.dist2D(v[0], v[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, v[0], 0.02f, v[1], v[2], v[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        townhousesModel?.let { m ->
            val blocks = arrayOf(
                floatArrayOf(64f, 264f, -90f, 1.12f)
            )
            for (th in blocks) {
                if (sim.world.roadClearance(th[0], th[1]) >= 4.0f && VecMath.dist2D(th[0], th[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, th[0], 0.02f, th[1], th[2], th[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        apartmentBlockModel?.let { m ->
            val towers = arrayOf(
                floatArrayOf(-28f, -28f, 0f, 1.20f),
                floatArrayOf(28f, 28f, -90f, 1.08f)
            )
            for (tw in towers) {
                if (sim.world.roadClearance(tw[0], tw[1]) >= 4.0f && VecMath.dist2D(tw[0], tw[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, tw[0], 0.02f, tw[1], tw[2], tw[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        apartmentBlock02Model?.let { m ->
            val towers2 = arrayOf(
                floatArrayOf(-44f, -26f, 90f, 1.20f),
                floatArrayOf(42f, -28f, 180f, 1.24f)
            )
            for (tw in towers2) {
                if (sim.world.roadClearance(tw[0], tw[1]) >= 4.0f && VecMath.dist2D(tw[0], tw[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, tw[0], 0.02f, tw[1], tw[2], tw[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        fountainPlazaModel?.let { m ->
            val plazas = arrayOf(
                floatArrayOf(-44f, 26f, 0f, 0.80f),
                floatArrayOf(-220f, 304f, 0f, 0.78f),
                floatArrayOf(-336f, 152f, 0f, 0.76f)
            )
            for (pl in plazas) {
                if (sim.world.roadClearance(pl[0], pl[1]) >= 4.0f && VecMath.dist2D(pl[0], pl[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, pl[0], 0.02f, pl[1], pl[2], pl[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        supermarketModel?.let { m ->
            val markets = arrayOf(
                floatArrayOf(-198f, -58f, 0f, 0.36f),
                floatArrayOf(-12f, 260f, 180f, 0.35f)
            )
            for (mk in markets) {
                if (sim.world.roadClearance(mk[0], mk[1]) >= 4.0f && VecMath.dist2D(mk[0], mk[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, mk[0], 0.02f, mk[1], mk[2], mk[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        // Parked fictional security patrol vehicles at Frontera Pedro de Alvarado
        cargoTruck6x6Model?.let { m ->
            if (sim.world.roadClearance(218f, 324f) >= 4.0f && VecMath.dist2D(218f, 324f, camPos[0], camPos[2]) < maxDist) {
                drawShadowBlob(218f, 324f, 3.2f, 8.2f, -90f)
                m.draw(worldShader, 218f, 0.02f, 324f, -90f, 0.92f, vpMatrix, modelMatrix, mvpMatrix, nightFactor, lightsOn = isDark)
            }
        }
        mrapModel?.let { m ->
            if (sim.world.roadClearance(244f, 324f) >= 4.0f && VecMath.dist2D(244f, 324f, camPos[0], camPos[2]) < maxDist) {
                drawShadowBlob(244f, 324f, 3.2f, 7.6f, -90f)
                m.draw(worldShader, 244f, 0.02f, 324f, -90f, 0.88f, vpMatrix, modelMatrix, mvpMatrix, nightFactor, lightsOn = isDark)
            }
        }

        // Traffic signal mast at main Ciudad de Guatemala intersection (outside asphalt!)
        trafficSignalModel?.let { m ->
            if (sim.world.roadClearance(9.5f, 9.5f) >= 1.8f && VecMath.dist2D(9.5f, 9.5f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, 9.5f, 0.02f, 9.5f, -90f, 1.0f, vpMatrix, modelMatrix, mvpMatrix, nightFactor, sirenRedOn = isDark || blinkOn)
            }
        }

        // Street food carts strictly off-road beside terminals & plazas
        foodCartModel?.let { m ->
            val carts = arrayOf(floatArrayOf(13.5f, -14.5f, -90f), floatArrayOf(-166f, -50f, 180f), floatArrayOf(-346f, 118f, -90f))
            for (c in carts) {
                if (sim.world.roadClearance(c[0], c[1]) >= 2.2f && VecMath.dist2D(c[0], c[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, c[0], 0.02f, c[1], c[2], 1.0f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }

        // Vending machines, litter bins & dumpsters strictly outside every road!
        vendingMachineModel?.let { m ->
            val machines = arrayOf(
                floatArrayOf(12.5f, -16.2f, 0f),
                floatArrayOf(25.2f, 226.5f, 0f),
                floatArrayOf(-224.2f, 267.0f, 0f),
                floatArrayOf(-168.0f, -29.0f, 180f)
            )
            for (vm in machines) {
                if (sim.world.roadClearance(vm[0], vm[1]) >= 2.0f && VecMath.dist2D(vm[0], vm[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, vm[0], 0.02f, vm[1], vm[2], 1.0f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        litterBinModel?.let { m ->
            val bins = arrayOf(
                floatArrayOf(10.5f, 10.5f),
                floatArrayOf(-10.5f, -10.5f),
                floatArrayOf(-198f, -27.5f),
                floatArrayOf(-348f, 130.8f),
                floatArrayOf(42f, 227.5f),
                floatArrayOf(238f, 297.5f),
                floatArrayOf(-202f, 267.5f)
            )
            for (bn in bins) {
                if (sim.world.roadClearance(bn[0], bn[1]) >= 1.8f && VecMath.dist2D(bn[0], bn[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, bn[0], 0.02f, bn[1], 0f, 1.0f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        dumpsterModel?.let { m ->
            val dumpsters = arrayOf(
                floatArrayOf(-34f, 28f, 90f),
                floatArrayOf(-40f, 46f, 90f),
                floatArrayOf(-210f, -56f, 0f),
                floatArrayOf(53.2f, 262f, 90f)
            )
            for (dp in dumpsters) {
                if (sim.world.roadClearance(dp[0], dp[1]) >= 2.2f && VecMath.dist2D(dp[0], dp[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, dp[0], 0.02f, dp[1], dp[2], 1.0f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }

        // Highway billboards well clear of asphalt shoulders
        billboardModel?.let { m ->
            val boards = arrayOf(
                floatArrayOf(20f, 92f, 0f),
                floatArrayOf(-92f, -20f, 90f),
                floatArrayOf(115f, 244f, 30f)
            )
            for (bb in boards) {
                if (sim.world.roadClearance(bb[0], bb[1]) >= 3.5f && VecMath.dist2D(bb[0], bb[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, bb[0], 0.02f, bb[1], bb[2], 1.0f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }

        // Fire hydrants strictly on sidewalks (ZERO road obstacles!)
        fireHydrantModel?.let { m ->
            val hydrants = arrayOf(floatArrayOf(10.2f, -16f), floatArrayOf(-10.2f, 16f), floatArrayOf(-194f, -27.5f))
            for (fh in hydrants) {
                if (sim.world.roadClearance(fh[0], fh[1]) >= 1.8f && VecMath.dist2D(fh[0], fh[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, fh[0], 0.02f, fh[1], 0f, 1.25f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        // Checkpoints & barriers moved OFF asphalt roadway onto verge shoulders!
        roadWorksSignModel?.let { m ->
            val signs = arrayOf(floatArrayOf(212f, 299f, 90f), floatArrayOf(38f, 228f, 0f), floatArrayOf(-138f, -28f, -90f))
            for (rs in signs) {
                if (sim.world.roadClearance(rs[0], rs[1]) >= 2.2f && VecMath.dist2D(rs[0], rs[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, rs[0], 0.02f, rs[1], rs[2], 1.1f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        roadBarrierModel?.let { m ->
            val barriers = arrayOf(
                floatArrayOf(214f, 299f, 0f),
                floatArrayOf(214f, 321f, 0f),
                floatArrayOf(36f, 229f, 0f)
            )
            for (b in barriers) {
                if (sim.world.roadClearance(b[0], b[1]) >= 2.2f && VecMath.dist2D(b[0], b[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, b[0], 0.02f, b[1], b[2], 1.2f, vpMatrix, modelMatrix, mvpMatrix, nightFactor, blinkActive = blinkOn)
                }
            }
        }

        // Real 3D Street Lights (LOD + frustum culled + verified road clearance)
        streetLightModel?.let { m ->
            for (l in sim.world.lamps) {
                if (!isVisible(l.x, l.z, lampDist, 10f)) continue
                m.draw(worldShader, l.x, 0.02f, l.z, l.rotYDeg, 0.9f, vpMatrix, modelMatrix, mvpMatrix, nightFactor, lightsOn = isDark)
            }
        }

        // Utility poles strictly outside road shoulders
        utilityPoleModel?.let { m ->
            val poles = arrayOf(
                floatArrayOf(13f, 68f, 0f),
                floatArrayOf(18f, 118f, 0f),
                floatArrayOf(26f, 178f, 0f),
                floatArrayOf(-92f, 4f, 18f),
                floatArrayOf(-136f, -12f, 18f),
                floatArrayOf(110f, 240f, -26f),
                floatArrayOf(176f, 276f, -26f)
            )
            for (p in poles) {
                if (sim.world.roadClearance(p[0], p[1]) >= 2.5f && isVisible(p[0], p[1], lampDist, 10f)) {
                    m.draw(worldShader, p[0], 0.02f, p[1], p[2], 0.95f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }

        // Real 3D Stop, Speed Limit, Direction & Warning Traffic Signs
        val signReflect = if (isDark) 0.42f else 0.04f
        for (s in sim.world.signs) {
            if (!isVisible(s.x, s.z, propDist, 8f)) continue
            when (s.kind.name) {
                "STOP" -> stopSignModel?.draw(worldShader, s.x, 0.02f, s.z, s.rotYDeg, 1.15f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                "SPEED_LIMIT" -> speedLimitSignModel?.draw(worldShader, s.x, 0.02f, s.z, s.rotYDeg, 1.15f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                "DIRECTION" -> {
                    val ryRad = Math.toRadians(s.rotYDeg.toDouble()).toFloat()
                    val rx = cos(ryRad)
                    val rz = -sin(ryRad)
                    val fx = sin(ryRad)
                    val fz = cos(ryRad)
                    GLES20.glUniform1f(worldShader.uMatRoughness, 0.34f)
                    GLES20.glUniform1f(worldShader.uMatMetallic, 0.42f)
                    // Twin galvanized steel posts
                    drawBoxTransformed(s.x - rx * 0.62f, 1.8f, s.z - rz * 0.62f, 0.12f, 3.6f, 0.12f, s.rotYDeg, 0f, 0f, 0.64f, 0.68f, 0.72f)
                    drawBoxTransformed(s.x + rx * 0.62f, 1.8f, s.z + rz * 0.62f, 0.12f, 3.6f, 0.12f, s.rotYDeg, 0f, 0f, 0.64f, 0.68f, 0.72f)
                    // Reflective green highway directional plate with white frame & arrow chevron
                    drawBoxTransformed(s.x, 3.25f, s.z, 2.24f, 1.04f, 0.12f, s.rotYDeg, 0f, 0f, 0.94f, 0.96f, 0.97f, emissive = signReflect * 0.6f)
                    drawBoxTransformed(s.x + fx * 0.07f, 3.25f, s.z + fz * 0.07f, 2.04f, 0.84f, 0.04f, s.rotYDeg, 0f, 0f, 0.04f, 0.50f, 0.28f, emissive = signReflect)
                    drawBoxTransformed(s.x + fx * 0.10f, 3.36f, s.z + fz * 0.10f, 1.32f, 0.12f, 0.03f, s.rotYDeg, 0f, 0f, 0.96f, 0.97f, 0.98f, emissive = signReflect * 0.9f)
                    drawBoxTransformed(s.x + fx * 0.10f, 3.12f, s.z + fz * 0.10f, 0.92f, 0.10f, 0.03f, s.rotYDeg, 0f, 0f, 0.96f, 0.97f, 0.98f, emissive = signReflect * 0.9f)
                    drawBoxTransformed(s.x + rx * 0.68f + fx * 0.10f, 3.24f, s.z + rz * 0.68f + fz * 0.10f, 0.26f, 0.10f, 0.03f, s.rotYDeg, 0f, -45f, 0.96f, 0.97f, 0.98f, emissive = signReflect * 0.9f)
                    GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
                    GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
                }
                "WARNING" -> {
                    val ryRad = Math.toRadians(s.rotYDeg.toDouble()).toFloat()
                    val fx = sin(ryRad)
                    val fz = cos(ryRad)
                    GLES20.glUniform1f(worldShader.uMatRoughness, 0.36f)
                    GLES20.glUniform1f(worldShader.uMatMetallic, 0.35f)
                    drawBoxTransformed(s.x, 1.55f, s.z, 0.12f, 3.1f, 0.12f, s.rotYDeg, 0f, 0f, 0.62f, 0.66f, 0.70f)
                    // High-visibility yellow diamond caution plate with black border & alert bar
                    drawBoxTransformed(s.x, 3.05f, s.z, 0.96f, 0.96f, 0.08f, s.rotYDeg, 0f, 45f, 0.12f, 0.12f, 0.14f)
                    drawBoxTransformed(s.x + fx * 0.05f, 3.05f, s.z + fz * 0.05f, 0.84f, 0.84f, 0.04f, s.rotYDeg, 0f, 45f, 0.98f, 0.78f, 0.08f, emissive = signReflect)
                    drawBoxTransformed(s.x + fx * 0.08f, 3.14f, s.z + fz * 0.08f, 0.12f, 0.36f, 0.03f, s.rotYDeg, 0f, 0f, 0.10f, 0.10f, 0.12f)
                    drawBoxTransformed(s.x + fx * 0.08f, 2.86f, s.z + fz * 0.08f, 0.12f, 0.11f, 0.03f, s.rotYDeg, 0f, 0f, 0.10f, 0.10f, 0.12f)
                    GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
                    GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
                }
                else -> Unit
            }
        }

        // Real 3D Trees (Pine, Oak, Fan Palm) with smart LOD + frustum culling
        for (t in sim.world.trees) {
            if (!isVisible(t.x, t.z, treeDist, 14f)) continue
            val model = when (t.type) {
                TreeType.PINE -> pineTreeModel
                TreeType.BROADLEAF -> oakTreeModel
                TreeType.PALM -> fanPalmModel
            } ?: continue
            val rot = ((t.x * 17f + t.z * 31f) % 360f)
            model.draw(worldShader, t.x, 0.02f, t.z, rot, t.scale * 0.68f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
        }

        // Lush bushes & flowering shrubs strictly outside every road!
        roundBushModel?.let { m ->
            val bushes = arrayOf(
                floatArrayOf(-38f, 16f, 0f, 0.95f),
                floatArrayOf(18f, -15f, 90f, 0.8f),
                floatArrayOf(-346f, 134f, 60f, 0.92f),
                floatArrayOf(-334f, 158f, 110f, 0.95f),
                floatArrayOf(202f, 294f, 35f, 0.85f)
            )
            for (b in bushes) {
                if (sim.world.roadClearance(b[0], b[1]) >= 2.2f && VecMath.dist2D(b[0], b[1], camPos[0], camPos[2]) < treeDist) {
                    m.draw(worldShader, b[0], 0.02f, b[1], b[2], b[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        floweringShrubModel?.let { m ->
            val shrubs = arrayOf(
                floatArrayOf(-38f, 32f, 25f, 0.9f),
                floatArrayOf(-172f, -24f, 10f, 0.82f),
                floatArrayOf(38f, 226f, 40f, 0.82f)
            )
            for (sh in shrubs) {
                if (sim.world.roadClearance(sh[0], sh[1]) >= 2.2f && VecMath.dist2D(sh[0], sh[1], camPos[0], camPos[2]) < treeDist) {
                    m.draw(worldShader, sh[0], 0.02f, sh[1], sh[2], sh[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        // Extra GLB landmarks in the 4 regional cities (Cobán, Huehuetenango, Chiquimula, Retalhuleu)
        apartmentBlockModel?.let { m ->
            val eastTowers = arrayOf(floatArrayOf(356f, -64f, 0f, 1.0f), floatArrayOf(336f, -64f, 90f, 0.92f))
            for (tw in eastTowers) {
                if (sim.world.roadClearance(tw[0], tw[1]) >= 4.0f && VecMath.dist2D(tw[0], tw[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, tw[0], 0.02f, tw[1], tw[2], tw[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        apartmentBlock02Model?.let { m ->
            if (sim.world.roadClearance(422f, -64f) >= 4.0f && VecMath.dist2D(422f, -64f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, 422f, 0.02f, -64f, -90f, 1.05f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        fountainPlazaModel?.let { m ->
            val newPlazas = arrayOf(
                floatArrayOf(-346f, 466f, 0f, 0.62f) // Retalhuleu plaza (off road)
            )
            for (pl in newPlazas) {
                if (sim.world.roadClearance(pl[0], pl[1]) >= 4.0f && VecMath.dist2D(pl[0], pl[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, pl[0], 0.02f, pl[1], pl[2], pl[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }
        townhousesModel?.let { m ->
            val newBlocks = arrayOf(
                floatArrayOf(68f, -238f, 0f, 1.12f),
                floatArrayOf(-396f, -198f, 90f, 1.12f),
                floatArrayOf(426f, -18f, -90f, 1.12f),
                floatArrayOf(-272f, 466f, 0f, 1.12f)
            )
            for (th in newBlocks) {
                if (sim.world.roadClearance(th[0], th[1]) >= 4.0f && VecMath.dist2D(th[0], th[1], camPos[0], camPos[2]) < maxDist) {
                    m.draw(worldShader, th[0], 0.02f, th[1], th[2], th[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                }
            }
        }

        // Populated REAL-LIFE LARGE suburban houses, cottages, cabins & playgrounds lining roads and neighborhoods
        val houseDist = minOf(maxDist * 0.78f, 260f)
        for (hp in sim.world.houses) {
            if (!isVisible(hp.x, hp.z, houseDist, 20f)) continue
            val m = when (hp.kind) {
                0 -> familyHouseModel
                1 -> modernHouseModel ?: familyHouseModel
                2 -> bungalowModel ?: familyHouseModel
                3 -> beachHouseModel ?: bungalowModel
                4 -> stoneCottageModel ?: familyHouseModel
                5 -> victorianHouseModel ?: familyHouseModel
                6 -> tinyHouseModel ?: familyHouseModel
                7 -> logCabinModel ?: stoneCottageModel
                8 -> aFrameCabinModel ?: logCabinModel
                9 -> containerHomeModel ?: modernHouseModel
                10 -> mediterraneanVillaModel ?: familyHouseModel
                11 -> townhousesModel ?: familyHouseModel
                12 -> apartmentBlockModel ?: familyHouseModel
                13 -> apartmentBlock02Model ?: familyHouseModel
                14 -> cornerCafeModel ?: familyHouseModel
                15 -> playgroundModel ?: roundBushModel
                else -> familyHouseModel
            } ?: continue
            // Normalize smaller house models upward so EVERY home looks life-size beside an 11m bus!
            val sizeBoost = when (hp.kind) {
                6 -> 1.55f // tiny_house
                4 -> 1.24f // stone_cottage
                7, 8 -> 1.18f // log/a-frame cabins
                9 -> 1.28f // container_home
                else -> 1.0f
            }
            m.draw(worldShader, hp.x, 0.02f, hp.z, hp.rotYDeg, hp.scale * sizeBoost, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
        }

        drawCulturalLandmarks(maxDist, nightFactor)
    }

    private fun drawCulturalLandmarks(maxDist: Float, nightFactor: Float) {
        val farDist = maxDist * 1.9f
        // Dramatic warm heritage uplight pools at night for Antigua's Arch, La Merced & Tikal
        if (nightFactor > 0.45f) {
            if (VecMath.dist2D(-180f, -40f, camPos[0], camPos[2]) < maxDist) {
                drawBoxTransformed(-180f, 0.09f, -49f, 5.8f, 0.04f, 4.6f, 0f, 0f, 0f, 1.0f, 0.78f, 0.34f, emissive = 0.90f, alpha = 0.20f)
                drawBoxTransformed(-180f, 0.09f, -31f, 5.8f, 0.04f, 4.6f, 0f, 0f, 0f, 1.0f, 0.78f, 0.34f, emissive = 0.90f, alpha = 0.20f)
            }
            if (VecMath.dist2D(-180f, -108f, camPos[0], camPos[2]) < maxDist) {
                drawBoxTransformed(-180f, 0.14f, -100f, 22f, 0.05f, 8.5f, 0f, 0f, 0f, 1.0f, 0.80f, 0.42f, emissive = 0.90f, alpha = 0.22f)
            }
            if (VecMath.dist2D(-42f, -124f, camPos[0], camPos[2]) < farDist) {
                drawBoxTransformed(-42f, 0.18f, -102f, 24f, 0.06f, 12f, 0f, 0f, 0f, 0.96f, 0.56f, 0.22f, emissive = 0.85f, alpha = 0.20f)
            }
        }

        // --- GUATEMALA / AMÉRICAS (Antigua Colonial, Atitlán, Xela, Cobán, Capital, Caribe) ---
        colonialHouseModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-124f, -68f, -90f, 0.92f),  // Antigua
                floatArrayOf(-292f, 118f, -90f, 0.88f),  // Panajachel
                floatArrayOf(146f, -236f, 0f, 0.90f),    // Cobán
                floatArrayOf(-34f, -84f, 0f, 0.92f)      // Capital Centro Histórico
            )
            for (it in items) if (sim.world.roadClearance(it[0], it[1]) >= 8.0f && VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.02f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        flowerShopModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-162f, 28f, 180f, 1.18f) // Antigua floral storefront
            )
            for (it in items) if (sim.world.roadClearance(it[0], it[1]) >= 6.0f && VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.02f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        clockTowerModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-244f, -62f, 90f, 0.92f),  // Antigua West Plaza tower
                floatArrayOf(-148f, 256f, 0f, 0.90f),   // Quetzaltenango tower
                floatArrayOf(144f, -334f, 0f, 0.92f)    // Cobán Verapaz tower
            )
            for (it in items) if (sim.world.roadClearance(it[0], it[1]) >= 7.0f && VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, it[0], 0.02f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        townBandstandModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-352f, 466f, 0f, 0.82f),   // Retalhuleu Parque Central
                floatArrayOf(406f, -12f, 0f, 0.82f)     // Chiquimula Parque Central
            )
            for (it in items) if (sim.world.roadClearance(it[0], it[1]) >= 7.0f && VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.02f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        colonialArcadeModel?.let { m ->
            val items = arrayOf(floatArrayOf(-134f, -56f, 90f, 0.85f), floatArrayOf(160f, -290f, -90f, 0.82f))
            for (it in items) if (sim.world.roadClearance(it[0], it[1]) >= 5.0f && VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.02f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        plazaBandstandModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-198f, -76f, 0f, 0.78f),
                floatArrayOf(-322f, -264f, 0f, 0.78f),
                floatArrayOf(52f, 24f, 0f, 0.78f)
            )
            for (it in items) if (sim.world.roadClearance(it[0], it[1]) >= 4.0f && VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.02f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        paperBannersModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-150f, -64f, 0f, 0.62f),
                floatArrayOf(-160f, -76f, 90f, 0.62f),
                floatArrayOf(-348f, 128f, 90f, 0.62f)
            )
            for (it in items) if (VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.45f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        trajineraBoatModel?.let { m ->
            val items = arrayOf(floatArrayOf(-408f, 114f, 25f, 0.78f), floatArrayOf(-416f, 134f, -18f, 0.78f))
            for (it in items) if (VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.55f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        stoneRuinHouseModel?.let { m ->
            val items = arrayOf(floatArrayOf(-412f, -184f, 30f, 0.95f), floatArrayOf(48f, -304f, -20f, 0.95f))
            for (it in items) if (VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.72f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        llamaModel?.let { m ->
            val items = arrayOf(floatArrayOf(-402f, -176f, 40f, 0.85f), floatArrayOf(-264f, 308f, -60f, 0.85f))
            for (it in items) if (VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.68f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        classicCarModel?.let { m ->
            val items = arrayOf(floatArrayOf(-146f, -48f, 90f, 0.72f), floatArrayOf(340f, -22f, 0f, 0.72f))
            for (it in items) if (VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.58f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        tukTukModel?.let { m ->
            val items = arrayOf(
                floatArrayOf(-349f, 134f, -90f, 0.85f),
                floatArrayOf(-171f, -49f, 180f, 0.85f),
                floatArrayOf(-304f, 430f, 90f, 0.85f)
            )
            for (it in items) if (VecMath.dist2D(it[0], it[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, it[0], 0.68f, it[1], it[2], it[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }

        // --- EUROPA (Valle Noreste: París, Roma, Atenas, Berlín) ---
        eiffelTowerModel?.let { m ->
            if (VecMath.dist2D(228f, -148f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 228f, 0.22f, -148f, 0f, 0.24f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    val shimmer = 0.78f + 0.22f * sin(frameTimeSec * 2.2f)
                    drawBoxTransformed(228f, 0.14f, -148f, 18f, 0.08f, 18f, 0f, 0f, 0f, 1.0f, 0.80f, 0.36f, emissive = 0.92f, alpha = 0.26f * shimmer)
                    // Summit aviation/lighthouse beacon sweep glow
                    drawBoxTransformed(228f, 38.0f, -148f, 1.4f, 1.4f, 1.4f, frameTimeSec * 90f, 0f, 0f, 1.0f, 0.92f, 0.62f, emissive = 1.0f, alpha = 0.90f * shimmer)
                    drawBoxTransformed(228f, 38.0f, -148f, 12.0f, 0.45f, 0.75f, frameTimeSec * 52f, 0f, 0f, 1.0f, 0.92f, 0.68f, emissive = 0.95f, alpha = 0.22f)
                }
            }
        }
        triumphalArchModel?.let { m ->
            if (VecMath.dist2D(172f, -148f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 172f, 0.30f, -148f, 0f, 0.38f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(172f, 0.14f, -148f, 14f, 0.08f, 10f, 0f, 0f, 0f, 1.0f, 0.84f, 0.52f, emissive = 0.88f, alpha = 0.22f)
                }
            }
        }
        brandenburgGateModel?.let { m ->
            if (VecMath.dist2D(248f, -96f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 248f, 0.32f, -96f, 90f, 0.42f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(248f, 0.14f, -96f, 10f, 0.08f, 18f, 0f, 0f, 0f, 1.0f, 0.86f, 0.56f, emissive = 0.88f, alpha = 0.22f)
                }
            }
        }
        acropolisTempleModel?.let { m ->
            if (VecMath.dist2D(218f, -218f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 218f, 0.34f, -218f, 12f, 0.42f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(218f, 0.14f, -218f, 16f, 0.08f, 14f, 12f, 0f, 0f, 1.0f, 0.88f, 0.62f, emissive = 0.88f, alpha = 0.20f)
                }
            }
        }
        romanForumModel?.let { m ->
            if (VecMath.dist2D(170f, -206f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, 170f, 0.26f, -206f, -15f, 0.32f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(170f, 0.14f, -206f, 15f, 0.08f, 11f, -15f, 0f, 0f, 1.0f, 0.82f, 0.48f, emissive = 0.86f, alpha = 0.18f)
                }
            }
        }
        greekTheatreModel?.let { m ->
            if (VecMath.dist2D(274f, -184f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, 274f, 0.20f, -184f, 30f, 0.38f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }

        // --- ASIA (Valle Noroeste: Gran Muralla China & Sakura Japón) ---
        greatWallTowerModel?.let { m ->
            if (VecMath.dist2D(-116f, -148f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, -116f, 4.6f, -148f, 8f, 0.78f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(-116f, 4.4f, -148f, 14f, 0.10f, 14f, 8f, 0f, 0f, 1.0f, 0.74f, 0.36f, emissive = 0.88f, alpha = 0.22f)
                }
            }
        }
        cherryTreeModel?.let { m ->
            val trees = arrayOf(
                floatArrayOf(-100f, -132f, 0f, 1.0f),
                floatArrayOf(-132f, -136f, 60f, 0.95f),
                floatArrayOf(-54f, 18f, 120f, 0.92f),
                floatArrayOf(118f, -286f, 40f, 1.0f),
                floatArrayOf(166f, -242f, 180f, 0.95f)
            )
            for (t in trees) if (VecMath.dist2D(t[0], t[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, t[0], 0.72f, t[1], t[2], t[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }

        // --- ÁFRICA Y MEDIO ORIENTE (Valle Sureste: Egipto, Marruecos, Petra) ---
        greatPyramidModel?.let { m ->
            if (VecMath.dist2D(212f, 198f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 212f, 0.38f, 198f, 0f, 0.26f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(212f, 0.14f, 198f, 28f, 0.08f, 28f, 0f, 0f, 0f, 1.0f, 0.78f, 0.34f, emissive = 0.85f, alpha = 0.20f)
                }
            }
        }
        sphinxStatueModel?.let { m ->
            if (VecMath.dist2D(168f, 166f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 168f, 0.38f, 166f, -90f, 0.48f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(168f, 0.14f, 166f, 14f, 0.08f, 10f, 0f, 0f, 0f, 1.0f, 0.80f, 0.38f, emissive = 0.88f, alpha = 0.22f)
                }
            }
        }
        camelModel?.let { m ->
            val camels = arrayOf(floatArrayOf(158f, 184f, 25f, 0.85f), floatArrayOf(172f, 192f, -35f, 0.85f))
            for (c in camels) if (VecMath.dist2D(c[0], c[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, c[0], 0.68f, c[1], c[2], c[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
            }
        }
        medinaGateModel?.let { m ->
            if (VecMath.dist2D(248f, 112f, camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, 248f, 0.56f, 112f, 90f, 0.72f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(248f, 0.16f, 112f, 9.5f, 0.08f, 14f, 0f, 0f, 0f, 1.0f, 0.72f, 0.32f, emissive = 0.86f, alpha = 0.20f)
                }
            }
        }
        petraFacadeModel?.let { m ->
            if (VecMath.dist2D(286f, 152f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, 286f, 0.38f, 152f, -90f, 0.48f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(286f, 0.16f, 152f, 12f, 0.08f, 18f, 0f, 0f, 0f, 1.0f, 0.62f, 0.28f, emissive = 0.90f, alpha = 0.22f)
                }
            }
        }

        // --- OCEANÍA / LAGO DE ATITLÁN (Puente de Sídney & Veleros) ---
        sydneyBridgeModel?.let { m ->
            if (VecMath.dist2D(-448f, 52f, camPos[0], camPos[2]) < farDist) {
                m.draw(worldShader, -448f, 0.22f, 52f, 90f, 0.36f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    drawBoxTransformed(-448f, 0.20f, 52f, 16f, 0.08f, 44f, 0f, 0f, 0f, 0.20f, 0.86f, 0.96f, emissive = 0.88f, alpha = 0.16f)
                }
            }
        }
        harbourYachtModel?.let { m ->
            val yachts = arrayOf(floatArrayOf(-456f, 126f, 35f, 0.85f), floatArrayOf(-428f, 168f, -40f, 0.85f))
            for (y in yachts) if (VecMath.dist2D(y[0], y[1], camPos[0], camPos[2]) < maxDist) {
                m.draw(worldShader, y[0], 0.52f, y[1], y[2], y[3], vpMatrix, modelMatrix, mvpMatrix, nightFactor)
                if (nightFactor > 0.45f) {
                    // Warm cabin lantern + port/starboard maritime nav dots reflected on Atitlán water
                    drawBoxTransformed(y[0], 2.2f, y[1], 1.2f, 0.38f, 1.8f, y[2], 0f, 0f, 1.0f, 0.86f, 0.54f, emissive = 0.95f, alpha = 0.72f)
                    drawBoxTransformed(y[0] - 0.9f, 1.35f, y[1] + 0.6f, 0.26f, 0.22f, 0.26f, y[2], 0f, 0f, 1.0f, 0.16f, 0.12f, emissive = 1.0f, alpha = 0.90f)
                    drawBoxTransformed(y[0] + 0.9f, 1.35f, y[1] + 0.6f, 0.26f, 0.22f, 0.26f, y[2], 0f, 0f, 0.12f, 0.96f, 0.42f, emissive = 1.0f, alpha = 0.90f)
                }
            }
        }
    }

    private fun drawDepotParkedBuses(isDark: Boolean) {
        val distToDepot = VecMath.dist2D(130f, -42f, camPos[0], camPos[2])
        if (distToDepot > 280f) {
            if (depotBusModels.isNotEmpty()) {
                for (m in depotBusModels.values) {
                    if (m !== activeBusModel && m !== garageBusModel) m.release()
                }
                depotBusModels.clear()
                depotLoadedCount = 0
            }
            return
        }
        if (distToDepot > 148f) return
        if (!isVisible(130f, -42f, 155f, 48f)) return

        val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else 0.16f
        val activeId = sim.activeBusSpec?.id ?: "urbano_gt42"
        var loadedThisFrame = false

        // Night-time floodlight pools & amber depot gate beacon for Base Central de Buses
        if (isDark || sim.weather == WeatherType.STORM) {
            drawBoxTransformed(116f, 0.09f, -42f, 22f, 0.03f, 22f, 0f, 0f, 0f, 1.0f, 0.90f, 0.64f, emissive = 0.85f, alpha = 0.14f)
            drawBoxTransformed(146f, 0.09f, -42f, 22f, 0.03f, 22f, 0f, 0f, 0f, 0.82f, 0.94f, 1.0f, emissive = 0.85f, alpha = 0.14f)
        }
        val beaconOn = ((System.nanoTime() / 520_000_000L) % 2L) == 0L
        if (beaconOn) {
            drawBoxTransformed(130f, 4.8f, -12f, 0.42f, 0.42f, 0.42f, 0f, 0f, 0f, 1.0f, 0.62f, 0.10f, emissive = 1.0f, alpha = 0.95f)
        }

        for (bay in sim.world.depotBays) {
            // Subtle crisp parking bay side stripes
            drawBoxTransformed(bay.x - 1.95f, 0.06f, bay.z, 0.12f, 0.03f, 11.4f, bay.rotYDeg, 0f, 0f, 0.96f, 0.78f, 0.22f, emissive = 0.45f, alpha = 0.55f)
            drawBoxTransformed(bay.x + 1.95f, 0.06f, bay.z, 0.12f, 0.03f, 11.4f, bay.rotYDeg, 0f, 0f, 0.96f, 0.78f, 0.22f, emissive = 0.45f, alpha = 0.55f)
            // If this is the bus currently driven out of the depot, draw a glowing cyan reserved floor strip
            if (bay.busId == activeId && VecMath.dist2D(sim.busX, sim.busZ, bay.x, bay.z) > 10f) {
                drawBoxTransformed(bay.x, 0.08f, bay.z, 3.6f, 0.05f, 11.2f, 0f, 0f, 0f, 0.09f, 0.92f, 0.85f, emissive = 0.72f, alpha = 0.25f)
                continue
            }
            if (VecMath.dist2D(sim.busX, sim.busZ, bay.x, bay.z) < 6f) continue

            val path = glbPathForBus(bay.busId)
            var model = depotBusModels[bay.busId]
            if (model == null) {
                model = when {
                    path == activeBusModelPath && activeBusModel != null -> activeBusModel
                    path == garageBusModelPath && garageBusModel != null -> garageBusModel
                    !loadedThisFrame -> {
                        loadedThisFrame = true
                        GlbModel.loadFromAssets(context, path)?.also {
                            depotBusModels[bay.busId] = it
                            depotLoadedCount++
                        }
                    }
                    else -> null
                }
            }
            if (model != null) {
                val savedHex = sim.fleetColors[bay.busId]
                val tint = if (savedHex != null) VecMath.hexToRgb(savedHex) else null
                drawShadowBlob(bay.x, bay.z, 3.6f, 11.8f, bay.rotYDeg)
                model.draw(
                    shader = worldShader,
                    worldX = bay.x,
                    worldY = 0.02f,
                    worldZ = bay.z,
                    rotYDeg = bay.rotYDeg,
                    scale = 1.0f,
                    vpMatrix = vpMatrix,
                    scratchModel = modelMatrix,
                    scratchMvp = mvpMatrix,
                    nightFactor = nightFactor,
                    lightsOn = isDark,
                    liveryTint = tint
                )
                if (bay.busId == "urbano_gt42") {
                    guatemalanBusMod.draw(
                        shader = worldShader,
                        unitBoxMesh = unitBoxMesh,
                        vpMatrix = vpMatrix,
                        scratchModel = modelMatrix,
                        scratchMvp = mvpMatrix,
                        x = bay.x,
                        z = bay.z,
                        yDeg = bay.rotYDeg,
                        pitchDeg = 0f,
                        rollDeg = 0f,
                        lightsOn = isDark,
                        isDark = isDark,
                        timeSec = frameTimeSec,
                        presetId = sim.settings.gtLiveryId,
                        rackEnabled = sim.settings.gtRackEnabled,
                        exhaustEnabled = sim.settings.gtExhaustEnabled,
                        bullbarEnabled = sim.settings.gtBullbarEnabled,
                        neonEnabled = sim.settings.gtNeonEnabled
                    )
                }
            }
        }
    }

    private fun drawZoneAndGpsMarkers(timeSec: Float) {
        val pulse = 0.76f + 0.24f * sin(timeSec * 4.2f)
        val spin = (timeSec * 42f) % 360f
        // Service zones (gas, workshop, border, fleet depot garage) with concentric pulse rings
        for (sz in sim.world.serviceZones) {
            if (!isVisible(sz.x, sz.z, 260f, 18f)) continue
            val (r, g, b) = when (sz.kind.name) {
                "GAS" -> Triple(0.98f, 0.65f, 0.12f)
                "WORKSHOP" -> Triple(0.22f, 0.74f, 0.96f)
                "GARAGE_DEPOT" -> Triple(0.10f, 0.92f, 0.78f)
                else -> Triple(0.95f, 0.28f, 0.28f)
            }
            drawBoxTransformed(sz.x, 0.08f, sz.z, 5.8f * pulse, 0.06f, 5.8f * pulse, 0f, 0f, 0f, r, g, b, emissive = 0.85f, alpha = 0.34f)
            drawBoxTransformed(sz.x, 0.10f, sz.z, 3.6f, 0.06f, 3.6f, spin * 0.5f, 0f, 0f, r, g, b, emissive = 0.95f, alpha = 0.28f)
            drawBoxTransformed(sz.x, 4.6f, sz.z, 0.48f, 9.0f, 0.48f, spin * 0.4f, 0f, 0f, r, g, b, emissive = 0.88f, alpha = 0.12f)
            drawBoxTransformed(sz.x, 2.6f + sin(timeSec * 3.0f) * 0.45f, sz.z, 0.62f, 0.62f, 0.62f, spin, 45f, 45f, r, g, b, emissive = 1.0f, alpha = 0.88f)
            // Twin corner guide pylons framing gas/workshop/garage bays
            drawBoxTransformed(sz.x - 2.6f, 1.3f, sz.z, 0.14f, 2.6f, 0.14f, 0f, 0f, 0f, r, g, b, emissive = 0.95f, alpha = 0.42f * pulse)
            drawBoxTransformed(sz.x + 2.6f, 1.3f, sz.z, 0.14f, 2.6f, 0.14f, 0f, 0f, 0f, r, g, b, emissive = 0.95f, alpha = 0.42f * pulse)
        }

        // Active mission GPS destination beacon (emerald pickup / amber dropoff for instant readability)
        val m = sim.activeMission ?: return
        val isDropoff = m.passengersPickedUp
        val tx = if (isDropoff) m.destinationCity.x else m.originCity.x
        val tz = if (isDropoff) m.destinationCity.z else m.originCity.z
        val mr = if (isDropoff) 1.0f else 0.09f
        val mg = if (isDropoff) 0.72f else 0.94f
        val mb = if (isDropoff) 0.14f else 0.76f
        drawBoxTransformed(tx, 9.0f, tz, 1.5f, 18.0f, 1.5f, spin, 0f, 0f, mr, mg, mb, emissive = 0.95f, alpha = 0.26f)
        drawBoxTransformed(tx, 6.2f + sin(timeSec * 3.2f) * 1.2f, tz, 2.1f, 2.1f, 2.1f, spin * 1.5f, 45f, 45f, mr, mg, mb, emissive = 1.0f, alpha = 0.85f)
        drawBoxTransformed(tx, 11.2f, tz, 3.8f, 0.22f, 0.38f, spin * 1.8f, 0f, 0f, mr, mg, mb, emissive = 1.0f, alpha = 0.72f)
        drawBoxTransformed(tx, 0.12f, tz, 9.2f * pulse, 0.08f, 9.2f * pulse, 0f, 0f, 0f, mr, mg, mb, emissive = 0.9f, alpha = 0.44f)
        drawBoxTransformed(tx, 0.14f, tz, 5.4f, 0.08f, 5.4f, spin, 0f, 0f, mr, mg, mb, emissive = 1.0f, alpha = 0.50f)
        drawBoxTransformed(tx, 0.10f, tz, 12.2f * (0.85f + 0.15f * pulse), 0.05f, 12.2f * (0.85f + 0.15f * pulse), -spin * 0.35f, 0f, 0f, mr, mg, mb, emissive = 0.85f, alpha = 0.18f)

        // Floating crisp V-arrow GPS directional chevron above bus (matches pickup/dropoff phase color)
        val dirToTarget = VecMath.headingFromDelta(tx - sim.busX, tz - sim.busZ)
        val arrowY = 5.0f + sin(timeSec * 4.5f) * 0.22f
        val chevronX = sim.busX + sin(dirToTarget) * 9.0f
        val chevronZ = sim.busZ + cos(dirToTarget) * 9.0f
        val cosD = cos(dirToTarget)
        val sinD = sin(dirToTarget)
        val tipDeg = dirToTarget * VecMath.RAD_TO_DEG
        // Left & right swept arrow wings
        drawBoxTransformed(chevronX + cosD * 0.52f - sinD * 0.45f, arrowY, chevronZ - sinD * 0.52f - cosD * 0.45f, 0.40f, 0.28f, 1.65f, tipDeg + 34f, 0f, 0f, mr, mg, mb, emissive = 1.0f, alpha = 0.92f)
        drawBoxTransformed(chevronX - cosD * 0.52f - sinD * 0.45f, arrowY, chevronZ + sinD * 0.52f - cosD * 0.45f, 0.40f, 0.28f, 1.65f, tipDeg - 34f, 0f, 0f, mr, mg, mb, emissive = 1.0f, alpha = 0.92f)
    }

    private fun drawBusModel(
        spec: BusSpec,
        x: Float,
        z: Float,
        headingRad: Float,
        primaryHex: String,
        accentHex: String,
        lightsOn: Boolean,
        braking: Boolean,
        leftBlink: Boolean,
        rightBlink: Boolean,
        doorAnim: Float,
        wheelSpin: Float,
        steerVisual: Float,
        pitchDeg: Float,
        rollDeg: Float
    ) {
        val yDeg = headingRad * VecMath.RAD_TO_DEG
        val len = spec.length
        val wid = spec.width
        val hgt = spec.height
        val cosH = cos(headingRad)
        val sinH = sin(headingRad)

        // Dual-layer grounded bus contact shadow (soft wide ambient + tight chassis core)
        drawShadowBlob(x, z, wid * 1.66f, len * 1.24f, yDeg, alpha = 0.42f, yOffset = 0.048f)
        drawShadowBlob(x, z, wid * 1.26f, len * 1.06f, yDeg, alpha = 0.80f, yOffset = 0.052f)

        val glbBus = if (garagePreviewMode) ensureGarageBusModel(spec.id) else ensureActiveBusModel(spec.id)
        if (glbBus != null) {
            val isDefaultColor = primaryHex.equals(spec.defaultPrimaryColor, ignoreCase = true)
            val tintRgb = if (isDefaultColor) null else VecMath.hexToRgb(primaryHex)
            val spinDeg = wheelSpin * VecMath.RAD_TO_DEG
            val steerLeftDeg = if (!garagePreviewMode) sim.steerAngleLeftDeg else -steerVisual * 26f
            val steerRightDeg = if (!garagePreviewMode) sim.steerAngleRightDeg else -steerVisual * 26f
            val wheelSteerAnim = steerVisual * 115f
            val isDark = sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f
            val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else 0.15f
            val inCockpitView = !garagePreviewMode && sim.playerMode == PlayerMode.DRIVING && (sim.cameraMode == CameraMode.COCKPIT || sim.cameraMode == CameraMode.PASSENGER || sim.inBusAisle)
            val isGtBus = spec.id == "urbano_gt42" || spec.bodyStyle == "CHICKEN"

            // Real 2nd-order spring-damper air-suspension body heave (grounded wheels stay planted!)
            val suspHeaveY = if (!garagePreviewMode) sim.suspHeaveY else 0f

            if (inCockpitView) {
                GLES20.glUniform1f(worldShader.uWetness, 0f)
            }
            glbBus.draw(
                shader = worldShader,
                worldX = x,
                worldY = 0.02f + suspHeaveY,
                worldZ = z,
                rotYDeg = yDeg,
                scale = 1.0f,
                vpMatrix = vpMatrix,
                scratchModel = modelMatrix,
                scratchMvp = mvpMatrix,
                nightFactor = nightFactor,
                pitchDeg = pitchDeg,
                rollDeg = rollDeg,
                lightsOn = lightsOn,
                braking = braking,
                blinkActive = leftBlink || rightBlink,
                liveryTint = tintRgb,
                hideNodeName = if (inCockpitView) "Steering_Wheel" else null,
                glassAlphaOverride = if (inCockpitView) 0.06f else null,
                interiorLightBoost = when {
                    inCockpitView && isDark -> 0.17f
                    inCockpitView -> 0.13f
                    isGtBus && isDark -> 0.14f
                    isGtBus -> 0.09f
                    isDark -> 0.10f
                    else -> 0f
                },
                interiorRedOverride = isGtBus && com.example.data.model.findGtLivery(sim.settings.gtLiveryId).usesRealAssets,
                wheelWorldYOffsetProvider = if (!garagePreviewMode) {
                    { nodeName ->
                        when (nodeName) {
                            "Wheel_Front_L" -> sim.wheelJounceFrontL
                            "Wheel_Front_R" -> sim.wheelJounceFrontR
                            "Wheel_Rear_L", "Wheel_Drive_L", "Wheel_Tag_L" -> sim.wheelJounceRearL
                            "Wheel_Rear_R", "Wheel_Drive_R", "Wheel_Tag_R" -> sim.wheelJounceRearR
                            else -> 0f
                        }
                    }
                } else null
            ) { nodeName, outM ->
                when (nodeName) {
                    "Wheel_Front_L" -> {
                        Matrix.rotateM(outM, 0, steerLeftDeg, 0f, 1f, 0f)
                        Matrix.rotateM(outM, 0, spinDeg, 1f, 0f, 0f)
                    }
                    "Wheel_Front_R" -> {
                        Matrix.rotateM(outM, 0, steerRightDeg, 0f, 1f, 0f)
                        Matrix.rotateM(outM, 0, -spinDeg, 1f, 0f, 0f)
                    }
                    "Wheel_Rear_L", "Wheel_Drive_L", "Wheel_Tag_L" -> {
                        Matrix.rotateM(outM, 0, spinDeg, 1f, 0f, 0f)
                    }
                    "Wheel_Rear_R", "Wheel_Drive_R", "Wheel_Tag_R" -> {
                        Matrix.rotateM(outM, 0, -spinDeg, 1f, 0f, 0f)
                    }
                    "Steering_Wheel" -> Matrix.rotateM(outM, 0, wheelSteerAnim, 0f, 0f, 1f)
                    "Door_1a", "Door_2a", "Door_3a", "Door_a" -> {
                        if (doorAnim > 0.01f) {
                            Matrix.translateM(outM, 0, -doorAnim * 0.22f, 0f, doorAnim * 0.56f)
                        }
                    }
                    "Door_1b", "Door_2b", "Door_3b", "Door_b" -> {
                        if (doorAnim > 0.01f) {
                            Matrix.translateM(outM, 0, -doorAnim * 0.22f, 0f, -doorAnim * 0.56f)
                        }
                    }
                    "Door", "Door_1" -> {
                        if (doorAnim > 0.01f) {
                            Matrix.translateM(outM, 0, -doorAnim * 0.30f, 0f, doorAnim * 0.65f)
                        }
                    }
                    "Sliding_Door" -> {
                        if (doorAnim > 0.01f) {
                            Matrix.translateM(outM, 0, -doorAnim * 0.14f, 0f, -doorAnim * 0.92f)
                        }
                    }
                    "Stop_Arm" -> {
                        if (doorAnim > 0.01f) {
                            Matrix.rotateM(outM, 0, doorAnim * 88f, 0f, 1f, 0f)
                        }
                    }
                    "Crossing_Arm" -> {
                        if (doorAnim > 0.01f) {
                            Matrix.rotateM(outM, 0, -doorAnim * 72f, 0f, 1f, 0f)
                        }
                    }
                }
            }

            if (inCockpitView) {
                GLES20.glUniform1f(worldShader.uWetness, currentWorldWetness)
            }

            // Realistic forward volumetric headlight beams, LED brake bounce & rain tire spray behind player bus
            if (!garagePreviewMode) {
                val lowVisBus = isDark || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM || sim.weather == WeatherType.FOG
                if (lightsOn && lowVisBus) {
                    val fDist = len * 0.5f + 7.2f
                    val hSpread = wid * 0.34f
                    val beamAlpha = if (isDark) 0.22f else 0.11f
                    drawBoxTransformed(x + sinH * fDist + cosH * hSpread, 0.10f, z + cosH * fDist - sinH * hSpread, wid * 0.56f, 0.03f, 14.4f, yDeg, 0f, 0f, 1.0f, 0.95f, 0.78f, emissive = 0.94f, alpha = beamAlpha)
                    drawBoxTransformed(x + sinH * fDist - cosH * hSpread, 0.10f, z + cosH * fDist + sinH * hSpread, wid * 0.56f, 0.03f, 14.4f, yDeg, 0f, 0f, 1.0f, 0.95f, 0.78f, emissive = 0.94f, alpha = beamAlpha)
                    // Soft wide near-bumper pool bridging both beams onto wet asphalt
                    val nearDist = len * 0.5f + 2.4f
                    drawBoxTransformed(x + sinH * nearDist, 0.095f, z + cosH * nearDist, wid * 1.45f, 0.025f, 4.8f, yDeg, 0f, 0f, 1.0f, 0.92f, 0.74f, emissive = 0.88f, alpha = beamAlpha * 0.65f)
                }
                if (braking || (lightsOn && lowVisBus)) {
                    val tDist = len * 0.5f + 1.5f
                    drawBoxTransformed(x - sinH * tDist, 0.095f, z - cosH * tDist, wid * 1.32f, 0.03f, if (braking) 3.8f else 2.2f, yDeg, 0f, 0f, 1.0f, 0.10f, 0.08f, emissive = 0.98f, alpha = if (braking) 0.42f else 0.16f)
                }
                // Tire spray mist behind rear axle when moving in rain or storm
                val isWetRoad = sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM
                val speedMag = kotlin.math.abs(sim.speedMs)
                if (isWetRoad && speedMag > 3.5f) {
                    val sprayAmt = ((speedMag - 3.5f) / 14f).coerceIn(0.18f, 1.0f)
                    val rearZ = len * 0.42f + 1.1f
                    val puff = (frameTimeSec * 4.2f) % 1.0f
                    val wOff = wid * 0.42f
                    for (side in listOf(-1f, 1f)) {
                        val sx = x - sinH * (rearZ + puff * 2.2f) + cosH * wOff * side
                        val sz = z - cosH * (rearZ + puff * 2.2f) - sinH * wOff * side
                        drawBoxTransformed(sx, 0.42f + puff * 0.55f, sz, 0.65f + puff * 0.95f, 0.55f + puff * 0.65f, 1.25f + puff * 1.4f, yDeg, 0f, 0f, 0.78f, 0.84f, 0.90f, emissive = 0.12f, alpha = (1f - puff) * 0.24f * sprayAmt)
                    }
                }
            }

            // Render animated 3D Cummins ISB 6.7 / DT466 inline-6 diesel engine bay when hood is open (tucked cleanly clear of Raymundo decals!)
            if (!garagePreviewMode && sim.hoodOpenAnim > 0.04f) {
                val hoodZ = len * 0.35f
                val ex = x + sinH * hoodZ
                val ez = z + cosH * hoodZ
                val lidTilt = sim.hoodOpenAnim * 48f
                val liftY = 1.88f + sim.hoodOpenAnim * 0.44f
                drawDieselEngineBay(
                    wx = ex, wy = 1.06f, wz = ez,
                    rotYDeg = yDeg,
                    scale = 0.84f,
                    fanAngleDeg = sim.engineFanPhase * VecMath.RAD_TO_DEG,
                    boost = sim.turboBoostBar,
                    isCatYellow = spec.id != "urbano_gt42" && spec.bodyStyle != "CHICKEN" && spec.id.hashCode() % 2 == 0,
                    withHoodLid = true,
                    hoodLidY = liftY,
                    hoodLidPitchDeg = -lidTilt
                )
            }

            // Render seated driver + smooth rounded passengers INSIDE the bus cabin!
            if (!garagePreviewMode) {
                drawSeatedBusPassengers(spec, x, z, headingRad, pitchDeg, rollDeg)
            }

            // Render plush GT salon trim (pleated velvet curtains, típico frieze, glowing dome lamps)
            // + unified ultra-detailed 3D coach seating, overhead racks, stanchions, grab straps & driver seat on ALL buses!
            if (isGtBus) {
                drawGtSalonTrim(
                    spec = spec,
                    x = x, z = z,
                    yDeg = yDeg,
                    pitchDeg = pitchDeg,
                    rollDeg = rollDeg,
                    isDark = isDark,
                    lightsBright = lightsOn || isDark,
                    inCockpitView = inCockpitView
                )
            }
            if (!garagePreviewMode || inCockpitView) {
                drawUniversalBusSalon(
                    spec = spec,
                    x = x, z = z,
                    yDeg = yDeg,
                    pitchDeg = pitchDeg,
                    rollDeg = rollDeg,
                    isDark = isDark,
                    lightsBright = lightsOn || isDark,
                    inCockpitView = inCockpitView,
                    isGtBus = isGtBus
                )
            }

            // Realistic exterior lighting & FX layered cleanly onto imported GLB buses
            fun glbLocalGlow(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, emissive: Float, alpha: Float) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, 0f, z)
                Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
                Matrix.translateM(modelMatrix, 0, lx, ly, lz)
                Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
                GLES20.glUniform1f(worldShader.uAlpha, alpha)
                GLES20.glUniform1f(worldShader.uUseTex, 0f)
                GLES20.glUniform1f(worldShader.uEmissive, emissive)
                unitBoxMesh.draw(worldShader)
            }

            // Dual headlight lens glow + dual asphalt light cones at night
            if (lightsOn) {
                glbLocalGlow(-wid * 0.36f, 0.78f, len * 0.495f, 0.34f, 0.20f, 0.14f, 1.0f, 0.96f, 0.80f, 1.0f, 0.88f)
                glbLocalGlow(wid * 0.36f, 0.78f, len * 0.495f, 0.34f, 0.20f, 0.14f, 1.0f, 0.96f, 0.80f, 1.0f, 0.88f)
                // Amber roof clearance markers
                glbLocalGlow(-wid * 0.40f, hgt - 0.10f, len * 0.45f, 0.16f, 0.10f, 0.10f, 1.0f, 0.65f, 0.10f, 1.0f, 0.95f)
                glbLocalGlow(wid * 0.40f, hgt - 0.10f, len * 0.45f, 0.16f, 0.10f, 0.10f, 1.0f, 0.65f, 0.10f, 1.0f, 0.95f)
                glbLocalGlow(0f, hgt - 0.10f, len * 0.46f, 0.46f, 0.10f, 0.10f, 1.0f, 0.68f, 0.12f, 0.95f, 0.90f)
                if (!garagePreviewMode) {
                    // Dual near + far ground-projected light cones
                    glbLocalGlow(-wid * 0.36f, 0.14f, len * 0.5f + 5.5f, 1.9f, 0.04f, 11f, 1.0f, 0.95f, 0.76f, 0.95f, 0.19f)
                    glbLocalGlow(wid * 0.36f, 0.14f, len * 0.5f + 5.5f, 1.9f, 0.04f, 11f, 1.0f, 0.95f, 0.76f, 0.95f, 0.19f)
                    glbLocalGlow(0f, 0.12f, len * 0.5f + 13.5f, 4.4f, 0.03f, 10f, 1.0f, 0.94f, 0.74f, 0.85f, 0.10f)
                }
                // Warm amber lower fog lamps active during fog, rain, or storm
                if (sim.weather == WeatherType.FOG || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM) {
                    glbLocalGlow(-wid * 0.34f, 0.42f, len * 0.498f, 0.24f, 0.12f, 0.10f, 1.0f, 0.78f, 0.22f, 1.0f, 0.94f)
                    glbLocalGlow(wid * 0.34f, 0.42f, len * 0.498f, 0.24f, 0.12f, 0.10f, 1.0f, 0.78f, 0.22f, 1.0f, 0.94f)
                    if (!garagePreviewMode) {
                        glbLocalGlow(0f, 0.13f, len * 0.5f + 3.2f, wid * 1.65f, 0.03f, 5.2f, 1.0f, 0.80f, 0.30f, 0.90f, 0.14f)
                    }
                }
                // Warm amber highway side-marker running lights along both lower flanks
                val markerZs = floatArrayOf(-len * 0.34f, 0f, len * 0.34f)
                for (mz in markerZs) {
                    glbLocalGlow(-wid * 0.502f, 0.62f, mz, 0.06f, 0.09f, 0.20f, 1.0f, 0.68f, 0.10f, 1.0f, 0.92f)
                    glbLocalGlow(wid * 0.502f, 0.62f, mz, 0.06f, 0.09f, 0.20f, 1.0f, 0.68f, 0.10f, 1.0f, 0.92f)
                }
            }

            // Soft warm passenger cabin interior glow visible through side windows at night or with lights on
            if (!garagePreviewMode && !inCockpitView && (lightsOn || isDark)) {
                val cabinGlowAlpha = if (isDark) 0.20f else 0.11f
                glbLocalGlow(-wid * 0.485f, 2.18f, -len * 0.02f, 0.06f, 0.62f, len * 0.72f, 1.0f, 0.88f, 0.64f, 0.92f, cabinGlowAlpha)
                glbLocalGlow(wid * 0.485f, 2.18f, -len * 0.02f, 0.06f, 0.62f, len * 0.72f, 1.0f, 0.88f, 0.64f, 0.92f, cabinGlowAlpha)
            }

            // Rear red brake flares (intense when braking, dim running tailglow at night)
            if (!garagePreviewMode && (braking || lightsOn)) {
                val bAlpha = if (braking) 0.92f else 0.48f
                val bSize = if (braking) 0.46f else 0.30f
                glbLocalGlow(-wid * 0.37f, 0.86f, -len * 0.502f, bSize, 0.24f, 0.12f, 1.0f, 0.10f, 0.08f, 1.0f, bAlpha)
                glbLocalGlow(wid * 0.37f, 0.86f, -len * 0.502f, bSize, 0.24f, 0.12f, 1.0f, 0.10f, 0.08f, 1.0f, bAlpha)
                if (braking) {
                    // Subtle red asphalt brake reflection behind bus
                    glbLocalGlow(0f, 0.14f, -len * 0.5f - 1.6f, wid * 0.95f, 0.04f, 2.8f, 1.0f, 0.10f, 0.08f, 0.95f, 0.18f)
                }
            }

            // Render custom Guatemalan "Transportes Raymundo" mod decals & 3D chrome parts!
            val isRaymundoMod = spec.id == "urbano_gt42" || spec.bodyStyle == "CHICKEN"
            if (isRaymundoMod) {
                guatemalanBusMod.draw(
                    shader = worldShader,
                    unitBoxMesh = unitBoxMesh,
                    vpMatrix = vpMatrix,
                    scratchModel = modelMatrix,
                    scratchMvp = mvpMatrix,
                    x = x,
                    z = z,
                    yDeg = yDeg,
                    pitchDeg = pitchDeg,
                    rollDeg = rollDeg,
                    lightsOn = lightsOn,
                    isDark = isDark,
                    timeSec = frameTimeSec,
                    presetId = sim.settings.gtLiveryId,
                    rackEnabled = sim.settings.gtRackEnabled,
                    exhaustEnabled = sim.settings.gtExhaustEnabled,
                    bullbarEnabled = sim.settings.gtBullbarEnabled,
                    neonEnabled = sim.settings.gtNeonEnabled,
                    inCockpit = inCockpitView,
                    yOffset = suspHeaveY
                )
            }

            // Crisp illuminated front route destination LED matrix strip (skipped on Raymundo mod which has real GUATE LED)
            if (!garagePreviewMode && !isRaymundoMod) {
                glbLocalGlow(0f, hgt - 0.36f, len * 0.468f, wid * 0.56f, 0.20f, 0.08f, 1.0f, 0.72f, 0.14f, 0.92f, 0.88f)
            }

            // Warm courtesy boarding step light & pavement welcome pool when door is open!
            if (!garagePreviewMode && doorAnim > 0.12f) {
                val doorGlow = doorAnim.coerceIn(0f, 1f)
                glbLocalGlow(-wid * 0.50f, 1.15f, len * 0.30f, 0.16f, 0.38f, 0.95f, 1.0f, 0.90f, 0.62f, 1.0f, 0.65f * doorGlow)
                glbLocalGlow(-wid * 0.5f - 1.15f, 0.11f, len * 0.30f, 2.4f, 0.04f, 2.6f, 1.0f, 0.88f, 0.56f, 0.92f, 0.28f * doorGlow)
            }

            // Crisp white reverse lights + soft backing asphalt illumination when in reverse gear
            if (!garagePreviewMode && sim.gear == com.example.data.model.Gear.R) {
                glbLocalGlow(-wid * 0.24f, 0.68f, -len * 0.505f, 0.28f, 0.16f, 0.10f, 0.96f, 0.98f, 1.0f, 1.0f, 0.95f)
                glbLocalGlow(wid * 0.24f, 0.68f, -len * 0.505f, 0.28f, 0.16f, 0.10f, 0.96f, 0.98f, 1.0f, 1.0f, 0.95f)
                glbLocalGlow(0f, 0.12f, -len * 0.5f - 2.6f, wid * 0.95f, 0.03f, 4.4f, 0.95f, 0.98f, 1.0f, 0.88f, 0.18f)
            }

            // Blinking amber turn signals / hazard flashers + curb ground reflection pools
            if (!garagePreviewMode && leftBlink) {
                glbLocalGlow(-wid * 0.45f, 1.02f, len * 0.495f, 0.24f, 0.18f, 0.14f, 1.0f, 0.66f, 0.06f, 1.0f, 0.95f)
                glbLocalGlow(-wid * 0.45f, 1.02f, -len * 0.502f, 0.24f, 0.18f, 0.14f, 1.0f, 0.66f, 0.06f, 1.0f, 0.95f)
                glbLocalGlow(-wid * 0.68f, 0.11f, len * 0.42f, 1.6f, 0.03f, 2.2f, 1.0f, 0.66f, 0.06f, 0.90f, 0.18f)
                glbLocalGlow(-wid * 0.68f, 0.11f, -len * 0.42f, 1.6f, 0.03f, 2.2f, 1.0f, 0.66f, 0.06f, 0.90f, 0.18f)
            }
            if (!garagePreviewMode && rightBlink) {
                glbLocalGlow(wid * 0.45f, 1.02f, len * 0.495f, 0.24f, 0.18f, 0.14f, 1.0f, 0.66f, 0.06f, 1.0f, 0.95f)
                glbLocalGlow(wid * 0.45f, 1.02f, -len * 0.502f, 0.24f, 0.18f, 0.14f, 1.0f, 0.66f, 0.06f, 1.0f, 0.95f)
                glbLocalGlow(wid * 0.68f, 0.11f, len * 0.42f, 1.6f, 0.03f, 2.2f, 1.0f, 0.66f, 0.06f, 0.90f, 0.18f)
                glbLocalGlow(wid * 0.68f, 0.11f, -len * 0.42f, 1.6f, 0.03f, 2.2f, 1.0f, 0.66f, 0.06f, 0.90f, 0.18f)
            }
            // Overhead roof warning strobe flashers when hazards are on or school/coach bus door is open
            if (!garagePreviewMode && sim.signalBlinkOn && (sim.hazardsOn || (doorAnim > 0.15f && spec.bodyStyle == "SCHOOL"))) {
                val isRedSchool = spec.bodyStyle == "SCHOOL" && doorAnim > 0.15f
                val sr = 1.0f
                val sg = if (isRedSchool) 0.18f else 0.72f
                val sb = if (isRedSchool) 0.12f else 0.08f
                glbLocalGlow(-wid * 0.34f, hgt + 0.06f, -len * 0.38f, 0.30f, 0.14f, 0.20f, sr, sg, sb, 1.0f, 0.95f)
                glbLocalGlow(wid * 0.34f, hgt + 0.06f, -len * 0.38f, 0.30f, 0.14f, 0.20f, sr, sg, sb, 1.0f, 0.95f)
            }

            // Realistic 3D exterior bus details (plates, dual-convex mirrors, animated wipers, luggage bays, mudflaps, exhaust, tire shadows)
            if (!inCockpitView) {
                drawBusExteriorDetails(
                    spec = spec,
                    x = x, z = z,
                    yDeg = yDeg,
                    pitchDeg = pitchDeg,
                    rollDeg = rollDeg,
                    suspHeaveY = suspHeaveY,
                    doorAnim = doorAnim,
                    isRaymundoMod = isRaymundoMod,
                    garagePreviewMode = garagePreviewMode,
                    lightsOn = lightsOn
                )
            }

            // Dynamic diesel soot exhaust puffs (Cummins/DT466 roll-coal under heavy throttle) + Jake Brake tip puff
            val jakeActive = !garagePreviewMode && sim.playerMode == PlayerMode.DRIVING && sim.jakeBrakeOn && sim.controls.throttle < 0.08f && kotlin.math.abs(sim.speedMs) > 4f
            if (!garagePreviewMode && sim.playerMode == PlayerMode.DRIVING && sim.fuelRatio > 0.005f && (sim.controls.throttle > 0.20f || jakeActive)) {
                val load = if (jakeActive) 0.52f else sim.controls.throttle
                val puffIntensity = (load * 0.44f).coerceIn(0.14f, 0.44f)
                val puffCount = if (load > 0.65f) 4 else 2
                for (p in 0 until puffCount) {
                    val ph = ((frameTimeSec * (if (jakeActive) 4.2f else 2.7f) + p * (1f / puffCount)) % 1.0f)
                    val ex = x - sinH * (len * 0.52f + ph * 3.1f) - cosH * (wid * 0.32f)
                    val ez = z - cosH * (len * 0.52f + ph * 3.1f) + sinH * (wid * 0.32f)
                    val sz = 0.28f + ph * (0.78f + load * 0.34f)
                    // Heavy throttle produces deeper diesel charcoal soot!
                    val tint = (0.48f - load * 0.30f).coerceAtLeast(0.14f)
                    drawBoxTransformed(ex, 0.42f + ph * 0.82f, ez, sz, sz * 0.72f, sz, frameTimeSec * 32f, 0f, 0f, tint, tint + 0.01f, tint + 0.03f, emissive = 0.03f, alpha = (1f - ph) * puffIntensity)
                }
            }
            return
        }

        val pri = VecMath.hexToRgb(primaryHex)
        val acc = VecMath.hexToRgb(accentHex)

        fun localBox(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, emissive: Float = 0f, alpha: Float = 1f) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, 0f, z)
            Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, alpha)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, emissive)
            unitBoxMesh.draw(worldShader)
        }

        // Main chassis lower body
        localBox(0f, 1.12f, 0f, wid, 1.25f, len, pri[0], pri[1], pri[2])
        // Accent horizontal livery stripe
        localBox(0f, 1.28f, 0f, wid + 0.04f, 0.34f, len + 0.02f, acc[0], acc[1], acc[2])
        // Upper cabin glass ring
        localBox(0f, 2.28f, 0f, wid - 0.06f, 1.05f, len - 0.12f, 0.10f, 0.18f, 0.26f)
        // Roof panel
        localBox(0f, hgt - 0.22f, 0f, wid - 0.04f, 0.38f, len - 0.18f, pri[0] * 0.92f + 0.08f, pri[1] * 0.92f + 0.08f, pri[2] * 0.92f + 0.08f)
        // Roof AC unit
        localBox(0f, hgt + 0.12f, -0.8f, wid * 0.62f, 0.32f, 2.6f, 0.88f, 0.90f, 0.93f)

        // Category-specific iconic 3D details!
        when (spec.bodyStyle) {
            "CHICKEN" -> {
                // Iconic Guatemalan chrome roof rack + bright decorative crown
                localBox(0f, hgt + 0.28f, -0.5f, wid * 0.88f, 0.28f, len * 0.68f, 0.78f, 0.82f, 0.86f)
                localBox(0f, 1.72f, 0f, wid + 0.06f, 0.18f, len + 0.04f, 0.16f, 0.78f, 0.42f)
                localBox(0f, 0.68f, len * 0.51f, wid * 0.96f, 0.36f, 0.26f, 0.85f, 0.88f, 0.92f) // Chrome bumper
            }
            "DOUBLE_DECK" -> {
                // Second passenger deck!
                localBox(0f, hgt - 0.78f, -0.2f, wid - 0.08f, 0.92f, len - 0.28f, 0.10f, 0.20f, 0.28f)
                localBox(0f, hgt + 0.02f, -0.2f, wid - 0.06f, 0.25f, len - 0.28f, acc[0], acc[1], acc[2])
            }
            "SCHOOL" -> {
                localBox(0f, 0.92f, len * 0.50f, wid * 0.88f, 0.56f, 0.35f, 0.12f, 0.14f, 0.16f)
            }
        }

        // Front windshield & side mirrors
        localBox(0f, 2.25f, len * 0.495f, wid * 0.90f, 1.0f, 0.08f, 0.16f, 0.28f, 0.38f, alpha = 0.88f)
        localBox(wid * 0.58f, 2.15f, len * 0.42f, 0.20f, 0.55f, 0.28f, 0.14f, 0.16f, 0.18f)
        localBox(-wid * 0.58f, 2.15f, len * 0.42f, 0.20f, 0.55f, 0.28f, 0.14f, 0.16f, 0.18f)

        // Glowing route destination LED sign
        localBox(0f, hgt - 0.42f, len * 0.498f, wid * 0.62f, 0.22f, 0.09f, 1.0f, 0.68f, 0.12f, emissive = 0.95f)

        // Front bumper & grille
        localBox(0f, 0.55f, len * 0.49f, wid * 0.96f, 0.34f, 0.18f, 0.16f, 0.18f, 0.20f)

        // Animated passenger door (slides outward and backward along +X side)
        val doorOffX = doorAnim * 0.45f
        val doorOffZ = -doorAnim * 1.1f
        localBox(wid * 0.51f + doorOffX, 1.50f, len * 0.28f + doorOffZ, 0.12f, 2.0f, 1.25f, 0.84f, 0.88f, 0.92f)

        // Headlights & night beams
        val hlEmissive = if (lightsOn) 1.0f else 0.15f
        localBox(-wid * 0.36f, 0.84f, len * 0.505f, 0.42f, 0.24f, 0.10f, 1.0f, 0.96f, 0.82f, emissive = hlEmissive)
        localBox(wid * 0.36f, 0.84f, len * 0.505f, 0.42f, 0.24f, 0.10f, 1.0f, 0.96f, 0.82f, emissive = hlEmissive)
        if (lightsOn) {
            // Volumetric light cone glow on road
            localBox(-wid * 0.34f, 0.18f, len * 0.5f + 7.5f, 2.2f, 0.06f, 14f, 1.0f, 0.94f, 0.72f, emissive = 0.95f, alpha = 0.18f)
            localBox(wid * 0.34f, 0.18f, len * 0.5f + 7.5f, 2.2f, 0.06f, 14f, 1.0f, 0.94f, 0.72f, emissive = 0.95f, alpha = 0.18f)
        }

        // Brake / taillights
        val brakeGlow = if (braking) 1.0f else 0.35f
        localBox(-wid * 0.36f, 0.88f, -len * 0.505f, 0.48f, 0.28f, 0.10f, 1.0f, 0.12f, 0.10f, emissive = brakeGlow)
        localBox(wid * 0.36f, 0.88f, -len * 0.505f, 0.48f, 0.28f, 0.10f, 1.0f, 0.12f, 0.10f, emissive = brakeGlow)

        // Blinking amber turn signals
        if (leftBlink) {
            localBox(-wid * 0.44f, 1.15f, len * 0.505f, 0.26f, 0.22f, 0.12f, 1.0f, 0.68f, 0.06f, emissive = 1.0f)
            localBox(-wid * 0.44f, 1.15f, -len * 0.505f, 0.26f, 0.22f, 0.12f, 1.0f, 0.68f, 0.06f, emissive = 1.0f)
        }
        if (rightBlink) {
            localBox(wid * 0.44f, 1.15f, len * 0.505f, 0.26f, 0.22f, 0.12f, 1.0f, 0.68f, 0.06f, emissive = 1.0f)
            localBox(wid * 0.44f, 1.15f, -len * 0.505f, 0.26f, 0.22f, 0.12f, 1.0f, 0.68f, 0.06f, emissive = 1.0f)
        }

        // Wheels (front pair steers + spins!)
        val wheelZFront = len * 0.31f
        val wheelZRear = -len * 0.29f
        val wheelOffsets = listOf(
            Triple(-wid * 0.48f, wheelZFront, true),
            Triple(wid * 0.48f, wheelZFront, true),
            Triple(-wid * 0.48f, wheelZRear, false),
            Triple(wid * 0.48f, wheelZRear, false)
        )
        val spinDeg = wheelSpin * VecMath.RAD_TO_DEG
        val steerDeg = -steerVisual * 26f
        for ((wx, wz, isFront) in wheelOffsets) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, 0f, z)
            Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, wx, 0.52f, wz)
            if (isFront) Matrix.rotateM(modelMatrix, 0, steerDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, spinDeg, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, 1f, 1f, 1f)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, 0f)
            wheelMesh.draw(worldShader)
        }
        // Keep compiler happy if unused locals
        @Suppress("UNUSED_VARIABLE") val unused = cosH + sinH
    }

    /**
     * Photorealistic 3D exterior bus trim & mechanical details for ALL vehicles (GT, Coach, City, Micro, Double-Deck, School):
     * embossed metallic license plates, animated exterior wipers, dual-convex coach side mirrors,
     * underbody luggage compartment seams & chrome T-latches, stainless rub-rails, rear rubber mudflaps,
     * twin-wall chrome exhaust tailpipe, chrome nose emblem bar, illuminated entry step treads & wheel contact shadows.
     */
    private fun drawBusExteriorDetails(
        spec: BusSpec,
        x: Float, z: Float,
        yDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        suspHeaveY: Float,
        doorAnim: Float,
        isRaymundoMod: Boolean,
        garagePreviewMode: Boolean,
        lightsOn: Boolean
    ) {
        val len = spec.length
        val wid = spec.width
        val halfW = wid * 0.5f
        val halfL = len * 0.5f
        val hgt = spec.height
        val chrR = 0.86f; val chrG = 0.89f; val chrB = 0.94f

        gtCabinMesh.ensureBuilt()
        val bodyMat = FloatArray(16)
        Matrix.setIdentityM(bodyMat, 0)
        Matrix.translateM(bodyMat, 0, x, suspHeaveY, z)
        Matrix.rotateM(bodyMat, 0, yDeg, 0f, 1f, 0f)
        Matrix.rotateM(bodyMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(bodyMat, 0, rollDeg, 0f, 0f, 1f)

        fun extPart(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            rough: Float = 0.45f,
            metal: Float = 0.0f,
            em: Float = 0.04f,
            rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f
        ) {
            if (mesh == null) return
            System.arraycopy(bodyMat, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            GLES20.glUniform1f(worldShader.uMatRoughness, rough)
            GLES20.glUniform1f(worldShader.uMatMetallic, metal)
            mesh.draw(worldShader)
        }

        // 1. Tight grounded contact shadows directly beneath each wheel axle footprint (independent of body heave)
        val frontAxleZ = len * 0.30f
        val rearAxleZ = -len * 0.28f
        val trackX = halfW - 0.16f
        val sinH = sin(yDeg * VecMath.DEG_TO_RAD)
        val cosH = cos(yDeg * VecMath.DEG_TO_RAD)
        for (az in floatArrayOf(frontAxleZ, rearAxleZ)) {
            for (side in floatArrayOf(-1f, 1f)) {
                val wx = x + sinH * az + cosH * (side * trackX)
                val wz = z + cosH * az - sinH * (side * trackX)
                drawShadowBlob(wx, wz, 0.56f, 1.18f, yDeg, alpha = 0.72f, yOffset = 0.056f)
            }
        }

        // 2. Front & Rear Embossed Metallic License Plates ("matrículas") with recessed frame & GT blue header strip
        // (Raymundo mod buses render their own custom textured plate_gt.png decals on front/rear bumpers)
        if (!isRaymundoMod) {
            val plateLightEm = if (lightsOn) 0.38f else 0.10f
            for (pDir in floatArrayOf(1f, -1f)) {
                val pz = if (pDir > 0f) halfL + 0.025f else -(halfL + 0.025f)
                val py = if (pDir > 0f) 0.52f else 0.62f
                // Dark aluminum plate surround
                extPart(unitBoxMesh, 0f, py, pz, 0.44f, 0.22f, 0.024f, 0.10f, 0.11f, 0.13f, rough = 0.34f, metal = 0.65f)
                // White reflective embossed aluminum face
                extPart(unitBoxMesh, 0f, py, pz + pDir * 0.014f, 0.40f, 0.18f, 0.012f, 0.94f, 0.95f, 0.97f, rough = 0.26f, metal = 0.35f, em = plateLightEm)
                // Guatemala sky-blue header band + crisp dark stamped character bars
                extPart(unitBoxMesh, 0f, py + 0.062f, pz + pDir * 0.021f, 0.38f, 0.036f, 0.008f, 0.14f, 0.46f, 0.82f, rough = 0.32f, em = plateLightEm * 0.7f)
                for (ci in -3..3) {
                    if (ci == -1) continue
                    extPart(unitBoxMesh, ci * 0.044f, py - 0.018f, pz + pDir * 0.022f, 0.024f, 0.072f, 0.006f, 0.10f, 0.12f, 0.16f, rough = 0.55f)
                }
            }

            // 3. Detailed Brushed-Chrome Front Grille Crest Bar & matte rubber rear mudflaps
            extPart(unitBoxMesh, 0f, 0.86f, halfL + 0.018f, wid * 0.52f, 0.042f, 0.032f, chrR, chrG, chrB, rough = 0.12f, metal = 0.96f, em = 0.14f)
            extPart(gtCabinMesh.cylinderZMesh, 0f, 0.86f, halfL + 0.034f, 0.16f, 0.16f, 0.024f, 0.96f, 0.76f, 0.20f, rough = 0.16f, metal = 0.92f, em = 0.18f)
            for (side in floatArrayOf(-1f, 1f)) {
                extPart(unitBoxMesh, side * (halfW - 0.22f), 0.34f, rearAxleZ - 0.62f, 0.42f, 0.36f, 0.035f, 0.08f, 0.09f, 0.10f, rough = 0.92f)
                extPart(unitBoxMesh, side * (halfW - 0.22f), 0.18f, rearAxleZ - 0.638f, 0.36f, 0.024f, 0.008f, 0.95f, 0.72f, 0.12f, rough = 0.32f, em = if (lightsOn) 0.38f else 0.10f)
            }
        }
        // Twin-wall brushed stainless rear exhaust tailpipe (universal across all buses)
        extPart(gtCabinMesh.cylinderZMesh, -halfW * 0.64f, 0.38f, -halfL - 0.06f, 0.12f, 0.12f, 0.32f, 0.72f, 0.76f, 0.82f, rough = 0.18f, metal = 0.94f, em = 0.08f)
        extPart(gtCabinMesh.cylinderZMesh, -halfW * 0.64f, 0.38f, -halfL - 0.21f, 0.088f, 0.088f, 0.04f, 0.06f, 0.06f, 0.07f, rough = 0.95f)

        // 4. Exterior Animated Twin 3D Windshield Wipers (visible in Chase, Cinematic & Garage views)
        val wiperActiveNow = !garagePreviewMode && (sim.wipersOn || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM)
        val wiperDeg = if (wiperActiveNow) {
            val cycle = (frameTimeSec * 2.2f) % 2.0f
            val s = if (cycle < 1.0f) sin(cycle * 3.1415927f) else 0f
            s * 54f - 18f
        } else -18f
        val wsZ = halfL - if (isRaymundoMod) 0.34f else 0.14f
        val wsY = if (spec.bodyStyle == "MICRO") 1.24f else 1.48f
        for (px in floatArrayOf(-wid * 0.18f, wid * 0.18f)) {
            val wr = wiperDeg * VecMath.DEG_TO_RAD
            val bladeLen = (hgt * 0.22f).coerceIn(0.46f, 0.68f)
            val bx = px + sin(wr) * (bladeLen * 0.45f)
            val by = wsY + cos(wr) * (bladeLen * 0.45f)
            extPart(gtCabinMesh.cylinderZMesh, px, wsY, wsZ + 0.03f, 0.042f, 0.042f, 0.04f, 0.10f, 0.11f, 0.13f, rough = 0.72f)
            extPart(unitBoxMesh, bx, by, wsZ + 0.045f, 0.022f, bladeLen, 0.016f, 0.09f, 0.10f, 0.12f, rough = 0.80f, rxDeg = -14f, rzDeg = -wiperDeg)
        }

        // 5. Dual-Convex Sculpted Exterior Coach Side Mirrors & 6. Underbody Luggage Bay Seams/Latches
        // (Raymundo mod buses carry their own West Coast chrome mirrors, side fuel tank & battery box)
        if (!isRaymundoMod) {
            for (side in floatArrayOf(-1f, 1f)) {
                val mY = (hgt * 0.66f).coerceIn(1.75f, 2.25f)
                val mZ = halfL - 0.18f
                extPart(gtCabinMesh.cylinderYMesh, side * (halfW + 0.16f), mY + 0.16f, mZ, 0.028f, 0.36f, 0.028f, 0.12f, 0.13f, 0.16f, rough = 0.38f, metal = 0.65f, rzDeg = side * 66f)
                extPart(gtCabinMesh.cylinderYMesh, side * (halfW + 0.24f), mY, mZ, 0.024f, 0.26f, 0.024f, 0.12f, 0.13f, 0.16f, rough = 0.38f, metal = 0.65f)
                // Main mirror housing + wide-angle convex lower mirror pod
                extPart(unitBoxMesh, side * (halfW + 0.29f), mY, mZ + 0.02f, 0.10f, 0.38f, 0.16f, 0.10f, 0.12f, 0.15f, rough = 0.26f, metal = 0.45f)
                extPart(unitBoxMesh, side * (halfW + 0.29f), mY - 0.26f, mZ + 0.02f, 0.09f, 0.14f, 0.13f, 0.10f, 0.12f, 0.15f, rough = 0.26f, metal = 0.45f)
                extPart(unitBoxMesh, side * (halfW + 0.29f), mY, mZ - 0.064f, 0.082f, 0.34f, 0.010f, 0.56f, 0.72f, 0.84f, rough = 0.06f, metal = 0.94f, em = 0.14f)
            }

            // 6. Underbody Luggage Compartment Bay Seams, Chrome T-Handle Latches ("maleteros") & Stainless Rub-Rails
            val baySpan = (len * 0.34f).coerceAtLeast(2.2f)
            val bayZStart = baySpan * 0.5f - 0.3f
            val numBays = if (spec.bodyStyle == "MICRO") 2 else 3
            val bayStep = baySpan / numBays
            for (side in floatArrayOf(-1f, 1f)) {
                val sx = side * (halfW + 0.012f)
                // Lower brushed-stainless protective rub rail running between wheel arches
                extPart(unitBoxMesh, sx, 0.48f, -0.15f, 0.024f, 0.048f, baySpan + 0.4f, chrR, chrG, chrB, rough = 0.14f, metal = 0.94f, em = 0.08f)
                // Recessed compartment seam lines + chrome T-handle latches
                for (bi in 0 until numBays) {
                    val bz = bayZStart - bi * bayStep
                    extPart(unitBoxMesh, sx + side * 0.004f, 0.72f, bz + bayStep * 0.48f, 0.010f, 0.54f, 0.016f, 0.08f, 0.09f, 0.11f, rough = 0.72f)
                    extPart(unitBoxMesh, sx + side * 0.008f, 0.62f, bz, 0.018f, 0.044f, 0.096f, chrR, chrG, chrB, rough = 0.14f, metal = 0.96f, em = 0.10f)
                }
            }
        }

        // 7. Illuminated Non-Slip Entry Boarding Steps visible right inside doorway when door opens!
        if (!garagePreviewMode && doorAnim > 0.08f) {
            val stepEm = 0.48f * doorAnim.coerceIn(0f, 1f)
            val stepX = -(halfW - 0.16f)
            val stepZ = len * 0.30f
            for (st in 0..2) {
                val sy = 0.38f + st * 0.18f
                extPart(unitBoxMesh, stepX + st * 0.12f, sy, stepZ, 0.24f, 0.036f, 0.88f, 0.20f, 0.22f, 0.26f, rough = 0.82f)
                extPart(unitBoxMesh, stepX + st * 0.12f - 0.10f, sy + 0.020f, stepZ, 0.032f, 0.010f, 0.84f, 0.98f, 0.84f, 0.16f, rough = 0.38f, em = stepEm)
            }
        }

        // Restore default world PBR state cleanly
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
    }

    private fun drawSeatedBusPassengers(
        spec: BusSpec,
        x: Float, z: Float,
        headingRad: Float,
        pitchDeg: Float, rollDeg: Float
    ) {
        val yDeg = headingRad * VecMath.RAD_TO_DEG
        val len = spec.length
        val wid = spec.width
        val seatY = when {
            spec.bodyStyle == "MICRO" -> 1.12f
            spec.bodyStyle == "DOUBLE_DECK" -> 1.32f
            else -> 1.38f
        }
        val showDriver = sim.cameraMode != CameraMode.COCKPIT || sim.playerMode != PlayerMode.DRIVING
        val showPassengers = showDriver || sim.inBusAisle

        gtCabinMesh.ensureBuilt()
        val prevWet = currentWorldWetness
        GLES20.glUniform1f(worldShader.uWetness, 0f)

        fun cabinMesh(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            em: Float = 0.08f,
            rxDeg: Float = 0f
        ) {
            if (mesh == null) return
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, 0f, z)
            Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            mesh.draw(worldShader)
        }

        fun drawSeatedFigure(
            lx: Float, ly: Float, lz: Float,
            sr: Float, sg: Float, sb: Float,
            hr: Float, hg: Float, hb: Float,
            hasCap: Boolean = false,
            hairR: Float = 0.14f, hairG: Float = 0.10f, hairB: Float = 0.08f,
            figScale: Float = 1.0f
        ) {
            val s = figScale
            // Seated thighs, knees, lower legs & dark shoes resting toward cabin floor
            cabinMesh(gtCabinMesh.cylinderZMesh, lx - 0.095f * s, ly - 0.12f * s, lz + 0.16f * s, 0.135f * s, 0.135f * s, 0.36f * s, 0.13f, 0.17f, 0.25f)
            cabinMesh(gtCabinMesh.cylinderZMesh, lx + 0.095f * s, ly - 0.12f * s, lz + 0.16f * s, 0.135f * s, 0.135f * s, 0.36f * s, 0.13f, 0.17f, 0.25f)
            cabinMesh(gtCabinMesh.sphereMesh, lx - 0.095f * s, ly - 0.12f * s, lz + 0.34f * s, 0.13f * s, 0.13f * s, 0.13f * s, 0.12f, 0.15f, 0.22f)
            cabinMesh(gtCabinMesh.sphereMesh, lx + 0.095f * s, ly - 0.12f * s, lz + 0.34f * s, 0.13f * s, 0.13f * s, 0.13f * s, 0.12f, 0.15f, 0.22f)
            cabinMesh(gtCabinMesh.cylinderYMesh, lx - 0.095f * s, ly - 0.34f * s, lz + 0.34f * s, 0.115f * s, 0.36f * s, 0.115f * s, 0.11f, 0.14f, 0.22f)
            cabinMesh(gtCabinMesh.cylinderYMesh, lx + 0.095f * s, ly - 0.34f * s, lz + 0.34f * s, 0.115f * s, 0.36f * s, 0.115f * s, 0.11f, 0.14f, 0.22f)
            cabinMesh(gtCabinMesh.sphereMesh, lx - 0.095f * s, ly - 0.50f * s, lz + 0.39f * s, 0.11f * s, 0.07f * s, 0.19f * s, 0.08f, 0.07f, 0.07f)
            cabinMesh(gtCabinMesh.sphereMesh, lx + 0.095f * s, ly - 0.50f * s, lz + 0.39f * s, 0.11f * s, 0.07f * s, 0.19f * s, 0.08f, 0.07f, 0.07f)

            // Sculpted torso, shoulders & crisp shirt collar
            cabinMesh(gtCabinMesh.cylinderYMesh, lx, ly + 0.16f * s, lz - 0.02f * s, 0.34f * s, 0.44f * s, 0.22f * s, sr, sg, sb, em = 0.10f)
            cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.36f * s, lz - 0.02f * s, 0.44f * s, 0.18f * s, 0.24f * s, sr, sg, sb, em = 0.10f)
            cabinMesh(gtCabinMesh.cylinderYMesh, lx, ly + 0.405f * s, lz + 0.015f * s, 0.15f * s, 0.05f * s, 0.14f * s, sr * 0.85f + 0.15f, sg * 0.85f + 0.15f, sb * 0.85f + 0.15f, em = 0.08f)

            // Articulated upper arms, elbows, forearms & skin-toned hands
            val armReach = (if (hasCap) 0.18f else 0.06f) * s
            val armPitch = if (hasCap) -48f else -24f
            for (side in listOf(-1f, 1f)) {
                val ax = lx + side * 0.225f * s
                cabinMesh(gtCabinMesh.sphereMesh, ax, ly + 0.34f * s, lz - 0.01f * s, 0.11f * s, 0.11f * s, 0.11f * s, sr, sg, sb, em = 0.09f)
                cabinMesh(gtCabinMesh.cylinderYMesh, ax, ly + 0.20f * s, lz + 0.02f * s, 0.095f * s, 0.26f * s, 0.095f * s, sr * 0.94f, sg * 0.94f, sb * 0.94f, em = 0.09f, rxDeg = -14f)
                cabinMesh(gtCabinMesh.cylinderZMesh, ax - side * 0.02f * s, ly + 0.08f * s, lz + 0.12f * s + armReach * 0.45f, 0.082f * s, 0.082f * s, 0.25f * s + armReach * 0.45f, hr * 0.96f, hg * 0.96f, hb * 0.96f, em = 0.09f, rxDeg = armPitch * 0.22f)
                cabinMesh(gtCabinMesh.sphereMesh, ax - side * 0.03f * s, ly + 0.07f * s, lz + 0.26f * s + armReach * 0.72f, 0.075f * s, 0.065f * s, 0.09f * s, hr, hg, hb, em = 0.09f)
            }

            // Neck, ears & sculpted oval head with nose, brows, sclera+iris eyes & natural mouth contour
            cabinMesh(gtCabinMesh.cylinderYMesh, lx, ly + 0.44f * s, lz + 0.01f * s, 0.105f * s, 0.11f * s, 0.105f * s, hr * 0.90f, hg * 0.90f, hb * 0.90f)
            cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.59f * s, lz + 0.02f * s, 0.245f * s, 0.285f * s, 0.255f * s, hr, hg, hb, em = 0.10f)
            cabinMesh(gtCabinMesh.sphereMesh, lx - 0.12f * s, ly + 0.59f * s, lz + 0.01f * s, 0.045f * s, 0.07f * s, 0.055f * s, hr * 0.90f, hg * 0.90f, hb * 0.90f)
            cabinMesh(gtCabinMesh.sphereMesh, lx + 0.12f * s, ly + 0.59f * s, lz + 0.01f * s, 0.045f * s, 0.07f * s, 0.055f * s, hr * 0.90f, hg * 0.90f, hb * 0.90f)
            cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.575f * s, lz + 0.142f * s, 0.042f * s, 0.058f * s, 0.045f * s, hr * 0.95f, hg * 0.90f, hb * 0.88f)
            // Eye sclera whites + dark iris + eyebrows + subtle mouth
            cabinMesh(gtCabinMesh.sphereMesh, lx - 0.052f * s, ly + 0.61f * s, lz + 0.126f * s, 0.036f * s, 0.026f * s, 0.018f * s, 0.96f, 0.96f, 0.98f, em = 0.18f)
            cabinMesh(gtCabinMesh.sphereMesh, lx + 0.052f * s, ly + 0.61f * s, lz + 0.126f * s, 0.036f * s, 0.026f * s, 0.018f * s, 0.96f, 0.96f, 0.98f, em = 0.18f)
            cabinMesh(gtCabinMesh.sphereMesh, lx - 0.052f * s, ly + 0.61f * s, lz + 0.136f * s, 0.021f * s, 0.021f * s, 0.016f * s, 0.08f, 0.06f, 0.05f, em = 0.14f)
            cabinMesh(gtCabinMesh.sphereMesh, lx + 0.052f * s, ly + 0.61f * s, lz + 0.136f * s, 0.021f * s, 0.021f * s, 0.016f * s, 0.08f, 0.06f, 0.05f, em = 0.14f)
            cabinMesh(unitBoxMesh, lx - 0.052f * s, ly + 0.638f * s, lz + 0.134f * s, 0.048f * s, 0.011f * s, 0.018f * s, hairR, hairG, hairB)
            cabinMesh(unitBoxMesh, lx + 0.052f * s, ly + 0.638f * s, lz + 0.134f * s, 0.048f * s, 0.011f * s, 0.018f * s, hairR, hairG, hairB)
            cabinMesh(unitBoxMesh, lx, ly + 0.525f * s, lz + 0.132f * s, 0.056f * s, 0.012f * s, 0.014f * s, hr * 0.72f, hg * 0.44f, hb * 0.40f)

            // Realistic varied hair dome or authentic driver peaked cap with gold badge
            if (hasCap) {
                cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.70f * s, lz + 0.01f * s, 0.275f * s, 0.145f * s, 0.285f * s, 0.07f, 0.17f, 0.34f)
                cabinMesh(unitBoxMesh, lx, ly + 0.672f * s, lz + 0.145f * s, 0.225f * s, 0.028f * s, 0.145f * s, 0.04f, 0.09f, 0.18f, rxDeg = 9f)
                cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.708f * s, lz + 0.138f * s, 0.046f * s, 0.046f * s, 0.024f * s, 0.96f, 0.76f, 0.18f, em = 0.28f)
            } else {
                cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.688f * s, lz - 0.01f * s, 0.265f * s, 0.15f * s, 0.275f * s, hairR, hairG, hairB)
                cabinMesh(gtCabinMesh.sphereMesh, lx, ly + 0.61f * s, lz - 0.095f * s, 0.23f * s, 0.18f * s, 0.14f * s, hairR * 0.94f, hairG * 0.94f, hairB * 0.94f)
            }
        }

        // Warm interior cabin dome glow at night, rain, storm, or fog so seated passengers read clearly!
        val isDark = sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f
        val needCabinGlow = isDark || sim.weather == WeatherType.STORM || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.FOG
        if (needCabinGlow) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, 0f, z)
            Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, 0f, spec.height - 0.55f, 0f)
            Matrix.scaleM(modelMatrix, 0, wid * 0.68f, 0.14f, len * 0.72f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, 1.0f, 0.90f, 0.70f)
            GLES20.glUniform1f(worldShader.uAlpha, if (isDark) 0.26f else 0.16f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, 0.92f)
            unitBoxMesh.draw(worldShader)
        }

        // Parent bus cabin matrix so all rigged GLB humans lock smoothly to bus heading, pitch & roll
        val busParentMat = FloatArray(16)
        Matrix.setIdentityM(busParentMat, 0)
        Matrix.translateM(busParentMat, 0, x, 0f, z)
        Matrix.rotateM(busParentMat, 0, yDeg, 0f, 1f, 0f)
        Matrix.rotateM(busParentMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(busParentMat, 0, rollDeg, 0f, 0f, 1f)

        // Subtle warm cabin fill light for skinned interior characters so faces read sharply inside glass!
        val cabinAmb = floatArrayOf(
            (ambientColor[0] + if (isDark) 0.36f else 0.22f).coerceAtMost(1.0f),
            (ambientColor[1] + if (isDark) 0.32f else 0.21f).coerceAtMost(1.0f),
            (ambientColor[2] + if (isDark) 0.24f else 0.19f).coerceAtMost(1.0f)
        )

        val busCamDist = VecMath.dist2D(camPos[0], camPos[2], x, z)
        val cabinLod = if (busCamDist < 24f) 0 else if (busCamDist < 54f) 1 else 2

        // Seated REAL 17-joint rigged GLB Driver behind steering wheel!
        if (showDriver) {
            val sw = activeBusModel?.steeringWheelPos
            val dx = sw?.get(0) ?: 0.62f
            val dz = if (sw != null) sw[2] - 0.56f else len * 0.38f
            val dy = if (sw != null) sw[1] - 0.18f else seatY
            val drv = driverModel
            if (drv != null) {
                val headTurn = (-sim.steerVisual * 20f).coerceIn(-24f, 24f)
                drv.drawInParentTransform(
                    shader = skinnedShader,
                    parentMat = busParentMat,
                    localX = dx,
                    localY = dy - 0.54f,
                    localZ = dz + 0.04f,
                    localRotYDeg = 0f,
                    scale = 1.0f,
                    clipName = "Idle",
                    timeSec = frameTimeSec,
                    vpMatrix = vpMatrix,
                    lightDir = lightDir,
                    lightColor = sunColor,
                    ambientColor = cabinAmb,
                    fogColor = fogColor,
                    fogStart = activeFogStart,
                    fogEnd = activeFogEnd,
                    camPos = camPos,
                    poseOverride = "Sit",
                    lookYawDeg = headTurn,
                    lookPitchDeg = -2f,
                    driveHandsMode = true,
                    breathPhase = frameTimeSec * 1.95f,
                    garmentTint = floatArrayOf(0.22f, 0.88f, 0.86f),
                    blinkAmt = computeBlinkAmt(0.37f, com.example.engine.world.FacialExpression.ALERT),
                    sitBlend = 1f,
                    lodLevel = cabinLod
                )
                worldShader.use()
            } else {
                drawSeatedFigure(dx, dy, dz, 0.09f, 0.70f, 0.66f, 0.84f, 0.66f, 0.52f, hasCap = true)
            }
        }

        // Animated REAL 17-joint rigged 3D Ayudante (cobrador) walking the diamond-plate center aisle!
        if (sim.hasAyudante && showPassengers) {
            val ayZ = sim.ayudanteZ
            val dzMove = ayZ - prevAyudanteZ
            if (abs(dzMove) > 0.001f) {
                ayudanteFacingDeg = if (dzMove > 0f) 0f else 180f
            }
            prevAyudanteZ = ayZ
            val ayFloorY = (seatY - 0.66f).coerceAtLeast(0.45f)
            val ayModel = businessManModel ?: driverModel
            if (ayModel != null) {
                val ayAnimT = (sim.ayudantePhase / 6.28318f) * 0.98f
                val ayLook = sin(frameTimeSec * 0.9f) * 26f
                ayModel.drawInParentTransform(
                    shader = skinnedShader,
                    parentMat = busParentMat,
                    localX = 0f,
                    localY = ayFloorY,
                    localZ = ayZ,
                    localRotYDeg = ayudanteFacingDeg,
                    scale = 0.98f,
                    clipName = "Walk",
                    timeSec = ayAnimT,
                    vpMatrix = vpMatrix,
                    lightDir = lightDir,
                    lightColor = sunColor,
                    ambientColor = cabinAmb,
                    fogColor = fogColor,
                    fogStart = activeFogStart,
                    fogEnd = activeFogEnd,
                    camPos = camPos,
                    lookYawDeg = ayLook,
                    breathPhase = frameTimeSec * 2.1f,
                    garmentTint = floatArrayOf(0.18f, 0.92f, 0.56f),
                    pantsTint = floatArrayOf(0.55f, 0.62f, 0.85f),
                    blinkAmt = computeBlinkAmt(2.13f, com.example.engine.world.FacialExpression.FRIENDLY),
                    sitBlend = 1f,
                    lodLevel = cabinLod
                )
                worldShader.use()
                // Compact leather fare pouch & ticket block carried at waist height
                val faceSign = if (ayudanteFacingDeg < 90f) 1f else -1f
                val bob = abs(sin(sim.ayudantePhase)) * 0.03f
                cabinMesh(unitBoxMesh, 0.16f * faceSign, ayFloorY + 0.92f + bob, ayZ + 0.10f * faceSign, 0.11f, 0.14f, 0.18f, 0.24f, 0.14f, 0.08f)
                cabinMesh(unitBoxMesh, 0.22f * faceSign, ayFloorY + 1.02f + bob, ayZ + 0.22f * faceSign, 0.13f, 0.02f, 0.16f, 0.96f, 0.94f, 0.86f, em = 0.16f, rxDeg = 22f)
            } else {
                val stride = sin(sim.ayudantePhase)
                val ayY = (seatY - 0.14f) + abs(stride) * 0.042f
                cabinMesh(gtCabinMesh.cylinderYMesh, 0f, ayY + 0.18f, ayZ, 0.33f, 0.44f, 0.21f, 0.06f, 0.58f, 0.38f, em = 0.14f)
                cabinMesh(gtCabinMesh.sphereMesh, 0f, ayY + 0.58f, ayZ, 0.24f, 0.28f, 0.24f, 0.80f, 0.60f, 0.45f, em = 0.10f)
            }
        }

        // Seated Passengers visibly riding along both sides of the bus cabin + active interior walkers/sitters
        if (!showPassengers) {
            GLES20.glUniform1f(worldShader.uWetness, prevWet)
            return
        }
        val interiorActors = sim.boardingPassengers.filter {
            it.stage == com.example.engine.world.PassengerStage.WALKING_TO_SEAT ||
                it.stage == com.example.engine.world.PassengerStage.SITTING_DOWN ||
                it.stage == com.example.engine.world.PassengerStage.STANDING_UP
        }
        val busySeatIndices = HashSet<Int>(interiorActors.size)
        for (bp in interiorActors) {
            if (bp.seatIndex >= 0) busySeatIndices.add(bp.seatIndex)
        }
        val count = sim.seatedPassengersCount.coerceIn(0, 14)
        if (count <= 0 && interiorActors.isEmpty()) {
            GLES20.glUniform1f(worldShader.uWetness, prevWet)
            return
        }
        val maxRiggedSeated = when (sim.settings.graphicsQuality) {
            com.example.data.model.GraphicsQuality.ULTRA -> 10
            com.example.data.model.GraphicsQuality.HIGH -> 8
            com.example.data.model.GraphicsQuality.MEDIUM -> 6
            com.example.data.model.GraphicsQuality.LOW -> 4
        }
        val shirtColors = arrayOf(
            floatArrayOf(0.88f, 0.26f, 0.24f),
            floatArrayOf(0.18f, 0.54f, 0.86f),
            floatArrayOf(0.95f, 0.72f, 0.22f),
            floatArrayOf(0.24f, 0.70f, 0.44f),
            floatArrayOf(0.76f, 0.30f, 0.58f),
            floatArrayOf(0.92f, 0.48f, 0.18f)
        )
        val skinColors = arrayOf(
            floatArrayOf(0.86f, 0.68f, 0.54f),
            floatArrayOf(0.74f, 0.54f, 0.40f),
            floatArrayOf(0.62f, 0.44f, 0.32f),
            floatArrayOf(0.90f, 0.74f, 0.62f)
        )
        val hairPalette = arrayOf(
            floatArrayOf(0.12f, 0.09f, 0.07f),
            floatArrayOf(0.32f, 0.19f, 0.11f),
            floatArrayOf(0.76f, 0.76f, 0.78f), // senior silver hair
            floatArrayOf(0.56f, 0.38f, 0.20f)
        )
        val startZ = len * 0.18f
        val rowStep = (len * 0.56f / 7f).coerceIn(0.82f, 1.25f)
        val sideX = (wid * 0.28f).coerceAtMost(0.76f)

        // Active interior passengers walking aisle to seat, sitting down smoothly, or standing up to exit
        for (bp in interiorActors) {
            val riggedModel = skinnedModelForVariant(bp.variant) ?: continue
            val isSenior = bp.demographic == com.example.engine.world.HumanDemographic.SENIOR
            val isChild = bp.variant == 14
            val isWalking = bp.stage == com.example.engine.world.PassengerStage.WALKING_TO_SEAT
            val deckBoost = if (spec.bodyStyle == "DOUBLE_DECK" && bp.seatIndex >= 8) 1.52f else 0f
            val baseFloorY = (bp.seatY - 0.54f) + deckBoost + if (isChild) 0.18f else 0f
            val animT = if (isWalking) (bp.walkPhase / 6.28318f) * 0.98f else frameTimeSec + bp.seatIndex * 1.13f
            val seed = bp.seatIndex * 1.71f + bp.garmentTintIdx * 0.63f + bp.variant * 0.41f
            val tintCivilian = bp.variant in intArrayOf(0, 1, 2, 5, 7, 12, 13, 14, 15) && bp.garmentTintIdx > 0
            riggedModel.drawInParentTransform(
                shader = skinnedShader,
                parentMat = busParentMat,
                localX = bp.localX,
                localY = baseFloorY,
                localZ = bp.localZ,
                localRotYDeg = bp.localRotYDeg,
                scale = bp.scaleFactor,
                clipName = if (isWalking) "Walk" else "Idle",
                timeSec = animT,
                vpMatrix = vpMatrix,
                lightDir = lightDir,
                lightColor = sunColor,
                ambientColor = cabinAmb,
                fogColor = fogColor,
                fogStart = activeFogStart,
                fogEnd = activeFogEnd,
                camPos = camPos,
                poseOverride = if (isWalking) null else "Sit",
                lookYawDeg = bp.lookYawDeg,
                lookPitchDeg = expressionPitchDeg(bp.expression, seed),
                spineStoopDeg = if (isSenior) 7f else 0f,
                breathPhase = frameTimeSec * 1.9f + seed,
                garmentTint = if (tintCivilian) HUMAN_TOP_TINTS[bp.garmentTintIdx % HUMAN_TOP_TINTS.size] else null,
                pantsTint = if (tintCivilian) HUMAN_PANTS_TINTS[(bp.garmentTintIdx + 3) % HUMAN_PANTS_TINTS.size] else null,
                blinkAmt = computeBlinkAmt(seed, bp.expression),
                sitBlend = if (isWalking) 0f else bp.sitBlend,
                lodLevel = cabinLod
            )
            worldShader.use()
        }

        for (i in 0 until count) {
            if (i in busySeatIndices) continue
            val row = i / 2
            val isLeft = (i % 2 == 0)
            val lx = if (isLeft) sideX else -sideX
            val lz = startZ - row * rowStep
            val deckBoost = if (spec.bodyStyle == "DOUBLE_DECK" && i >= 8) 1.52f else 0f
            val breathY = sin(frameTimeSec * (1.8f + (i % 4) * 0.22f) + i * 1.15f) * 0.012f
            val roadSway = sin(frameTimeSec * 2.9f + i * 0.8f) * if (abs(sim.speedMs) > 1.2f) 0.016f else 0.003f

            val riggedVariant = when (i % 10) {
                0 -> 1   // casual_woman (adult)
                1 -> 14  // child accompanied inside bus!
                2 -> 12  // grandfather_with_cane (senior)
                3 -> 0   // casual_man (youth)
                4 -> 5   // business_woman (adult)
                5 -> 13  // retired_gardener (senior)
                6 -> 2   // business_man (adult)
                7 -> 7   // runner_woman (youth)
                8 -> 15  // old_man (senior)
                else -> 4 // doctor (adult)
            }
            val riggedModel = if (i < maxRiggedSeated) skinnedModelForVariant(riggedVariant) else null
            if (riggedModel != null) {
                val isSenior = riggedVariant == 12 || riggedVariant == 13 || riggedVariant == 15
                val isChild = riggedVariant == 14
                val seatScale = if (isChild) 0.94f else if (isSenior) 0.96f else 0.99f
                val lookYaw = sin(frameTimeSec * (0.42f + (i % 3) * 0.14f) + i * 2.1f) * 24f + (if (isLeft) 8f else -8f)
                val stoop = if (isSenior) 7f else 0f
                val seatSeed = i * 1.93f + 0.55f
                val seatExpr = if (i % 4 == 1) com.example.engine.world.FacialExpression.FRIENDLY else com.example.engine.world.FacialExpression.NEUTRAL
                riggedModel.drawInParentTransform(
                    shader = skinnedShader,
                    parentMat = busParentMat,
                    localX = lx + roadSway,
                    localY = (seatY - 0.54f) + deckBoost + if (isChild) 0.18f else 0f,
                    localZ = lz + 0.05f,
                    localRotYDeg = 0f,
                    scale = seatScale,
                    clipName = "Idle",
                    timeSec = frameTimeSec + i * 1.37f,
                    vpMatrix = vpMatrix,
                    lightDir = lightDir,
                    lightColor = sunColor,
                    ambientColor = cabinAmb,
                    fogColor = fogColor,
                    fogStart = activeFogStart,
                    fogEnd = activeFogEnd,
                    camPos = camPos,
                    poseOverride = "Sit",
                    lookYawDeg = lookYaw,
                    lookPitchDeg = (if (isChild) 5f else -2f) + expressionPitchDeg(seatExpr, seatSeed),
                    spineStoopDeg = stoop,
                    breathPhase = frameTimeSec * (1.75f + (i % 4) * 0.18f) + i * 1.1f,
                    garmentTint = HUMAN_TOP_TINTS[(i * 3 + 1) % HUMAN_TOP_TINTS.size],
                    pantsTint = HUMAN_PANTS_TINTS[(i + 2) % HUMAN_PANTS_TINTS.size],
                    blinkAmt = computeBlinkAmt(seatSeed, seatExpr),
                    sitBlend = 1f,
                    lodLevel = cabinLod
                )
                worldShader.use()
            } else {
                val sh = shirtColors[i % shirtColors.size]
                val sk = skinColors[i % skinColors.size]
                val hr = hairPalette[i % hairPalette.size]
                val figScale = if (i % 5 == 1) 0.78f else 1.0f
                drawSeatedFigure(lx + roadSway, seatY + deckBoost + breathY, lz, sh[0], sh[1], sh[2], sk[0], sk[1], sk[2], hairR = hr[0], hairG = hr[1], hairB = hr[2], figScale = figScale)
            }
        }
        GLES20.glUniform1f(worldShader.uWetness, prevWet)
    }

    /**
     * Full-length luxury Guatemalan extraurbano bus salon interior:
     * pleated burgundy velvet tie-back curtains along every side window, brushed-chrome curtain rails,
     * woven Mayan típico upper cove friezes, warm frosted ceiling dome diffusers, brass stop-bell cords,
     * and subtle continuous warm cove LED strips. Rendered in BOTH cockpit AND exterior/garage views!
     */
    private fun drawGtSalonTrim(
        spec: BusSpec,
        x: Float,
        z: Float,
        yDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        isDark: Boolean,
        lightsBright: Boolean,
        inCockpitView: Boolean
    ) {
        val preset = com.example.data.model.findGtLivery(sim.settings.gtLiveryId)
        gtCabinMesh.ensureBuilt()
        gtCockpitArt.ensureLoaded(preset.id, context)
        val cQuad = gtCockpitArt.getQuad()
        val prevWet = currentWorldWetness
        GLES20.glUniform1f(worldShader.uWetness, 0f)

        val baseMat = FloatArray(16)
        Matrix.setIdentityM(baseMat, 0)
        Matrix.translateM(baseMat, 0, x, 0f, z)
        Matrix.rotateM(baseMat, 0, yDeg, 0f, 1f, 0f)
        Matrix.rotateM(baseMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(baseMat, 0, rollDeg, 0f, 0f, 1f)

        fun salonMesh(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float = 1f, g: Float = 1f, b: Float = 1f,
            texId: Int = 0,
            em: Float = 0.14f,
            alpha: Float = 1f,
            rxDeg: Float = 0f, ryDeg: Float = 0f
        ) {
            if (mesh == null) return
            System.arraycopy(baseMat, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, alpha)
            GLES20.glUniform1f(worldShader.uUseTex, if (texId != 0) 1f else 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            if (texId != 0) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            }
            mesh.draw(worldShader)
        }

        val softEm = if (isDark) 0.24f else 0.16f
        val allRed = gtCockpitArt.hasRaymundoInteriorMod
        val chrR = if (allRed) 0.80f else 0.85f
        val chrG = if (allRed) 0.06f else 0.88f
        val chrB = if (allRed) 0.08f else 0.93f
        val curtainZs = if (inCockpitView) {
            floatArrayOf(2.55f, 1.00f, -0.55f, -2.10f)
        } else {
            floatArrayOf(2.35f, 0.35f, -1.65f)
        }

        for (side in floatArrayOf(-1f, 1f)) {
            // Brushed-chrome upper curtain rail spanning entire window bay
            salonMesh(
                gtCabinMesh.cylinderZMesh,
                side * 1.035f, 2.24f, 0.15f,
                0.022f, 0.022f, 6.4f,
                r = chrR, g = chrG, b = chrB, em = 0.22f
            )
            // Pleated burgundy velvet tie-back curtains & gold tie rings down both flanks
            val inwardCurtainRot = if (side > 0f) 90f else -90f
            for (cz in curtainZs) {
                salonMesh(
                    gtCabinMesh.sideCurtainMesh,
                    side * 1.028f, 1.84f, cz,
                    1.0f, 1.0f, 1.0f,
                    texId = gtCockpitArt.velvetTex,
                    em = softEm + 0.04f,
                    ryDeg = inwardCurtainRot
                )
                salonMesh(
                    gtCabinMesh.ringBezelMesh,
                    side * 1.022f, 1.74f, cz,
                    0.22f, 0.05f, 0.18f,
                    r = 0.95f, g = 0.78f, b = 0.22f, em = 0.28f,
                    rxDeg = 90f
                )
            }

            // Upper cove frieze strip (skip Mayan típico when Raymundo red/cream salon mod is active)
            if (!gtCockpitArt.hasRaymundoInteriorMod) {
                salonMesh(
                    cQuad,
                    side * 1.01f, 2.34f, 0.10f,
                    6.5f, 0.14f, 1f,
                    texId = gtCockpitArt.tipicoTex,
                    em = if (isDark) 0.28f else 0.18f,
                    ryDeg = if (side > 0f) -90f else 90f
                )
            }

            // Brass stop-request bell pull-cord ("timbre") along both passenger windows
            if (inCockpitView) {
                salonMesh(
                    gtCabinMesh.cylinderZMesh,
                    side * 0.995f, 2.16f, -0.25f,
                    0.010f, 0.010f, 5.8f,
                    r = 0.92f, g = 0.76f, b = 0.26f, em = 0.24f
                )
                // Continuous warm ceiling cove LED strip (or preset accent glow)
                if (sim.settings.gtNeonEnabled) {
                    val coveEm = if (lightsBright) 0.86f else 0.28f
                    salonMesh(
                        unitBoxMesh,
                        side * 0.78f, 2.55f, 0.10f,
                        0.022f, 0.018f, 6.2f,
                        r = preset.glowR, g = preset.glowG, b = preset.glowB,
                        em = coveEm, alpha = if (lightsBright) 0.88f else 0.45f
                    )
                }
            }
        }

        // Real Transportes Raymundo interior salon matching Sheet 1:
        // cream/red flame ceiling, 6 glowing round LED domes, twin chrome center handrails,
        // continuous RAYMUNDO coves, red/cream passenger seat rows, GUATEMALA rear header,
        // and metallic diamond-plate aisle flanked by yellow safety edge strips!
        if (gtCockpitArt.hasRaymundoInteriorMod) {
            val modEm = if (isDark) 0.36f else 0.22f
            val domeEm = if (lightsBright) 0.96f else 0.48f

            // Glossy candy-red curved flame ceiling panel extended forward into cockpit brow
            salonMesh(
                cQuad, 0f, 2.615f, 0.05f,
                1.98f, 7.00f, 1f,
                texId = gtCockpitArt.modCeilingTex,
                em = if (isDark) 0.30f else 0.18f,
                rxDeg = 90f
            )
            // 6 round recessed LED ceiling lights (3 left, 3 right)
            for (dz in floatArrayOf(1.65f, -0.05f, -1.75f)) {
                for (side in floatArrayOf(-1f, 1f)) {
                    salonMesh(
                        cQuad, side * 0.54f, 2.604f, dz,
                        0.28f, 0.28f, 1f,
                        texId = gtCockpitArt.modLedDomeTex,
                        em = domeEm,
                        rxDeg = 90f
                    )
                }
            }
            // Twin chrome-red overhead handrails running down the centerline
            for (side in floatArrayOf(-1f, 1f)) {
                salonMesh(
                    gtCabinMesh.cylinderZMesh,
                    side * 0.23f, 2.38f, -0.25f,
                    0.024f, 0.024f, 5.95f,
                    r = chrR, g = chrG, b = chrB, em = 0.28f
                )
                for (sz in floatArrayOf(1.90f, -0.10f, -2.10f)) {
                    salonMesh(
                        gtCabinMesh.cylinderYMesh,
                        side * 0.23f, 2.495f, sz,
                        0.020f, 0.23f, 0.020f,
                        r = chrR, g = chrG, b = chrB, em = 0.26f
                    )
                }
            }

            // Continuous candy-red upper side coves extending into cockpit with crisp RAYMUNDO plaques
            for (side in floatArrayOf(-1f, 1f)) {
                val rIn = if (side > 0f) -90f else 90f
                val wallX = side * 1.005f
                salonMesh(
                    unitBoxMesh, side * 1.022f, 2.34f, 0.15f,
                    0.026f, 0.34f, 6.90f,
                    r = 0.72f, g = 0.05f, b = 0.07f, em = modEm
                )
                salonMesh(
                    unitBoxMesh, side * 1.018f, 2.50f, 0.15f,
                    0.028f, 0.045f, 6.90f,
                    r = 0.78f, g = 0.07f, b = 0.09f, em = modEm
                )
                salonMesh(
                    unitBoxMesh, side * 1.018f, 2.18f, 0.15f,
                    0.028f, 0.036f, 6.90f,
                    r = 0.78f, g = 0.07f, b = 0.09f, em = modEm
                )
                salonMesh(cQuad, wallX, 2.34f, 2.96f, 0.86f, 0.26f, 1f, texId = gtCockpitArt.modPlateRaymundoTex, em = modEm + 0.06f, ryDeg = rIn)
                salonMesh(cQuad, wallX, 2.34f, 1.50f, 1.08f, 0.31f, 1f, texId = gtCockpitArt.modPlateRaymundoTex, em = modEm + 0.04f, ryDeg = rIn)
                salonMesh(cQuad, wallX, 2.34f, -0.15f, 0.88f, 0.29f, 1f, texId = gtCockpitArt.modPanelSwooshTex, em = modEm + 0.04f, ryDeg = rIn)
                salonMesh(cQuad, wallX, 2.34f, -1.80f, 1.08f, 0.31f, 1f, texId = gtCockpitArt.modPlateRaymundoTex, em = modEm + 0.04f, ryDeg = rIn)
                salonMesh(cQuad, wallX, 1.44f, 1.15f, 0.24f, 0.23f, 1f, texId = gtCockpitArt.modSpeakerPanelTex, em = modEm, ryDeg = rIn)
                salonMesh(cQuad, wallX, 1.44f, -1.35f, 0.24f, 0.23f, 1f, texId = gtCockpitArt.modSpeakerPanelTex, em = modEm, ryDeg = rIn)
                salonMesh(cQuad, wallX, 1.38f, 0.10f, 0.18f, 0.36f, 1f, texId = gtCockpitArt.modTrimStripeTex, em = modEm, ryDeg = rIn)
                salonMesh(cQuad, wallX, 1.42f, 2.15f, 0.20f, 0.18f, 1f, texId = gtCockpitArt.modSpeakerGrilleTex, em = modEm, ryDeg = rIn)
            }

            // Twin rows of real red-pleated vinyl passenger seats aligned 100% with drawSeatedBusPassengers()!
            val gtStartZ = spec.length * 0.18f
            val gtRowStep = (spec.length * 0.56f / 7f).coerceIn(0.82f, 1.25f)
            val gtSideX = (spec.width * 0.28f).coerceAtMost(0.76f)
            val gtSeatY = 1.38f
            GLES20.glUniform1f(worldShader.uMatRoughness, 0.44f)
            GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
            for (row in 0 until 7) {
                val sz = gtStartZ - row * gtRowStep
                for (side in floatArrayOf(-1f, 1f)) {
                    val sx = side * gtSideX
                    // Sculpted seat cushion aligned right beneath passenger pelvis (top at gtSeatY - 0.03f)
                    salonMesh(unitBoxMesh, sx, gtSeatY - 0.08f, sz + 0.06f, 0.56f, 0.10f, 0.42f, r = 0.72f, g = 0.06f, b = 0.08f, em = modEm * 0.7f)
                    // Backrest positioned cleanly behind passenger spine (front face at sz - 0.175f)
                    salonMesh(unitBoxMesh, sx, gtSeatY + 0.26f, sz - 0.21f, 0.56f, 0.62f, 0.075f, r = 0.78f, g = 0.07f, b = 0.09f, em = modEm * 0.7f)
                    salonMesh(cQuad, sx, gtSeatY + 0.26f, sz - 0.170f, 0.54f, 0.56f, 1f, texId = gtCockpitArt.modSeatBackSingleTex, em = modEm)
                    salonMesh(cQuad, sx, gtSeatY + 0.26f, sz - 0.250f, 0.54f, 0.56f, 1f, texId = gtCockpitArt.modSeatBackSingleTex, em = modEm, ryDeg = 180f)
                    GLES20.glUniform1f(worldShader.uMatRoughness, 0.18f)
                    GLES20.glUniform1f(worldShader.uMatMetallic, 0.88f)
                    salonMesh(gtCabinMesh.cylinderYMesh, sx, gtSeatY + 0.58f, sz - 0.21f, 0.022f, 0.58f, 0.022f, r = chrR, g = chrG, b = chrB, em = 0.26f, rxDeg = 90f)
                    GLES20.glUniform1f(worldShader.uMatRoughness, 0.44f)
                    GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
                }
            }

            // Rear bulkhead visible in rear-view mirror & interior pan
            salonMesh(cQuad, 0f, 2.26f, -3.68f, 1.84f, 0.40f, 1f, texId = gtCockpitArt.modSalonHeaderGtTex, em = modEm + 0.08f)
            salonMesh(cQuad, 0f, 1.86f, -3.68f, 0.56f, 0.30f, 1f, texId = gtCockpitArt.modDiosTeBendigaTex, em = modEm + 0.06f)
            salonMesh(cQuad, 0f, 1.26f, -3.66f, 1.48f, 1.00f, 1f, texId = gtCockpitArt.modSeatBenchRedTex, em = modEm)
            for (side in floatArrayOf(-1f, 1f)) {
                salonMesh(cQuad, side * 0.84f, 1.86f, -3.68f, 0.24f, 0.23f, 1f, texId = gtCockpitArt.modSpeakerPanelTex, em = modEm)
                salonMesh(cQuad, side * 0.94f, 1.30f, -3.65f, 0.16f, 0.32f, 1f, texId = gtCockpitArt.modTrimStripeTex, em = modEm)
            }

            // Metallic diamond-plate center aisle flanked by bright yellow safety edge rails (Sheet 1)
            for (iz in 0 until 6) {
                val az = 1.90f - iz * 0.88f
                salonMesh(cQuad, 0f, 0.790f, az, 0.62f, 0.88f, 1f, texId = gtCockpitArt.modAisleDiamondTex, em = if (isDark) 0.18f else 0.12f, rxDeg = -90f)
            }
            for (side in floatArrayOf(-1f, 1f)) {
                salonMesh(
                    unitBoxMesh, side * 0.33f, 0.796f, -0.30f,
                    0.044f, 0.012f, 5.28f,
                    r = 0.98f, g = 0.80f, b = 0.08f, em = if (lightsBright) 0.56f else 0.30f
                )
            }
        } else {
            // Frosted warm tungsten ceiling dome diffusers matching vintage_bus.glb Light centerline
            val domeEm = if (lightsBright) 0.92f else 0.36f
            for (dz in floatArrayOf(2.10f, 0.65f, -0.80f, -2.25f)) {
                salonMesh(
                    cQuad,
                    0f, 2.615f, dz,
                    0.56f, 0.22f, 1f,
                    texId = gtCockpitArt.ceilingDiffuserTex,
                    em = domeEm,
                    rxDeg = 90f
                )
            }
        }

        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
        GLES20.glUniform1f(worldShader.uWetness, prevWet)
    }

    /**
     * Universal ultra-detailed 3D interior salon for ALL buses (GT, Coach, City, Micro, Double-Deck, School):
     * contoured driver air-suspension seat, aligned upholstered passenger seats with headrests/armrests/pedestals,
     * overhead luggage racks with warm reading lamps, front entry safety stanchion poles, swaying ceiling grab straps,
     * and realistic PBR roughness/metallic differentiation across leather, fabric, rubber, glass & brushed metal.
     */
    private fun drawUniversalBusSalon(
        spec: BusSpec,
        x: Float,
        z: Float,
        yDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        isDark: Boolean,
        lightsBright: Boolean,
        inCockpitView: Boolean,
        isGtBus: Boolean
    ) {
        val len = spec.length
        val wid = spec.width
        val seatY = when {
            spec.bodyStyle == "MICRO" -> 1.12f
            spec.bodyStyle == "DOUBLE_DECK" -> 1.32f
            else -> 1.38f
        }
        val floorY = (seatY - 0.56f).coerceAtLeast(0.46f)
        val useRaymundoMod = isGtBus && gtCockpitArt.hasRaymundoInteriorMod
        val theme = sim.interiorTheme
        val fabR = if (useRaymundoMod) 0.72f else ((theme.seatHex shr 16) and 0xFF) / 255f
        val fabG = if (useRaymundoMod) 0.08f else ((theme.seatHex shr 8) and 0xFF) / 255f
        val fabB = if (useRaymundoMod) 0.10f else (theme.seatHex and 0xFF) / 255f
        val headR = if (useRaymundoMod) 0.92f else (fabR * 0.72f + 0.16f).coerceAtMost(1f)
        val headG = if (useRaymundoMod) 0.86f else (fabG * 0.72f + 0.16f).coerceAtMost(1f)
        val headB = if (useRaymundoMod) 0.78f else (fabB * 0.72f + 0.16f).coerceAtMost(1f)
        val chrR = 0.86f; val chrG = 0.89f; val chrB = 0.94f
        val softEm = if (isDark) 0.22f else 0.12f

        gtCabinMesh.ensureBuilt()
        val prevWet = currentWorldWetness
        GLES20.glUniform1f(worldShader.uWetness, 0f)

        val baseMat = FloatArray(16)
        Matrix.setIdentityM(baseMat, 0)
        Matrix.translateM(baseMat, 0, x, 0f, z)
        Matrix.rotateM(baseMat, 0, yDeg, 0f, 1f, 0f)
        Matrix.rotateM(baseMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(baseMat, 0, rollDeg, 0f, 0f, 1f)

        fun part(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            rough: Float = 0.65f,
            metal: Float = 0.0f,
            em: Float = softEm,
            alpha: Float = 1f,
            rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f
        ) {
            if (mesh == null) return
            System.arraycopy(baseMat, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, alpha)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            GLES20.glUniform1f(worldShader.uMatRoughness, rough)
            GLES20.glUniform1f(worldShader.uMatMetallic, metal)
            mesh.draw(worldShader)
        }

        // 1. Contoured 3D Driver Air-Suspension Seat (anchored directly under driver!)
        val sw = activeBusModel?.steeringWheelPos
        val dx = sw?.get(0) ?: 0.52f
        val dz = if (sw != null) sw[2] - 0.56f else len * 0.38f
        val dy = if (sw != null) sw[1] - 0.18f else seatY
        // Heavy steel pedestal & pneumatic accordion bellows
        part(gtCabinMesh.cylinderYMesh, dx, (floorY + dy - 0.08f) * 0.5f, dz - 0.02f, 0.16f, (dy - floorY - 0.06f).coerceAtLeast(0.28f), 0.16f, 0.12f, 0.13f, 0.15f, rough = 0.78f)
        // Satin leather cushion, side lumbar bolsters, tall backrest & headrest + seatbelt sash
        part(unitBoxMesh, dx, dy - 0.08f, dz + 0.04f, 0.52f, 0.10f, 0.46f, 0.15f, 0.17f, 0.21f, rough = 0.42f)
        part(unitBoxMesh, dx + 0.24f, dy - 0.04f, dz + 0.04f, 0.08f, 0.08f, 0.42f, 0.12f, 0.14f, 0.18f, rough = 0.42f)
        part(unitBoxMesh, dx - 0.24f, dy - 0.04f, dz + 0.04f, 0.08f, 0.08f, 0.42f, 0.12f, 0.14f, 0.18f, rough = 0.42f)
        part(unitBoxMesh, dx, dy + 0.24f, dz - 0.18f, 0.50f, 0.60f, 0.09f, 0.15f, 0.17f, 0.21f, rough = 0.42f, rxDeg = -7f)
        part(unitBoxMesh, dx, dy + 0.62f, dz - 0.22f, 0.26f, 0.17f, 0.09f, 0.12f, 0.14f, 0.17f, rough = 0.40f)
        // Diagonal dark charcoal seatbelt strap
        part(unitBoxMesh, dx + 0.06f, dy + 0.28f, dz - 0.12f, 0.055f, 0.58f, 0.015f, 0.08f, 0.09f, 0.11f, rough = 0.85f, rzDeg = 28f)
        // Driver armrest
        part(unitBoxMesh, dx - 0.27f, dy + 0.14f, dz + 0.04f, 0.07f, 0.045f, 0.32f, 0.16f, 0.18f, 0.22f, rough = 0.48f)

        // 2. Detailed 3D Passenger Coach Seats aligned EXACTLY with drawSeatedBusPassengers()!
        val startZ = len * 0.18f
        val rowStep = (len * 0.56f / 7f).coerceIn(0.82f, 1.25f)
        val sideX = (wid * 0.28f).coerceAtMost(0.76f)
        val legH = (seatY - 0.12f - floorY).coerceAtLeast(0.32f)
        val legMidY = floorY + legH * 0.5f
        val seatCountRows = if (inCockpitView) 7 else 5

        for (row in 0 until seatCountRows) {
            val lz = startZ - row * rowStep
            for (side in floatArrayOf(-1f, 1f)) {
                val lx = side * sideX
                val aisleSign = if (side > 0f) -1f else 1f
                if (!useRaymundoMod) {
                    // Cushion top at seatY - 0.03f so seated adult thighs rest cleanly ON cushion!
                    part(unitBoxMesh, lx, seatY - 0.08f, lz + 0.06f, 0.56f, 0.10f, 0.42f, fabR, fabG, fabB, rough = 0.86f)
                    // Subtle front thigh roll bolster
                    part(gtCabinMesh.cylinderYMesh, lx, seatY - 0.08f, lz + 0.26f, 0.10f, 0.56f, 0.10f, fabR * 0.92f, fabG * 0.92f, fabB * 0.92f, rough = 0.82f, rzDeg = 90f)
                    // Contoured tall backrest cleanly behind spine (front face at lz - 0.175f)
                    part(unitBoxMesh, lx, seatY + 0.25f, lz - 0.21f, 0.56f, 0.58f, 0.08f, fabR, fabG, fabB, rough = 0.86f, rxDeg = -5f)
                    // Contrasting antimacassar headrest cover cushion
                    part(unitBoxMesh, lx, seatY + 0.52f, lz - 0.23f, 0.44f, 0.18f, 0.092f, headR, headG, headB, rough = 0.88f, rxDeg = -5f)
                }
                // Brushed-chrome top grab bar & aisle armrest (adds realistic silhouette on ALL buses!)
                part(gtCabinMesh.cylinderYMesh, lx, seatY + 0.625f, lz - 0.235f, 0.022f, 0.52f, 0.022f, chrR, chrG, chrB, rough = 0.16f, metal = 0.92f, em = 0.22f, rzDeg = 90f)
                part(unitBoxMesh, lx + aisleSign * 0.285f, seatY + 0.11f, lz + 0.04f, 0.055f, 0.042f, 0.34f, 0.18f, 0.20f, 0.24f, rough = 0.48f)
                // Twin sturdy steel pedestal legs anchored cleanly to floor
                part(gtCabinMesh.cylinderYMesh, lx + aisleSign * 0.18f, legMidY, lz - 0.08f, 0.046f, legH, 0.046f, 0.22f, 0.25f, 0.29f, rough = 0.36f, metal = 0.72f)
                part(gtCabinMesh.cylinderYMesh, lx - aisleSign * 0.18f, legMidY, lz - 0.08f, 0.046f, legH, 0.046f, 0.22f, 0.25f, 0.29f, rough = 0.36f, metal = 0.72f)
            }
        }

        // 3. Only draw extra architectural salon props in interior views to preserve exterior FPS
        if (inCockpitView) {
            val railY = seatY + 1.02f
            val rackY = seatY + 0.92f
            val salonLen = len * 0.62f
            val salonMidZ = startZ - salonLen * 0.42f

            // Ribbed dark rubber non-slip center aisle runner for non-Raymundo buses
            if (!useRaymundoMod) {
                part(unitBoxMesh, 0f, floorY + 0.008f, salonMidZ, 0.58f, 0.012f, salonLen, 0.14f, 0.16f, 0.19f, rough = 0.84f)
                for (side in floatArrayOf(-1f, 1f)) {
                    // Subtle warm safety edge strip flanking aisle
                    part(unitBoxMesh, side * 0.305f, floorY + 0.014f, salonMidZ, 0.028f, 0.008f, salonLen, 0.95f, 0.76f, 0.18f, rough = 0.55f, em = if (lightsBright) 0.48f else 0.18f)
                }
            }

            // Overhead luggage racks & warm recessed reading lamps along both cabin flanks
            for (side in floatArrayOf(-1f, 1f)) {
                val rackX = side * (wid * 0.34f).coerceAtMost(0.86f)
                part(unitBoxMesh, rackX, rackY, salonMidZ, 0.42f, 0.036f, salonLen, 0.26f, 0.29f, 0.33f, rough = 0.52f)
                part(gtCabinMesh.cylinderZMesh, rackX - side * 0.20f, rackY + 0.045f, salonMidZ, 0.022f, 0.022f, salonLen, chrR, chrG, chrB, rough = 0.16f, metal = 0.92f, em = 0.20f)
                // Warm overhead passenger reading lamps
                val lampEm = if (lightsBright) 0.92f else 0.30f
                for (row in 0 until 4) {
                    val rz = startZ - 0.55f - row * (salonLen / 4f)
                    part(unitBoxMesh, rackX - side * 0.05f, rackY - 0.022f, rz, 0.12f, 0.012f, 0.06f, 1.0f, 0.90f, 0.68f, rough = 0.12f, em = lampEm, alpha = 0.92f)
                }
            }

            // Twin vertical brushed-chrome safety stanchion poles at front boarding entry & mid-aisle
            val poleH = (railY + 0.18f - floorY).coerceAtLeast(1.6f)
            val poleMidY = floorY + poleH * 0.5f
            val poleCoords = arrayOf(
                floatArrayOf(-(wid * 0.36f).coerceAtMost(0.84f), len * 0.28f),
                floatArrayOf(-0.34f, startZ + 0.45f),
                floatArrayOf(0.34f, startZ - rowStep * 2.4f),
                floatArrayOf(-0.34f, startZ - rowStep * 4.4f)
            )
            for (pc in poleCoords) {
                part(gtCabinMesh.cylinderYMesh, pc[0], poleMidY, pc[1], 0.032f, poleH, 0.032f, chrR, chrG, chrB, rough = 0.14f, metal = 0.94f, em = 0.22f)
            }

            // Overhead hanging grab straps ("agarraderas") swaying realistically with steering & braking!
            val strapSwayRoll = (-sim.steerVisual * 18f + sin(frameTimeSec * 2.6f) * 3.5f).coerceIn(-24f, 24f)
            val strapSwayPitch = (sim.controls.brake * 16f - sim.controls.throttle * 10f).coerceIn(-16f, 18f)
            if (!useRaymundoMod) {
                for (side in floatArrayOf(-1f, 1f)) {
                    part(gtCabinMesh.cylinderZMesh, side * 0.24f, railY, salonMidZ, 0.024f, 0.024f, salonLen, chrR, chrG, chrB, rough = 0.14f, metal = 0.94f, em = 0.22f)
                }
            }
            for (si in 0 until 5) {
                val side = if (si % 2 == 0) 1f else -1f
                val sz = startZ - 0.35f - si * (salonLen / 5f)
                val sx = side * 0.24f
                val strapAnchorY = railY - 0.09f
                val strapColorR = if (useRaymundoMod) 0.88f else 0.96f
                val strapColorG = if (useRaymundoMod) 0.10f else 0.72f
                val strapColorB = if (useRaymundoMod) 0.12f else 0.14f
                part(unitBoxMesh, sx, strapAnchorY, sz, 0.022f, 0.16f, 0.010f, 0.16f, 0.17f, 0.20f, rough = 0.82f, rxDeg = strapSwayPitch, rzDeg = strapSwayRoll)
                part(gtCabinMesh.ringBezelMesh, sx - sin(strapSwayRoll * VecMath.DEG_TO_RAD) * 0.09f, strapAnchorY - 0.095f, sz, 0.075f, 0.075f, 0.12f, strapColorR, strapColorG, strapColorB, rough = 0.42f, rxDeg = strapSwayPitch, rzDeg = strapSwayRoll)
            }

            // Warm interior dome diffuser strips for non-GT buses
            if (!isGtBus) {
                val domeEm = if (lightsBright) 0.90f else 0.28f
                for (di in 0 until 3) {
                    val dz = startZ - 0.4f - di * (salonLen / 3f)
                    part(unitBoxMesh, 0f, railY + 0.19f, dz, 0.32f, 0.022f, 0.56f, 1.0f, 0.94f, 0.80f, rough = 0.14f, em = domeEm, alpha = 0.94f)
                }
            }
        }

        // Restore default world PBR state cleanly
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
        GLES20.glUniform1f(worldShader.uWetness, prevWet)
    }

    private fun drawCockpitInterior(spec: BusSpec) {
        val h = sim.busHeadingRad
        val yDeg = h * VecMath.RAD_TO_DEG
        val pitchDeg = sim.bodyPitchDeg
        val rollDeg = sim.bodyRollDeg
        val isDark = sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f
        val lightsBright = sim.lightsOn || isDark
        val isGt = spec.id == "urbano_gt42" || spec.bodyStyle == "CHICKEN"
        val preset = com.example.data.model.findGtLivery(sim.settings.gtLiveryId)
        val theme = sim.interiorTheme
        val trimR = if (isGt) preset.glowR else ((theme.trimHex shr 16) and 0xFF) / 255f
        val trimG = if (isGt) preset.glowG else ((theme.trimHex shr 8) and 0xFF) / 255f
        val trimB = if (isGt) preset.glowB else (theme.trimHex and 0xFF) / 255f

        gtCabinMesh.ensureBuilt()
        gtCockpitArt.ensureLoaded(preset.id, context)
        val cQuad = gtCockpitArt.getQuad()
        val useRaymundoMod = isGt && gtCockpitArt.hasRaymundoInteriorMod
        val prevWet = currentWorldWetness
        GLES20.glUniform1f(worldShader.uWetness, 0f)

        // Verified vintage_bus.glb coordinates:
        //  Steering_Wheel: (0.52, 1.40, 3.33), rotation +46° around X
        //  Wood dash:      x=[-0.95..+0.95], y=[0.78..1.44], z=[3.47..3.73]
        //  Windshield:     x=[-0.84..+0.84], y=[1.41..2.16], z=[3.90..4.40]
        //  Headliner:      x=[-1.06..+1.06], y=[2.29..2.69], z=[3.30..3.97]
        val sw = activeBusModel?.steeringWheelPos
        val swX = sw?.get(0) ?: 0.52f
        val swY = sw?.get(1) ?: 1.40f
        val swZ = sw?.get(2) ?: 3.33f
        val dashTopY = if (isGt) 1.445f else swY + 0.045f
        val dashFrontZ = if (isGt) 3.44f else swZ + 0.14f
        val headerY = if (isGt) 2.23f else swY + 0.83f
        val headerZ = if (isGt) 3.58f else swZ + 0.25f
        val chrR = if (useRaymundoMod) 0.80f else 0.86f
        val chrG = if (useRaymundoMod) 0.06f else 0.89f
        val chrB = if (useRaymundoMod) 0.08f else 0.94f

        val baseCab = FloatArray(16)
        Matrix.setIdentityM(baseCab, 0)
        Matrix.translateM(baseCab, 0, sim.busX, 0f, sim.busZ)
        Matrix.rotateM(baseCab, 0, yDeg, 0f, 1f, 0f)
        Matrix.rotateM(baseCab, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(baseCab, 0, rollDeg, 0f, 0f, 1f)

        fun drawCabMesh(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float = 1f, g: Float = 1f, b: Float = 1f,
            texId: Int = 0,
            em: Float = 0.14f,
            alpha: Float = 1f,
            rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f,
            rough: Float = 0.52f,
            metal: Float = 0.0f
        ) {
            if (mesh == null) return
            System.arraycopy(baseCab, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, alpha)
            GLES20.glUniform1f(worldShader.uUseTex, if (texId != 0) 1f else 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            GLES20.glUniform1f(worldShader.uMatRoughness, rough)
            GLES20.glUniform1f(worldShader.uMatMetallic, metal)
            if (texId != 0) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            }
            mesh.draw(worldShader)
        }

        fun cabDecal(
            texId: Int,
            lx: Float, ly: Float, lz: Float,
            w: Float, h: Float,
            em: Float = 0.72f,
            rxDeg: Float = 0f,
            ryDeg: Float = 180f,
            alpha: Float = 1f
        ) {
            if (texId == 0) return
            drawCabMesh(cQuad, lx, ly, lz, w, h, 1f, 1f, 1f, 1f, texId = texId, em = em, alpha = alpha, rxDeg = rxDeg, ryDeg = ryDeg)
        }

        // Rigid helper so every steering wheel piece tilts and rotates together around the true column axis
        val steerMat = FloatArray(16)
        val wheelRot = -sim.steerVisual * 115f
        val wheelTilt = 42f
        System.arraycopy(baseCab, 0, steerMat, 0, 16)
        Matrix.translateM(steerMat, 0, swX, swY, swZ)
        Matrix.rotateM(steerMat, 0, wheelTilt, 1f, 0f, 0f)
        Matrix.rotateM(steerMat, 0, wheelRot, 0f, 0f, 1f)

        fun drawWheelMesh(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float = 1f, g: Float = 1f, b: Float = 1f,
            texId: Int = 0,
            em: Float = 0.16f,
            ryDeg: Float = 0f,
            rzDeg: Float = 0f
        ) {
            if (mesh == null) return
            System.arraycopy(steerMat, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, if (texId != 0) 1f else 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            if (texId != 0) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            }
            mesh.draw(worldShader)
        }

        // Helper to draw a smooth 3D limb/finger segment between two points in cockpit space
        fun drawLimbSeg(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            diameter: Float,
            r: Float, g: Float, b: Float,
            em: Float = 0.18f,
            mesh: MeshData? = gtCabinMesh.cylinderYMesh
        ) {
            if (mesh == null) return
            val dx = bx - ax
            val dy = by - ay
            val dz = bz - az
            val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
            if (len < 0.002f) return
            val inv = 1f / len
            val nx = dx * inv; val ny = dy * inv; val nz = dz * inv
            System.arraycopy(baseCab, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, (ax + bx) * 0.5f, (ay + by) * 0.5f, (az + bz) * 0.5f)
            if (ny < -0.999f) {
                Matrix.rotateM(modelMatrix, 0, 180f, 1f, 0f, 0f)
            } else if (ny < 0.999f) {
                val angleDeg = kotlin.math.acos(ny.coerceIn(-1f, 1f)) * VecMath.RAD_TO_DEG
                Matrix.rotateM(modelMatrix, 0, angleDeg, nz, 0f, -nx)
            }
            Matrix.scaleM(modelMatrix, 0, diameter, len, diameter)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            mesh.draw(worldShader)
        }

        // Convert steering-wheel local coordinates into bus cabin coordinates (matches steerMat!)
        val handRotDeg = wheelRot.coerceIn(-76f, 76f)
        val handRotRad = handRotDeg * VecMath.DEG_TO_RAD
        val wheelTiltRad = wheelTilt * VecMath.DEG_TO_RAD
        val crH = cos(handRotRad); val srH = sin(handRotRad)
        val ctW = cos(wheelTiltRad); val stW = sin(wheelTiltRad)
        fun wheelLocalToCab(lx: Float, ly: Float, lz: Float): FloatArray {
            val x1 = lx * crH - ly * srH
            val y1 = lx * srH + ly * crH
            val z1 = lz
            val y2 = y1 * ctW - z1 * stW
            val z2 = y1 * stW + z1 * ctW
            return floatArrayOf(swX + x1, swY + y2, swZ + z2)
        }

        // Update smooth gear-change hand animation timer
        val nowNs = System.nanoTime()
        val dtCab = if (lastCockpitFrameNs == 0L) 0.016f else ((nowNs - lastCockpitFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.08f)
        lastCockpitFrameNs = nowNs
        if (lastObservedGear != null && lastObservedGear != sim.gear) {
            shiftHandTimer = 0.92f
        }
        lastObservedGear = sim.gear
        if (shiftHandTimer > 0f) {
            shiftHandTimer = (shiftHandTimer - dtCab).coerceAtLeast(0f)
        }

        val softEm = if (isDark) 0.24f else 0.18f

        // ------------------------------------------------------------------
        // 1. CONTOURED DASH PAD & FASCIA BASE
        //    When Raymundo mod is active: seamless cream (#F6ECD4) & glossy candy-red (#C81016)
        //    molding so every cropped real piece bonds as ONE custom cockpit matching Sheet 2!
        // ------------------------------------------------------------------
        if (useRaymundoMod) {
            drawCabMesh(
                gtCabinMesh.dashPadMesh,
                0f, dashTopY + 0.015f, dashFrontZ + 0.19f,
                1.0f, 0.90f, 0.95f,
                r = 0.72f, g = 0.05f, b = 0.07f,
                em = softEm + 0.08f
            )
            // Full candy-red molded lower fascia backing behind all Raymundo pieces
            drawCabMesh(
                unitBoxMesh,
                0f, dashTopY - 0.15f, dashFrontZ - 0.004f,
                1.94f, 0.34f, 0.026f,
                r = 0.78f, g = 0.06f, b = 0.08f,
                em = softEm + 0.06f
            )
            // Crisp glossy crimson & brushed-chrome lip molding spanning top/bottom fascia
            drawCabMesh(
                unitBoxMesh,
                0f, dashTopY + 0.016f, dashFrontZ - 0.018f,
                1.92f, 0.022f, 0.016f,
                r = 0.86f, g = 0.08f, b = 0.11f, em = softEm + 0.10f
            )
            drawCabMesh(
                unitBoxMesh,
                0f, dashTopY - 0.315f, dashFrontZ - 0.016f,
                1.90f, 0.016f, 0.018f,
                r = chrR, g = chrG, b = chrB, em = 0.28f
            )
        } else {
            drawCabMesh(
                gtCabinMesh.dashPadMesh,
                0f, dashTopY + 0.015f, dashFrontZ + 0.19f,
                1.0f, 0.90f, 0.95f,
                texId = gtCockpitArt.leatherTex,
                em = softEm
            )
            // Rich lacquered mahogany woodgrain fascia trim band & brushed chrome molding
            drawCabMesh(
                unitBoxMesh,
                0f, dashTopY - 0.042f, dashFrontZ - 0.008f,
                1.90f, 0.082f, 0.024f,
                texId = gtCockpitArt.woodTex,
                em = softEm + 0.04f
            )
            drawCabMesh(
                unitBoxMesh,
                0f, dashTopY - 0.085f, dashFrontZ - 0.016f,
                1.88f, 0.014f, 0.016f,
                r = chrR, g = chrG, b = chrB, em = 0.26f
            )
            // Subtle recessed brushed-chrome AC louver vents
            for (vx in floatArrayOf(-0.80f, -0.34f, 0.08f, 0.88f)) {
                drawCabMesh(gtCabinMesh.cylinderZMesh, vx, dashTopY - 0.042f, dashFrontZ - 0.020f, 0.068f, 0.068f, 0.018f, r = 0.09f, g = 0.10f, b = 0.13f, em = 0.10f)
                drawCabMesh(gtCabinMesh.ringBezelMesh, vx, dashTopY - 0.042f, dashFrontZ - 0.026f, 0.072f, 0.072f, 0.04f, r = chrR, g = chrG, b = chrB, em = 0.26f)
            }
        }
        // Rectangular brushed louver defrost vents along dash brow base
        cabDecal(gtCockpitArt.airVentTex, -0.50f, dashTopY + 0.056f, dashFrontZ + 0.27f, 0.34f, 0.065f, em = softEm, rxDeg = -84f, ryDeg = 180f)
        cabDecal(gtCockpitArt.airVentTex, 0.02f, dashTopY + 0.056f, dashFrontZ + 0.27f, 0.28f, 0.065f, em = softEm, rxDeg = -84f, ryDeg = 180f)

        // ------------------------------------------------------------------
        // 2. RECESSED CHROME-BEZELED HD ANALOG INSTRUMENT CLUSTER
        // ------------------------------------------------------------------
        val clusterY = dashTopY + 0.056f
        val clusterZ = dashFrontZ + 0.005f
        val clusterW = if (useRaymundoMod) 0.50f else 0.56f
        val clusterH = 0.14f
        val speedNorm = (kotlin.math.abs(sim.speedMs) * 3.6f / (spec.maxSpeedKmh.coerceAtLeast(80))).coerceIn(0f, 1f)
        val lowFuel = sim.fuelRatio < 0.25f

        drawCabMesh(unitBoxMesh, swX, clusterY, clusterZ + 0.014f, clusterW + 0.04f, clusterH + 0.025f, 0.028f, r = 0.07f, g = 0.08f, b = 0.11f, em = 0.12f, rxDeg = -10f)
        cabDecal(gtCockpitArt.clusterTex, swX, clusterY + 0.001f, clusterZ - 0.003f, clusterW, clusterH, em = if (lightsBright) 0.86f else 0.58f, rxDeg = -10f)

        val dialDefs = listOf(
            Triple(swX + (0.5f - 0.219f) * clusterW, 0.052f, speedNorm),                     // Velocímetro
            Triple(swX + (0.5f - 0.484f) * clusterW, 0.052f, sim.rpmRatio.coerceIn(0f, 1f)), // Tacómetro
            Triple(swX + (0.5f - 0.723f) * clusterW, 0.037f, 0.78f),                         // Air PSI
            Triple(swX + (0.5f - 0.881f) * clusterW, 0.037f, sim.fuelRatio.coerceIn(0f, 1f)) // Diésel
        )
        for ((_, d) in dialDefs.withIndex()) {
            val dx = d.first; val dr = d.second; val valNorm = d.third
            // Smooth 28-segment brushed-chrome circular gauge bezel (PBR metallic!)
            drawCabMesh(gtCabinMesh.ringBezelMesh, dx, clusterY + 0.001f, clusterZ - 0.008f, dr * 2.04f, dr * 2.04f, 0.12f, r = chrR, g = chrG, b = chrB, em = 0.30f, rxDeg = -10f, rough = 0.14f, metal = 0.94f)
            // Live rotating red needle + chrome center pin
            val needleAngle = 128f - valNorm * 256f
            drawCabMesh(unitBoxMesh, dx, clusterY + 0.001f, clusterZ - 0.011f, dr * 0.11f, dr * 1.15f, 0.005f, r = 0.98f, g = 0.22f, b = 0.14f, em = 0.95f, rxDeg = -10f, rzDeg = needleAngle)
            drawCabMesh(gtCabinMesh.cylinderZMesh, dx, clusterY + 0.001f, clusterZ - 0.014f, dr * 0.24f, dr * 0.24f, 0.008f, r = chrR, g = chrG, b = chrB, em = 0.38f, rxDeg = -10f, rough = 0.14f, metal = 0.94f)
        }
        // Subtle anti-reflective curved glass sheen across instrument cluster
        drawCabMesh(unitBoxMesh, swX, clusterY + 0.001f, clusterZ - 0.015f, clusterW + 0.01f, clusterH, 0.004f, r = 0.80f, g = 0.92f, b = 1.0f, em = 0.08f, alpha = 0.09f, rxDeg = -10f, rough = 0.06f, metal = 0.22f)
        // Subtle status tell-tale indicators
        if ((sim.leftSignal || sim.hazardsOn) && sim.signalBlinkOn) {
            drawCabMesh(gtCabinMesh.cylinderZMesh, swX + 0.20f, clusterY + 0.056f, clusterZ - 0.010f, 0.018f, 0.018f, 0.008f, r = 0.18f, g = 0.98f, b = 0.45f, em = 1.0f)
        }
        if ((sim.rightSignal || sim.hazardsOn) && sim.signalBlinkOn) {
            drawCabMesh(gtCabinMesh.cylinderZMesh, swX - 0.20f, clusterY + 0.056f, clusterZ - 0.010f, 0.018f, 0.018f, 0.008f, r = 0.18f, g = 0.98f, b = 0.45f, em = 1.0f)
        }
        if (lightsBright) {
            drawCabMesh(gtCabinMesh.cylinderZMesh, swX + 0.07f, clusterY + 0.056f, clusterZ - 0.010f, 0.016f, 0.016f, 0.008f, r = 0.25f, g = 0.78f, b = 1.0f, em = 1.0f)
        }
        if (lowFuel || sim.doorAnim > 0.15f) {
            drawCabMesh(gtCabinMesh.cylinderZMesh, swX - 0.06f, clusterY + 0.056f, clusterZ - 0.010f, 0.016f, 0.016f, 0.008f, r = 1.0f, g = 0.24f, b = 0.16f, em = 1.0f)
        }

        if (useRaymundoMod) {
            // Exact Sheet 2 full-width dashboard layout (left-to-right, native aspect ratios):
            // [pillar_left] [cluster_bezel] [switch_panel] [dash_guatemala] [wing_bendiga]
            // [lower_left]                  [vent_bezel]   [glovebox_red]   [door_right]
            //                               [plate_raym]                    [control_pod]
            cabDecal(
                gtCockpitArt.modClusterBezelTex,
                swX, clusterY - 0.045f, clusterZ - 0.017f,
                0.68f, 0.315f,
                em = if (lightsBright) 0.48f else 0.30f,
                rxDeg = -10f
            )
            // Real 8-button chrome switch bank immediately right of cluster bezel (232x190 = 1.22:1)
            cabDecal(
                gtCockpitArt.modSwitchPanelTex,
                0.06f, dashTopY - 0.022f, dashFrontZ - 0.024f,
                0.22f, 0.18f,
                em = if (lightsBright) 0.64f else 0.36f
            )
            // Lower center vent bezel (340x93 = 3.66:1) stacked over RAYMUNDO plate (365x111 = 3.29:1)
            cabDecal(
                gtCockpitArt.modDashVentBezelTex,
                0.06f, dashTopY - 0.165f, dashFrontZ - 0.024f,
                0.31f, 0.085f,
                em = if (lightsBright) 0.44f else 0.26f
            )
            cabDecal(
                gtCockpitArt.modPlateRaymundoTex,
                0.06f, dashTopY - 0.262f, dashFrontZ - 0.024f,
                0.31f, 0.094f,
                em = if (lightsBright) 0.46f else 0.28f
            )
            // Passenger upper fascia GUATEMALA (392x220 = 1.78:1) + red glovebox directly beneath (335x111 = 3.02:1)
            cabDecal(
                gtCockpitArt.modDashGuatemalaTex,
                -0.31f, dashTopY - 0.018f, dashFrontZ - 0.024f,
                0.50f, 0.28f,
                em = if (lightsBright) 0.46f else 0.28f
            )
            cabDecal(
                gtCockpitArt.modGloveboxRedTex,
                -0.31f, dashTopY - 0.225f, dashFrontZ - 0.024f,
                0.44f, 0.146f,
                em = if (lightsBright) 0.36f else 0.22f
            )
            // Far-right passenger column: Bendiga upper (248x244), door_right lower (237x227), control_pod corner (218x234)
            cabDecal(
                gtCockpitArt.modWingBendigaTex,
                -0.71f, dashTopY - 0.005f, dashFrontZ - 0.016f,
                0.27f, 0.265f,
                em = if (lightsBright) 0.46f else 0.28f,
                ryDeg = 160f
            )
            cabDecal(
                gtCockpitArt.modDoorRightTex,
                -0.71f, dashTopY - 0.260f, dashFrontZ - 0.012f,
                0.26f, 0.250f,
                em = if (lightsBright) 0.42f else 0.24f,
                ryDeg = 160f
            )
            cabDecal(
                gtCockpitArt.modControlPodTex,
                -0.90f, dashTopY - 0.22f, dashFrontZ + 0.06f,
                0.21f, 0.226f,
                em = if (lightsBright) 0.44f else 0.26f,
                ryDeg = 132f
            )
            // Far-left driver column flush beside cluster bezel: pillar_left (114x235) above lower_left_trim (83x305)
            cabDecal(
                gtCockpitArt.modPillarLeftTex,
                0.945f, dashTopY + 0.025f, dashFrontZ - 0.018f,
                0.145f, 0.30f,
                em = if (lightsBright) 0.46f else 0.26f,
                ryDeg = 168f
            )
            cabDecal(
                gtCockpitArt.modLowerLeftTrimTex,
                0.955f, dashTopY - 0.285f, dashFrontZ - 0.016f,
                0.092f, 0.34f,
                em = if (lightsBright) 0.42f else 0.24f,
                ryDeg = 168f
            )
            // Lower driver dash flame swoosh (274x116 = 2.36:1) + passenger top-shelf RAYMUNDO plate
            cabDecal(
                gtCockpitArt.modPanelSwooshTex,
                0.68f, dashTopY - 0.255f, dashFrontZ - 0.024f,
                0.30f, 0.127f,
                em = if (lightsBright) 0.36f else 0.22f
            )
            cabDecal(
                gtCockpitArt.modPlateRaymundoTex,
                -0.46f, dashTopY + 0.068f, dashFrontZ + 0.14f,
                0.38f, 0.115f,
                em = if (lightsBright) 0.42f else 0.26f,
                rxDeg = -84f, ryDeg = 180f
            )
            cabDecal(
                gtCockpitArt.modPanelSwooshTex,
                0.84f, dashTopY + 0.066f, dashFrontZ + 0.18f,
                0.28f, 0.118f,
                em = if (lightsBright) 0.36f else 0.22f,
                rxDeg = -84f, ryDeg = 180f
            )
        } else {
            // Compact toggle switches bank (driver's left)
            val swColors = arrayOf(
                floatArrayOf(0.28f, 0.78f, 1.0f),
                floatArrayOf(1.0f, 0.76f, 0.18f),
                floatArrayOf(0.98f, 0.26f, 0.22f),
                floatArrayOf(0.22f, 0.92f, 0.56f)
            )
            for (si in swColors.indices) {
                val sx = swX + 0.34f + si * 0.036f
                val sc = swColors[si]
                drawCabMesh(unitBoxMesh, sx, dashTopY - 0.042f, dashFrontZ - 0.022f, 0.022f, 0.042f, 0.016f, r = 0.12f, g = 0.14f, b = 0.18f, em = 0.10f)
                drawCabMesh(unitBoxMesh, sx, dashTopY - 0.030f, dashFrontZ - 0.030f, 0.013f, 0.012f, 0.008f, r = sc[0], g = sc[1], b = sc[2], em = if (lightsBright) 0.92f else 0.52f)
                drawCabMesh(gtCabinMesh.cylinderZMesh, sx, dashTopY - 0.050f, dashFrontZ - 0.032f, 0.010f, 0.010f, 0.020f, r = chrR, g = chrG, b = chrB, em = 0.25f)
            }
        }

        // ------------------------------------------------------------------
        // 3. SMOOTH 36-SEGMENT TORUS MAHOGANY & CHROME STEERING WHEEL
        //    (Original GLB Steering_Wheel node is cleanly hidden in COCKPIT mode!)
        // ------------------------------------------------------------------
        // Tapered steering column shroud + LIVE articulated chrome turn-signal & wiper stalks
        val sigStalkTilt = when {
            sim.leftSignal -> 16f
            sim.rightSignal -> -16f
            else -> 0f
        }
        val wiperStalkTilt = if (sim.wipersOn) 14f else 0f
        drawCabMesh(gtCabinMesh.cylinderZMesh, swX, swY - 0.055f, swZ + 0.085f, 0.088f, 0.088f, 0.22f, r = 0.11f, g = 0.13f, b = 0.16f, em = 0.12f, rxDeg = wheelTilt, rough = 0.62f)
        drawCabMesh(gtCabinMesh.cylinderYMesh, swX + 0.11f, swY - 0.01f, swZ + 0.05f, 0.016f, 0.13f, 0.016f, r = chrR, g = chrG, b = chrB, em = 0.26f, rzDeg = 76f + sigStalkTilt, rough = 0.16f, metal = 0.92f)
        drawCabMesh(gtCabinMesh.cylinderYMesh, swX - 0.11f, swY - 0.01f, swZ + 0.05f, 0.016f, 0.13f, 0.016f, r = chrR, g = chrG, b = chrB, em = 0.26f, rzDeg = -76f - wiperStalkTilt, rough = 0.16f, metal = 0.92f)

        // Subtle tinted windshield top anti-glare strip + animated twin 3D windshield wipers!
        val wsBaseZ = dashFrontZ + 0.42f
        val wsBaseY = dashTopY + 0.04f
        val wiperActiveNow = sim.wipersOn || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM
        val wiperSweepDeg = if (wiperActiveNow) {
            val cycle = (frameTimeSec * 2.2f) % 2.0f
            val s = if (cycle < 1.0f) sin(cycle * 3.1415927f) else 0f
            s * 54f - 18f
        } else -18f
        for (wPivotX in floatArrayOf(-0.34f, 0.42f)) {
            val wRad = wiperSweepDeg * VecMath.DEG_TO_RAD
            val bladeLen = 0.56f
            val bx = wPivotX + sin(wRad) * (bladeLen * 0.46f)
            val by = wsBaseY + cos(wRad) * (bladeLen * 0.46f)
            drawCabMesh(gtCabinMesh.cylinderZMesh, wPivotX, wsBaseY, wsBaseZ, 0.036f, 0.036f, 0.035f, r = 0.10f, g = 0.11f, b = 0.13f, em = 0.10f, rough = 0.72f)
            drawCabMesh(unitBoxMesh, bx, by, wsBaseZ, 0.018f, bladeLen, 0.014f, r = 0.09f, g = 0.10f, b = 0.12f, em = 0.10f, rxDeg = -18f, rzDeg = -wiperSweepDeg, rough = 0.74f)
            drawCabMesh(unitBoxMesh, bx, by, wsBaseZ - 0.008f, 0.012f, bladeLen * 0.94f, 0.008f, r = 0.16f, g = 0.18f, b = 0.22f, em = 0.10f, rxDeg = -18f, rzDeg = -wiperSweepDeg, rough = 0.85f)
        }
        // Subtle smoked-glass upper windshield sun-tint visor band
        drawCabMesh(unitBoxMesh, 0f, headerY - 0.045f, wsBaseZ - 0.08f, 1.92f, 0.11f, 0.010f, r = 0.08f, g = 0.18f, b = 0.26f, em = 0.06f, alpha = 0.26f, rxDeg = -16f, rough = 0.08f, metal = 0.24f)

        // Brushed-chrome A-pillar vertical driver/entry grab handles + exterior mirror bracket housings
        for (pSide in floatArrayOf(-1f, 1f)) {
            drawCabMesh(gtCabinMesh.cylinderYMesh, pSide * 0.97f, dashTopY + 0.38f, dashFrontZ + 0.18f, 0.026f, 0.56f, 0.026f, r = chrR, g = chrG, b = chrB, em = 0.24f, rxDeg = -14f, rough = 0.14f, metal = 0.94f)
            // Exterior coach mirror arm & glossy housing visible through windshield flanks
            drawCabMesh(gtCabinMesh.cylinderYMesh, pSide * 1.18f, dashTopY + 0.36f, dashFrontZ + 0.36f, 0.024f, 0.36f, 0.024f, r = 0.10f, g = 0.12f, b = 0.15f, em = 0.10f, rzDeg = pSide * 68f, rough = 0.36f, metal = 0.65f)
            drawCabMesh(unitBoxMesh, pSide * 1.32f, dashTopY + 0.28f, dashFrontZ + 0.36f, 0.08f, 0.34f, 0.14f, r = 0.10f, g = 0.12f, b = 0.16f, em = 0.10f, rough = 0.28f, metal = 0.45f)
            drawCabMesh(unitBoxMesh, pSide * 1.32f, dashTopY + 0.28f, dashFrontZ + 0.285f, 0.066f, 0.30f, 0.010f, r = 0.48f, g = 0.64f, b = 0.76f, em = 0.22f, rough = 0.06f, metal = 0.92f)
        }

        // Smooth curved steering wheel torus rim (pebbled black leather for Raymundo Sheet 2, woodgrain otherwise)
        drawWheelMesh(
            gtCabinMesh.steeringTorusMesh, 0f, 0f, 0f, 1f, 1f, 1f,
            texId = when {
                useRaymundoMod -> gtCockpitArt.modBlackLeatherRimTex
                isGt -> gtCockpitArt.woodTex
                else -> gtCockpitArt.leatherTex
            },
            em = if (useRaymundoMod) softEm + 0.02f else softEm + 0.06f
        )
        if (!useRaymundoMod) {
            drawWheelMesh(gtCabinMesh.cylinderYMesh, 0f, 0.245f, 0f, 0.044f, 0.042f, 0.044f, r = 0.96f, g = 0.72f, b = 0.14f, em = 0.35f, rzDeg = 90f)
        }
        for (spDeg in floatArrayOf(0f, 180f, 270f)) {
            val a = spDeg * VecMath.DEG_TO_RAD
            drawWheelMesh(
                unitBoxMesh,
                cos(a) * 0.125f, sin(a) * 0.125f, 0.008f,
                0.20f, 0.036f, 0.015f,
                r = chrR, g = chrG, b = chrB, em = 0.32f, rzDeg = spDeg
            )
        }
        drawWheelMesh(gtCabinMesh.steeringHubMesh, 0f, 0f, -0.008f, 1f, 1f, 1f, r = 0.11f, g = 0.13f, b = 0.16f, em = 0.14f)
        drawWheelMesh(gtCabinMesh.ringBezelMesh, 0f, 0f, -0.030f, 0.134f, 0.134f, 0.08f, r = chrR, g = chrG, b = chrB, em = 0.32f)
        if (useRaymundoMod) {
            drawWheelMesh(
                cQuad, 0f, 0f, -0.038f, 0.106f, 0.106f, 1f,
                texId = gtCockpitArt.modWheelEmblemRTex,
                em = if (lightsBright) 0.48f else 0.34f,
                ryDeg = 180f
            )
        } else {
            drawWheelMesh(gtCabinMesh.cylinderZMesh, 0f, 0f, -0.032f, 0.072f, 0.072f, 0.012f, r = trimR, g = trimG, b = trimB, em = 0.42f)
        }

        // Chrome ignition key & swaying leather fob on steering column right side
        val keySway = sim.steerVisual * 10f + sin(frameTimeSec * 3.1f) * 2.5f
        drawCabMesh(gtCabinMesh.cylinderZMesh, swX - 0.065f, swY - 0.065f, swZ + 0.055f, 0.026f, 0.026f, 0.022f, r = chrR, g = chrG, b = chrB, em = 0.28f)
        drawCabMesh(unitBoxMesh, swX - 0.080f, swY - 0.072f, swZ + 0.045f, 0.028f, 0.018f, 0.006f, r = 0.12f, g = 0.13f, b = 0.15f, em = 0.14f, rzDeg = keySway)
        drawCabMesh(gtCabinMesh.sphereMesh, swX - 0.092f, swY - 0.105f, swZ + 0.045f, 0.022f, 0.036f, 0.010f, r = 0.48f, g = 0.20f, b = 0.10f, em = 0.16f, rzDeg = keySway)

        // Animated stainless footwell pedals (clutch, brake, accelerator) with linkage arms & ribbed pads
        val brkDepress = sim.controls.brake.coerceIn(0f, 1f) * 0.055f
        val thrDepress = sim.controls.throttle.coerceIn(0f, 1f) * 0.055f
        val brkRx = -32f + brkDepress * 240f
        val thrRx = -30f + thrDepress * 240f
        // Steel pedal hanger arms connecting down into firewall
        drawCabMesh(gtCabinMesh.cylinderYMesh, swX + 0.15f, 1.07f, 3.49f, 0.016f, 0.24f, 0.016f, r = 0.26f, g = 0.29f, b = 0.34f, em = 0.10f, rxDeg = -18f, rough = 0.32f, metal = 0.85f)
        drawCabMesh(gtCabinMesh.cylinderYMesh, swX + 0.02f, 1.07f, 3.49f + brkDepress * 0.4f, 0.016f, 0.24f, 0.016f, r = 0.26f, g = 0.29f, b = 0.34f, em = 0.10f, rxDeg = -18f + brkDepress * 120f, rough = 0.32f, metal = 0.85f)
        drawCabMesh(gtCabinMesh.cylinderYMesh, swX - 0.11f, 1.07f, 3.49f + thrDepress * 0.4f, 0.014f, 0.24f, 0.014f, r = 0.26f, g = 0.29f, b = 0.34f, em = 0.10f, rxDeg = -18f + thrDepress * 120f, rough = 0.32f, metal = 0.85f)
        drawCabMesh(unitBoxMesh, swX + 0.15f, 0.96f, 3.44f, 0.058f, 0.092f, 0.014f, r = 0.62f, g = 0.66f, b = 0.72f, em = 0.14f, rxDeg = -32f, rough = 0.76f)
        drawCabMesh(unitBoxMesh, swX + 0.02f, 0.96f - brkDepress * 0.35f, 3.44f + brkDepress, 0.072f, 0.096f, 0.016f, r = 0.68f, g = 0.72f, b = 0.78f, em = 0.16f, rxDeg = brkRx, rough = 0.76f)
        drawCabMesh(unitBoxMesh, swX - 0.11f, 0.96f - thrDepress * 0.35f, 3.44f + thrDepress, 0.046f, 0.125f, 0.014f, r = 0.68f, g = 0.72f, b = 0.78f, em = 0.16f, rxDeg = thrRx, rough = 0.76f)
        if (useRaymundoMod) {
            cabDecal(gtCockpitArt.modPedalPadTex, swX + 0.15f, 0.96f, 3.428f, 0.068f, 0.098f, em = softEm + 0.12f, rxDeg = -32f)
            cabDecal(gtCockpitArt.modPedalPadTex, swX + 0.02f, 0.96f - brkDepress * 0.35f, 3.426f + brkDepress, 0.080f, 0.104f, em = softEm + 0.12f, rxDeg = brkRx)
            cabDecal(gtCockpitArt.modPedalPadTex, swX - 0.11f, 0.96f - thrDepress * 0.35f, 3.428f + thrDepress, 0.058f, 0.132f, em = softEm + 0.12f, rxDeg = thrRx)
        }

        // ------------------------------------------------------------------
        // 4. CHROME GEAR SHIFTER ("PALANCA"), AIR BRAKES, GPS, FARE & MUG
        // ------------------------------------------------------------------
        val shiftTiltZ = when (sim.gear) {
            com.example.data.model.Gear.R -> -13f
            com.example.data.model.Gear.G1 -> 11f
            com.example.data.model.Gear.G2 -> 9f
            com.example.data.model.Gear.G3 -> 0f
            com.example.data.model.Gear.G4 -> -4f
            com.example.data.model.Gear.G5, com.example.data.model.Gear.D -> -9f
            com.example.data.model.Gear.N -> 0f
        }
        val shiftTiltX = when (sim.gear) {
            com.example.data.model.Gear.G1, com.example.data.model.Gear.G3, com.example.data.model.Gear.G5, com.example.data.model.Gear.D -> 9f
            com.example.data.model.Gear.G2, com.example.data.model.Gear.G4, com.example.data.model.Gear.R -> -9f
            com.example.data.model.Gear.N -> 0f
        }
        // Real pleated stitched black leather shift boot with cream/red base (Sheet 2) or standard cone
        if (useRaymundoMod) {
            cabDecal(
                gtCockpitArt.modShifterBootTex,
                0.16f, 1.15f, swZ - 0.05f,
                0.28f, 0.265f,
                em = if (lightsBright) 0.38f else 0.22f,
                rxDeg = -18f
            )
        } else {
            drawCabMesh(gtCabinMesh.coneYMesh, 0.16f, 1.06f, swZ - 0.04f, 0.14f, 0.10f, 0.14f, r = 0.08f, g = 0.09f, b = 0.11f, em = 0.10f)
        }
        drawCabMesh(gtCabinMesh.cylinderYMesh, 0.16f, 1.32f, swZ - 0.04f, 0.022f, 0.48f, 0.022f, r = chrR, g = chrG, b = chrB, em = 0.30f, rxDeg = shiftTiltX, rzDeg = shiftTiltZ)
        val knobX = 0.16f - sin(shiftTiltZ * VecMath.DEG_TO_RAD) * 0.25f
        val knobY = 1.56f
        val knobZ = swZ - 0.04f + sin(shiftTiltX * VecMath.DEG_TO_RAD) * 0.24f
        drawCabMesh(gtCabinMesh.sphereMesh, knobX, knobY, knobZ, 0.068f, 0.068f, 0.068f, r = 0.86f, g = 0.10f, b = 0.14f, em = 0.22f)

        // Yellow & Red air brake valve knobs mounted cleanly beside vent bezel (clear of Raymundo dash pieces)
        val airValveY = if (useRaymundoMod) dashTopY - 0.195f else dashTopY - 0.045f
        val airValveX = if (useRaymundoMod) 0.30f else 0.07f
        val airValveRedX = if (useRaymundoMod) 0.24f else -0.01f
        drawCabMesh(unitBoxMesh, airValveX, airValveY, dashFrontZ - 0.032f, 0.042f, 0.042f, 0.028f, r = 0.98f, g = 0.80f, b = 0.08f, em = 0.28f, rzDeg = 45f)
        drawCabMesh(gtCabinMesh.cylinderZMesh, airValveRedX, airValveY, dashFrontZ - 0.032f, 0.046f, 0.046f, 0.028f, r = 0.88f, g = 0.14f, b = 0.14f, em = 0.28f)

        // Slim angled GPS Navigation Tablet on dashboard center-right (CA-1 GT map)
        drawCabMesh(unitBoxMesh, -0.18f, dashTopY + 0.085f, dashFrontZ + 0.09f, 0.28f, 0.165f, 0.018f, r = 0.07f, g = 0.08f, b = 0.11f, em = 0.12f, ryDeg = -18f)
        cabDecal(gtCockpitArt.gpsTex, -0.184f, dashTopY + 0.085f, dashFrontZ + 0.078f, 0.258f, 0.144f, em = if (lightsBright) 0.84f else 0.68f, ryDeg = 162f)

        // Passenger-side Digital Fare-Box & Company Crest Plaque
        if (useRaymundoMod) {
            drawCabMesh(unitBoxMesh, -0.78f, dashTopY + 0.11f, dashFrontZ + 0.09f, 0.24f, 0.11f, 0.11f, r = 0.10f, g = 0.12f, b = 0.15f, em = 0.12f)
            cabDecal(gtCockpitArt.fareTex, -0.78f, dashTopY + 0.115f, dashFrontZ + 0.032f, 0.215f, 0.068f, em = 0.82f)
        } else {
            drawCabMesh(unitBoxMesh, -0.68f, dashTopY + 0.04f, dashFrontZ + 0.06f, 0.24f, 0.12f, 0.12f, r = 0.10f, g = 0.12f, b = 0.15f, em = 0.12f)
            cabDecal(gtCockpitArt.fareTex, -0.68f, dashTopY + 0.045f, dashFrontZ - 0.004f, 0.215f, 0.072f, em = 0.82f)
            cabDecal(gtCockpitArt.plaqueTex, -0.42f, dashTopY - 0.042f, dashFrontZ - 0.022f, 0.18f, 0.086f, em = 0.38f)
        }

        if (isGt) {
            // Smooth cylindrical coffee mug sitting cleanly on flat dash shelf
            drawCabMesh(gtCabinMesh.cylinderYMesh, -0.02f, dashTopY + 0.095f, dashFrontZ + 0.18f, 0.074f, 0.105f, 0.074f, r = 0.78f, g = 0.08f, b = 0.10f, em = 0.18f)
            drawCabMesh(gtCabinMesh.cylinderYMesh, -0.02f, dashTopY + 0.150f, dashFrontZ + 0.18f, 0.078f, 0.016f, 0.078f, r = if (useRaymundoMod) 0.62f else 0.92f, g = if (useRaymundoMod) 0.04f else 0.93f, b = if (useRaymundoMod) 0.06f else 0.96f, em = 0.20f)

            // Miniature Guatemala flag pennant neatly tucked at center dash base (never blocks road!)
            drawCabMesh(gtCabinMesh.cylinderYMesh, 0.08f, dashTopY + 0.135f, dashFrontZ + 0.20f, 0.009f, 0.18f, 0.009f, r = 0.94f, g = 0.78f, b = 0.18f, em = 0.22f)
            drawCabMesh(unitBoxMesh, 0.052f, dashTopY + 0.195f, dashFrontZ + 0.20f, 0.026f, 0.058f, 0.006f, r = 0.24f, g = 0.66f, b = 0.94f, em = 0.22f)
            drawCabMesh(unitBoxMesh, 0.026f, dashTopY + 0.195f, dashFrontZ + 0.20f, 0.026f, 0.058f, 0.006f, r = 0.96f, g = 0.97f, b = 0.99f, em = 0.24f)
            drawCabMesh(unitBoxMesh, 0.000f, dashTopY + 0.195f, dashFrontZ + 0.20f, 0.026f, 0.058f, 0.006f, r = 0.24f, g = 0.66f, b = 0.94f, em = 0.22f)
        }

        // ------------------------------------------------------------------
        // 5. UNOBSTRUCTED UPPER HEADER: TYPICO VALANCE, VELVET CURTAINS,
        //    STEREO DECK, ROUND SPEAKERS, MIRROR, CROSS & COOLING FAN
        //    (Positioned cleanly ABOVE the y=2.16m windshield glass!)
        // ------------------------------------------------------------------
        // Overhead panoramic rear-view mirror + slim chrome mount stalk
        drawCabMesh(gtCabinMesh.cylinderYMesh, 0f, headerY - 0.06f, headerZ - 0.02f, 0.016f, 0.10f, 0.016f, r = 0.12f, g = 0.14f, b = 0.17f, em = 0.12f)
        drawCabMesh(unitBoxMesh, 0f, headerY - 0.135f, headerZ - 0.02f, 0.34f, 0.082f, 0.032f, r = 0.08f, g = 0.10f, b = 0.13f, em = 0.12f)
        drawCabMesh(unitBoxMesh, 0f, headerY - 0.135f, headerZ - 0.038f, 0.30f, 0.064f, 0.008f, r = 0.36f, g = 0.50f, b = 0.62f, em = 0.22f)

        if (isGt) {
            if (useRaymundoMod) {
                // Exact Sheet 2 top arch: [wing_conducido] [JBL RAYMUNDO JBL] [wing_tr]
                // Native ratios: header_jbl 1024x209 (4.90:1), wing_conducido 179x199 (0.90:1), wing_tr 201x212 (0.95:1)
                cabDecal(
                    gtCockpitArt.modHeaderJblTex,
                    0f, headerY + 0.072f, headerZ - 0.05f,
                    1.24f, 0.253f,
                    em = if (lightsBright) 0.66f else 0.38f,
                    rxDeg = 10f
                )
                cabDecal(
                    gtCockpitArt.modWingConducidoTex,
                    0.75f, headerY + 0.062f, headerZ - 0.02f,
                    0.23f, 0.256f,
                    em = if (lightsBright) 0.54f else 0.32f,
                    rxDeg = 8f, ryDeg = 166f
                )
                cabDecal(
                    gtCockpitArt.modWingTrTex,
                    -0.75f, headerY + 0.062f, headerZ - 0.02f,
                    0.24f, 0.253f,
                    em = if (lightsBright) 0.54f else 0.32f,
                    rxDeg = 8f, ryDeg = 194f
                )
                // Upper corner speaker panels & front red headliner soffit swoosh + ruby map domes
                cabDecal(
                    gtCockpitArt.modSpeakerPanelTex,
                    0.96f, headerY + 0.145f, headerZ - 0.14f,
                    0.21f, 0.20f,
                    em = if (lightsBright) 0.46f else 0.26f,
                    rxDeg = 8f, ryDeg = 148f
                )
                cabDecal(
                    gtCockpitArt.modSpeakerPanelTex,
                    -0.96f, headerY + 0.145f, headerZ - 0.14f,
                    0.21f, 0.20f,
                    em = if (lightsBright) 0.46f else 0.26f,
                    rxDeg = 8f, ryDeg = 212f
                )
                cabDecal(
                    gtCockpitArt.modPanelSwooshTex,
                    0f, 2.56f, 3.20f,
                    1.42f, 0.36f,
                    em = if (lightsBright) 0.40f else 0.24f,
                    rxDeg = 76f, ryDeg = 180f
                )
                for (dSide in floatArrayOf(-1f, 1f)) {
                    cabDecal(
                        gtCockpitArt.modLedDomeTex,
                        dSide * 0.62f, 2.56f, 3.16f,
                        0.22f, 0.22f,
                        em = if (lightsBright) 0.90f else 0.46f,
                        rxDeg = 78f, ryDeg = 180f
                    )
                }
            } else {
                // Overhead Marimba Stereo Deck tilted gently toward driver + subtle 7-band equalizer
                drawCabMesh(unitBoxMesh, 0f, headerY + 0.01f, headerZ - 0.02f, 0.42f, 0.095f, 0.11f, r = 0.08f, g = 0.09f, b = 0.12f, em = 0.14f, rxDeg = -14f)
                cabDecal(gtCockpitArt.radioTex, 0f, headerY + 0.008f, headerZ - 0.078f, 0.39f, 0.084f, em = 0.78f, rxDeg = -14f)
                for (bi in 0..6) {
                    val bx = -0.10f + bi * 0.033f
                    val beat = if (sim.isPlaying && sim.playerMode == PlayerMode.DRIVING) {
                        (0.28f + 0.72f * kotlin.math.abs(sin(frameTimeSec * (4.6f + bi * 0.85f) + bi * 0.7f)))
                    } else 0.16f
                    val barR = if (bi >= 5) 0.96f else if (bi >= 3) 0.95f else preset.glowR
                    val barG = if (bi >= 5) 0.28f else if (bi >= 3) 0.78f else preset.glowG
                    val barB = if (bi >= 5) 0.24f else if (bi >= 3) 0.16f else preset.glowB
                    drawCabMesh(unitBoxMesh, bx, headerY - 0.020f + beat * 0.014f, headerZ - 0.082f, 0.018f, 0.024f * beat, 0.005f, r = barR, g = barG, b = barB, em = 0.92f, rxDeg = -14f)
                }

                // Dual Round Perforated Brushed-Chrome Speakers flanking stereo
                for (spx in floatArrayOf(-0.54f, 0.54f)) {
                    drawCabMesh(gtCabinMesh.cylinderZMesh, spx, headerY + 0.01f, headerZ - 0.02f, 0.15f, 0.15f, 0.055f, r = 0.14f, g = 0.16f, b = 0.20f, em = 0.14f, rxDeg = -14f)
                    cabDecal(gtCockpitArt.speakerTex, spx, headerY + 0.008f, headerZ - 0.050f, 0.146f, 0.146f, em = softEm + 0.10f, rxDeg = -14f)
                }

                // Interior Blessing Header Banner cleanly above stereo along upper cream arch
                cabDecal(gtCockpitArt.headerTex, 0f, headerY + 0.105f, headerZ + 0.05f, 1.48f, 0.095f, em = if (lightsBright) 0.58f else 0.34f)
            }

            // Continuous scalloped típico fabric valance (replaced by clean cream/red arch on Raymundo mod)
            if (useRaymundoMod) {
                drawCabMesh(unitBoxMesh, 0f, headerY + 0.085f, headerZ + 0.04f, 1.98f, 0.28f, 0.04f, r = 0.72f, g = 0.05f, b = 0.07f, em = softEm + 0.06f)
                drawCabMesh(unitBoxMesh, 0f, headerY - 0.052f, headerZ + 0.03f, 1.98f, 0.024f, 0.045f, r = 0.86f, g = 0.08f, b = 0.11f, em = softEm + 0.08f)
            } else {
                drawCabMesh(
                    gtCabinMesh.valanceMesh,
                    0f, headerY - 0.055f, headerZ + 0.18f,
                    1.0f, 1.0f, 1.0f,
                    texId = gtCockpitArt.tipicoTex,
                    em = if (isDark) 0.32f else 0.22f
                )
            }

            // Smooth pleated burgundy velvet corner curtains tucked neatly outward in Raymundo mod
            val curtainX = if (useRaymundoMod) 1.035f else 0.98f
            val curtainZ = if (useRaymundoMod) 3.74f else 3.68f
            val curtainScale = if (useRaymundoMod) 0.80f else 1.0f
            for (side in floatArrayOf(-1f, 1f)) {
                drawCabMesh(
                    gtCabinMesh.curtainMesh,
                    side * curtainX, 1.84f, curtainZ,
                    curtainScale, curtainScale, curtainScale,
                    texId = gtCockpitArt.velvetTex,
                    em = softEm + 0.06f,
                    ryDeg = if (side > 0f) -22f else 22f
                )
                // Gold tie-back band around curtain pinch
                drawCabMesh(
                    gtCabinMesh.ringBezelMesh,
                    side * (curtainX - 0.01f), 1.75f, curtainZ - 0.01f,
                    0.18f * curtainScale, 0.048f, 0.16f * curtainScale,
                    r = 0.95f, g = 0.78f, b = 0.22f, em = 0.28f,
                    rxDeg = 90f
                )
            }

            // Driver's corner cooling fan (painted glossy candy red on Raymundo mod — zero white!)
            val fanX = 0.87f; val fanY = 2.09f; val fanZ = 3.62f
            val fanSpin = if (sim.isPlaying && sim.playerMode == PlayerMode.DRIVING) (frameTimeSec * 780f) % 360f else 18f
            val fanR = if (useRaymundoMod) 0.82f else chrR
            val fanG = if (useRaymundoMod) 0.06f else chrG
            val fanB = if (useRaymundoMod) 0.08f else chrB
            drawCabMesh(gtCabinMesh.cylinderYMesh, fanX, fanY + 0.09f, fanZ + 0.03f, 0.018f, 0.14f, 0.018f, r = fanR, g = fanG, b = fanB, em = 0.22f)
            drawCabMesh(gtCabinMesh.ringBezelMesh, fanX, fanY, fanZ, 0.185f, 0.185f, 0.24f, r = fanR, g = fanG, b = fanB, em = 0.26f, ryDeg = 18f)
            drawCabMesh(unitBoxMesh, fanX, fanY, fanZ - 0.008f, 0.155f, 0.022f, 0.008f, r = fanR, g = fanG, b = fanB, em = 0.26f, ryDeg = 18f, rzDeg = fanSpin)
            drawCabMesh(unitBoxMesh, fanX, fanY, fanZ - 0.008f, 0.022f, 0.155f, 0.008f, r = fanR, g = fanG, b = fanB, em = 0.26f, ryDeg = 18f, rzDeg = fanSpin)
            drawCabMesh(gtCabinMesh.sphereMesh, fanX, fanY, fanZ - 0.014f, 0.044f, 0.044f, 0.028f, r = if (useRaymundoMod) 0.50f else trimR, g = if (useRaymundoMod) 0.03f else trimG, b = if (useRaymundoMod) 0.04f else trimB, em = 0.28f)

            // Delicate swaying gold rosary & cross charm hanging below rear-view mirror
            val sway = sim.steerVisual * 20f + sin(frameTimeSec * 2.2f) * 3.0f
            val swayRad = sway * VecMath.DEG_TO_RAD
            drawCabMesh(gtCabinMesh.cylinderYMesh, sin(swayRad) * 0.055f, headerY - 0.22f, headerZ - 0.02f, 0.006f, 0.095f, 0.006f, r = 0.94f, g = 0.78f, b = 0.20f, em = 0.30f, rzDeg = sway)
            drawCabMesh(unitBoxMesh, sin(swayRad) * 0.115f, headerY - 0.275f, headerZ - 0.02f, 0.046f, 0.010f, 0.008f, r = 0.98f, g = 0.84f, b = 0.28f, em = 0.45f, rzDeg = sway)
            drawCabMesh(unitBoxMesh, sin(swayRad) * 0.115f, headerY - 0.282f, headerZ - 0.02f, 0.012f, 0.064f, 0.008f, r = 0.98f, g = 0.84f, b = 0.28f, em = 0.45f, rzDeg = sway)

            // Compact smoked-acrylic sun visors folded neatly flush above top header (zero road obstruction!)
            for (vSide in floatArrayOf(-1f, 1f)) {
                drawCabMesh(unitBoxMesh, vSide * 0.48f, headerY + 0.015f, headerZ + 0.11f, 0.50f, 0.016f, 0.14f, r = 0.08f, g = 0.12f, b = 0.16f, em = 0.08f, alpha = 0.78f, rxDeg = -22f)
                drawCabMesh(gtCabinMesh.cylinderYMesh, vSide * 0.72f, headerY + 0.03f, headerZ + 0.08f, 0.014f, 0.06f, 0.014f, r = chrR, g = chrG, b = chrB, em = 0.22f)
            }

            // CB handheld radio microphone with smooth 3D helical coiled cord tucked beside overhead stereo
            drawCabMesh(gtCabinMesh.coiledCordMesh, 0.26f, headerY - 0.02f, headerZ - 0.04f, 1.0f, 1.0f, 1.0f, r = 0.09f, g = 0.10f, b = 0.12f, em = 0.08f)
            drawCabMesh(unitBoxMesh, 0.26f, headerY - 0.19f, headerZ - 0.04f, 0.048f, 0.072f, 0.028f, r = 0.14f, g = 0.16f, b = 0.20f, em = 0.14f, rxDeg = -10f)
            drawCabMesh(unitBoxMesh, 0.26f, headerY - 0.185f, headerZ - 0.056f, 0.034f, 0.036f, 0.006f, r = chrR, g = chrG, b = chrB, em = 0.26f, rxDeg = -10f)

            // Overhead air-horn pull-cord & pull ring ("corneta de aire") — candy red on Raymundo mod!
            val hornPull = if (sim.controls.hornPressed) -0.045f else 0f
            drawCabMesh(gtCabinMesh.cylinderYMesh, 0.88f, headerY - 0.08f + hornPull * 0.5f, 3.22f, 0.010f, 0.19f - hornPull, 0.010f, r = 0.12f, g = 0.13f, b = 0.16f, em = 0.14f)
            drawCabMesh(gtCabinMesh.ringBezelMesh, 0.88f, headerY - 0.19f + hornPull, 3.22f, 0.068f, 0.068f, 0.14f, r = fanR, g = fanG, b = fanB, em = 0.30f)

            // Route Control Clipboard ("CONTROL DE RUTA • BOLETOS") hidden in all-red Raymundo mod to eliminate white paper
            if (!useRaymundoMod) {
                cabDecal(gtCockpitArt.clipboardTex, -0.44f, dashTopY + 0.068f, dashFrontZ + 0.15f, 0.19f, 0.23f, em = if (lightsBright) 0.34f else 0.20f, rxDeg = -76f, ryDeg = 166f)
            }

            // Brushed chrome cup-holder base ring around coffee mug + compact illuminated analog dash clock puck
            drawCabMesh(gtCabinMesh.ringBezelMesh, -0.02f, dashTopY + 0.054f, dashFrontZ + 0.18f, 0.090f, 0.090f, 0.16f, r = chrR, g = chrG, b = chrB, em = 0.28f, rxDeg = 90f)
            drawCabMesh(gtCabinMesh.cylinderZMesh, 0.86f, dashTopY + 0.055f, dashFrontZ + 0.02f, 0.054f, 0.054f, 0.020f, r = 0.08f, g = 0.10f, b = 0.14f, em = 0.14f, rxDeg = -10f)
            drawCabMesh(gtCabinMesh.ringBezelMesh, 0.86f, dashTopY + 0.055f, dashFrontZ + 0.008f, 0.056f, 0.056f, 0.14f, r = chrR, g = chrG, b = chrB, em = 0.32f, rxDeg = -10f)
            drawCabMesh(unitBoxMesh, 0.86f, dashTopY + 0.062f, dashFrontZ + 0.004f, 0.004f, 0.018f, 0.004f, r = 0.98f, g = 0.80f, b = 0.24f, em = 0.90f, rxDeg = -10f, rzDeg = -(sim.timeOfDay * 30f))

            // Heavy-duty driver floor mat (studded black rubber mod or ribbed mat) + diamond-plate stainless stepwell
            if (useRaymundoMod) {
                cabDecal(gtCockpitArt.modStuddedFloorTex, 0.42f, 0.790f, 3.04f, 0.56f, 0.74f, em = if (isDark) 0.16f else 0.09f, rxDeg = -90f, ryDeg = 180f)
            } else {
                cabDecal(gtCockpitArt.matTex, 0.52f, 0.79f, 3.04f, 0.58f, 0.54f, em = if (isDark) 0.14f else 0.08f, rxDeg = -90f, ryDeg = 180f)
            }
            cabDecal(gtCockpitArt.diamondPlateTex, -0.78f, 0.79f, 2.86f, 0.56f, 0.92f, em = if (isDark) 0.20f else 0.14f, rxDeg = -90f, ryDeg = 180f)

            // Subtle warm overhead ambient dome LED & footwell glow (no harsh neon blobs!)
            if (sim.settings.gtNeonEnabled) {
                val ledEm = if (lightsBright) 0.82f else 0.34f
                drawCabMesh(unitBoxMesh, 0f, headerY - 0.01f, headerZ + 0.06f, 1.82f, 0.012f, 0.014f, r = preset.glowR, g = preset.glowG, b = preset.glowB, em = ledEm, alpha = 0.88f)
                drawCabMesh(unitBoxMesh, 0f, dashTopY - 0.28f, dashFrontZ + 0.02f, 1.48f, 0.012f, 0.014f, r = preset.glowR, g = preset.glowG, b = preset.glowB, em = ledEm * 0.72f, alpha = 0.65f)
            }
        }

        // Shift-pattern cap (real 1-3-5 / 2-4-R mod cap or chrome ring) on top of billiard-ball shifter knob
        if (useRaymundoMod) {
            cabDecal(gtCockpitArt.modShifterCapTex, knobX, knobY + 0.032f, knobZ - 0.014f, 0.056f, 0.056f, em = 0.56f, rxDeg = -58f, ryDeg = 180f)
            drawCabMesh(gtCabinMesh.ringBezelMesh, knobX, knobY + 0.031f, knobZ - 0.012f, 0.058f, 0.058f, 0.12f, r = chrR, g = chrG, b = chrB, em = 0.34f, rxDeg = -58f)
        } else {
            drawCabMesh(gtCabinMesh.ringBezelMesh, knobX, knobY + 0.032f, knobZ, 0.036f, 0.036f, 0.18f, r = 0.98f, g = 0.94f, b = 0.82f, em = 0.48f, rxDeg = 90f)
        }

        // ------------------------------------------------------------------
        // 6. LUXURY DIAMOND-QUILTED SIDE PANELS, ARMREST & MODESTY BARRIER
        // ------------------------------------------------------------------
        if (isGt) {
            // Driver's left side wall + A-pillar & lower kick trim (Sheet 2) + brushed-chrome armrest
            if (useRaymundoMod) {
                // Solid lower candy-red left wall backing kept strictly below side window sill (y<=1.41m)
                drawCabMesh(unitBoxMesh, 1.074f, 1.11f, 3.10f, 0.016f, 0.60f, 1.04f, r = 0.72f, g = 0.05f, b = 0.07f, em = softEm)
                cabDecal(gtCockpitArt.modDiosTeBendigaTex, 1.015f, 2.34f, 3.52f, 0.34f, 0.186f, em = if (lightsBright) 0.44f else 0.26f, ryDeg = -104f)
                cabDecal(gtCockpitArt.modTrimStripeTex, 1.044f, 1.58f, 3.44f, 0.13f, 0.26f, em = softEm + 0.08f, ryDeg = -98f)
                cabDecal(gtCockpitArt.modPanelSwooshTex, 1.046f, 1.32f, 3.04f, 0.56f, 0.16f, em = softEm + 0.08f, ryDeg = -90f)
                cabDecal(gtCockpitArt.modCushionRedTex, 1.046f, 1.06f, 2.96f, 0.42f, 0.27f, em = softEm + 0.06f, ryDeg = -90f)
                cabDecal(gtCockpitArt.modSpeakerPanelTex, 1.046f, 1.10f, 2.68f, 0.22f, 0.21f, em = softEm + 0.06f, ryDeg = -90f)
                cabDecal(gtCockpitArt.modSpeakerGrilleTex, 1.046f, 0.96f, 3.32f, 0.18f, 0.165f, em = softEm + 0.06f, ryDeg = -90f)
            } else {
                cabDecal(gtCockpitArt.quiltedLeatherTex, 1.07f, 1.14f, 3.06f, 0.92f, 0.62f, em = if (isDark) 0.22f else 0.14f, ryDeg = -90f)
            }
            drawCabMesh(unitBoxMesh, 1.00f, 1.24f, 3.12f, 0.10f, 0.048f, 0.48f, r = if (useRaymundoMod) 0.72f else 0.16f, g = if (useRaymundoMod) 0.06f else 0.12f, b = if (useRaymundoMod) 0.08f else 0.14f, em = softEm)
            drawCabMesh(gtCabinMesh.cylinderZMesh, 0.96f, 1.26f, 3.12f, 0.020f, 0.020f, 0.42f, r = chrR, g = chrG, b = chrB, em = 0.26f)
            // Front door-side lower red wall (y<=1.41m) + upper brow & right-side Bendiga/door pieces (no mirrored left pillar!)
            if (useRaymundoMod) {
                drawCabMesh(unitBoxMesh, -1.074f, 1.11f, 3.24f, 0.016f, 0.60f, 0.68f, r = 0.72f, g = 0.05f, b = 0.07f, em = softEm)
                cabDecal(gtCockpitArt.modDiosTeBendigaTex, -1.015f, 2.34f, 3.52f, 0.34f, 0.186f, em = if (lightsBright) 0.44f else 0.26f, ryDeg = 104f)
                cabDecal(gtCockpitArt.modTrimStripeTex, -1.044f, 1.58f, 3.44f, 0.13f, 0.26f, em = softEm + 0.08f, ryDeg = 98f)
                cabDecal(gtCockpitArt.modPanelSwooshTex, -1.044f, 1.35f, 3.24f, 0.46f, 0.11f, em = softEm + 0.08f, ryDeg = 90f)
                cabDecal(gtCockpitArt.modDoorRightTex, -1.044f, 1.10f, 3.24f, 0.36f, 0.345f, em = if (lightsBright) 0.42f else 0.24f, ryDeg = 90f)
                cabDecal(gtCockpitArt.modSpeakerGrilleTex, -1.044f, 0.98f, 2.94f, 0.18f, 0.165f, em = softEm + 0.06f, ryDeg = 90f)
            } else {
                cabDecal(gtCockpitArt.quiltedLeatherTex, -1.07f, 1.14f, 3.30f, 0.56f, 0.62f, em = if (isDark) 0.22f else 0.14f, ryDeg = 90f)
            }
            drawCabMesh(gtCabinMesh.cylinderYMesh, -0.44f, 1.38f, 2.52f, 0.032f, 1.18f, 0.032f, r = chrR, g = chrG, b = chrB, em = 0.26f)
            drawCabMesh(gtCabinMesh.cylinderYMesh, -1.04f, 1.38f, 2.52f, 0.032f, 1.18f, 0.032f, r = chrR, g = chrG, b = chrB, em = 0.26f)
            if (useRaymundoMod) {
                drawCabMesh(unitBoxMesh, -0.74f, 1.16f, 2.52f, 0.58f, 0.52f, 0.035f, r = 0.72f, g = 0.05f, b = 0.07f, em = softEm)
                // DIOS TE BENDIGA plaque visible from both driver view (+Z) and passenger salon (-Z)
                cabDecal(gtCockpitArt.modDiosTeBendigaTex, -0.74f, 1.16f, 2.541f, 0.54f, 0.295f, em = if (lightsBright) 0.44f else 0.24f, ryDeg = 0f)
                cabDecal(gtCockpitArt.modDiosTeBendigaTex, -0.74f, 1.16f, 2.499f, 0.54f, 0.295f, em = if (lightsBright) 0.44f else 0.24f, ryDeg = 180f)
                drawCabMesh(unitBoxMesh, -0.74f, 1.44f, 2.52f, 0.58f, 0.08f, 0.042f, r = 0.78f, g = 0.07f, b = 0.09f, em = softEm)
            } else {
                drawCabMesh(unitBoxMesh, -0.74f, 1.16f, 2.52f, 0.58f, 0.52f, 0.035f, texId = gtCockpitArt.quiltedLeatherTex, em = softEm)
                drawCabMesh(unitBoxMesh, -0.74f, 1.44f, 2.52f, 0.58f, 0.08f, 0.042f, texId = gtCockpitArt.tipicoTex, em = softEm)
            }
            drawCabMesh(unitBoxMesh, -0.74f, 1.72f, 2.52f, 0.56f, 0.46f, 0.014f, r = 0.72f, g = 0.88f, b = 0.96f, em = 0.16f, alpha = 0.22f)
            drawCabMesh(gtCabinMesh.cylinderYMesh, -0.74f, 1.96f, 2.52f, 0.028f, 0.62f, 0.028f, r = chrR, g = chrG, b = chrB, em = 0.26f, rzDeg = 90f)
        }

        // ------------------------------------------------------------------
        // 7. ARTICULATED 3D DRIVER'S ARMS, UNIFORM SLEEVES, WRISTWATCH & HANDS
        //    Both sculpted hands grip the rotating mahogany steering wheel;
        //    the right hand smoothly reaches over to shift the red knob on gear changes!
        // ------------------------------------------------------------------
        val skinR = 0.82f; val skinG = 0.61f; val skinB = 0.46f
        val skinEm = if (isDark) 0.28f else 0.16f + (lightDir[1].coerceIn(0f, 1f) * 0.06f)
        val sleeveR = 0.08f; val sleeveG = 0.34f; val sleeveB = 0.44f
        val sleeveEm = if (isDark) 0.20f else 0.12f
        val breathRise = sin(frameTimeSec * 1.85f) * 0.0042f
        val vibY = sin(frameTimeSec * 2.2f) * 0.0022f + breathRise + sim.cobbleVib * 0.006f

        fun drawHandOnPoint(
            isLeft: Boolean,
            shX: Float, shY: Float, shZ: Float,
            gx: Float, gy: Float, gz: Float,
            tanX: Float, tanY: Float, tanZ: Float,
            radX: Float, radY: Float, radZ: Float,
            onShifter: Boolean = false
        ) {
            // Direction from shoulder to grip point
            val vx = gx - shX; val vy = gy - shY; val vz = gz - shZ
            val vLen = kotlin.math.sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.15f)
            val ux = vx / vLen; val uy = vy / vLen; val uz = vz / vLen

            // Subtle natural elbow flare slightly outward and lower
            val sideSign = if (isLeft) 1f else -1f
            val elbX = shX + vx * 0.34f + sideSign * 0.04f
            val elbY = shY + vy * 0.34f - 0.04f
            val elbZ = shZ + vz * 0.34f

            // Wrist rests cleanly behind the grip point toward driver
            val wrX = gx - ux * 0.068f
            val wrY = gy - uy * 0.068f
            val wrZ = gz - uz * 0.068f

            // Upper sleeve (shoulder -> elbow -> mid-forearm)
            val cuffX = elbX + (wrX - elbX) * 0.36f
            val cuffY = elbY + (wrY - elbY) * 0.36f
            val cuffZ = elbZ + (wrZ - elbZ) * 0.36f
            drawLimbSeg(shX, shY, shZ, elbX, elbY, elbZ, 0.098f, sleeveR, sleeveG, sleeveB, em = sleeveEm)
            drawCabMesh(gtCabinMesh.sphereMesh, elbX, elbY, elbZ, 0.098f, 0.098f, 0.098f, r = sleeveR, g = sleeveG, b = sleeveB, em = sleeveEm)
            drawLimbSeg(elbX, elbY, elbZ, cuffX, cuffY, cuffZ, 0.092f, sleeveR, sleeveG, sleeveB, em = sleeveEm)
            // Crisp white/gold rolled uniform cuff band
            val cuffEndX = elbX + (wrX - elbX) * 0.42f
            val cuffEndY = elbY + (wrY - elbY) * 0.42f
            val cuffEndZ = elbZ + (wrZ - elbZ) * 0.42f
            drawLimbSeg(cuffX, cuffY, cuffZ, cuffEndX, cuffEndY, cuffEndZ, 0.095f, 0.90f, 0.92f, 0.94f, em = skinEm + 0.04f)

            // Tapered warm-bronze forearm skin + rounded wrist joint
            drawLimbSeg(cuffEndX, cuffEndY, cuffEndZ, wrX, wrY, wrZ, 0.070f, skinR, skinG, skinB, em = skinEm)
            drawCabMesh(gtCabinMesh.sphereMesh, wrX, wrY, wrZ, 0.066f, 0.056f, 0.068f, r = skinR, g = skinG, b = skinB, em = skinEm)

            // Sleek chrome & sapphire wristwatch on driver's LEFT wrist
            if (isLeft) {
                val wx = wrX - ux * 0.040f
                val wy = wrY - uy * 0.040f
                val wz = wrZ - uz * 0.040f
                drawLimbSeg(wx - ux * 0.014f, wy - uy * 0.014f, wz - uz * 0.014f, wx + ux * 0.014f, wy + uy * 0.014f, wz + uz * 0.014f, 0.076f, 0.22f, 0.25f, 0.30f, em = 0.22f)
                drawCabMesh(gtCabinMesh.sphereMesh, wx, wy + 0.036f, wz - 0.008f, 0.038f, 0.014f, 0.038f, r = chrR, g = chrG, b = chrB, em = 0.38f)
                drawCabMesh(gtCabinMesh.sphereMesh, wx, wy + 0.040f, wz - 0.008f, 0.028f, 0.010f, 0.028f, r = 0.14f, g = 0.34f, b = 0.56f, em = 0.44f)
            }

            // Sculpted palm gripping rim or cupping shifter knob
            val palmX = wrX + ux * 0.040f
            val palmY = wrY + uy * 0.040f
            val palmZ = wrZ + uz * 0.040f
            drawCabMesh(gtCabinMesh.sphereMesh, palmX, palmY, palmZ, 0.076f, 0.046f, 0.080f, r = skinR, g = skinG, b = skinB, em = skinEm)

            // 4 articulated curved fingers wrapping around the rim (or cupping the red shift knob)
            val fingerOffsets = floatArrayOf(-0.024f, -0.008f, 0.008f, 0.024f)
            val fingerLengths = floatArrayOf(0.038f, 0.044f, 0.042f, 0.034f)
            for (fi in 0..3) {
                val fo = fingerOffsets[fi]
                val fl = fingerLengths[fi]
                val knX = gx + tanX * fo - ux * 0.020f + radX * 0.014f
                val knY = gy + tanY * fo - uy * 0.020f + radY * 0.014f
                val knZ = gz + tanZ * fo - uz * 0.020f + radZ * 0.014f
                val midX = gx + tanX * fo + radX * 0.020f + (if (onShifter) 0f else 0.008f * ux)
                val midY = gy + tanY * fo + radY * 0.020f + (if (onShifter) 0.016f else 0.008f * uy)
                val midZ = gz + tanZ * fo + radZ * 0.020f + (if (onShifter) 0.024f else 0.024f)
                val tipX = midX - (if (onShifter) 0.010f * sideSign else radX * 0.024f)
                val tipY = midY - (if (onShifter) 0.028f else radY * 0.024f)
                val tipZ = midZ + 0.018f
                val fDia = (0.0165f - fi * 0.0008f) * (fl / 0.040f).coerceIn(0.9f, 1.08f)
                drawCabMesh(gtCabinMesh.sphereMesh, knX, knY, knZ, fDia * 1.1f, fDia * 1.1f, fDia * 1.1f, r = skinR * 0.94f, g = skinG * 0.94f, b = skinB * 0.94f, em = skinEm)
                drawLimbSeg(knX, knY, knZ, midX, midY, midZ, fDia, skinR, skinG, skinB, em = skinEm)
                drawCabMesh(gtCabinMesh.sphereMesh, midX, midY, midZ, fDia, fDia, fDia, r = skinR * 0.96f, g = skinG * 0.96f, b = skinB * 0.96f, em = skinEm)
                drawLimbSeg(midX, midY, midZ, tipX, tipY, tipZ, fDia * 0.90f, skinR * 0.93f, skinG * 0.93f, skinB * 0.93f, em = skinEm)
                drawCabMesh(gtCabinMesh.sphereMesh, tipX, tipY, tipZ, fDia * 0.88f, fDia * 0.88f, fDia * 0.88f, r = skinR * 0.92f, g = skinG * 0.92f, b = skinB * 0.92f, em = skinEm)
            }

            // Opposable thumb wrapping along the inner edge of the wheel rim
            val thBaseX = palmX - radX * 0.024f + tanX * (if (onShifter) -0.026f else -0.010f)
            val thBaseY = palmY - radY * 0.024f + tanY * (if (onShifter) -0.010f else 0.005f)
            val thBaseZ = palmZ - radZ * 0.024f + 0.012f
            val thTipX = gx - radX * 0.030f + tanX * (if (onShifter) -0.034f else -0.022f)
            val thTipY = gy - radY * 0.030f + (if (onShifter) 0.006f else -0.006f)
            val thTipZ = gz + 0.018f
            drawLimbSeg(thBaseX, thBaseY, thBaseZ, thTipX, thTipY, thTipZ, 0.018f, skinR * 0.96f, skinG * 0.96f, skinB * 0.96f, em = skinEm)
            drawCabMesh(gtCabinMesh.sphereMesh, thTipX, thTipY, thTipZ, 0.017f, 0.017f, 0.017f, r = skinR * 0.93f, g = skinG * 0.93f, b = skinB * 0.93f, em = skinEm)
        }

        // Draw first-person sculpted driver arms ONLY in COCKPIT mode (PASSENGER & aisle views show the real rigged GLB driver!)
        if (sim.cameraMode == CameraMode.COCKPIT && !sim.inBusAisle) {
            // Left grip (10 o'clock from driver's view = +X side of wheel)
            val gLAng = 16f * VecMath.DEG_TO_RAD
            val gL = wheelLocalToCab(cos(gLAng) * 0.245f, sin(gLAng) * 0.245f, 0f)
            val tL = wheelLocalToCab(-sin(gLAng), cos(gLAng), 0f)
            val rL = wheelLocalToCab(cos(gLAng), sin(gLAng), 0f)
            drawHandOnPoint(
                isLeft = true,
                shX = swX + 0.28f, shY = swY - 0.14f + vibY, shZ = swZ - 0.66f,
                gx = gL[0], gy = gL[1] + vibY, gz = gL[2],
                tanX = tL[0] - swX, tanY = tL[1] - swY, tanZ = tL[2] - swZ,
                radX = rL[0] - swX, radY = rL[1] - swY, radZ = rL[2] - swZ
            )

            // Right grip (2 o'clock on wheel, smoothly reaching over to shift the red knob on gear changes!)
            val gRAng = 164f * VecMath.DEG_TO_RAD
            val gRWheel = wheelLocalToCab(cos(gRAng) * 0.245f, sin(gRAng) * 0.245f, 0f)
            val tR = wheelLocalToCab(sin(gRAng), -cos(gRAng), 0f)
            val rR = wheelLocalToCab(cos(gRAng), sin(gRAng), 0f)
            val shiftBlend = if (shiftHandTimer > 0f) {
                val u = 1f - shiftHandTimer / 0.92f // 0..1
                when {
                    u < 0.22f -> (u / 0.22f).let { it * it * (3f - 2f * it) }
                    u < 0.68f -> 1f
                    else -> ((1f - u) / 0.32f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                }
            } else 0f
            val rTargetX = VecMath.lerp(gRWheel[0], knobX - 0.005f, shiftBlend)
            val rTargetY = VecMath.lerp(gRWheel[1] + vibY, knobY + 0.020f, shiftBlend)
            val rTargetZ = VecMath.lerp(gRWheel[2], knobZ - 0.012f, shiftBlend)
            drawHandOnPoint(
                isLeft = false,
                shX = swX - 0.28f, shY = swY - 0.14f + vibY, shZ = swZ - 0.66f,
                gx = rTargetX, gy = rTargetY, gz = rTargetZ,
                tanX = VecMath.lerp(tR[0] - swX, 0f, shiftBlend),
                tanY = VecMath.lerp(tR[1] - swY, 0.25f, shiftBlend),
                tanZ = VecMath.lerp(tR[2] - swZ, 0.96f, shiftBlend),
                radX = VecMath.lerp(rR[0] - swX, -0.35f, shiftBlend),
                radY = VecMath.lerp(rR[1] - swY, 0.85f, shiftBlend),
                radZ = VecMath.lerp(rR[2] - swZ, 0.35f, shiftBlend),
                onShifter = shiftBlend > 0.55f
            )
        }

        // Reset PBR material state cleanly for world draws following cockpit
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
        GLES20.glUniform1f(worldShader.uWetness, prevWet)
    }

    private fun drawMotorcycle3D(
        v: com.example.engine.world.TrafficVehicle,
        isDark: Boolean,
        lowVis: Boolean,
        distToCam: Float
    ) {
        val yDeg = v.headingRad * VecMath.RAD_TO_DEG
        gtCabinMesh.ensureBuilt()
        drawShadowBlob(v.x, v.z, 1.05f, 2.35f, yDeg, alpha = 0.62f, yOffset = 0.050f)

        val bikeMat = FloatArray(16)
        Matrix.setIdentityM(bikeMat, 0)
        Matrix.translateM(bikeMat, 0, v.x, v.suspHeaveY, v.z)
        Matrix.rotateM(bikeMat, 0, yDeg, 0f, 1f, 0f)
        Matrix.rotateM(bikeMat, 0, v.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(bikeMat, 0, v.rollDeg, 0f, 0f, 1f)

        fun motoPart(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            rough: Float = 0.45f, metal: Float = 0.0f, em: Float = 0.04f,
            rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f
        ) {
            if (mesh == null) return
            System.arraycopy(bikeMat, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            GLES20.glUniform1f(worldShader.uMatRoughness, rough)
            GLES20.glUniform1f(worldShader.uMatMetallic, metal)
            mesh.draw(worldShader)
        }

        // Front & rear rubber tires + metallic alloy rims
        for (wz in floatArrayOf(0.70f, -0.68f)) {
            val steer = if (wz > 0f) v.wheelSteerDeg * 0.65f else 0f
            motoPart(gtCabinMesh.cylinderYMesh, 0f, 0.34f, wz, 0.66f, 0.14f, 0.66f, 0.08f, 0.09f, 0.10f, rough = 0.88f, ryDeg = steer, rzDeg = 90f, rxDeg = v.wheelSpinDeg)
            motoPart(gtCabinMesh.cylinderYMesh, 0f, 0.34f, wz, 0.38f, 0.16f, 0.38f, 0.78f, 0.82f, 0.88f, rough = 0.16f, metal = 0.92f, ryDeg = steer, rzDeg = 90f)
        }
        // Frame, sculpted fuel tank, seat, front forks, handlebars & chrome exhaust
        motoPart(unitBoxMesh, 0f, 0.62f, 0.04f, 0.24f, 0.30f, 1.04f, 0.14f, 0.15f, 0.18f, rough = 0.42f, metal = 0.65f)
        motoPart(gtCabinMesh.sphereMesh, 0f, 0.88f, 0.24f, 0.32f, 0.26f, 0.56f, v.r, v.g, v.b, rough = 0.18f, metal = 0.22f)
        motoPart(unitBoxMesh, 0f, 0.78f, -0.26f, 0.26f, 0.14f, 0.56f, 0.10f, 0.10f, 0.12f, rough = 0.82f)
        motoPart(gtCabinMesh.cylinderYMesh, 0.11f, 0.66f, 0.58f, 0.055f, 0.68f, 0.055f, 0.84f, 0.88f, 0.94f, rough = 0.14f, metal = 0.95f, rxDeg = -22f)
        motoPart(gtCabinMesh.cylinderYMesh, -0.11f, 0.66f, 0.58f, 0.055f, 0.68f, 0.055f, 0.84f, 0.88f, 0.94f, rough = 0.14f, metal = 0.95f, rxDeg = -22f)
        motoPart(unitBoxMesh, 0f, 1.02f, 0.48f, 0.68f, 0.05f, 0.05f, 0.14f, 0.16f, 0.20f, rough = 0.26f, metal = 0.85f)
        motoPart(gtCabinMesh.cylinderZMesh, -0.18f, 0.44f, -0.36f, 0.09f, 0.09f, 0.78f, 0.82f, 0.85f, 0.90f, rough = 0.14f, metal = 0.94f)
        // Functional headlight & taillight/brake light + turn signal dots
        motoPart(gtCabinMesh.sphereMesh, 0f, 0.92f, 0.66f, 0.18f, 0.18f, 0.10f, 1.0f, 0.96f, 0.84f, rough = 0.08f, em = if (lowVis) 1.0f else 0.45f)
        motoPart(unitBoxMesh, 0f, 0.82f, -0.62f, 0.18f, 0.08f, 0.06f, 1.0f, 0.12f, 0.10f, rough = 0.12f, em = if (v.brakeLightOn) 1.0f else if (lowVis) 0.55f else 0.16f)
        if (sim.signalBlinkOn && (v.turnSignalLeft || v.turnSignalRight)) {
            val sx = if (v.turnSignalLeft) 0.18f else -0.18f
            motoPart(unitBoxMesh, sx, 0.82f, -0.60f, 0.07f, 0.06f, 0.06f, 1.0f, 0.68f, 0.08f, rough = 0.15f, em = 1.0f)
        }

        // Seated 3D Motorcycle Rider (leaning jacket torso, arms to bars, legs on pegs & glossy helmet w/ visor)
        val jr = (v.r * 0.42f + 0.12f); val jg = (v.g * 0.38f + 0.16f); val jb = (v.b * 0.42f + 0.22f)
        motoPart(unitBoxMesh, 0f, 1.14f, -0.06f, 0.34f, 0.48f, 0.24f, jr, jg, jb, rough = 0.64f, rxDeg = 22f)
        for (side in floatArrayOf(-1f, 1f)) {
            // Bent legs hugging fuel tank down to footpegs
            motoPart(unitBoxMesh, side * 0.20f, 0.78f, 0.02f, 0.12f, 0.34f, 0.14f, 0.14f, 0.18f, 0.28f, rough = 0.84f, rxDeg = -34f)
            motoPart(unitBoxMesh, side * 0.21f, 0.52f, -0.06f, 0.10f, 0.30f, 0.12f, 0.12f, 0.13f, 0.16f, rough = 0.82f, rxDeg = 18f)
            // Arms reaching forward to handlebars
            motoPart(unitBoxMesh, side * 0.22f, 1.12f, 0.24f, 0.09f, 0.09f, 0.42f, jr, jg, jb, rough = 0.64f, rxDeg = 24f)
        }
        // Glossy safety helmet + dark reflective visor
        motoPart(gtCabinMesh.sphereMesh, 0f, 1.50f, 0.04f, 0.28f, 0.30f, 0.32f, 0.90f, 0.92f, 0.95f, rough = 0.16f, metal = 0.28f)
        motoPart(unitBoxMesh, 0f, 1.50f, 0.19f, 0.22f, 0.10f, 0.06f, 0.08f, 0.12f, 0.18f, rough = 0.06f, metal = 0.90f)

        // Headlight ground cone at night/rain/fog
        if (lowVis && distToCam < 110f) {
            val sinV = sin(v.headingRad)
            val cosV = cos(v.headingRad)
            drawBoxTransformed(v.x + sinV * 4.2f, 0.10f, v.z + cosV * 4.2f, 1.1f, 0.03f, 6.2f, yDeg, 0f, 0f, 1.0f, 0.95f, 0.78f, emissive = 0.90f, alpha = if (isDark) 0.16f else 0.09f)
        }
        GLES20.glUniform1f(worldShader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(worldShader.uMatMetallic, 0.0f)
    }

    private fun drawTrafficVehicles(isDark: Boolean) {
        val sirenFlash = ((System.nanoTime() / 160_000_000L) % 2L) == 0L
        val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else 0.12f
        val lowVis = isDark || sim.weather == WeatherType.RAIN || sim.weather == WeatherType.STORM || sim.weather == WeatherType.FOG
        val trafficDist = minOf(sim.settings.graphicsQuality.drawDistance, 240f)
        for ((idx, v) in sim.traffic.withIndex()) {
            if (!isVisible(v.x, v.z, trafficDist, 14f)) continue
            val distToCam = VecMath.dist2D(v.x, v.z, camPos[0], camPos[2])
            if (v.kind == TrafficKind.MOTORCYCLE) {
                drawMotorcycle3D(v, isDark, lowVis, distToCam)
                continue
            }

            val yDeg = v.headingRad * VecMath.RAD_TO_DEG
            val spin = v.wheelSpinDeg
            val steerDeg = v.wheelSteerDeg

            val model = when (v.kind) {
                TrafficKind.SEDAN -> when (idx % 7) {
                    0 -> taxiModel ?: sedanModel
                    1 -> suvModel ?: sedanModel
                    2 -> hatchbackModel ?: sedanModel
                    3 -> sportsCarModel ?: sedanModel
                    4 -> raceCarModel ?: sportsCarModel ?: sedanModel
                    5 -> rallyCarModel ?: hatchbackModel ?: sedanModel
                    else -> sedanModel
                }
                TrafficKind.PICKUP -> pickupModel
                TrafficKind.COMMERCIAL_VAN -> deliveryVanModel
                TrafficKind.TRUCK -> if (idx % 2 == 0) boxTruckModel else (cargoTruck6x6Model ?: boxTruckModel)
                TrafficKind.FIRE_TRUCK -> boxTruckModel
                TrafficKind.POLICE -> policeCarProModel ?: policeCarModel
                TrafficKind.AMBULANCE -> ambulanceProModel ?: deliveryVanModel
                TrafficKind.MICROBUS -> trafficMinibusModel ?: deliveryVanModel
                TrafficKind.URBAN_BUS -> trafficCityBusModel ?: deliveryVanModel
                TrafficKind.COACH_BUS -> trafficCoachModel ?: trafficCityBusModel ?: deliveryVanModel
                TrafficKind.MOTORCYCLE -> null
            }

            if (model != null) {
                val len = when (v.kind) {
                    TrafficKind.URBAN_BUS -> 9.8f
                    TrafficKind.COACH_BUS -> 11.4f
                    TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 7.0f
                    TrafficKind.MICROBUS, TrafficKind.AMBULANCE, TrafficKind.COMMERCIAL_VAN -> 5.5f
                    else -> 4.9f
                }
                val wid = when (v.kind) {
                    TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS -> 2.52f
                    TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 2.4f
                    else -> 1.95f
                }
                // Dual-layer grounded contact shadow (LOD skips soft outer layer past 135m for FPS)
                if (distToCam < 135f) {
                    drawShadowBlob(v.x, v.z, wid * 1.54f, len * 1.22f, yDeg, alpha = 0.36f, yOffset = 0.048f)
                }
                drawShadowBlob(v.x, v.z, wid * 1.16f, len * 1.02f, yDeg, alpha = 0.76f, yOffset = 0.052f)
                val tint = when (v.kind) {
                    TrafficKind.POLICE, TrafficKind.AMBULANCE -> null
                    TrafficKind.SEDAN -> if (model === taxiModel) null else floatArrayOf(v.r, v.g, v.b)
                    TrafficKind.FIRE_TRUCK -> floatArrayOf(0.88f, 0.12f, 0.12f)
                    else -> floatArrayOf(v.r, v.g, v.b)
                }
                val isEmergency = v.kind == TrafficKind.POLICE || v.kind == TrafficKind.AMBULANCE || v.kind == TrafficKind.FIRE_TRUCK
                val blinkNow = sim.signalBlinkOn && (v.turnSignalLeft || v.turnSignalRight)
                model.draw(
                    shader = worldShader,
                    worldX = v.x,
                    worldY = 0.02f + v.suspHeaveY,
                    worldZ = v.z,
                    rotYDeg = yDeg,
                    scale = 1.0f,
                    vpMatrix = vpMatrix,
                    scratchModel = modelMatrix,
                    scratchMvp = mvpMatrix,
                    nightFactor = nightFactor,
                    pitchDeg = v.pitchDeg,
                    rollDeg = v.rollDeg,
                    lightsOn = lowVis,
                    braking = v.brakeLightOn,
                    blinkActive = blinkNow,
                    liveryTint = tint,
                    sirenRedOn = v.kind == TrafficKind.POLICE && sirenFlash,
                    sirenBlueOn = v.kind == TrafficKind.POLICE && !sirenFlash
                ) { nodeName, outM ->
                    if (nodeName.startsWith("Wheel_Front_")) {
                        Matrix.rotateM(outM, 0, steerDeg, 0f, 1f, 0f)
                        Matrix.rotateM(outM, 0, if (nodeName.endsWith("_R")) -spin else spin, 1f, 0f, 0f)
                    } else if (nodeName.startsWith("Wheel_")) {
                        Matrix.rotateM(outM, 0, if (nodeName.endsWith("_R")) -spin else spin, 1f, 0f, 0f)
                    }
                }
                // Roof emergency lightbar for Fire Truck (police/ambulance pro GLBs include lightbars)
                if (v.kind == TrafficKind.FIRE_TRUCK) {
                    val rCol = if (sirenFlash) floatArrayOf(1f, 0.12f, 0.12f) else floatArrayOf(0.12f, 0.48f, 1f)
                    drawBoxTransformed(v.x, 3.45f + v.suspHeaveY, v.z, 1.15f, 0.24f, 0.36f, yDeg, 0f, 0f, rCol[0], rCol[1], rCol[2], emissive = 1f)
                }
                // Flanking red/blue strobe ground wash pools on moving emergency vehicles (LOD < 110m)
                if (isEmergency && distToCam < 110f) {
                    val sinE = sin(v.headingRad)
                    val cosE = cos(v.headingRad)
                    val sideOff = wid * 1.15f
                    val sr = if (sirenFlash) 1f else 0.12f
                    val sb = if (sirenFlash) 0.16f else 1f
                    drawBoxTransformed(v.x + cosE * sideOff, 0.11f, v.z - sinE * sideOff, 2.8f, 0.03f, 4.4f, yDeg, 0f, 0f, sr, 0.14f, sb, emissive = 1.0f, alpha = if (isDark) 0.28f else 0.14f)
                    drawBoxTransformed(v.x - cosE * sideOff, 0.11f, v.z + sinE * sideOff, 2.8f, 0.03f, 4.4f, yDeg, 0f, 0f, sb, 0.14f, sr, emissive = 1.0f, alpha = if (isDark) 0.28f else 0.14f)
                }
                // Night, rain & fog headlight ground beams + rear brake asphalt glow + blinking turn signal pools (LOD < 115m)
                if (!v.crashed && distToCam < 115f) {
                    val sinV = sin(v.headingRad)
                    val cosV = cos(v.headingRad)
                    if (lowVis) {
                        val beamDist = len * 0.5f + 4.8f
                        val hOff = wid * 0.34f
                        val hAlpha = if (isDark) 0.18f else 0.10f
                        drawBoxTransformed(v.x + sinV * beamDist + cosV * hOff, 0.11f, v.z + cosV * beamDist - sinV * hOff, wid * 0.44f, 0.03f, 9.2f, yDeg, 0f, 0f, 1.0f, 0.94f, 0.74f, emissive = 0.92f, alpha = hAlpha)
                        drawBoxTransformed(v.x + sinV * beamDist - cosV * hOff, 0.11f, v.z + cosV * beamDist + sinV * hOff, wid * 0.44f, 0.03f, 9.2f, yDeg, 0f, 0f, 1.0f, 0.94f, 0.74f, emissive = 0.92f, alpha = hAlpha)
                    }
                    if (lowVis || v.brakeLightOn) {
                        val tailDist = len * 0.5f + 1.25f
                        val tailAlpha = if (v.brakeLightOn) 0.38f else 0.16f
                        drawBoxTransformed(v.x - sinV * tailDist, 0.10f, v.z - cosV * tailDist, wid * 1.18f, 0.03f, if (v.brakeLightOn) 3.1f else 2.0f, yDeg, 0f, 0f, 1.0f, 0.11f, 0.09f, emissive = 0.96f, alpha = tailAlpha)
                    }
                    if (blinkNow && distToCam < 85f) {
                        val sideSign = if (v.turnSignalLeft) 1f else -1f
                        val sOff = wid * 0.52f * sideSign
                        drawBoxTransformed(v.x + sinV * (len * 0.48f) + cosV * sOff, 0.92f + v.suspHeaveY, v.z + cosV * (len * 0.48f) - sinV * sOff, 0.22f, 0.16f, 0.22f, yDeg, 0f, 0f, 1.0f, 0.68f, 0.08f, emissive = 1.0f)
                        drawBoxTransformed(v.x - sinV * (len * 0.48f) + cosV * sOff, 0.92f + v.suspHeaveY, v.z - cosV * (len * 0.48f) - sinV * sOff, 0.22f, 0.16f, 0.22f, yDeg, 0f, 0f, 1.0f, 0.68f, 0.08f, emissive = 1.0f)
                    }
                }
                // Accident hazard flash + ground amber blink + rising smoke plume when crashed
                if (v.crashed) {
                    val puff = (frameTimeSec * 2.2f) % 1.0f
                    drawBoxTransformed(v.x + sin(frameTimeSec * 3f) * 0.3f, 1.7f + puff * 2.8f, v.z, 0.85f + puff * 1.1f, 0.85f + puff * 0.9f, 0.85f + puff * 1.1f, frameTimeSec * 28f, 0f, 0f, 0.32f, 0.34f, 0.36f, alpha = (1f - puff) * 0.58f)
                    if (sirenFlash) {
                        drawBoxTransformed(v.x, 1.35f, v.z, 2.2f, 0.12f, 5.2f, yDeg, 0f, 0f, 1f, 0.62f, 0.08f, emissive = 0.95f, alpha = 0.28f)
                        drawBoxTransformed(v.x, 0.10f, v.z, wid * 1.8f, 0.03f, len * 1.25f, yDeg, 0f, 0f, 1f, 0.62f, 0.08f, emissive = 0.92f, alpha = 0.16f)
                    }
                }
            }
        }
    }

    private fun drawEmergencyAccidents(isDark: Boolean) {
        if (sim.activeAccidents.isEmpty()) return
        val sirenFlash = ((System.nanoTime() / 135_000_000L) % 2L) == 0L
        val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else 0.22f
        val wheelSpinDeg = frameTimeSec * 520f

        for (acc in sim.activeAccidents) {
            // Subtle pulsing red emergency beacon on the road under an injured pedestrian
            if (acc.isPedestrian) {
                val pAlpha = if (sirenFlash) 0.42f else 0.16f
                drawBoxTransformed(acc.x, 0.065f, acc.z, 3.2f, 0.04f, 3.2f, 0f, 0f, 0f, 1f, 0.12f, 0.12f, emissive = 1.0f, alpha = pAlpha)
            }

            // Draw BOTH dispatched Police Car AND Ambulance!
            val units = listOf(acc.police, acc.ambulance)
            for (u in units) {
                val yDeg = u.headingRad * VecMath.RAD_TO_DEG
                val isPolice = u.kind == com.example.engine.world.EmergencyUnitKind.POLICE
                val model = if (isPolice) {
                    policeCarProModel ?: policeCarModel
                } else {
                    ambulanceProModel ?: deliveryVanModel
                }
                val spin = if (u.speed > 0.2f) wheelSpinDeg else 0f
                val len = if (isPolice) 5.1f else 6.5f
                val wid = if (isPolice) 2.2f else 2.8f
                drawShadowBlob(u.x, u.z, wid * 1.50f, len * 1.20f, yDeg, alpha = 0.38f, yOffset = 0.048f)
                drawShadowBlob(u.x, u.z, wid * 1.16f, len * 1.02f, yDeg, alpha = 0.76f, yOffset = 0.052f)
                model?.draw(
                    shader = worldShader,
                    worldX = u.x,
                    worldY = 0.02f,
                    worldZ = u.z,
                    rotYDeg = yDeg,
                    scale = 1.0f,
                    vpMatrix = vpMatrix,
                    scratchModel = modelMatrix,
                    scratchMvp = mvpMatrix,
                    nightFactor = nightFactor,
                    lightsOn = true,
                    braking = u.speed < 0.8f,
                    sirenRedOn = sirenFlash,
                    sirenBlueOn = !sirenFlash
                ) { nodeName, outM ->
                    if (nodeName.startsWith("Wheel_")) {
                        Matrix.rotateM(outM, 0, spin, 1f, 0f, 0f)
                    }
                }
                // High-visibility flashing red/blue roof beacons + dual ground reflection pools!
                val barY = if (isPolice) 2.08f else 3.62f
                val rColor = if (sirenFlash) floatArrayOf(1f, 0.08f, 0.08f) else floatArrayOf(0.18f, 0.02f, 0.02f)
                val bColor = if (!sirenFlash) floatArrayOf(0.10f, 0.45f, 1f) else floatArrayOf(0.02f, 0.08f, 0.22f)
                drawBoxTransformed(u.x - 0.35f, barY, u.z, 0.52f, 0.20f, 0.34f, yDeg, 0f, 0f, rColor[0], rColor[1], rColor[2], emissive = 1.0f)
                drawBoxTransformed(u.x + 0.35f, barY, u.z, 0.52f, 0.20f, 0.34f, yDeg, 0f, 0f, bColor[0], bColor[1], bColor[2], emissive = 1.0f)
                val haloCol = if (sirenFlash) floatArrayOf(1f, 0.14f, 0.12f) else floatArrayOf(0.12f, 0.48f, 1f)
                drawBoxTransformed(u.x, 0.08f, u.z, 7.6f, 0.04f, 9.2f, yDeg, 0f, 0f, haloCol[0], haloCol[1], haloCol[2], emissive = 0.95f, alpha = 0.21f)
                // Alternating side strobe wash pools flanking the unit + rear brake glow when stopped
                val sinU = sin(u.headingRad)
                val cosU = cos(u.headingRad)
                drawBoxTransformed(u.x - cosU * 3.8f, 0.075f, u.z + sinU * 3.8f, 3.8f, 0.025f, 5.4f, yDeg, 0f, 0f, rColor[0], rColor[1], rColor[2], emissive = 0.9f, alpha = if (sirenFlash) 0.19f else 0.04f)
                drawBoxTransformed(u.x + cosU * 3.8f, 0.075f, u.z - sinU * 3.8f, 3.8f, 0.025f, 5.4f, yDeg, 0f, 0f, bColor[0], bColor[1], bColor[2], emissive = 0.9f, alpha = if (!sirenFlash) 0.19f else 0.04f)
                if (u.speed < 0.8f) {
                    drawBoxTransformed(u.x - sinU * (len * 0.5f + 1.2f), 0.09f, u.z - cosU * (len * 0.5f + 1.2f), wid * 1.15f, 0.03f, 2.2f, yDeg, 0f, 0f, 1.0f, 0.12f, 0.10f, emissive = 0.95f, alpha = 0.26f)
                }
                // Headlight beam pool on responding emergency vehicle
                drawBoxTransformed(u.x + sinU * (len * 0.5f + 4.8f), 0.11f, u.z + cosU * (len * 0.5f + 4.8f), wid * 1.2f, 0.03f, 9.0f, yDeg, 0f, 0f, 1.0f, 0.96f, 0.80f, emissive = 0.90f, alpha = 0.16f)
                // Non-overlapping safety cones + glowing road flares with rising smoke sparks around perimeter
                if (u.responderActive) {
                    val flarePulse = 0.72f + 0.28f * sin(frameTimeSec * 9.5f)
                    val flareOffX = if (isPolice) 3.8f else 5.2f
                    val flareOffZ = if (isPolice) 2.8f else -2.8f
                    for (side in floatArrayOf(-1f, 1f)) {
                        val cx = acc.x + side * flareOffX
                        val cz = acc.z + side * flareOffZ
                        drawBoxTransformed(cx, 0.08f, cz, 0.52f, 0.10f, 0.52f, 0f, 0f, 0f, 0.14f, 0.14f, 0.16f)
                        drawBoxTransformed(cx, 0.36f, cz, 0.34f, 0.52f, 0.34f, 0f, 0f, 0f, 1.0f, 0.38f, 0.04f, emissive = 0.45f)
                        drawBoxTransformed(cx, 0.46f, cz, 0.26f, 0.10f, 0.26f, 0f, 0f, 0f, 0.96f, 0.96f, 0.96f, emissive = 0.72f)
                        // Ground road flare glow + rising amber smoke spark
                        drawBoxTransformed(cx + side * 0.65f, 0.09f, cz, 1.45f * flarePulse, 0.03f, 1.45f * flarePulse, 0f, 0f, 0f, 1.0f, 0.24f, 0.06f, emissive = 1.0f, alpha = 0.30f)
                        val smokePh = (frameTimeSec * 2.4f + if (side > 0f) 0.5f else 0f) % 1.0f
                        drawBoxTransformed(cx + side * 0.65f, 0.22f + smokePh * 1.15f, cz, 0.22f + smokePh * 0.32f, 0.22f + smokePh * 0.24f, 0.22f + smokePh * 0.32f, frameTimeSec * 40f, 0f, 0f, 1.0f, 0.46f, 0.20f, emissive = 0.75f, alpha = (1f - smokePh) * 0.32f)
                    }
                }

                // Draw responding Police Officer (patrol_officer.glb) or Paramedic (doctor.glb)!
                if (u.responderActive) {
                    drawHumanCharacter(
                        x = u.responderX,
                        z = u.responderZ,
                        headingRad = u.responderHeadingRad,
                        walkPhase = u.responderWalkPhase,
                        moveSpeed = u.responderSpeed,
                        shirtR = if (isPolice) 0.10f else 0.95f,
                        shirtG = if (isPolice) 0.22f else 0.96f,
                        shirtB = if (isPolice) 0.48f else 0.98f,
                        hasCap = isPolice,
                        variant = if (isPolice) 8 else 4
                    )
                }
            }
        }
    }

    private fun drawPedestriansAndAnimals() {
        val nightFactor = if (sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f) 0.9f else 0.1f
        var drawnHumans = 0
        val maxHumans = when (sim.settings.graphicsQuality) {
            com.example.data.model.GraphicsQuality.ULTRA -> 24
            com.example.data.model.GraphicsQuality.HIGH -> 20
            com.example.data.model.GraphicsQuality.MEDIUM -> 14
            com.example.data.model.GraphicsQuality.LOW -> 8
        }

        // 1. PRIORITY: Real visible boarding & disembarking passengers walking onto/off the bus!
        val pedMaxDist = when (sim.settings.graphicsQuality) {
            com.example.data.model.GraphicsQuality.ULTRA -> 115f
            com.example.data.model.GraphicsQuality.HIGH -> 102f
            com.example.data.model.GraphicsQuality.MEDIUM -> 82f
            com.example.data.model.GraphicsQuality.LOW -> 64f
        }
        for (bp in sim.boardingPassengers) {
            if (bp.stage == com.example.engine.world.PassengerStage.BOARDED ||
                bp.stage == com.example.engine.world.PassengerStage.WALKING_TO_SEAT ||
                bp.stage == com.example.engine.world.PassengerStage.SITTING_DOWN ||
                bp.stage == com.example.engine.world.PassengerStage.STANDING_UP
            ) continue
            if (!isVisible(bp.x, bp.z, 130f, 10f)) continue
            val dCam = VecMath.dist2D(camPos[0], camPos[2], bp.x, bp.z)
            val lod = humanLodForDist(dCam)
            val seed = bp.queueIndex * 1.47f + bp.variant * 0.61f + bp.garmentTintIdx * 0.37f
            val pose = when (bp.stage) {
                com.example.engine.world.PassengerStage.WAITING_AT_STOP -> if (bp.isWaving) "Wave" else "Wait"
                com.example.engine.world.PassengerStage.CLIMBING_IN -> "Climb"
                else -> null
            }
            val isSenior = bp.demographic == com.example.engine.world.HumanDemographic.SENIOR
            drawHumanCharacter(
                x = bp.x, z = bp.z, headingRad = bp.headingRad,
                walkPhase = bp.walkPhase, moveSpeed = bp.speed,
                shirtR = 0.85f, shirtG = 0.85f, shirtB = 0.85f,
                hasCap = false,
                variant = bp.variant,
                worldY = bp.y,
                poseOverride = pose,
                lookYawDeg = bp.lookYawDeg,
                lookPitchDeg = expressionPitchDeg(bp.expression, seed),
                garmentTintIdx = bp.garmentTintIdx,
                scaleOverride = bp.scaleFactor,
                spineStoopDeg = if (isSenior) 7f else 0f,
                blinkAmt = if (lod == 2) 0f else computeBlinkAmt(seed, bp.expression),
                lodLevel = lod
            )
            drawnHumans++
        }

        // 2. Realistic sidewalk/terminal/shop/stop/conversing pedestrians (adults, youth, seniors, parent+child pairs) + injured!
        for (p in sim.pedestrians) {
            if (p.isInsideHidden) continue
            val isInjured = p.walkState == com.example.engine.world.PedestrianWalkState.INJURED
            if (!isInjured && drawnHumans >= maxHumans) continue
            if (!isVisible(p.x, p.z, if (isInjured) 125f else pedMaxDist, 10f)) continue
            val dCam = VecMath.dist2D(camPos[0], camPos[2], p.x, p.z)
            val lod = if (isInjured) 0 else humanLodForDist(dCam)
            val seed = p.homeX * 0.17f + p.homeZ * 0.23f + p.variant * 0.79f
            val pose = when {
                isInjured -> null
                p.walkState == com.example.engine.world.PedestrianWalkState.CONVERSING -> "Talk"
                p.walkState == com.example.engine.world.PedestrianWalkState.WAITING_AT_STOP -> if (p.isWaving) "Wave" else "Wait"
                p.isWaving -> "Wave"
                p.walkState == com.example.engine.world.PedestrianWalkState.WAITING_AT_CROSSWALK -> "Wait"
                p.currentSpeed < 0.25f -> "Wait"
                else -> null
            }
            val isSenior = p.demographic == com.example.engine.world.HumanDemographic.SENIOR
            drawHumanCharacter(
                x = p.x, z = p.z, headingRad = p.headingRad,
                walkPhase = p.walkPhase, moveSpeed = if (isInjured) 0f else p.currentSpeed,
                shirtR = p.shirtR, shirtG = p.shirtG, shirtB = p.shirtB,
                hasCap = p.isOfficer,
                variant = if (p.isOfficer) 8 else p.variant,
                worldY = if (isInjured) 0.22f else 0.02f,
                pitchDeg = if (isInjured) 90f else 0f,
                poseOverride = pose,
                lookYawDeg = p.lookYawDeg,
                lookPitchDeg = if (isInjured) 0f else expressionPitchDeg(p.expression, seed),
                garmentTintIdx = p.garmentTintIdx,
                scaleOverride = p.scaleFactor,
                spineStoopDeg = if (isSenior) 7f else 0f,
                blinkAmt = if (isInjured || lod == 2) 0f else computeBlinkAmt(seed, p.expression),
                lodLevel = lod
            )
            drawnHumans++
        }

        // 3. Extra professional crew, police officers & firefighters around Base Central & GT Plaza
        if (drawnHumans < maxHumans) {
            val crew = arrayOf(
                floatArrayOf(112f, -44f, 0.3f, 6f),   // construction_worker inspecting bays
                floatArrayOf(148f, -44f, -0.4f, 10f), // fire_captain safety inspection
                floatArrayOf(130f, -18f, 3.14f, 5f),  // business_woman coordinator
                floatArrayOf(102f, -14f, 1.2f, 4f),   // doctor near entrance
                floatArrayOf(162f, -20f, -1.6f, 2f),  // business_man supervisor
                floatArrayOf(12f, 11f, 2.4f, 9f),     // traffic_officer at main corner sidewalk
                floatArrayOf(-12f, -11f, 0.8f, 11f),  // station_firefighter near plaza
                floatArrayOf(14f, -14f, 2.4f, 5f),    // business_woman Guatemala City stop
                floatArrayOf(15.0f, -20.0f, -0.5f, 7f) // runner_woman on plaza sidewalk clear of road
            )
            for (c in crew) {
                if (drawnHumans >= maxHumans) break
                if (c[0] < 90f && sim.world.roadClearance(c[0], c[1]) < 2.4f) continue
                if (!isVisible(c[0], c[1], pedMaxDist.coerceAtMost(95f), 8f)) continue
                val dCam = VecMath.dist2D(camPos[0], camPos[2], c[0], c[1])
                val lod = humanLodForDist(dCam)
                val v = c[3].toInt()
                val jog = if (v == 7) 4.2f else 0f
                val phase = if (v == 7) frameTimeSec * 11.5f else 0f
                val lookTx = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerX else sim.busX
                val lookTz = if (sim.playerMode == PlayerMode.ON_FOOT) sim.playerZ else sim.busZ
                val crewLook = if (VecMath.dist2D(c[0], c[1], lookTx, lookTz) < 22f) {
                    (VecMath.wrapAngle(VecMath.headingFromDelta(lookTx - c[0], lookTz - c[1]) - c[2]) * VecMath.RAD_TO_DEG).coerceIn(-38f, 38f)
                } else 0f
                val crewSeed = c[0] * 0.13f + c[1] * 0.19f + v * 0.7f
                drawHumanCharacter(
                    x = c[0], z = c[1], headingRad = c[2],
                    walkPhase = phase, moveSpeed = jog,
                    shirtR = 0.8f, shirtG = 0.8f, shirtB = 0.8f,
                    hasCap = false,
                    variant = v,
                    poseOverride = if (v == 7) null else "Wait",
                    lookYawDeg = crewLook,
                    blinkAmt = if (lod == 2) 0f else computeBlinkAmt(crewSeed, com.example.engine.world.FacialExpression.NEUTRAL),
                    lodLevel = lod
                )
                // Night-duty reflective vest / torch pool for emergency crew & officers
                if (nightFactor > 0.5f && v in 8..11) {
                    drawBoxTransformed(c[0], 0.07f, c[1], 1.65f, 0.02f, 1.65f, 0f, 0f, 0f, 0.85f, 0.95f, 0.25f, emissive = 0.7f, alpha = 0.16f)
                }
                drawnHumans++
            }
        }

        for ((idx, a) in sim.animals.withIndex()) {
            if (!isVisible(a.x, a.z, 110f, 10f)) continue
            val yDeg = a.headingRad * VecMath.RAD_TO_DEG
            val animalModel = if (a.isCow) cowModel else if (idx % 2 == 0 && sheepModel != null) sheepModel else horseModel
            if (animalModel != null) {
                val sway = sin(a.phase * 2.2f) * 8f
                val tailWag = sin(a.phase * 3.8f) * 14f
                drawShadowBlob(a.x, a.z, 1.2f, 2.2f, yDeg)
                animalModel.draw(
                    shader = worldShader,
                    worldX = a.x,
                    worldY = 0.02f,
                    worldZ = a.z,
                    rotYDeg = yDeg,
                    scale = 1.0f,
                    vpMatrix = vpMatrix,
                    scratchModel = modelMatrix,
                    scratchMvp = mvpMatrix,
                    nightFactor = nightFactor
                ) { nodeName, outM ->
                    when (nodeName) {
                        "Head" -> Matrix.rotateM(outM, 0, sway, 1f, 0f, 0f)
                        "Tail" -> Matrix.rotateM(outM, 0, tailWag, 0f, 1f, 0f)
                        "Leg_FL", "Leg_HR" -> Matrix.rotateM(outM, 0, sway * 1.4f, 1f, 0f, 0f)
                        "Leg_FR", "Leg_HL" -> Matrix.rotateM(outM, 0, -sway * 1.4f, 1f, 0f, 0f)
                    }
                }
            }
        }
    }

    private fun skinnedModelForVariant(variant: Int): GlbSkinnedModel? = when (variant) {
        1 -> casualWomanModel
        2 -> businessManModel
        3 -> soldierModel
        4 -> doctorModel
        5 -> businessWomanModel
        6 -> constructionWorkerModel
        7 -> runnerWomanModel
        8 -> patrolOfficerModel ?: soldierModel
        9 -> trafficOfficerModel ?: patrolOfficerModel ?: soldierModel
        10 -> fireCaptainModel ?: constructionWorkerModel
        11 -> stationFirefighterModel ?: fireCaptainModel ?: constructionWorkerModel
        12 -> grandfatherModel ?: oldManModel ?: businessManModel
        13 -> retiredGardenerModel ?: oldManModel ?: casualManOrNull()
        14 -> childModel ?: driverModel
        15 -> oldManModel ?: grandfatherModel ?: businessManModel
        else -> driverModel
    }

    private fun casualManOrNull(): GlbSkinnedModel? = driverModel

    private fun humanLodForDist(dist: Float): Int = when {
        dist < 28f -> 0
        dist < 62f -> 1
        else -> 2
    }

    private fun computeBlinkAmt(
        phaseSeed: Float,
        expression: com.example.engine.world.FacialExpression
    ): Float {
        val period = when (expression) {
            com.example.engine.world.FacialExpression.ALERT -> 3.1f
            com.example.engine.world.FacialExpression.TALKING -> 3.6f
            else -> 4.4f
        } + ((phaseSeed * 1.31f) % 1.1f).let { if (it < 0f) -it else it }
        val t = (frameTimeSec + abs(phaseSeed * 3.17f)) % period
        val blinkDur = 0.16f
        return if (t < blinkDur) {
            sin((t / blinkDur) * 3.1415927f).coerceIn(0f, 1f)
        } else 0f
    }

    private fun expressionPitchDeg(
        expression: com.example.engine.world.FacialExpression,
        phaseSeed: Float
    ): Float = when (expression) {
        com.example.engine.world.FacialExpression.TALKING -> sin(frameTimeSec * 4.4f + phaseSeed) * 6.5f
        com.example.engine.world.FacialExpression.FRIENDLY -> 3.0f + sin(frameTimeSec * 2.1f + phaseSeed) * 1.8f
        com.example.engine.world.FacialExpression.ALERT -> -3.5f
        com.example.engine.world.FacialExpression.NEUTRAL -> 0f
    }

    private fun drawHumanCharacter(
        x: Float, z: Float, headingRad: Float,
        walkPhase: Float, moveSpeed: Float,
        shirtR: Float, shirtG: Float, shirtB: Float,
        hasCap: Boolean,
        variant: Int = 0, // 0..11 existing + 12=grandfather_with_cane, 13=retired_gardener, 14=child, 15=old_man
        worldY: Float = 0.02f,
        pitchDeg: Float = 0f,
        poseOverride: String? = null,
        lookYawDeg: Float = 0f,
        lookPitchDeg: Float = 0f,
        garmentTintIdx: Int = 0,
        scaleOverride: Float = 1.0f,
        spineStoopDeg: Float = 0f,
        blinkAmt: Float = 0f,
        lodLevel: Int = 0
    ) {
        val yDeg = headingRad * VecMath.RAD_TO_DEG
        if (worldY < 0.25f) {
            val shadowScale = if (variant == 14) 0.72f else 1.0f
            if (pitchDeg != 0f) {
                drawShadowBlob(x, z, 1.45f * shadowScale, 1.85f * shadowScale, yDeg, alpha = 0.68f, yOffset = 0.050f)
            } else {
                // Soft outer ambient shadow (skipped on distant LOD 2 for GPU fill-rate) + tight dark foot-contact core
                if (lodLevel < 2) {
                    drawShadowBlob(x, z, 1.10f * shadowScale, 1.10f * shadowScale, yDeg, alpha = 0.36f, yOffset = 0.048f)
                }
                drawShadowBlob(x, z, 0.56f * shadowScale, 0.50f * shadowScale, yDeg, alpha = 0.68f, yOffset = 0.052f)
            }
        }

        val skinned = skinnedModelForVariant(variant)
        if (skinned != null) {
            val clip = when {
                pitchDeg != 0f -> "Idle"
                moveSpeed > 3.2f -> "Run"
                moveSpeed > 0.28f -> "Walk"
                else -> "Idle"
            }
            val blendClip = when {
                pitchDeg != 0f -> null
                moveSpeed in 0.28f..1.0f -> "Idle"
                moveSpeed in 2.6f..3.2f -> "Run"
                else -> null
            }
            val blendFactor = when {
                blendClip == "Idle" -> (1.0f - (moveSpeed - 0.28f) / 0.72f).coerceIn(0f, 1f) * 0.65f
                blendClip == "Run" -> ((moveSpeed - 2.6f) / 0.6f).coerceIn(0f, 1f) * 0.7f
                else -> 0f
            }
            val animT = if (clip == "Idle") {
                frameTimeSec + (x * 0.13f + z * 0.19f)
            } else {
                // Exact cycle timing synchronized with footstep phase so feet never skate
                (walkPhase / 6.28318f) * if (clip == "Run") 0.68f else 0.98f
            }
            // Only apply varied garment tints to civilian/passenger models (preserve official uniforms!)
            val tintCivilian = variant in intArrayOf(0, 1, 2, 5, 7, 12, 13, 14, 15) && garmentTintIdx > 0
            val topTint = if (tintCivilian) HUMAN_TOP_TINTS[garmentTintIdx % HUMAN_TOP_TINTS.size] else null
            val pantsTint = if (tintCivilian) HUMAN_PANTS_TINTS[(garmentTintIdx + 3) % HUMAN_PANTS_TINTS.size] else null

            skinned.draw(
                shader = skinnedShader,
                worldX = x,
                worldY = worldY,
                worldZ = z,
                rotYDeg = yDeg,
                scale = scaleOverride,
                clipName = clip,
                timeSec = animT,
                vpMatrix = vpMatrix,
                lightDir = lightDir,
                lightColor = sunColor,
                ambientColor = ambientColor,
                fogColor = fogColor,
                fogStart = activeFogStart,
                fogEnd = activeFogEnd,
                camPos = camPos,
                pitchDeg = pitchDeg,
                poseOverride = poseOverride,
                lookYawDeg = lookYawDeg,
                lookPitchDeg = lookPitchDeg,
                spineStoopDeg = spineStoopDeg,
                breathPhase = frameTimeSec * 1.9f + (x * 0.37f + z * 0.23f),
                garmentTint = topTint,
                pantsTint = pantsTint,
                blendClipName = blendClip,
                blendFactor = blendFactor,
                blinkAmt = blinkAmt,
                lodLevel = lodLevel
            )
            // Restore worldShader for subsequent non-skinned GLB/mesh draw calls
            worldShader.use()
            return
        }

        // Fallback procedural character (only if GLB failed to load)
        val swingAmt = (moveSpeed / 5.5f).coerceIn(0f, 1.2f)
        val legSwing = sin(walkPhase) * 26f * swingAmt
        val armSwing = -sin(walkPhase) * 22f * swingAmt
        val bob = abs(sin(walkPhase)) * 0.06f * swingAmt

        fun part(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, rotX: Float, r: Float, g: Float, b: Float) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, bob, z)
            Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, 0f)
            unitBoxMesh.draw(worldShader)
        }

        part(-0.14f, 0.42f, 0f, 0.18f, 0.80f, 0.20f, legSwing, 0.16f, 0.20f, 0.28f)
        part(0.14f, 0.42f, 0f, 0.18f, 0.80f, 0.20f, -legSwing, 0.16f, 0.20f, 0.28f)
        part(0f, 1.12f, 0f, 0.46f, 0.64f, 0.26f, 0f, shirtR, shirtG, shirtB)
        part(-0.32f, 1.08f, 0f, 0.14f, 0.58f, 0.16f, armSwing, shirtR * 0.92f, shirtG * 0.92f, shirtB * 0.92f)
        part(0.32f, 1.08f, 0f, 0.14f, 0.58f, 0.16f, -armSwing, shirtR * 0.92f, shirtG * 0.92f, shirtB * 0.92f)
        part(0f, 1.62f, 0f, 0.30f, 0.32f, 0.30f, 0f, 0.84f, 0.66f, 0.52f)
        if (hasCap) {
            part(0f, 1.79f, 0.04f, 0.32f, 0.11f, 0.36f, 0f, 0.09f, 0.20f, 0.34f)
        } else {
            part(0f, 1.76f, 0f, 0.31f, 0.10f, 0.31f, 0f, 0.18f, 0.14f, 0.12f)
        }
    }

    private fun drawInteriorScene() {
        GLES20.glClearColor(0.12f, 0.11f, 0.10f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val b = sim.activeBuilding
        val type = b?.interiorType ?: InteriorType.CAFE

        // Inside-room cozy third-person camera
        camPos[0] = sim.interiorX * 0.55f
        camPos[1] = 4.2f
        camPos[2] = sim.interiorZ + 6.5f
        Matrix.setLookAtM(viewMatrix, 0, camPos[0], camPos[1], camPos[2], sim.interiorX, 1.3f, sim.interiorZ - 1.2f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        worldShader.use()
        GLES20.glUniform3f(worldShader.uLightDir, 0.2f, 1f, 0.3f)
        GLES20.glUniform3f(worldShader.uLightColor, 1f, 0.92f, 0.78f)
        GLES20.glUniform3f(worldShader.uAmbientColor, 0.62f, 0.58f, 0.52f)
        GLES20.glUniform3f(worldShader.uFogColor, 0.12f, 0.11f, 0.10f)
        GLES20.glUniform1f(worldShader.uFogStart, 30f)
        GLES20.glUniform1f(worldShader.uFogEnd, 65f)
        GLES20.glUniform3fv(worldShader.uCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(worldShader.uWetness, 0f)
        GLES20.glUniform1f(worldShader.uUltraQuality, 0.85f)
        GLES20.glUniform1i(worldShader.uTex, 0)

        // Floor
        VecMath.buildModelMatrix(modelMatrix, 0f, 0f, 0f, 0f, 0f, 0f, 12.5f, 0.2f, 10.5f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(worldShader.uColorTint, 1f, 1f, 1f)
        GLES20.glUniform1f(worldShader.uAlpha, 1f)
        GLES20.glUniform1f(worldShader.uUseTex, 1f)
        GLES20.glUniform1f(worldShader.uEmissive, 0f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.interiorFloorId)
        unitBoxMesh.draw(worldShader)

        // Walls
        val (wr, wg, wb) = when (type) {
            InteriorType.CAFE -> Triple(0.92f, 0.80f, 0.62f)
            InteriorType.TERMINAL_OFFICE -> Triple(0.76f, 0.84f, 0.90f)
            InteriorType.COLONIAL_HOUSE -> Triple(0.95f, 0.84f, 0.64f)
            InteriorType.WORKSHOP_BAY -> Triple(0.55f, 0.60f, 0.65f)
            InteriorType.CUSTOMS_OFFICE -> Triple(0.72f, 0.78f, 0.84f)
            InteriorType.DEPOT_OFFICE -> Triple(0.68f, 0.80f, 0.86f)
            InteriorType.MARKET -> Triple(0.90f, 0.64f, 0.50f)
        }
        drawBoxTransformed(0f, 2.2f, -5.0f, 12.6f, 4.4f, 0.4f, 0f, 0f, 0f, wr, wg, wb)
        drawBoxTransformed(-6.2f, 2.2f, 0f, 0.4f, 4.4f, 10.4f, 0f, 0f, 0f, wr * 0.92f, wg * 0.92f, wb * 0.92f)
        drawBoxTransformed(6.2f, 2.2f, 0f, 0.4f, 4.4f, 10.4f, 0f, 0f, 0f, wr * 0.92f, wg * 0.92f, wb * 0.92f)

        // Warm wood baseboards & colonial cornice trim
        drawBoxTransformed(0f, 0.18f, -4.82f, 12.2f, 0.36f, 0.14f, 0f, 0f, 0f, 0.30f, 0.18f, 0.10f)
        drawBoxTransformed(-6.02f, 0.18f, 0f, 0.14f, 0.36f, 10.0f, 0f, 0f, 0f, 0.30f, 0.18f, 0.10f)
        drawBoxTransformed(6.02f, 0.18f, 0f, 0.14f, 0.36f, 10.0f, 0f, 0f, 0f, 0.30f, 0.18f, 0.10f)
        // Framed route board / menu wall art behind counter
        drawBoxTransformed(0f, 2.75f, -4.76f, 3.8f, 1.3f, 0.10f, 0f, 0f, 0f, 0.12f, 0.16f, 0.22f)
        drawBoxTransformed(0f, 2.75f, -4.70f, 3.4f, 0.96f, 0.06f, 0f, 0f, 0f, 0.94f, 0.72f, 0.30f, emissive = 0.32f)
        // Side framed colonial paintings
        drawBoxTransformed(-3.8f, 2.65f, -4.76f, 1.35f, 1.0f, 0.08f, 0f, 0f, 0f, 0.28f, 0.16f, 0.10f)
        drawBoxTransformed(-3.8f, 2.65f, -4.71f, 1.12f, 0.78f, 0.05f, 0f, 0f, 0f, 0.16f, 0.52f, 0.72f, emissive = 0.18f)
        drawBoxTransformed(3.8f, 2.65f, -4.76f, 1.35f, 1.0f, 0.08f, 0f, 0f, 0f, 0.28f, 0.16f, 0.10f)
        drawBoxTransformed(3.8f, 2.65f, -4.71f, 1.12f, 0.78f, 0.05f, 0f, 0f, 0f, 0.78f, 0.38f, 0.22f, emissive = 0.18f)
        // Warm overhead pendant lamps
        for (lx in floatArrayOf(-3.2f, 0f, 3.2f)) {
            drawBoxTransformed(lx, 3.85f, -0.5f, 0.06f, 1.2f, 0.06f, 0f, 0f, 0f, 0.14f, 0.14f, 0.16f)
            drawBoxTransformed(lx, 3.20f, -0.5f, 0.62f, 0.26f, 0.62f, 0f, 0f, 0f, 1.0f, 0.88f, 0.58f, emissive = 0.92f)
        }

        // Interactive counter / furniture depending on interior type
        drawBoxTransformed(0f, 0.6f, -2.8f, 5.8f, 1.2f, 1.2f, 0f, 0f, 0f, 0.46f, 0.30f, 0.18f)
        drawBoxTransformed(0f, 1.22f, -2.8f, 6.0f, 0.10f, 1.32f, 0f, 0f, 0f, 0.68f, 0.48f, 0.30f)
        drawBoxTransformed(0f, 1.55f, -2.8f, 1.2f, 0.55f, 0.55f, 0f, 0f, 0f, 0.12f, 0.82f, 0.76f, emissive = 0.65f)
        // Framed wall signboard / route schedule board on back wall
        drawBoxTransformed(0f, 2.85f, -4.72f, 3.8f, 1.35f, 0.10f, 0f, 0f, 0f, 0.22f, 0.16f, 0.12f)
        drawBoxTransformed(0f, 2.85f, -4.66f, 3.45f, 1.05f, 0.06f, 0f, 0f, 0f, 0.10f, 0.56f, 0.62f, emissive = 0.52f)
        // Warm overhead pendant lamps casting cozy floor light pools
        for (lx in floatArrayOf(-3.2f, 0f, 3.2f)) {
            drawBoxTransformed(lx, 4.1f, -1.6f, 0.08f, 0.8f, 0.08f, 0f, 0f, 0f, 0.18f, 0.20f, 0.22f)
            drawBoxTransformed(lx, 3.62f, -1.6f, 0.65f, 0.22f, 0.65f, 0f, 0f, 0f, 0.98f, 0.82f, 0.48f, emissive = 0.95f)
            drawBoxTransformed(lx, 0.11f, -1.6f, 2.8f, 0.02f, 2.8f, 0f, 0f, 0f, 1.0f, 0.86f, 0.56f, emissive = 0.65f, alpha = 0.14f)
        }
        // Wooden counter stools along the front edge
        for (sx in floatArrayOf(-2.0f, -0.7f, 0.7f, 2.0f)) {
            drawBoxTransformed(sx, 0.36f, -1.85f, 0.16f, 0.72f, 0.16f, 0f, 0f, 0f, 0.28f, 0.20f, 0.14f)
            drawBoxTransformed(sx, 0.74f, -1.85f, 0.52f, 0.10f, 0.52f, 0f, 0f, 0f, 0.62f, 0.38f, 0.20f)
        }
        // Tables, stools & lush corner terracotta plants
        drawBoxTransformed(-3.4f, 0.45f, 0.6f, 1.8f, 0.9f, 1.2f, 0f, 0f, 0f, 0.60f, 0.38f, 0.22f)
        drawBoxTransformed(3.4f, 0.45f, 0.6f, 1.8f, 0.9f, 1.2f, 0f, 0f, 0f, 0.60f, 0.38f, 0.22f)
        for (tx in floatArrayOf(-5.2f, 5.2f)) {
            drawBoxTransformed(tx, 0.32f, -3.9f, 0.68f, 0.64f, 0.68f, 0f, 0f, 0f, 0.72f, 0.30f, 0.18f)
            drawBoxTransformed(tx, 0.96f, -3.9f, 0.92f, 0.88f, 0.92f, 0f, 0f, 0f, 0.14f, 0.52f, 0.24f)
            drawBoxTransformed(tx, 1.48f, -3.9f, 0.58f, 0.48f, 0.58f, 0f, 0f, 0f, 0.22f, 0.68f, 0.30f)
        }
        // Framed cultural wall poster on left wall & glowing exit sign above mat
        drawBoxTransformed(-6.86f, 2.35f, -0.4f, 0.08f, 1.35f, 1.95f, 0f, 0f, 0f, 0.24f, 0.17f, 0.12f)
        drawBoxTransformed(-6.80f, 2.35f, -0.4f, 0.04f, 1.05f, 1.62f, 0f, 0f, 0f, 0.16f, 0.58f, 0.64f, emissive = 0.28f)
        drawBoxTransformed(0f, 3.05f, 4.72f, 1.35f, 0.34f, 0.10f, 0f, 0f, 0f, 0.12f, 0.94f, 0.62f, emissive = 0.95f)
        // Exit mat glowing cyan
        drawBoxTransformed(0f, 0.12f, 4.3f, 2.8f, 0.08f, 1.2f, 0f, 0f, 0f, 0.10f, 0.92f, 0.82f, emissive = 0.9f, alpha = 0.65f)

        // NPC behind counter (business_man) & controllable player driver (casual_man)
        drawHumanCharacter(0f, -3.9f, 0f, 0f, 0f, 0.92f, 0.62f, 0.16f, hasCap = true, variant = 2)
        drawHumanCharacter(sim.interiorX, sim.interiorZ, sim.playerHeadingRad, sim.playerWalkPhase, sim.playerSpeed, 0.09f, 0.72f, 0.68f, hasCap = true, variant = 0)
    }

    private fun drawRain() {
        val count = sim.settings.graphicsQuality.rainCount.coerceAtMost(sim.rainDrops.size)
        val bx = if (sim.playerMode == PlayerMode.DRIVING) sim.busX else sim.playerX
        val bz = if (sim.playerMode == PlayerMode.DRIVING) sim.busZ else sim.playerZ
        val isStorm = sim.weather == WeatherType.STORM
        val streakTilt = if (isStorm) 20f else 10f
        val streakLenY = if (isStorm) 1.38f else 1.08f
        GLES20.glUniform1f(worldShader.uUseTex, 0f)
        GLES20.glUniform1f(worldShader.uEmissive, if (isStorm) 0.95f else 0.85f)
        GLES20.glUniform1f(worldShader.uAlpha, if (isStorm) 0.52f else 0.45f)
        GLES20.glUniform3f(worldShader.uColorTint, 0.78f, 0.88f, 1.0f)
        for (i in 0 until count) {
            val d = sim.rainDrops[i]
            VecMath.buildModelMatrix(modelMatrix, bx + d.x, d.y, bz + d.z, 0f, 0f, streakTilt, 1f, streakLenY, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            rainQuadMesh.draw(worldShader)
        }
        // Subtle shimmering rain splash flickers on wet asphalt around player/bus
        val splashCount = (count / 12).coerceIn(4, 14)
        for (s in 0 until splashCount) {
            val ph = ((frameTimeSec * 4.2f + s * 0.27f) % 1.0f)
            val ang = s * 2.39996f + frameTimeSec * 0.35f
            val rad = 3.5f + ((s * 7) % 18)
            val sx = bx + cos(ang) * rad
            val sz = bz + sin(ang) * rad
            val szScale = 0.18f + ph * 0.65f
            drawBoxTransformed(sx, 0.09f, sz, szScale, 0.02f, szScale, 0f, 0f, 0f, 0.82f, 0.90f, 1.0f, emissive = 0.6f, alpha = (1f - ph) * 0.24f)
        }
    }

    private fun drawDieselEngineBay(
        wx: Float,
        wy: Float,
        wz: Float,
        rotYDeg: Float,
        scale: Float,
        fanAngleDeg: Float,
        boost: Float,
        isCatYellow: Boolean = false,
        withHoodLid: Boolean = false,
        hoodLidY: Float = 2.4f,
        hoodLidPitchDeg: Float = -52f
    ) {
        gtCabinMesh.ensureBuilt()
        val vib = if (garagePreviewMode || sim.playerMode == PlayerMode.DRIVING) {
            sin(frameTimeSec * 48f) * 0.008f * (1f + boost * 0.55f)
        } else 0f

        fun engPart(
            mesh: MeshData?,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            em: Float = 0.06f,
            rxDeg: Float = 0f,
            ryDeg: Float = 0f,
            rzDeg: Float = 0f
        ) {
            if (mesh == null) return
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, wy + vib, wz)
            Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            mesh.draw(worldShader)
        }

        val blockR = if (isCatYellow) 0.92f else 0.22f
        val blockG = if (isCatYellow) 0.68f else 0.24f
        val blockB = if (isCatYellow) 0.12f else 0.27f
        val coverR = if (isCatYellow) 0.96f else 0.84f
        val coverG = if (isCatYellow) 0.72f else 0.10f
        val coverB = if (isCatYellow) 0.10f else 0.11f

        // 1. Cast-iron Inline-6 engine block & oil sump pan
        engPart(unitBoxMesh, 0f, -0.34f, 0f, 0.56f, 0.18f, 1.38f, 0.12f, 0.13f, 0.16f) // Oil sump
        engPart(unitBoxMesh, 0f, 0.0f, 0f, 0.62f, 0.54f, 1.44f, blockR, blockG, blockB) // Lower crankcase / I6 block
        engPart(unitBoxMesh, 0f, 0.34f, 0f, 0.56f, 0.20f, 1.42f, 0.28f, 0.30f, 0.34f) // Cylinder head deck

        // 2. Signature ribbed Cummins-Red / Cat-Yellow Valve Cover + Oil Fill Cap + Yellow Dipstick
        engPart(unitBoxMesh, 0f, 0.51f, 0f, 0.44f, 0.18f, 1.36f, coverR, coverG, coverB, em = 0.09f)
        for (rib in -2..2) {
            engPart(unitBoxMesh, rib * 0.075f, 0.605f, 0f, 0.024f, 0.022f, 1.30f, 0.86f, 0.88f, 0.92f)
        }
        engPart(gtCabinMesh.cylinderYMesh, 0f, 0.64f, 0.48f, 0.11f, 0.06f, 0.11f, 0.08f, 0.08f, 0.10f) // Oil fill cap
        engPart(gtCabinMesh.cylinderYMesh, 0.34f, 0.36f, 0.32f, 0.026f, 0.56f, 0.026f, 0.98f, 0.82f, 0.10f, rzDeg = -10f) // Dipstick tube
        engPart(gtCabinMesh.sphereMesh, 0.39f, 0.64f, 0.32f, 0.068f, 0.068f, 0.068f, 0.98f, 0.82f, 0.10f, em = 0.16f) // Dipstick pull ring

        // 3. Bosch HPCR Common-Rail fuel manifold + 6 stainless steel high-pressure injector lines
        engPart(gtCabinMesh.cylinderZMesh, -0.26f, 0.47f, 0f, 0.056f, 0.056f, 1.18f, 0.82f, 0.86f, 0.90f, em = 0.12f)
        for (cyl in 0 until 6) {
            val cz = -0.48f + cyl * 0.192f
            engPart(gtCabinMesh.cylinderYMesh, 0f, 0.625f, cz, 0.048f, 0.05f, 0.048f, 0.72f, 0.76f, 0.82f)
            engPart(unitBoxMesh, -0.13f, 0.56f, cz, 0.24f, 0.022f, 0.022f, 0.84f, 0.88f, 0.92f, rzDeg = -28f)
        }

        // 4. Front Cooling Pack (Aluminum Radiator + Charge Air Intercooler + Spinning 8-blade Fan + Serpentine Belt)
        engPart(unitBoxMesh, 0f, 0.16f, 1.06f, 1.04f, 0.82f, 0.14f, 0.54f, 0.58f, 0.64f) // Radiator aluminum core
        engPart(unitBoxMesh, 0f, 0.60f, 1.06f, 1.08f, 0.10f, 0.20f, 0.14f, 0.15f, 0.18f) // Top tank
        engPart(unitBoxMesh, 0f, -0.28f, 1.06f, 1.08f, 0.10f, 0.20f, 0.14f, 0.15f, 0.18f) // Bottom tank
        engPart(unitBoxMesh, 0f, 0.16f, 1.16f, 0.92f, 0.62f, 0.07f, 0.74f, 0.78f, 0.84f) // Front CAC intercooler
        // Fan hub + 8 spinning cooling fan blades
        engPart(gtCabinMesh.cylinderZMesh, 0f, 0.14f, 0.86f, 0.20f, 0.20f, 0.14f, 0.30f, 0.32f, 0.36f)
        for (b in 0 until 8) {
            val ang = fanAngleDeg + b * 45f
            engPart(unitBoxMesh, 0f, 0.14f, 0.88f, 0.09f, 0.74f, 0.028f, 0.10f, 0.12f, 0.15f, rzDeg = ang)
        }
        // Crank, water pump & Leece-Neville alternator pulleys + serpentine belt
        engPart(gtCabinMesh.cylinderZMesh, 0f, -0.14f, 0.76f, 0.22f, 0.22f, 0.08f, 0.22f, 0.24f, 0.28f, rzDeg = fanAngleDeg * 1.4f)
        engPart(gtCabinMesh.cylinderZMesh, -0.32f, 0.32f, 0.72f, 0.18f, 0.18f, 0.26f, 0.72f, 0.76f, 0.80f) // Alternator housing
        engPart(gtCabinMesh.cylinderZMesh, 0.32f, 0.06f, 0.74f, 0.14f, 0.14f, 0.10f, 0.20f, 0.22f, 0.26f, rzDeg = -fanAngleDeg * 1.8f)
        engPart(unitBoxMesh, -0.16f, 0.10f, 0.77f, 0.05f, 0.56f, 0.04f, 0.07f, 0.07f, 0.08f, rzDeg = 32f)
        engPart(unitBoxMesh, 0.16f, -0.04f, 0.77f, 0.05f, 0.38f, 0.04f, 0.07f, 0.07f, 0.08f, rzDeg = -52f)

        // 5. Driver's Side: 6-branch cast Exhaust Manifold + Glowing VGT Turbocharger Snail + Stainless Charge-Air Pipe
        val heatGlow = (boost / 1.85f).coerceIn(0f, 1f)
        val exhR = 0.38f + heatGlow * 0.56f
        val exhG = 0.22f + heatGlow * 0.14f
        val exhB = 0.18f
        for (cyl in 0 until 6) {
            val cz = -0.48f + cyl * 0.192f
            engPart(gtCabinMesh.cylinderZMesh, 0.36f, 0.28f, cz, 0.14f, 0.11f, 0.12f, exhR, exhG, exhB, em = heatGlow * 0.32f)
        }
        engPart(gtCabinMesh.cylinderZMesh, 0.43f, 0.26f, 0f, 0.12f, 0.12f, 1.16f, exhR, exhG, exhB, em = heatGlow * 0.36f)
        // VGT Turbocharger exhaust turbine snail (hot side) + compressor housing (aluminum cold side)
        engPart(gtCabinMesh.sphereMesh, 0.52f, 0.34f, -0.08f, 0.28f, 0.28f, 0.22f, exhR + 0.08f, exhG, exhB, em = heatGlow * 0.52f)
        engPart(gtCabinMesh.sphereMesh, 0.52f, 0.34f, 0.12f, 0.26f, 0.26f, 0.20f, 0.80f, 0.84f, 0.88f, em = 0.14f) // Cold compressor housing
        engPart(gtCabinMesh.cylinderZMesh, 0.52f, 0.34f, 0.22f, 0.12f, 0.12f, 0.08f, 0.18f, 0.20f, 0.24f, rzDeg = fanAngleDeg * 4.5f) // Spinning compressor nut
        engPart(unitBoxMesh, 0.52f, 0.52f, -0.04f, 0.14f, 0.16f, 0.16f, 0.14f, 0.16f, 0.20f) // VGT electronic actuator box
        // Polished aluminum charge-air intercooler pipe from turbo to front CAC + upper hose
        engPart(gtCabinMesh.cylinderZMesh, 0.50f, 0.52f, 0.56f, 0.11f, 0.11f, 0.88f, 0.84f, 0.88f, 0.92f, em = 0.16f)
        engPart(unitBoxMesh, 0.32f, 0.52f, 0.98f, 0.44f, 0.10f, 0.10f, 0.09f, 0.38f, 0.86f) // Blue silicone coupler hose!

        // 6. Passenger's Side: Intake Plenum, Dual Fuel Filters (water separator), ECM module, Air Filter Canister & Twin 12V Batteries
        engPart(unitBoxMesh, -0.35f, 0.26f, 0f, 0.18f, 0.18f, 1.24f, 0.66f, 0.70f, 0.75f) // Intake plenum
        engPart(gtCabinMesh.cylinderYMesh, -0.44f, 0.02f, 0.22f, 0.13f, 0.26f, 0.13f, 0.94f, 0.94f, 0.92f) // Fuel filter 1 (Fleetguard/Cat)
        engPart(gtCabinMesh.cylinderYMesh, -0.44f, 0.02f, 0.02f, 0.13f, 0.28f, 0.13f, 0.16f, 0.42f, 0.86f) // Water separator 2
        engPart(unitBoxMesh, -0.40f, -0.02f, -0.34f, 0.09f, 0.26f, 0.34f, 0.14f, 0.16f, 0.20f) // Cummins CM / ADEM ECM
        engPart(gtCabinMesh.cylinderZMesh, -0.68f, 0.44f, 0.38f, 0.28f, 0.28f, 0.54f, 0.11f, 0.12f, 0.15f) // Heavy-duty air filter canister
        // Twin heavy-duty 12V bus batteries with red/black terminals
        engPart(unitBoxMesh, -0.66f, -0.06f, -0.38f, 0.28f, 0.28f, 0.44f, 0.12f, 0.13f, 0.16f)
        engPart(unitBoxMesh, -0.66f, 0.10f, -0.24f, 0.08f, 0.06f, 0.08f, 0.92f, 0.14f, 0.14f, em = 0.22f) // + positive red cap
        engPart(unitBoxMesh, -0.66f, 0.10f, -0.50f, 0.08f, 0.06f, 0.08f, 0.18f, 0.20f, 0.24f) // - negative cap

        // 7. Chrome exhaust downpipe exiting rearward
        engPart(gtCabinMesh.cylinderZMesh, 0.56f, 0.12f, -0.52f, 0.12f, 0.12f, 0.68f, 0.78f, 0.80f, 0.84f, em = 0.08f)

        // Optional lifted fiberglass hood panel hinged open above the engine bay during gameplay!
        if (withHoodLid) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, hoodLidY, wz - 0.55f)
            Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, hoodLidPitchDeg, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.88f)
            Matrix.scaleM(modelMatrix, 0, 1.92f, 0.10f, 1.72f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, 0.82f, 0.08f, 0.09f)
            GLES20.glUniform1f(worldShader.uAlpha, 0.94f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, 0.08f)
            unitBoxMesh.draw(worldShader)
        }
    }

    private fun drawGaragePreview() {
        GLES20.glClearColor(0.05f, 0.08f, 0.12f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val angleRad = garageOrbitDeg * VecMath.DEG_TO_RAD
        val camDist = if (garageEngineView) 5.6f else 16.5f
        val camY = if (garageEngineView) 2.95f else 4.8f
        camPos[0] = sin(angleRad) * camDist
        camPos[1] = camY
        camPos[2] = cos(angleRad) * camDist
        Matrix.setLookAtM(viewMatrix, 0, camPos[0], camPos[1], camPos[2], 0f, if (garageEngineView) 1.48f else 1.55f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        worldShader.use()
        GLES20.glUniform3f(worldShader.uLightDir, 0.55f, 0.9f, 0.45f)
        GLES20.glUniform3f(worldShader.uLightColor, 1f, 0.96f, 0.90f)
        GLES20.glUniform3f(worldShader.uAmbientColor, 0.54f, 0.60f, 0.68f)
        GLES20.glUniform3f(worldShader.uFogColor, 0.05f, 0.08f, 0.12f)
        GLES20.glUniform1f(worldShader.uFogStart, 30f)
        GLES20.glUniform1f(worldShader.uFogEnd, 90f)
        GLES20.glUniform3fv(worldShader.uCameraPos, 1, camPos, 0)
        currentWorldWetness = 0.30f
        GLES20.glUniform1f(worldShader.uWetness, 0.30f)
        GLES20.glUniform1f(worldShader.uUltraQuality, 1.0f)
        GLES20.glUniform1i(worldShader.uTex, 0)

        // Upgraded Pro Studio Showroom Pedestal (double glowing cyan + amber accent strips + pulsing inner ring)
        val ringPulse = 0.72f + 0.28f * sin(frameTimeSec * 2.2f)
        drawBoxTransformed(0f, -0.30f, 0f, 28f, 0.6f, 28f, 0f, 0f, 0f, 0.07f, 0.10f, 0.15f)
        drawBoxTransformed(0f, -0.02f, 0f, 18.8f, 0.08f, 18.8f, 0f, 0f, 0f, 0.14f, 0.19f, 0.26f)
        drawBoxTransformed(0f, 0.02f, 0f, 17.8f, 0.05f, 17.8f, 0f, 0f, 0f, 0.09f, 0.78f, 0.72f, emissive = 0.78f, alpha = 0.42f * ringPulse)
        drawBoxTransformed(0f, 0.03f, 0f, 14.6f, 0.04f, 14.6f, 0f, 0f, 0f, 0.10f, 0.14f, 0.20f)
        drawBoxTransformed(-8.2f, 0.04f, 0f, 0.35f, 0.05f, 13.5f, 0f, 0f, 0f, 0.09f, 0.85f, 0.80f, emissive = 0.90f, alpha = 0.55f)
        drawBoxTransformed(8.2f, 0.04f, 0f, 0.35f, 0.05f, 13.5f, 0f, 0f, 0f, 0.96f, 0.64f, 0.14f, emissive = 0.90f, alpha = 0.55f)
        // Center soft under-chassis showroom reflection glow + rotating studio light-sweep accents
        drawBoxTransformed(0f, 0.045f, 0f, 6.2f, 0.02f, 12.6f, 0f, 0f, 0f, 0.12f, 0.84f, 0.82f, emissive = 0.75f, alpha = 0.12f * ringPulse)
        val sweepDeg = frameTimeSec * 18f
        drawBoxTransformed(0f, 0.048f, 0f, 15.2f, 0.01f, 0.26f, sweepDeg, 0f, 0f, 0.14f, 0.92f, 0.88f, emissive = 0.88f, alpha = 0.24f)
        drawBoxTransformed(0f, 0.048f, 0f, 0.26f, 0.01f, 15.2f, sweepDeg, 0f, 0f, 0.96f, 0.68f, 0.16f, emissive = 0.88f, alpha = 0.20f)
        // Overhead studio softbox light panels & glowing showroom corner pylons + base LED bollards
        for (px in floatArrayOf(-8.5f, 8.5f)) {
            for (pz in floatArrayOf(-8.5f, 8.5f)) {
                drawBoxTransformed(px, 2.2f, pz, 0.28f, 4.4f, 0.28f, 0f, 0f, 0f, 0.18f, 0.24f, 0.32f)
                drawBoxTransformed(px, 3.8f, pz, 0.36f, 0.65f, 0.36f, 0f, 0f, 0f, 0.14f, 0.90f, 0.86f, emissive = 0.95f)
                drawBoxTransformed(px, 0.18f, pz, 0.56f, 0.28f, 0.56f, 0f, 0f, 0f, 0.96f, 0.68f, 0.16f, emissive = 0.82f)
            }
        }
        drawBoxTransformed(0f, 6.2f, -3.5f, 9.5f, 0.14f, 1.4f, 0f, 0f, 0f, 0.96f, 0.98f, 1.0f, emissive = 0.95f)
        drawBoxTransformed(0f, 6.2f, 3.5f, 9.5f, 0.14f, 1.4f, 0f, 0f, 0f, 0.96f, 0.98f, 1.0f, emissive = 0.95f)
        // Architectural studio perimeter wall accent strips & vertical cool/warm side rim light bars
        drawBoxTransformed(0f, 1.8f, -13.6f, 22f, 0.14f, 0.14f, 0f, 0f, 0f, 0.09f, 0.85f, 0.80f, emissive = 0.85f, alpha = 0.65f)
        drawBoxTransformed(0f, 1.8f, 13.6f, 22f, 0.14f, 0.14f, 0f, 0f, 0f, 0.96f, 0.64f, 0.14f, emissive = 0.85f, alpha = 0.65f)
        drawBoxTransformed(-13.6f, 2.5f, 0f, 0.14f, 4.6f, 0.42f, 0f, 0f, 0f, 0.12f, 0.88f, 0.84f, emissive = 0.90f, alpha = 0.60f)
        drawBoxTransformed(13.6f, 2.5f, 0f, 0.14f, 4.6f, 0.42f, 0f, 0f, 0f, 0.98f, 0.70f, 0.22f, emissive = 0.90f, alpha = 0.60f)

        val spec = garagePreviewBus ?: sim.activeBusSpec ?: return
        if (garageEngineView) {
            // Standalone full-size spinning 3D Cummins ISB 6.7 / DT466 diesel engine showroom inspection!
            drawShadowBlob(0f, 0f, 4.2f, 5.2f, 0f, alpha = 0.56f, yOffset = 0.06f)
            drawBoxTransformed(0f, 0.42f, 0f, 2.2f, 0.78f, 2.6f, 0f, 0f, 0f, 0.12f, 0.16f, 0.22f)
            val isCat = spec.id != "urbano_gt42" && spec.bodyStyle != "CHICKEN" && spec.id.hashCode() % 2 == 0
            drawDieselEngineBay(
                wx = 0f, wy = 1.48f, wz = 0f,
                rotYDeg = 0f,
                scale = 1.92f,
                fanAngleDeg = frameTimeSec * 420f,
                boost = 0.65f + 0.55f * kotlin.math.abs(sin(frameTimeSec * 1.4f)),
                isCatYellow = isCat,
                withHoodLid = false
            )
            return
        }
        drawBusModel(
            spec = spec,
            x = 0f, z = 0f, headingRad = 0f,
            primaryHex = garagePreviewPrimaryHex,
            accentHex = garagePreviewAccentHex,
            lightsOn = true, braking = false,
            leftBlink = false, rightBlink = false,
            doorAnim = 0f, wheelSpin = 0f, steerVisual = 0f,
            pitchDeg = 0f, rollDeg = 0f
        )
    }

    companion object {
        // Natural textile color multipliers applied ONLY to shirt/jacket/pants primitives (never skin/eyes!)
        private val HUMAN_TOP_TINTS = arrayOf(
            floatArrayOf(1.00f, 1.00f, 1.00f), // original authored texture
            floatArrayOf(0.86f, 0.96f, 1.08f), // crisp sky-slate tint
            floatArrayOf(1.10f, 0.84f, 0.78f), // warm terracotta/coral tint
            floatArrayOf(0.82f, 1.06f, 0.88f), // soft sage/emerald tint
            floatArrayOf(1.08f, 1.00f, 0.76f), // warm ochre/sand tint
            floatArrayOf(0.98f, 0.84f, 1.06f), // muted plum/lavender tint
            floatArrayOf(0.76f, 0.80f, 0.88f), // charcoal-indigo tint
            floatArrayOf(1.12f, 0.92f, 0.82f)  // camel/apricot tint
        )

        private val HUMAN_PANTS_TINTS = arrayOf(
            floatArrayOf(1.00f, 1.00f, 1.00f),
            floatArrayOf(0.82f, 0.86f, 0.96f), // indigo denim
            floatArrayOf(0.78f, 0.78f, 0.80f), // dark slate
            floatArrayOf(0.96f, 0.90f, 0.78f), // warm khaki
            floatArrayOf(0.84f, 0.76f, 0.70f), // espresso brown
            floatArrayOf(0.92f, 0.94f, 0.98f), // light stone grey
            floatArrayOf(0.74f, 0.84f, 0.78f), // olive twill
            floatArrayOf(0.86f, 0.82f, 0.86f)  // charcoal plum
        )
    }
}
