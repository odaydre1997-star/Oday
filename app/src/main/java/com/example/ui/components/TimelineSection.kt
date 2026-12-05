package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.UskoStrings
import com.example.model.AudioConfig
import com.example.model.BeatPreset
import com.example.model.ClipType
import com.example.model.MediaClip
import com.example.model.TextLayer
import com.example.ui.theme.UskoBgApp
import com.example.ui.theme.UskoBgElevated
import com.example.ui.theme.UskoBgSurface
import com.example.ui.theme.UskoBorderStrong
import com.example.ui.theme.UskoBorderSubtle
import com.example.ui.theme.UskoCyan
import com.example.ui.theme.UskoTextMuted
import com.example.ui.theme.UskoTextPrimary
import com.example.ui.theme.UskoTextSecondary
import com.example.ui.theme.UskoTrackAudioEnd
import com.example.ui.theme.UskoTrackAudioStart
import com.example.ui.theme.UskoTrackTextEnd
import com.example.ui.theme.UskoTrackTextStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val DP_PER_SEC = 56f

@Composable
fun TimelineSection(
    currentTimeSec: Float,
    totalDurationSec: Float,
    isPlaying: Boolean,
    clips: List<MediaClip>,
    selectedClipId: String?,
    textLayers: List<TextLayer>,
    selectedTextId: String?,
    audio: AudioConfig,
    strings: UskoStrings,
    onSeek: (Float) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectText: (String) -> Unit,
    onAddTextClicked: () -> Unit,
    onAudioTrackClicked: () -> Unit,
    onAddMediaClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val pxPerSec = with(density) { DP_PER_SEC.dp.toPx() }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    // Sync scroll position when playback advances or external seek happens
    LaunchedEffect(currentTimeSec, isPlaying) {
        if (!scrollState.isScrollInProgress) {
            val targetPx = (currentTimeSec * pxPerSec).roundToInt().coerceIn(0, scrollState.maxValue)
            if (kotlin.math.abs(scrollState.value - targetPx) > 2) {
                isProgrammaticScroll = true
                scrollState.scrollTo(targetPx)
                isProgrammaticScroll = false
            }
        }
    }

    // Listen to manual user scroll gestures -> pause & update playhead time cleanly
    LaunchedEffect(scrollState, pxPerSec, totalDurationSec) {
        snapshotFlow { scrollState.value to scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (scrollPx, scrolling) ->
                if (scrolling && !isProgrammaticScroll) {
                    val time = (scrollPx / pxPerSec).coerceIn(0f, totalDurationSec)
                    onSeek(time)
                }
            }
    }

    Surface(
        color = UskoBgSurface,
        border = BorderStroke(1.dp, UskoBorderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .testTag("timeline_container")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Dynamic padding equal to half the visible viewport keeps 00:00 centered under the needle
            val halfWidthDp = maxWidth / 2
            val contentWidthDp = (totalDurationSec.coerceAtLeast(1f) * DP_PER_SEC).dp

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                Spacer(modifier = Modifier.width(halfWidthDp))

                Column(
                    modifier = Modifier
                        .width(contentWidthDp + 84.dp)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // 1. Time Ruler
                    Box(
                        modifier = Modifier
                            .width(contentWidthDp)
                            .height(20.dp)
                    ) {
                        val totalTicks = ceil(totalDurationSec).toInt().coerceAtLeast(1)
                        for (sec in 0..totalTicks) {
                            val xDp = (sec * DP_PER_SEC).dp
                            Row(
                                modifier = Modifier.offset(x = xDp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(if (sec % 2 == 0) 10.dp else 6.dp)
                                        .background(if (sec % 2 == 0) UskoTextSecondary else UskoTextMuted)
                                )
                                if (sec % 2 == 0) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = formatMinSec(sec.toFloat()),
                                        color = UskoTextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    // 2. Text Track (Purple Pills)
                    Box(
                        modifier = Modifier
                            .width(contentWidthDp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(UskoBgApp.copy(alpha = 0.6f))
                            .clickable { onAddTextClicked() }
                            .testTag("timeline_text_track")
                    ) {
                        if (textLayers.isEmpty()) {
                            Text(
                                text = strings.emptyTextTrackHint,
                                color = UskoTextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 10.dp)
                            )
                        } else {
                            textLayers.forEach { layer ->
                                val xDp = (layer.startSec * DP_PER_SEC).dp
                                val wDp = ((layer.endSec - layer.startSec).coerceAtLeast(0.4f) * DP_PER_SEC).dp
                                val selected = layer.id == selectedTextId
                                Box(
                                    modifier = Modifier
                                        .offset(x = xDp)
                                        .width(wDp)
                                        .fillMaxHeight()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            Brush.horizontalGradient(listOf(UskoTrackTextStart, UskoTrackTextEnd))
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 0.dp,
                                            color = if (selected) Color.White else Color.Transparent,
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                        .clickable { onSelectText(layer.id) }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = layer.text.ifBlank { "Text" },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 3. Audio Track (Magenta Pill)
                    val hasAudio = audio.uri != null || audio.beatPreset != BeatPreset.NONE
                    Box(
                        modifier = Modifier
                            .width(contentWidthDp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(UskoBgApp.copy(alpha = 0.6f))
                            .clickable { onAudioTrackClicked() }
                            .testTag("timeline_audio_track")
                    ) {
                        if (!hasAudio) {
                            Text(
                                text = strings.emptyAudioTrackHint,
                                color = UskoTextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 10.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(UskoTrackAudioStart, UskoTrackAudioEnd))
                                    )
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = strings.toolAudio,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = audio.title.ifBlank { audio.beatPreset.label },
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 4. Video / Photo Filmstrip Track + Add Clip Button
                    Row(
                        modifier = Modifier.height(64.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        clips.forEach { clip ->
                            val clipW = (clip.durationSec * DP_PER_SEC).coerceAtLeast(48f).dp
                            val isSelected = clip.id == selectedClipId
                            Box(
                                modifier = Modifier
                                    .width(clipW)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (clip.type == ClipType.BLANK) clip.bgColor else UskoBgElevated)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) UskoCyan else UskoBorderStrong,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectClip(clip.id) }
                                    .testTag("timeline_clip_${clip.id}")
                            ) {
                                if (clip.thumbnails.isNotEmpty()) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        val repeatCount = (clipW.value / 48f).toInt().coerceIn(1, 10)
                                        for (idx in 0 until repeatCount) {
                                            val thumb = clip.thumbnails[idx % clip.thumbnails.size]
                                            Image(
                                                bitmap = thumb.asImageBitmap(),
                                                contentDescription = clip.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                                // Duration pill badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${String.format("%.1f", clip.durationSec)}s",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Add Clip Button at end of track
                        Surface(
                            onClick = onAddMediaClicked,
                            color = UskoBgElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, UskoCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(width = 52.dp, height = 56.dp)
                                .testTag("timeline_add_media_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.addMediaBtn,
                                    tint = UskoCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(halfWidthDp))
            }

            // Fixed Centered Playhead Needle + Cyan Dot (Never leaves viewport)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(UskoCyan)
                        .border(2.dp, Color.White, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .weight(1f)
                        .background(Color.White)
                )
            }
        }
    }
}

fun formatMinSec(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return "%02d:%02d".format(mins, secs)
}
