package cz.movapp.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieCompositionFactory
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowMediaPlayer
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
abstract class PagePreview(private val profile: String) : PageScreenshots() {
    override val output = File("build/screenshots/$profile")

    init {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(180000, 1) }
    }

    override fun waitForFrame() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))

    override fun capture(window: View): Bitmap {
        // The finish animation starts on a blank frame. Capture it halfway through.
        val animation = window.findViewById<View>(R.id.image) as? LottieAnimationView
        if (animation != null) {
            val composition = LottieCompositionFactory.fromRawResSync(window.context, R.raw.congratulation)
            animation.setComposition(checkNotNull(composition.value))
            animation.pauseAnimation()
            animation.progress = 0.5f
        }
        waitForFrame()
        return Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also {
            window.draw(Canvas(it))
        }
    }
}

@Config(sdk = [34], qualifiers = "en-rUS-w360dp-h720dp-port-xhdpi")
class EnglishPagePreviewTest : PagePreview("en-360x720")

@Config(sdk = [34], qualifiers = "uk-rUA-w320dp-h568dp-port-xhdpi")
class UkrainianPagePreviewTest : PagePreview("uk-320x568")
