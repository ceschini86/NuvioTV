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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.DMSansFamily
import com.nuvio.tv.ui.theme.OpenSansFamily

// Fork: the text box shared by the player's subtitle and resolution buttons.

/** The app's font families stop at Bold, so the badge loads the Black weight itself. */
@OptIn(ExperimentalTextApi::class)
private fun blackFamily(fontRes: Int) = FontFamily(
    Font(
        resId = fontRes,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Black.weight))
    )
)

private val interBlack = blackFamily(R.font.inter_variable)
private val dmSansBlack = blackFamily(R.font.dm_sans_variable)
private val openSansBlack = blackFamily(R.font.opensans_variable) // its axis ends at 800

private fun FontFamily?.blackVariant(): FontFamily = when (this) {
    DMSansFamily -> dmSansBlack
    OpenSansFamily -> openSansBlack
    else -> interBlack
}

/**
 * Solid box in the control's content colour with [text] inside. The box is white with black text,
 * and the colours swap on the white focus disc. "1080" is about 41dp wide, inside the 48dp disc.
 */
@Composable
internal fun PlayerControlTextBadge(text: String, modifier: Modifier = Modifier) {
    val boxColor = LocalContentColor.current
    val baseStyle = MaterialTheme.typography.labelSmall
    Box(
        modifier = modifier
            .height(22.dp)
            .widthIn(min = 28.dp)
            .background(boxColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (boxColor.luminance() > 0.5f) Color.Black else Color.White,
            style = baseStyle.copy(
                fontFamily = baseStyle.fontFamily.blackVariant(),
                fontSize = 14.sp,
                lineHeight = 14.sp,
                letterSpacing = (-0.3).sp,
                fontWeight = FontWeight.Black,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}
