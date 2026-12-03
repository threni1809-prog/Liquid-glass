package com.example.glasslauncher

import com.example.glasslauncher.glass.GlassMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpringMathTest {

    @Test
    fun `knob grows 40 percent wide and 25 percent tall on press and turns clear`() {
        val idle = GlassMath.knobDimensions(100f, 50f, 0f)
        assertEquals(100f, idle.width, 0.01f)
        assertEquals(50f, idle.height, 0.01f)
        assertEquals(0.78f, GlassMath.knobOpaqueMix(0f), 0.001f)

        val pressed = GlassMath.knobDimensions(100f, 50f, 1f)
        assertEquals(140f, pressed.width, 0.01f)
        assertEquals(62.5f, pressed.height, 0.01f)
        assertEquals(0f, GlassMath.knobOpaqueMix(1f), 0.001f)
    }

    @Test
    fun `selector stretches horizontally with velocity and compresses vertically`() {
        val rest = GlassMath.selectorDimensions(100f, 40f, 0.35f, 0f)
        val fast = GlassMath.selectorDimensions(100f, 40f, 1.0f, 2200f)
        assertTrue(fast.width > rest.width)
        assertTrue(fast.height < rest.height)
    }

    @Test
    fun `drag squash and stretch preserves bounds`() {
        val idle = GlassMath.dragSquashStretch(0f, 0f)
        assertEquals(1f, idle.scaleX, 0.001f)
        assertEquals(1f, idle.scaleY, 0.001f)

        val horiz = GlassMath.dragSquashStretch(3500f, 0f)
        assertEquals(1.22f, horiz.scaleX, 0.001f)
        assertEquals(1f - 0.6f * 0.22f, horiz.scaleY, 0.001f)
    }

    @Test
    fun `dock always enforces minimum 2px blur and full pill corner`() {
        val p = GlassMath.dockParams(halfH = 42f, refraction = 0.6f, darkGlass = false)
        assertEquals(42f, p.corner, 0.01f)
        assertEquals(2f, p.minBlurPx, 0.01f)
        assertEquals(22f, p.bevel, 0.01f)
    }

    @Test
    fun `bend curve is monotonic from edge to interior`() {
        val atEdge = GlassMath.bendCurve(0f, 20f)
        val midBevel = GlassMath.bendCurve(-10f, 20f)
        val deepInside = GlassMath.bendCurve(-25f, 20f)
        assertEquals(1f, atEdge, 0.001f)
        assertTrue(midBevel in 0.05f..0.95f)
        assertEquals(0f, deepInside, 0.001f)
    }
}
