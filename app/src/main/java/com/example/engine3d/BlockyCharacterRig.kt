package com.example.engine3d

import com.example.model.AnimationType
import com.example.model.CharacterConfig
import com.example.model.ClothingStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class CharacterPose(
    val rootX: Float = 0f,
    val rootY: Float = 0f,
    val rootZ: Float = 0f,
    val rootRotX: Float = 0f,
    val rootRotY: Float = 0f,
    val rootRotZ: Float = 0f,
    val torsoRotX: Float = 0f,
    val torsoRotY: Float = 0f,
    val torsoRotZ: Float = 0f,
    val headRotX: Float = 0f,
    val headRotY: Float = 0f,
    val headRotZ: Float = 0f,
    val leftArmRotX: Float = 0f,
    val leftArmRotZ: Float = 0f,
    val rightArmRotX: Float = 0f,
    val rightArmRotZ: Float = 0f,
    val leftLegRotX: Float = 0f,
    val rightLegRotX: Float = 0f,
    val mouthOpen: Float = 0.08f,
    val eyeScaleY: Float = 1f,
    val eyeShiftX: Float = 0f,
    val browLift: Float = 0f,
    val shadowScale: Float = 1f,
    val shadowAlpha: Float = 0.34f,
)

object BlockyCharacterRig {
    fun evaluatePose(animation: AnimationType, timeSec: Float, durationSec: Float): CharacterPose {
        val t = timeSec
        // Periodic blink every ~3.4 seconds
        val blinkCycle = t % 3.4f
        val blink = if (blinkCycle in 3.22f..3.36f) 0.14f else 1f

        return when (animation) {
            AnimationType.IDLE -> {
                val breath = sin(t * 2.2f)
                CharacterPose(
                    rootY = breath * 0.02f,
                    torsoRotX = breath * 1.5f,
                    headRotY = sin(t * 0.9f) * 8f,
                    headRotX = sin(t * 1.4f) * 3f,
                    leftArmRotX = sin(t * 2.2f + 0.5f) * 4f,
                    rightArmRotX = -sin(t * 2.2f + 0.5f) * 4f,
                    leftArmRotZ = -4f + breath * 1.5f,
                    rightArmRotZ = 4f - breath * 1.5f,
                    eyeScaleY = blink,
                    mouthOpen = 0.08f,
                )
            }

            AnimationType.WALK -> {
                val phase = t * 6.2f
                val stride = sin(phase)
                val bob = abs(cos(phase)) * 0.075f
                val travel = ((t * 0.85f) % 4.0f) - 2.0f
                CharacterPose(
                    rootZ = travel * 0.65f,
                    rootY = bob,
                    torsoRotX = 5f,
                    torsoRotY = -stride * 6f,
                    headRotY = stride * 4f,
                    headRotX = -2f + abs(sin(phase)) * 2f,
                    leftLegRotX = stride * 34f,
                    rightLegRotX = -stride * 34f,
                    leftArmRotX = -stride * 32f,
                    rightArmRotX = stride * 32f,
                    leftArmRotZ = -5f,
                    rightArmRotZ = 5f,
                    eyeScaleY = blink,
                    shadowScale = 1f - bob * 1.1f,
                )
            }

            AnimationType.RUN -> {
                val phase = t * 12.2f
                val stride = sin(phase)
                val bob = abs(sin(phase)) * 0.14f
                val travel = ((t * 2.1f) % 5.6f) - 2.8f
                CharacterPose(
                    rootZ = travel * 0.72f,
                    rootY = bob,
                    torsoRotX = 16f,
                    torsoRotY = -stride * 11f,
                    headRotX = -11f + cos(phase * 2f) * 3f,
                    headRotY = stride * 5f,
                    leftLegRotX = stride * 58f,
                    rightLegRotX = -stride * 58f,
                    leftArmRotX = -stride * 64f - 10f,
                    rightArmRotX = stride * 64f - 10f,
                    leftArmRotZ = -12f,
                    rightArmRotZ = 12f,
                    browLift = -0.02f,
                    mouthOpen = 0.28f,
                    eyeScaleY = blink,
                    shadowScale = 1f - bob * 1.5f,
                    shadowAlpha = 0.34f - bob * 0.6f,
                )
            }

            AnimationType.TALK -> {
                val talkPulse = abs(sin(t * 9.5f)) * (0.4f + 0.6f * abs(sin(t * 3.1f)))
                val gesture = sin(t * 4.4f)
                CharacterPose(
                    rootY = abs(sin(t * 2.6f)) * 0.025f,
                    torsoRotY = sin(t * 2.1f) * 7f,
                    torsoRotX = sin(t * 3.5f) * 2.5f,
                    headRotX = sin(t * 5.0f) * 6f,
                    headRotY = cos(t * 2.2f) * 10f,
                    headRotZ = sin(t * 1.8f) * 4f,
                    leftArmRotX = -42f + gesture * 24f,
                    leftArmRotZ = -14f - abs(gesture) * 10f,
                    rightArmRotX = -58f - gesture * 28f,
                    rightArmRotZ = 16f + abs(sin(t * 3.7f)) * 12f,
                    mouthOpen = 0.12f + talkPulse * 0.88f,
                    browLift = 0.015f * sin(t * 5.2f),
                    eyeScaleY = blink,
                )
            }

            AnimationType.POINT -> {
                val intro = GlMath.easeOutBack((t / 0.45f).coerceIn(0f, 1f))
                val bob = sin(t * 4.2f) * 3f
                CharacterPose(
                    rootY = sin(t * 2.8f) * 0.015f,
                    torsoRotY = -18f * intro,
                    torsoRotX = 6f * intro,
                    headRotY = 14f * intro,
                    headRotX = -4f * intro,
                    rightArmRotX = (-98f + bob) * intro,
                    rightArmRotZ = 12f * intro,
                    leftArmRotX = 12f * intro,
                    leftArmRotZ = -20f * intro,
                    leftLegRotX = -10f * intro,
                    rightLegRotX = 10f * intro,
                    mouthOpen = 0.25f + 0.18f * abs(sin(t * 7f)),
                    browLift = 0.025f * intro,
                    eyeScaleY = blink,
                )
            }

            AnimationType.LOOK_AROUND -> {
                val sweep = sin(t * 1.9f)
                val quickGlance = sin(t * 3.8f) * 0.25f
                val headYaw = (sweep * 42f + quickGlance * 15f)
                CharacterPose(
                    rootY = sin(t * 2.0f) * 0.018f,
                    torsoRotY = sweep * 14f,
                    headRotY = headYaw,
                    headRotX = -8f + cos(t * 1.9f) * 6f,
                    headRotZ = sweep * 5f,
                    leftArmRotX = -18f + cos(t * 2.1f) * 6f,
                    leftArmRotZ = -16f,
                    rightArmRotX = -48f - sin(t * 1.9f) * 10f,
                    rightArmRotZ = 20f,
                    eyeShiftX = sweep * 0.025f,
                    browLift = 0.032f,
                    mouthOpen = 0.14f,
                    eyeScaleY = blink,
                )
            }

            AnimationType.SURPRISE -> {
                val cycle = t % 2.4f
                val jump = if (cycle < 0.55f) {
                    sin((cycle / 0.55f) * Math.PI.toFloat()) * 0.42f
                } else {
                    0f
                }
                val recoil = GlMath.easeOutBack((cycle / 0.3f).coerceIn(0f, 1f))
                val shiver = if (cycle > 0.45f) sin(t * 34f) * 2.5f else 0f
                CharacterPose(
                    rootY = jump,
                    rootZ = -0.18f * recoil,
                    torsoRotX = -14f * recoil,
                    torsoRotZ = shiver,
                    headRotX = -12f * recoil,
                    headRotY = shiver * 1.2f,
                    leftArmRotX = -148f * recoil,
                    leftArmRotZ = -34f * recoil,
                    rightArmRotX = -148f * recoil,
                    rightArmRotZ = 34f * recoil,
                    leftLegRotX = if (jump > 0.05f) 24f else -8f * recoil,
                    rightLegRotX = if (jump > 0.05f) -18f else 8f * recoil,
                    mouthOpen = 0.95f * recoil,
                    browLift = 0.055f * recoil,
                    eyeScaleY = 1.28f * recoil.coerceAtLeast(0.7f),
                    shadowScale = (1f - jump * 0.9f).coerceAtLeast(0.5f),
                    shadowAlpha = (0.34f - jump * 0.35f).coerceAtLeast(0.14f),
                )
            }

            AnimationType.FALL -> {
                val loopDur = durationSec.coerceAtLeast(2.8f)
                val localT = t % loopDur
                return when {
                    localT < 0.55f -> {
                        // Anticipation wobble
                        val w = sin(localT * 26f)
                        CharacterPose(
                            rootZ = w * 0.04f,
                            torsoRotZ = w * 9f,
                            torsoRotX = 12f * (localT / 0.55f),
                            leftArmRotX = -60f - w * 28f,
                            leftArmRotZ = -32f,
                            rightArmRotX = -60f + w * 28f,
                            rightArmRotZ = 32f,
                            leftLegRotX = w * 18f,
                            rightLegRotX = -w * 18f,
                            browLift = 0.045f,
                            mouthOpen = 0.65f,
                        )
                    }
                    localT < 1.15f -> {
                        // Tumble backward onto the floor
                        val p = GlMath.easeInQuad((localT - 0.55f) / 0.60f)
                        CharacterPose(
                            rootY = (1f - p) * 0.14f + p * 0.20f,
                            rootZ = -p * 0.35f,
                            rootRotX = -88f * p,
                            leftArmRotX = -150f * p - 30f * (1f - p),
                            leftArmRotZ = -48f * p,
                            rightArmRotX = -140f * p - 30f * (1f - p),
                            rightArmRotZ = 48f * p,
                            leftLegRotX = 28f * p,
                            rightLegRotX = -12f * p,
                            browLift = 0.05f,
                            mouthOpen = 0.95f,
                            shadowScale = 1f + p * 0.55f,
                            shadowAlpha = 0.30f,
                        )
                    }
                    else -> {
                        // Impact bounce + dizzy floor rest
                        val after = localT - 1.15f
                        val bounce = GlMath.bounceDecay(after / 0.7f) * 0.22f
                        val dizzy = sin(after * 9f) * 8f * (1f - GlMath.clamp01(after / 1.8f))
                        CharacterPose(
                            rootY = 0.20f + bounce,
                            rootZ = -0.35f,
                            rootRotX = -88f,
                            headRotY = dizzy * 2.2f,
                            headRotZ = dizzy,
                            leftArmRotX = -125f,
                            leftArmRotZ = -58f,
                            rightArmRotX = -112f,
                            rightArmRotZ = 62f,
                            leftLegRotX = 14f,
                            rightLegRotX = 6f,
                            eyeScaleY = 0.25f,
                            mouthOpen = 0.45f,
                            shadowScale = 1.6f,
                            shadowAlpha = 0.26f,
                        )
                    }
                }
            }
        }
    }

    fun emitCharacter(
        batch: BoxBatch,
        character: CharacterConfig,
        pose: CharacterPose,
        worldX: Float = 0f,
        worldZ: Float = 0f,
        facingYawDeg: Float = 0f,
    ) {
        val skinDark = GlMath.darken(character.skinHex, 0.88f)
        val hairDark = GlMath.darken(character.hairHex, 0.78f)
        val shirtDark = GlMath.darken(character.shirtHex, 0.82f)
        val pantsDark = GlMath.darken(character.pantsHex, 0.82f)
        val shoeSole = 0xE2E8F0

        // Ground contact shadow
        batch.addBox(
            parent = null,
            cx = worldX + pose.rootX,
            cy = 0.012f,
            cz = worldZ + pose.rootZ,
            sx = 0.82f * pose.shadowScale,
            sy = 0.01f,
            sz = 0.72f * pose.shadowScale,
            colorHex = 0x050408,
            alpha = pose.shadowAlpha,
            unlit = true,
        )

        // Character root transform
        val root = batch.buildMatrix(
            parent = null,
            tx = worldX + pose.rootX,
            ty = pose.rootY,
            tz = worldZ + pose.rootZ,
            rx = pose.rootRotX,
            ry = facingYawDeg + pose.rootRotY,
            rz = pose.rootRotZ,
        )

        // Pelvis / Hip base
        batch.addBox(root, 0f, 0.72f, 0f, 0.50f, 0.14f, 0.30f, pantsDark)

        // --- LEGS (Hip pivot at y = 0.70) ---
        emitLeg(batch, root, side = -1f, rotX = pose.leftLegRotX, character.pantsHex, character.shoeHex, shoeSole)
        emitLeg(batch, root, side = 1f, rotX = pose.rightLegRotX, character.pantsHex, character.shoeHex, shoeSole)

        // --- TORSO (Waist pivot at y = 0.78) ---
        val torso = batch.buildMatrix(
            parent = root,
            tx = 0f,
            ty = 0.78f,
            tz = 0f,
            rx = pose.torsoRotX,
            ry = pose.torsoRotY,
            rz = pose.torsoRotZ,
        )

        // Core torso block
        batch.addBox(torso, 0f, 0.30f, 0f, 0.54f, 0.60f, 0.32f, character.shirtHex, specularity = 0.18f)

        // Outfit styling details
        when (character.clothingStyle) {
            ClothingStyle.CASUAL_TEE -> {
                // Collar ring & subtle graphic chest stripe
                batch.addBox(torso, 0f, 0.59f, 0f, 0.30f, 0.05f, 0.28f, character.accentHex)
                batch.addBox(torso, 0f, 0.37f, 0.165f, 0.38f, 0.10f, 0.02f, character.accentHex)
                batch.addBox(torso, 0f, 0.03f, 0f, 0.55f, 0.06f, 0.33f, shirtDark)
            }
            ClothingStyle.HOODIE -> {
                // Front kangaroo pocket, hood block on back, drawstrings
                batch.addBox(torso, 0f, 0.16f, 0.166f, 0.36f, 0.16f, 0.03f, shirtDark)
                batch.addBox(torso, 0f, 0.55f, -0.17f, 0.42f, 0.22f, 0.14f, shirtDark)
                batch.addBox(torso, -0.07f, 0.44f, 0.168f, 0.035f, 0.22f, 0.025f, character.accentHex)
                batch.addBox(torso, 0.07f, 0.44f, 0.168f, 0.035f, 0.22f, 0.025f, character.accentHex)
                batch.addBox(torso, 0f, 0.02f, 0f, 0.56f, 0.06f, 0.34f, shirtDark)
            }
            ClothingStyle.VARSITY_JACKET -> {
                // Contrasting center placket, crest badge, striped rib hem
                batch.addBox(torso, 0f, 0.30f, 0.165f, 0.07f, 0.56f, 0.025f, character.accentHex)
                batch.addBox(torso, 0.14f, 0.40f, 0.168f, 0.11f, 0.12f, 0.025f, character.accentHex)
                batch.addBox(torso, 0f, 0.03f, 0f, 0.56f, 0.06f, 0.34f, character.accentHex)
                batch.addBox(torso, 0f, 0.59f, 0f, 0.36f, 0.05f, 0.32f, character.accentHex)
            }
            ClothingStyle.COAT -> {
                // Longer coat tails + lapels + belt buckle
                batch.addBox(torso, 0f, -0.08f, 0f, 0.58f, 0.24f, 0.35f, shirtDark)
                batch.addBox(torso, -0.11f, 0.46f, 0.168f, 0.11f, 0.26f, 0.03f, character.accentHex)
                batch.addBox(torso, 0.11f, 0.46f, 0.168f, 0.11f, 0.26f, 0.03f, character.accentHex)
                batch.addBox(torso, 0f, 0.12f, 0f, 0.59f, 0.06f, 0.36f, 0x1F1A24)
                batch.addBox(torso, 0f, 0.12f, 0.185f, 0.09f, 0.07f, 0.025f, 0xFBBF24)
            }
        }

        // --- ARMS (Shoulder pivot at y = 0.52 of torso) ---
        val sleeveColor = when (character.clothingStyle) {
            ClothingStyle.VARSITY_JACKET -> character.accentHex
            ClothingStyle.CASUAL_TEE -> character.shirtHex
            else -> character.shirtHex
        }
        val shortSleeve = character.clothingStyle == ClothingStyle.CASUAL_TEE

        emitArm(
            batch, torso, side = -1f,
            rotX = pose.leftArmRotX, rotZ = pose.leftArmRotZ,
            sleeveHex = sleeveColor, cuffHex = shirtDark, skinHex = character.skinHex,
            shortSleeve = shortSleeve,
        )
        emitArm(
            batch, torso, side = 1f,
            rotX = pose.rightArmRotX, rotZ = pose.rightArmRotZ,
            sleeveHex = sleeveColor, cuffHex = shirtDark, skinHex = character.skinHex,
            shortSleeve = shortSleeve,
        )

        // Neck block
        batch.addBox(torso, 0f, 0.64f, 0f, 0.20f, 0.10f, 0.20f, skinDark)

        // --- HEAD (Pivot at y = 0.68 of torso) ---
        val head = batch.buildMatrix(
            parent = torso,
            tx = 0f,
            ty = 0.68f,
            tz = 0f,
            rx = pose.headRotX,
            ry = pose.headRotY,
            rz = pose.headRotZ,
        )

        // Base head cube
        batch.addBox(head, 0f, 0.24f, 0f, 0.48f, 0.46f, 0.46f, character.skinHex, specularity = 0.12f)

        // Ears (subtle blocky charm)
        batch.addBox(head, -0.25f, 0.22f, -0.02f, 0.05f, 0.11f, 0.09f, skinDark)
        batch.addBox(head, 0.25f, 0.22f, -0.02f, 0.05f, 0.11f, 0.09f, skinDark)

        // Hair cap + sculpted blocky fringe & side volume
        batch.addBox(head, 0f, 0.49f, -0.01f, 0.52f, 0.12f, 0.50f, character.hairHex, specularity = 0.28f)
        batch.addBox(head, 0f, 0.28f, -0.22f, 0.51f, 0.42f, 0.10f, hairDark, specularity = 0.22f)
        batch.addBox(head, -0.24f, 0.34f, -0.06f, 0.07f, 0.24f, 0.34f, hairDark)
        batch.addBox(head, 0.24f, 0.34f, -0.06f, 0.07f, 0.24f, 0.34f, hairDark)
        // Stylish front swoop fringe
        batch.addBox(head, -0.08f, 0.43f, 0.22f, 0.32f, 0.11f, 0.08f, character.hairHex, rz = -6f)
        batch.addBox(head, 0.15f, 0.40f, 0.21f, 0.18f, 0.09f, 0.07f, hairDark, rz = 8f)

        // --- TWO EYES (White sclera + pupil + bright specular dot) ---
        val eyeH = 0.088f * pose.eyeScaleY.coerceIn(0.12f, 1.35f)
        val pupilH = 0.062f * pose.eyeScaleY.coerceIn(0.12f, 1.3f)
        val eyeZ = 0.233f

        for (side in floatArrayOf(-1f, 1f)) {
            val ex = side * 0.11f
            // Sclera
            batch.addBox(head, ex, 0.24f, eyeZ, 0.096f, eyeH, 0.02f, 0xFFFFFF, emissive = 0.25f, unlit = true)
            // Pupil
            if (pose.eyeScaleY > 0.3f) {
                batch.addBox(
                    head,
                    ex + pose.eyeShiftX,
                    0.235f,
                    eyeZ + 0.008f,
                    0.056f,
                    pupilH,
                    0.018f,
                    0x14111D,
                    unlit = true,
                )
                // Catchlight highlight
                batch.addBox(
                    head,
                    ex + pose.eyeShiftX + 0.015f,
                    0.255f,
                    eyeZ + 0.015f,
                    0.020f,
                    0.020f,
                    0.012f,
                    0xFFFFFF,
                    emissive = 0.9f,
                    unlit = true,
                )
            }
            // Eyebrow
            batch.addBox(
                head,
                ex,
                0.32f + pose.browLift,
                eyeZ + 0.005f,
                0.11f,
                0.028f,
                0.024f,
                hairDark,
                rz = side * (pose.browLift * 140f).coerceIn(-12f, 12f),
            )
        }

        // Subtle rosy cheeks
        batch.addBox(head, -0.17f, 0.16f, 0.232f, 0.06f, 0.032f, 0.012f, 0xF59EA8, alpha = 0.45f, unlit = true)
        batch.addBox(head, 0.17f, 0.16f, 0.232f, 0.06f, 0.032f, 0.012f, 0xF59EA8, alpha = 0.45f, unlit = true)

        // Expressive Mouth (opens for TALK / SURPRISE / FALL)
        val mouthH = (0.024f + pose.mouthOpen * 0.072f).coerceIn(0.024f, 0.095f)
        val mouthW = (0.12f - pose.mouthOpen * 0.025f).coerceIn(0.075f, 0.13f)
        val mouthColor = if (pose.mouthOpen > 0.35f) 0x3A1624 else GlMath.darken(character.skinHex, 0.62f)
        batch.addBox(head, 0f, 0.105f, 0.233f, mouthW, mouthH, 0.02f, mouthColor, unlit = true)
        if (pose.mouthOpen > 0.45f) {
            // Subtle upper teeth highlight when speaking loudly / surprised
            batch.addBox(head, 0f, 0.105f + mouthH * 0.3f, 0.240f, mouthW * 0.72f, 0.018f, 0.012f, 0xF8FAFC, unlit = true)
        }
    }

    private fun emitArm(
        batch: BoxBatch,
        torso: FloatArray,
        side: Float,
        rotX: Float,
        rotZ: Float,
        sleeveHex: Int,
        cuffHex: Int,
        skinHex: Int,
        shortSleeve: Boolean,
    ) {
        val arm = batch.buildMatrix(
            parent = torso,
            tx = side * 0.36f,
            ty = 0.52f,
            tz = 0f,
            rx = rotX,
            rz = rotZ,
        )
        if (shortSleeve) {
            batch.addBox(arm, 0f, -0.09f, 0f, 0.19f, 0.22f, 0.20f, sleeveHex)
            batch.addBox(arm, 0f, -0.34f, 0f, 0.16f, 0.32f, 0.17f, skinHex)
        } else {
            batch.addBox(arm, 0f, -0.22f, 0f, 0.19f, 0.44f, 0.20f, sleeveHex)
            batch.addBox(arm, 0f, -0.44f, 0f, 0.185f, 0.06f, 0.195f, cuffHex)
            batch.addBox(arm, 0f, -0.52f, 0f, 0.16f, 0.14f, 0.16f, skinHex)
        }
    }

    private fun emitLeg(
        batch: BoxBatch,
        root: FloatArray,
        side: Float,
        rotX: Float,
        pantsHex: Int,
        shoeHex: Int,
        soleHex: Int,
    ) {
        val leg = batch.buildMatrix(
            parent = root,
            tx = side * 0.135f,
            ty = 0.68f,
            tz = 0f,
            rx = rotX,
        )
        // Upper + lower pants block
        batch.addBox(leg, 0f, -0.28f, 0f, 0.21f, 0.54f, 0.22f, pantsHex)
        // Shoe body extending slightly forward
        batch.addBox(leg, 0f, -0.60f, 0.045f, 0.22f, 0.12f, 0.30f, shoeHex, specularity = 0.35f)
        // Clean sole strip
        batch.addBox(leg, 0f, -0.66f, 0.045f, 0.225f, 0.036f, 0.31f, soleHex)
    }
}
