package com.nuvio.tv.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.tv.material3.Text

/** Catalogs whose order is a ranking: the home addon's "Top 10 de hoje" rows. */
private val RANKED_CATALOG_IDS = setOf("top10_movie", "top10_series")

/** The rank numbers stop at 10; items past it show as plain cards. */
internal const val RANKED_ROW_MAX_RANK = 10

internal fun isRankedCatalog(catalogId: String?): Boolean = catalogId in RANKED_CATALOG_IDS

/** Width of the slot that holds the number, left of each card. */
internal fun rankSlotWidth(cardHeight: Dp): Dp = cardHeight * 0.62f

/** How far the card covers the right side of its number. */
internal fun rankCardOverlap(cardHeight: Dp): Dp = cardHeight * 0.12f

/** The part of the slot left uncovered: the distance from the item's start to the card's start. */
internal fun rankVisibleWidth(cardHeight: Dp): Dp = rankSlotWidth(cardHeight) - rankCardOverlap(cardHeight)

/**
 * The rank drawn as a tall numeral: a dark fill with a light outline, bottom-aligned with the card.
 * Two digits ("10") get a smaller font so they fit the same slot as one digit.
 */
@Composable
internal fun RankNumber(rank: Int, cardHeight: Dp, modifier: Modifier = Modifier) {
    val text = rank.toString()
    val density = LocalDensity.current
    val fontSize = with(density) { (cardHeight * if (text.length > 1) 0.78f else 1.05f).toSp() }
    val strokePx = with(density) { 2.5.dp.toPx() }
    val baseStyle = TextStyle(
        fontSize = fontSize,
        lineHeight = fontSize,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.End,
        letterSpacing = (-0.04f).em,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Bottom,
            trim = LineHeightStyle.Trim.Both
        )
    )
    Box(
        modifier = modifier
            .width(rankSlotWidth(cardHeight))
            .height(cardHeight),
        contentAlignment = Alignment.BottomEnd
    ) {
        // Fill: dark at the top, fading lighter towards the baseline, like the reference.
        Text(
            text = text,
            style = baseStyle.copy(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF141414), Color(0xFF3A3A3A))
                )
            ),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = text,
            style = baseStyle.copy(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFE6E6E6), Color(0xFF8C8C8C))
                ),
                drawStyle = Stroke(width = strokePx)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}
