// TODO: Validate
package com.streamchanneler.app.ui.guide

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

// TODO: Validate
fun formatSlotTime(time: Long): String =
    SimpleDateFormat("h:mma", Locale.getDefault()).format(Date(time))

// TODO: Validate
fun formatVideoDuration(duration: Double): String {
    val wholeSeconds = duration.toLong()
    val hours = wholeSeconds / 3600
    val minutes = (wholeSeconds % 3600) / 60
    val seconds = wholeSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

// TODO: Validate
/** Return an API air date, such as 2024-05-01T00:00:00, as a short date in this device's format. */
fun formatAirDate(airDate: String): String {
    // The website writes dates with JavaScript's toLocaleDateString, which is this format with the whole year, such as
    // 5/1/2024 instead of 5/1/24.
    val shortDatePatternWithWholeYear = DateTimeFormatterBuilder
        .getLocalizedDateTimePattern(FormatStyle.SHORT, null, IsoChronology.INSTANCE, Locale.getDefault())
        .replace(Regex("y+"), "y")
    // Only the date part is read, so the date is not moved a day by this device's time zone.
    return LocalDate.parse(airDate.take(10)).format(DateTimeFormatter.ofPattern(shortDatePatternWithWholeYear))
}
