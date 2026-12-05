package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.AppLang
import com.example.i18n.UskoStrings
import com.example.model.AspectRatioOption
import com.example.ui.theme.UskoBgApp
import com.example.ui.theme.UskoBgElevated
import com.example.ui.theme.UskoBgSurface
import com.example.ui.theme.UskoBlue
import com.example.ui.theme.UskoBorderSubtle
import com.example.ui.theme.UskoCyan
import com.example.ui.theme.UskoLightBlue
import com.example.ui.theme.UskoNavy
import com.example.ui.theme.UskoTextPrimary
import com.example.ui.theme.UskoTextSecondary

@Composable
fun LauncherScreen(
    lang: AppLang,
    strings: UskoStrings,
    onSelectLang: (AppLang) -> Unit,
    onPickMedia: () -> Unit,
    onStartBlank: (AspectRatioOption) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2463).copy(alpha = 0.42f), UskoBgApp),
                    radius = 1200f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with Studio Badge & Language Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_usko_studio_badge_1796504433938),
                            contentDescription = "USKO Edit Studio Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, UskoCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        )
                        Column {
                            Text(
                                text = "USKO Edit",
                                style = MaterialTheme.typography.titleLarge,
                                color = UskoTextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "STUDIO MOBILE",
                                style = MaterialTheme.typography.labelMedium,
                                color = UskoCyan,
                                letterSpacing = 1.4.sp
                            )
                        }
                    }

                    // Language Switcher Pills
                    Surface(
                        color = UskoBgSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, UskoBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppLang.entries.forEach { option ->
                                val selected = option == lang
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) UskoCyan else Color.Transparent)
                                        .clickable { onSelectLang(option) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("lang_chip_${option.code}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.label,
                                        color = if (selected) UskoNavy else UskoTextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Hero Heading
                Text(
                    text = strings.launcherHeading,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = UskoTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.launcherSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UskoTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Big Dashed "+ New Project" Media Import Card
                val dashStroke = Stroke(
                    width = 4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    UskoCyan.copy(alpha = 0.14f),
                                    UskoBlue.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .drawBehind {
                            drawRoundRect(
                                color = UskoCyan.copy(alpha = 0.55f),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                                style = dashStroke
                            )
                        }
                        .clickable { onPickMedia() }
                        .padding(horizontal = 20.dp, vertical = 28.dp)
                        .testTag("new_project_media_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(UskoCyan, UskoBlue))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = strings.startImportTitle,
                                tint = UskoNavy,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = strings.startImportTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = UskoLightBlue,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.startImportSub,
                            style = MaterialTheme.typography.labelMedium,
                            color = UskoTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = strings.orBlankLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = UskoTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Blank Aspect Ratio Cards (2x2 Grid)
                val ratios = AspectRatioOption.entries
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (row in ratios.chunked(2)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { ratio ->
                                val icon = when (ratio) {
                                    AspectRatioOption.RATIO_9_16 -> Icons.Rounded.CropPortrait
                                    AspectRatioOption.RATIO_4_5 -> Icons.Rounded.Rectangle
                                    AspectRatioOption.RATIO_1_1 -> Icons.Rounded.CropSquare
                                    AspectRatioOption.RATIO_16_9 -> Icons.Rounded.Crop169
                                }
                                Surface(
                                    onClick = { onStartBlank(ratio) },
                                    color = UskoBgSurface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, UskoBorderSubtle),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("blank_ratio_${ratio.label.replace(":", "_")}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(UskoBgElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = ratio.label,
                                                tint = UskoCyan,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = ratio.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = UskoTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = ratio.subtitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontSize = 11.sp,
                                                color = UskoTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
