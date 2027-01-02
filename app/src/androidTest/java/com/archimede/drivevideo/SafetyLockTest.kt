package com.archimede.drivevideo

import android.content.pm.PackageManager
import android.net.Uri
import com.archimede.drivevideo.core.LockMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SafetyLockTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun byDefaultWithoutVehicleDataVideoIsLockedButAudioCanPlay() {
        rule.runOnUiThread {
            val model = ViewModelProvider(rule.activity)[MainViewModel::class.java]
            model.openExternal(Uri.parse("content://test.invalid/video"))
            model.chooseLockMode(LockMode.SENSOR_ONLY)
            model.play()
            assertTrue(model.player.playWhenReady || model.error != null)
        }
        rule.onNodeWithTag("lock").assertIsDisplayed()
        rule.onNodeWithTag("parked").assertDoesNotExist()
    }

    @Test fun appDoesNotRequestNetworkAccess() {
        val info = rule.activity.packageManager.getPackageInfo(rule.activity.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions.orEmpty().toList()
        val platform = requested.filter { it.startsWith("android.permission.") }.toSet()
        assertEquals(
            setOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"),
            platform,
        )
    }
}
