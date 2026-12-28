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

    private var frameTimeSec: Float = 0f
    private var activeFogStart: Float = 60f
    private var activeFogEnd: Float = 260f
    private var viewportAspect: Float = 16f / 9f
    private var currentFovDeg: Float = 56f

    private fun glbPathForBus(busId: String): String = when (busId) {
        "urbano_gt42" -> "models/city_bus.glb"
        "chicken_quetzal" -> "models/vintage_bus.glb"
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

        worldShader = WorldShaderProgram()
        skyShader = SkyShaderProgram()
        skinnedShader = SkinnedShaderProgram()
        textures.createAll()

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
        // Raised concrete boarding pads under EVERY off-road bus shelter
        for (sh in w.busShelters) {
            val isSide = abs(sh.rotYDeg) == 90f
            val pw = if (isSide) 4.4f else 7.2f
            val pd = if (isSide) 7.2f else 4.4f
            sidewalkMb.addBox(sh.x, 0.055f, sh.z, pw, 0.09f, pd, 0.68f, 0.72f, 0.76f)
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
        // Keep simple painted boards for CITY_SIGN and CHECKPOINT markers
        for (s in w.signs) {
            if (s.kind.name == "STOP" || s.kind.name == "SPEED_LIMIT") continue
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
        val targetFov = if (sim.isPlaying && sim.playerMode == PlayerMode.DRIVING && sim.cameraMode == CameraMode.CHASE) {
            55f + speedNorm * 8.0f
        } else if (sim.playerMode == PlayerMode.DRIVING && sim.cameraMode == CameraMode.COCKPIT) {
            60f + speedNorm * 4.5f
        } else 56f
        currentFovDeg += (targetFov - currentFovDeg) * 0.08f
        Matrix.perspectiveM(projMatrix, 0, currentFovDeg, viewportAspect, 0.35f, 900f)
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
        GLES20.glUniform1f(worldShader.uWetness, wetness)
        GLES20.glUniform1f(worldShader.uUltraQuality, ultraFactor)
        GLES20.glUniform1i(worldShader.uTex, 0)

        // Draw static textured world (layered to prevent z-fighting)
        drawMesh(groundMesh, textures.grassId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(lakeMesh, textures.waterId, useTex = true, emissive = 0.08f, alpha = 0.94f)
        drawMesh(asphaltRoadsMesh, textures.asphaltId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(cobbleRoadsMesh, textures.cobbleId, useTex = true, emissive = 0f, alpha = 1f)
        drawMesh(sidewalksMesh, 0, useTex = false, emissive = 0f, alpha = 1f)
        drawMesh(crosswalksMesh, 0, useTex = false, emissive = 0.08f, alpha = 1f)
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
                braking = sim.controls.brake > 0.12f,
                leftBlink = (sim.leftSignal || sim.hazardsOn) && sim.signalBlinkOn,
                rightBlink = (sim.rightSignal || sim.hazardsOn) && sim.signalBlinkOn,
                doorAnim = sim.doorAnim,
                wheelSpin = sim.wheelSpinRad,
                steerVisual = sim.steerVisual,
                pitchDeg = sim.bodyPitchDeg,
                rollDeg = sim.bodyRollDeg
            )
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
        sunColor[0] = (VecMath.lerp(0.28f, 1.0f, dayFactor) + warm * 0.2f) * weatherDim + sim.lightningFlash * 0.9f
        sunColor[1] = (VecMath.lerp(0.32f, 0.96f, dayFactor) - warm * 0.12f) * weatherDim + sim.lightningFlash * 0.9f
        sunColor[2] = (VecMath.lerp(0.50f, 0.88f, dayFactor) - warm * 0.28f) * weatherDim + sim.lightningFlash

        ambientColor[0] = VecMath.lerp(0.22f, 0.56f, dayFactor) * weatherDim + sim.lightningFlash * 0.4f
        ambientColor[1] = VecMath.lerp(0.25f, 0.58f, dayFactor) * weatherDim + sim.lightningFlash * 0.4f
        ambientColor[2] = VecMath.lerp(0.38f, 0.64f, dayFactor) * weatherDim + sim.lightningFlash * 0.5f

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
        } else {
            val h = sim.busHeadingRad
            val yaw = h + sim.camYawOffset
            when (sim.cameraMode) {
                CameraMode.CHASE -> {
                    val dist = (sim.activeBusSpec?.length ?: 10f) * 1.48f
                    val pitchRad = sim.camPitchDeg.coerceIn(6f, 32f) * VecMath.DEG_TO_RAD
                    eyeX = sim.busX - sin(yaw) * cos(pitchRad) * dist
                    eyeY = 3.8f + sin(pitchRad) * dist * 0.55f
                    eyeZ = sim.busZ - cos(yaw) * cos(pitchRad) * dist
                    lookX = sim.busX + sin(h) * 6f
                    lookY = 2.1f
                    lookZ = sim.busZ + cos(h) * 6f
                }
                CameraMode.COCKPIT -> {
                    val sw = activeBusModel?.steeringWheelPos
                    val frontOff = if (sw != null) sw[2] - 0.50f else 4.48f
                    val driverSideX = sw?.get(0) ?: 0.62f
                    val eyeHeight = if (sw != null) sw[1] + 0.62f else 1.98f
                    eyeX = sim.busX + sin(h) * frontOff + cos(h) * driverSideX
                    eyeY = eyeHeight
                    eyeZ = sim.busZ + cos(h) * frontOff - sin(h) * driverSideX
                    lookX = eyeX + sin(yaw) * 28f
                    lookY = eyeY - 0.52f
                    lookZ = eyeZ + cos(yaw) * 28f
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
            val amp = sim.cameraShake * 0.42f + sim.cobbleVib * 0.14f
            if (amp > 0.002f) {
                val t = (System.nanoTime() / 1_000_000_000.0).toFloat()
                shakeX = sin(t * 47.0f) * amp * 0.65f
                shakeY = cos(t * 59.0f) * amp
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

    private fun drawShadowBlob(x: Float, z: Float, w: Float, d: Float, rotYDeg: Float) {
        VecMath.buildModelMatrix(modelMatrix, x, 0.05f, z, rotYDeg, 0f, 0f, w, 1f, d)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(worldShader.uColorTint, 1f, 1f, 1f)
        GLES20.glUniform1f(worldShader.uAlpha, 0.65f)
        GLES20.glUniform1f(worldShader.uUseTex, 1f)
        GLES20.glUniform1f(worldShader.uEmissive, 0.9f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.shadowBlobId)
        shadowPlaneMesh.draw(worldShader)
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

        // Real 3D Stop & Speed Limit signs
        for (s in sim.world.signs) {
            if (!isVisible(s.x, s.z, propDist, 8f)) continue
            val m = when (s.kind.name) {
                "STOP" -> stopSignModel
                "SPEED_LIMIT" -> speedLimitSignModel
                else -> null
            } ?: continue
            m.draw(worldShader, s.x, 0.02f, s.z, s.rotYDeg, 1.15f, vpMatrix, modelMatrix, mvpMatrix, nightFactor)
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

        drawShadowBlob(x, z, wid * 1.48f, len * 1.18f, yDeg)

        val glbBus = if (garagePreviewMode) ensureGarageBusModel(spec.id) else ensureActiveBusModel(spec.id)
        if (glbBus != null) {
            val isDefaultColor = primaryHex.equals(spec.defaultPrimaryColor, ignoreCase = true)
            val tintRgb = if (isDefaultColor) null else VecMath.hexToRgb(primaryHex)
            val spinDeg = wheelSpin * VecMath.RAD_TO_DEG
            val steerDeg = -steerVisual * 26f
            val wheelSteerAnim = steerVisual * 115f
            val isDark = sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f
            val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else 0.15f

            glbBus.draw(
                shader = worldShader,
                worldX = x,
                worldY = 0.02f,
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
                liveryTint = tintRgb
            ) { nodeName, outM ->
                when (nodeName) {
                    "Wheel_Front_L" -> {
                        Matrix.rotateM(outM, 0, steerDeg, 0f, 1f, 0f)
                        Matrix.rotateM(outM, 0, spinDeg, 1f, 0f, 0f)
                    }
                    "Wheel_Front_R" -> {
                        Matrix.rotateM(outM, 0, steerDeg, 0f, 1f, 0f)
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

            // Render seated driver + visibly seated passengers INSIDE the bus cabin!
            if (!garagePreviewMode) {
                drawSeatedBusPassengers(spec, x, z, headingRad, pitchDeg, rollDeg)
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
            if (!garagePreviewMode && (lightsOn || isDark)) {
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

            // Crisp illuminated front route destination LED matrix strip
            if (!garagePreviewMode) {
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

            // Dynamic diesel exhaust puffs from rear-left pipe scaled to throttle load
            if (!garagePreviewMode && sim.playerMode == PlayerMode.DRIVING && sim.fuelRatio > 0.005f && sim.controls.throttle > 0.22f) {
                val puffIntensity = (sim.controls.throttle * 0.36f).coerceIn(0.1f, 0.36f)
                val puffCount = if (sim.controls.throttle > 0.65f) 3 else 2
                for (p in 0 until puffCount) {
                    val ph = ((frameTimeSec * 2.5f + p * (1f / puffCount)) % 1.0f)
                    val ex = x - sinH * (len * 0.52f + ph * 2.8f) - cosH * (wid * 0.32f)
                    val ez = z - cosH * (len * 0.52f + ph * 2.8f) + sinH * (wid * 0.32f)
                    val sz = 0.28f + ph * (0.72f + sim.controls.throttle * 0.28f)
                    val tint = 0.52f - sim.controls.throttle * 0.10f
                    drawBoxTransformed(ex, 0.42f + ph * 0.72f, ez, sz, sz * 0.7f, sz, frameTimeSec * 28f, 0f, 0f, tint, tint + 0.02f, tint + 0.06f, emissive = 0.05f, alpha = (1f - ph) * puffIntensity)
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

        fun cabinPart(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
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
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, 0.12f)
            unitBoxMesh.draw(worldShader)
        }

        fun drawSeatedFigure(lx: Float, ly: Float, lz: Float, sr: Float, sg: Float, sb: Float, hr: Float, hg: Float, hb: Float, hasCap: Boolean = false) {
            // Seated thighs/legs
            cabinPart(lx, ly - 0.12f, lz + 0.16f, 0.36f, 0.18f, 0.38f, 0.16f, 0.20f, 0.28f)
            // Torso & shoulders
            cabinPart(lx, ly + 0.18f, lz - 0.02f, 0.40f, 0.48f, 0.24f, sr, sg, sb)
            // Head
            cabinPart(lx, ly + 0.56f, lz + 0.02f, 0.26f, 0.28f, 0.26f, hr, hg, hb)
            // Hair / Driver cap
            if (hasCap) {
                cabinPart(lx, ly + 0.72f, lz + 0.06f, 0.28f, 0.09f, 0.34f, 0.08f, 0.20f, 0.34f)
            } else {
                cabinPart(lx, ly + 0.71f, lz + 0.0f, 0.27f, 0.09f, 0.27f, 0.16f, 0.12f, 0.10f)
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

        // Seated Driver behind steering wheel
        if (showDriver) {
            val sw = activeBusModel?.steeringWheelPos
            val dx = sw?.get(0) ?: 0.62f
            val dz = if (sw != null) sw[2] - 0.56f else len * 0.38f
            val dy = if (sw != null) sw[1] - 0.18f else seatY
            drawSeatedFigure(dx, dy, dz, 0.09f, 0.70f, 0.66f, 0.84f, 0.66f, 0.52f, hasCap = true)
        }

        // Seated Passengers visibly riding along both sides of the bus cabin!
        val count = sim.seatedPassengersCount.coerceIn(0, 14)
        if (count <= 0) return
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
        val startZ = len * 0.18f
        val rowStep = (len * 0.56f / 7f).coerceIn(0.82f, 1.25f)
        val sideX = (wid * 0.28f).coerceAtMost(0.76f)
        for (i in 0 until count) {
            val row = i / 2
            val isLeft = (i % 2 == 0)
            val lx = if (isLeft) sideX else -sideX
            val lz = startZ - row * rowStep
            val sh = shirtColors[i % shirtColors.size]
            val sk = skinColors[i % skinColors.size]
            val deckBoost = if (spec.bodyStyle == "DOUBLE_DECK" && i >= 8) 1.52f else 0f
            drawSeatedFigure(lx, seatY + deckBoost, lz, sh[0], sh[1], sh[2], sk[0], sk[1], sk[2])
        }
    }

    private fun drawCockpitInterior(spec: BusSpec) {
        val h = sim.busHeadingRad
        val yDeg = h * VecMath.RAD_TO_DEG
        val theme = sim.interiorTheme
        val dashR = ((theme.dashHex shr 16) and 0xFF) / 255f
        val dashG = ((theme.dashHex shr 8) and 0xFF) / 255f
        val dashB = (theme.dashHex and 0xFF) / 255f
        val trimR = ((theme.trimHex shr 16) and 0xFF) / 255f
        val trimG = ((theme.trimHex shr 8) and 0xFF) / 255f
        val trimB = (theme.trimHex and 0xFF) / 255f

        val front = spec.length * 0.44f
        val baseY = spec.height * 0.56f

        fun dashPart(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, rotZ: Float, r: Float, g: Float, b: Float, em: Float = 0f) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sim.busX, 0f, sim.busZ)
            Matrix.rotateM(modelMatrix, 0, yDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, lx, baseY + ly, front + lz)
            if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldShader.uColorTint, r, g, b)
            GLES20.glUniform1f(worldShader.uAlpha, 1f)
            GLES20.glUniform1f(worldShader.uUseTex, 0f)
            GLES20.glUniform1f(worldShader.uEmissive, em)
            unitBoxMesh.draw(worldShader)
        }

        // Dashboard deck, A-pillars & tinted upper sun-visor strip
        dashPart(0f, -0.18f, 0f, spec.width, 0.58f, 0.8f, 0f, dashR, dashG, dashB)
        dashPart(-spec.width * 0.47f, 0.72f, 0.1f, 0.14f, 1.4f, 0.14f, 0f, dashR * 0.8f, dashG * 0.8f, dashB * 0.8f)
        dashPart(spec.width * 0.47f, 0.72f, 0.1f, 0.14f, 1.4f, 0.14f, 0f, dashR * 0.8f, dashG * 0.8f, dashB * 0.8f)
        dashPart(0f, 1.32f, 0.08f, spec.width * 0.96f, 0.18f, 0.12f, 0f, 0.06f, 0.08f, 0.11f)
        // Glowing digital instrument screen + dynamic amber RPM strip + fuel bar LED
        dashPart(-0.55f, 0.16f, -0.12f, 0.62f, 0.18f, 0.08f, 0f, 0.10f, 0.85f, 0.82f, em = 0.85f)
        val rpmColorR = if (sim.rpmRatio > 0.82f) 1.0f else if (sim.rpmRatio > 0.58f) 1.0f else 0.12f
        val rpmColorG = if (sim.rpmRatio > 0.82f) 0.18f else if (sim.rpmRatio > 0.58f) 0.72f else 0.90f
        dashPart(-0.55f, 0.27f, -0.11f, (0.52f * sim.rpmRatio.coerceIn(0.15f, 1f)), 0.04f, 0.06f, 0f, rpmColorR, rpmColorG, 0.16f, em = 0.95f)
        val lowFuel = sim.fuelRatio < 0.25f
        dashPart(-0.55f, 0.05f, -0.11f, (0.48f * sim.fuelRatio.coerceIn(0.08f, 1f)), 0.03f, 0.06f, 0f, if (lowFuel) 1.0f else 0.12f, if (lowFuel) 0.24f else 0.92f, if (lowFuel) 0.12f else 0.44f, em = 0.92f)
        // Center infotainment GPS tablet on dashboard
        dashPart(0.24f, 0.22f, -0.14f, 0.48f, 0.30f, 0.05f, 0f, 0.08f, 0.10f, 0.14f)
        dashPart(0.24f, 0.22f, -0.16f, 0.42f, 0.24f, 0.02f, 0f, 0.08f, 0.62f, 0.78f, em = 0.72f)
        dashPart(0.24f, 0.24f, -0.175f, 0.28f, 0.03f, 0.01f, 18f, 0.16f, 0.96f, 0.62f, em = 0.95f)
        // Blinking dashboard left/right turn-signal, headlight & low-fuel indicator LEDs
        if ((sim.leftSignal || sim.hazardsOn) && sim.signalBlinkOn) {
            dashPart(-0.80f, 0.27f, -0.11f, 0.08f, 0.05f, 0.06f, 0f, 0.12f, 0.95f, 0.42f, em = 1.0f)
        }
        if ((sim.rightSignal || sim.hazardsOn) && sim.signalBlinkOn) {
            dashPart(-0.30f, 0.27f, -0.11f, 0.08f, 0.05f, 0.06f, 0f, 0.12f, 0.95f, 0.42f, em = 1.0f)
        }
        if (sim.lightsOn) {
            dashPart(-0.68f, 0.33f, -0.11f, 0.07f, 0.04f, 0.06f, 0f, 0.24f, 0.74f, 1.0f, em = 1.0f)
        }
        if (lowFuel && sim.signalBlinkOn) {
            dashPart(-0.42f, 0.33f, -0.11f, 0.07f, 0.04f, 0.06f, 0f, 1.0f, 0.56f, 0.08f, em = 1.0f)
        }
        // Overhead interior rear-view mirror housing, mounting stalk & reflective glass
        dashPart(0f, 1.24f, 0.02f, 0.05f, 0.14f, 0.05f, 0f, 0.10f, 0.12f, 0.15f)
        dashPart(0f, 1.14f, 0.00f, 0.44f, 0.12f, 0.06f, 0f, 0.09f, 0.11f, 0.14f)
        dashPart(0f, 1.14f, -0.032f, 0.39f, 0.09f, 0.01f, 0f, 0.34f, 0.50f, 0.62f, em = 0.28f)
        // Passenger-side digital fare-box LED display & ticket printer casing
        dashPart(0.84f, 0.12f, -0.10f, 0.30f, 0.24f, 0.22f, 0f, 0.10f, 0.12f, 0.15f)
        dashPart(0.84f, 0.18f, -0.21f, 0.22f, 0.06f, 0.02f, 0f, 0.12f, 0.96f, 0.58f, em = 0.90f)
        // Trim strip (brightens subtly with lights/night) + steering column shaft
        val dashAmbient = if (sim.lightsOn || sim.timeOfDay < 6.4f || sim.timeOfDay > 18.2f) 0.72f else 0.25f
        dashPart(0f, 0.12f, -0.15f, spec.width * 0.92f, 0.06f, 0.06f, 0f, trimR, trimG, trimB, em = dashAmbient)
        dashPart(-0.55f, 0.04f, -0.32f, 0.14f, 0.14f, 0.36f, 0f, 0.14f, 0.16f, 0.20f)
        // Animated rotating 3D steering wheel in cockpit with center hub & amber top marker
        val wheelRot = -sim.steerVisual * 115f
        dashPart(-0.55f, 0.12f, -0.50f, 0.58f, 0.09f, 0.09f, wheelRot, 0.12f, 0.14f, 0.16f)
        dashPart(-0.55f, 0.12f, -0.50f, 0.09f, 0.58f, 0.09f, wheelRot, 0.16f, 0.18f, 0.20f)
        dashPart(-0.55f, 0.12f, -0.51f, 0.15f, 0.15f, 0.07f, wheelRot, trimR * 0.7f, trimG * 0.7f, trimB * 0.7f, em = 0.25f)
        val topOffX = -sin(wheelRot * Math.PI.toFloat() / 180f) * 0.26f
        val topOffY = cos(wheelRot * Math.PI.toFloat() / 180f) * 0.26f
        dashPart(-0.55f + topOffX, 0.12f + topOffY, -0.515f, 0.08f, 0.06f, 0.06f, wheelRot, 0.98f, 0.68f, 0.10f, em = 0.85f)
        // Animated dual opposing windshield wipers sweeping rain
        val wiperAngle = sin(sim.wiperPhase) * 44f
        dashPart(-0.38f, 0.45f, 0.34f, 0.05f, 0.80f, 0.05f, wiperAngle, 0.09f, 0.10f, 0.12f)
        dashPart(0.48f, 0.45f, 0.34f, 0.05f, 0.80f, 0.05f, -wiperAngle, 0.09f, 0.10f, 0.12f)
    }

    private fun drawTrafficVehicles(isDark: Boolean) {
        val sirenFlash = ((System.nanoTime() / 160_000_000L) % 2L) == 0L
        val nightFactor = if (isDark || sim.weather == WeatherType.STORM) 1.0f else 0.12f
        val wheelSpinDeg = frameTimeSec * 360f
        val trafficDist = minOf(sim.settings.graphicsQuality.drawDistance, 240f)
        for ((idx, v) in sim.traffic.withIndex()) {
            if (!isVisible(v.x, v.z, trafficDist, 14f)) continue
            val yDeg = v.headingRad * VecMath.RAD_TO_DEG
            val spin = (wheelSpinDeg * (v.speed / 9f)) % 360f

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
                TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> boxTruckModel
                TrafficKind.POLICE -> policeCarModel
                TrafficKind.AMBULANCE, TrafficKind.MICROBUS -> deliveryVanModel
            }

            if (model != null) {
                val len = if (v.kind == TrafficKind.TRUCK || v.kind == TrafficKind.FIRE_TRUCK) 7.0f else if (v.kind == TrafficKind.MICROBUS || v.kind == TrafficKind.AMBULANCE) 5.5f else 4.9f
                val wid = if (v.kind == TrafficKind.TRUCK || v.kind == TrafficKind.FIRE_TRUCK) 2.4f else 1.95f
                drawShadowBlob(v.x, v.z, wid * 1.35f, len * 1.12f, yDeg)
                val tint = when (v.kind) {
                    TrafficKind.POLICE -> null
                    TrafficKind.SEDAN -> if (model === taxiModel) null else floatArrayOf(v.r, v.g, v.b)
                    TrafficKind.FIRE_TRUCK -> floatArrayOf(0.88f, 0.12f, 0.12f)
                    TrafficKind.AMBULANCE -> floatArrayOf(0.96f, 0.96f, 0.98f)
                    else -> floatArrayOf(v.r, v.g, v.b)
                }
                model.draw(
                    shader = worldShader,
                    worldX = v.x,
                    worldY = 0.02f,
                    worldZ = v.z,
                    rotYDeg = yDeg,
                    scale = 1.0f,
                    vpMatrix = vpMatrix,
                    scratchModel = modelMatrix,
                    scratchMvp = mvpMatrix,
                    nightFactor = nightFactor,
                    lightsOn = isDark,
                    braking = v.speed < 0.8f,
                    liveryTint = tint,
                    sirenRedOn = v.kind == TrafficKind.POLICE && sirenFlash,
                    sirenBlueOn = v.kind == TrafficKind.POLICE && !sirenFlash
                ) { nodeName, outM ->
                    if (nodeName.startsWith("Wheel_")) {
                        Matrix.rotateM(outM, 0, spin, 1f, 0f, 0f)
                    }
                }
                // Roof emergency lightbar for Ambulance / Fire Truck (police car has built-in LightRed/LightBlue!)
                if (v.kind == TrafficKind.AMBULANCE || v.kind == TrafficKind.FIRE_TRUCK) {
                    val barY = if (v.kind == TrafficKind.FIRE_TRUCK) 3.45f else 2.45f
                    val rCol = if (sirenFlash) floatArrayOf(1f, 0.12f, 0.12f) else floatArrayOf(0.12f, 0.48f, 1f)
                    drawBoxTransformed(v.x, barY, v.z, 1.15f, 0.24f, 0.36f, yDeg, 0f, 0f, rCol[0], rCol[1], rCol[2], emissive = 1f)
                }
                // Flanking red/blue strobe ground wash pools on moving emergency vehicles
                val isEmergency = v.kind == TrafficKind.POLICE || v.kind == TrafficKind.AMBULANCE || v.kind == TrafficKind.FIRE_TRUCK
                if (isEmergency && VecMath.dist2D(v.x, v.z, camPos[0], camPos[2]) < 110f) {
                    val sinE = sin(v.headingRad)
                    val cosE = cos(v.headingRad)
                    val sideOff = wid * 1.15f
                    val sr = if (sirenFlash) 1f else 0.12f
                    val sb = if (sirenFlash) 0.16f else 1f
                    drawBoxTransformed(v.x + cosE * sideOff, 0.11f, v.z - sinE * sideOff, 2.8f, 0.03f, 4.4f, yDeg, 0f, 0f, sr, 0.14f, sb, emissive = 1.0f, alpha = if (isDark) 0.28f else 0.14f)
                    drawBoxTransformed(v.x - cosE * sideOff, 0.11f, v.z + sinE * sideOff, 2.8f, 0.03f, 4.4f, yDeg, 0f, 0f, sb, 0.14f, sr, emissive = 1.0f, alpha = if (isDark) 0.28f else 0.14f)
                }
                // Night twin headlight ground beams + rear red taillight/brake asphalt glow
                if (!v.crashed && VecMath.dist2D(v.x, v.z, camPos[0], camPos[2]) < 120f) {
                    val sinV = sin(v.headingRad)
                    val cosV = cos(v.headingRad)
                    if (isDark) {
                        val beamDist = len * 0.5f + 4.4f
                        val hOff = wid * 0.34f
                        drawBoxTransformed(v.x + sinV * beamDist + cosV * hOff, 0.11f, v.z + cosV * beamDist - sinV * hOff, wid * 0.42f, 0.03f, 8.6f, yDeg, 0f, 0f, 1.0f, 0.94f, 0.74f, emissive = 0.88f, alpha = 0.14f)
                        drawBoxTransformed(v.x + sinV * beamDist - cosV * hOff, 0.11f, v.z + cosV * beamDist + sinV * hOff, wid * 0.42f, 0.03f, 8.6f, yDeg, 0f, 0f, 1.0f, 0.94f, 0.74f, emissive = 0.88f, alpha = 0.14f)
                    }
                    val isBraking = v.speed < 0.8f
                    if (isDark || isBraking) {
                        val tailDist = len * 0.5f + 1.15f
                        val tailAlpha = if (isBraking) 0.30f else 0.14f
                        drawBoxTransformed(v.x - sinV * tailDist, 0.10f, v.z - cosV * tailDist, wid * 1.12f, 0.03f, if (isBraking) 2.8f else 1.8f, yDeg, 0f, 0f, 1.0f, 0.12f, 0.10f, emissive = 0.95f, alpha = tailAlpha)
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
                drawShadowBlob(u.x, u.z, wid * 1.32f, len * 1.12f, yDeg)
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
        for (bp in sim.boardingPassengers) {
            if (bp.stage == com.example.engine.world.PassengerStage.BOARDED) continue
            if (!isVisible(bp.x, bp.z, 130f, 10f)) continue
            drawHumanCharacter(
                x = bp.x, z = bp.z, headingRad = bp.headingRad,
                walkPhase = bp.walkPhase, moveSpeed = bp.speed,
                shirtR = 0.85f, shirtG = 0.85f, shirtB = 0.85f,
                hasCap = false,
                variant = bp.variant,
                worldY = bp.y
            )
            drawnHumans++
        }

        // 2. Realistic sidewalk pedestrians + injured accident pedestrians lying flat!
        for (p in sim.pedestrians) {
            val isInjured = p.walkState == com.example.engine.world.PedestrianWalkState.INJURED
            if (!isInjured && drawnHumans >= maxHumans) continue
            if (!isVisible(p.x, p.z, 115f, 10f)) continue
            drawHumanCharacter(
                x = p.x, z = p.z, headingRad = p.headingRad,
                walkPhase = p.walkPhase, moveSpeed = if (isInjured) 0f else p.currentSpeed,
                shirtR = p.shirtR, shirtG = p.shirtG, shirtB = p.shirtB,
                hasCap = p.isOfficer,
                variant = if (p.isOfficer) 8 else p.variant,
                worldY = if (isInjured) 0.22f else 0.02f,
                pitchDeg = if (isInjured) 90f else 0f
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
                floatArrayOf(2f, -18f, -0.5f, 7f)     // runner_woman jogging near plaza
            )
            for (c in crew) {
                if (drawnHumans >= maxHumans) break
                if (!isVisible(c[0], c[1], 95f, 8f)) continue
                val v = c[3].toInt()
                val jog = if (v == 7) 4.2f else 0f
                val phase = if (v == 7) frameTimeSec * 11.5f else 0f
                drawHumanCharacter(
                    x = c[0], z = c[1], headingRad = c[2],
                    walkPhase = phase, moveSpeed = jog,
                    shirtR = 0.8f, shirtG = 0.8f, shirtB = 0.8f,
                    hasCap = false,
                    variant = v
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

    private fun drawHumanCharacter(
        x: Float, z: Float, headingRad: Float,
        walkPhase: Float, moveSpeed: Float,
        shirtR: Float, shirtG: Float, shirtB: Float,
        hasCap: Boolean,
        variant: Int = 0, // 0=casual_man, 1=casual_woman, 2=business_man, 3=soldier, 4=doctor, 5=business_woman, 6=construction_worker, 7=runner_woman, 8=patrol_officer, 9=traffic_officer, 10=fire_captain, 11=station_firefighter
        worldY: Float = 0.02f,
        pitchDeg: Float = 0f
    ) {
        val yDeg = headingRad * VecMath.RAD_TO_DEG
        if (worldY < 0.25f) {
            drawShadowBlob(x, z, if (pitchDeg != 0f) 1.4f else 0.9f, if (pitchDeg != 0f) 1.8f else 0.9f, yDeg)
        }

        val skinned = when (variant) {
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
            else -> driverModel
        }
        if (skinned != null) {
            val clip = when {
                pitchDeg != 0f -> "Idle"
                moveSpeed > 3.2f -> "Run"
                moveSpeed > 0.28f -> "Walk"
                else -> "Idle"
            }
            val animT = if (clip == "Idle") {
                frameTimeSec + (x * 0.13f + z * 0.19f)
            } else {
                // Exact cycle timing synchronized with footstep phase so feet never skate
                (walkPhase / 6.28318f) * if (clip == "Run") 0.68f else 0.98f
            }
            skinned.draw(
                shader = skinnedShader,
                worldX = x,
                worldY = worldY,
                worldZ = z,
                rotYDeg = yDeg,
                scale = 1.0f,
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
                pitchDeg = pitchDeg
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

    private fun drawGaragePreview() {
        GLES20.glClearColor(0.05f, 0.08f, 0.12f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val angleRad = garageOrbitDeg * VecMath.DEG_TO_RAD
        camPos[0] = sin(angleRad) * 16.5f
        camPos[1] = 4.8f
        camPos[2] = cos(angleRad) * 16.5f
        Matrix.setLookAtM(viewMatrix, 0, camPos[0], camPos[1], camPos[2], 0f, 1.55f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        worldShader.use()
        GLES20.glUniform3f(worldShader.uLightDir, 0.55f, 0.9f, 0.45f)
        GLES20.glUniform3f(worldShader.uLightColor, 1f, 0.96f, 0.90f)
        GLES20.glUniform3f(worldShader.uAmbientColor, 0.54f, 0.60f, 0.68f)
        GLES20.glUniform3f(worldShader.uFogColor, 0.05f, 0.08f, 0.12f)
        GLES20.glUniform1f(worldShader.uFogStart, 30f)
        GLES20.glUniform1f(worldShader.uFogEnd, 90f)
        GLES20.glUniform3fv(worldShader.uCameraPos, 1, camPos, 0)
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
}
