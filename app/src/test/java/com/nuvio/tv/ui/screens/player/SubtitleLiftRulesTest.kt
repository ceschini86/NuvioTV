package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleLiftRulesTest {

    @Test
    fun `overlay preview uses the configured bottom offset instead of lifting`() {
        val lift = computeSubtitleLiftPx(
            previewConfiguredPosition = true,
            controlsVisible = true,
            controlsClearancePx = 180f,
            fallbackControlsLiftPx = 130f,
            skipVisible = true,
            skipClearancePx = 90f,
            postPlayVisible = true,
            postPlayClearancePx = 120f,
            seekVisible = true,
            seekClearancePx = 70f,
        )

        assertEquals(0f, lift)
    }

    @Test
    fun `controls lift uses the measured clearance when controls are actually visible`() {
        val lift = computeSubtitleLiftPx(
            previewConfiguredPosition = false,
            controlsVisible = true,
            controlsClearancePx = 180f,
            fallbackControlsLiftPx = 130f,
            skipVisible = false,
            skipClearancePx = 90f,
            postPlayVisible = false,
            postPlayClearancePx = 120f,
            seekVisible = false,
            seekClearancePx = 70f,
        )

        assertEquals(180f, lift)
    }

    @Test
    fun `hidden controls do not lift just because showControls stayed true`() {
        val lift = computeSubtitleLiftPx(
            previewConfiguredPosition = false,
            controlsVisible = false,
            controlsClearancePx = 180f,
            fallbackControlsLiftPx = 130f,
            skipVisible = false,
            skipClearancePx = 0f,
            postPlayVisible = false,
            postPlayClearancePx = 0f,
            seekVisible = false,
            seekClearancePx = 0f,
        )

        assertEquals(0f, lift)
    }

    @Test
    fun `the tallest visible bottom overlay wins`() {
        val lift = computeSubtitleLiftPx(
            previewConfiguredPosition = false,
            controlsVisible = false,
            controlsClearancePx = 180f,
            fallbackControlsLiftPx = 130f,
            skipVisible = true,
            skipClearancePx = 80f,
            postPlayVisible = true,
            postPlayClearancePx = 140f,
            seekVisible = true,
            seekClearancePx = 60f,
        )

        assertEquals(140f, lift)
    }

    @Test
    fun `lift rises right away even while a line is showing`() {
        assertEquals(
            SubtitleLiftDecision(200f, null),
            nextSubtitleLift(200f, 0f, cueVersion = 3, cueVisible = true, applyImmediately = false, pendingDropCueVersion = null, dropTimedOut = false)
        )
    }

    @Test
    fun `lift drops only after the shown line changes`() {
        val waiting = nextSubtitleLift(0f, 200f, cueVersion = 3, cueVisible = true, applyImmediately = false, pendingDropCueVersion = null, dropTimedOut = false)
        assertEquals(SubtitleLiftDecision(200f, 3L), waiting)
        assertEquals(waiting, nextSubtitleLift(0f, 200f, 3, true, false, waiting.pendingDropCueVersion, false))
        assertEquals(SubtitleLiftDecision(0f, null), nextSubtitleLift(0f, 200f, 4, true, false, waiting.pendingDropCueVersion, false))
    }

    @Test
    fun `lift drops right away with no line, when paused or previewing, or after the timeout`() {
        assertEquals(SubtitleLiftDecision(0f, null), nextSubtitleLift(0f, 200f, 3, cueVisible = false, applyImmediately = false, pendingDropCueVersion = null, dropTimedOut = false))
        assertEquals(SubtitleLiftDecision(0f, null), nextSubtitleLift(0f, 200f, 3, cueVisible = true, applyImmediately = true, pendingDropCueVersion = null, dropTimedOut = false))
        assertEquals(SubtitleLiftDecision(0f, null), nextSubtitleLift(0f, 200f, 3, cueVisible = true, applyImmediately = false, pendingDropCueVersion = 3L, dropTimedOut = true))
    }

    @Test
    fun `controls dismissal immediately releases subtitle lift during playback`() {
        assertTrue(
            shouldApplySubtitleLiftImmediately(
                isPlaying = true,
                previewConfiguredPosition = false,
                controlsVisible = false
            )
        )
        assertFalse(
            shouldApplySubtitleLiftImmediately(
                isPlaying = true,
                previewConfiguredPosition = false,
                controlsVisible = true
            )
        )
    }

    private val metrics = SubtitleTextMetrics(
        textSizePx = 40f,
        bold = false,
        scaleX = 1f,
        innerPaddingPx = 5f,
        wrapWidthPx = 1800f,
        centerXPx = 960f
    )

    @Test
    fun `block width uses the widest line plus padding and scale`() {
        val width = subtitleBlockWidthPx("short\na much longer line", metrics.copy(scaleX = 1.5f)) { it.length * 10f }
        assertEquals((180f + 10f) * 1.5f, width)
    }

    @Test
    fun `block width caps a wrapping line at the wrap width`() {
        assertEquals(1810f, subtitleBlockWidthPx("x".repeat(500), metrics) { it.length * 10f })
    }

    // Name, episode and badges lines: the badges line is the widest and the lowest.
    private val titleRows = listOf(
        SubtitleTitleRow(rightPx = 500f, clearancePx = 260f),
        SubtitleTitleRow(rightPx = 560f, clearancePx = 220f),
        SubtitleTitleRow(rightPx = 1200f, clearancePx = 180f)
    )

    private fun clearance(blockWidthPx: Float?, rows: List<SubtitleTitleRow> = titleRows) =
        subtitleControlsClearancePx(
            blockWidthPx = blockWidthPx,
            centerXPx = 960f,
            titleRows = rows,
            marginPx = 16f,
            fullClearancePx = 270f,
            progressBarClearancePx = 120f
        )

    @Test
    fun `subtitle rises only above the title lines under it`() {
        // Left edge at 960 - 600 / 2 - 16 = 644: only the badges line reaches under it.
        assertEquals(180f, clearance(600f))
        // Left edge at 960 - 800 / 2 - 16 = 544: the episode line reaches under it too.
        assertEquals(220f, clearance(800f))
        // Left edge at 960 - 1000 / 2 - 16 = 444: every line reaches under it.
        assertEquals(260f, clearance(1000f))
    }

    @Test
    fun `subtitle clear of every title line rises only above the progress bar`() {
        assertEquals(120f, clearance(600f, rows = titleRows.take(2)))
        assertEquals(120f, clearance(1800f, rows = emptyList()))
    }

    @Test
    fun `subtitle of unknown width clears the whole controls block`() {
        assertEquals(270f, clearance(null))
    }

    @Test
    fun `full clearance is used until the progress bar is measured`() {
        assertEquals(
            270f,
            subtitleControlsClearancePx(600f, 960f, titleRows, 16f, fullClearancePx = 270f, progressBarClearancePx = 0f)
        )
    }
}
