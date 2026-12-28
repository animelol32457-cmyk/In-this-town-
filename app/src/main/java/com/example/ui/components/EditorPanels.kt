package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.model.CameraMove
import com.example.model.CharacterConfig
import com.example.model.ClothingStyle
import com.example.model.ColorPalettes
import com.example.model.EnvironmentType
import com.example.model.StoryPresets
import com.example.model.StoryScene
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineBright
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.viewmodel.StudioTab
import kotlin.math.round

@Composable
fun StudioTabBar(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                StudioTab.SCRIPT -> Icons.Rounded.Description
                StudioTab.DIRECTOR -> Icons.Rounded.Tune
                StudioTab.CAST -> Icons.Rounded.Person
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) VioletPrimary.copy(alpha = 0.25f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) VioletBright.copy(alpha = 0.65f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { onSelectTab(tab) }
                    .testTag("studio_tab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) VioletBright else TextSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) TextPrimary else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun ScriptEditorPanel(
    narrationText: String,
    onNarrationChange: (String) -> Unit,
    onGeneratePreview: () -> Unit,
    onLoadSample: (String) -> Unit,
    sceneCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.label_narration),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = "1 sentence = 1 scene ($sceneCount active)",
                style = MaterialTheme.typography.labelSmall,
                color = VioletBright,
            )
        }

        // Quick Story Presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StoryPresets.alternateSamples) { (title, script) ->
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioOutlineBright),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onLoadSample(script) }
                        .testTag("sample_script_${title.lowercase().replace(' ', '_')}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VioletBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = narrationText,
            onValueChange = onNarrationChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.label_narration_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary, lineHeight = 21.sp),
            minLines = 5,
            maxLines = 9,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioSurfaceElevated,
                unfocusedContainerColor = StudioSurfaceElevated,
                focusedBorderColor = VioletBright,
                unfocusedBorderColor = StudioOutline,
                cursorColor = VioletBright,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("narration_text_editor"),
        )

        Button(
            onClick = onGeneratePreview,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VioletPrimary,
                contentColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("script_split_generate_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${stringResource(R.string.action_split_scenes)} & ${stringResource(R.string.action_generate_preview)}",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DirectorEditorPanel(
    scene: StoryScene,
    sceneIndex: Int,
    characters: List<CharacterConfig>,
    onUpdateScene: ((StoryScene) -> StoryScene) -> Unit,
    onPreviewScene: () -> Unit,
    onPlayAll: () -> Unit,
    onDuplicateScene: () -> Unit,
    onDeleteScene: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Scene header & quick actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Scene ${sceneIndex + 1} Direction",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Customize set, actor, motion & camera",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDuplicateScene)
                        .testTag("duplicate_scene_button"),
                ) {
                    Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate scene",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Surface(
                    color = CoralAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDeleteScene)
                        .testTag("delete_scene_button"),
                ) {
                    Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_scene),
                            tint = CoralAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Individual scene caption editor
        OutlinedTextField(
            value = scene.narration,
            onValueChange = { text -> onUpdateScene { it.copy(narration = text) } },
            label = { Text("Scene Subtitle Line", style = MaterialTheme.typography.labelMedium) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioSurfaceElevated,
                unfocusedContainerColor = StudioSurfaceElevated,
                focusedBorderColor = VioletBright,
                unfocusedBorderColor = StudioOutline,
                focusedLabelColor = VioletBright,
                unfocusedLabelColor = TextSecondary,
                cursorColor = VioletBright,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scene_narration_input"),
        )

        // Play Single Scene vs Play Sequence quick row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPreviewScene,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VioletBright),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("preview_single_scene_button"),
            ) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_play_scene), style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onPlayAll,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioOutlineBright),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("play_sequence_button"),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_play_all), style = MaterialTheme.typography.labelMedium)
            }
        }

        // Environment Selector (3 requested sets)
        SectionHeader(stringResource(R.string.label_environment))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EnvironmentType.entries.forEach { env ->
                val selected = scene.environment == env
                val accent = Color(0xFF000000 or env.accentHex.toLong())
                Surface(
                    color = if (selected) accent.copy(alpha = 0.18f) else StudioSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) accent else StudioOutline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onUpdateScene { it.copy(environment = env) } }
                        .testTag("env_${env.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = environmentIcon(env),
                            contentDescription = null,
                            tint = if (selected) accent else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = env.shortName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Character Selector
        SectionHeader(stringResource(R.string.label_character))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(characters, key = { it.id }) { char ->
                val selected = scene.characterId == char.id
                val swatchColor = Color(0xFF000000 or char.shirtHex.toLong())
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateScene { it.copy(characterId = char.id) } },
                    label = { Text(char.name, maxLines = 1) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioSurfaceElevated,
                        selectedContainerColor = VioletPrimary.copy(alpha = 0.28f),
                        labelColor = TextSecondary,
                        selectedLabelColor = TextPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = VioletBright,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("scene_char_${char.id}"),
                )
            }
        }

        // Animation Grid (all 8 requested animations!)
        SectionHeader(stringResource(R.string.label_animation))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimationType.entries.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { anim ->
                        val selected = scene.animation == anim
                        Surface(
                            color = if (selected) VioletPrimary.copy(alpha = 0.28f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VioletBright else StudioOutline,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdateScene { it.copy(animation = anim) } }
                                .testTag("anim_${anim.name.lowercase()}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = animationIcon(anim),
                                    contentDescription = null,
                                    tint = if (selected) VioletBright else TextSecondary,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = anim.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Camera Movement Selector
        SectionHeader(stringResource(R.string.label_camera_style))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CameraMove.entries) { move ->
                val selected = scene.cameraMove == move
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateScene { it.copy(cameraMove = move) } },
                    label = { Text(move.displayName, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioSurfaceElevated,
                        selectedContainerColor = VioletPrimary.copy(alpha = 0.28f),
                        labelColor = TextSecondary,
                        selectedLabelColor = TextPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = VioletBright,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cam_${move.name.lowercase()}"),
                )
            }
        }

        // Duration Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionHeader(stringResource(R.string.label_duration))
            Text(
                text = "${scene.durationSec}s",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = VioletBright,
            )
        }
        Slider(
            value = scene.durationSec,
            onValueChange = { value ->
                val snapped = (round(value * 2f) / 2f).coerceIn(1.5f, 8.0f)
                onUpdateScene { it.copy(durationSec = snapped) }
            },
            valueRange = 1.5f..8.0f,
            steps = 12,
            colors = SliderDefaults.colors(
                thumbColor = VioletBright,
                activeTrackColor = VioletPrimary,
                inactiveTrackColor = StudioSurfaceHighlight,
            ),
            modifier = Modifier.testTag("scene_duration_slider"),
        )
    }
}

@Composable
fun CastEditorPanel(
    characters: List<CharacterConfig>,
    editingCharacter: CharacterConfig,
    onSelectCharacter: (String) -> Unit,
    onAddCharacter: () -> Unit,
    onUpdateCharacter: ((CharacterConfig) -> CharacterConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Blocky Character Studio",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )

        // Character Roster Chips + Add New
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(characters, key = { it.id }) { char ->
                val selected = char.id == editingCharacter.id
                val color = Color(0xFF000000 or char.shirtHex.toLong())
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCharacter(char.id) },
                    label = { Text(char.name) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioSurfaceElevated,
                        selectedContainerColor = VioletPrimary.copy(alpha = 0.28f),
                        labelColor = TextSecondary,
                        selectedLabelColor = TextPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = VioletBright,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            item {
                OutlinedButton(
                    onClick = onAddCharacter,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_character_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = VioletBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", color = VioletBright, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Character Name
        OutlinedTextField(
            value = editingCharacter.name,
            onValueChange = { text -> onUpdateCharacter { it.copy(name = text) } },
            label = { Text(stringResource(R.string.label_character_name)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioSurfaceElevated,
                unfocusedContainerColor = StudioSurfaceElevated,
                focusedBorderColor = VioletBright,
                unfocusedBorderColor = StudioOutline,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("character_name_input"),
        )

        // Outfit Style
        SectionHeader(stringResource(R.string.label_clothing_style))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ClothingStyle.entries.forEach { style ->
                val selected = editingCharacter.clothingStyle == style
                Surface(
                    color = if (selected) VioletPrimary.copy(alpha = 0.28f) else StudioSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) VioletBright else StudioOutline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onUpdateCharacter { it.copy(clothingStyle = style) } }
                        .testTag("outfit_${style.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = style.displayName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) TextPrimary else TextSecondary,
                        )
                    }
                }
            }
        }

        // Color Swatch Pickers
        ColorSwatchRow(
            label = stringResource(R.string.label_skin_tone),
            swatches = ColorPalettes.skinSwatches,
            selectedHex = editingCharacter.skinHex,
            onSelect = { hex -> onUpdateCharacter { it.copy(skinHex = hex) } },
        )
        ColorSwatchRow(
            label = stringResource(R.string.label_hair_color),
            swatches = ColorPalettes.hairSwatches,
            selectedHex = editingCharacter.hairHex,
            onSelect = { hex -> onUpdateCharacter { it.copy(hairHex = hex) } },
        )
        ColorSwatchRow(
            label = stringResource(R.string.label_shirt_color),
            swatches = ColorPalettes.clothingSwatches,
            selectedHex = editingCharacter.shirtHex,
            onSelect = { hex -> onUpdateCharacter { it.copy(shirtHex = hex) } },
        )
        ColorSwatchRow(
            label = stringResource(R.string.label_pants_color),
            swatches = ColorPalettes.pantsSwatches,
            selectedHex = editingCharacter.pantsHex,
            onSelect = { hex -> onUpdateCharacter { it.copy(pantsHex = hex) } },
        )
        ColorSwatchRow(
            label = stringResource(R.string.label_shoe_color),
            swatches = ColorPalettes.shoeSwatches,
            selectedHex = editingCharacter.shoeHex,
            onSelect = { hex -> onUpdateCharacter { it.copy(shoeHex = hex) } },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
    )
}

@Composable
private fun ColorSwatchRow(
    label: String,
    swatches: List<Int>,
    selectedHex: Int,
    onSelect: (Int) -> Unit,
) {
    val swatchCd = stringResource(R.string.cd_color_swatch)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(swatches) { hex ->
                val selected = hex == selectedHex
                val color = Color(0xFF000000 or hex.toLong())
                val isLight = ((hex shr 16) and 0xFF) + ((hex shr 8) and 0xFF) + (hex and 0xFF) > 480
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) VioletBright else StudioOutlineBright,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(hex) }
                        .semantics { contentDescription = "$swatchCd $label" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isLight) StudioBackground else Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
