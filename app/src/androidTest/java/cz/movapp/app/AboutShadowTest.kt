package cz.movapp.app

import android.graphics.Color
import android.graphics.Rect
import android.view.View
import android.widget.LinearLayout
import androidx.cardview.widget.CardView
import androidx.core.view.children
import androidx.test.core.view.captureToBitmap
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 26)
class AboutShadowTest {
    @Test
    fun settingsCardCastsShadowIntoBothSideMargins() = withOnboardedActivity { scenario ->
        onView(withId(R.id.nav_about)).perform(click())
        onView(withId(R.id.native_language_choice)).check(matches(isDisplayed()))

        lateinit var root: View
        lateinit var card: CardView
        scenario.onActivity { activity ->
            root = activity.window.decorView
            val column = activity.findViewById<LinearLayout>(R.id.linearLayout)
            card = column.children.filterIsInstance<CardView>().first()
            card.requestRectangleOnScreen(Rect(0, 0, card.width, card.height), true)
        }
        // A black shadow is indistinguishable from the black night theme background.
        assumeTrue(root.context.getColor(R.color.surfaceColor) == Color.WHITE)
        val bounds = Rect()
        scenario.onActivity { assertTrue(card.getGlobalVisibleRect(bounds)) }
        val screen = root.captureToBitmap().get(10, TimeUnit.SECONDS)
        try {
            // Compare the strip just outside each edge with the plain background
            // farther away. Avoid matching exact shadow intensities across GPUs.
            val margin = (6 * root.resources.displayMetrics.density).toInt()
            for ((edge, direction) in listOf(bounds.left to -1, bounds.right - 1 to 1)) {
                val shaded = (bounds.centerY() until bounds.bottom).count { y ->
                    val near = screen.getPixel(edge + direction, y)
                    val far = screen.getPixel(edge + direction * margin, y)
                    Color.red(near) < Color.red(far)
                }
                assertTrue("No shadow outside card edge at x=$edge", shaded > 0)
            }
        } finally {
            screen.recycle()
        }
    }
}
