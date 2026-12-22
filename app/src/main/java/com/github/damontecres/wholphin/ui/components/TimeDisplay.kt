package com.github.damontecres.wholphin.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.ui.util.rememberInternetAvailable
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LauncherDate = DateTimeFormatter.ofPattern("EEEE d MMMM")

private val NoInternetColor = Color(0xFFFACC15)

// Keeps the texts readable over a bright backdrop
private val LauncherClockShadow = Shadow(color = Color.Black.copy(alpha = .7f), blurRadius = 12f)

/**
 * The time with the weekday and date below ("Martedì 22 dicembre"), for the pages Nigiro shows as the TV's Home. A
 * third line warns when the TV has no internet
 */
@Composable
fun LauncherClock(modifier: Modifier = Modifier) {
    val clock = LocalClock.current
    val timeString by clock.timeString
    val now by clock.now
    val internetAvailable by rememberInternetAvailable()
    val date = now.toLocalDate()
    val dateString =
        remember(date) {
            LauncherDate.withLocale(Locale.getDefault()).format(date).replaceFirstChar(Char::uppercaseChar)
        }
    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier,
    ) {
        Text(
            text = timeString,
            fontSize = 26.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            style = TextStyle(shadow = LauncherClockShadow),
        )
        Text(
            text = dateString,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = .85f),
            maxLines = 1,
            style = TextStyle(shadow = LauncherClockShadow),
        )
        if (!internetAvailable) {
            Text(
                text = stringResource(R.string.launcher_no_internet),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = NoInternetColor,
                maxLines = 1,
                style = TextStyle(shadow = LauncherClockShadow),
            )
        }
    }
}

/**
 * Displays the [LocalClock] in the upper right corner of the parent [androidx.compose.foundation.layout.Box]
 */
@Composable
fun BoxScope.TimeDisplay(modifier: Modifier = Modifier) {
    val timeString by LocalClock.current.timeString
    Text(
        text = timeString,
        fontSize = 18.sp,
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyLarge,
        modifier =
            modifier
                .align(Alignment.TopEnd)
                .padding(vertical = 16.dp, horizontal = 24.dp),
    )
}
