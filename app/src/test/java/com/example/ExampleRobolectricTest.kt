package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppStorage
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
  fun testAppNameString() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("FitBreath", appName)
  }

  @Test
  fun testAppStoragePersistence() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = AppStorage(context)
    storage.resetAll()

    assertEquals(0, storage.totalBreathSeconds)
    assertEquals(0, storage.totalGymSetsDone)
    assertTrue(storage.soundEnabled)
    assertTrue(storage.vibrationEnabled)

    storage.totalBreathSeconds = 120
    storage.totalGymSetsDone = 8
    storage.soundEnabled = false
    storage.vibrationEnabled = false

    assertEquals(120, storage.totalBreathSeconds)
    assertEquals(8, storage.totalGymSetsDone)
    assertEquals(false, storage.soundEnabled)
    assertEquals(false, storage.vibrationEnabled)
  }

  @Test
  fun testWebAssetIndexHtmlExists() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val inputStream = context.assets.open("index.html")
    val content = inputStream.bufferedReader().use { it.readText() }
    assertTrue("index.html should contain FitBreath", content.contains("FitBreath"))
    assertTrue("index.html should contain Web Audio API oscillator", content.contains("createOscillator"))
    assertTrue("index.html should contain localStorage", content.contains("localStorage"))
  }
}
