package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.domain.model.Subtitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleLanguageBadgeTest {
    private fun track(language: String?, name: String = "Track") = TrackInfo(index = 0, name = name, language = language)
    private fun addon(lang: String) = Subtitle(id = "1", url = "u", lang = lang, addonName = "a", addonLogo = null)

    @Test
    fun `every Portuguese code reads PT`() {
        listOf("pt", "por", "pob", "pt-BR", "pt_br", "Portuguese (Brazil)").forEach {
            assertEquals(it, "PT", subtitleLanguageLabel(it))
        }
    }

    @Test
    fun `other languages use two letters`() {
        assertEquals("EN", subtitleLanguageLabel("eng"))
        assertEquals("EN", subtitleLanguageLabel("en-US"))
        assertEquals("ES", subtitleLanguageLabel("es-419"))
        assertEquals("FR", subtitleLanguageLabel("fre"))
        assertEquals("JA", subtitleLanguageLabel("jpn"))
    }

    @Test
    fun `unknown languages have no label`() {
        listOf(null, "", "und", "zxx", "Track 3").forEach { assertNull(it, subtitleLanguageLabel(it)) }
    }

    @Test
    fun `no selection is off`() {
        val state = PlayerUiState(subtitleTracks = listOf(track("en")))
        assertEquals(SubtitleButtonState(false, null), state.subtitleButtonState(null))
    }

    @Test
    fun `embedded track gives its language or the one in its name`() {
        val state = PlayerUiState(subtitleTracks = listOf(track("eng")), selectedSubtitleTrackIndex = 0)
        assertEquals(SubtitleButtonState(true, "EN"), state.subtitleButtonState(null))
        val named = state.copy(subtitleTracks = listOf(track(null, "Portuguese")))
        assertEquals("PT", named.subtitleButtonState(null).label)
        val hearingImpaired = state.copy(subtitleTracks = listOf(track(null, "HI")))
        assertEquals(SubtitleButtonState(true, null), hearingImpaired.subtitleButtonState(null))
    }

    @Test
    fun `addon subtitle and AI translation win over the track`() {
        val state = PlayerUiState(
            subtitleTracks = listOf(track("eng")),
            selectedSubtitleTrackIndex = 0,
            selectedAddonSubtitle = addon("spa")
        )
        assertEquals("ES", state.subtitleButtonState(null).label)
        assertEquals("PT", state.subtitleButtonState("pt-BR").label)
    }
}
