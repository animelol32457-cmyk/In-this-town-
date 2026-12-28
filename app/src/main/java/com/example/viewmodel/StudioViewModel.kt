package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProjectRepository
import com.example.data.SavedProject
import com.example.export.ExportProgress
import com.example.export.ExportResult
import com.example.export.Mp4VideoExporter
import com.example.model.AnimationType
import com.example.model.CameraMove
import com.example.model.CharacterConfig
import com.example.model.ClothingStyle
import com.example.model.ColorPalettes
import com.example.model.EnvironmentType
import com.example.model.StoryParser
import com.example.model.StoryPresets
import com.example.model.StoryScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

enum class StudioTab(val label: String) {
    SCRIPT("Script"),
    DIRECTOR("Director"),
    CAST("Cast"),
}

enum class PlayMode {
    SEQUENCE,
    SINGLE_SCENE,
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: ExportProgress) : ExportUiState
    data class Success(val result: ExportResult) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

data class StudioUiState(
    val narrationText: String = StoryPresets.sampleNarration,
    val characters: List<CharacterConfig> = StoryPresets.defaultCharacters(),
    val scenes: List<StoryScene> = emptyList(),
    val activeSceneIndex: Int = 0,
    val selectedCharacterEditId: String = "char_leo",
    val activeTab: StudioTab = StudioTab.DIRECTOR,
    val isPlaying: Boolean = true,
    val playMode: PlayMode = PlayMode.SEQUENCE,
    val sceneElapsedSec: Float = 0f,
    val showSubtitles: Boolean = true,
    val userYawDeg: Float = 0f,
    val userPitchDeg: Float = 0f,
    val exportState: ExportUiState = ExportUiState.Idle,
    val statusNotice: String? = null,
) {
    val activeScene: StoryScene?
        get() = scenes.getOrNull(activeSceneIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0)))

    val activeCharacter: CharacterConfig
        get() {
            val sceneCharId = activeScene?.characterId
            return characters.firstOrNull { it.id == sceneCharId }
                ?: characters.firstOrNull()
                ?: StoryPresets.defaultCharacters().first()
        }

    val editingCharacter: CharacterConfig
        get() = characters.firstOrNull { it.id == selectedCharacterEditId }
            ?: activeCharacter

    val totalDurationSec: Float
        get() = scenes.sumOf { it.durationSec.toDouble() }.toFloat()

    val globalElapsedSec: Float
        get() {
            if (scenes.isEmpty()) return 0f
            val before = scenes.take(activeSceneIndex.coerceIn(0, scenes.size)).sumOf { it.durationSec.toDouble() }.toFloat()
            return before + sceneElapsedSec
        }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProjectRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null
    private var exportJob: Job? = null
    private val exportCancelled = AtomicBoolean(false)

    init {
        startPlaybackClock()
    }

    private fun loadInitialState(): StudioUiState {
        val saved = repository.loadProject()
        if (saved != null) {
            return StudioUiState(
                narrationText = saved.narrationText,
                characters = saved.characters,
                scenes = saved.scenes,
                selectedCharacterEditId = saved.characters.first().id,
                showSubtitles = saved.showSubtitles,
                isPlaying = true,
            )
        }
        val chars = StoryPresets.defaultCharacters()
        val scenes = StoryParser.splitNarrationIntoScenes(StoryPresets.sampleNarration, chars)
        return StudioUiState(
            narrationText = StoryPresets.sampleNarration,
            characters = chars,
            scenes = scenes,
            selectedCharacterEditId = chars.first().id,
            isPlaying = true,
        )
    }

    private fun persistCurrent() {
        val state = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProject(
                SavedProject(
                    narrationText = state.narrationText,
                    characters = state.characters,
                    scenes = state.scenes,
                    showSubtitles = state.showSubtitles,
                ),
            )
        }
    }

    private fun startPlaybackClock() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastNanos = System.nanoTime()
            while (isActive) {
                delay(16L)
                val now = System.nanoTime()
                val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.08f)
                lastNanos = now

                _uiState.update { state ->
                    if (!state.isPlaying || state.scenes.isEmpty() || state.exportState is ExportUiState.Exporting) {
                        return@update state
                    }
                    val active = state.activeScene ?: return@update state
                    val nextElapsed = state.sceneElapsedSec + dt
                    if (nextElapsed >= active.durationSec) {
                        when (state.playMode) {
                            PlayMode.SINGLE_SCENE -> state.copy(sceneElapsedSec = 0f)
                            PlayMode.SEQUENCE -> {
                                val nextIdx = (state.activeSceneIndex + 1) % state.scenes.size
                                state.copy(activeSceneIndex = nextIdx, sceneElapsedSec = 0f)
                            }
                        }
                    } else {
                        state.copy(sceneElapsedSec = nextElapsed)
                    }
                }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { state ->
            val charId = if (tab == StudioTab.CAST) {
                state.activeScene?.characterId ?: state.selectedCharacterEditId
            } else {
                state.selectedCharacterEditId
            }
            state.copy(activeTab = tab, selectedCharacterEditId = charId)
        }
    }

    fun updateNarrationText(text: String) {
        _uiState.update { it.copy(narrationText = text) }
    }

    fun loadSampleScript(text: String) {
        _uiState.update { state ->
            val scenes = StoryParser.splitNarrationIntoScenes(text, state.characters)
            state.copy(
                narrationText = text,
                scenes = scenes,
                activeSceneIndex = 0,
                sceneElapsedSec = 0f,
                playMode = PlayMode.SEQUENCE,
                isPlaying = true,
                userYawDeg = 0f,
                userPitchDeg = 0f,
                statusNotice = "Loaded ${scenes.size} scenes",
            )
        }
        persistCurrent()
    }

    fun generatePreview(autoPlay: Boolean = true) {
        _uiState.update { state ->
            val parsed = StoryParser.splitNarrationIntoScenes(
                rawText = state.narrationText,
                characters = state.characters,
                existingScenes = state.scenes,
            )
            if (parsed.isEmpty()) {
                state.copy(statusNotice = "Enter at least one sentence to generate scenes.")
            } else {
                state.copy(
                    scenes = parsed,
                    activeSceneIndex = 0,
                    sceneElapsedSec = 0f,
                    playMode = PlayMode.SEQUENCE,
                    isPlaying = autoPlay,
                    userYawDeg = 0f,
                    userPitchDeg = 0f,
                    statusNotice = "Generated ${parsed.size} animated scenes",
                )
            }
        }
        persistCurrent()
    }

    fun togglePlay() {
        _uiState.update { state ->
            state.copy(
                isPlaying = !state.isPlaying,
                playMode = if (!state.isPlaying) state.playMode else state.playMode,
            )
        }
    }

    fun playFullSequence() {
        _uiState.update { state ->
            state.copy(
                playMode = PlayMode.SEQUENCE,
                isPlaying = true,
                sceneElapsedSec = 0f,
                activeSceneIndex = if (state.activeSceneIndex >= state.scenes.lastIndex) 0 else state.activeSceneIndex,
            )
        }
    }

    fun previewSingleScene(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(0, (state.scenes.size - 1).coerceAtLeast(0))
            state.copy(
                activeSceneIndex = clamped,
                sceneElapsedSec = 0f,
                playMode = PlayMode.SINGLE_SCENE,
                isPlaying = true,
                userYawDeg = 0f,
                userPitchDeg = 0f,
            )
        }
    }

    fun selectScene(index: Int) {
        _uiState.update { state ->
            if (state.scenes.isEmpty()) return@update state
            val clamped = index.coerceIn(0, state.scenes.lastIndex)
            state.copy(
                activeSceneIndex = clamped,
                sceneElapsedSec = 0f,
                selectedCharacterEditId = state.scenes[clamped].characterId,
            )
        }
    }

    fun stepScene(delta: Int) {
        _uiState.update { state ->
            if (state.scenes.isEmpty()) return@update state
            val next = (state.activeSceneIndex + delta + state.scenes.size) % state.scenes.size
            state.copy(activeSceneIndex = next, sceneElapsedSec = 0f)
        }
    }

    fun scrubToFraction(fraction: Float) {
        _uiState.update { state ->
            val active = state.activeScene ?: return@update state
            state.copy(sceneElapsedSec = fraction.coerceIn(0f, 1f) * active.durationSec)
        }
    }

    fun orbitCamera(deltaYaw: Float, deltaPitch: Float) {
        _uiState.update { state ->
            state.copy(
                userYawDeg = (state.userYawDeg + deltaYaw).coerceIn(-160f, 160f),
                userPitchDeg = (state.userPitchDeg + deltaPitch).coerceIn(-12f, 34f),
            )
        }
    }

    fun resetCamera() {
        _uiState.update { it.copy(userYawDeg = 0f, userPitchDeg = 0f) }
    }

    fun toggleSubtitles() {
        _uiState.update { it.copy(showSubtitles = !it.showSubtitles) }
        persistCurrent()
    }

    fun clearStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun addScene() {
        _uiState.update { state ->
            val last = state.activeScene
            val newScene = StoryScene(
                id = UUID.randomUUID().toString(),
                narration = "A brand new moment unfolds in the story.",
                environment = last?.environment ?: EnvironmentType.TOWN_STREET,
                animation = AnimationType.TALK,
                characterId = last?.characterId ?: state.characters.first().id,
                cameraMove = CameraMove.ORBIT_DRIFT,
                durationSec = 3.5f,
            )
            val updated = state.scenes + newScene
            state.copy(
                scenes = updated,
                activeSceneIndex = updated.lastIndex,
                sceneElapsedSec = 0f,
                playMode = PlayMode.SINGLE_SCENE,
                isPlaying = true,
            )
        }
        persistCurrent()
    }

    fun duplicateActiveScene() {
        _uiState.update { state ->
            val active = state.activeScene ?: return@update state
            val copy = active.copy(id = UUID.randomUUID().toString())
            val mutable = state.scenes.toMutableList()
            val insertAt = (state.activeSceneIndex + 1).coerceAtMost(mutable.size)
            mutable.add(insertAt, copy)
            state.copy(
                scenes = mutable,
                activeSceneIndex = insertAt,
                sceneElapsedSec = 0f,
            )
        }
        persistCurrent()
    }

    fun deleteActiveScene() {
        _uiState.update { state ->
            if (state.scenes.size <= 1) {
                return@update state.copy(statusNotice = "Keep at least one scene in the sequence.")
            }
            val mutable = state.scenes.toMutableList()
            mutable.removeAt(state.activeSceneIndex)
            val newIdx = state.activeSceneIndex.coerceAtMost(mutable.lastIndex)
            state.copy(
                scenes = mutable,
                activeSceneIndex = newIdx,
                sceneElapsedSec = 0f,
            )
        }
        persistCurrent()
    }

    fun updateActiveScene(transform: (StoryScene) -> StoryScene) {
        _uiState.update { state ->
            val idx = state.activeSceneIndex
            val active = state.scenes.getOrNull(idx) ?: return@update state
            val updatedScene = transform(active)
            val mutable = state.scenes.toMutableList()
            mutable[idx] = updatedScene
            val restartClock = updatedScene.animation != active.animation
            state.copy(
                scenes = mutable,
                sceneElapsedSec = if (restartClock) 0f else state.sceneElapsedSec,
                isPlaying = if (restartClock) true else state.isPlaying,
                playMode = if (restartClock) PlayMode.SINGLE_SCENE else state.playMode,
            )
        }
        persistCurrent()
    }

    fun selectCharacterForEdit(characterId: String) {
        _uiState.update { state ->
            // Assign to active scene so user immediately sees customization live in 3D!
            val idx = state.activeSceneIndex
            val mutable = state.scenes.toMutableList()
            val active = mutable.getOrNull(idx)
            if (active != null) {
                mutable[idx] = active.copy(characterId = characterId)
            }
            state.copy(
                selectedCharacterEditId = characterId,
                scenes = mutable,
            )
        }
        persistCurrent()
    }

    fun addCharacter() {
        _uiState.update { state ->
            val nextNum = state.characters.size + 1
            val shirt = ColorPalettes.clothingSwatches[nextNum % ColorPalettes.clothingSwatches.size]
            val accent = ColorPalettes.clothingSwatches[(nextNum + 4) % ColorPalettes.clothingSwatches.size]
            val newChar = CharacterConfig(
                id = UUID.randomUUID().toString(),
                name = "Star $nextNum",
                skinHex = ColorPalettes.skinSwatches[nextNum % ColorPalettes.skinSwatches.size],
                hairHex = ColorPalettes.hairSwatches[nextNum % ColorPalettes.hairSwatches.size],
                shirtHex = shirt,
                accentHex = accent,
                pantsHex = ColorPalettes.pantsSwatches[nextNum % ColorPalettes.pantsSwatches.size],
                shoeHex = ColorPalettes.shoeSwatches[nextNum % ColorPalettes.shoeSwatches.size],
                clothingStyle = ClothingStyle.entries[nextNum % ClothingStyle.entries.size],
            )
            val mutableScenes = state.scenes.toMutableList()
            mutableScenes.getOrNull(state.activeSceneIndex)?.let {
                mutableScenes[state.activeSceneIndex] = it.copy(characterId = newChar.id)
            }
            state.copy(
                characters = state.characters + newChar,
                selectedCharacterEditId = newChar.id,
                scenes = mutableScenes,
                statusNotice = "Created ${newChar.name}",
            )
        }
        persistCurrent()
    }

    fun updateEditingCharacter(transform: (CharacterConfig) -> CharacterConfig) {
        _uiState.update { state ->
            val targetId = state.selectedCharacterEditId
            val updatedChars = state.characters.map { char ->
                if (char.id == targetId) transform(char) else char
            }
            state.copy(characters = updatedChars)
        }
        persistCurrent()
    }

    fun exportVideo(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.scenes.isEmpty() || snapshot.exportState is ExportUiState.Exporting) return

        exportCancelled.set(false)
        _uiState.update {
            it.copy(
                isPlaying = false,
                exportState = ExportUiState.Exporting(
                    ExportProgress(
                        fraction = 0f,
                        currentFrame = 0,
                        totalFrames = (snapshot.totalDurationSec * 24).toInt().coerceAtLeast(24),
                        currentSceneIndex = 1,
                        totalScenes = snapshot.scenes.size,
                        statusText = "Initializing H.264 encoder...",
                    ),
                ),
            )
        }

        val appContext = context.applicationContext
        exportJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    Mp4VideoExporter.exportSequence(
                        context = appContext,
                        scenes = snapshot.scenes,
                        characters = snapshot.characters,
                        showSubtitles = snapshot.showSubtitles,
                        isCancelled = { exportCancelled.get() },
                        onProgress = { progress ->
                            _uiState.update { st ->
                                if (st.exportState is ExportUiState.Exporting) {
                                    st.copy(exportState = ExportUiState.Exporting(progress))
                                } else {
                                    st
                                }
                            }
                        },
                    )
                }
                _uiState.update { it.copy(exportState = ExportUiState.Success(result)) }
            } catch (e: InterruptedException) {
                _uiState.update { it.copy(exportState = ExportUiState.Idle, statusNotice = "Export cancelled") }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        exportState = ExportUiState.Error(
                            t.message ?: "Unable to encode MP4 video on this device.",
                        ),
                    )
                }
            }
        }
    }

    fun cancelExport() {
        exportCancelled.set(true)
        exportJob?.cancel()
    }

    fun dismissExportDialog() {
        _uiState.update { it.copy(exportState = ExportUiState.Idle) }
    }
}
