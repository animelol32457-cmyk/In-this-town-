package com.example.model

import java.util.UUID
import kotlin.math.max
import kotlin.math.min

enum class EnvironmentType(
    val displayName: String,
    val shortName: String,
    val accentHex: Int,
) {
    TOWN_STREET("Small Town Street", "Street", 0x8B5CF6),
    HOUSE_INTERIOR("House Interior", "House", 0xF59E0B),
    SCHOOL_HALLWAY("School Hallway", "School", 0x38BDF8),
}

enum class AnimationType(
    val displayName: String,
) {
    IDLE("Idle"),
    WALK("Walk"),
    RUN("Run"),
    TALK("Talk"),
    POINT("Point"),
    LOOK_AROUND("Look Around"),
    SURPRISE("Surprise"),
    FALL("Fall"),
}

enum class CameraMove(
    val displayName: String,
) {
    ORBIT_DRIFT("Orbit Drift"),
    DOLLY_IN("Dolly In"),
    HERO_LOW("Hero Low"),
    SIDE_TRACK("Side Track"),
    DRAMATIC_ZOOM("Drama Zoom"),
}

enum class ClothingStyle(
    val displayName: String,
) {
    CASUAL_TEE("Tee"),
    HOODIE("Hoodie"),
    VARSITY_JACKET("Varsity"),
    COAT("Coat"),
}

data class CharacterConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val skinHex: Int,
    val hairHex: Int,
    val shirtHex: Int,
    val accentHex: Int,
    val pantsHex: Int,
    val shoeHex: Int,
    val clothingStyle: ClothingStyle = ClothingStyle.HOODIE,
)

data class StoryScene(
    val id: String = UUID.randomUUID().toString(),
    val narration: String,
    val environment: EnvironmentType,
    val animation: AnimationType,
    val characterId: String,
    val cameraMove: CameraMove = CameraMove.ORBIT_DRIFT,
    val durationSec: Float = 3.5f,
)

object ColorPalettes {
    val skinSwatches = listOf(
        0xF5D0B5, 0xE8BE9E, 0xD9A47C, 0xB87E56, 0x8D5A3B, 0x5E3A26,
    )
    val hairSwatches = listOf(
        0x231F20, 0x4E342E, 0x8D5524, 0xD4A359, 0xB84A39, 0x6D28D9, 0x2563EB, 0xE2E8F0,
    )
    val clothingSwatches = listOf(
        0x7C3AED, 0xEC4899, 0x3B82F6, 0x10B981, 0xF59E0B, 0xEF4444, 0xF8FAFC, 0x1E293B,
        0x0EA5E9, 0x8B5CF6, 0xF97316, 0x14B8A6,
    )
    val pantsSwatches = listOf(
        0x1E293B, 0x334155, 0x1D4ED8, 0x4C1D95, 0x78350F, 0x3F3F46, 0x0F766E, 0x991B1B,
    )
    val shoeSwatches = listOf(
        0xF8FAFC, 0x111827, 0xDC2626, 0x7C3AED, 0xF59E0B, 0x0284C7,
    )
}

object StoryPresets {
    fun defaultCharacters(): List<CharacterConfig> = listOf(
        CharacterConfig(
            id = "char_leo",
            name = "Leo",
            skinHex = 0xE8BE9E,
            hairHex = 0x2E2018,
            shirtHex = 0x7C3AED,
            accentHex = 0xC4B5FD,
            pantsHex = 0x1E293B,
            shoeHex = 0xF8FAFC,
            clothingStyle = ClothingStyle.HOODIE,
        ),
        CharacterConfig(
            id = "char_maya",
            name = "Maya",
            skinHex = 0xB87E56,
            hairHex = 0x1B1722,
            shirtHex = 0xEC4899,
            accentHex = 0xFDE68A,
            pantsHex = 0x334155,
            shoeHex = 0xF8FAFC,
            clothingStyle = ClothingStyle.VARSITY_JACKET,
        ),
        CharacterConfig(
            id = "char_devon",
            name = "Devon",
            skinHex = 0x8D5A3B,
            hairHex = 0x231F20,
            shirtHex = 0x0EA5E9,
            accentHex = 0xE0F2FE,
            pantsHex = 0x3F3F46,
            shoeHex = 0xF59E0B,
            clothingStyle = ClothingStyle.COAT,
        ),
    )

    val sampleNarration =
        "Leo walked down Maple Street under the glowing purple twilight. " +
            "Suddenly, he heard a strange clatter echo from inside the house. " +
            "He stopped and looked around the cozy living room in confusion. " +
            "Maya jumped into the school hallway pointing at a hidden locker key! " +
            "Leo sprinted past the lockers trying to beat the bell. " +
            "Whoa, he slipped on his backpack and tumbled right to the floor!"

    val alternateSamples: List<Pair<String, String>> = listOf(
        "Locker Mystery" to sampleNarration,
        "Street Chase" to (
            "Maya stood quietly on the quiet town street watching the lights flicker. " +
                "She spotted a glowing envelope and pointed straight toward the alley. " +
                "Without hesitation she started running as fast as she could! " +
                "Suddenly a stray cat leapt out and startled her mid-step. " +
                "Devon leaned casually inside the house explaining the whole prank."
            ),
        "Hallway Comedy" to (
            "Devon strolled calmly down the bright school hallway before first period. " +
                "He said nobody would ever notice his brand new lucky jacket. " +
                "He looked around proudly waiting for someone to compliment it. " +
                "Then he gasped when he realized his shirt was on backwards. " +
                "He panicked and ran straight back home before the bell rang!"
            ),
    )
}

object StoryParser {
    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+|\\n+")

    fun splitNarrationIntoScenes(
        rawText: String,
        characters: List<CharacterConfig>,
        existingScenes: List<StoryScene> = emptyList(),
    ): List<StoryScene> {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return emptyList()

        val sentences = cleaned
            .split(sentenceSplitRegex)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (sentences.isEmpty()) return emptyList()
        val fallbackCharId = characters.firstOrNull()?.id ?: "char_leo"

        return sentences.mapIndexed { idx, sentence ->
            val lower = sentence.lowercase()
            val matchedExisting = existingScenes.getOrNull(idx)

            val environment = inferEnvironment(lower, idx)
            val animation = inferAnimation(lower, idx)
            val characterId = inferCharacter(lower, characters, fallbackCharId, idx)
            val cameraMove = inferCamera(animation, idx)
            val wordCount = sentence.split(Regex("\\s+")).count { it.isNotBlank() }
            val duration = min(6.5f, max(2.6f, 1.4f + wordCount * 0.24f))

            StoryScene(
                id = matchedExisting?.id ?: UUID.randomUUID().toString(),
                narration = sentence,
                environment = environment,
                animation = animation,
                characterId = characterId,
                cameraMove = cameraMove,
                durationSec = (kotlin.math.round(duration * 2f) / 2f),
            )
        }
    }

    private fun inferEnvironment(lower: String, idx: Int): EnvironmentType = when {
        listOf("school", "hallway", "locker", "class", "bell", "backpack", "corridor")
            .any { lower.contains(it) } -> EnvironmentType.SCHOOL_HALLWAY

        listOf("house", "home", "room", "sofa", "living", "couch", "inside", "kitchen", "door")
            .any { lower.contains(it) } -> EnvironmentType.HOUSE_INTERIOR

        listOf("street", "town", "road", "alley", "sidewalk", "outside", "lamp", "twilight", "park")
            .any { lower.contains(it) } -> EnvironmentType.TOWN_STREET

        else -> EnvironmentType.entries[idx % EnvironmentType.entries.size]
    }

    private fun inferAnimation(lower: String, idx: Int): AnimationType = when {
        listOf("fall", "fell", "trip", "slip", "tumble", "crash", "collapse")
            .any { lower.contains(it) } -> AnimationType.FALL

        listOf("surprise", "sudden", "shock", "gasp", "startle", "whoa", "leapt", "jump", "wow")
            .any { lower.contains(it) } -> AnimationType.SURPRISE

        listOf("run", "ran", "sprint", "chase", "dash", "rush", "panic")
            .any { lower.contains(it) } -> AnimationType.RUN

        listOf("point", "spot", "show", "there", "toward")
            .any { lower.contains(it) } -> AnimationType.POINT

        listOf("look around", "search", "confusion", "wander", "wonder", "watch")
            .any { lower.contains(it) } -> AnimationType.LOOK_AROUND

        listOf("say", "said", "talk", "explain", "whisper", "shout", "ask", "tell")
            .any { lower.contains(it) } -> AnimationType.TALK

        listOf("walk", "stroll", "step", "pace", "head")
            .any { lower.contains(it) } -> AnimationType.WALK

        listOf("stand", "stood", "wait", "quiet")
            .any { lower.contains(it) } -> AnimationType.IDLE

        else -> when (idx % 5) {
            0 -> AnimationType.WALK
            1 -> AnimationType.TALK
            2 -> AnimationType.LOOK_AROUND
            3 -> AnimationType.POINT
            else -> AnimationType.SURPRISE
        }
    }

    private fun inferCharacter(
        lower: String,
        characters: List<CharacterConfig>,
        fallbackId: String,
        idx: Int,
    ): String {
        val explicit = characters.firstOrNull { char ->
            char.name.isNotBlank() && lower.contains(char.name.lowercase())
        }
        if (explicit != null) return explicit.id
        if (lower.contains("she ") || lower.contains("her ")) {
            val maya = characters.firstOrNull { it.name.equals("Maya", ignoreCase = true) }
            if (maya != null) return maya.id
        }
        return if (characters.isEmpty()) fallbackId else characters[0].id
    }

    private fun inferCamera(animation: AnimationType, idx: Int): CameraMove = when (animation) {
        AnimationType.RUN -> CameraMove.SIDE_TRACK
        AnimationType.SURPRISE -> CameraMove.DRAMATIC_ZOOM
        AnimationType.FALL -> CameraMove.HERO_LOW
        AnimationType.POINT -> CameraMove.DOLLY_IN
        AnimationType.LOOK_AROUND -> CameraMove.ORBIT_DRIFT
        else -> CameraMove.entries[idx % CameraMove.entries.size]
    }
}
