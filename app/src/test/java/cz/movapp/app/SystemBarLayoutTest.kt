package cz.movapp.app

import android.graphics.Canvas
import android.graphics.Insets
import android.graphics.Paint
import android.graphics.RectF
import android.view.WindowInsets
import cz.movapp.app.ui.SystemBarLayout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class SystemBarLayoutTest {
    @Test fun lightStatusBar() = checkInset()

    @Test
    @Config(qualifiers = "night")
    fun darkStatusBar() = checkInset()

    private fun checkInset() {
        val app = RuntimeEnvironment.getApplication()
        for (resource in listOf(R.layout.activity_main, R.layout.activity_on_boarding)) {
            app.resources.getLayout(resource).use { xml ->
                while (xml.next() != XmlPullParser.START_TAG) Unit
                assertEquals(SystemBarLayout::class.java.name, xml.name)
                val root = SystemBarLayout(app, xml)
                root.layout(0, 0, 400, 800)
                val rectangles = mutableListOf<RectF>()
                val canvas = object : Canvas() {
                    override fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
                        assertEquals(app.getColor(R.color.primaryColor), paint.color)
                        rectangles.add(RectF(left, top, right, bottom))
                    }
                }
                root.dispatchApplyWindowInsets(
                    WindowInsets.Builder()
                        .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, 48, 0, 0))
                        .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, 32))
                        .build()
                )
                assertEquals(32, root.paddingBottom)
                root.draw(canvas)
                assertEquals(listOf(RectF(0f, 0f, 400f, 48f)), rectangles)
            }
        }
    }
}
