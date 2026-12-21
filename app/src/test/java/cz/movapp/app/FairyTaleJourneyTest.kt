package cz.movapp.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.MotionEvent
import android.os.SystemClock
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import cz.movapp.app.data.FairyTalesDatasource
import cz.movapp.app.data.Language
import cz.movapp.app.data.Column
import cz.movapp.app.data.FairyTale
import cz.movapp.app.data.TimeData
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class FairyTaleJourneyTest : MainActivityTest() {
    private fun MainActivity.openStory(): Intent {
        binding.bottomNavigation.selectedItemId = R.id.nav_children
        firstRow(R.id.recycler_view_children)
        findViewById<ViewPager2>(R.id.pager).setCurrentItem(2, false)
        val row = firstRow(R.id.recycler_view_children_fairy_tales)
        val title = row.findViewById<TextView>(R.id.fairy_tale_name_from).text.toString()
        row.performClick()
        awaitUi("story title") {
            findViewById<TextView>(R.id.fairy_tale_player_name_from)?.text?.toString() == title
        }
        return shadowOf(application).nextStartedService
    }

    @Test
    fun returningFromDictionarySelectsKidsAndRestoresStory() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val story = activity.openStory()
            activity.checkStoryRestoredAfterVisit(story, R.id.nav_dictionary, R.id.recycler_view_dictionary_sections)
        }
    }

    @Test
    fun returningFromSettingsSelectsKidsAndRestoresPlayingStory() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val story = activity.openStory()
            val service = Robolectric.buildService(MediaPlayerForegroundService::class.java, story).create()
            try {
                service.startCommand(0, 1)
                advance()
                activity.findViewById<View>(R.id.fairy_tale_play_button).performClick()
                advance(1200)
                assertTrue(activity.findViewById<SeekBar>(R.id.fairy_tale_player_seekbar).progress > 0)
                activity.checkStoryRestoredAfterVisit(story, R.id.nav_about, R.id.settings_native_language)
            } finally {
                service.destroy()
            }
        }
    }

    private fun MainActivity.checkStoryRestoredAfterVisit(story: Intent, tab: Int, content: Int) {
        val tabs = binding.bottomNavigation
        tabs.selectedItemId = tab
        awaitUi("destination visible") { findViewById<View>(content)?.isShown == true }
        assertEquals(tab, tabs.selectedItemId)
        tabs.selectedItemId = R.id.nav_children
        awaitUi("restored story") {
            findViewById<TextView>(R.id.fairy_tale_player_name_from)?.text?.toString() ==
                story.getStringExtra("toName")
        }
        assertEquals(R.id.nav_children, tabs.selectedItemId)
    }

    @Test
    fun timelineHandlesIntroGapsEndingAndLanguageOffsets() {
        val first = Column("first", 1f, 3f)
        val second = Column("second", 4f, 7f)
        val story = FairyTale(listOf(
            TimeData(first, first.copy(start = 2f), first),
            TimeData(second, second.copy(start = 5f), second)
        ))
        assertEquals(-1, story.positionAt(0f, Language.Czech))
        assertEquals(0, story.positionAt(1f, Language.Czech))
        assertEquals(0, story.positionAt(3f, Language.Czech))
        assertEquals(-1, story.positionAt(3.5f, Language.Czech))
        assertEquals(1, story.positionAt(7f, Language.Czech))
        assertEquals(-1, story.positionAt(8f, Language.Czech))
        val current = story.positionAt(4.5f, Language.Czech)
        assertEquals(5f, story.timestampAt(current, Language.Ukrainian))
        assertEquals(0f, story.timestampAt(-1, Language.Czech))
        assertEquals(-1, FairyTale().positionAt(1f, Language.Czech))
    }

    @Test
    fun selectingAnotherStoryChangesBothTitlesAndAudio() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val first = activity.openStory()
            assertNotNull(activity.findViewById<ImageView>(R.id.fairy_tale_image).drawable)
            assertNull("Only one playback request", shadowOf(activity.application).nextStartedService)
            activity.onBackPressedDispatcher.onBackPressed()
            val list = R.id.recycler_view_children_fairy_tales
            activity.firstRow(list)
            val second = activity.findViewById<RecyclerView>(list).findViewHolderForAdapterPosition(1)!!.itemView
            val title = second.findViewById<TextView>(R.id.fairy_tale_name_from).text.toString()
            val translation = second.findViewById<TextView>(R.id.fairy_tale_name_to).text.toString()
            assertNotEquals(first.getStringExtra("toName"), title)
            second.performClick()
            awaitUi("second story") {
                activity.findViewById<TextView>(R.id.fairy_tale_player_name_from)?.text?.toString() == title
            }
            assertEquals(translation, activity.findViewById<TextView>(R.id.fairy_tale_player_name_to).text.toString())
            val latest = shadowOf(activity.application).allStartedServices.last()
            assertNotEquals(first.getStringExtra("fileName"), latest.getStringExtra("fileName"))
            assertEquals(title, latest.getStringExtra("toName"))
        }
    }

    private fun advance(ms: Long = 300) =
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    @Test
    fun notificationReturnsToPlayingStoryWithoutResettingPosition() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val request = activity.openStory()
            val service = Robolectric.buildService(MediaPlayerForegroundService::class.java, request).create()
            try {
                service.startCommand(0, 1)
                advance()
                val seek = activity.findViewById<SeekBar>(R.id.fairy_tale_player_seekbar)
                val play = activity.findViewById<View>(R.id.fairy_tale_play_button)
                play.performClick()
                advance(1200)
                assertTrue(seek.progress > 0)
                val down = SystemClock.uptimeMillis()
                for ((action, x) in listOf(
                    MotionEvent.ACTION_DOWN to 0.1f,
                    MotionEvent.ACTION_MOVE to 0.5f,
                    MotionEvent.ACTION_UP to 0.5f
                )) {
                    val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                        seek.width * x, seek.height / 2f, 0)
                    seek.dispatchTouchEvent(event)
                    event.recycle()
                }
                advance(500)
                assertTrue("Seek to the middle of the recording", seek.progress in 85000..95000)
                val position = seek.progress
                controller.pause().stop()
                val notification = shadowOf(service.get()).lastForegroundNotification
                val tap = shadowOf(notification.contentIntent).savedIntent
                assertEquals(MainActivity::class.java.name, tap.component!!.className)
                for (flag in listOf(Intent.FLAG_ACTIVITY_NEW_TASK, Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    Intent.FLAG_ACTIVITY_SINGLE_TOP)) {
                    assertTrue(tap.flags and flag != 0)
                }
                controller.restart().start().newIntent(tap).resume().visible()
                advance()
                assertSame(seek, activity.findViewById(R.id.fairy_tale_player_seekbar))
                assertTrue(seek.progress > position)
                play.performClick()
                advance()
                val paused = seek.progress
                advance(1000)
                assertEquals(paused, seek.progress)
                activity.onBackPressedDispatcher.onBackPressed()
                activity.firstRow(R.id.recycler_view_children_fairy_tales)
            } finally {
                service.destroy()
            }
        }
    }

    @Test
    fun seekAndSwitchNarrationAtTheSameLine() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val request = activity.openStory()
            val slug = request.getStringExtra("slug")!!
            val lines = FairyTalesDatasource(activity).getFairyTale(slug)!!.sections!!
            val to = activity.findViewById<RecyclerView>(R.id.recycler_view_children_fairy_tale_columns_to)
            val from = activity.findViewById<RecyclerView>(R.id.recycler_view_children_fairy_tale_columns_from)
            val seek = activity.findViewById<SeekBar>(R.id.fairy_tale_player_seekbar)
            val flag = activity.findViewById<View>(R.id.fairy_tale_flag)
            fun time(ms: Int) {
                val intent = Intent("MediaPlayerTime").putExtra("isPlaying", true)
                    .putExtra("current", ms).putExtra("duration", 180000)
                LocalBroadcastManager.getInstance(activity)
                    .sendBroadcastSync(intent)
                advance()
            }
            time(1000)
            activity.findViewById<View>(R.id.fairy_tale_back_button).performClick()
            assertEquals(0, seek.progress)
            time(179000)
            activity.findViewById<View>(R.id.fairy_tale_forward_button).performClick()
            assertEquals(180000, seek.progress)
            time(0)
            val text = activity.firstRow(to.id).findViewById<TextView>(R.id.fairy_tale_column_text)
            assertEquals(lines.first().cs.text, text.text.toString())
            text.performClick()
            assertEquals((lines.first().cs.start * 1000).toInt(), seek.progress)
            time(seek.progress + 100)
            val highlighted = activity.firstRow(to.id).findViewById<TextView>(R.id.fairy_tale_column_text)
            assertEquals(activity.getColor(R.color.playerReading), highlighted.currentTextColor)
            val manager = LocalBroadcastManager.getInstance(activity)
            lateinit var change: Intent
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) { change = intent }
            }
            manager.registerReceiver(receiver, IntentFilter("MediaPlayerOnlyLang"))
            flag.performClick()
            assertFalse(from.isShown)
            flag.performClick()
            assertFalse(to.isShown)
            assertTrue(from.isShown)
            advance()
            manager.unregisterReceiver(receiver)
            assertEquals("stories/$slug/uk.mp3", change.getStringExtra("fileName"))
            assertEquals((lines.first().uk.start * 1000).toInt(), change.getIntExtra("seekTo", -1))
            flag.performClick()
            assertTrue(to.isShown && from.isShown)
        }
    }
}
