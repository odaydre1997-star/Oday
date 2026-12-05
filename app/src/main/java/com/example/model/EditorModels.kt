package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.i18n.AppLang

enum class AspectRatioOption(
    val label: String,
    val subtitle: String,
    val widthRatio: Int,
    val heightRatio: Int,
    val exportWidth: Int,
    val exportHeight: Int
) {
    RATIO_9_16("9:16", "Reels / TikTok", 9, 16, 720, 1280),
    RATIO_4_5("4:5", "Instagram", 4, 5, 720, 900),
    RATIO_1_1("1:1", "Square", 1, 1, 720, 720),
    RATIO_16_9("16:9", "YouTube", 16, 9, 1280, 720);

    val aspectFloat: Float get() = widthRatio.toFloat() / heightRatio.toFloat()
}

enum class ExportQuality(val label: String, val bitrate: Int, val scaleFactor: Float) {
    UHD_4K("4K", 8_000_000, 1.5f),
    FHD_1080("1080p", 5_000_000, 1.0f),
    HD_720("720p", 2_800_000, 0.75f)
}

enum class EditorTool {
    CLIPS, TEXT, OVERLAY, AUDIO, VOICE, CAPTIONS, DOODLES, ADJUST, SPEED
}

enum class ClipType { BLANK, IMAGE, VIDEO }

data class MediaClip(
    val id: String,
    val type: ClipType,
    val title: String,
    val durationSec: Float,
    val sourceOffsetSec: Float = 0f,
    val bgColor: Color = Color(0xFF0E121B),
    val uri: Uri? = null,
    val imageBitmap: Bitmap? = null,
    val thumbnails: List<Bitmap> = emptyList(),
    val lastValidFrame: Bitmap? = null
)

enum class TextBgStyle(val id: String, val label: String) {
    NONE("none", "None"),
    PILL_DARK("pill-dark", "Dark"),
    PILL_NAVY("pill-blue", "USKO Navy"),
    PILL_CYAN("pill-cyan", "USKO Cyan"),
    PILL_PURPLE("pill-purple", "Purple"),
    PILL_WHITE("pill-white", "White")
}

data class TextLayer(
    val id: String,
    val text: String,
    val fontId: String,
    val fontSizeSp: Float = 38f,
    val rotationDeg: Float = 0f,
    val color: Color = Color.White,
    val bgStyle: TextBgStyle = TextBgStyle.NONE,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.48f,
    val startSec: Float = 0f,
    val endSec: Float = 5f
)

data class OverlayLayer(
    val id: String,
    val bitmap: Bitmap,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.28f,
    val scale: Float = 0.30f,
    val rotationDeg: Float = 0f
)

data class DoodleStroke(
    val color: Color,
    val strokeWidth: Float,
    val points: List<Offset>
)

enum class BeatPreset(val id: String, val label: String) {
    NONE("none", "Off"),
    CINEMATIC("cinematic", "USKO Cinematic"),
    DEEP("deep", "Deep House")
}

data class AudioConfig(
    val title: String = "",
    val uri: Uri? = null,
    val beatPreset: BeatPreset = BeatPreset.NONE,
    val volume: Float = 1.0f
)

data class FilterSettings(
    val brightness: Float = 100f, // 50..150
    val contrast: Float = 100f,   // 50..160
    val saturation: Float = 100f, // 0..180
    val warmth: Float = 0f        // 0..60
)

data class ExportUiState(
    val isOpen: Boolean = false,
    val isExporting: Boolean = false,
    val progress: Float = 0f, // 0f..1f
    val statusText: String = "",
    val currentPreviewFrame: Bitmap? = null,
    val currentFrameIndex: Int = 0,
    val totalFrames: Int = 0,
    val exportedVideoUri: Uri? = null,
    val exportedPngUri: Uri? = null,
    val isComplete: Boolean = false,
    val errorMessage: String? = null
)

data class EditorSnapshot(
    val clips: List<MediaClip>,
    val textLayers: List<TextLayer>,
    val overlays: List<OverlayLayer>,
    val doodles: List<DoodleStroke>,
    val filters: FilterSettings,
    val playbackSpeed: Float,
    val selectedClipId: String?,
    val selectedTextId: String?,
    val selectedOverlayId: String?
)

data class EditorUiState(
    val lang: AppLang = AppLang.AR,
    val fontGroupTab: String = "ar",
    val projectStarted: Boolean = false,
    val projectName: String = "",
    val activeTool: EditorTool = EditorTool.TEXT,
    val showMobileSheet: Boolean = false,
    val quality: ExportQuality = ExportQuality.FHD_1080,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_9_16,
    val isPlaying: Boolean = false,
    val currentTimeSec: Float = 0f,
    val totalDurationSec: Float = 5f,
    val playbackSpeed: Float = 1f,
    val clips: List<MediaClip> = emptyList(),
    val selectedClipId: String? = null,
    val textLayers: List<TextLayer> = emptyList(),
    val selectedTextId: String? = null,
    val overlays: List<OverlayLayer> = emptyList(),
    val selectedOverlayId: String? = null,
    val doodles: List<DoodleStroke> = emptyList(),
    val doodleColor: Color = Color(0xFF54D9FD),
    val doodleSize: Float = 6f,
    val audio: AudioConfig = AudioConfig(),
    val isRecordingVoice: Boolean = false,
    val filters: FilterSettings = FilterSettings(),
    val activeStageBitmap: Bitmap? = null,
    val snapGuideX: Boolean = false,
    val snapGuideY: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val exportState: ExportUiState = ExportUiState(),
    val toastMessage: String? = null
)
