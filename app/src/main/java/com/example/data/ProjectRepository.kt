package com.example.data

import android.content.Context
import com.example.model.AnimationType
import com.example.model.CameraMove
import com.example.model.CharacterConfig
import com.example.model.ClothingStyle
import com.example.model.EnvironmentType
import com.example.model.StoryScene
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedProject(
    val narrationText: String,
    val characters: List<CharacterConfig>,
    val scenes: List<StoryScene>,
    val showSubtitles: Boolean,
)

class ProjectRepository(context: Context) {
    private val file = File(context.filesDir, "townstory_project_v1.json")

    fun loadProject(): SavedProject? = runCatching {
        if (!file.exists()) return null
        val root = JSONObject(file.readText())
        val narration = root.optString("narration", "")
        val showSubtitles = root.optBoolean("showSubtitles", true)

        val charsArr = root.optJSONArray("characters") ?: JSONArray()
        val characters = buildList {
            for (i in 0 until charsArr.length()) {
                val obj = charsArr.getJSONObject(i)
                add(
                    CharacterConfig(
                        id = obj.getString("id"),
                        name = obj.optString("name", "Hero"),
                        skinHex = obj.optInt("skinHex", 0xE8BE9E),
                        hairHex = obj.optInt("hairHex", 0x2E2018),
                        shirtHex = obj.optInt("shirtHex", 0x7C3AED),
                        accentHex = obj.optInt("accentHex", 0xC4B5FD),
                        pantsHex = obj.optInt("pantsHex", 0x1E293B),
                        shoeHex = obj.optInt("shoeHex", 0xF8FAFC),
                        clothingStyle = enumOrDefault(
                            obj.optString("clothingStyle"),
                            ClothingStyle.HOODIE,
                        ),
                    ),
                )
            }
        }
        if (characters.isEmpty()) return null

        val scenesArr = root.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList {
            for (i in 0 until scenesArr.length()) {
                val obj = scenesArr.getJSONObject(i)
                add(
                    StoryScene(
                        id = obj.getString("id"),
                        narration = obj.optString("narration", ""),
                        environment = enumOrDefault(
                            obj.optString("environment"),
                            EnvironmentType.TOWN_STREET,
                        ),
                        animation = enumOrDefault(
                            obj.optString("animation"),
                            AnimationType.IDLE,
                        ),
                        characterId = obj.optString("characterId", characters.first().id),
                        cameraMove = enumOrDefault(
                            obj.optString("cameraMove"),
                            CameraMove.ORBIT_DRIFT,
                        ),
                        durationSec = obj.optDouble("durationSec", 3.5).toFloat().coerceIn(1.5f, 8f),
                    ),
                )
            }
        }
        if (scenes.isEmpty()) return null
        SavedProject(narration, characters, scenes, showSubtitles)
    }.getOrNull()

    fun saveProject(project: SavedProject) {
        runCatching {
            val root = JSONObject()
            root.put("narration", project.narrationText)
            root.put("showSubtitles", project.showSubtitles)

            val charsArr = JSONArray()
            for (c in project.characters) {
                charsArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("skinHex", c.skinHex)
                        put("hairHex", c.hairHex)
                        put("shirtHex", c.shirtHex)
                        put("accentHex", c.accentHex)
                        put("pantsHex", c.pantsHex)
                        put("shoeHex", c.shoeHex)
                        put("clothingStyle", c.clothingStyle.name)
                    },
                )
            }
            root.put("characters", charsArr)

            val scenesArr = JSONArray()
            for (s in project.scenes) {
                scenesArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("narration", s.narration)
                        put("environment", s.environment.name)
                        put("animation", s.animation.name)
                        put("characterId", s.characterId)
                        put("cameraMove", s.cameraMove.name)
                        put("durationSec", s.durationSec.toDouble())
                    },
                )
            }
            root.put("scenes", scenesArr)
            file.writeText(root.toString())
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
}
