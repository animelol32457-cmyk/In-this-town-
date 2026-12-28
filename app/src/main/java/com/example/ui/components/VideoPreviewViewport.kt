package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.engine3d.ViewportRenderSnapshot
import com.example.engine3d.ViewportTextureView
import com.example.model.CharacterConfig
import com.example.model.StoryScene
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineBright
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.viewmodel.PlayMode

@Composable
fun VideoPreviewViewport(
    scene: StoryScene?,
    character: CharacterConfig,
    sceneIndex: Int,
    sceneCount: Int,
    elapsedSec: Float,
    isPlaying: Boolean,
    playMode: PlayMode,
    showSubtitles: Boolean,
    userYawDeg: Float,
    userPitchDeg: Float,
    onOrbit: (Float, Float) -> Unit,
    onResetCamera: () -> Unit,
    onTogglePlay: () -> Unit,
    onGeneratePreview: () -> Unit,
    onPrevScene: () -> Unit,
    onNextScene: () -> Unit,
    onToggleSubtitles: () -> Unit,
    viewportMaxHeight: Dp = 360.dp,
    showSideTelemetry: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewportView = remember(context) { ViewportTextureView(context) }

    DisposableEffect(lifecycleOwner, viewportView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewportView.onHostResume()
                Lifecycle.Event.ON_PAUSE -> viewportView.onHostPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewportView.onHostPause()
        }
    }

    val viewportCd = stringResource(R.string.cd_viewport)
    val sceneProgress = if (scene != null && scene.durationSec > 0f) {
        (elapsedSec / scene.durationSec).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Stage area with subtle radial purple glow behind the crisp 9:16 frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 230.dp, max = viewportMaxHeight)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            VioletPrimary.copy(alpha = 0.22f),
                            StudioBackground.copy(alpha = 0.9f),
                            StudioBackground,
                        ),
                    ),
                )
                .padding(vertical = 8.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxHeight(),
            ) {
                // Left subtle studio telemetry rail on phones
                if (showSideTelemetry && scene != null) {
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .padding(end = 8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StageInfoPill(label = "FORMAT", value = "9:16")
                        StageInfoPill(label = "ACTION", value = scene.animation.displayName)
                        StageInfoPill(label = "SCENE", value = "${sceneIndex + 1}/$sceneCount")
                    }
                }

                // True 9:16 Vertical OpenGL ES 3D Viewport
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    VioletBright.copy(alpha = 0.72f),
                                    StudioOutlineBright,
                                    VioletPrimary.copy(alpha = 0.6f),
                                ),
                            ),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .background(Color(0xFF0A0912))
                        .semantics { contentDescription = viewportCd }
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onOrbit(-dragAmount.x * 0.42f, -dragAmount.y * 0.25f)
                            }
                        }
                        .testTag("video_preview_viewport"),
                ) {
                    AndroidView(
                        factory = { viewportView },
                        update = { view ->
                            if (scene != null) {
                                view.pushSnapshot(
                                    ViewportRenderSnapshot(
                                        scene = scene,
                                        character = character,
                                        elapsedSec = elapsedSec,
                                        userYawDeg = userYawDeg,
                                        userPitchDeg = userPitchDeg,
                                        showSubtitles = showSubtitles,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Top subtle HUD inside 9:16 frame
                    if (scene != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                                    ),
                                )
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isPlaying) CoralAccent else VioletBright),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (playMode == PlayMode.SINGLE_SCENE) "LOOP" else "LIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = TextPrimary,
                                )
                            }

                            Text(
                                text = formatDuration(elapsedSec),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextPrimary.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }

                        // Lower-third Shorts subtitle caption overlay (crisp Compose render matches GL export!)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showSubtitles && scene.narration.isNotBlank(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = 8.dp, end = 8.dp, bottom = 14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xB80E0B18))
                                    .border(
                                        width = 0.8.dp,
                                        color = VioletBright.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = scene.narration,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Hairline purple playback progress bar at frame bottom
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.16f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(sceneProgress)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(VioletPrimary, VioletBright),
                                        ),
                                    ),
                            )
                        }
                    }
                }

                // Right subtle studio telemetry rail on phones
                if (showSideTelemetry && scene != null) {
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .padding(start = 8.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StageInfoPill(label = "CAST", value = character.name, alignEnd = false)
                        StageInfoPill(label = "SET", value = scene.environment.shortName, alignEnd = false)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Orbit",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextMuted,
                            )
                        }
                    }
                }
            }
        }

        // Transport & Primary Action Bar (Generate Preview + Play + Prev/Next + CC)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilledTonalIconButton(
                onClick = onPrevScene,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = StudioSurfaceElevated,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier.testTag("prev_scene_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_prev_scene),
                    modifier = Modifier.size(20.dp),
                )
            }

            // Primary Play / Pause button
            Button(
                onClick = onTogglePlay,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPlaying) StudioSurfaceElevated else VioletPrimary,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .weight(1f)
                    .border(
                        width = 1.dp,
                        color = if (isPlaying) VioletPrimary.copy(alpha = 0.65f) else VioletBright.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .testTag("play_button"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_toggle),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }

            // Primary Generate Preview button
            OutlinedButton(
                onClick = onGeneratePreview,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, VioletBright.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = VioletPrimary.copy(alpha = 0.14f),
                    contentColor = VioletBright,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .weight(1.25f)
                    .testTag("generate_preview_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.action_generate_preview),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalIconButton(
                onClick = onNextScene,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = StudioSurfaceElevated,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier.testTag("next_scene_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next_scene),
                    modifier = Modifier.size(20.dp),
                )
            }

            FilledTonalIconButton(
                onClick = onToggleSubtitles,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (showSubtitles) VioletPrimary.copy(alpha = 0.28f) else StudioSurfaceElevated,
                    contentColor = if (showSubtitles) VioletBright else TextSecondary,
                ),
                modifier = Modifier.testTag("toggle_subtitles_button"),
            ) {
                Icon(
                    imageVector = if (showSubtitles) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                    contentDescription = stringResource(R.string.cd_toggle_subtitles),
                    modifier = Modifier.size(20.dp),
                )
            }

            if (userYawDeg != 0f || userPitchDeg != 0f) {
                FilledTonalIconButton(
                    onClick = onResetCamera,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = StudioSurfaceElevated,
                        contentColor = VioletBright,
                    ),
                    modifier = Modifier.testTag("reset_camera_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = stringResource(R.string.action_orbit_reset),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StageInfoPill(
    label: String,
    value: String,
    alignEnd: Boolean = true,
) {
    Surface(
        color = StudioSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = TextMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
