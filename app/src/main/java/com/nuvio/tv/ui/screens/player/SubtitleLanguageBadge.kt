package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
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

/** Solid box in the control's content colour with the language inside, sized like the resolution badge. */
@Composable
internal fun SubtitleLanguageBadge(label: String, description: String) {
    val boxColor = LocalContentColor.current
    Box(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = "$description, $label" }
            .height(20.dp)
            .widthIn(min = 28.dp)
            .background(boxColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (boxColor.luminance() > 0.5f) Color.Black else Color.White,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.sp,
                fontWeight = FontWeight.Black,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}
