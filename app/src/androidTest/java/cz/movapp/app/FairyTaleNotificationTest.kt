package cz.movapp.app

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.SeekBar
import android.widget.TextView
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.viewpager2.widget.ViewPager2
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 26)
class FairyTaleNotificationTest {
    private val ui = InstrumentationRegistry.getInstrumentation().uiAutomation

    private fun waitFor(description: String, condition: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 15000
        while (SystemClock.elapsedRealtime() < end) {
            if (condition()) return
            SystemClock.sleep(100)
        }
        error("Timed out waiting for $description")
    }

    private fun ActivityScenario<MainActivity>.waitForPlayer(condition: (MainActivity) -> Boolean) {
        waitFor("player state") {
            var ready = false
            onActivity { ready = condition(it) }
            ready
        }
    }

    @Test
    fun tapPlayingStoryFromHome() {
        val store = ApplicationProvider.getApplicationContext<App>().appModule.dataStore
        val done = stringPreferencesKey(OnBoardingStateKeys.ON_BOARDING_DONE.name)
        val pair = stringPreferencesKey(LanguageStateKeys.SELECTED_PAIR.name)
        val keys = listOf(done, pair)
        val previous = runBlocking { store.data.first() }
        runBlocking {
            store.edit { prefs ->
                prefs[done] = "true"
                prefs[pair] = store.gson.toJson(LanguagePair.UkToCs)
            }
        }
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                onView(withId(R.id.nav_children)).perform(click())
                scenario.waitForPlayer { it.findViewById<ViewPager2>(R.id.pager)?.adapter?.itemCount == 3 }
                scenario.onActivity { it.findViewById<ViewPager2>(R.id.pager).setCurrentItem(2, false) }
                scenario.waitForPlayer {
                    it.findViewById<RecyclerView>(R.id.recycler_view_children_fairy_tales)
                        ?.findViewHolderForAdapterPosition(0) != null
                }
                scenario.onActivity {
                    it.findViewById<RecyclerView>(R.id.recycler_view_children_fairy_tales)
                        .findViewHolderForAdapterPosition(0)!!.itemView.performClick()
                }
                val seekId = R.id.fairy_tale_player_seekbar
                val titleId = R.id.fairy_tale_player_name_from
                scenario.waitForPlayer { (it.findViewById<SeekBar>(seekId)?.max ?: 0) > 1000 }
                onView(withId(R.id.fairy_tale_play_button)).perform(click())
                scenario.waitForPlayer { it.findViewById<SeekBar>(seekId).progress > 1000 }
                lateinit var title: String
                var position = 0
                scenario.onActivity {
                    title = it.findViewById<TextView>(titleId).text.toString()
                    position = it.findViewById<SeekBar>(seekId).progress
                }
                assertTrue(title.isNotBlank())
                assertTrue(ui.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME))
                waitFor("background activity") { scenario.state == Lifecycle.State.CREATED }
                assertTrue(ui.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS))
                waitFor("clickable playback notification for $title") {
                    var node = ui.rootInActiveWindow?.findAccessibilityNodeInfosByText(title)
                        ?.firstOrNull { it.text?.toString() == title }
                    while (node != null && !node.isClickable) node = node.parent
                    node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
                }
                waitFor("original activity to resume") { scenario.state == Lifecycle.State.RESUMED }
                scenario.waitForPlayer { it.findViewById<SeekBar>(seekId)?.progress?.let { ms -> ms > position } == true }
                scenario.onActivity { assertEquals(title, it.findViewById<TextView>(titleId).text.toString()) }
            }
        } finally {
            runBlocking {
                store.edit { prefs ->
                    for (key in keys) {
                        val value = previous[key]
                        if (value == null) prefs.remove(key) else prefs[key] = value
                    }
                }
            }
        }
    }
}
