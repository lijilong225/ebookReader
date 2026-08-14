package com.novelreader.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.novelreader.data.TapLayout
import com.novelreader.ui.theme.ReaderBackground
import com.novelreader.ui.theme.brightnessOf
import com.novelreader.ui.theme.deriveTextColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderLogicTest {

    @Test
    fun `third layout maps left to prev`() {
        assertEquals(TapAction.PREV_PAGE, tapAction(TapLayout.THIRD, 50f, 300f))
        assertEquals(TapAction.PREV_PAGE, tapAction(TapLayout.THIRD, 99f, 300f))
    }

    @Test
    fun `third layout maps middle to toggle`() {
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(TapLayout.THIRD, 100f, 300f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(TapLayout.THIRD, 199f, 300f))
    }

    @Test
    fun `third layout maps right to next`() {
        assertEquals(TapAction.NEXT_PAGE, tapAction(TapLayout.THIRD, 201f, 300f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(TapLayout.THIRD, 299f, 300f))
    }

    @Test
    fun `quarter layout maps edges to pages`() {
        assertEquals(TapAction.PREV_PAGE, tapAction(TapLayout.QUARTER, 74f, 300f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(TapLayout.QUARTER, 226f, 300f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(TapLayout.QUARTER, 100f, 300f))
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(TapLayout.QUARTER, 200f, 300f))
    }

    @Test
    fun `sides layout maps half to prev next`() {
        assertEquals(TapAction.PREV_PAGE, tapAction(TapLayout.SIDES, 0f, 300f))
        assertEquals(TapAction.PREV_PAGE, tapAction(TapLayout.SIDES, 149f, 300f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(TapLayout.SIDES, 150f, 300f))
        assertEquals(TapAction.NEXT_PAGE, tapAction(TapLayout.SIDES, 299f, 300f))
    }

    @Test
    fun `zero width falls back to toggle`() {
        assertEquals(TapAction.TOGGLE_CONTROLS, tapAction(TapLayout.THIRD, 10f, 0f))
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
