package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletBright
import com.example.viewmodel.ExportUiState
import com.example.viewmodel.StudioTab
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun TownStoryScreen(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusNotice()
        }
    }

    ExportDialog(
        state = state.exportState,
        onCancel = viewModel::cancelExport,
        onDismiss = viewModel::dismissExportDialog,
    )

    Scaffold(
        containerColor = StudioBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = StudioSurfaceHighlight,
                    contentColor = TextPrimary,
                    actionColor = VioletBright,
                )
            }
        },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .windowInsetsPadding(WindowInsets(top = 0)),
            ) {
                StudioTopBar(
                    totalDurationSec = state.totalDurationSec,
                    sceneCount = state.scenes.size,
                    exportEnabled = state.scenes.isNotEmpty() && state.exportState !is ExportUiState.Exporting,
                    onExportClick = { viewModel.exportVideo(context) },
                )
                HorizontalDivider(thickness = 1.dp, color = StudioOutline)
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            val containerWidth = maxWidth
            val containerHeight = maxHeight
            val isExpanded = containerWidth >= 680.dp

            if (isExpanded) {
                // Canonical two-pane studio layout for tablets / foldables / landscape
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .background(StudioBackground)
                            .padding(vertical = 8.dp),
                    ) {
                        VideoPreviewViewport(
                            scene = state.activeScene,
                            character = state.activeCharacter,
                            sceneIndex = state.activeSceneIndex,
                            sceneCount = state.scenes.size,
                            elapsedSec = state.sceneElapsedSec,
                            isPlaying = state.isPlaying,
                            playMode = state.playMode,
                            showSubtitles = state.showSubtitles,
                            userYawDeg = state.userYawDeg,
                            userPitchDeg = state.userPitchDeg,
                            onOrbit = viewModel::orbitCamera,
                            onResetCamera = viewModel::resetCamera,
                            onTogglePlay = viewModel::togglePlay,
                            onGeneratePreview = { viewModel.generatePreview(autoPlay = true) },
                            onPrevScene = { viewModel.stepScene(-1) },
                            onNextScene = { viewModel.stepScene(1) },
                            onToggleSubtitles = viewModel::toggleSubtitles,
                            viewportMaxHeight = (containerHeight - 86.dp).coerceAtLeast(280.dp),
                            showSideTelemetry = false,
                        )
                    }

                    VerticalDivider(thickness = 1.dp, color = StudioOutline)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(StudioSurface),
                    ) {
                        SceneTimelineBar(
                            scenes = state.scenes,
                            characters = state.characters,
                            activeSceneIndex = state.activeSceneIndex,
                            onSelectScene = viewModel::previewSingleScene,
                            onAddScene = viewModel::addScene,
                        )
                        HorizontalDivider(thickness = 1.dp, color = StudioOutline)
                        StudioTabBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding(),
                        ) {
                            ActiveTabContent(state = state, viewModel = viewModel)
                        }
                    }
                }
            } else {
                // Compact vertical phone layout: prominent 9:16 preview + timeline + tabbed editor
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding(),
                ) {
                    VideoPreviewViewport(
                        scene = state.activeScene,
                        character = state.activeCharacter,
                        sceneIndex = state.activeSceneIndex,
                        sceneCount = state.scenes.size,
                        elapsedSec = state.sceneElapsedSec,
                        isPlaying = state.isPlaying,
                        playMode = state.playMode,
                        showSubtitles = state.showSubtitles,
                        userYawDeg = state.userYawDeg,
                        userPitchDeg = state.userPitchDeg,
                        onOrbit = viewModel::orbitCamera,
                        onResetCamera = viewModel::resetCamera,
                        onTogglePlay = viewModel::togglePlay,
                        onGeneratePreview = { viewModel.generatePreview(autoPlay = true) },
                        onPrevScene = { viewModel.stepScene(-1) },
                        onNextScene = { viewModel.stepScene(1) },
                        onToggleSubtitles = viewModel::toggleSubtitles,
                        viewportMaxHeight = 325.dp,
                        showSideTelemetry = containerWidth >= 360.dp,
                    )

                    HorizontalDivider(thickness = 1.dp, color = StudioOutline)

                    SceneTimelineBar(
                        scenes = state.scenes,
                        characters = state.characters,
                        activeSceneIndex = state.activeSceneIndex,
                        onSelectScene = viewModel::previewSingleScene,
                        onAddScene = viewModel::addScene,
                    )

                    HorizontalDivider(thickness = 1.dp, color = StudioOutline)

                    Spacer(modifier = Modifier.height(4.dp))
                    StudioTabBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )

                    ActiveTabContent(state = state, viewModel = viewModel)
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ActiveTabContent(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    when (state.activeTab) {
        StudioTab.SCRIPT -> {
            ScriptEditorPanel(
                narrationText = state.narrationText,
                onNarrationChange = viewModel::updateNarrationText,
                onGeneratePreview = { viewModel.generatePreview(autoPlay = true) },
                onLoadSample = viewModel::loadSampleScript,
                sceneCount = state.scenes.size,
            )
        }
        StudioTab.DIRECTOR -> {
            val active = state.activeScene
            if (active != null) {
                DirectorEditorPanel(
                    scene = active,
                    sceneIndex = state.activeSceneIndex,
                    characters = state.characters,
                    onUpdateScene = viewModel::updateActiveScene,
                    onPreviewScene = { viewModel.previewSingleScene(state.activeSceneIndex) },
                    onPlayAll = viewModel::playFullSequence,
                    onDuplicateScene = viewModel::duplicateActiveScene,
                    onDeleteScene = viewModel::deleteActiveScene,
                )
            }
        }
        StudioTab.CAST -> {
            CastEditorPanel(
                characters = state.characters,
                editingCharacter = state.editingCharacter,
                onSelectCharacter = viewModel::selectCharacterForEdit,
                onAddCharacter = viewModel::addCharacter,
                onUpdateCharacter = viewModel::updateEditingCharacter,
            )
        }
    }
}
