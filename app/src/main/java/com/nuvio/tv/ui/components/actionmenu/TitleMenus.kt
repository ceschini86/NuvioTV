package com.nuvio.tv.ui.components.actionmenu

// Fork: the option menus of a title, drawn with the ActionMenu pieces. The upstream dialogs
// (PosterOptionsDialog, HomePosterOptionsDialog, PosterListPickerDialog,
// ContinueWatchingOptionsDialog) call these through short `// fork` hooks.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.LibraryListTab
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.isSeriesLikeType
import com.nuvio.tv.domain.model.localizedMembershipTitle
import com.nuvio.tv.ui.components.LocalPlaybackAvailability
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.canStream
import com.nuvio.tv.ui.components.formatRemainingTime
import com.nuvio.tv.ui.screens.home.ContinueWatchingItem
import com.nuvio.tv.ui.screens.home.canMarkWatched
import com.nuvio.tv.ui.theme.NuvioTheme

/** Year, kind and rating of a title, for the header of its menus. */
@Composable
fun titleMenuMeta(target: MetaPreview): String? {
    val kind = stringResource(if (isSeriesLikeType(target.apiType)) R.string.type_series else R.string.type_movie)
    val year = target.releaseInfo?.trim()?.take(4)?.takeIf { it.all(Char::isDigit) } ?: target.releaseInfo
    val rating = target.imdbRating?.takeIf { it > 0f }?.let { stringResource(R.string.fork_menu_rating, it) }
    return actionMenuMeta(year, kind, rating)
}

/** The long press menu of a poster: details, library or lists, watched. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TitleOptionsMenu(
    target: MetaPreview,
    isInLibrary: Boolean,
    isLibraryPending: Boolean,
    showManageLists: Boolean,
    isWatched: Boolean,
    isWatchedPending: Boolean,
    onDismiss: () -> Unit,
    onDetails: () -> Unit,
    onToggleLibrary: () -> Unit,
    onToggleWatched: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstFocus.requestFocus() }

    NuvioDialog(onDismiss = onDismiss, title = "", width = 520.dp) {
        ActionMenuHeader(
            title = target.name,
            posterUrl = target.poster ?: target.rawPosterUrl,
            meta = titleMenuMeta(target),
            supporting = target.genres.take(3).joinToString(" · ").ifBlank { null }
        )
        ActionMenuGroup {
            ActionMenuItem(
                label = stringResource(R.string.cw_action_go_to_details),
                icon = Icons.Filled.Info,
                onClick = onDetails,
                modifier = Modifier.focusRequester(firstFocus)
            )
            ActionMenuItem(
                label = when {
                    showManageLists -> stringResource(R.string.library_manage_lists)
                    isInLibrary -> stringResource(R.string.hero_remove_from_library)
                    else -> stringResource(R.string.hero_add_to_library)
                },
                icon = when {
                    showManageLists -> Icons.AutoMirrored.Filled.PlaylistAdd
                    isInLibrary -> Icons.Filled.BookmarkRemove
                    else -> Icons.Filled.BookmarkAdd
                },
                onClick = onToggleLibrary,
                enabled = !isLibraryPending,
                trailing = when {
                    isLibraryPending -> ActionMenuTrailing.Pending
                    showManageLists -> ActionMenuTrailing.None
                    else -> ActionMenuTrailing.None
                }
            )
            ActionMenuItem(
                label = stringResource(if (isWatched) R.string.hero_mark_unwatched else R.string.hero_mark_watched),
                icon = if (isWatched) Icons.Filled.RemoveDone else Icons.Outlined.CheckCircle,
                onClick = onToggleWatched,
                enabled = !isWatchedPending,
                trailing = if (isWatchedPending) ActionMenuTrailing.Pending else ActionMenuTrailing.None
            )
        }
    }
}

/**
 * The list picker. Tabs that share a `selectionGroup` (the watch statuses of Simkl and Ryot) are a
 * single choice and come first, under "Status". The other tabs are a multiple choice under "Lists".
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TitleListPickerMenu(
    title: String,
    posterUrl: String?,
    tabs: List<LibraryListTab>,
    membership: Map<String, Boolean>,
    isPending: Boolean,
    error: String?,
    onToggle: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstFocus.requestFocus() }
    val statusTabs = tabs.filter { it.selectionGroup != null }
    val listTabs = tabs.filter { it.selectionGroup == null }
    val firstKey = (statusTabs + listTabs).firstOrNull()?.key

    NuvioDialog(
        onDismiss = onDismiss,
        title = "",
        width = 540.dp
    ) {
        ActionMenuHeader(
            title = title,
            posterUrl = posterUrl,
            meta = stringResource(R.string.detail_lists_subtitle)
        )
        if (!error.isNullOrBlank()) {
            Text(text = error, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFB6B6))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (statusTabs.isNotEmpty()) {
                ActionMenuSectionLabel(stringResource(R.string.fork_menu_section_status))
                statusTabs.forEach { tab ->
                    ActionMenuItem(
                        label = tab.localizedMembershipTitle(),
                        icon = null,
                        onClick = { onToggle(tab.key) },
                        enabled = !isPending,
                        trailing = ActionMenuTrailing.Radio(membership[tab.key] == true),
                        minHeight = 46.dp,
                        modifier = if (tab.key == firstKey) Modifier.focusRequester(firstFocus) else Modifier
                    )
                }
            }
            if (listTabs.isNotEmpty()) {
                if (statusTabs.isNotEmpty()) ActionMenuSectionLabel(stringResource(R.string.fork_menu_section_lists))
                listTabs.forEach { tab ->
                    ActionMenuItem(
                        label = tab.localizedMembershipTitle(),
                        icon = null,
                        onClick = { onToggle(tab.key) },
                        enabled = !isPending,
                        trailing = ActionMenuTrailing.Check(membership[tab.key] == true),
                        minHeight = 46.dp,
                        modifier = if (tab.key == firstKey) Modifier.focusRequester(firstFocus) else Modifier
                    )
                }
            }
        }
        ActionMenuDivider()
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Button(
                onClick = onSave,
                enabled = !isPending,
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundCard,
                    contentColor = NuvioTheme.colors.TextPrimary
                )
            ) {
                Text(stringResource(if (isPending) R.string.action_saving else R.string.action_save))
            }
        }
    }
}

/** The menu of a Continue Watching card, with the episode and the progress in the header. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ContinueWatchingMenu(
    item: ContinueWatchingItem,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onDetails: () -> Unit,
    onStartFromBeginning: () -> Unit,
    showPlayManually: Boolean,
    onPlayManually: () -> Unit,
    onMarkWatched: () -> Unit
) {
    val isPlayEnabled = LocalPlaybackAvailability.current.canStream(item)
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstFocus.requestFocus() }

    val strHoursMinLeft = stringResource(R.string.cw_hours_min_left)
    val strMinLeft = stringResource(R.string.cw_min_left)
    val strAlmostDone = stringResource(R.string.cw_almost_done)

    val title: String
    val art: String?
    val meta: String?
    val supporting: String?
    val progress: Float?
    when (item) {
        is ContinueWatchingItem.InProgress -> {
            val p = item.progress
            title = p.name
            art = item.episodeThumbnail ?: p.backdrop ?: p.poster
            val episode = if (p.season != null && p.episode != null) {
                stringResource(R.string.fork_menu_episode_label, p.season, p.episode)
            } else null
            meta = actionMenuMeta(episode, p.episodeTitle)
            val remaining = (p.duration - p.position).coerceAtLeast(0L)
            supporting = if (p.duration > 0L) formatRemainingTime(remaining, strHoursMinLeft, strMinLeft, strAlmostDone) else null
            progress = p.progressPercentage.takeIf { it > 0f }
        }
        is ContinueWatchingItem.NextUp -> {
            val n = item.info
            title = n.name
            art = n.thumbnail ?: n.backdrop ?: n.poster
            meta = actionMenuMeta(stringResource(R.string.fork_menu_next_episode, n.season, n.episode), n.episodeTitle)
            supporting = n.airDateLabel
            progress = null
        }
    }

    NuvioDialog(onDismiss = onDismiss, title = "", width = 560.dp) {
        ActionMenuHeader(
            title = title,
            posterUrl = art,
            meta = meta,
            supporting = supporting,
            progress = progress,
            landscape = true
        )
        ActionMenuGroup {
            ActionMenuItem(
                label = stringResource(R.string.cw_action_go_to_details),
                icon = Icons.Filled.Info,
                onClick = onDetails,
                modifier = Modifier.focusRequester(firstFocus)
            )
            if (item is ContinueWatchingItem.InProgress && isPlayEnabled) {
                ActionMenuItem(
                    label = stringResource(R.string.cw_action_start_from_beginning),
                    icon = Icons.Filled.Replay,
                    onClick = onStartFromBeginning
                )
            }
            if (showPlayManually && isPlayEnabled) {
                ActionMenuItem(
                    label = stringResource(R.string.play_manually),
                    icon = Icons.Filled.Tune,
                    onClick = onPlayManually,
                    trailing = ActionMenuTrailing.None
                )
            }
            if (item.canMarkWatched()) {
                ActionMenuItem(
                    label = stringResource(R.string.hero_mark_watched),
                    icon = Icons.Filled.CheckCircle,
                    onClick = onMarkWatched
                )
            }
            ActionMenuDivider()
            ActionMenuItem(
                label = stringResource(R.string.cw_action_remove),
                icon = Icons.Filled.DeleteOutline,
                onClick = onRemove,
                destructive = true
            )
        }
    }
}
