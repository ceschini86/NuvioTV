package com.nuvio.tv.ui.screens.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.nuvio.tv.data.local.SubtitleLanguageOption
import java.util.Locale
import java.util.MissingResourceException

// Fork: the player's subtitle button shows the language of the subtitle on screen.

private val iso2Languages: Set<String> by lazy { Locale.getISOLanguages().filter { it.length == 2 }.toSet() }

private val iso3ToIso2: Map<String, String> by lazy {
    iso2Languages.mapNotNull { code ->
        try {
            Locale.forLanguageTag(code).isO3Language.takeIf { it.isNotBlank() }?.let { it to code }
        } catch (_: MissingResourceException) {
            null
        }
    }.toMap()
}

/** Two-letter label ("PT", "EN") without the region, or null when the language is unknown. */
internal fun subtitleLanguageLabel(language: String?): String? {
    if (language.isNullOrBlank()) return null
    val primary = PlayerSubtitleUtils.normalizeLanguageCode(language).substringBefore('-')
    val code = if (primary in iso2Languages) primary else iso3ToIso2[primary]
    return code?.uppercase(Locale.ROOT)
}

/** A track without a language code may still carry the language in its name ("Portuguese"). */
private fun TrackInfo.languageLabel(): String? =
    subtitleLanguageLabel(language)
        ?: subtitleLanguageLabel(name.takeIf { it.trim().length > 3 }) // "HI" means hearing impaired, not Hindi

/** What the subtitle button shows. [label] is null when the language is unknown. */
internal data class SubtitleButtonState(val isOn: Boolean, val label: String?)

/** [translatedTo] is the language AI translates to, or null when the subtitle shows as it came. */
internal fun PlayerUiState.subtitleButtonState(translatedTo: String?): SubtitleButtonState {
    val addon = selectedAddonSubtitle
    val track = if (serverSubtitleTracks.isNotEmpty()) {
        serverSubtitleTracks.firstOrNull { it.isSelected }
    } else {
        subtitleTracks.getOrNull(selectedSubtitleTrackIndex)
    }
    if (addon == null && track == null) return SubtitleButtonState(isOn = false, label = null)
    val label = subtitleLanguageLabel(translatedTo)
        ?: if (addon != null) subtitleLanguageLabel(addon.lang) else track?.languageLabel()
    return SubtitleButtonState(isOn = true, label = label)
}

internal fun PlayerRuntimeController.subtitleButtonState(state: PlayerUiState): SubtitleButtonState {
    val translating = state.aiSubtitleTranslationActive && isAiTranslationOn()
    return state.subtitleButtonState(translatedTo = if (translating) subtitleAiTargetLanguageCode() else null)
}

/** The code behind [resolveSubtitleAiTargetLanguageName]. */
private fun PlayerRuntimeController.subtitleAiTargetLanguageCode(): String {
    val code = currentPlayerSettingsForReport.subtitleStyle.preferredLanguage
    val followsDevice = code.isBlank() || code.equals("none", ignoreCase = true) ||
        code.equals(SubtitleLanguageOption.DEVICE, ignoreCase = true)
    return if (followsDevice) Locale.getDefault().language else code
}

/** The language inside the player's text badge, read aloud as "[description], [label]". */
@Composable
internal fun SubtitleLanguageBadge(label: String, description: String) {
    PlayerControlTextBadge(
        text = label,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "$description, $label" }
    )
}
