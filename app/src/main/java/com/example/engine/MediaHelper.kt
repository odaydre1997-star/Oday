package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.BeatPreset
import com.example.model.ClipType
import com.example.model.MediaClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

class MediaHelper(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var voiceRecorder: MediaRecorder? = null
    private var voiceOutputFile: File? = null
    private var lastSynthBeatStep = -1

    suspend fun loadPickedMedia(uris: List<Uri>): List<MediaClip> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaClip>()
        for (uri in uris) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("video/")) {
                loadVideoClip(uri)?.let { result.add(it) }
            } else {
                loadImageClip(uri)?.let { result.add(it) }
            }
        }
        result
    }

    private fun loadVideoClip(uri: Uri): MediaClip? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
            val durationSec = (durMs / 1000f).coerceIn(1.5f, 120f)
            val thumbCount = min(8, (durationSec / 1.5f).toInt().coerceAtLeast(3))
            val thumbs = mutableListOf<Bitmap>()
            for (i in 0 until thumbCount) {
                val timeUs = ((durMs * i) / thumbCount.coerceAtLeast(1)) * 1000L
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    thumbs.add(scaleBitmapCenter(frame, 180, 240))
                }
            }
            val firstHighRes = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?.let { VideoFrameRenderer.createPreviewThumbnail(it, 720) }

            val title = queryFileName(uri) ?: "Video"
            MediaClip(
                id = "clip-${UUID.randomUUID()}",
                type = ClipType.VIDEO,
                title = title,
                durationSec = durationSec,
                sourceOffsetSec = 0f,
                uri = uri,
                thumbnails = thumbs,
                lastValidFrame = firstHighRes ?: thumbs.firstOrNull()
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun loadImageClip(uri: Uri): MediaClip? {
        return try {
            val bmp = decodeBitmapFromUri(uri, 1080) ?: return null
            val thumb = scaleBitmapCenter(bmp, 180, 240)
            MediaClip(
                id = "clip-${UUID.randomUUID()}",
                type = ClipType.IMAGE,
                title = queryFileName(uri) ?: "Photo",
                durationSec = 4.0f,
                uri = uri,
                imageBitmap = bmp,
                thumbnails = listOf(thumb),
                lastValidFrame = bmp
            )
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmapFromUri(uri: Uri, maxSide: Int = 1080): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxSide || h > maxSide) {
                        val scale = maxSide.toFloat() / maxOf(w, h)
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream) ?: return null
                    VideoFrameRenderer.createPreviewThumbnail(raw, maxSide)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractVideoFrameAt(uri: Uri, sourceTimeSec: Float): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val timeUs = (sourceTimeSec * 1_000_000L).toLong().coerceAtLeast(0L)
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?.let { VideoFrameRenderer.createPreviewThumbnail(it, 720) }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun loadStudioBadgeBitmap(): Bitmap? =
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_usko_studio_badge_1796504433938)
        }.getOrNull()

    fun queryFileName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    fun saveBitmapAsPng(bitmap: Bitmap, fileName: String): Uri? {
        return runCatching {
            val outFile = File(context.cacheDir, fileName)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/USKO Edit")
                }
                context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.let { mediaUri ->
                    context.contentResolver.openOutputStream(mediaUri)?.use { os ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
                    }
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }

    // Audio Playback
    fun startAudioPlayback(uri: Uri?, startSec: Float, volume: Float, speed: Float) {
        stopAudioPlayback()
        if (uri == null) return
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(context, uri)
                setVolume(volume, volume)
                prepare()
                val durSec = (duration / 1000f).coerceAtLeast(1f)
                val targetMs = ((startSec % durSec) * 1000f).toInt().coerceIn(0, duration)
                seekTo(targetMs)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(speed)
                }
                start()
            }
            mediaPlayer = mp
        }
    }

    fun updateAudioVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        runCatching { mediaPlayer?.setVolume(v, v) }
    }

    fun stopAudioPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        lastSynthBeatStep = -1
    }

    fun triggerSynthBeatIfNeeded(timeSec: Float, preset: BeatPreset, volume: Float) {
        if (preset == BeatPreset.NONE || volume <= 0.01f) return
        val step = (timeSec * 2f).toInt()
        if (step == lastSynthBeatStep) return
        lastSynthBeatStep = step

        val notes = if (preset == BeatPreset.CINEMATIC) {
            doubleArrayOf(130.81, 164.81, 196.00, 246.94, 220.00, 196.00)
        } else {
            doubleArrayOf(98.00, 98.00, 146.83, 130.81)
        }
        val freq = notes[step % notes.size]
        Thread {
            runCatching {
                val sampleRate = 22050
                val count = sampleRate / 4
                val samples = ShortArray(count)
                for (i in 0 until count) {
                    val env = 1.0 - (i.toDouble() / count)
                    val s = sin(2.0 * PI * i * freq / sampleRate) * env * 0.35 * volume
                    samples[i] = (s * Short.MAX_VALUE).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(280)
                track.stop()
                track.release()
            }
        }.start()
    }

    // Voiceover Recording
    fun startVoiceRecording(): Boolean {
        return runCatching {
            val file = File(context.cacheDir, "voiceover_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128_000)
            recorder.setAudioSamplingRate(44_100)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
            voiceRecorder = recorder
            voiceOutputFile = file
            true
        }.getOrElse {
            voiceRecorder = null
            voiceOutputFile = null
            false
        }
    }

    fun stopVoiceRecording(): Uri? {
        return runCatching {
            voiceRecorder?.stop()
            voiceRecorder?.release()
            voiceRecorder = null
            voiceOutputFile?.let { file ->
                if (file.exists() && file.length() > 0L) {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                } else null
            }
        }.getOrElse {
            voiceRecorder = null
            null
        }
    }

    private fun scaleBitmapCenter(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val scale = maxOf(targetW.toFloat() / maxOf(1, src.width), targetH.toFloat() / maxOf(1, src.height))
        val scaledW = (src.width * scale).toInt().coerceAtLeast(targetW)
        val scaledH = (src.height * scale).toInt().coerceAtLeast(targetH)
        val scaled = Bitmap.createScaledBitmap(src, scaledW, scaledH, true)
        val x = ((scaledW - targetW) / 2).coerceAtLeast(0)
        val y = ((scaledH - targetH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(scaled, x, y, targetW, targetH)
    }
}
