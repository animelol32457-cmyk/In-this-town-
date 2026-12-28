package com.example.engine3d

import com.example.model.EnvironmentType
import kotlin.math.sin

data class EnvironmentMood(
    val skyTop: Int,
    val skyBottom: Int,
    val fogColor: Int,
    val fogDensity: Float,
    val keyLightColor: Int,
    val keyLightDir: FloatArray,
    val rimLightColor: Int,
    val ambientSky: Int,
    val ambientGround: Int,
)

object EnvironmentBuilder {
    fun getMood(env: EnvironmentType): EnvironmentMood = when (env) {
        EnvironmentType.TOWN_STREET -> EnvironmentMood(
            skyTop = 0x1A1038,
            skyBottom = 0x7A3E82,
            fogColor = 0x42245C,
            fogDensity = 0.042f,
            keyLightColor = 0xFFD9B3,
            keyLightDir = floatArrayOf(0.45f, 0.78f, 0.55f),
            rimLightColor = 0xA855F7,
            ambientSky = 0x7C6AA8,
            ambientGround = 0x221C35,
        )
        EnvironmentType.HOUSE_INTERIOR -> EnvironmentMood(
            skyTop = 0x231A30,
            skyBottom = 0x3D2A3F,
            fogColor = 0x2E2034,
            fogDensity = 0.032f,
            keyLightColor = 0xFFE3B8,
            keyLightDir = floatArrayOf(-0.45f, 0.72f, 0.60f),
            rimLightColor = 0xC084FC,
            ambientSky = 0x9B84A8,
            ambientGround = 0x332426,
        )
        EnvironmentType.SCHOOL_HALLWAY -> EnvironmentMood(
            skyTop = 0x202749,
            skyBottom = 0x4E4A80,
            fogColor = 0x302F58,
            fogDensity = 0.045f,
            keyLightColor = 0xE8F1FF,
            keyLightDir = floatArrayOf(0.15f, 0.90f, 0.45f),
            rimLightColor = 0x8B5CF6,
            ambientSky = 0x9295C8,
            ambientGround = 0x26283E,
        )
    }

    fun emitEnvironment(batch: BoxBatch, env: EnvironmentType, timeSec: Float) {
        when (env) {
            EnvironmentType.TOWN_STREET -> emitTownStreet(batch, timeSec)
            EnvironmentType.HOUSE_INTERIOR -> emitHouseInterior(batch, timeSec)
            EnvironmentType.SCHOOL_HALLWAY -> emitSchoolHallway(batch, timeSec)
        }
    }

    private fun emitTownStreet(batch: BoxBatch, timeSec: Float) {
        // Asphalt road & base ground plane
        batch.addBox(null, 0f, -0.10f, 0f, 18f, 0.20f, 36f, 0x252436, specularity = 0.16f)
        // Yellow center dashed road stripes
        for (i in -6..6) {
            batch.addBox(null, 0f, 0.008f, i * 2.2f, 0.16f, 0.02f, 1.0f, 0xFBBF24, emissive = 0.08f)
        }
        // Crosswalk stripes behind character
        for (i in -3..3) {
            batch.addBox(null, i * 0.56f, 0.01f, -3.4f, 0.34f, 0.02f, 1.15f, 0xCBD5E1)
        }

        // Raised sidewalks left & right
        batch.addBox(null, -4.4f, 0.08f, 0f, 4.4f, 0.20f, 36f, 0x524F68)
        batch.addBox(null, 4.4f, 0.08f, 0f, 4.4f, 0.20f, 36f, 0x524F68)
        // Sidewalk curb accent strips
        batch.addBox(null, -2.25f, 0.12f, 0f, 0.18f, 0.24f, 36f, 0x6F6B88)
        batch.addBox(null, 2.25f, 0.12f, 0f, 0.18f, 0.24f, 36f, 0x6F6B88)

        // Left storefronts / houses
        emitBuilding(batch, x = -5.1f, z = -1.5f, w = 3.2f, h = 4.6f, d = 4.4f, wallHex = 0x5A4B7C, roofHex = 0x2E2448, awningHex = 0xEC4899, sideSign = 1f)
        emitBuilding(batch, x = -5.2f, z = -7.0f, w = 3.4f, h = 5.4f, d = 4.8f, wallHex = 0x3B4D70, roofHex = 0x1E2942, awningHex = 0x38BDF8, sideSign = 1f)
        emitBuilding(batch, x = -5.0f, z = 4.2f, w = 3.0f, h = 4.0f, d = 4.2f, wallHex = 0x7A4B60, roofHex = 0x3E2130, awningHex = 0xFBBF24, sideSign = 1f)

        // Right storefronts / houses
        emitBuilding(batch, x = 5.1f, z = -2.2f, w = 3.2f, h = 4.9f, d = 4.5f, wallHex = 0x455A7A, roofHex = 0x232F46, awningHex = 0xA855F7, sideSign = -1f)
        emitBuilding(batch, x = 5.2f, z = -7.6f, w = 3.4f, h = 4.2f, d = 4.8f, wallHex = 0x6D4A7E, roofHex = 0x362044, awningHex = 0xFB7185, sideSign = -1f)
        emitBuilding(batch, x = 5.0f, z = 3.8f, w = 3.0f, h = 5.2f, d = 4.2f, wallHex = 0x48456A, roofHex = 0x24213B, awningHex = 0x34D399, sideSign = -1f)

        // Distant skyline silhouette at end of street
        batch.addBox(null, -2.8f, 3.0f, -15.5f, 3.8f, 6.2f, 2.5f, 0x23193C)
        batch.addBox(null, 1.4f, 4.1f, -16.5f, 4.2f, 8.4f, 2.8f, 0x2B1E47)
        batch.addBox(null, 4.5f, 2.5f, -15.0f, 3.0f, 5.2f, 2.4f, 0x1F1634)
        // Distant glowing windows
        for (wy in 0..2) {
            batch.addBox(null, 0.7f, 2.0f + wy * 1.4f, -15.05f, 0.45f, 0.5f, 0.1f, 0xFDE68A, emissive = 0.8f, unlit = true)
            batch.addBox(null, 1.8f, 2.4f + wy * 1.3f, -15.05f, 0.45f, 0.5f, 0.1f, 0xFDE68A, emissive = 0.8f, unlit = true)
        }

        // Street lamps lining both sides
        for (zPos in floatArrayOf(-5.2f, -0.5f, 4.2f)) {
            emitStreetLamp(batch, x = -2.55f, z = zPos, inwardSign = 1f)
            emitStreetLamp(batch, x = 2.55f, z = zPos - 1.2f, inwardSign = -1f)
        }

        // Blocky leafy trees
        emitTree(batch, x = -2.85f, z = -3.0f, scale = 1.0f)
        emitTree(batch, x = 2.95f, z = 1.4f, scale = 0.92f)
        emitTree(batch, x = 2.85f, z = -5.6f, scale = 1.15f)

        // Park bench on right sidewalk & red fire hydrant on left
        emitBench(batch, x = 3.1f, z = -0.2f)
        batch.addBox(null, -2.55f, 0.40f, 1.8f, 0.22f, 0.48f, 0.22f, 0xEF4444)
        batch.addBox(null, -2.55f, 0.66f, 1.8f, 0.28f, 0.08f, 0.28f, 0xDC2626)

        // Gently drifting stylized clouds in twilight sky
        val drift = (timeSec * 0.25f) % 14f - 7f
        emitCloud(batch, x = -2.6f + drift * 0.3f, y = 7.4f, z = -11f, scale = 1.1f)
        emitCloud(batch, x = 2.8f - drift * 0.2f, y = 8.4f, z = -13f, scale = 0.9f)
        emitCloud(batch, x = 0.2f + drift * 0.15f, y = 6.8f, z = -14.5f, scale = 1.25f)

        // Subtle glowing moon / sunset orb
        batch.addBox(null, -1.8f, 6.2f, -18f, 1.5f, 1.5f, 0.3f, 0xFDE68A, emissive = 0.9f, unlit = true)
    }

    private fun emitBuilding(
        batch: BoxBatch,
        x: Float,
        z: Float,
        w: Float,
        h: Float,
        d: Float,
        wallHex: Int,
        roofHex: Int,
        awningHex: Int,
        sideSign: Float,
    ) {
        // Main wall mass
        batch.addBox(null, x, h * 0.5f, z, w, h, d, wallHex)
        // Roof parapet ledge
        batch.addBox(null, x, h + 0.18f, z, w + 0.28f, 0.36f, d + 0.28f, roofHex)
        // Ground-floor stone trim
        batch.addBox(null, x, 0.35f, z, w + 0.1f, 0.70f, d + 0.1f, GlMath.darken(wallHex, 0.72f))

        val faceX = x + sideSign * (w * 0.5f + 0.04f)
        // Striped storefront awning facing the street
        batch.addBox(null, faceX + sideSign * 0.35f, 1.78f, z, 0.85f, 0.16f, d * 0.65f, awningHex, rz = -sideSign * 14f)
        batch.addBox(null, faceX + sideSign * 0.35f, 1.82f, z, 0.82f, 0.14f, d * 0.22f, 0xF8FAFC, rz = -sideSign * 14f)

        // Glowing ground shop window & door
        batch.addBox(null, faceX, 1.0f, z + d * 0.16f, 0.08f, 1.1f, 1.2f, 0xFCD34D, emissive = 0.78f, unlit = true)
        batch.addBox(null, faceX, 0.90f, z - d * 0.20f, 0.10f, 1.6f, 0.78f, 0x2B213A)

        // Upper glowing windows
        for (wz in floatArrayOf(-d * 0.22f, d * 0.22f)) {
            batch.addBox(null, faceX, 3.1f, z + wz, 0.08f, 0.92f, 0.82f, 0xFDE68A, emissive = 0.72f, unlit = true)
            // Window frame
            batch.addBox(null, faceX + sideSign * 0.02f, 2.62f, z + wz, 0.14f, 0.10f, 0.94f, roofHex)
            batch.addBox(null, faceX + sideSign * 0.03f, 3.1f, z + wz, 0.05f, 0.92f, 0.06f, roofHex)
        }
    }

    private fun emitStreetLamp(batch: BoxBatch, x: Float, z: Float, inwardSign: Float) {
        batch.addBox(null, x, 1.65f, z, 0.12f, 3.1f, 0.12f, 0x1F1B2E)
        batch.addBox(null, x, 0.26f, z, 0.26f, 0.36f, 0.26f, 0x2C2740)
        batch.addBox(null, x + inwardSign * 0.32f, 3.16f, z, 0.72f, 0.10f, 0.12f, 0x1F1B2E)
        // Warm glowing bulb cube
        batch.addBox(null, x + inwardSign * 0.62f, 3.0f, z, 0.28f, 0.26f, 0.28f, 0xFEF3C7, emissive = 1.0f, unlit = true)
        // Soft light halo aura
        batch.addBox(null, x + inwardSign * 0.62f, 3.0f, z, 0.66f, 0.66f, 0.66f, 0xFBBF24, alpha = 0.22f, unlit = true)
    }

    private fun emitTree(batch: BoxBatch, x: Float, z: Float, scale: Float) {
        batch.addBox(null, x, 0.85f * scale, z, 0.34f * scale, 1.6f * scale, 0.34f * scale, 0x6B442A)
        batch.addBox(null, x, 1.95f * scale, z, 1.28f * scale, 0.92f * scale, 1.28f * scale, 0x2E7D5B)
        batch.addBox(null, x + 0.14f * scale, 2.55f * scale, z - 0.1f * scale, 0.92f * scale, 0.68f * scale, 0.92f * scale, 0x45A16F)
        batch.addBox(null, x - 0.1f * scale, 3.0f * scale, z + 0.08f * scale, 0.56f * scale, 0.44f * scale, 0.56f * scale, 0x6EC48A)
    }

    private fun emitBench(batch: BoxBatch, x: Float, z: Float) {
        batch.addBox(null, x, 0.42f, z, 0.54f, 0.10f, 1.35f, 0x9C633B)
        batch.addBox(null, x + 0.22f, 0.72f, z, 0.10f, 0.52f, 1.35f, 0x824F2E)
        batch.addBox(null, x - 0.16f, 0.24f, z - 0.54f, 0.12f, 0.34f, 0.12f, 0x1F1B2E)
        batch.addBox(null, x + 0.16f, 0.24f, z + 0.54f, 0.12f, 0.34f, 0.12f, 0x1F1B2E)
    }

    private fun emitCloud(batch: BoxBatch, x: Float, y: Float, z: Float, scale: Float) {
        batch.addBox(null, x, y, z, 2.4f * scale, 0.55f * scale, 0.9f * scale, 0xD8B4FE, alpha = 0.55f, unlit = true)
        batch.addBox(null, x - 0.3f * scale, y + 0.42f * scale, z, 1.2f * scale, 0.50f * scale, 0.8f * scale, 0xF3E8FF, alpha = 0.58f, unlit = true)
    }

    private fun emitHouseInterior(batch: BoxBatch, timeSec: Float) {
        // Warm hardwood plank floor
        batch.addBox(null, 0f, -0.08f, 0f, 9.6f, 0.16f, 10.0f, 0x6E4932, specularity = 0.24f)
        for (i in -4..4) {
            batch.addBox(null, i * 1.05f, 0.005f, 0f, 0.03f, 0.015f, 10.0f, 0x4E3222)
        }

        // Cozy purple-and-amber woven area rug
        batch.addBox(null, 0f, 0.018f, 0.3f, 3.8f, 0.028f, 3.0f, 0x5B3E8C)
        batch.addBox(null, 0f, 0.024f, 0.3f, 3.2f, 0.025f, 2.4f, 0x7E5BB0)
        batch.addBox(null, 0f, 0.028f, 0.3f, 1.8f, 0.024f, 1.2f, 0xD9A47C)

        // Back wall + left/right walls + warm wood wainscoting
        batch.addBox(null, 0f, 2.6f, -3.9f, 9.6f, 5.2f, 0.3f, 0xD8C9BC)
        batch.addBox(null, 0f, 0.65f, -3.72f, 9.6f, 1.3f, 0.08f, 0x563E3A)
        batch.addBox(null, 0f, 1.32f, -3.68f, 9.6f, 0.10f, 0.14f, 0x3D2A29)

        // Left wall
        batch.addBox(null, -4.6f, 2.6f, 0.6f, 0.3f, 5.2f, 9.4f, 0xC8B7AA)
        batch.addBox(null, -4.42f, 0.65f, 0.6f, 0.08f, 1.3f, 9.4f, 0x4A3431)

        // Right wall
        batch.addBox(null, 4.6f, 2.6f, 0.6f, 0.3f, 5.2f, 9.4f, 0xC8B7AA)
        batch.addBox(null, 4.42f, 0.65f, 0.6f, 0.08f, 1.3f, 9.4f, 0x4A3431)

        // Big cozy window on back wall showing purple twilight sky
        batch.addBox(null, 0f, 2.85f, -3.73f, 2.5f, 1.85f, 0.08f, 0x2F1E54, emissive = 0.4f, unlit = true)
        batch.addBox(null, 0f, 2.4f, -3.71f, 2.4f, 0.9f, 0.06f, 0x7A428A, emissive = 0.4f, unlit = true)
        // Window mullions & frame
        batch.addBox(null, 0f, 2.85f, -3.68f, 0.10f, 1.92f, 0.12f, 0x473332)
        batch.addBox(null, 0f, 2.85f, -3.68f, 2.62f, 0.10f, 0.12f, 0x473332)
        batch.addBox(null, 0f, 1.92f, -3.64f, 2.75f, 0.12f, 0.24f, 0xF5EFEA)
        // Purple curtains flanking window
        batch.addBox(null, -1.55f, 2.65f, -3.58f, 0.55f, 2.4f, 0.18f, 0x6D28D9)
        batch.addBox(null, 1.55f, 2.65f, -3.58f, 0.55f, 2.4f, 0.18f, 0x6D28D9)

        // Cozy plush sofa behind character
        batch.addBox(null, 0f, 0.36f, -2.55f, 3.0f, 0.56f, 1.1f, 0x43386B)
        batch.addBox(null, 0f, 0.78f, -2.98f, 3.0f, 0.76f, 0.28f, 0x352B57)
        batch.addBox(null, -1.38f, 0.62f, -2.55f, 0.28f, 0.52f, 1.1f, 0x352B57)
        batch.addBox(null, 1.38f, 0.62f, -2.55f, 0.28f, 0.52f, 1.1f, 0x352B57)
        // Throw pillows
        batch.addBox(null, -0.95f, 0.78f, -2.65f, 0.44f, 0.42f, 0.18f, 0xFB7185, rz = 12f)
        batch.addBox(null, 0.95f, 0.78f, -2.65f, 0.44f, 0.42f, 0.18f, 0xFBBF24, rz = -10f)

        // Low coffee table slightly to the side so character remains unobstructed
        batch.addBox(null, 2.0f, 0.38f, -0.8f, 1.0f, 0.10f, 1.4f, 0x8F5E3F)
        batch.addBox(null, 1.62f, 0.18f, -1.35f, 0.10f, 0.36f, 0.10f, 0x4A3122)
        batch.addBox(null, 2.38f, 0.18f, -0.25f, 0.10f, 0.36f, 0.10f, 0x4A3122)
        // Steaming ceramic mug on table
        batch.addBox(null, 1.92f, 0.52f, -0.7f, 0.16f, 0.20f, 0.16f, 0xF8FAFC)
        val steam = sin(timeSec * 3.0f) * 0.04f
        batch.addBox(null, 1.92f + steam, 0.72f, -0.7f, 0.06f, 0.10f, 0.06f, 0xFFFFFF, alpha = 0.35f, unlit = true)

        // Bookshelf on left back corner filled with colorful voxel books
        batch.addBox(null, -2.95f, 1.45f, -3.45f, 1.45f, 2.9f, 0.58f, 0x56392A)
        val bookColors = intArrayOf(0xEC4899, 0x38BDF8, 0xFBBF24, 0xA855F7, 0x34D399, 0xFB7185)
        for (shelf in 0..2) {
            val sy = 0.72f + shelf * 0.76f
            batch.addBox(null, -2.95f, sy - 0.18f, -3.42f, 1.30f, 0.08f, 0.54f, 0x3D261C)
            for (b in 0..4) {
                batch.addBox(
                    null,
                    -3.38f + b * 0.22f,
                    sy + 0.05f,
                    -3.38f,
                    0.15f,
                    0.34f + (b % 2) * 0.06f,
                    0.32f,
                    bookColors[(shelf * 3 + b) % bookColors.size],
                )
            }
        }

        // Tall warm floor lamp on right back corner
        batch.addBox(null, 2.7f, 0.06f, -3.0f, 0.56f, 0.12f, 0.56f, 0x262133)
        batch.addBox(null, 2.7f, 1.25f, -3.0f, 0.10f, 2.38f, 0.10f, 0x262133)
        batch.addBox(null, 2.7f, 2.52f, -3.0f, 0.72f, 0.56f, 0.72f, 0xFEF08A, emissive = 0.88f, unlit = true)
        batch.addBox(null, 2.7f, 2.52f, -3.0f, 1.2f, 0.95f, 1.2f, 0xFDE047, alpha = 0.16f, unlit = true)

        // Framed modern art painting on left wall
        batch.addBox(null, -4.40f, 2.3f, -1.3f, 0.08f, 1.25f, 1.65f, 0x352524)
        batch.addBox(null, -4.36f, 2.3f, -1.3f, 0.06f, 1.05f, 1.45f, 0x7C3AED)
        batch.addBox(null, -4.34f, 2.45f, -1.05f, 0.05f, 0.42f, 0.42f, 0xFBBF24)

        // Potted voxel plant
        batch.addBox(null, -2.5f, 0.28f, -1.5f, 0.50f, 0.54f, 0.50f, 0xC26D4A)
        batch.addBox(null, -2.5f, 0.82f, -1.5f, 0.14f, 0.65f, 0.14f, 0x227A4E)
        batch.addBox(null, -2.5f, 1.18f, -1.5f, 0.72f, 0.42f, 0.72f, 0x34A86B)
        batch.addBox(null, -2.42f, 1.45f, -1.45f, 0.42f, 0.32f, 0.42f, 0x56D08A)
    }

    private fun emitSchoolHallway(batch: BoxBatch, timeSec: Float) {
        // Glossy checkered tile floor
        val tileSize = 1.15f
        for (gx in -3..3) {
            for (gz in -9..4) {
                val isLight = (gx + gz) % 2 == 0
                val col = if (isLight) 0x8F8FA8 else 0x4C4A68
                batch.addBox(
                    null,
                    gx * tileSize,
                    -0.06f,
                    gz * tileSize,
                    tileSize - 0.02f,
                    0.12f,
                    tileSize - 0.02f,
                    col,
                    specularity = 0.52f,
                )
            }
        }

        // Corridor ceiling
        batch.addBox(null, 0f, 4.35f, -2.5f, 7.6f, 0.24f, 18f, 0x31304C)

        // Glowing fluorescent ceiling light panels
        for (z in floatArrayOf(-7.5f, -4.0f, -0.5f, 3.0f)) {
            batch.addBox(null, 0f, 4.18f, z, 2.2f, 0.08f, 0.45f, 0xE0F2FE, emissive = 0.96f, unlit = true)
            batch.addBox(null, 0f, 4.02f, z, 2.8f, 0.28f, 0.95f, 0xC4B5FD, alpha = 0.14f, unlit = true)
        }

        // Corridor left & right walls
        batch.addBox(null, -3.55f, 2.15f, -2.5f, 0.28f, 4.5f, 18f, 0xC9CEE2)
        batch.addBox(null, 3.55f, 2.15f, -2.5f, 0.28f, 4.5f, 18f, 0xC9CEE2)
        // Mid-wall painted stripe accent
        batch.addBox(null, -3.38f, 2.65f, -2.5f, 0.06f, 0.22f, 18f, 0x7C3AED)
        batch.addBox(null, 3.38f, 2.65f, -2.5f, 0.06f, 0.22f, 18f, 0x7C3AED)

        // Rows of classic lockers on BOTH sides
        val lockerColors = intArrayOf(0x3B82F6, 0x4F46E5, 0x0EA5E9)
        for (i in 0..8) {
            val zPos = 2.4f - i * 1.18f
            val lColor = lockerColors[i % lockerColors.size]
            // Left bank of lockers
            if (i != 4) {
                emitLocker(batch, x = -2.98f, z = zPos, bodyHex = lColor, faceSign = 1f)
            } else {
                // Classroom doorway gap on left
                batch.addBox(null, -3.36f, 1.35f, zPos, 0.12f, 2.7f, 1.18f, 0x6D4A36)
                batch.addBox(null, -3.28f, 1.85f, zPos, 0.08f, 0.85f, 0.52f, 0xBAE6FD, emissive = 0.45f, unlit = true)
            }
            // Right bank of lockers
            if (i != 3) {
                emitLocker(batch, x = 2.98f, z = zPos, bodyHex = lColor, faceSign = -1f)
            } else {
                // Cork bulletin board with colorful flyers
                batch.addBox(null, 3.34f, 1.85f, zPos, 0.08f, 1.25f, 1.65f, 0xB47B4E)
                batch.addBox(null, 3.29f, 2.02f, zPos - 0.35f, 0.05f, 0.40f, 0.34f, 0xF8FAFC)
                batch.addBox(null, 3.29f, 1.75f, zPos + 0.25f, 0.05f, 0.38f, 0.38f, 0xFDE68A)
                batch.addBox(null, 3.29f, 2.15f, zPos + 0.15f, 0.05f, 0.28f, 0.28f, 0xFB7185)
            }
        }

        // Far end wall with bright glowing double-exit glass doors
        batch.addBox(null, 0f, 2.15f, -10.8f, 7.6f, 4.5f, 0.32f, 0x9FA6C8)
        batch.addBox(null, 0f, 1.55f, -10.58f, 2.4f, 3.0f, 0.14f, 0xDDD6FE, emissive = 0.72f, unlit = true)
        batch.addBox(null, 0f, 1.55f, -10.52f, 0.14f, 3.1f, 0.16f, 0x312E81)
        batch.addBox(null, 0f, 3.28f, -10.54f, 0.92f, 0.36f, 0.14f, 0xEF4444, emissive = 0.85f, unlit = true)

        // Subtle animated wall clock above doorway
        val tick = (timeSec * 30f) % 360f
        batch.addBox(null, 0f, 3.55f, -10.55f, 0.62f, 0.62f, 0.10f, 0xF8FAFC)
        batch.addBox(null, 0f, 3.55f, -10.48f, 0.06f, 0.24f, 0.04f, 0x1E1B4B, rz = -tick)
    }

    private fun emitLocker(batch: BoxBatch, x: Float, z: Float, bodyHex: Int, faceSign: Float) {
        val trimHex = GlMath.darken(bodyHex, 0.74f)
        batch.addBox(null, x, 1.25f, z, 0.82f, 2.46f, 1.06f, bodyHex, specularity = 0.38f)
        val faceX = x + faceSign * 0.42f
        // Door divider seam
        batch.addBox(null, faceX, 1.25f, z, 0.04f, 2.38f, 0.04f, trimHex)
        // Top louver vents
        batch.addBox(null, faceX, 2.15f, z - 0.25f, 0.04f, 0.22f, 0.30f, trimHex)
        batch.addBox(null, faceX, 2.15f, z + 0.25f, 0.04f, 0.22f, 0.30f, trimHex)
        // Metallic silver handles
        batch.addBox(null, faceX + faceSign * 0.02f, 1.30f, z - 0.09f, 0.05f, 0.20f, 0.05f, 0xE2E8F0, specularity = 0.7f)
        batch.addBox(null, faceX + faceSign * 0.02f, 1.30f, z + 0.09f, 0.05f, 0.20f, 0.05f, 0xE2E8F0, specularity = 0.7f)
    }
}
