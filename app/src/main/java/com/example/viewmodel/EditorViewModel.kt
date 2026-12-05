package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.MediaHelper
import com.example.engine.VideoExportEngine
import com.example.engine.VideoFrameRenderer
import com.example.i18n.AppLang
import com.example.i18n.stringsFor
import com.example.model.AspectRatioOption
import com.example.model.AudioConfig
import com.example.model.BeatPreset
import com.example.model.ClipType
import com.example.model.DoodleStroke
import com.example.model.EditorSnapshot
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.ExportQuality
import com.example.model.ExportUiState
import com.example.model.FilterSettings
import com.example.model.MediaClip
import com.example.model.OverlayLayer
import com.example.model.TextBgStyle
import com.example.model.TextLayer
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val mediaHelper = MediaHelper(appContext)
    private val exportEngine = VideoExportEngine(appContext)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    private var playbackJob: Job? = null
    private var scrubDecodeJob: Job? = null
    private var exportJob: Job? = null
    private var stageTransformSnapshotSaved = false

    init {
        val defaultTitle = stringsFor(AppLang.AR).projectTitle
        _uiState.update { it.copy(projectName = defaultTitle) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setLanguage(lang: AppLang) {
        _uiState.update { current ->
            val oldDefault = stringsFor(current.lang).projectTitle
            val newDefault = stringsFor(lang).projectTitle
            val updatedName = if (current.projectName.isBlank() || current.projectName == oldDefault) {
                newDefault
            } else {
                current.projectName
            }
            current.copy(
                lang = lang,
                fontGroupTab = lang.code,
                projectName = updatedName
            )
        }
        renderCurrentStage()
    }

    fun setFontGroupTab(group: String) {
        _uiState.update { it.copy(fontGroupTab = group) }
    }

    fun setProjectName(name: String) {
        val trimmed = name.trim().take(40)
        if (trimmed.isNotEmpty()) {
            _uiState.update { it.copy(projectName = trimmed) }
        }
    }

    fun setQuality(quality: ExportQuality) {
        _uiState.update { it.copy(quality = quality) }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        _uiState.update { it.copy(aspectRatio = ratio) }
        renderCurrentStage()
    }

    fun selectTool(tool: EditorTool, openSheet: Boolean = true) {
        _uiState.update {
            it.copy(
                activeTool = tool,
                showMobileSheet = openSheet
            )
        }
    }

    fun closeMobileSheet() {
        _uiState.update { it.copy(showMobileSheet = false) }
    }

    fun returnToLauncher() {
        pausePlayback()
        cancelExport()
        _uiState.update { it.copy(projectStarted = false, showMobileSheet = false) }
    }

    fun startBlankProject(ratio: AspectRatioOption) {
        pausePlayback()
        undoStack.clear()
        redoStack.clear()
        val blankClip = MediaClip(
            id = "clip-blank-${UUID.randomUUID()}",
            type = ClipType.BLANK,
            title = "USKO Canvas",
            durationSec = 5.0f,
            bgColor = Color(0xFF0E121B)
        )
        _uiState.update { state ->
            state.copy(
                projectStarted = true,
                aspectRatio = ratio,
                clips = listOf(blankClip),
                selectedClipId = blankClip.id,
                textLayers = emptyList(),
                selectedTextId = null,
                overlays = emptyList(),
                selectedOverlayId = null,
                doodles = emptyList(),
                filters = FilterSettings(),
                playbackSpeed = 1f,
                currentTimeSec = 0f,
                totalDurationSec = 5.0f,
                canUndo = false,
                canRedo = false,
                showMobileSheet = false
            )
        }
        renderCurrentStage()
    }

    fun startProjectWithMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        pausePlayback()
        viewModelScope.launch {
            val loadedClips = mediaHelper.loadPickedMedia(uris)
            if (loadedClips.isEmpty()) return@launch
            undoStack.clear()
            redoStack.clear()
            val totalDur = recalcDuration(loadedClips)
            _uiState.update { state ->
                state.copy(
                    projectStarted = true,
                    clips = loadedClips,
                    selectedClipId = loadedClips.first().id,
                    textLayers = emptyList(),
                    selectedTextId = null,
                    overlays = emptyList(),
                    selectedOverlayId = null,
                    doodles = emptyList(),
                    filters = FilterSettings(),
                    playbackSpeed = 1f,
                    currentTimeSec = 0f,
                    totalDurationSec = totalDur,
                    canUndo = false,
                    canRedo = false,
                    showMobileSheet = false,
                    toastMessage = stringsFor(state.lang).addedMediaToast
                )
            }
            renderCurrentStage()
        }
    }

    fun addMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val loaded = mediaHelper.loadPickedMedia(uris)
            if (loaded.isEmpty()) return@launch
            saveSnapshotForUndo()
            _uiState.update { state ->
                val cleaned = if (state.clips.size == 1 && state.clips.first().type == ClipType.BLANK) {
                    loaded
                } else {
                    state.clips + loaded
                }
                val totalDur = recalcDuration(cleaned)
                state.copy(
                    clips = cleaned,
                    selectedClipId = loaded.first().id,
                    totalDurationSec = totalDur,
                    toastMessage = stringsFor(state.lang).addedMediaToast
                )
            }
            renderCurrentStage()
        }
    }

    fun selectClip(clipId: String) {
        _uiState.update { state ->
            var offset = 0f
            for (c in state.clips) {
                if (c.id == clipId) break
                offset += c.durationSec
            }
            state.copy(
                selectedClipId = clipId,
                selectedTextId = null,
                selectedOverlayId = null,
                currentTimeSec = offset.coerceIn(0f, state.totalDurationSec)
            )
        }
        seekTo(_uiState.value.currentTimeSec, fromUserScrub = true)
    }

    fun splitClipAtPlayhead() {
        val state = _uiState.value
        val pos = VideoFrameRenderer.getClipAtTime(state.clips, state.currentTimeSec)
        val target = pos.clip ?: return
        if (pos.localTimeSec <= 0.35f || (target.durationSec - pos.localTimeSec) <= 0.35f) return

        saveSnapshotForUndo()
        val firstHalf = target.copy(
            durationSec = pos.localTimeSec
        )
        val secondHalf = target.copy(
            id = "clip-${UUID.randomUUID()}",
            durationSec = target.durationSec - pos.localTimeSec,
            sourceOffsetSec = if (target.type == ClipType.VIDEO) target.sourceOffsetSec + pos.localTimeSec else 0f
        )
        val newClips = state.clips.toMutableList().apply {
            removeAt(pos.index)
            add(pos.index, secondHalf)
            add(pos.index, firstHalf)
        }
        _uiState.update {
            it.copy(
                clips = newClips,
                selectedClipId = secondHalf.id,
                totalDurationSec = recalcDuration(newClips),
                toastMessage = stringsFor(it.lang).splitDoneToast
            )
        }
        renderCurrentStage()
    }

    fun deleteSelectedClip() {
        val state = _uiState.value
        val selId = state.selectedClipId ?: return
        if (state.clips.size <= 1) return
        saveSnapshotForUndo()
        val updated = state.clips.filterNot { it.id == selId }
        val newTotal = recalcDuration(updated)
        _uiState.update {
            it.copy(
                clips = updated,
                selectedClipId = updated.firstOrNull()?.id,
                totalDurationSec = newTotal,
                currentTimeSec = it.currentTimeSec.coerceIn(0f, newTotal)
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedClipDuration(seconds: Float) {
        val state = _uiState.value
        val selId = state.selectedClipId ?: return
        val clamped = seconds.coerceIn(1f, 30f)
        val updated = state.clips.map { clip ->
            if (clip.id == selId && clip.type != ClipType.VIDEO) {
                clip.copy(durationSec = clamped)
            } else clip
        }
        val newTotal = recalcDuration(updated)
        _uiState.update {
            it.copy(
                clips = updated,
                totalDurationSec = newTotal,
                currentTimeSec = it.currentTimeSec.coerceIn(0f, newTotal)
            )
        }
        renderCurrentStage()
    }

    fun updateBlankClipColor(color: Color) {
        val state = _uiState.value
        val selId = state.selectedClipId ?: state.clips.firstOrNull()?.id ?: return
        saveSnapshotForUndo()
        val updated = state.clips.map { clip ->
            if (clip.id == selId && clip.type == ClipType.BLANK) {
                clip.copy(bgColor = color)
            } else clip
        }
        _uiState.update { it.copy(clips = updated) }
        renderCurrentStage()
    }

    // Text & Captions
    fun addTextLayer(
        initialText: String? = null,
        yNorm: Float = 0.48f,
        fontSizeSp: Float = 38f,
        bgStyle: TextBgStyle = TextBgStyle.NONE
    ) {
        saveSnapshotForUndo()
        val state = _uiState.value
        val defaultText = initialText ?: when (state.lang) {
            AppLang.AR -> "عنوان USKO"
            AppLang.UK -> "Заголовок USKO"
            AppLang.EN -> "USKO Title"
        }
        val defaultFontId = when (state.lang) {
            AppLang.AR -> "cairo"
            AppLang.UK -> "montserrat_uk"
            AppLang.EN -> "montserrat"
        }
        val start = state.currentTimeSec.coerceIn(0f, max(0f, state.totalDurationSec - 0.5f))
        val end = min(state.totalDurationSec, max(start + 3.5f, state.totalDurationSec))
        val layer = TextLayer(
            id = "txt-${UUID.randomUUID()}",
            text = defaultText,
            fontId = defaultFontId,
            fontSizeSp = fontSizeSp,
            color = Color.White,
            bgStyle = bgStyle,
            xNorm = 0.5f,
            yNorm = yNorm,
            startSec = start,
            endSec = end
        )
        _uiState.update {
            it.copy(
                textLayers = it.textLayers + layer,
                selectedTextId = layer.id,
                selectedOverlayId = null
            )
        }
        renderCurrentStage()
    }

    fun addCaptionLine() {
        val line = when (_uiState.value.lang) {
            AppLang.AR -> "ترجمة جديدة"
            AppLang.UK -> "Новий рядок субтитрів"
            AppLang.EN -> "New Caption Line"
        }
        addTextLayer(
            initialText = line,
            yNorm = 0.82f,
            fontSizeSp = 28f,
            bgStyle = TextBgStyle.PILL_DARK
        )
    }

    fun addWatermarkText() {
        addTextLayer(
            initialText = "Oday Dorre",
            yNorm = 0.86f,
            fontSizeSp = 24f,
            bgStyle = TextBgStyle.PILL_NAVY
        )
    }

    fun selectTextLayer(id: String) {
        _uiState.update { state ->
            val target = state.textLayers.firstOrNull { it.id == id }
            val nextTime = if (target != null && (state.currentTimeSec < target.startSec || state.currentTimeSec > target.endSec)) {
                target.startSec
            } else {
                state.currentTimeSec
            }
            state.copy(
                selectedTextId = id,
                selectedOverlayId = null,
                activeTool = EditorTool.TEXT,
                currentTimeSec = nextTime
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextContent(value: String) {
        val selId = _uiState.value.selectedTextId ?: return
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) it.copy(text = value) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextFont(fontId: String) {
        val selId = _uiState.value.selectedTextId ?: return
        saveSnapshotForUndo()
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) it.copy(fontId = fontId) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextColor(color: Color) {
        val selId = _uiState.value.selectedTextId ?: return
        saveSnapshotForUndo()
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) it.copy(color = color) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextBg(bgStyle: TextBgStyle) {
        val selId = _uiState.value.selectedTextId ?: return
        saveSnapshotForUndo()
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) it.copy(bgStyle = bgStyle) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextSize(sizeSp: Float) {
        val selId = _uiState.value.selectedTextId ?: return
        val clamped = sizeSp.coerceIn(16f, 96f)
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) it.copy(fontSizeSp = clamped) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextRotation(deg: Float) {
        val selId = _uiState.value.selectedTextId ?: return
        val clamped = deg.coerceIn(-180f, 180f)
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) it.copy(rotationDeg = clamped) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextStart(startSec: Float) {
        val selId = _uiState.value.selectedTextId ?: return
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) {
                        val s = startSec.coerceIn(0f, max(0f, it.endSec - 0.3f))
                        it.copy(startSec = s)
                    } else it
                }
            )
        }
        renderCurrentStage()
    }

    fun updateSelectedTextEnd(endSec: Float) {
        val selId = _uiState.value.selectedTextId ?: return
        _uiState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == selId) {
                        val e = endSec.coerceIn(min(state.totalDurationSec, it.startSec + 0.3f), state.totalDurationSec)
                        it.copy(endSec = e)
                    } else it
                }
            )
        }
        renderCurrentStage()
    }

    fun deleteSelectedText() {
        val selId = _uiState.value.selectedTextId ?: return
        saveSnapshotForUndo()
        _uiState.update { state ->
            val remaining = state.textLayers.filterNot { it.id == selId }
            state.copy(
                textLayers = remaining,
                selectedTextId = remaining.lastOrNull()?.id
            )
        }
        renderCurrentStage()
    }

    // Overlays
    fun stampStudioLogo() {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { mediaHelper.loadStudioBadgeBitmap() } ?: return@launch
            saveSnapshotForUndo()
            val layer = OverlayLayer(
                id = "ov-${UUID.randomUUID()}",
                bitmap = bmp,
                xNorm = 0.5f,
                yNorm = 0.24f,
                scale = 0.28f
            )
            _uiState.update {
                it.copy(
                    overlays = it.overlays + layer,
                    selectedOverlayId = layer.id,
                    selectedTextId = null
                )
            }
            renderCurrentStage()
        }
    }

    fun addImageOverlay(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { mediaHelper.decodeBitmapFromUri(uri, 720) } ?: return@launch
            saveSnapshotForUndo()
            val layer = OverlayLayer(
                id = "ov-${UUID.randomUUID()}",
                bitmap = bmp,
                xNorm = 0.5f,
                yNorm = 0.32f,
                scale = 0.34f
            )
            _uiState.update {
                it.copy(
                    overlays = it.overlays + layer,
                    selectedOverlayId = layer.id,
                    selectedTextId = null
                )
            }
            renderCurrentStage()
        }
    }

    fun updateSelectedOverlayScale(scale: Float) {
        val selId = _uiState.value.selectedOverlayId ?: return
        val clamped = scale.coerceIn(0.10f, 0.90f)
        _uiState.update { state ->
            state.copy(
                overlays = state.overlays.map {
                    if (it.id == selId) it.copy(scale = clamped) else it
                }
            )
        }
        renderCurrentStage()
    }

    fun deleteSelectedOverlay() {
        val selId = _uiState.value.selectedOverlayId ?: return
        saveSnapshotForUndo()
        _uiState.update { state ->
            val remaining = state.overlays.filterNot { it.id == selId }
            state.copy(
                overlays = remaining,
                selectedOverlayId = remaining.lastOrNull()?.id
            )
        }
        renderCurrentStage()
    }

    // Doodles
    fun setDoodleColor(color: Color) {
        _uiState.update { it.copy(doodleColor = color) }
    }

    fun setDoodleSize(size: Float) {
        _uiState.update { it.copy(doodleSize = size.coerceIn(2f, 24f)) }
    }

    fun startDoodleStroke(normPoint: Offset) {
        saveSnapshotForUndo()
        val state = _uiState.value
        val newStroke = DoodleStroke(
            color = state.doodleColor,
            strokeWidth = state.doodleSize,
            points = listOf(clampNorm(normPoint))
        )
        _uiState.update { it.copy(doodles = it.doodles + newStroke) }
        renderCurrentStage()
    }

    fun appendDoodlePoint(normPoint: Offset) {
        _uiState.update { state ->
            if (state.doodles.isEmpty()) return@update state
            val updated = state.doodles.toMutableList()
            val last = updated.last()
            updated[updated.lastIndex] = last.copy(points = last.points + clampNorm(normPoint))
            state.copy(doodles = updated)
        }
        renderCurrentStage()
    }

    fun undoDoodle() {
        if (_uiState.value.doodles.isEmpty()) return
        saveSnapshotForUndo()
        _uiState.update { it.copy(doodles = it.doodles.dropLast(1)) }
        renderCurrentStage()
    }

    fun clearDoodles() {
        if (_uiState.value.doodles.isEmpty()) return
        saveSnapshotForUndo()
        _uiState.update { it.copy(doodles = emptyList()) }
        renderCurrentStage()
    }

    // Stage interactive gestures (Tap / Drag / Pinch-Zoom / Rotate)
    fun selectLayerAt(normX: Float, normY: Float) {
        val state = _uiState.value
        val t = state.currentTimeSec
        val hitText = state.textLayers.reversed().firstOrNull { layer ->
            t >= layer.startSec && t <= layer.endSec &&
                abs(normX - layer.xNorm) < 0.28f && abs(normY - layer.yNorm) < 0.14f
        }
        if (hitText != null) {
            _uiState.update {
                it.copy(
                    selectedTextId = hitText.id,
                    selectedOverlayId = null
                )
            }
            renderCurrentStage()
            return
        }

        val hitOverlay = state.overlays.reversed().firstOrNull { ov ->
            val halfSpan = (ov.scale * 0.6f).coerceAtLeast(0.14f)
            abs(normX - ov.xNorm) < halfSpan && abs(normY - ov.yNorm) < halfSpan
        }
        if (hitOverlay != null) {
            _uiState.update {
                it.copy(
                    selectedOverlayId = hitOverlay.id,
                    selectedTextId = null
                )
            }
            renderCurrentStage()
        }
    }

    fun transformSelectedStageLayer(
        deltaNormX: Float,
        deltaNormY: Float,
        zoomFactor: Float,
        rotationDeltaDeg: Float
    ) {
        if (!stageTransformSnapshotSaved) {
            saveSnapshotForUndo()
            stageTransformSnapshotSaved = true
        }
        val state = _uiState.value
        val selTextId = state.selectedTextId
        val selOverlayId = state.selectedOverlayId

        if (selTextId != null) {
            var snapX = false
            var snapY = false
            val updated = state.textLayers.map { layer ->
                if (layer.id == selTextId) {
                    var nx = (layer.xNorm + deltaNormX).coerceIn(0.06f, 0.94f)
                    var ny = (layer.yNorm + deltaNormY).coerceIn(0.06f, 0.94f)
                    if (abs(nx - 0.5f) < 0.025f) {
                        nx = 0.5f
                        snapX = true
                    }
                    if (abs(ny - 0.5f) < 0.025f) {
                        ny = 0.5f
                        snapY = true
                    }
                    layer.copy(
                        xNorm = nx,
                        yNorm = ny,
                        fontSizeSp = (layer.fontSizeSp * zoomFactor).coerceIn(16f, 96f),
                        rotationDeg = (layer.rotationDeg + rotationDeltaDeg).coerceIn(-180f, 180f)
                    )
                } else layer
            }
            _uiState.update { it.copy(textLayers = updated, snapGuideX = snapX, snapGuideY = snapY) }
            renderCurrentStage()
        } else if (selOverlayId != null) {
            var snapX = false
            var snapY = false
            val updated = state.overlays.map { ov ->
                if (ov.id == selOverlayId) {
                    var nx = (ov.xNorm + deltaNormX).coerceIn(0.06f, 0.94f)
                    var ny = (ov.yNorm + deltaNormY).coerceIn(0.06f, 0.94f)
                    if (abs(nx - 0.5f) < 0.025f) {
                        nx = 0.5f
                        snapX = true
                    }
                    if (abs(ny - 0.5f) < 0.025f) {
                        ny = 0.5f
                        snapY = true
                    }
                    ov.copy(
                        xNorm = nx,
                        yNorm = ny,
                        scale = (ov.scale * zoomFactor).coerceIn(0.10f, 0.90f),
                        rotationDeg = (ov.rotationDeg + rotationDeltaDeg).coerceIn(-180f, 180f)
                    )
                } else ov
            }
            _uiState.update { it.copy(overlays = updated, snapGuideX = snapX, snapGuideY = snapY) }
            renderCurrentStage()
        }
    }

    fun endStageTransform() {
        stageTransformSnapshotSaved = false
        _uiState.update { it.copy(snapGuideX = false, snapGuideY = false) }
    }

    // Audio & Voiceover
    fun setAudioUri(uri: Uri) {
        val name = mediaHelper.queryFileName(uri) ?: "Audio Track"
        _uiState.update {
            it.copy(
                audio = it.audio.copy(
                    title = name,
                    uri = uri,
                    beatPreset = BeatPreset.NONE
                )
            )
        }
    }

    fun setBeatPreset(preset: BeatPreset) {
        _uiState.update {
            it.copy(
                audio = it.audio.copy(
                    beatPreset = preset,
                    uri = if (preset != BeatPreset.NONE) null else it.audio.uri,
                    title = if (preset != BeatPreset.NONE) preset.label else ""
                )
            )
        }
    }

    fun setAudioVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        mediaHelper.updateAudioVolume(clamped)
        _uiState.update { it.copy(audio = it.audio.copy(volume = clamped)) }
    }

    fun toggleVoiceRecording() {
        if (_uiState.value.isRecordingVoice) {
            val recordedUri = mediaHelper.stopVoiceRecording()
            _uiState.update { state ->
                if (recordedUri != null) {
                    state.copy(
                        isRecordingVoice = false,
                        audio = AudioConfig(
                            title = "Voiceover",
                            uri = recordedUri,
                            beatPreset = BeatPreset.NONE,
                            volume = state.audio.volume
                        )
                    )
                } else {
                    state.copy(isRecordingVoice = false)
                }
            }
        } else {
            val started = mediaHelper.startVoiceRecording()
            _uiState.update { it.copy(isRecordingVoice = started) }
        }
    }

    fun onMicPermissionDenied() {
        _uiState.update { it.copy(toastMessage = stringsFor(it.lang).micPermissionNeeded) }
    }

    // Filters & Speed
    fun updateFilters(transform: (FilterSettings) -> FilterSettings) {
        _uiState.update { state ->
            state.copy(filters = transform(state.filters))
        }
        renderCurrentStage()
    }

    fun applyFilterPreset(preset: String) {
        saveSnapshotForUndo()
        val next = when (preset) {
            "vivid" -> FilterSettings(brightness = 108f, contrast = 122f, saturation = 135f, warmth = 6f)
            "cinema" -> FilterSettings(brightness = 96f, contrast = 124f, saturation = 85f, warmth = 28f)
            "mono" -> FilterSettings(brightness = 102f, contrast = 126f, saturation = 0f, warmth = 0f)
            else -> FilterSettings()
        }
        _uiState.update { it.copy(filters = next) }
        renderCurrentStage()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    // Undo / Redo
    fun saveSnapshotForUndo() {
        val s = _uiState.value
        undoStack.addLast(
            EditorSnapshot(
                clips = s.clips,
                textLayers = s.textLayers,
                overlays = s.overlays,
                doodles = s.doodles,
                filters = s.filters,
                playbackSpeed = s.playbackSpeed,
                selectedClipId = s.selectedClipId,
                selectedTextId = s.selectedTextId,
                selectedOverlayId = s.selectedOverlayId
            )
        )
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        val curr = _uiState.value
        redoStack.addLast(
            EditorSnapshot(
                clips = curr.clips,
                textLayers = curr.textLayers,
                overlays = curr.overlays,
                doodles = curr.doodles,
                filters = curr.filters,
                playbackSpeed = curr.playbackSpeed,
                selectedClipId = curr.selectedClipId,
                selectedTextId = curr.selectedTextId,
                selectedOverlayId = curr.selectedOverlayId
            )
        )
        val total = recalcDuration(prev.clips)
        _uiState.update {
            it.copy(
                clips = prev.clips,
                textLayers = prev.textLayers,
                overlays = prev.overlays,
                doodles = prev.doodles,
                filters = prev.filters,
                playbackSpeed = prev.playbackSpeed,
                selectedClipId = prev.selectedClipId,
                selectedTextId = prev.selectedTextId,
                selectedOverlayId = prev.selectedOverlayId,
                totalDurationSec = total,
                currentTimeSec = it.currentTimeSec.coerceIn(0f, total),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        renderCurrentStage()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val curr = _uiState.value
        undoStack.addLast(
            EditorSnapshot(
                clips = curr.clips,
                textLayers = curr.textLayers,
                overlays = curr.overlays,
                doodles = curr.doodles,
                filters = curr.filters,
                playbackSpeed = curr.playbackSpeed,
                selectedClipId = curr.selectedClipId,
                selectedTextId = curr.selectedTextId,
                selectedOverlayId = curr.selectedOverlayId
            )
        )
        val total = recalcDuration(next.clips)
        _uiState.update {
            it.copy(
                clips = next.clips,
                textLayers = next.textLayers,
                overlays = next.overlays,
                doodles = next.doodles,
                filters = next.filters,
                playbackSpeed = next.playbackSpeed,
                selectedClipId = next.selectedClipId,
                selectedTextId = next.selectedTextId,
                selectedOverlayId = next.selectedOverlayId,
                totalDurationSec = total,
                currentTimeSec = it.currentTimeSec.coerceIn(0f, total),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        renderCurrentStage()
    }

    // Playback & Anti-Flicker Scrubbing
    fun togglePlay() {
        if (_uiState.value.isPlaying) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    fun pausePlayback() {
        playbackJob?.cancel()
        playbackJob = null
        mediaHelper.stopAudioPlayback()
        _uiState.update { it.copy(isPlaying = false) }
    }

    private fun startPlayback() {
        val state = _uiState.value
        if (state.totalDurationSec <= 0f) return
        val startAt = if (state.currentTimeSec >= state.totalDurationSec - 0.05f) 0f else state.currentTimeSec
        _uiState.update { it.copy(isPlaying = true, currentTimeSec = startAt) }

        if (state.audio.uri != null) {
            mediaHelper.startAudioPlayback(
                uri = state.audio.uri,
                startSec = startAt,
                volume = state.audio.volume,
                speed = state.playbackSpeed
            )
        }

        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            var lastVideoDecodeMs = 0L
            while (isActive) {
                delay(33L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastTickNs = nowNs

                val current = _uiState.value
                var nextTime = current.currentTimeSec + dt * current.playbackSpeed
                if (nextTime >= current.totalDurationSec) {
                    nextTime = 0f
                    if (current.audio.uri != null) {
                        mediaHelper.startAudioPlayback(
                            uri = current.audio.uri,
                            startSec = 0f,
                            volume = current.audio.volume,
                            speed = current.playbackSpeed
                        )
                    }
                }
                if (current.audio.beatPreset != BeatPreset.NONE) {
                    mediaHelper.triggerSynthBeatIfNeeded(nextTime, current.audio.beatPreset, current.audio.volume)
                }

                _uiState.update { it.copy(currentTimeSec = nextTime) }
                renderCurrentStage()

                val nowMs = System.currentTimeMillis()
                if (nowMs - lastVideoDecodeMs >= 160L) {
                    lastVideoDecodeMs = nowMs
                    decodeVideoFrameAsync(nextTime)
                }
            }
        }
    }

    fun seekTo(timeSec: Float, fromUserScrub: Boolean = true) {
        if (fromUserScrub && _uiState.value.isPlaying) {
            pausePlayback()
        }
        val state = _uiState.value
        val clamped = timeSec.coerceIn(0f, state.totalDurationSec)
        _uiState.update { it.copy(currentTimeSec = clamped) }
        // Immediately render using cached lastValidFrame so there is zero black flicker while scrubbing
        renderCurrentStage()
        decodeVideoFrameAsync(clamped)
    }

    private fun decodeVideoFrameAsync(timeSec: Float) {
        val state = _uiState.value
        val pos = VideoFrameRenderer.getClipAtTime(state.clips, timeSec)
        val clip = pos.clip ?: return
        if (clip.type != ClipType.VIDEO || clip.uri == null) return

        val sourceTime = clip.sourceOffsetSec + pos.localTimeSec
        scrubDecodeJob?.cancel()
        scrubDecodeJob = viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) {
                mediaHelper.extractVideoFrameAt(clip.uri, sourceTime)
            } ?: return@launch
            _uiState.update { curr ->
                curr.copy(
                    clips = curr.clips.map {
                        if (it.id == clip.id) it.copy(lastValidFrame = decoded) else it
                    }
                )
            }
            renderCurrentStage()
        }
    }

    private fun renderCurrentStage() {
        val state = _uiState.value
        if (!state.projectStarted) return
        val ratio = state.aspectRatio.aspectFloat
        val targetW = if (ratio >= 1f) 720 else (720f * ratio).roundToInt().coerceAtLeast(320)
        val targetH = if (ratio >= 1f) (720f / ratio).roundToInt().coerceAtLeast(320) else 720
        val bmp = VideoFrameRenderer.renderFrameToBitmap(
            context = appContext,
            state = state,
            timeSec = state.currentTimeSec,
            width = targetW,
            height = targetH,
            showSelectionDecorations = true
        )
        _uiState.update { it.copy(activeStageBitmap = bmp) }
    }

    // Export Modal & Live Frame Preview
    fun openExportModal() {
        pausePlayback()
        val state = _uiState.value
        val thumb = renderPreviewThumbnailAt(state, state.currentTimeSec)
        val strings = stringsFor(state.lang)
        val estFrames = max(24, ((state.totalDurationSec / state.playbackSpeed) * 24f).roundToInt())
        _uiState.update {
            it.copy(
                exportState = ExportUiState(
                    isOpen = true,
                    isExporting = false,
                    progress = (state.currentTimeSec / max(0.1f, state.totalDurationSec)).coerceIn(0f, 1f),
                    statusText = strings.readyToSave,
                    currentPreviewFrame = thumb,
                    currentFrameIndex = 0,
                    totalFrames = estFrames,
                    exportedVideoUri = null,
                    exportedPngUri = null,
                    isComplete = false,
                    errorMessage = null
                )
            )
        }
    }

    fun closeExportModal() {
        cancelExport()
        _uiState.update {
            it.copy(exportState = ExportUiState())
        }
    }

    fun scrubExportPreview(progress: Float) {
        val state = _uiState.value
        if (state.exportState.isExporting) return
        val p = progress.coerceIn(0f, 1f)
        val targetSec = p * state.totalDurationSec
        _uiState.update { it.copy(currentTimeSec = targetSec) }
        renderCurrentStage()
        decodeVideoFrameAsync(targetSec)
        val updatedState = _uiState.value
        val thumb = renderPreviewThumbnailAt(updatedState, targetSec)
        val totalEst = updatedState.exportState.totalFrames.coerceAtLeast(24)
        _uiState.update {
            it.copy(
                exportState = it.exportState.copy(
                    progress = p,
                    currentFrameIndex = (p * totalEst).roundToInt().coerceIn(0, totalEst),
                    currentPreviewFrame = thumb
                )
            )
        }
    }

    fun startExport() {
        val curr = _uiState.value
        if (curr.exportState.isExporting) return

        // Always reset timeline to 0 before starting full-duration export
        val exportSnapshot = curr.copy(currentTimeSec = 0f)
        val initialThumb = renderPreviewThumbnailAt(exportSnapshot, 0f)
        val strings = stringsFor(curr.lang)
        val estFrames = max(24, ((curr.totalDurationSec / curr.playbackSpeed) * 24f).roundToInt())

        _uiState.update {
            it.copy(
                currentTimeSec = 0f,
                exportState = it.exportState.copy(
                    isExporting = true,
                    isComplete = false,
                    progress = 0f,
                    statusText = strings.preparingExport,
                    currentPreviewFrame = initialThumb,
                    currentFrameIndex = 0,
                    totalFrames = estFrames,
                    exportedVideoUri = null,
                    errorMessage = null
                )
            )
        }

        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            try {
                val result = exportEngine.exportProjectToMp4(exportSnapshot) { progress, frameIdx, totalFrames, previewThumb ->
                    val activeStrings = stringsFor(_uiState.value.lang)
                    _uiState.update { state ->
                        state.copy(
                            exportState = state.exportState.copy(
                                isExporting = true,
                                progress = progress,
                                currentFrameIndex = frameIdx,
                                totalFrames = totalFrames,
                                currentPreviewFrame = previewThumb,
                                statusText = if (progress >= 0.99f) activeStrings.exportDone else activeStrings.exportingNow
                            )
                        )
                    }
                }
                val doneStrings = stringsFor(_uiState.value.lang)
                _uiState.update { state ->
                    state.copy(
                        exportState = state.exportState.copy(
                            isExporting = false,
                            isComplete = true,
                            progress = 1f,
                            statusText = doneStrings.exportDone,
                            exportedVideoUri = result.shareUri,
                            currentFrameIndex = result.totalFrames,
                            totalFrames = result.totalFrames
                        )
                    )
                }
            } catch (e: Exception) {
                val errStrings = stringsFor(_uiState.value.lang)
                _uiState.update { state ->
                    state.copy(
                        exportState = state.exportState.copy(
                            isExporting = false,
                            isComplete = false,
                            statusText = errStrings.readyToSave,
                            errorMessage = e.localizedMessage
                        )
                    )
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        val strings = stringsFor(_uiState.value.lang)
        _uiState.update {
            it.copy(
                exportState = it.exportState.copy(
                    isExporting = false,
                    statusText = strings.readyToSave
                )
            )
        }
    }

    fun savePngSnapshot(onSavedUri: (Uri) -> Unit = {}) {
        viewModelScope.launch {
            val state = _uiState.value
            val w = state.aspectRatio.exportWidth
            val h = state.aspectRatio.exportHeight
            val resultUri = withContext(Dispatchers.IO) {
                val bmp = VideoFrameRenderer.renderFrameToBitmap(
                    context = appContext,
                    state = state,
                    timeSec = state.currentTimeSec,
                    width = w,
                    height = h,
                    showSelectionDecorations = false
                )
                val safeName = (state.projectName.ifBlank { "USKO-Frame" }).replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val uri = mediaHelper.saveBitmapAsPng(bmp, "${safeName}_${System.currentTimeMillis()}.png")
                bmp.recycle()
                uri
            }
            if (resultUri != null) {
                _uiState.update {
                    it.copy(
                        exportState = it.exportState.copy(exportedPngUri = resultUri),
                        toastMessage = stringsFor(it.lang).exportDone
                    )
                }
                onSavedUri(resultUri)
            }
        }
    }

    private fun renderPreviewThumbnailAt(state: EditorUiState, timeSec: Float): Bitmap {
        val ratio = state.aspectRatio.aspectFloat
        val w = if (ratio >= 1f) 240 else (240f * ratio).roundToInt().coerceAtLeast(100)
        val h = if (ratio >= 1f) (240f / ratio).roundToInt().coerceAtLeast(100) else 240
        return VideoFrameRenderer.renderFrameToBitmap(
            context = appContext,
            state = state,
            timeSec = timeSec,
            width = w,
            height = h,
            showSelectionDecorations = false
        )
    }

    private fun recalcDuration(clips: List<MediaClip>): Float =
        max(1.0f, clips.sumOf { it.durationSec.toDouble() }.toFloat())

    private fun clampNorm(pt: Offset): Offset =
        Offset(pt.x.coerceIn(0f, 1f), pt.y.coerceIn(0f, 1f))

    override fun onCleared() {
        super.onCleared()
        pausePlayback()
        cancelExport()
    }
}
