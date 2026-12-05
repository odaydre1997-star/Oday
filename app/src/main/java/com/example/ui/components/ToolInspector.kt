package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.UskoStrings
import com.example.model.BeatPreset
import com.example.model.ClipType
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.FilterSettings
import com.example.model.TextBgStyle
import com.example.ui.theme.EditorFonts
import com.example.ui.theme.UskoBgApp
import com.example.ui.theme.UskoBgElevated
import com.example.ui.theme.UskoBgSurface
import com.example.ui.theme.UskoBorderStrong
import com.example.ui.theme.UskoBorderSubtle
import com.example.ui.theme.UskoCyan
import com.example.ui.theme.UskoDanger
import com.example.ui.theme.UskoNavy
import com.example.ui.theme.UskoTextPrimary
import com.example.ui.theme.UskoTextSecondary
import com.example.viewmodel.EditorViewModel
import kotlin.math.roundToInt

private val SwatchColors = listOf(
    Color.White,
    Color(0xFF54D9FD),
    Color(0xFFFACC15),
    Color(0xFFF43F5E),
    Color(0xFF4ADE80),
    Color(0xFFA855F7),
    Color(0xFF0E121B),
    Color(0xFF01154B)
)

@Composable
fun ToolInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel,
    onAddMedia: () -> Unit,
    onAddOverlayImage: () -> Unit,
    onPickAudio: () -> Unit,
    onToggleVoiceWithPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (state.activeTool) {
            EditorTool.CLIPS -> ClipsInspector(state, strings, viewModel, onAddMedia)
            EditorTool.TEXT -> TextInspector(state, strings, viewModel)
            EditorTool.OVERLAY -> OverlayInspector(state, strings, viewModel, onAddOverlayImage)
            EditorTool.AUDIO -> AudioInspector(state, strings, viewModel, onPickAudio)
            EditorTool.VOICE -> VoiceInspector(state, strings, onToggleVoiceWithPermission)
            EditorTool.CAPTIONS -> CaptionsInspector(state, strings, viewModel)
            EditorTool.DOODLES -> DoodlesInspector(state, strings, viewModel)
            EditorTool.ADJUST -> AdjustInspector(state, strings, viewModel)
            EditorTool.SPEED -> SpeedInspector(state, strings, viewModel)
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ClipsInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel,
    onAddMedia: () -> Unit
) {
    val selectedClip = state.clips.firstOrNull { it.id == state.selectedClipId } ?: state.clips.firstOrNull()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onAddMedia,
            colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("inspector_add_media_button")
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.addMediaBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        if (state.clips.size > 1 && selectedClip != null) {
            OutlinedButton(
                onClick = { viewModel.deleteSelectedClip() },
                border = BorderStroke(1.dp, UskoDanger.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoDanger),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("inspector_delete_clip_button")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = strings.deleteClipBtn, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (selectedClip != null && selectedClip.type != ClipType.VIDEO) {
        LabeledSlider(
            label = strings.clipDurationLabel,
            valueText = "${String.format("%.1f", selectedClip.durationSec)}s",
            value = selectedClip.durationSec,
            valueRange = 1f..20f,
            testTag = "clip_duration_slider",
            onValueChange = { viewModel.updateSelectedClipDuration(it) },
            onFinished = { viewModel.saveSnapshotForUndo() }
        )
    }

    if (selectedClip != null && selectedClip.type == ClipType.BLANK) {
        Text(strings.canvasBgLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        ColorSwatchRow(
            selectedColor = selectedClip.bgColor,
            onSelect = { viewModel.updateBlankClipColor(it) }
        )
    }
}

@Composable
private fun TextInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { viewModel.addTextLayer() },
            colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("inspector_add_text_button")
        ) {
            Text(strings.addTextLayerBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        OutlinedButton(
            onClick = { viewModel.addWatermarkText() },
            border = BorderStroke(1.dp, UskoBorderStrong),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoTextPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("inspector_add_watermark_button")
        ) {
            Text(strings.watermarkBtn, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }

    val selected = state.textLayers.firstOrNull { it.id == state.selectedTextId } ?: return

    OutlinedTextField(
        value = selected.text,
        onValueChange = { viewModel.updateSelectedTextContent(it) },
        label = { Text(strings.textContentLabel, fontSize = 12.sp) },
        singleLine = false,
        maxLines = 3,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = UskoCyan,
            unfocusedBorderColor = UskoBorderStrong,
            focusedTextColor = UskoTextPrimary,
            unfocusedTextColor = UskoTextPrimary,
            focusedLabelColor = UskoCyan,
            unfocusedLabelColor = UskoTextSecondary
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("text_content_input")
    )

    // Language Font Group Selector
    Text(strings.fontFamilyLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ar" to "العربية", "uk" to "Українська", "en" to "English").forEach { (code, title) ->
            val active = state.fontGroupTab == code
            Surface(
                onClick = { viewModel.setFontGroupTab(code) },
                color = if (active) UskoCyan else UskoBgElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("font_group_$code")
            ) {
                Text(
                    text = title,
                    color = if (active) UskoNavy else UskoTextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }

    // Bundled Font Picker Cards
    val fonts = EditorFonts.filter { it.group == state.fontGroupTab }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        fonts.forEach { fontOpt ->
            val isChosen = selected.fontId == fontOpt.id
            Surface(
                onClick = { viewModel.updateSelectedTextFont(fontOpt.id) },
                color = if (isChosen) UskoCyan.copy(alpha = 0.16f) else UskoBgElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isChosen) UskoCyan else UskoBorderSubtle),
                modifier = Modifier.testTag("font_option_${fontOpt.id}")
            ) {
                Text(
                    text = fontOpt.displayName,
                    fontFamily = fontOpt.composeFamily,
                    color = if (isChosen) UskoCyan else UskoTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Text Color
    Text(strings.textColorLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    ColorSwatchRow(
        selectedColor = selected.color,
        onSelect = { viewModel.updateSelectedTextColor(it) }
    )

    // Text Background Pill Style
    Text(strings.textBgLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextBgStyle.entries.forEach { bg ->
            val active = selected.bgStyle == bg
            Surface(
                onClick = { viewModel.updateSelectedTextBg(bg) },
                color = if (active) UskoCyan else UskoBgElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (active) UskoCyan else UskoBorderSubtle)
            ) {
                Text(
                    text = bg.label,
                    color = if (active) UskoNavy else UskoTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }

    LabeledSlider(
        label = strings.textSizeLabel,
        valueText = "${selected.fontSizeSp.roundToInt()}px",
        value = selected.fontSizeSp,
        valueRange = 16f..96f,
        testTag = "text_size_slider",
        onValueChange = { viewModel.updateSelectedTextSize(it) },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    LabeledSlider(
        label = strings.textRotLabel,
        valueText = "${selected.rotationDeg.roundToInt()}°",
        value = selected.rotationDeg,
        valueRange = -180f..180f,
        testTag = "text_rotation_slider",
        onValueChange = { viewModel.updateSelectedTextRotation(it) },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    LabeledSlider(
        label = strings.textStartLabel,
        valueText = "${String.format("%.1f", selected.startSec)}s",
        value = selected.startSec,
        valueRange = 0f..state.totalDurationSec,
        testTag = "text_start_slider",
        onValueChange = { viewModel.updateSelectedTextStart(it) },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    LabeledSlider(
        label = strings.textEndLabel,
        valueText = "${String.format("%.1f", selected.endSec)}s",
        value = selected.endSec,
        valueRange = 0.3f..state.totalDurationSec.coerceAtLeast(0.5f),
        testTag = "text_end_slider",
        onValueChange = { viewModel.updateSelectedTextEnd(it) },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    OutlinedButton(
        onClick = { viewModel.deleteSelectedText() },
        border = BorderStroke(1.dp, UskoDanger.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoDanger),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("inspector_delete_text_button")
    ) {
        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.deleteLayerBtn, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OverlayInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel,
    onAddOverlayImage: () -> Unit
) {
    Button(
        onClick = onAddOverlayImage,
        colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("inspector_upload_overlay_button")
    ) {
        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.overlayUploadBtn, fontWeight = FontWeight.Bold)
    }

    OutlinedButton(
        onClick = { viewModel.stampStudioLogo() },
        border = BorderStroke(1.dp, UskoCyan.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoCyan),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("inspector_stamp_logo_button")
    ) {
        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addUskoWatermark, fontWeight = FontWeight.Bold)
    }

    val selected = state.overlays.firstOrNull { it.id == state.selectedOverlayId }
    if (selected != null) {
        LabeledSlider(
            label = strings.overlayScaleLabel,
            valueText = "${(selected.scale * 100f).roundToInt()}%",
            value = selected.scale,
            valueRange = 0.10f..0.90f,
            testTag = "overlay_scale_slider",
            onValueChange = { viewModel.updateSelectedOverlayScale(it) },
            onFinished = { viewModel.saveSnapshotForUndo() }
        )

        OutlinedButton(
            onClick = { viewModel.deleteSelectedOverlay() },
            border = BorderStroke(1.dp, UskoDanger.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoDanger),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("inspector_delete_overlay_button")
        ) {
            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.deleteOverlayBtn, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AudioInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel,
    onPickAudio: () -> Unit
) {
    Text(strings.audioTrackLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)

    Button(
        onClick = onPickAudio,
        colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("inspector_upload_audio_button")
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.uploadAudioBtn, fontWeight = FontWeight.Bold)
    }

    Text(strings.builtinBeatsLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BeatPreset.entries.forEach { preset ->
            val active = state.audio.beatPreset == preset
            Surface(
                onClick = { viewModel.setBeatPreset(preset) },
                color = if (active) UskoCyan else UskoBgElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (active) UskoCyan else UskoBorderSubtle),
                modifier = Modifier.testTag("beat_preset_${preset.id}")
            ) {
                Text(
                    text = preset.label,
                    color = if (active) UskoNavy else UskoTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }

    LabeledSlider(
        label = strings.audioVolumeLabel,
        valueText = "${(state.audio.volume * 100f).roundToInt()}%",
        value = state.audio.volume,
        valueRange = 0f..1f,
        testTag = "audio_volume_slider",
        onValueChange = { viewModel.setAudioVolume(it) }
    )
}

@Composable
private fun VoiceInspector(
    state: EditorUiState,
    strings: UskoStrings,
    onToggleVoiceWithPermission: () -> Unit
) {
    Button(
        onClick = onToggleVoiceWithPermission,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (state.isRecordingVoice) UskoDanger else UskoCyan,
            contentColor = if (state.isRecordingVoice) Color.White else UskoNavy
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("voice_record_toggle_button")
    ) {
        Icon(
            imageVector = if (state.isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (state.isRecordingVoice) strings.voiceStopBtn else strings.voiceRecordBtn,
            fontWeight = FontWeight.Bold
        )
    }

    if (state.audio.title.isNotBlank()) {
        Surface(
            color = UskoBgElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, UskoBorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = UskoCyan, modifier = Modifier.size(18.dp))
                Text(state.audio.title, color = UskoTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CaptionsInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel
) {
    Text(strings.captionsLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Button(
        onClick = { viewModel.addCaptionLine() },
        colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("inspector_add_caption_button")
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addCaptionBtn, fontWeight = FontWeight.Bold)
    }

    state.textLayers.forEach { layer ->
        val selected = layer.id == state.selectedTextId
        Surface(
            onClick = { viewModel.selectTextLayer(layer.id) },
            color = if (selected) UskoCyan.copy(alpha = 0.14f) else UskoBgElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (selected) UskoCyan else UskoBorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(layer.text, color = UskoTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    "${String.format("%.1f", layer.startSec)}s - ${String.format("%.1f", layer.endSec)}s",
                    color = UskoTextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun DoodlesInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel
) {
    Text(strings.doodleActiveHint, color = UskoCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)

    Text(strings.doodleColorLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    ColorSwatchRow(
        selectedColor = state.doodleColor,
        onSelect = { viewModel.setDoodleColor(it) }
    )

    LabeledSlider(
        label = strings.doodleSizeLabel,
        valueText = "${state.doodleSize.roundToInt()}px",
        value = state.doodleSize,
        valueRange = 2f..24f,
        testTag = "doodle_size_slider",
        onValueChange = { viewModel.setDoodleSize(it) }
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { viewModel.undoDoodle() },
            border = BorderStroke(1.dp, UskoBorderStrong),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoTextPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("doodle_undo_button")
        ) {
            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.undoDoodleBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = { viewModel.clearDoodles() },
            border = BorderStroke(1.dp, UskoDanger.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoDanger),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("doodle_clear_button")
        ) {
            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.clearDoodlesBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdjustInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel
) {
    Text(strings.filterPresetsLabel, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("original" to "Original", "vivid" to "Vivid", "cinema" to "Cinema", "mono" to "Mono").forEach { (id, label) ->
            Surface(
                onClick = { viewModel.applyFilterPreset(id) },
                color = UskoBgElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, UskoBorderSubtle),
                modifier = Modifier.testTag("filter_preset_$id")
            ) {
                Text(
                    text = label,
                    color = UskoTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }

    LabeledSlider(
        label = strings.brightnessLabel,
        valueText = "${state.filters.brightness.roundToInt()}%",
        value = state.filters.brightness,
        valueRange = 50f..150f,
        testTag = "filter_brightness_slider",
        onValueChange = { v -> viewModel.updateFilters { it.copy(brightness = v) } },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    LabeledSlider(
        label = strings.contrastLabel,
        valueText = "${state.filters.contrast.roundToInt()}%",
        value = state.filters.contrast,
        valueRange = 50f..160f,
        testTag = "filter_contrast_slider",
        onValueChange = { v -> viewModel.updateFilters { it.copy(contrast = v) } },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    LabeledSlider(
        label = strings.saturationLabel,
        valueText = "${state.filters.saturation.roundToInt()}%",
        value = state.filters.saturation,
        valueRange = 0f..180f,
        testTag = "filter_saturation_slider",
        onValueChange = { v -> viewModel.updateFilters { it.copy(saturation = v) } },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    LabeledSlider(
        label = strings.warmthLabel,
        valueText = "${state.filters.warmth.roundToInt()}%",
        value = state.filters.warmth,
        valueRange = 0f..60f,
        testTag = "filter_warmth_slider",
        onValueChange = { v -> viewModel.updateFilters { it.copy(warmth = v) } },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )
}

@Composable
private fun SpeedInspector(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel
) {
    LabeledSlider(
        label = strings.speedLabel,
        valueText = "${String.format("%.2f", state.playbackSpeed)}x",
        value = state.playbackSpeed,
        valueRange = 0.5f..2.0f,
        testTag = "playback_speed_slider",
        onValueChange = { viewModel.setPlaybackSpeed(it) },
        onFinished = { viewModel.saveSnapshotForUndo() }
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { speed ->
            val active = kotlin.math.abs(state.playbackSpeed - speed) < 0.05f
            Surface(
                onClick = { viewModel.setPlaybackSpeed(speed) },
                color = if (active) UskoCyan else UskoBgElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (active) UskoCyan else UskoBorderSubtle)
            ) {
                Text(
                    text = "${speed}x",
                    color = if (active) UskoNavy else UskoTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = UskoTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(valueText, color = UskoCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = UskoCyan,
                activeTrackColor = UskoCyan,
                inactiveTrackColor = UskoBgElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColor: Color,
    onSelect: (Color) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SwatchColors.forEachIndexed { idx, color ->
            val selected = color == selectedColor
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) UskoCyan else UskoBorderStrong,
                        shape = CircleShape
                    )
                    .clickable { onSelect(color) }
                    .testTag("color_swatch_$idx")
            )
        }
    }
}
