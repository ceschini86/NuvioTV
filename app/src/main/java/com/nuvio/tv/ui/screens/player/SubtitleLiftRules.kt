package com.nuvio.tv.ui.screens.player

import android.graphics.Typeface

/**
 * How far to lift unpositioned subtitles above the player's bottom UI.
 *
 * When the subtitle overlay or style panel is open, lift is disabled so the
 * configured bottom offset is shown and can be previewed while adjusting it.
 */
internal fun computeSubtitleLiftPx(
    previewConfiguredPosition: Boolean,
    controlsVisible: Boolean,
    controlsClearancePx: Float,
    fallbackControlsLiftPx: Float,
    skipVisible: Boolean,
    skipClearancePx: Float,
    postPlayVisible: Boolean,
    postPlayClearancePx: Float,
    seekVisible: Boolean,
    seekClearancePx: Float,
): Float {
    if (previewConfiguredPosition) return 0f
    return maxOf(
        if (controlsVisible) {
            controlsClearancePx.takeIf { it > 0f } ?: fallbackControlsLiftPx
        } else {
            0f
        },
        if (skipVisible) skipClearancePx else 0f,
        if (postPlayVisible) postPlayClearancePx else 0f,
        if (seekVisible) seekClearancePx else 0f,
    )
}

internal const val SUBTITLE_LIFT_DROP_TIMEOUT_MS = 3_000L

internal fun shouldApplySubtitleLiftImmediately(
    isPlaying: Boolean,
    previewConfiguredPosition: Boolean,
    controlsVisible: Boolean
): Boolean = !isPlaying || previewConfiguredPosition || !controlsVisible

internal data class SubtitleLiftDecision(
    val appliedLiftPx: Float,
    val pendingDropCueVersion: Long?
)

internal fun nextSubtitleLift(
    targetLiftPx: Float,
    appliedLiftPx: Float,
    cueVersion: Long,
    cueVisible: Boolean,
    applyImmediately: Boolean,
    pendingDropCueVersion: Long?,
    dropTimedOut: Boolean
): SubtitleLiftDecision {
    if (targetLiftPx >= appliedLiftPx || !cueVisible || applyImmediately || dropTimedOut) {
        return SubtitleLiftDecision(targetLiftPx, null)
    }
    if (pendingDropCueVersion == null) return SubtitleLiftDecision(appliedLiftPx, cueVersion)
    if (cueVersion != pendingDropCueVersion) return SubtitleLiftDecision(targetLiftPx, null)
    return SubtitleLiftDecision(appliedLiftPx, pendingDropCueVersion)
}

internal data class SubtitleTextMetrics(
    val textSizePx: Float,
    val bold: Boolean,
    val scaleX: Float,
    val innerPaddingPx: Float,
    val wrapWidthPx: Float,
    val centerXPx: Float,
    val typeface: Typeface? = null
)

internal fun SubtitleTextMetrics.forStyledRenderer(typeface: Typeface?): SubtitleTextMetrics {
    val paddingPx = styledSubtitlePaddingXPx(textSizePx)
    return copy(
        innerPaddingPx = paddingPx,
        wrapWidthPx = (wrapWidthPx + (innerPaddingPx - paddingPx) * 2f).coerceAtLeast(0f),
        typeface = typeface
    )
}

internal fun subtitleBlockWidthPx(
    text: String,
    metrics: SubtitleTextMetrics,
    measureLine: (String) -> Float
): Float {
    val widestLine = text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .maxOfOrNull(measureLine) ?: return 0f
    return (minOf(widestLine, metrics.wrapWidthPx) + metrics.innerPaddingPx * 2f) * metrics.scaleX
}

/**
 * One line of the controls' title block (name, episode, badges, year): its right edge, and the
 * lift that puts a subtitle above it.
 */
internal data class SubtitleTitleRow(
    val rightPx: Float,
    val clearancePx: Float
)

/**
 * The lift that keeps a subtitle off the controls. The progress bar spans the screen, so the
 * subtitle always clears it. Each title-block line starts at the left edge, so the subtitle also
 * clears every line that reaches past its left edge, and no others. A subtitle whose width is not
 * known yet clears the whole controls block.
 */
internal fun subtitleControlsClearancePx(
    blockWidthPx: Float?,
    centerXPx: Float,
    titleRows: Collection<SubtitleTitleRow>,
    marginPx: Float,
    fullClearancePx: Float,
    progressBarClearancePx: Float
): Float {
    if (blockWidthPx == null || fullClearancePx <= 0f || progressBarClearancePx <= 0f) return fullClearancePx
    val subtitleLeftPx = centerXPx - blockWidthPx / 2f - marginPx
    val rowsClearancePx = titleRows
        .filter { it.rightPx > subtitleLeftPx }
        .maxOfOrNull { it.clearancePx } ?: 0f
    return minOf(fullClearancePx, maxOf(progressBarClearancePx, rowsClearancePx))
}
