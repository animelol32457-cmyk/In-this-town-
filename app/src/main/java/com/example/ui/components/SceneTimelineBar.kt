package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AnimationType
import com.example.model.CharacterConfig
import com.example.model.EnvironmentType
import com.example.model.StoryScene
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

@Composable
fun SceneTimelineBar(
    scenes: List<StoryScene>,
    characters: List<CharacterConfig>,
    activeSceneIndex: Int,
    onSelectScene: (Int) -> Unit,
    onAddScene: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .padding(vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = VioletBright,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.label_scene_timeline).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Text(
                text = "Tap clip to preview",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        val cardCd = stringResource(R.string.cd_scene_card)
        val addCd = stringResource(R.string.cd_add_scene)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(scenes, key = { _, item -> item.id }) { index, scene ->
                val isSelected = index == activeSceneIndex
                val envColor = Color(0xFF000000 or scene.environment.accentHex.toLong())
                val char = characters.firstOrNull { it.id == scene.characterId }
                val charColor = Color(0xFF000000 or (char?.shirtHex ?: 0x8B5CF6).toLong())

                Surface(
                    color = if (isSelected) StudioSurfaceHighlight else StudioSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) VioletBright else StudioOutline,
                    ),
                    modifier = Modifier
                        .width(126.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectScene(index) }
                        .semantics { contentDescription = "$cardCd ${index + 1}" }
                        .testTag("scene_timeline_card_$index"),
                ) {
                    Column {
                        // Environment color strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(envColor.copy(alpha = if (isSelected) 1f else 0.65f)),
                        )
                        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "S${index + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (isSelected) VioletBright else TextPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(charColor),
                                    )
                                }
                                Text(
                                    text = "${scene.durationSec}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = animationIcon(scene.animation),
                                    contentDescription = null,
                                    tint = if (isSelected) VioletBright else TextSecondary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = scene.animation.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = scene.narration,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .width(64.dp)
                        .height(69.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddScene)
                        .semantics { contentDescription = addCd }
                        .testTag("add_scene_button"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = VioletBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = VioletBright,
                        )
                    }
                }
            }
        }
    }
}

fun animationIcon(type: AnimationType): ImageVector = when (type) {
    AnimationType.IDLE -> Icons.Rounded.AccessibilityNew
    AnimationType.WALK -> Icons.Rounded.DirectionsWalk
    AnimationType.RUN -> Icons.Rounded.DirectionsRun
    AnimationType.TALK -> Icons.Rounded.RecordVoiceOver
    AnimationType.POINT -> Icons.Rounded.PanToolAlt
    AnimationType.LOOK_AROUND -> Icons.Rounded.Visibility
    AnimationType.SURPRISE -> Icons.Rounded.ElectricBolt
    AnimationType.FALL -> Icons.Rounded.TrendingDown
}

fun environmentIcon(type: EnvironmentType): ImageVector = when (type) {
    EnvironmentType.TOWN_STREET -> Icons.Rounded.LocationCity
    EnvironmentType.HOUSE_INTERIOR -> Icons.Rounded.Home
    EnvironmentType.SCHOOL_HALLWAY -> Icons.Rounded.School
}
