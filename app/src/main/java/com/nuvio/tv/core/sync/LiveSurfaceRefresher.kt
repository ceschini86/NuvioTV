package com.nuvio.tv.core.sync

// Fork: refresh the surfaces the TV otherwise reads only when the process starts.
//
// Upstream pulls the addon list, the collections and the home rows at startup, and refreshes addon
// manifests at most every 6 hours. A change made on the server or in the panel (a new home row, a
// new catalog in an addon manifest, a reordered addon) only showed after closing the app. The
// activity pull (on resume, on returning home, every 15 minutes) now also calls this refresher,
// which keeps its own, longer intervals so the extra requests stay rare.

import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal class LiveSurfaceRefresher(
    private val pullAddons: suspend () -> Unit,
    private val pullCollections: suspend () -> Unit,
    private val pullHomeRows: suspend () -> Unit,
    private val addonUrls: suspend () -> List<String>,
    private val refreshManifest: suspend (url: String) -> Unit,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val surfaceIntervalMs: Long = SURFACE_INTERVAL_MS,
    private val manifestIntervalMs: Long = MANIFEST_INTERVAL_MS
) {
    // The startup pull just read everything, so the first refresh waits a full interval.
    private var surfacesAt = clock()
    private var manifestsAt = clock()

    /** Pulls what is due. Returns the parts it ran, for logs and tests. */
    suspend fun refreshIfDue(reason: String): Set<Part> {
        val now = clock()
        val due = buildSet {
            if (now - surfacesAt >= surfaceIntervalMs) add(Part.SURFACES)
            if (now - manifestsAt >= manifestIntervalMs) add(Part.MANIFESTS)
        }
        if (due.isEmpty()) return due
        // Recorded before the requests, so a slow or failing server does not trigger a pull on
        // every resume: the next try waits a full interval.
        if (Part.SURFACES in due) surfacesAt = now
        if (Part.MANIFESTS in due) manifestsAt = now
        Log.d(TAG, "Live refresh reason=$reason parts=$due")
        coroutineScope {
            if (Part.SURFACES in due) {
                // The addon list first: the home rows and collections can point at a new addon.
                runCatching { pullAddons() }.onFailure { Log.w(TAG, "Live addons pull failed", it) }
                listOf(
                    async { runCatching { pullCollections() }.onFailure { Log.w(TAG, "Live collections pull failed", it) } },
                    async { runCatching { pullHomeRows() }.onFailure { Log.w(TAG, "Live home rows pull failed", it) } }
                ).awaitAll()
            }
            if (Part.MANIFESTS in due) {
                val urls = runCatching { addonUrls() }.getOrDefault(emptyList())
                urls.map { url ->
                    async { runCatching { refreshManifest(url) }.onFailure { Log.w(TAG, "Live manifest refresh failed url=$url", it) } }
                }.awaitAll()
            }
        }
        return due
    }

    enum class Part { SURFACES, MANIFESTS }

    companion object {
        private const val TAG = "LiveSurfaceRefresher"
        const val SURFACE_INTERVAL_MS = 10 * 60_000L
        const val MANIFEST_INTERVAL_MS = 30 * 60_000L
    }
}
