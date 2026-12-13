package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PhotoProcessor
import com.example.model.ResolutionTier
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Clarity Studio", appName)
  }

  @Test
  fun `calculate target dimensions preserves aspect ratio across 2K to 12K`() {
    assertEquals(2048 to 1152, PhotoProcessor.calculateTargetDimensions(1600, 900, ResolutionTier.RES_2K))
    assertEquals(4096 to 2304, PhotoProcessor.calculateTargetDimensions(1600, 900, ResolutionTier.RES_4K))
    assertEquals(7680 to 4320, PhotoProcessor.calculateTargetDimensions(1600, 900, ResolutionTier.RES_8K))
    assertEquals(12288 to 6912, PhotoProcessor.calculateTargetDimensions(1600, 900, ResolutionTier.RES_12K))

    // Portrait photo keeps longest edge on height
    assertEquals(9216 to 12288, PhotoProcessor.calculateTargetDimensions(3000, 4000, ResolutionTier.RES_12K))
  }
}
