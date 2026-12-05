package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.util.DeviceProfileDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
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
    fun `phone profile stays in smartphone mode by default`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).setSystemFeature(
            android.content.pm.PackageManager.FEATURE_TOUCHSCREEN,
            true,
        )
        val uiMask = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        assertFalse(uiMask == Configuration.UI_MODE_TYPE_TELEVISION)
        val profile = DeviceProfileDetector.detect(context)
        assertFalse(profile.isTv)
    }

    @Test
    fun `manual tv mode toggle switches between tv and phone modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tvProfile = DeviceProfileDetector.setTvModeEnabled(context, true)
        assertTrue(tvProfile.isTv)
        assertTrue(DeviceProfileDetector.detect(context).isTv)

        val phoneProfile = DeviceProfileDetector.setTvModeEnabled(context, false)
        assertFalse(phoneProfile.isTv)
        assertFalse(DeviceProfileDetector.detect(context).isTv)
    }
}
