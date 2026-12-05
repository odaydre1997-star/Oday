package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLang
import com.example.i18n.UskoStrings
import com.example.model.AspectRatioOption
import com.example.model.ClipType
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.ExportQuality
import com.example.ui.components.ExportModal
import com.example.ui.components.TimelineSection
import com.example.ui.components.ToolInspector
import com.example.ui.components.formatMinSec
import com.example.ui.theme.UskoBgApp
import com.example.ui.theme.UskoBgElevated
import com.example.ui.theme.UskoBgSurface
import com.example.ui.theme.UskoBorderStrong
import com.example.ui.theme.UskoBorderSubtle
import com.example.ui.theme.UskoCyan
import com.example.ui.theme.UskoNavy
import com.example.ui.theme.UskoTextPrimary
import com.example.ui.theme.UskoTextSecondary
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel,
    onPickMedia: () -> Unit,
    onPickOverlayImage: () -> Unit,
    onPickAudio: () -> Unit,
    onToggleVoiceWithPermission: () -> Unit,
    onShareExportedVideo: () -> Unit,
    onSavePng: () -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember(state.projectName) { mutableStateOf(state.projectName) }

    BackHandler {
        when {
            state.exportState.isOpen -> viewModel.closeExportModal()
            state.showMobileSheet -> viewModel.closeMobileSheet()
            else -> viewModel.returnToLauncher()
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2500)
            viewModel.clearToast()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(UskoBgApp)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWideScreen = maxWidth >= 840.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            EditorTopBar(
                state = state,
                strings = strings,
                onBack = { viewModel.returnToLauncher() },
                onClickTitle = {
                    renameInput = state.projectName
                    showRenameDialog = true
                },
                onCycleLang = {
                    val entries = AppLang.entries
                    val next = entries[(entries.indexOf(state.lang) + 1) % entries.size]
                    viewModel.setLanguage(next)
                },
                onSelectQuality = { viewModel.setQuality(it) },
                onClickSave = { viewModel.openExportModal() }
            )

            if (isWideScreen) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        StageArea(
                            state = state,
                            strings = strings,
                            viewModel = viewModel,
                            onPickMedia = onPickMedia,
                            modifier = Modifier.weight(1f)
                        )
                        TransportBar(state = state, strings = strings, viewModel = viewModel)
                        TimelineSection(
                            currentTimeSec = state.currentTimeSec,
                            totalDurationSec = state.totalDurationSec,
                            isPlaying = state.isPlaying,
                            clips = state.clips,
                            selectedClipId = state.selectedClipId,
                            textLayers = state.textLayers,
                            selectedTextId = state.selectedTextId,
                            audio = state.audio,
                            strings = strings,
                            onSeek = { viewModel.seekTo(it, fromUserScrub = true) },
                            onSelectClip = { viewModel.selectClip(it) },
                            onSelectText = { viewModel.selectTextLayer(it) },
                            onAddTextClicked = {
                                if (state.textLayers.isEmpty()) viewModel.addTextLayer()
                                viewModel.selectTool(EditorTool.TEXT, openSheet = false)
                            },
                            onAudioTrackClicked = { viewModel.selectTool(EditorTool.AUDIO, openSheet = false) },
                            onAddMediaClicked = onPickMedia
                        )
                    }

                    // Expanded Side Inspector Pane
                    Surface(
                        color = UskoBgSurface,
                        border = BorderStroke(1.dp, UskoBorderSubtle),
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            ToolDockRow(
                                activeTool = state.activeTool,
                                strings = strings,
                                onSelectTool = { viewModel.selectTool(it, openSheet = false) }
                            )
                            ToolInspector(
                                state = state,
                                strings = strings,
                                viewModel = viewModel,
                                onAddMedia = onPickMedia,
                                onAddOverlayImage = onPickOverlayImage,
                                onPickAudio = onPickAudio,
                                onToggleVoiceWithPermission = onToggleVoiceWithPermission,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                // Compact Mobile Layout
                StageArea(
                    state = state,
                    strings = strings,
                    viewModel = viewModel,
                    onPickMedia = onPickMedia,
                    modifier = Modifier.weight(1f)
                )
                TransportBar(state = state, strings = strings, viewModel = viewModel)
                TimelineSection(
                    currentTimeSec = state.currentTimeSec,
                    totalDurationSec = state.totalDurationSec,
                    isPlaying = state.isPlaying,
                    clips = state.clips,
                    selectedClipId = state.selectedClipId,
                    textLayers = state.textLayers,
                    selectedTextId = state.selectedTextId,
                    audio = state.audio,
                    strings = strings,
                    onSeek = { viewModel.seekTo(it, fromUserScrub = true) },
                    onSelectClip = { viewModel.selectClip(it) },
                    onSelectText = { viewModel.selectTextLayer(it) },
                    onAddTextClicked = {
                        if (state.textLayers.isEmpty()) viewModel.addTextLayer()
                        viewModel.selectTool(EditorTool.TEXT, openSheet = true)
                    },
                    onAudioTrackClicked = { viewModel.selectTool(EditorTool.AUDIO, openSheet = true) },
                    onAddMediaClicked = onPickMedia
                )
                ToolDockRow(
                    activeTool = state.activeTool,
                    strings = strings,
                    onSelectTool = { viewModel.selectTool(it, openSheet = true) }
                )
            }
        }

        // Toast Feedback Pill
        state.toastMessage?.let { msg ->
            Surface(
                color = UskoBgElevated,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, UskoCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
            ) {
                Text(
                    text = msg,
                    color = UskoTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Mobile Slide-Up Tool Sheet
        if (!isWideScreen && state.showMobileSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { viewModel.closeMobileSheet() },
                sheetState = sheetState,
                containerColor = UskoBgSurface,
                contentColor = UskoTextPrimary
            ) {
                ToolInspector(
                    state = state,
                    strings = strings,
                    viewModel = viewModel,
                    onAddMedia = onPickMedia,
                    onAddOverlayImage = onPickOverlayImage,
                    onPickAudio = onPickAudio,
                    onToggleVoiceWithPermission = onToggleVoiceWithPermission,
                    modifier = Modifier.heightIn(max = 420.dp)
                )
            }
        }

        // Export Modal with Live Frame Thumbnail Preview
        ExportModal(
            exportState = state.exportState,
            aspectRatio = state.aspectRatio,
            quality = state.quality,
            strings = strings,
            onClose = { viewModel.closeExportModal() },
            onStartExport = { viewModel.startExport() },
            onCancelExport = { viewModel.cancelExport() },
            onScrubProgress = { viewModel.scrubExportPreview(it) },
            onShareVideo = onShareExportedVideo,
            onSavePng = onSavePng
        )

        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                containerColor = UskoBgSurface,
                title = { Text(strings.renameProjectTitle, color = UskoTextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.setProjectName(renameInput)
                        showRenameDialog = false
                    }) {
                        Text(strings.confirmLabel, color = UskoCyan, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text(strings.cancelLabel, color = UskoTextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun EditorTopBar(
    state: EditorUiState,
    strings: UskoStrings,
    onBack: () -> Unit,
    onClickTitle: () -> Unit,
    onCycleLang: () -> Unit,
    onSelectQuality: (ExportQuality) -> Unit,
    onClickSave: () -> Unit
) {
    var showQualityMenu by remember { mutableStateOf(false) }

    Surface(
        color = UskoBgSurface,
        border = BorderStroke(1.dp, UskoBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("editor_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = UskoTextPrimary
                )
            }

            Surface(
                onClick = onClickTitle,
                color = UskoBgElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("project_rename_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = state.projectName,
                        color = UskoTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.renameProjectTitle,
                        tint = UskoTextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Surface(
                onClick = onCycleLang,
                color = UskoBgElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, UskoBorderSubtle),
                modifier = Modifier.testTag("editor_lang_button")
            ) {
                Text(
                    text = state.lang.label,
                    color = UskoCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }

            Box {
                Surface(
                    onClick = { showQualityMenu = true },
                    color = UskoBgElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, UskoBorderSubtle),
                    modifier = Modifier.testTag("editor_quality_button")
                ) {
                    Text(
                        text = state.quality.label,
                        color = UskoTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
                DropdownMenu(
                    expanded = showQualityMenu,
                    onDismissRequest = { showQualityMenu = false }
                ) {
                    ExportQuality.entries.forEach { q ->
                        DropdownMenuItem(
                            text = { Text(q.label, fontWeight = FontWeight.Bold) },
                            onClick = {
                                onSelectQuality(q)
                                showQualityMenu = false
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onClickSave,
                colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("editor_save_button")
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.nextSave, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun StageArea(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel,
    onPickMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    var stageSize by remember { mutableStateOf(IntSize(1, 1)) }
    val isDoodleMode = state.activeTool == EditorTool.DOODLES

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Aspect Ratio Quick Pills
        Row(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AspectRatioOption.entries.forEach { ratio ->
                val selected = ratio == state.aspectRatio
                Surface(
                    onClick = { viewModel.setAspectRatio(ratio) },
                    color = if (selected) UskoCyan.copy(alpha = 0.2f) else UskoBgSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) UskoCyan else UskoBorderSubtle)
                ) {
                    Text(
                        text = ratio.label,
                        color = if (selected) UskoCyan else UskoTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Main Video/Canvas Stage Frame
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(state.aspectRatio.aspectFloat, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E121B))
                .border(1.dp, UskoBorderStrong, RoundedCornerShape(16.dp))
                .onSizeChanged { stageSize = it }
                .pointerInput(isDoodleMode, stageSize) {
                    if (isDoodleMode) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val nx = start.x / stageSize.width.coerceAtLeast(1)
                                val ny = start.y / stageSize.height.coerceAtLeast(1)
                                viewModel.startDoodleStroke(Offset(nx, ny))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val nx = change.position.x / stageSize.width.coerceAtLeast(1)
                                val ny = change.position.y / stageSize.height.coerceAtLeast(1)
                                viewModel.appendDoodlePoint(Offset(nx, ny))
                            }
                        )
                    } else {
                        detectTapGestures { offset ->
                            val nx = offset.x / stageSize.width.coerceAtLeast(1)
                            val ny = offset.y / stageSize.height.coerceAtLeast(1)
                            viewModel.selectLayerAt(nx, ny)
                        }
                    }
                }
                .pointerInput(isDoodleMode, stageSize) {
                    if (!isDoodleMode) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            val dx = pan.x / stageSize.width.coerceAtLeast(1)
                            val dy = pan.y / stageSize.height.coerceAtLeast(1)
                            viewModel.transformSelectedStageLayer(
                                deltaNormX = dx,
                                deltaNormY = dy,
                                zoomFactor = zoom,
                                rotationDeltaDeg = rotation
                            )
                        }
                    }
                }
                .pointerInput(isDoodleMode) {
                    if (!isDoodleMode) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.all { !it.pressed }) {
                                    viewModel.endStageTransform()
                                }
                            }
                        }
                    }
                }
                .testTag("editor_stage_canvas"),
            contentAlignment = Alignment.Center
        ) {
            val frame = state.activeStageBitmap
            if (frame != null && !frame.isRecycled) {
                Image(
                    bitmap = frame.asImageBitmap(),
                    contentDescription = "Stage Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Center Snap Guide Lines
            if (state.snapGuideX || state.snapGuideY) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (state.snapGuideX) {
                        drawLine(
                            color = UskoCyan,
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 2f
                        )
                    }
                    if (state.snapGuideY) {
                        drawLine(
                            color = UskoCyan,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 2f
                        )
                    }
                }
            }

            // Quick add media hint when only blank empty canvas exists
            val onlyBlank = state.clips.size == 1 && state.clips.first().type == ClipType.BLANK && state.textLayers.isEmpty() && state.overlays.isEmpty()
            if (onlyBlank) {
                Surface(
                    onClick = onPickMedia,
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, UskoCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = UskoCyan, modifier = Modifier.size(18.dp))
                        Text(strings.stageAddMediaHint, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (isDoodleMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(strings.doodleActiveHint, color = UskoCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TransportBar(
    state: EditorUiState,
    strings: UskoStrings,
    viewModel: EditorViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Undo / Redo + Split
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = { viewModel.undo() },
                enabled = state.canUndo,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("transport_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (state.canUndo) UskoTextPrimary else UskoTextSecondary.copy(alpha = 0.35f)
                )
            }
            IconButton(
                onClick = { viewModel.redo() },
                enabled = state.canRedo,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("transport_redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    tint = if (state.canRedo) UskoTextPrimary else UskoTextSecondary.copy(alpha = 0.35f)
                )
            }
            Surface(
                onClick = { viewModel.splitClipAtPlayhead() },
                color = UskoBgElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, UskoBorderSubtle),
                modifier = Modifier.testTag("transport_split_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = strings.splitBtnLabel, tint = UskoCyan, modifier = Modifier.size(15.dp))
                    Text(strings.splitBtnLabel, color = UskoTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Play / Pause Circle Button
        Surface(
            onClick = { viewModel.togglePlay() },
            color = UskoCyan,
            shape = CircleShape,
            modifier = Modifier
                .size(48.dp)
                .testTag("transport_play_pause_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = UskoNavy,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Time Readout
        Text(
            text = "${formatMinSec(state.currentTimeSec)} / ${formatMinSec(state.totalDurationSec)}",
            color = UskoTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(end = 6.dp)
                .testTag("transport_time_readout")
        )
    }
}

private data class ToolDockItem(
    val tool: EditorTool,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun ToolDockRow(
    activeTool: EditorTool,
    strings: UskoStrings,
    onSelectTool: (EditorTool) -> Unit
) {
    val items = listOf(
        ToolDockItem(EditorTool.CLIPS, strings.toolClips, Icons.Rounded.Movie),
        ToolDockItem(EditorTool.TEXT, strings.toolText, Icons.Rounded.TextFields),
        ToolDockItem(EditorTool.OVERLAY, strings.toolOverlay, Icons.Rounded.Layers),
        ToolDockItem(EditorTool.AUDIO, strings.toolAudio, Icons.Rounded.MusicNote),
        ToolDockItem(EditorTool.VOICE, strings.toolVoice, Icons.Rounded.Mic),
        ToolDockItem(EditorTool.CAPTIONS, strings.toolCaptions, Icons.Rounded.ClosedCaption),
        ToolDockItem(EditorTool.DOODLES, strings.toolDoodles, Icons.Rounded.Brush),
        ToolDockItem(EditorTool.ADJUST, strings.toolAdjust, Icons.Rounded.Tune),
        ToolDockItem(EditorTool.SPEED, strings.toolSpeed, Icons.Rounded.Speed)
    )

    Surface(
        color = UskoBgSurface,
        border = BorderStroke(1.dp, UskoBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                val active = item.tool == activeTool
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) UskoCyan.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectTool(item.tool) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("tool_dock_${item.tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (active) UskoCyan else UskoTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.label,
                        color = if (active) UskoCyan else UskoTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
