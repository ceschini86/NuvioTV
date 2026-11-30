package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.domain.model.WatchProgress

internal fun resolveNextToWatchLatestProgress(
    latestProgress: WatchProgress?,
    progressEntries: Collection<WatchProgress>,
    isResumable: (WatchProgress) -> Boolean
): WatchProgress? {
    val resumeOverride = progressEntries
        .filter(isResumable)
        .maxWithOrNull(
            compareByDescending<WatchProgress> { it.lastWatched }
                .thenByDescending { it.season ?: 0 }
                .thenByDescending { it.episode ?: 0 }
        )
    // fork: a half-watched episode wins only when it is at least as recent as the latest
    // completed one, the rule Continue Watching uses to pick resume over next up. Before, any
    // half-watched episode won, so a card showing S3E8 opened details on an older S3E5.
    val latestCompletedAt = progressEntries
        .filter { !isResumable(it) && it.isCompleted() }
        .maxOfOrNull { it.lastWatched }
    val anchorAt = listOfNotNull(latestProgress?.lastWatched, latestCompletedAt).maxOrNull()
    return when {
        resumeOverride != null && (anchorAt == null || resumeOverride.lastWatched >= anchorAt) -> resumeOverride
        else -> latestProgress
    }
}
