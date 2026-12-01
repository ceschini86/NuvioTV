package com.nuvio.tv.ui.screens.player.resolution

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled._4k
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Sd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.tv.material3.Icon
import com.nuvio.tv.ui.components.actionmenu.ActionMenuGroup
import com.nuvio.tv.ui.components.actionmenu.ActionMenuItem
import com.nuvio.tv.ui.components.actionmenu.ActionMenuTrailing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.DebridStreamResolution
import com.nuvio.tv.ui.screens.player.playerControlsBrightness
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * Fork: the player's resolution list, in the style of the option menus (ui/components/actionmenu).
 * A Dialog is its own window, so it takes the remote's focus and Back without the player's panel
 * bookkeeping.
 */
@Composable
internal fun ResolutionPickerDialog(
    options: List<ResolutionOption>,
    isLoading: Boolean,
    onResolutionSelected: (DebridStreamResolution) -> Unit,
    onDismiss: () -> Unit,
    brightness: Float = 1f
) {
    val focusRequesters = remember(options) { options.map { FocusRequester() } }
    val initialFocus = options.indexOfFirst { it.isCurrent }.coerceAtLeast(0)

    LaunchedEffect(focusRequesters) {
        focusRequesters.getOrNull(initialFocus)?.let { runCatching { it.requestFocus() } }
    }

    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(NuvioTheme.radii.xl)
        Column(
            modifier = Modifier
                .playerControlsBrightness(brightness)
                .width(400.dp)
                .clip(shape)
                .background(NuvioTheme.colors.BackgroundElevated, shape)
                .border(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border, shape)
                .padding(NuvioTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            val current = options.firstOrNull { it.isCurrent }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.HighQuality,
                    contentDescription = null,
                    tint = NuvioTheme.colors.TextPrimary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(NuvioTheme.spacing.md))
                Column {
                    Text(
                        text = stringResource(R.string.player_resolution_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = NuvioTheme.colors.TextPrimary
                    )
                    if (current != null) {
                        Text(
                            text = "${stringResource(R.string.player_resolution_current)}: ${current.resolution.displayLabel()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NuvioTheme.colors.TextSecondary
                        )
                    }
                }
            }

            val onlyCurrent = options.all { it.isCurrent }
            when {
                options.isEmpty() && isLoading -> LoadingLine(stringResource(R.string.player_resolution_loading))
                options.isEmpty() || (onlyCurrent && !isLoading) ->
                    StatusText(stringResource(R.string.player_resolution_none))
            }

            if (options.isNotEmpty()) {
                ActionMenuGroup {
                    options.forEachIndexed { index, option ->
                        ActionMenuItem(
                            label = option.resolution.displayLabel(),
                            icon = option.resolution.icon(),
                            supporting = if (option.isCurrent) {
                                stringResource(R.string.player_resolution_current)
                            } else {
                                pluralStringResource(R.plurals.player_resolution_count, option.count, option.count)
                            },
                            trailing = ActionMenuTrailing.Radio(option.isCurrent),
                            minHeight = 56.dp,
                            modifier = Modifier.focusRequester(focusRequesters[index]),
                            onClick = { if (option.isCurrent) onDismiss() else onResolutionSelected(option.resolution) }
                        )
                    }
                }
            }

            if (options.isNotEmpty() && isLoading) LoadingLine(stringResource(R.string.player_resolution_loading))
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = NuvioTheme.colors.TextSecondary
    )
}

@Composable
private fun LoadingLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = NuvioTheme.colors.TextSecondary
        )
        Spacer(modifier = Modifier.width(NuvioTheme.spacing.md))
        StatusText(text)
    }
}

private fun DebridStreamResolution.icon(): ImageVector = when {
    this == DebridStreamResolution.P2160 -> Icons.Filled._4k
    value >= 720 -> Icons.Filled.Hd
    value > 0 -> Icons.Filled.Sd
    else -> Icons.Filled.HighQuality
}

internal fun DebridStreamResolution.displayLabel(): String =
    if (this == DebridStreamResolution.P2160) "4K" else label

/**
 * Fork: the label on the player's resolution button. Every resolution in the list is progressive,
 * so the badge drops the "p" ("1080" in place of "1080p") and fits the width of an icon.
 */
internal fun DebridStreamResolution.badgeLabel(): String =
    if (this == DebridStreamResolution.P2160) "4K" else value.toString()

/**
 * Fork: the resolution button's content. The text sits in an outlined badge with the height,
 * minimum width and stroke of the neighbouring 28dp icons. Border and text take the colour the
 * control button gives its content, so both turn black on the white focus disc.
 */
@Composable
internal fun ControlButtonLabel(text: String) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .widthIn(min = 28.dp)
            .border(2.dp, LocalContentColor.current, RoundedCornerShape(4.dp))
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 11.sp,
                letterSpacing = (-0.2).sp,
                fontWeight = FontWeight.Bold,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}
