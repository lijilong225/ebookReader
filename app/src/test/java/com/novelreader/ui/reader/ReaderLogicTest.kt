package com.novelreader.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.novelreader.data.TapGridAction
import com.novelreader.data.TapGridConfig
import com.novelreader.ui.theme.ReaderBackground
import com.novelreader.ui.theme.brightnessOf
import com.novelreader.ui.theme.deriveTextColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderLogicTest {

    private val defaultConfig = TapGridConfig()

    @Test
    fun `default config maps left column to prev`() {
        assertEquals(TapAction.PREV_PAGE, tapAction(defaultConfig, 10f, 10f, 300f, 600f))
        assertEquals(TapAction.PREV_PAGE, tapAction(defaultConfig, 99f, 300f, 300f, 600f))
        assertEquals(TapAction.PREV_PAGE, tapAction(defaultConfig, 50f, 599f, 300f, 600f))
    }

    @Test
    fun `default config maps middle column to toggle`() {
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(defaultConfig, 100f, 10f, 300f, 600f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(defaultConfig, 199f, 10f, 300f, 600f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(defaultConfig, 150f, 300f, 300f, 600f))
    }

    @Test
    fun `default config maps right column to next`() {
        assertEquals(TapAction.NEXT_PAGE, tapAction(defaultConfig, 201f, 10f, 300f, 600f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(defaultConfig, 299f, 10f, 300f, 600f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(defaultConfig, 250f, 500f, 300f, 600f))
    }

    @Test
    fun `custom cell action applies only to that cell`() {
        val config = TapGridConfig().withAction(2, 2, TapGridAction.PREV_PAGE)
        assertEquals(TapAction.PREV_PAGE, tapAction(config, 280f, 580f, 300f, 600f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(config, 280f, 10f, 300f, 600f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(config, 150f, 580f, 300f, 600f))
    }

    @Test
    fun `zero width or height falls back to toggle`() {
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(defaultConfig, 10f, 10f, 0f, 600f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(defaultConfig, 10f, 10f, 300f, 0f))
    }

    @Test
    fun `out of range tap clamps to edge cell`() {
        assertEquals(TapAction.PREV_PAGE, tapAction(defaultConfig, -50f, -50f, 300f, 600f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(defaultConfig, 500f, 800f, 300f, 600f))
    }

    @Test
    fun `tap grid config default has nine actions`() {
        assertEquals(9, defaultConfig.actions.size)
        assertEquals(TapGridAction.PREV_PAGE, defaultConfig.actionAt(0, 0))
        assertEquals(TapGridAction.TOGGLE_CONTROLS, defaultConfig.actionAt(1, 1))
        assertEquals(TapGridAction.NEXT_PAGE, defaultConfig.actionAt(2, 2))
    }

    @Test
    fun `withAction keeps other cells unchanged`() {
        val config = defaultConfig.withAction(0, 1, TapGridAction.NEXT_PAGE)
        assertEquals(TapGridAction.NEXT_PAGE, config.actionAt(0, 1))
        assertEquals(TapGridAction.PREV_PAGE, config.actionAt(0, 0))
        assertEquals(TapGridAction.NEXT_PAGE, config.actionAt(0, 2))
    }

    @Test
    fun `tap grid serialization round trips`() {
        val original = TapGridConfig().withAction(2, 0, TapGridAction.TOGGLE_CONTROLS)
        val restored = TapGridConfig.fromSerialized(original.toSerialized())
        assertEquals(original, restored)
    }

    @Test
    fun `invalid serialization falls back to default`() {
        assertEquals(TapGridConfig(), TapGridConfig.fromSerialized(""))
        assertEquals(TapGridConfig(), TapGridConfig.fromSerialized("PPPP"))
        assertEquals(TapGridConfig(), TapGridConfig.fromSerialized("PPXMMMMMMMM"))
    }

    @Test
    fun `default serialization is explicit`() {
        assertEquals("PMNPMNPMN", TapGridConfig().toSerialized())
    }

    @Test
    fun `txt progress at first chapter start`() {
        val p = computeTxtProgress(0, 10, 0, 20)
        assertEquals(0f, p.percent, 0.0001f)
        assertEquals("第 1 / 共 10 章", p.label)
    }

    @Test
    fun `txt progress mid chapter`() {
        val p = computeTxtProgress(4, 10, 10, 20)
        assertEquals(0.45f, p.percent, 0.0001f)
    }

    @Test
    fun `txt progress at last chapter end`() {
        val p = computeTxtProgress(9, 10, 20, 20)
        assertEquals(1f, p.percent, 0.0001f)
    }

    @Test
    fun `txt progress zero chapters`() {
        val p = computeTxtProgress(0, 0, 0, 0)
        assertEquals(0f, p.percent, 0.0001f)
    }

    @Test
    fun `pdf progress first page`() {
        val p = computePdfProgress(0, 100)
        assertEquals(0.01f, p.percent, 0.0001f)
        assertEquals("第 1 / 总 100 页", p.label)
    }

    @Test
    fun `pdf progress last page`() {
        val p = computePdfProgress(99, 100)
        assertEquals(1f, p.percent, 0.0001f)
    }

    @Test
    fun `pdf progress zero pages`() {
        val p = computePdfProgress(0, 0)
        assertEquals(0f, p.percent, 0.0001f)
    }

    @Test
    fun `derive text color for light background`() {
        val scheme = com.novelreader.ui.theme.PresetBackgrounds.getValue(ReaderBackground.BEIGE)
        assertEquals(0xFF212121.toInt(), deriveTextColor(scheme.background).toArgb())
    }

    @Test
    fun `derive text color for dark background`() {
        val scheme = com.novelreader.ui.theme.PresetBackgrounds.getValue(ReaderBackground.NIGHT)
        assertEquals(0xFFE0E0E0.toInt(), deriveTextColor(scheme.background).toArgb())
    }

    @Test
    fun `brightness of white is high`() {
        assertTrue(brightnessOf(Color.White) > 0.8f)
    }

    @Test
    fun `brightness of black is low`() {
        assertTrue(brightnessOf(Color.Black) < 0.2f)
    }

    @Test
    fun `reader background fromName falls back to beige`() {
        assertEquals(ReaderBackground.BEIGE, ReaderBackground.fromName("UNKNOWN"))
        assertEquals(ReaderBackground.GREEN, ReaderBackground.fromName("GREEN"))
    }
}
