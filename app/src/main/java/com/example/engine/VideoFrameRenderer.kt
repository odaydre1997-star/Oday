package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import com.example.model.ClipType
import com.example.model.EditorUiState
import com.example.model.FilterSettings
import com.example.model.MediaClip
import com.example.model.TextBgStyle
import com.example.ui.theme.resolveAndroidTypeface
import kotlin.math.max
import kotlin.math.roundToInt

object VideoFrameRenderer {

    data class ClipTimePosition(
        val clip: MediaClip?,
        val localTimeSec: Float,
        val index: Int
    )

    fun getClipAtTime(clips: List<MediaClip>, timeSec: Float): ClipTimePosition {
        if (clips.isEmpty()) return ClipTimePosition(null, 0f, -1)
        var elapsed = 0f
        for (i in clips.indices) {
            val clip = clips[i]
            if (timeSec >= elapsed && timeSec < elapsed + clip.durationSec) {
                return ClipTimePosition(clip, timeSec - elapsed, i)
            }
            elapsed += clip.durationSec
        }
        val last = clips.last()
        return ClipTimePosition(last, last.durationSec, clips.lastIndex)
    }

    fun renderFrameToBitmap(
        context: Context,
        state: EditorUiState,
        timeSec: Float,
        width: Int,
        height: Int,
        videoFrameOverride: Bitmap? = null,
        showSelectionDecorations: Boolean = false
    ): Bitmap {
        val outBitmap = Bitmap.createBitmap(width.coerceAtLeast(2), height.coerceAtLeast(2), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        drawFrameToCanvas(
            context = context,
            canvas = canvas,
            state = state,
            timeSec = timeSec,
            width = width,
            height = height,
            videoFrameOverride = videoFrameOverride,
            showSelectionDecorations = showSelectionDecorations
        )
        return outBitmap
    }

    fun drawFrameToCanvas(
        context: Context,
        canvas: Canvas,
        state: EditorUiState,
        timeSec: Float,
        width: Int,
        height: Int,
        videoFrameOverride: Bitmap? = null,
        showSelectionDecorations: Boolean = false
    ) {
        val w = width.toFloat()
        val h = height.toFloat()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(14, 18, 27)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(state.filters))
        }

        val clipPos = getClipAtTime(state.clips, timeSec)
        val clip = clipPos.clip
        if (clip != null) {
            when (clip.type) {
                ClipType.VIDEO -> {
                    val bmp = videoFrameOverride ?: clip.lastValidFrame ?: clip.thumbnails.firstOrNull()
                    if (bmp != null && !bmp.isRecycled) {
                        drawBitmapCover(canvas, bmp, w, h, filterPaint)
                    }
                }
                ClipType.IMAGE -> {
                    val bmp = clip.imageBitmap ?: clip.thumbnails.firstOrNull()
                    if (bmp != null && !bmp.isRecycled) {
                        val zoom = 1f + (clipPos.localTimeSec / max(1f, clip.durationSec)) * 0.06f
                        canvas.save()
                        canvas.translate(w / 2f, h / 2f)
                        canvas.scale(zoom, zoom)
                        canvas.translate(-w / 2f, -h / 2f)
                        drawBitmapCover(canvas, bmp, w, h, filterPaint)
                        canvas.restore()
                    }
                }
                ClipType.BLANK -> {
                    val blankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = clip.bgColor.toArgb()
                        colorFilter = ColorMatrixColorFilter(buildColorMatrix(state.filters))
                    }
                    canvas.drawRect(0f, 0f, w, h, blankPaint)
                }
            }
        }

        // Overlays / Logos
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        state.overlays.forEach { ov ->
            if (!ov.bitmap.isRecycled) {
                val ow = w * ov.scale.coerceIn(0.08f, 0.95f)
                val oh = ow * (ov.bitmap.height.toFloat() / max(1, ov.bitmap.width))
                canvas.save()
                canvas.translate(ov.xNorm * w, ov.yNorm * h)
                canvas.rotate(ov.rotationDeg)
                val dest = RectF(-ow / 2f, -oh / 2f, ow / 2f, oh / 2f)
                canvas.drawBitmap(ov.bitmap, null, dest, overlayPaint)
                if (showSelectionDecorations && ov.id == state.selectedOverlayId) {
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        color = android.graphics.Color.rgb(84, 217, 253)
                    }
                    canvas.drawRect(-ow / 2f - 6f, -oh / 2f - 6f, ow / 2f + 6f, oh / 2f + 6f, strokePaint)
                }
                canvas.restore()
            }
        }

        // Finger Doodles
        state.doodles.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = stroke.color.toArgb()
                    strokeWidth = stroke.strokeWidth * (w / 360f)
                }
                val path = Path().apply {
                    moveTo(stroke.points[0].x * w, stroke.points[0].y * h)
                    for (i in 1 until stroke.points.size) {
                        lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
                    }
                }
                canvas.drawPath(path, strokePaint)
            }
        }

        // Multilingual Text Layers
        state.textLayers.forEach { layer ->
            if (timeSec >= layer.startSec && timeSec <= layer.endSec) {
                val scaledFontPx = layer.fontSizeSp * (w / 380f)
                val typeface = resolveAndroidTypeface(context, layer.fontId)
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = typeface
                    textSize = scaledFontPx
                    color = layer.color.toArgb()
                    isFakeBoldText = true
                }
                if (layer.bgStyle == TextBgStyle.NONE) {
                    textPaint.setShadowLayer(10f, 0f, 3f, android.graphics.Color.argb(200, 0, 0, 0))
                }

                val textContent = layer.text.ifBlank { " " }
                val maxLayoutWidth = (w * 0.88f).roundToInt().coerceAtLeast(64)
                val layout = StaticLayout.Builder
                    .obtain(textContent, 0, textContent.length, textPaint, maxLayoutWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .build()

                var maxLineWidth = 0f
                for (line in 0 until layout.lineCount) {
                    maxLineWidth = max(maxLineWidth, layout.getLineWidth(line))
                }
                val padX = scaledFontPx * 0.55f
                val padY = scaledFontPx * 0.30f
                val boxW = maxLineWidth + padX * 2f
                val boxH = layout.height + padY * 1.4f

                canvas.save()
                canvas.translate(layer.xNorm * w, layer.yNorm * h)
                canvas.rotate(layer.rotationDeg)

                if (layer.bgStyle != TextBgStyle.NONE) {
                    val bgRectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = when (layer.bgStyle) {
                            TextBgStyle.PILL_DARK -> android.graphics.Color.argb(200, 7, 9, 14)
                            TextBgStyle.PILL_NAVY -> android.graphics.Color.argb(235, 1, 21, 75)
                            TextBgStyle.PILL_CYAN -> android.graphics.Color.argb(235, 84, 217, 253)
                            TextBgStyle.PILL_PURPLE -> android.graphics.Color.argb(230, 109, 74, 255)
                            TextBgStyle.PILL_WHITE -> android.graphics.Color.argb(235, 255, 255, 255)
                            TextBgStyle.NONE -> android.graphics.Color.TRANSPARENT
                        }
                    }
                    val bgRect = RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f)
                    canvas.drawRoundRect(bgRect, boxH * 0.34f, boxH * 0.34f, bgRectPaint)
                }

                canvas.save()
                canvas.translate(-maxLayoutWidth / 2f, -layout.height / 2f)
                layout.draw(canvas)
                canvas.restore()

                if (showSelectionDecorations && layer.id == state.selectedTextId) {
                    val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        color = android.graphics.Color.rgb(84, 217, 253)
                    }
                    val selRect = RectF(-boxW / 2f - 8f, -boxH / 2f - 6f, boxW / 2f + 8f, boxH / 2f + 6f)
                    canvas.drawRoundRect(selRect, 14f, 14f, selPaint)
                }

                canvas.restore()
            }
        }
    }

    fun createPreviewThumbnail(source: Bitmap, maxDimension: Int = 220): Bitmap {
        val ratio = source.width.toFloat() / max(1, source.height)
        val (tw, th) = if (ratio >= 1f) {
            maxDimension to (maxDimension / ratio).roundToInt().coerceAtLeast(2)
        } else {
            (maxDimension * ratio).roundToInt().coerceAtLeast(2) to maxDimension
        }
        return Bitmap.createScaledBitmap(source, tw, th, true)
    }

    private fun drawBitmapCover(canvas: Canvas, bmp: Bitmap, cw: Float, ch: Float, paint: Paint) {
        val scale = max(cw / max(1, bmp.width), ch / max(1, bmp.height))
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = (cw - dw) / 2f
        val top = (ch - dh) / 2f
        canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), paint)
    }

    private fun buildColorMatrix(filters: FilterSettings): ColorMatrix {
        val matrix = ColorMatrix()

        // Saturation
        val satMatrix = ColorMatrix().apply {
            setSaturation((filters.saturation / 100f).coerceIn(0f, 2f))
        }
        matrix.postConcat(satMatrix)

        // Contrast & Brightness
        val contrast = (filters.contrast / 100f).coerceIn(0.3f, 2f)
        val brightnessOffset = ((filters.brightness - 100f) / 100f) * 255f
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset
        val cbMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.postConcat(cbMatrix)

        // Warmth (gentle golden sepia shift)
        val wAmount = (filters.warmth / 100f).coerceIn(0f, 0.8f)
        if (wAmount > 0.01f) {
            val warmMatrix = ColorMatrix(
                floatArrayOf(
                    1f + wAmount * 0.25f, 0f, 0f, 0f, 0f,
                    0f, 1f + wAmount * 0.08f, 0f, 0f, 0f,
                    0f, 0f, 1f - wAmount * 0.30f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            matrix.postConcat(warmMatrix)
        }

        return matrix
    }
}
