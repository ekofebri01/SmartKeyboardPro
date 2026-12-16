package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], packageName = "com.smartkeyboardpro")
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Smart Keyboard Pro", appName)
  }

  @Test
  fun `selectBestApkAsset prioritizes non-debug release apk`() {
    val assets = org.json.JSONArray().apply {
      put(org.json.JSONObject().apply {
        put("name", "SmartKeyboardPro-debug.apk")
        put("browser_download_url", "https://example.com/debug.apk")
        put("size", 9000000L)
      })
      put(org.json.JSONObject().apply {
        put("name", "SmartKeyboardPro-v1.5.1-release.apk")
        put("browser_download_url", "https://example.com/release.apk")
        put("size", 12000000L)
      })
    }

    val selected = com.example.update.GitHubUpdateManager.selectBestApkAsset(assets, "1.5.1")
    assertEquals("SmartKeyboardPro-v1.5.1-release.apk", selected?.fileName)
    assertEquals("https://example.com/release.apk", selected?.downloadUrl)
  }
}
