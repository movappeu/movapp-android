package cz.movapp.app

import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.view.captureToBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 26)
class PageScreenshotTest : PageScreenshots() {
    override val output = File(ApplicationProvider.getApplicationContext<App>().cacheDir, "page-screenshots")

    override fun waitForFrame() = Thread.sleep(100)

    override fun capture(window: View) = window.captureToBitmap().get(30, TimeUnit.SECONDS)
}
