package com.nuvio.tv.core.sync

import com.nuvio.tv.core.sync.LiveSurfaceRefresher.Part
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveSurfaceRefresherTest {
    private var now = 0L
    private val calls = mutableListOf<String>()

    private fun refresher(failSurfaces: Boolean = false) = LiveSurfaceRefresher(
        pullAddons = { calls += "addons"; if (failSurfaces) error("offline") },
        pullCollections = { calls += "collections" },
        pullHomeRows = { calls += "home" },
        addonUrls = { listOf("https://a", "https://b") },
        refreshManifest = { url -> calls += "manifest:$url" },
        clock = { now },
        surfaceIntervalMs = 10,
        manifestIntervalMs = 30
    )

    @Test
    fun `nothing runs right after startup`() = runTest {
        val r = refresher()
        now = 9
        assertEquals(emptySet<Part>(), r.refreshIfDue("foreground"))
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `surfaces refresh every interval and manifests on their longer one`() = runTest {
        val r = refresher()
        now = 10
        assertEquals(setOf(Part.SURFACES), r.refreshIfDue("foreground"))
        assertEquals(listOf("addons", "collections", "home"), calls.take(1) + calls.drop(1).sorted())

        calls.clear(); now = 15
        assertEquals(emptySet<Part>(), r.refreshIfDue("navigation"))

        now = 30
        assertEquals(setOf(Part.SURFACES, Part.MANIFESTS), r.refreshIfDue("periodic"))
        assertEquals(setOf("manifest:https://a", "manifest:https://b"), calls.filter { it.startsWith("manifest:") }.toSet())
    }

    @Test
    fun `a failed pull still waits a full interval before the next try`() = runTest {
        val r = refresher(failSurfaces = true)
        now = 10
        r.refreshIfDue("foreground")
        calls.clear(); now = 12
        assertEquals(emptySet<Part>(), r.refreshIfDue("foreground"))
        assertEquals(emptyList<String>(), calls)
    }
}
