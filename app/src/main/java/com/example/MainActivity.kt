package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.i18n.stringsFor
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.LauncherScreen
import com.example.ui.theme.UskoEditTheme
import com.example.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: EditorViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val strings = stringsFor(state.lang)
            val context = LocalContext.current

            var mediaPickForNewProject by remember { mutableStateOf(false) }

            val multiMediaPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickMultipleVisualMedia(10)
            ) { uris: List<Uri> ->
                if (uris.isNotEmpty()) {
                    if (mediaPickForNewProject || !state.projectStarted) {
                        viewModel.startProjectWithMedia(uris)
                    } else {
                        viewModel.addMediaUris(uris)
                    }
                }
            }

            val overlayPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri: Uri? ->
                uri?.let { viewModel.addImageOverlay(it) }
            }

            val audioPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                uri?.let { viewModel.setAudioUri(it) }
            }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted: Boolean ->
                if (granted) {
                    viewModel.toggleVoiceRecording()
                } else {
                    viewModel.onMicPermissionDenied()
                }
            }

            fun launchShare(uri: Uri, mimeType: String) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, strings.shareVideoBtn))
            }

            val layoutDirection = if (state.lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            UskoEditTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    if (!state.projectStarted) {
                        LauncherScreen(
                            lang = state.lang,
                            strings = strings,
                            onSelectLang = { viewModel.setLanguage(it) },
                            onPickMedia = {
                                mediaPickForNewProject = true
                                multiMediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onStartBlank = { ratio -> viewModel.startBlankProject(ratio) }
                        )
                    } else {
                        EditorScreen(
                            state = state,
                            strings = strings,
                            viewModel = viewModel,
                            onPickMedia = {
                                mediaPickForNewProject = false
                                multiMediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onPickOverlayImage = {
                                overlayPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickAudio = { audioPicker.launch("audio/*") },
                            onToggleVoiceWithPermission = {
                                if (state.isRecordingVoice) {
                                    viewModel.toggleVoiceRecording()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.toggleVoiceRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onShareExportedVideo = {
                                state.exportState.exportedVideoUri?.let { uri ->
                                    launchShare(uri, "video/mp4")
                                }
                            },
                            onSavePng = {
                                viewModel.savePngSnapshot { uri ->
                                    launchShare(uri, "image/png")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
