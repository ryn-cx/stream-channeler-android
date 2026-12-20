// TODO: Validate
package com.streamchanneler.app.screenautomation

// TODO: Validate
class ScreenshotButton(
    val buttonText: String,
    val keyCodesToPress: List<Int>? = null,
    val textRegion: ScreenRegion? = null,
) : PlayerButton
