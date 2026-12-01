package com.nuvio.tv.ui.components.actionmenu

// Fork: shared look for the option menus (long press on a poster, Continue Watching, list picker).
// The upstream menus were plain text buttons. These pieces add a header with the artwork and
// rows with an icon, a state (check, spinner) and a tone for destructive actions.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.ui.theme.NuvioColors
import com.nuvio.tv.ui.theme.NuvioTheme

/** What a row shows at its end. */
sealed interface ActionMenuTrailing {
    data object None : ActionMenuTrailing
    data object Pending : ActionMenuTrailing
    /** A check box for a multiple choice, such as a list a title can be in. */
    data class Check(val checked: Boolean) : ActionMenuTrailing
    /** A radio button for a single choice, such as a watch status. */
    data class Radio(val selected: Boolean) : ActionMenuTrailing
}

/**
 * The top of a menu: the poster, the title, one line of facts and an optional progress bar.
 * [meta] is already joined, for example "2023 · Série · ★ 7.8".
 */
@Composable
fun ActionMenuHeader(
    title: String,
    posterUrl: String?,
    meta: String? = null,
    supporting: String? = null,
    progress: Float? = null,
    landscape: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val artShape = RoundedCornerShape(NuvioTheme.radii.md)
        if (!posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .then(if (landscape) Modifier.width(128.dp).aspectRatio(16f / 9f) else Modifier.width(64.dp).aspectRatio(2f / 3f))
                    .clip(artShape)
                    .background(NuvioTheme.colors.BackgroundCard, artShape)
            )
            Spacer(modifier = Modifier.width(NuvioTheme.spacing.lg))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = NuvioTheme.colors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.colors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (progress != null) {
                Spacer(modifier = Modifier.height(4.dp))
                ActionMenuProgressBar(progress)
            }
        }
    }
}

@Composable
private fun ActionMenuProgressBar(progress: Float) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(shape)
            .background(NuvioTheme.colors.Border, shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .background(NuvioTheme.colors.TextPrimary, shape)
        )
    }
}

/** A short caption above a group of rows, such as "Status" or "Listas". */
@Composable
fun ActionMenuSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = NuvioTheme.colors.TextTertiary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

/** A thin line between groups of rows. */
@Composable
fun ActionMenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .height(NuvioTheme.spacing.hairline)
            .background(NuvioTheme.colors.Border)
    )
}

/** The column of rows. Rows sit closer than the default spacing of the dialog. */
@Composable
fun ActionMenuGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

/**
 * One action. Focus fills the row and lights the icon, like the rows of the settings screens.
 * [destructive] paints the icon and the label in the error color.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ActionMenuItem(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    trailing: ActionMenuTrailing = ActionMenuTrailing.None,
    minHeight: Dp = 52.dp
) {
    var focused by remember { mutableStateOf(false) }
    val alpha = if (enabled) 1f else 0.4f
    val baseColor = if (destructive) NuvioColors.Error else NuvioTheme.colors.TextPrimary
    val iconColor = when {
        destructive -> NuvioColors.Error
        focused -> NuvioTheme.colors.TextPrimary
        else -> NuvioTheme.colors.TextSecondary
    }
    val shape = RoundedCornerShape(NuvioTheme.radii.lg)
    Card(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                role = when (trailing) {
                    is ActionMenuTrailing.Check -> Role.Checkbox
                    is ActionMenuTrailing.Radio -> Role.RadioButton
                    else -> Role.Button
                }
                when (trailing) {
                    is ActionMenuTrailing.Check -> stateDescription = if (trailing.checked) "on" else "off"
                    is ActionMenuTrailing.Radio -> stateDescription = if (trailing.selected) "selected" else "not selected"
                    else -> Unit
                }
            },
        colors = CardDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = NuvioTheme.colors.FocusBackground
        ),
        border = CardDefaults.border(
            border = Border.None,
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs, alpha = alpha),
                shape = shape
            )
        ),
        shape = CardDefaults.shape(shape),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 0.99f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor.copy(alpha = alpha),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (focused || trailing.isOn()) FontWeight.SemiBold else FontWeight.Normal,
                    color = baseColor.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!supporting.isNullOrBlank()) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary.copy(alpha = alpha),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ActionMenuTrailingContent(trailing, focused, alpha)
        }
    }
}

private fun ActionMenuTrailing.isOn(): Boolean = when (this) {
    is ActionMenuTrailing.Check -> checked
    is ActionMenuTrailing.Radio -> selected
    else -> false
}

@Composable
private fun ActionMenuTrailingContent(trailing: ActionMenuTrailing, focused: Boolean, alpha: Float) {
    val onColor = NuvioTheme.colors.TextPrimary.copy(alpha = alpha)
    val offColor = (if (focused) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextTertiary).copy(alpha = alpha)
    when (trailing) {
        ActionMenuTrailing.None -> Unit
        ActionMenuTrailing.Pending -> {
            Spacer(modifier = Modifier.width(12.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = onColor
            )
        }
        is ActionMenuTrailing.Check -> {
            Spacer(modifier = Modifier.width(12.dp))
            CheckBox(checked = trailing.checked, onColor = onColor, offColor = offColor)
        }
        is ActionMenuTrailing.Radio -> {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = if (trailing.selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (trailing.selected) onColor else offColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun CheckBox(checked: Boolean, onColor: Color, offColor: Color) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(shape)
            .background(if (checked) onColor else offColor.copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = NuvioTheme.colors.Background,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** Joins the facts of a title for the header: year, kind and rating, skipping the empty ones. */
fun actionMenuMeta(vararg parts: String?): String? =
    parts.filter { !it.isNullOrBlank() }.joinToString(" · ").ifBlank { null }
