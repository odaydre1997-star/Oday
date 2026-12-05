package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.i18n.AppLang
import com.example.i18n.stringsFor
import com.example.model.AspectRatioOption
import com.example.model.BeatPreset
import com.example.ui.components.ExportModal
import com.example.ui.theme.UskoEditTheme
import com.example.viewmodel.EditorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditorRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `state bindings split undo and scrub keep valid frame`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EditorViewModel(app)
        vm.setLanguage(AppLang.EN)
        vm.startBlankProject(AspectRatioOption.RATIO_9_16)

        assertTrue(vm.uiState.value.projectStarted)
        assertNotNull(vm.uiState.value.activeStageBitmap)
        assertEquals(5.0f, vm.uiState.value.totalDurationSec, 0.01f)

        // Two-way state bindings: filters, audio, text, speed
        vm.updateFilters { it.copy(brightness = 128f, contrast = 115f) }
        vm.setBeatPreset(BeatPreset.CINEMATIC)
        vm.setAudioVolume(0.65f)
        vm.setPlaybackSpeed(1.5f)
        vm.addTextLayer("Hello USKO")

        val s = vm.uiState.value
        assertEquals(128f, s.filters.brightness, 0.01f)
        assertEquals(115f, s.filters.contrast, 0.01f)
        assertEquals(0.65f, s.audio.volume, 0.01f)
        assertEquals(1.5f, s.playbackSpeed, 0.01f)
        assertEquals(1, s.textLayers.size)

        // Scrub to middle and split clip -> 2 clips preserving total duration
        vm.seekTo(2.5f, fromUserScrub = true)
        assertNotNull(vm.uiState.value.activeStageBitmap)
        vm.splitClipAtPlayhead()
        assertEquals(2, vm.uiState.value.clips.size)
        assertEquals(5.0f, vm.uiState.value.totalDurationSec, 0.05f)

        // Undo restores 1 clip
        vm.undo()
        assertEquals(1, vm.uiState.value.clips.size)
    }

    @Test
    fun `export modal displays live preview thumbnail and frame counter`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EditorViewModel(app)
        vm.setLanguage(AppLang.EN)
        vm.startBlankProject(AspectRatioOption.RATIO_16_9)
        vm.addTextLayer("Live Frame Test")
        vm.openExportModal()

        val initialExport = vm.uiState.value.exportState
        assertTrue(initialExport.isOpen)
        assertNotNull(initialExport.currentPreviewFrame)
        assertTrue(initialExport.totalFrames >= 24)

        vm.scrubExportPreview(0.5f)
        val scrubbed = vm.uiState.value.exportState
        assertNotNull(scrubbed.currentPreviewFrame)
        assertEquals(0.5f, scrubbed.progress, 0.02f)

        composeRule.setContent {
            val state = vm.uiState.value
            UskoEditTheme {
                ExportModal(
                    exportState = state.exportState,
                    aspectRatio = state.aspectRatio,
                    quality = state.quality,
                    strings = stringsFor(state.lang),
                    onClose = {},
                    onStartExport = {},
                    onCancelExport = {},
                    onScrubProgress = {},
                    onShareVideo = {},
                    onSavePng = {}
                )
            }
        }

        composeRule.onNodeWithTag("export_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("export_live_thumbnail_box").assertIsDisplayed()
        composeRule.onNodeWithTag("export_frame_counter_text").assertIsDisplayed()
    }
}
