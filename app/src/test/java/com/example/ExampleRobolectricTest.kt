package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.DeviceProfileDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("GlobalFlix HD", appName)
    }

    @Test
    fun `device profile detector resolves memory info`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profile = DeviceProfileDetector.detect(context)
        assertTrue(profile.totalRamMb >= 0L)
    }
}
