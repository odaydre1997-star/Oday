package com.example.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.i18n.UskoStrings
import com.example.model.AspectRatioOption
import com.example.model.ExportQuality
import com.example.model.ExportUiState
import com.example.ui.theme.UskoBgApp
import com.example.ui.theme.UskoBgElevated
import com.example.ui.theme.UskoBgSurface
import com.example.ui.theme.UskoBlue
import com.example.ui.theme.UskoBorderStrong
import com.example.ui.theme.UskoBorderSubtle
import com.example.ui.theme.UskoCyan
import com.example.ui.theme.UskoDanger
import com.example.ui.theme.UskoNavy
import com.example.ui.theme.UskoSuccess
import com.example.ui.theme.UskoTextPrimary
import com.example.ui.theme.UskoTextSecondary
import kotlin.math.roundToInt

@Composable
fun ExportModal(
    exportState: ExportUiState,
    aspectRatio: AspectRatioOption,
    quality: ExportQuality,
    strings: UskoStrings,
    onClose: () -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onScrubProgress: (Float) -> Unit,
    onShareVideo: () -> Unit,
    onSavePng: () -> Unit
) {
    if (!exportState.isOpen) return

    val pulseTransition = rememberInfiniteTransition(label = "live_render_pulse")
    val liveDotColor by pulseTransition.animateColor(
        initialValue = UskoCyan,
        targetValue = UskoDanger,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_color"
    )

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = UskoBgSurface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, UskoBorderStrong),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("export_modal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.exportTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = UskoTextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${strings.exportSubtitle} • ${quality.label} • ${aspectRatio.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UskoTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("export_modal_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.cancelLabel,
                            tint = UskoTextSecondary
                        )
                    }
                }

                // Visual Stage: Real-time Frame Render Thumbnail + USKO Studio Progress Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Small Real-Time Rendered Frame Thumbnail Box
                    Surface(
                        color = UskoBgApp,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = when {
                                exportState.isExporting -> UskoCyan
                                exportState.isComplete -> UskoSuccess
                                else -> UskoBorderStrong
                            }
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .testTag("export_live_thumbnail_box")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspectRatio.aspectFloat.coerceIn(0.56f, 1.78f))
                                    .background(UskoBgApp),
                                contentAlignment = Alignment.Center
                            ) {
                                val thumb = exportState.currentPreviewFrame
                                if (thumb != null && !thumb.isRecycled) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = strings.livePreviewLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                // Top-Left LIVE RENDER Badge
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    exportState.isExporting -> liveDotColor
                                                    exportState.isComplete -> UskoSuccess
                                                    else -> UskoCyan
                                                }
                                            )
                                    )
                                    Text(
                                        text = strings.livePreviewLabel,
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            // Frame Index Footer inside Thumbnail Card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(UskoBgElevated)
                                    .padding(vertical = 5.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format(
                                        strings.frameCounterFormat,
                                        exportState.currentFrameIndex,
                                        exportState.totalFrames
                                    ),
                                    color = UskoCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("export_frame_counter_text")
                                )
                            }
                        }
                    }

                    // USKO Studio Logo Progress Fill + Status
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(UskoBgApp)
                                .border(1.dp, UskoBorderStrong, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_usko_studio_badge_1796504433938),
                                contentDescription = "USKO Studio Export Progress",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.22f + exportState.progress * 0.78f)
                            )
                            // Bottom-to-top translucent cyan progress overlay
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(exportState.progress.coerceIn(0f, 1f))
                                    .background(UskoCyan.copy(alpha = 0.24f))
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${(exportState.progress * 100f).roundToInt()}%",
                                    color = UskoCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("export_percent_text")
                                )
                            }
                        }

                        Text(
                            text = exportState.statusText,
                            color = if (exportState.isComplete) UskoSuccess else UskoTextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Interactive Scrubbable Progress Bar (Scrub before start; live progress during export)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = exportState.progress.coerceIn(0f, 1f),
                        onValueChange = { if (!exportState.isExporting) onScrubProgress(it) },
                        enabled = !exportState.isExporting,
                        colors = SliderDefaults.colors(
                            thumbColor = UskoCyan,
                            activeTrackColor = UskoCyan,
                            inactiveTrackColor = UskoBgElevated,
                            disabledThumbColor = UskoCyan,
                            disabledActiveTrackColor = UskoCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_progress_slider")
                    )
                }

                if (exportState.errorMessage != null) {
                    Text(
                        text = exportState.errorMessage,
                        color = UskoDanger,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // Primary Action Button: Start Export or Cancel
                if (exportState.isExporting) {
                    OutlinedButton(
                        onClick = onCancelExport,
                        border = BorderStroke(1.dp, UskoDanger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoDanger),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_cancel_button")
                    ) {
                        Text(strings.cancelExportBtn, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(containerColor = UskoCyan, contentColor = UskoNavy),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_start_button")
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.startExportBtn, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }

                // Secondary Actions: Share MP4 & Save PNG
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onShareVideo,
                        enabled = exportState.exportedVideoUri != null && !exportState.isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UskoBlue,
                            contentColor = Color.White,
                            disabledContainerColor = UskoBgElevated,
                            disabledContentColor = UskoTextSecondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_share_mp4_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shareVideoBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = onSavePng,
                        enabled = !exportState.isExporting,
                        border = BorderStroke(1.dp, UskoBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = UskoTextPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_save_png_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.savePngBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
