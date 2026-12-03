package com.example.glasslauncher

import com.example.glasslauncher.ui.glass.TextFitHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFitTest {

    @Test
    fun `keeps desired font size when text already fits`() {
        val size = TextFitHelper.findFittingFontSizeSp(
            desiredSp = 14f,
            minSp = 9f,
            availableWidthPx = 120f,
            measureWidthAtSp = { sp -> sp * 6f } // 14*6 = 84 <= 120
        )
        assertEquals(14f, size, 0.01f)
    }

    @Test
    fun `shrinks font size smoothly until it fits available width`() {
        val size = TextFitHelper.findFittingFontSizeSp(
            desiredSp = 14f,
            minSp = 9f,
            availableWidthPx = 60f,
            measureWidthAtSp = { sp -> sp * 6f } // fits at 10sp (60px)
        )
        assertEquals(10f, size, 0.01f)
    }

    @Test
    fun `never shrinks below 9sp floor`() {
        val size = TextFitHelper.findFittingFontSizeSp(
            desiredSp = 14f,
            minSp = 9f,
            availableWidthPx = 10f,
            measureWidthAtSp = { sp -> sp * 6f }
        )
        assertTrue(size >= 9f)
        assertEquals(9f, size, 0.01f)
    }
}
