package cz.movapp.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.descendants
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieCompositionFactory
import org.junit.After
import org.junit.Assert.fail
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

    private val differences = mutableListOf<String>()

    override fun verifyScreenshot(name: String, bitmap: Bitmap) {
        val reference = File("src/test/screenshots/$profile/$name.png")
        val diff = File(output, "$name-diff.png")
        val expected = File(output, "$name-expected.png")
        diff.delete()
        expected.delete()
        val baseline = BitmapFactory.decodeFile(reference.path)
        if (baseline == null) {
            differences += "Missing or unreadable baseline: $reference"
            return
        }
        try {
            if (baseline.sameAs(bitmap)) return
            reference.copyTo(expected)
            if (baseline.width != bitmap.width || baseline.height != bitmap.height) {
                differences += "$name changed from ${baseline.width}x${baseline.height} to ${bitmap.width}x${bitmap.height}"
                return
            }

            // Mark changed pixels in magenta over a faded copy of the actual page.
            val width = bitmap.width
            val height = bitmap.height
            val before = IntArray(width * height)
            val after = IntArray(before.size)
            baseline.getPixels(before, 0, width, 0, 0, width, height)
            bitmap.getPixels(after, 0, width, 0, 0, width, height)
            var changed = 0
            for (i in after.indices) {
                if (before[i] != after[i]) {
                    after[i] = Color.MAGENTA
                    changed++
                } else {
                    after[i] = Color.argb(64, Color.red(after[i]), Color.green(after[i]), Color.blue(after[i]))
                }
            }
            if (changed == 0) return
            val overlay = Bitmap.createBitmap(after, width, height, Bitmap.Config.ARGB_8888)
            try {
                diff.outputStream().use { check(overlay.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally {
                overlay.recycle()
            }
            differences += "$name changed $changed pixels (see $diff)"
        } finally {
            baseline.recycle()
        }
    }

    // Finish the journey so that one mismatch does not hide later changes.
    @After
    fun reportVisualChanges() {
        if (differences.isNotEmpty()) fail(differences.joinToString("\n", "Visual changes in $profile\n"))
    }

    init {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(180000, 1) }
    }

    override fun waitForFrame() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))

    override fun capture(window: View): Bitmap {
        // The letter and example buttons draw the same vector at different sizes.
        // Keep their raster caches independent of the order in which the tabs loaded.
        (window as ViewGroup).descendants.filterIsInstance<ImageView>().forEach {
            if (it.id == R.id.image_play_sound_alphabet_example || it.id == R.id.image_latter_play_sound) {
                it.drawable?.mutate()
            }
        }
        // The build number is the Git commit count.
        window.findViewById<TextView>(R.id.text_about_version)?.apply {
            text = context.getString(R.string.about_version, "1.7.4-debug", 10)
        }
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
