package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import com.example.model.ClipType
import com.example.model.EditorUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

class VideoExportEngine(private val context: Context) {

    data class ExportResult(
        val shareUri: Uri,
        val totalFrames: Int
    )

    suspend fun exportProjectToMp4(
        state: EditorUiState,
        onFrameRendered: (progress: Float, frameIndex: Int, totalFrames: Int, previewThumb: Bitmap) -> Unit
    ): ExportResult = withContext(Dispatchers.Default) {
        val baseW = (state.aspectRatio.exportWidth * state.quality.scaleFactor).roundToInt()
        val baseH = (state.aspectRatio.exportHeight * state.quality.scaleFactor).roundToInt()
        // H.264 encoders require dimensions divisible by 16
        val width = ((baseW.coerceAtMost(1920) + 15) / 16) * 16
        val height = ((baseH.coerceAtMost(1920) + 15) / 16) * 16

        val fps = 24
        val effectiveDurationSec = max(1.0f, state.totalDurationSec / state.playbackSpeed)
        val totalFrames = max(fps, ceil(effectiveDurationSec * fps).toInt())

        val safeName = (state.projectName.ifBlank { "USKO-Edit" }).replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "${safeName}_${state.quality.label}_${System.currentTimeMillis()}.mp4"
        val outFile = File(context.cacheDir, fileName)
        if (outFile.exists()) outFile.delete()

        // Pre-open MediaMetadataRetriever per video clip for fast, sequential frame extraction
        val retrievers = mutableMapOf<String, MediaMetadataRetriever>()
        state.clips.forEach { clip ->
            if (clip.type == ClipType.VIDEO && clip.uri != null) {
                runCatching {
                    val r = MediaMetadataRetriever()
                    r.setDataSource(context, clip.uri)
                    retrievers[clip.id] = r
                }
            }
        }

        val lastVideoFrames = mutableMapOf<String, Bitmap>()
        state.clips.forEach { clip ->
            clip.lastValidFrame?.let { lastVideoFrames[clip.id] = it }
        }

        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, state.quality.bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                val codec = encoder ?: return
                val m = muxer ?: return
                if (endOfStream) {
                    codec.signalEndOfInputStream()
                }
                while (true) {
                    val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = m.addTrack(codec.outputFormat)
                            m.start()
                            muxerStarted = true
                        }
                    } else if (outputIndex >= 0) {
                        val encodedData = codec.getOutputBuffer(outputIndex)
                        if (encodedData != null) {
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size > 0 && muxerStarted && trackIndex >= 0) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                m.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val timelineSec = ((frameIdx.toFloat() / fps) * state.playbackSpeed)
                    .coerceIn(0f, state.totalDurationSec)
                val clipPos = VideoFrameRenderer.getClipAtTime(state.clips, timelineSec)
                val activeClip = clipPos.clip

                var decodedVideoFrame: Bitmap? = null
                if (activeClip != null && activeClip.type == ClipType.VIDEO) {
                    val retriever = retrievers[activeClip.id]
                    val sourceSec = activeClip.sourceOffsetSec + clipPos.localTimeSec
                    // Decode fresh video frame every 2 export frames or reuse cached frame to avoid black flicker
                    if (retriever != null && (frameIdx % 2 == 0 || !lastVideoFrames.containsKey(activeClip.id))) {
                        val timeUs = (sourceSec * 1_000_000L).toLong().coerceAtLeast(0L)
                        val extracted = runCatching {
                            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        }.getOrNull()
                        if (extracted != null) {
                            lastVideoFrames[activeClip.id] = extracted
                        }
                    }
                    decodedVideoFrame = lastVideoFrames[activeClip.id]
                }

                val compositeBitmap = VideoFrameRenderer.renderFrameToBitmap(
                    context = context,
                    state = state,
                    timeSec = timelineSec,
                    width = width,
                    height = height,
                    videoFrameOverride = decodedVideoFrame,
                    showSelectionDecorations = false
                )

                val surfaceCanvas = inputSurface.lockCanvas(null)
                try {
                    surfaceCanvas.drawBitmap(compositeBitmap, 0f, 0f, null)
                } finally {
                    inputSurface.unlockCanvasAndPost(surfaceCanvas)
                }

                drainEncoder(endOfStream = false)

                // Publish real-time small preview thumbnail for the export modal
                if (frameIdx == 0 || frameIdx == totalFrames - 1 || frameIdx % 2 == 0) {
                    val previewThumb = VideoFrameRenderer.createPreviewThumbnail(compositeBitmap, 220)
                    val progress = (frameIdx + 1).toFloat() / totalFrames.toFloat()
                    onFrameRendered(progress, frameIdx + 1, totalFrames, previewThumb)
                }

                compositeBitmap.recycle()
            }

            drainEncoder(endOfStream = true)
        } finally {
            retrievers.values.forEach { runCatching { it.release() } }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }

        // Also save a copy into public Movies/USKO Edit via MediaStore on Android 10+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && outFile.exists()) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/USKO Edit")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)?.let { videoUri ->
                    resolver.openOutputStream(videoUri)?.use { os ->
                        FileInputStream(outFile).use { fis -> fis.copyTo(os) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(videoUri, values, null, null)
                }
            }
        }

        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        ExportResult(shareUri = shareUri, totalFrames = totalFrames)
    }
}
