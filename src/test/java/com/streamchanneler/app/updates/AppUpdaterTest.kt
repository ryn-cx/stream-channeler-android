// TODO: Validate
package com.streamchanneler.app.updates

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// TODO: Validate
class AppUpdaterTest {
    // TODO: Validate
    @Test
    fun newerReleaseIsAnUpdate() {
        assertTrue(isNewerVersion("0.2.0", "0.1.0"))
        assertTrue(isNewerVersion("0.10.0", "0.9.0"))
        assertTrue(isNewerVersion("1.0.1", "1.0"))
    }

    // TODO: Validate
    @Test
    fun sameOrOlderReleaseIsNotAnUpdate() {
        assertFalse(isNewerVersion("0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("0.9.0", "0.10.0"))
        assertFalse(isNewerVersion("1.0", "1.0.0"))
    }
}
