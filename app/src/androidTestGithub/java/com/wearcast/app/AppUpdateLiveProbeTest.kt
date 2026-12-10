package com.wearcast.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test

class AppUpdateLiveProbeTest {
    @Test fun readsTheOfficialStableReleaseWithoutInstallingAnything() {
        val arguments = InstrumentationRegistry.getArguments()
        assumeTrue(arguments.getString("liveUpdateCheck") == "manual")
        val repository = AppUpdateRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        val latest = repository.latest()
        val expected = requireNotNull(arguments.getString("expectedTag"))
        assertEquals(expected, latest.tag)
        assertEquals("WearCast-$expected.apk", latest.apkName)
        assertFalse(repository.canUseGithubInstaller())
    }
}
