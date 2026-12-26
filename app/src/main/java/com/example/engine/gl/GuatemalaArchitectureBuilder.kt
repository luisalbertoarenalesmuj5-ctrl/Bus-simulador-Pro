package com.example.engine.gl

import com.example.engine.world.GuatemalaWorld
import kotlin.math.cos
import kotlin.math.sin

/**
 * Builds high-detail, photo-accurate 3D Guatemalan cultural architecture straight into
 * batched static meshes (zero extra draw calls!) so every city reflects its real heritage:
 *  - Antigua Guatemala: Arco de Santa Catalina, Iglesia de La Merced baroque facade,
 *    life-size colorful colonial row houses with teja de barro roofs, rejas, balconies & bougainvillea.
 *  - Petén / Mundo Maya: Templo I del Gran Jaguar (Tikal) stepped pyramid + carved stelae plaza.
 *  - Quetzaltenango (Xela): Neoclassical Teatro/Palacio Altense colonnade.
 *  - All regions: Colorful Maya típico market stalls & elevated papel picado festival banners.
 */
object GuatemalaArchitectureBuilder {

    // Authentic UNESCO Antigua Guatemala colonial lime-wash palette
    private val ANTIGUA_YELLOW = floatArrayOf(0.95f, 0.74f, 0.17f)
    private val ANTIGUA_OCHRE = floatArrayOf(0.89f, 0.56f, 0.22f)
    private val ANTIGUA_TERRACOTTA = floatArrayOf(0.82f, 0.34f, 0.24f)
    private val ANTIGUA_CORAL = floatArrayOf(0.90f, 0.45f, 0.36f)
    private val ANTIGUA_BLUSH = floatArrayOf(0.92f, 0.68f, 0.66f)
    private val ANTIGUA_CREAM = floatArrayOf(0.95f, 0.91f, 0.80f)
    private val ANTIGUA_TURQUOISE = floatArrayOf(0.18f, 0.64f, 0.66f)
    private val ANTIGUA_SAGE = floatArrayOf(0.56f, 0.70f, 0.54f)
    private val ANTIGUA_WHITE_TRIM = floatArrayOf(0.97f, 0.95f, 0.91f)
    private val ANTIGUA_TILE_RED = floatArrayOf(0.64f, 0.25f, 0.15f)
    private val ANTIGUA_TILE_DARK = floatArrayOf(0.50f, 0.19f, 0.12f)
    private val WOOD_CEDAR = floatArrayOf(0.30f, 0.17f, 0.10f)
    private val IRON_BLACK = floatArrayOf(0.14f, 0.15f, 0.16f)
    private val BOUGAINVILLEA = floatArrayOf(0.88f, 0.16f, 0.50f)
    private val LEAF_GREEN = floatArrayOf(0.16f, 0.48f, 0.20f)
    private val STONE_PLINTH = floatArrayOf(0.64f, 0.60f, 0.54f)
    private val LIMESTONE_MAYA = floatArrayOf(0.80f, 0.76f, 0.67f)
    private val LIMESTONE_SHADE = floatArrayOf(0.67f, 0.63f, 0.55f)
    private val GOLD_BRONZE = floatArrayOf(0.76f, 0.58f, 0.22f)

    fun buildAll(
        world: GuatemalaWorld,
        colMb: MeshBuilder,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder
    ) {
        buildArcoSantaCatalina(propsMb, bulbsMb)
        if (world.roadClearance(-180f, -108f) >= 9.0f) {
            buildIglesiaLaMerced(colMb, propsMb, bulbsMb, -180f, -108f)
        }
        buildAntiguaColonialRows(world, colMb, propsMb, bulbsMb)
        buildElevatedPapelPicado(propsMb, bulbsMb)
        if (world.roadClearance(-42f, -124f) >= 18.0f) {
            buildTikalTempleOne(propsMb, bulbsMb, -42f, -124f)
        }
        if (world.roadClearance(-220f, 352f) >= 12.0f) {
            buildXelaNeoclassicalPalace(colMb, propsMb, bulbsMb, -220f, 352f)
        }
        buildTipicoMarketStalls(world, propsMb, bulbsMb)
        buildLakesideColorWalls(world, colMb, propsMb, bulbsMb)
        buildCulturalPlazasAndFlags(world, propsMb, bulbsMb)
    }

    /**
     * Photo-accurate Arco de Santa Catalina spanning Antigua's cobblestone avenue (-180, -40).
     * Clear drive-through opening is 14.4m wide x 7.4m high so buses pass smoothly beneath!
     */
    private fun buildArcoSantaCatalina(propsMb: MeshBuilder, bulbsMb: MeshBuilder) {
        val cx = -180f
        val cz = -40f
        val y = ANTIGUA_YELLOW
        val w = ANTIGUA_WHITE_TRIM
        val pierZ = 9.0f // leaves ~14.4m clear roadway span between inner pier faces!

        for (side in floatArrayOf(-1f, 1f)) {
            val pz = cz + side * pierZ
            // Stone base plinth
            propsMb.addBox(cx, 0.8f, pz, 5.4f, 1.6f, 4.0f, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
            propsMb.addBox(cx, 1.72f, pz, 5.6f, 0.28f, 4.2f, w[0], w[1], w[2])
            // Main golden pier shaft
            propsMb.addBox(cx, 5.6f, pz, 4.8f, 7.6f, 3.6f, y[0], y[1], y[2])
            // Four crisp white corner pilasters (classic Antigua relief!)
            for (pxOff in floatArrayOf(-2.05f, 2.05f)) {
                propsMb.addBox(cx + pxOff, 5.6f, pz + 1.82f, 0.58f, 7.4f, 0.26f, w[0], w[1], w[2])
                propsMb.addBox(cx + pxOff, 5.6f, pz - 1.82f, 0.58f, 7.4f, 0.26f, w[0], w[1], w[2])
            }
            // Flanking white impost moldings where arch springs
            propsMb.addBox(cx, 7.45f, pz, 5.45f, 0.42f, 4.15f, w[0], w[1], w[2])
            propsMb.addBox(cx, 9.40f, pz, 5.55f, 0.45f, 4.25f, w[0], w[1], w[2])
            // Warm glowing colonial wall lantern on East & West sides of each pier
            propsMb.addBox(cx + 2.52f, 4.4f, pz, 0.36f, 0.56f, 0.36f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            bulbsMb.addBox(cx + 2.56f, 4.4f, pz, 0.22f, 0.36f, 0.22f, 1.0f, 0.86f, 0.46f)
            propsMb.addBox(cx - 2.52f, 4.4f, pz, 0.36f, 0.56f, 0.36f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            bulbsMb.addBox(cx - 2.56f, 4.4f, pz, 0.22f, 0.36f, 0.22f, 1.0f, 0.86f, 0.46f)
            // Small arched blind niche on inner/outer side with terracotta pot
            propsMb.addBox(cx + 2.46f, 2.8f, pz, 0.16f, 1.4f, 0.9f, w[0], w[1], w[2])
            propsMb.addBox(cx + 2.56f, 2.45f, pz, 0.24f, 0.36f, 0.42f, ANTIGUA_TERRACOTTA[0], ANTIGUA_TERRACOTTA[1], ANTIGUA_TERRACOTTA[2])
            propsMb.addBox(cx + 2.58f, 2.85f, pz, 0.32f, 0.44f, 0.56f, BOUGAINVILLEA[0], BOUGAINVILLEA[1], BOUGAINVILLEA[2])
        }

        // True curved segmented semicircular arch spanning over the street (y = 7.45 -> 9.9m)
        val archRadiusZ = 7.2f
        val archRadiusY = 2.45f
        val archBaseY = 7.45f
        val segments = 12
        for (i in 0..segments) {
            val ang = Math.PI * (i.toDouble() / segments.toDouble())
            val az = cz + cos(ang).toFloat() * archRadiusZ
            val ay = archBaseY + sin(ang).toFloat() * archRadiusY
            // Inner golden arch barrel ring
            propsMb.addBox(cx, ay, az, 4.95f, 0.72f, 1.55f, y[0], y[1], y[2])
            // Crisp white architrave trim band framing East & West faces
            propsMb.addBox(cx + 2.52f, ay, az, 0.24f, 0.62f, 1.42f, w[0], w[1], w[2])
            propsMb.addBox(cx - 2.52f, ay, az, 0.24f, 0.62f, 1.42f, w[0], w[1], w[2])
        }
        // Iconic raised white keystone right at arch crown
        propsMb.addBox(cx + 2.60f, archBaseY + archRadiusY + 0.15f, cz, 0.34f, 1.25f, 0.92f, w[0], w[1], w[2])
        propsMb.addBox(cx - 2.60f, archBaseY + archRadiusY + 0.15f, cz, 0.34f, 1.25f, 0.92f, w[0], w[1], w[2])

        // Upper enclosed nun-bridge gallery spanning full width above the arch
        propsMb.addBox(cx, 11.15f, cz, 4.9f, 3.05f, 21.8f, y[0], y[1], y[2])
        // White upper frieze & dentil cornice bands
        propsMb.addBox(cx, 9.72f, cz, 5.4f, 0.36f, 22.4f, w[0], w[1], w[2])
        propsMb.addBox(cx, 12.68f, cz, 5.65f, 0.42f, 22.8f, w[0], w[1], w[2])
        // Overhanging terracotta barrel-tile roof eaves (aleros) along both sides
        propsMb.addBox(cx + 2.95f, 12.92f, cz, 0.85f, 0.30f, 23.0f, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])
        propsMb.addBox(cx - 2.95f, 12.92f, cz, 0.85f, 0.30f, 23.0f, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])
        propsMb.addBox(cx, 13.06f, cz, 5.2f, 0.32f, 22.2f, ANTIGUA_TILE_DARK[0], ANTIGUA_TILE_DARK[1], ANTIGUA_TILE_DARK[2])

        // Gallery pilasters & shuttered arched colonial windows facing East & West
        for (wz in floatArrayOf(-7.8f, -4.4f, 4.4f, 7.8f)) {
            for (fx in floatArrayOf(-1f, 1f)) {
                val wx = cx + fx * 2.52f
                // White molded window frame
                propsMb.addBox(wx, 11.2f, cz + wz, 0.22f, 1.85f, 1.32f, w[0], w[1], w[2])
                // Dark carved cedar shuttered window inset
                propsMb.addBox(wx + fx * 0.08f, 11.15f, cz + wz, 0.14f, 1.48f, 0.92f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
                // Black wrought-iron balcony railing bar
                propsMb.addBox(wx + fx * 0.26f, 10.55f, cz + wz, 0.10f, 0.56f, 1.28f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            }
        }
        // Decorative gallery pilasters flanking central clock bay
        for (pzOff in floatArrayOf(-2.45f, 2.45f, -6.1f, 6.1f, -9.8f, 9.8f)) {
            propsMb.addBox(cx + 2.50f, 11.15f, cz + pzOff, 0.24f, 2.75f, 0.48f, w[0], w[1], w[2])
            propsMb.addBox(cx - 2.50f, 11.15f, cz + pzOff, 0.24f, 2.75f, 0.48f, w[0], w[1], w[2])
        }

        // Iconic central white & gold clock cupola (added 1830s)
        propsMb.addBox(cx, 14.35f, cz, 3.9f, 2.45f, 4.6f, w[0], w[1], w[2])
        propsMb.addBox(cx, 14.35f, cz, 3.55f, 2.1f, 4.25f, y[0], y[1], y[2])
        propsMb.addBox(cx, 15.65f, cz, 4.35f, 0.38f, 5.0f, w[0], w[1], w[2])
        // Dual illuminated clock faces + dark clock hands (East & West)
        for (fx in floatArrayOf(-1f, 1f)) {
            val faceX = cx + fx * 2.02f
            propsMb.addBox(faceX, 14.42f, cz, 0.18f, 1.65f, 1.65f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            bulbsMb.addBox(faceX + fx * 0.08f, 14.42f, cz, 0.10f, 1.38f, 1.38f, 1.0f, 0.96f, 0.84f)
            // Clock hands pointing 10:10
            propsMb.addBox(faceX + fx * 0.16f, 14.58f, cz + 0.18f, 0.06f, 0.56f, 0.09f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            propsMb.addBox(faceX + fx * 0.16f, 14.52f, cz - 0.14f, 0.06f, 0.40f, 0.09f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
        }
        // Upper bell lantern, terracotta dome & wrought-iron cross finial
        propsMb.addCylinderY(cx, 15.8f, cz, 1.25f, 1.55f, 8, w[0], w[1], w[2])
        propsMb.addCone(cx, 17.3f, cz, 1.65f, 2.15f, 8, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])
        propsMb.addBox(cx, 20.1f, cz, 0.14f, 1.45f, 0.14f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
        propsMb.addBox(cx, 20.35f, cz, 0.14f, 0.14f, 0.72f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
    }

    /**
     * Iconic Iglesia de La Merced-style Earthquake Baroque twin-tower church facade in Antigua.
     * Oriented facing South (+Z) straight down the Arco de Santa Catalina cobblestone street!
     */
    private fun buildIglesiaLaMerced(
        colMb: MeshBuilder,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder,
        cx: Float,
        cz: Float
    ) {
        val y = ANTIGUA_YELLOW
        val w = ANTIGUA_WHITE_TRIM
        // Grand stone atrium podium
        propsMb.addBox(cx, 0.35f, cz + 2.0f, 24.5f, 0.7f, 18.0f, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
        // Main sanctuary nave body
        colMb.addBox(cx, 6.4f, cz - 2.0f, 16.5f, 12.2f, 14.0f, y[0], y[1], y[2], uScale = 2f, vScale = 2f)
        // Barrel roof & central terracotta dome
        propsMb.addBox(cx, 12.8f, cz - 2.0f, 17.2f, 0.8f, 14.6f, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])
        propsMb.addCylinderY(cx, 13.0f, cz - 3.5f, 4.4f, 3.0f, 10, w[0], w[1], w[2])
        propsMb.addCone(cx, 16.0f, cz - 3.5f, 4.8f, 4.6f, 10, ANTIGUA_YELLOW[0], ANTIGUA_YELLOW[1], ANTIGUA_YELLOW[2])
        propsMb.addBox(cx, 21.4f, cz - 3.5f, 0.22f, 1.8f, 0.22f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
        propsMb.addBox(cx, 21.7f, cz - 3.5f, 0.95f, 0.22f, 0.22f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])

        // Ornate white-stucco baroque facade wall (ataurique relief!)
        val fz = cz + 5.2f
        propsMb.addBox(cx, 7.2f, fz, 17.2f, 13.6f, 1.6f, y[0], y[1], y[2])
        // Horizontal white baroque cornices
        propsMb.addBox(cx, 5.8f, fz + 0.5f, 18.0f, 0.52f, 1.4f, w[0], w[1], w[2])
        propsMb.addBox(cx, 10.6f, fz + 0.5f, 18.0f, 0.56f, 1.4f, w[0], w[1], w[2])
        propsMb.addBox(cx, 13.9f, fz + 0.5f, 16.0f, 0.56f, 1.4f, w[0], w[1], w[2])
        // Curved central pediment (espadaña)
        propsMb.addBox(cx, 15.6f, fz + 0.35f, 9.8f, 2.8f, 1.35f, y[0], y[1], y[2])
        propsMb.addBox(cx, 17.2f, fz + 0.45f, 5.4f, 1.6f, 1.45f, w[0], w[1], w[2])
        propsMb.addCone(cx, 18.0f, fz + 0.45f, 2.5f, 2.2f, 8, w[0], w[1], w[2])
        propsMb.addBox(cx, 21.0f, fz + 0.45f, 0.20f, 1.6f, 0.20f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
        propsMb.addBox(cx, 21.25f, fz + 0.45f, 0.85f, 0.20f, 0.20f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])

        // Grand arched cedar main portal (portón) & upper rose window
        propsMb.addBox(cx, 2.9f, fz + 0.72f, 5.2f, 4.9f, 0.7f, w[0], w[1], w[2])
        propsMb.addBox(cx, 2.5f, fz + 0.92f, 3.4f, 4.0f, 0.35f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
        propsMb.addBox(cx, 8.2f, fz + 0.78f, 3.6f, 3.4f, 0.55f, w[0], w[1], w[2])
        bulbsMb.addBox(cx, 8.2f, fz + 0.98f, 2.1f, 2.1f, 0.20f, 1.0f, 0.86f, 0.50f)

        // Paired white baroque pilasters across facade
        for (pxOff in floatArrayOf(-5.8f, -3.2f, 3.2f, 5.8f)) {
            propsMb.addBox(cx + pxOff, 7.2f, fz + 0.85f, 0.78f, 12.6f, 0.55f, w[0], w[1], w[2])
            // Decorative saint niche between pilasters
            if (pxOff == -5.8f || pxOff == 5.8f) {
                val nx = cx + (if (pxOff < 0f) -4.5f else 4.5f)
                propsMb.addBox(nx, 3.4f, fz + 0.82f, 1.15f, 2.0f, 0.42f, w[0], w[1], w[2])
                propsMb.addBox(nx, 8.3f, fz + 0.82f, 1.15f, 2.0f, 0.42f, w[0], w[1], w[2])
            }
        }

        // Twin wide earthquake-resistant Antigua bell towers
        for (side in floatArrayOf(-1f, 1f)) {
            val tx = cx + side * 9.6f
            // Lower massive base
            propsMb.addBox(tx, 6.2f, fz - 0.6f, 5.4f, 11.8f, 5.2f, y[0], y[1], y[2])
            propsMb.addBox(tx, 12.2f, fz - 0.6f, 5.9f, 0.55f, 5.7f, w[0], w[1], w[2])
            // Upper belfry chamber with white corner columns + hanging bronze bell
            propsMb.addBox(tx, 14.8f, fz - 0.6f, 4.4f, 4.8f, 4.4f, w[0], w[1], w[2])
            propsMb.addBox(tx, 14.6f, fz - 0.6f, 2.4f, 2.6f, 4.6f, 0.18f, 0.14f, 0.12f)
            propsMb.addCone(tx, 13.8f, fz - 0.6f, 0.62f, 1.0f, 8, GOLD_BRONZE[0], GOLD_BRONZE[1], GOLD_BRONZE[2])
            // Terracotta cupola dome + cross finial
            propsMb.addBox(tx, 17.35f, fz - 0.6f, 4.9f, 0.48f, 4.9f, w[0], w[1], w[2])
            propsMb.addCone(tx, 17.55f, fz - 0.6f, 2.55f, 3.2f, 8, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])
            propsMb.addBox(tx, 21.3f, fz - 0.6f, 0.18f, 1.35f, 0.18f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            propsMb.addBox(tx, 21.55f, fz - 0.6f, 0.72f, 0.18f, 0.18f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
        }
    }

    /**
     * Life-size colorful Antigua colonial house rows with flush lime-wash stucco facades,
     * crisp white trim, dark cedar portones, wrought-iron rejas, balconies with bougainvillea,
     * and overhanging red clay barrel-tile roofs (teja de barro).
     */
    private fun addColonialHouseUnit(
        colMb: MeshBuilder,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder,
        x: Float,
        z: Float,
        w: Float,
        h: Float,
        d: Float,
        faceDir: Int, // 0=+Z (South), 1=-Z (North), 2=+X (East), 3=-X (West)
        color: FloatArray,
        hasBalcony: Boolean = false
    ) {
        val trim = ANTIGUA_WHITE_TRIM
        // Stone colonial baseboard (zócalo)
        propsMb.addBox(x, 0.55f, z, w + 0.16f, 1.1f, d + 0.16f, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
        // Main vibrant stucco walls
        colMb.addBox(x, 1.1f + (h - 1.1f) * 0.5f, z, w, h - 1.1f, d, color[0], color[1], color[2], uScale = 1.6f, vScale = 1.2f)
        // Crisp white top cornice molding
        propsMb.addBox(x, h + 0.18f, z, w + 0.42f, 0.36f, d + 0.42f, trim[0], trim[1], trim[2])
        // Overhanging terracotta Spanish barrel-tile roof (teja de barro) + ridge cap
        propsMb.addBox(x, h + 0.65f, z, w + 1.35f, 0.58f, d + 1.35f, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])
        propsMb.addBox(x, h + 1.25f, z, w * 0.88f + 0.9f, 0.68f, d * 0.72f + 0.5f, ANTIGUA_TILE_DARK[0], ANTIGUA_TILE_DARK[1], ANTIGUA_TILE_DARK[2])
        propsMb.addBox(x, h + 1.78f, z, w * 0.68f + 0.5f, 0.46f, d * 0.38f + 0.4f, ANTIGUA_TILE_RED[0], ANTIGUA_TILE_RED[1], ANTIGUA_TILE_RED[2])

        // Front facade details (grand portón, white surrounds, wrought-iron rejas, bougainvillea & lantern)
        val isNS = faceDir == 0 || faceDir == 1
        val sign = if (faceDir == 0 || faceDir == 2) 1f else -1f
        val span = if (isNS) w else d
        val fx = if (isNS) x else x + sign * (w * 0.5f + 0.08f)
        val fz = if (isNS) z + sign * (d * 0.5f + 0.08f) else z

        // Grand arched wooden double door (portón)
        if (isNS) {
            propsMb.addBox(fx, 1.95f, fz, 2.55f, 3.9f, 0.34f, trim[0], trim[1], trim[2])
            propsMb.addBox(fx, 1.82f, fz + sign * 0.14f, 1.92f, 3.45f, 0.18f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
            // Wall lantern beside door
            propsMb.addBox(fx + 1.65f, 3.25f, fz + sign * 0.22f, 0.28f, 0.42f, 0.28f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            bulbsMb.addBox(fx + 1.65f, 3.25f, fz + sign * 0.28f, 0.18f, 0.26f, 0.18f, 1.0f, 0.86f, 0.46f)
        } else {
            propsMb.addBox(fx, 1.95f, fz, 0.34f, 3.9f, 2.55f, trim[0], trim[1], trim[2])
            propsMb.addBox(fx + sign * 0.14f, 1.82f, fz, 0.18f, 3.45f, 1.92f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
            propsMb.addBox(fx + sign * 0.22f, 3.25f, fz + 1.65f, 0.28f, 0.42f, 0.28f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            bulbsMb.addBox(fx + sign * 0.28f, 3.25f, fz + 1.65f, 0.18f, 0.26f, 0.18f, 1.0f, 0.86f, 0.46f)
        }

        // Flanking ground-floor shuttered windows with dark wrought-iron rejas!
        val winOff = (span * 0.30f).coerceAtLeast(3.0f)
        for (ws in floatArrayOf(-1f, 1f)) {
            if (isNS) {
                val wx = fx + ws * winOff
                propsMb.addBox(wx, 2.45f, fz, 1.85f, 2.45f, 0.28f, trim[0], trim[1], trim[2])
                propsMb.addBox(wx, 2.45f, fz + sign * 0.12f, 1.32f, 1.95f, 0.16f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
                // Wrought-iron reja bars protruding slightly
                propsMb.addBox(wx, 2.45f, fz + sign * 0.28f, 1.48f, 2.02f, 0.08f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
                // Terracotta planter + lush bougainvillea!
                propsMb.addBox(wx, 1.15f, fz + sign * 0.38f, 1.25f, 0.34f, 0.40f, ANTIGUA_TERRACOTTA[0], ANTIGUA_TERRACOTTA[1], ANTIGUA_TERRACOTTA[2])
                propsMb.addBox(wx, 1.45f, fz + sign * 0.42f, 1.38f, 0.42f, 0.46f, LEAF_GREEN[0], LEAF_GREEN[1], LEAF_GREEN[2])
                propsMb.addBox(wx + ws * 0.25f, 1.62f, fz + sign * 0.48f, 0.65f, 0.38f, 0.42f, BOUGAINVILLEA[0], BOUGAINVILLEA[1], BOUGAINVILLEA[2])
            } else {
                val wz = fz + ws * winOff
                propsMb.addBox(fx, 2.45f, wz, 0.28f, 2.45f, 1.85f, trim[0], trim[1], trim[2])
                propsMb.addBox(fx + sign * 0.12f, 2.45f, wz, 0.16f, 1.95f, 1.32f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
                propsMb.addBox(fx + sign * 0.28f, 2.45f, wz, 0.08f, 2.02f, 1.48f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
                propsMb.addBox(fx + sign * 0.38f, 1.15f, wz, 0.40f, 0.34f, 1.25f, ANTIGUA_TERRACOTTA[0], ANTIGUA_TERRACOTTA[1], ANTIGUA_TERRACOTTA[2])
                propsMb.addBox(fx + sign * 0.42f, 1.45f, wz, 0.46f, 0.42f, 1.38f, LEAF_GREEN[0], LEAF_GREEN[1], LEAF_GREEN[2])
                propsMb.addBox(fx + sign * 0.48f, 1.62f, wz + ws * 0.25f, 0.42f, 0.38f, 0.65f, BOUGAINVILLEA[0], BOUGAINVILLEA[1], BOUGAINVILLEA[2])
            }
        }

        // Optional 2nd-story wrought-iron colonial balcony with geranium/bougainvillea cascade
        if (hasBalcony && h >= 7.2f) {
            if (isNS) {
                propsMb.addBox(fx, 5.2f, fz + sign * 0.58f, span * 0.56f, 0.24f, 1.15f, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
                propsMb.addBox(fx, 5.75f, fz + sign * 1.08f, span * 0.56f, 0.92f, 0.10f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
                propsMb.addBox(fx, 6.22f, fz + sign * 0.18f, 1.75f, 2.0f, 0.26f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
                propsMb.addBox(fx - 1.1f, 5.65f, fz + sign * 1.02f, 1.1f, 0.65f, 0.48f, BOUGAINVILLEA[0], BOUGAINVILLEA[1], BOUGAINVILLEA[2])
                propsMb.addBox(fx + 1.2f, 5.65f, fz + sign * 1.02f, 0.95f, 0.58f, 0.44f, LEAF_GREEN[0], LEAF_GREEN[1], LEAF_GREEN[2])
            } else {
                propsMb.addBox(fx + sign * 0.58f, 5.2f, fz, 1.15f, 0.24f, span * 0.56f, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
                propsMb.addBox(fx + sign * 1.08f, 5.75f, fz, 0.10f, 0.92f, span * 0.56f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
                propsMb.addBox(fx + sign * 0.18f, 6.22f, fz, 0.26f, 2.0f, 1.75f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
                propsMb.addBox(fx + sign * 1.02f, 5.65f, fz - 1.1f, 0.48f, 0.65f, 1.1f, BOUGAINVILLEA[0], BOUGAINVILLEA[1], BOUGAINVILLEA[2])
                propsMb.addBox(fx + sign * 1.02f, 5.65f, fz + 1.2f, 0.44f, 0.58f, 0.95f, LEAF_GREEN[0], LEAF_GREEN[1], LEAF_GREEN[2])
            }
        }
    }

    private fun buildAntiguaColonialRows(
        world: GuatemalaWorld,
        colMb: MeshBuilder,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder
    ) {
        data class RowSpec(
            val x: Float, val z: Float, val w: Float, val h: Float, val d: Float,
            val dir: Int, val color: FloatArray, val balcony: Boolean
        )
        // Iconic life-size colorful Antigua facades lining cobblestone blocks (verified off-road!)
        val rows = listOf(
            // East block flanking Antigua's main cobblestone avenue
            RowSpec(-126f, -52f, 13f, 8.6f, 12f, 3, ANTIGUA_TERRACOTTA, true),
            RowSpec(-126f, -38f, 13f, 7.2f, 12f, 3, ANTIGUA_YELLOW, false),
            RowSpec(-126f, -24f, 13f, 8.8f, 12f, 3, ANTIGUA_TURQUOISE, true),
            RowSpec(-126f, -10f, 13f, 7.4f, 12f, 3, ANTIGUA_CREAM, false),
            // North edge framing Iglesia de La Merced plaza
            RowSpec(-154f, -100f, 13f, 8.4f, 11f, 0, ANTIGUA_CORAL, true),
            RowSpec(-208f, -104f, 14f, 8.2f, 11f, 0, ANTIGUA_SAGE, true),
            RowSpec(-224f, -104f, 12f, 7.2f, 11f, 0, ANTIGUA_OCHRE, false),
            // South edge framing Antigua entry boulevard
            RowSpec(-180f, 34f, 14f, 8.2f, 11f, 1, ANTIGUA_BLUSH, true),
            RowSpec(-152f, 30f, 13f, 7.6f, 11f, 1, ANTIGUA_YELLOW, false),
            // West avenue colonial facades
            RowSpec(-244f, -44f, 12f, 8.0f, 12f, 2, ANTIGUA_TERRACOTTA, true),
            RowSpec(-244f, -28f, 12f, 7.2f, 12f, 2, ANTIGUA_CREAM, false),
            // Inside Antigua north-east corner row (facing South & West toward arch!)
            RowSpec(-160f, -64f, 12f, 8.6f, 11f, 0, ANTIGUA_OCHRE, true),
            RowSpec(-196f, -64f, 12f, 8.0f, 11f, 0, ANTIGUA_BLUSH, true),
            // Inside Antigua south-west corner row
            RowSpec(-202f, -14f, 13f, 8.4f, 11f, 1, ANTIGUA_TURQUOISE, true)
        )
        for (r in rows) {
            if (world.roadClearance(r.x, r.z) >= 8.0f) {
                addColonialHouseUnit(colMb, propsMb, bulbsMb, r.x, r.z, r.w, r.h, r.d, r.dir, r.color, r.balcony)
            }
        }
    }

    /**
     * Vibrant Guatemalan papel picado festival banner strings stretched HIGH above streets
     * (y = 8.4m — more than double bus clearance!) in Antigua & Panajachel.
     */
    private fun buildElevatedPapelPicado(propsMb: MeshBuilder, bulbsMb: MeshBuilder) {
        val bannerColors = arrayOf(
            floatArrayOf(0.09f, 0.56f, 0.88f), // Guatemala sky blue
            floatArrayOf(0.96f, 0.96f, 0.96f), // White
            floatArrayOf(0.92f, 0.18f, 0.52f), // Maya magenta
            floatArrayOf(0.98f, 0.78f, 0.12f), // Marigold gold
            floatArrayOf(0.14f, 0.76f, 0.42f), // Quetzal jade
            floatArrayOf(0.96f, 0.42f, 0.14f)  // Terracotta orange
        )
        // Antigua cobblestone strings (running NS across EW avenue at z=-40, high y=8.4m)
        val strings = arrayOf(
            floatArrayOf(-164f, -40f, 0f),
            floatArrayOf(-196f, -40f, 0f),
            floatArrayOf(-214f, -40f, 0f),
            // Panajachel lakeside street strings (running EW across NS avenue at x=-360)
            floatArrayOf(-360f, 108f, 1f),
            floatArrayOf(-360f, 140f, 1f)
        )
        for ((idx, s) in strings.withIndex()) {
            val sx = s[0]; val sz = s[1]; val alongX = s[2] > 0.5f
            val span = 12.8f
            val count = 10
            for (i in 0 until count) {
                val t = -span * 0.5f + (i + 0.5f) * (span / count)
                val sag = -sin((i + 0.5) / count * Math.PI).toFloat() * 0.68f
                val col = bannerColors[(i + idx) % bannerColors.size]
                val bx = if (alongX) sx + t else sx
                val bz = if (alongX) sz else sz + t
                val w = if (alongX) 0.95f else 0.08f
                val d = if (alongX) 0.08f else 0.95f
                propsMb.addBox(bx, 8.6f + sag, bz, w, 0.82f, d, col[0], col[1], col[2])
            }
            // String cord + subtle festival glow bulb at center
            if (alongX) {
                propsMb.addBox(sx, 8.95f, sz, span + 1.2f, 0.06f, 0.06f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            } else {
                propsMb.addBox(sx, 8.95f, sz, 0.06f, 0.06f, span + 1.2f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            }
            bulbsMb.addBox(sx, 8.22f, sz, 0.24f, 0.24f, 0.24f, 1.0f, 0.90f, 0.54f)
        }
    }

    /**
     * Monumental Templo I del Gran Jaguar (Tikal, Petén — Classic Maya heritage!).
     * 9 steeply stepped limestone terraces, grand central staircase with alfarda balustrades,
     * triple-door upper temple sanctuary, towering carved crestería roof comb, and carved stelae.
     */
    private fun buildTikalTempleOne(propsMb: MeshBuilder, bulbsMb: MeshBuilder, cx: Float, cz: Float) {
        // Ceremonial limestone plaza pad
        propsMb.addBox(cx, 0.22f, cz + 6.0f, 44.0f, 0.44f, 46.0f, 0.72f, 0.70f, 0.62f)
        val c1 = LIMESTONE_MAYA
        val c2 = LIMESTONE_SHADE
        // 9 authentic steeply stepped Classic Maya pyramid terraces!
        var baseW = 30.0f
        var baseD = 26.0f
        var y = 0.44f
        val tierH = 2.65f
        for (tier in 0 until 9) {
            val col = if (tier % 2 == 0) c1 else c2
            // Main limestone terrace block with slight battered step effect
            propsMb.addBox(cx, y + tierH * 0.5f, cz, baseW, tierH, baseD, col[0], col[1], col[2])
            // Subtle dark cornice recess band separating tiers
            propsMb.addBox(cx, y + tierH - 0.18f, cz, baseW + 0.35f, 0.32f, baseD + 0.35f, 0.58f, 0.54f, 0.46f)
            baseW -= 2.25f
            baseD -= 1.85f
            y += tierH
        }
        // Dramatic steep central staircase on South face (+Z) with flanking alfarda balustrades
        val steps = 20
        for (s in 0 until steps) {
            val frac = s.toFloat() / steps.toFloat()
            val sy = 0.44f + frac * (tierH * 9f)
            val sz = cz + 17.5f - frac * 11.4f
            propsMb.addBox(cx, sy * 0.5f, sz, 6.8f, sy, 0.85f, c1[0], c1[1], c1[2])
            // Flanking stone balustrade cheeks
            propsMb.addBox(cx - 3.85f, sy * 0.5f + 0.35f, sz, 0.9f, sy + 0.7f, 0.95f, c2[0], c2[1], c2[2])
            propsMb.addBox(cx + 3.85f, sy * 0.5f + 0.35f, sz, 0.9f, sy + 0.7f, 0.95f, c2[0], c2[1], c2[2])
        }
        // Upper temple sanctuary with carved Maya doorway & lintel
        propsMb.addBox(cx, y + 2.8f, cz, 10.6f, 5.6f, 8.8f, c1[0], c1[1], c1[2])
        propsMb.addBox(cx, y + 2.0f, cz + 4.42f, 2.8f, 3.6f, 0.32f, 0.16f, 0.14f, 0.12f)
        // Warm ceremonial brazier light inside doorway
        bulbsMb.addBox(cx, y + 1.2f, cz + 4.55f, 1.0f, 0.8f, 0.25f, 1.0f, 0.62f, 0.18f)
        // Sculpted stepped roof-comb (crestería) crowning Templo I!
        propsMb.addBox(cx, y + 7.4f, cz - 0.6f, 8.2f, 3.8f, 5.6f, c2[0], c2[1], c2[2])
        propsMb.addBox(cx, y + 10.6f, cz - 0.8f, 6.4f, 2.9f, 4.0f, c1[0], c1[1], c1[2])
        propsMb.addBox(cx, y + 13.0f, cz - 0.9f, 4.4f, 2.2f, 2.6f, c2[0], c2[1], c2[2])
        // Subtle Maya cinnabar red accent frieze on crestería
        propsMb.addBox(cx, y + 8.6f, cz + 2.24f, 5.8f, 0.8f, 0.26f, 0.72f, 0.24f, 0.16f)

        // Flanking carved Maya Stelae & round stone altar in front plaza
        for (sx in floatArrayOf(-11.5f, -7.2f, 7.2f, 11.5f)) {
            propsMb.addBox(cx + sx, 1.9f, cz + 22.8f, 1.15f, 3.8f, 0.58f, c2[0], c2[1], c2[2])
            propsMb.addBox(cx + sx, 0.38f, cz + 24.4f, 1.25f, 0.76f, 1.25f, c1[0], c1[1], c1[2])
        }
    }

    /**
     * Grand Neoclassical Civic Palace / Theater facade for Quetzaltenango (Xela),
     * inspired by Teatro Municipal & Pasaje Enríquez in Parque Centroamérica.
     */
    private fun buildXelaNeoclassicalPalace(
        colMb: MeshBuilder,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder,
        cx: Float,
        cz: Float
    ) {
        val cream = floatArrayOf(0.94f, 0.91f, 0.82f)
        val stone = floatArrayOf(0.76f, 0.73f, 0.67f)
        val accent = floatArrayOf(0.84f, 0.76f, 0.62f)
        // Stepped stone podium facing North (-Z) toward Xela's central street
        propsMb.addBox(cx, 0.55f, cz - 1.2f, 30.0f, 1.1f, 16.5f, stone[0], stone[1], stone[2])
        propsMb.addBox(cx, 1.15f, cz - 1.2f, 28.5f, 0.45f, 15.2f, cream[0], cream[1], cream[2])
        // Main hall body
        colMb.addBox(cx, 6.2f, cz, 26.8f, 10.2f, 12.6f, cream[0], cream[1], cream[2], uScale = 2.4f, vScale = 1.6f)
        // Grand cornice & balustrade parapet
        propsMb.addBox(cx, 11.4f, cz - 0.6f, 28.4f, 0.68f, 14.0f, stone[0], stone[1], stone[2])
        propsMb.addBox(cx, 12.1f, cz - 0.6f, 27.6f, 0.85f, 13.2f, accent[0], accent[1], accent[2])
        // Classical portico colonnade (6 fluted columns)
        val fz = cz - 7.1f
        for (i in 0 until 6) {
            val colX = cx - 9.5f + i * 3.8f
            propsMb.addCylinderY(colX, 1.35f, fz, 0.62f, 9.8f, 10, cream[0], cream[1], cream[2])
            propsMb.addBox(colX, 1.65f, fz, 1.48f, 0.62f, 1.48f, stone[0], stone[1], stone[2])
            propsMb.addBox(colX, 11.05f, fz, 1.56f, 0.55f, 1.56f, stone[0], stone[1], stone[2])
        }
        // Classical triangular tympanum pediment stepped over portico
        propsMb.addBox(cx, 11.9f, fz + 0.6f, 22.8f, 0.9f, 3.2f, stone[0], stone[1], stone[2])
        propsMb.addBox(cx, 12.85f, fz + 0.6f, 17.5f, 1.0f, 3.0f, cream[0], cream[1], cream[2])
        propsMb.addBox(cx, 13.8f, fz + 0.6f, 11.4f, 0.95f, 2.8f, stone[0], stone[1], stone[2])
        propsMb.addBox(cx, 14.65f, fz + 0.6f, 5.2f, 0.82f, 2.6f, cream[0], cream[1], cream[2])
        // Arched warm-lit windows behind colonnade
        for (wx in floatArrayOf(-7.6f, -3.8f, 0f, 3.8f, 7.6f)) {
            propsMb.addBox(cx + wx, 4.4f, cz - 6.32f, 2.1f, 4.2f, 0.28f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
            bulbsMb.addBox(cx + wx, 8.6f, cz - 6.34f, 1.85f, 2.2f, 0.20f, 1.0f, 0.86f, 0.56f)
        }
    }

    /**
     * Vibrant traditional Guatemalan artisan market stalls (tejidos típicos, frutas & cerámica)
     * strictly tucked inside plazas off every roadway.
     */
    private fun buildTipicoMarketStalls(world: GuatemalaWorld, propsMb: MeshBuilder, bulbsMb: MeshBuilder) {
        val awnings = arrayOf(
            floatArrayOf(0.88f, 0.16f, 0.44f), // Maya magenta
            floatArrayOf(0.10f, 0.64f, 0.72f), // Atitlán turquoise
            floatArrayOf(0.95f, 0.70f, 0.14f), // Marigold gold
            floatArrayOf(0.16f, 0.66f, 0.36f)  // Jade green
        )
        val stallPositions = listOf(
            Triple(-38f, 16f, 0f),
            Triple(-34f, 16f, 0f),
            Triple(-346f, 142f, 90f),
            Triple(-346f, 148f, 90f),
            Triple(96f, -298f, 0f),
            Triple(102f, -298f, 0f),
            Triple(-226f, 304f, 0f),
            Triple(-214f, 304f, 0f)
        )
        stallPositions.forEachIndexed { idx, (x, z, _) ->
            if (world.roadClearance(x, z) < 3.6f) return@forEachIndexed
            val aw = awnings[idx % awnings.size]
            val aw2 = awnings[(idx + 2) % awnings.size]
            // 4 wooden stall corner posts
            for (px in floatArrayOf(-1.6f, 1.6f)) {
                for (pz in floatArrayOf(-1.1f, 1.1f)) {
                    propsMb.addBox(x + px, 1.35f, z + pz, 0.14f, 2.7f, 0.14f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
                }
            }
            // 3-stripe authentic tejido típico cloth awning canopy
            propsMb.addBox(x, 2.78f, z - 0.78f, 3.65f, 0.14f, 0.80f, aw[0], aw[1], aw[2])
            propsMb.addBox(x, 2.79f, z, 3.65f, 0.14f, 0.78f, ANTIGUA_WHITE_TRIM[0], ANTIGUA_WHITE_TRIM[1], ANTIGUA_WHITE_TRIM[2])
            propsMb.addBox(x, 2.78f, z + 0.78f, 3.65f, 0.14f, 0.80f, aw2[0], aw2[1], aw2[2])
            // Display table, woven textile stacks & terracotta ceramic vase
            propsMb.addBox(x, 0.85f, z, 3.1f, 0.22f, 1.4f, WOOD_CEDAR[0], WOOD_CEDAR[1], WOOD_CEDAR[2])
            propsMb.addBox(x - 0.8f, 1.10f, z, 0.72f, 0.28f, 0.78f, aw[0], aw[1], aw[2])
            propsMb.addBox(x + 0.2f, 1.10f, z, 0.68f, 0.24f, 0.72f, ANTIGUA_ORANGE_ACCENT[0], ANTIGUA_ORANGE_ACCENT[1], ANTIGUA_ORANGE_ACCENT[2])
            propsMb.addCylinderY(x + 1.05f, 0.96f, z, 0.22f, 0.42f, 8, ANTIGUA_TERRACOTTA[0], ANTIGUA_TERRACOTTA[1], ANTIGUA_TERRACOTTA[2])
            // Warm market hanging bulb
            bulbsMb.addBox(x, 2.52f, z, 0.16f, 0.20f, 0.16f, 1.0f, 0.90f, 0.58f)
        }
    }

    /**
     * Vibrant Panajachel / Atitlán mural-style adobe homes inspired by San Juan La Laguna
     * and Santa Catarina Palopó (indigo blue, marigold, magenta, turquoise lakeside palette!).
     */
    private fun buildLakesideColorWalls(
        world: GuatemalaWorld,
        colMb: MeshBuilder,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder
    ) {
        val lakeColors = arrayOf(
            floatArrayOf(0.14f, 0.44f, 0.82f), // Santa Catarina Palopó indigo blue
            floatArrayOf(0.88f, 0.22f, 0.48f), // Tz'utujil magenta
            floatArrayOf(0.95f, 0.72f, 0.16f), // Marigold yellow
            floatArrayOf(0.12f, 0.68f, 0.62f)  // Lake turquoise
        )
        val lakesideRows = listOf(
            Triple(-382f, 92f, 2),
            Triple(-382f, 106f, 2),
            Triple(-340f, 62f, 0),
            Triple(-296f, 138f, 3)
        )
        lakesideRows.forEachIndexed { i, (x, z, dir) ->
            if (world.roadClearance(x, z) >= 9.0f) {
                addColonialHouseUnit(colMb, propsMb, bulbsMb, x, z, 11.5f, 7.6f, 10.5f, dir, lakeColors[i % lakeColors.size], hasBalcony = i % 2 == 0)
            }
        }
    }

    /**
     * Iconic off-road Guatemalan plaza accents: colonial stone fountains (Fuente de las Sirenas style),
     * celeste-blanco-celeste national flagpoles, bronze pedestal lamps, and Tikal Maya fire braziers.
     */
    private fun buildCulturalPlazasAndFlags(
        world: GuatemalaWorld,
        propsMb: MeshBuilder,
        bulbsMb: MeshBuilder
    ) {
        val guateBlue = floatArrayOf(0.18f, 0.58f, 0.88f)
        val waterGlow = floatArrayOf(0.14f, 0.68f, 0.80f)

        // Colonial tiered stone fountains strictly off roads
        val fountains = listOf(
            Pair(-168f, -94f), // Antigua La Merced atrium side
            Pair(-208f, 336f)  // Xela Parque Centroamérica terrace
        )
        for ((fx, fz) in fountains) {
            if (world.roadClearance(fx, fz) < 5.0f) continue
            propsMb.addCylinderY(fx, 0.0f, fz, 2.65f, 0.42f, 8, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
            propsMb.addCylinderY(fx, 0.42f, fz, 2.35f, 0.62f, 8, ANTIGUA_CREAM[0], ANTIGUA_CREAM[1], ANTIGUA_CREAM[2])
            bulbsMb.addCylinderY(fx, 0.94f, fz, 2.02f, 0.14f, 8, waterGlow[0], waterGlow[1], waterGlow[2])
            propsMb.addCylinderY(fx, 0.98f, fz, 0.44f, 1.65f, 8, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
            propsMb.addCylinderY(fx, 2.45f, fz, 1.05f, 0.28f, 8, ANTIGUA_WHITE_TRIM[0], ANTIGUA_WHITE_TRIM[1], ANTIGUA_WHITE_TRIM[2])
            bulbsMb.addCylinderY(fx, 2.72f, fz, 0.72f, 0.10f, 8, 0.68f, 0.92f, 1.0f)
            propsMb.addCone(fx, 2.80f, fz, 0.34f, 0.68f, 8, GOLD_BRONZE[0], GOLD_BRONZE[1], GOLD_BRONZE[2])
        }

        // Ceremonial Guatemalan national flagpoles (celeste – blanco – celeste + gold crest)
        val flagSpots = listOf(
            Pair(-192f, -94f), // Antigua
            Pair(-232f, 336f), // Quetzaltenango
            Pair(-24f, -104f), // Tikal Plaza
            Pair(26f, -10f)    // Ciudad de Guatemala civic edge
        )
        for ((px, pz) in flagSpots) {
            if (world.roadClearance(px, pz) < 4.5f) continue
            propsMb.addCylinderY(px, 0.0f, pz, 0.58f, 0.45f, 8, STONE_PLINTH[0], STONE_PLINTH[1], STONE_PLINTH[2])
            propsMb.addCylinderY(px, 0.45f, pz, 0.11f, 9.6f, 8, ANTIGUA_WHITE_TRIM[0], ANTIGUA_WHITE_TRIM[1], ANTIGUA_WHITE_TRIM[2])
            propsMb.addCylinderY(px, 10.05f, pz, 0.22f, 0.22f, 8, GOLD_BRONZE[0], GOLD_BRONZE[1], GOLD_BRONZE[2])
            // Vertical triband Guatemala flag facing East
            propsMb.addBox(px + 0.55f, 9.10f, pz, 0.96f, 1.65f, 0.07f, guateBlue[0], guateBlue[1], guateBlue[2])
            propsMb.addBox(px + 1.50f, 9.10f, pz, 0.96f, 1.65f, 0.07f, ANTIGUA_WHITE_TRIM[0], ANTIGUA_WHITE_TRIM[1], ANTIGUA_WHITE_TRIM[2])
            propsMb.addBox(px + 1.50f, 9.10f, pz, 0.34f, 0.36f, 0.11f, GOLD_BRONZE[0], GOLD_BRONZE[1], GOLD_BRONZE[2])
            propsMb.addBox(px + 2.45f, 9.10f, pz, 0.96f, 1.65f, 0.07f, guateBlue[0], guateBlue[1], guateBlue[2])
        }

        // Ceremonial Maya fire braziers flanking Templo I grand staircase in Tikal
        val braziers = listOf(
            Pair(-47.5f, -105.0f),
            Pair(-36.5f, -105.0f),
            Pair(-47.5f, -99.0f),
            Pair(-36.5f, -99.0f)
        )
        for ((bx, bz) in braziers) {
            if (world.roadClearance(bx, bz) < 4.0f) continue
            propsMb.addBox(bx, 0.90f, bz, 0.92f, 1.80f, 0.92f, LIMESTONE_SHADE[0], LIMESTONE_SHADE[1], LIMESTONE_SHADE[2])
            propsMb.addBox(bx, 1.92f, bz, 1.18f, 0.28f, 1.18f, LIMESTONE_MAYA[0], LIMESTONE_MAYA[1], LIMESTONE_MAYA[2])
            bulbsMb.addCone(bx, 2.06f, bz, 0.42f, 0.85f, 6, 1.0f, 0.62f, 0.18f)
        }

        // Classic bronze colonial pedestal lamps beside Antigua La Merced atrium
        val lanterns = listOf(
            Pair(-172f, -98.5f),
            Pair(-188f, -98.5f)
        )
        for ((lx, lz) in lanterns) {
            if (world.roadClearance(lx, lz) < 4.0f) continue
            propsMb.addCylinderY(lx, 0.0f, lz, 0.24f, 0.65f, 8, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            propsMb.addCylinderY(lx, 0.65f, lz, 0.09f, 3.35f, 8, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            propsMb.addBox(lx, 4.18f, lz, 0.44f, 0.56f, 0.44f, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
            bulbsMb.addBox(lx, 4.18f, lz, 0.28f, 0.36f, 0.28f, 1.0f, 0.88f, 0.50f)
            propsMb.addCone(lx, 4.46f, lz, 0.36f, 0.32f, 4, IRON_BLACK[0], IRON_BLACK[1], IRON_BLACK[2])
        }
    }

    private val ANTIGUA_ORANGE_ACCENT = floatArrayOf(0.94f, 0.46f, 0.16f)
}
