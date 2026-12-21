package cz.movapp.app

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Rect
import android.view.View
import android.widget.GridView
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.descendants
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.alphabet.AlphabetStateKeys
import cz.movapp.app.ui.children.ChildrenDictionaryStateKeys
import cz.movapp.app.ui.children.ChildrenMemoryGameKeys
import cz.movapp.app.ui.dictionary.DictionaryViewModel
import cz.movapp.app.ui.exercise.ExerciseState
import cz.movapp.app.ui.exercise.ExerciseType
import cz.movapp.app.ui.exercise.ExerciseViewModel
import cz.movapp.app.ui.exercise.play.TextExercisePlayItem
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.random.Random

abstract class PageScreenshots {
    protected abstract val output: File
    protected abstract fun capture(window: View): Bitmap
    protected abstract fun waitForFrame()
    protected open fun verifyScreenshot(name: String, bitmap: Bitmap) = Unit

    private val app = ApplicationProvider.getApplicationContext<App>()
    private val store = app.appModule.dataStore
    private val done = stringPreferencesKey(OnBoardingStateKeys.ON_BOARDING_DONE.name)
    private val pair = stringPreferencesKey(LanguageStateKeys.SELECTED_PAIR.name)
    private val positions = listOf(
        AlphabetStateKeys.SCROLL_POSITIONS_FROM.name,
        AlphabetStateKeys.SCROLL_POSITIONS_TO.name,
        ChildrenDictionaryStateKeys.SCROLL_POSITIONS.name
    ).map(::stringPreferencesKey)
    private val previous = runBlocking { store.data.first() }

    @Before
    fun selectSupportedPair() {
        runBlocking {
            store.edit {
                positions.forEach { key -> it.remove(key) }
                it[done] = "true"
                it[pair] = store.gson.toJson(LanguagePair.UkToCs)
            }
        }
    }

    @After
    fun restorePreferences() {
        runBlocking {
            // The view models persist scroll positions asynchronously when the activity closes.
            store.appScope.coroutineContext[Job]?.children?.toList()?.joinAll()
            store.edit { prefs ->
                for (key in positions + listOf(done, pair, stringPreferencesKey(ChildrenMemoryGameKeys.MUTE.name))) {
                    val value = previous[key]
                    if (value == null) prefs.remove(key) else prefs[key] = value
                }
            }
        }
    }

    // ViewPager2 can retain offscreen pages with the same child IDs.
    private fun Activity.visible(id: Int): View? =
        findViewById<android.view.ViewGroup>(android.R.id.content).descendants.firstOrNull {
            it.id == id && it.isShown && it.getGlobalVisibleRect(Rect())
        }

    private fun <A : Activity> ActivityScenario<A>.shot(
        name: String, id: Int, ready: (View) -> Boolean = { true }
    ) {
        // Robolectric advances virtual time while asset loading runs on real worker threads.
        val start = System.nanoTime()
        var root: View? = null
        val region = Rect()
        while (root == null && System.nanoTime() - start < TimeUnit.SECONDS.toNanos(60)) {
            onActivity { activity ->
                val view = activity.visible(id) ?: return@onActivity
                if (view is RecyclerView && (view.childCount == 0 || view.isAnimating)) return@onActivity
                if (ready(view) && view.getGlobalVisibleRect(region)) root = activity.window.decorView
            }
            if (root == null) waitForFrame()
        }
        val window = checkNotNull(root) { "No visible content for $name" }
        val bitmap = capture(window)
        try {
            val folder = output.apply { mkdirs() }
            File(folder, "$name.png").outputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            val first = bitmap.getPixel(region.left, region.top)
            val painted = (region.top until region.bottom step 3).any { y ->
                (region.left until region.right step 3).any { x -> bitmap.getPixel(x, y) != first }
            }
            assertTrue("Blank content in $name", painted)
            verifyScreenshot(name, bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun Activity.assertFullyVisible(id: Int) {
        val view = checkNotNull(visible(id)) { "Missing ${resources.getResourceEntryName(id)}" }
        val bounds = Rect()
        assertTrue(view.getGlobalVisibleRect(bounds))
        assertEquals(view.width, bounds.width())
        assertEquals(view.height, bounds.height())
    }

    @Test
    fun onboarding() {
        ActivityScenario.launch(OnBoardingActivity::class.java).use { screen ->
            screen.shot("01-native-language", R.id.image_flag_ua)
            screen.onActivity { it.visible(R.id.image_flag_ua)!!.performClick() }
            screen.shot("02-learning-language", R.id.image_flag_cz) {
                it.rootView.findViewById<ViewPager2>(R.id.pager_on_boarding).adapter?.itemCount == 5 &&
                    it.rootView.findViewById<View>(R.id.image_flag_ua) == null
            }
            screen.onActivity { it.visible(R.id.image_flag_cz)!!.performClick() }
            val pages = listOf(R.string.on_boarding_info_0_title, R.string.on_boarding_info_1_title,
                R.string.on_boarding_info_2_title, R.string.on_boarding_info_3_title)
            for ((index, title) in pages.withIndex()) {
                screen.onActivity { it.binding.pagerOnBoarding.setCurrentItem(index, false) }
                screen.shot("0${index + 3}-intro", R.id.text_info_title) {
                    (it as TextView).text.toString() == app.getString(title)
                }
            }
            screen.onActivity {
                val description = it.visible(R.id.text_info_description)!!
                val start = it.visible(R.id.button_exit_on_boarding)!!
                assertTrue(start.top - description.bottom >= 12 * it.resources.displayMetrics.density)
            }
        }
    }

    @Test
    fun dictionary() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            val sections = R.id.recycler_view_dictionary_sections
            screen.shot("07-dictionary", sections)
            screen.onActivity { (it.visible(sections) as RecyclerView).getChildAt(0).performClick() }
            screen.shot("08-phrases", R.id.recycler_view_dictionary_translations)
            screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            screen.onActivity {
                it.findViewById<TextView>(R.id.searchView).text = "дякую"
                ViewModelProvider(it)[DictionaryViewModel::class.java].setSearchQuery("дякую")
            }
            screen.shot("09-search", R.id.recycler_view_dictionary_search)
            screen.onActivity {
                it.findViewById<TextView>(R.id.searchView).text = ""
                ViewModelProvider(it)[DictionaryViewModel::class.java].setSearchQuery("")
            }
            screen.onActivity { it.findViewById<TabLayout>(R.id.tabs).getTabAt(1)!!.select() }
            // Favorites may be empty on a clean device.
            screen.shot("10-favorites", R.id.tabs) {
                (it as TabLayout).selectedTabPosition == 1 &&
                    it.rootView.findViewById<View>(R.id.recycler_view_dictionary_favorites)?.isShown == true
            }
        }
    }

    @Test
    fun exercise() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.onActivity {
                // Install the seeded model before the exercise fragments request it.
                val factory = viewModelFactory { initializer { ExerciseViewModel(Random(42)) } }
                ViewModelProvider(it, factory)[ExerciseViewModel::class.java]
                it.binding.bottomNavigation.selectedItemId = R.id.nav_graph_exercise
            }
            screen.shot("11-setup", R.id.recycler_view_exercise)
            screen.onActivity {
                it.findViewById<RecyclerView>(R.id.recycler_view_exercise).getChildAt(0).performClick()
                it.findViewById<View>(R.id.start).performClick()
            }
            for ((type, name) in listOf(ExerciseType.TEXT_IDENTIFICATION to "12-text",
                ExerciseType.AUDIO_IDENTIFICATION to "13-audio")) {
                screen.onActivity {
                    ViewModelProvider(it)[ExerciseViewModel::class.java].startNewExercise(type)
                }
                screen.shot(name, R.id.recycler_view_exercise) {
                    val control = if (type == ExerciseType.AUDIO_IDENTIFICATION) R.id.check else R.id.text_exercise_name
                    it.rootView.findViewById<View>(R.id.word)?.isShown == true &&
                        it.findViewById<View>(control) != null
                }
                if (type == ExerciseType.TEXT_IDENTIFICATION) {
                    screen.onActivity { activity ->
                        val answers = activity.findViewById<RecyclerView>(R.id.recycler_view_exercise)
                        for (row in answers.descendants.filterIsInstance<TextView>()) {
                            if (row.id != R.id.text_exercise_name) continue
                            assertEquals(row.text.length, row.layout.getLineEnd(row.lineCount - 1))
                        }
                    }
                }
            }
            screen.onActivity {
                it.assertFullyVisible(R.id.home)
                val model = ViewModelProvider(it)[ExerciseViewModel::class.java]
                repeat(10) { index ->
                    assertEquals("${index + 1}/10", it.findViewById<TextView>(R.id.counter).text.toString())
                    val question = (model.exerciseState.value as ExerciseState.Exercise).question
                    val phrase = question.phrases[question.phraseCorrectIndex]
                    model.onAnswerSelected(TextExercisePlayItem(phrase.id, phrase.main_translation))
                    it.findViewById<View>(R.id.next).performClick()
                }
            }
            screen.shot("14-finish", R.id.restart)
            screen.onActivity {
                it.assertFullyVisible(R.id.restart)
                it.assertFullyVisible(R.id.setup)
            }
        }
    }

    @Test
    fun alphabet() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.onActivity { it.binding.bottomNavigation.selectedItemId = R.id.nav_alphabet }
            for (page in 0..1) {
                if (page == 1) screen.onActivity { it.findViewById<ViewPager2>(R.id.pager).setCurrentItem(1, false) }
                screen.shot("1${5 + page}-alphabet", R.id.recycler_view_alphabet) {
                    val grid = it as RecyclerView
                    grid.childCount >= 3 && grid.rootView.findViewById<ViewPager2>(R.id.pager).currentItem == page
                }
                screen.onActivity {
                    val grid = it.visible(R.id.recycler_view_alphabet) as RecyclerView
                    assertEquals(4, grid.getChildAt(1).left - grid.getChildAt(0).right)
                    assertEquals(4, grid.getChildAt(2).top - grid.getChildAt(0).bottom)
                }
            }
        }
    }

    @Test
    fun children() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.onActivity { it.binding.bottomNavigation.selectedItemId = R.id.nav_children }
            screen.shot("17-pictures", R.id.recycler_view_children)
            screen.onActivity { it.findViewById<ViewPager2>(R.id.pager).setCurrentItem(1, false) }
            screen.shot("18-memory", R.id.grid_view_memory_game) { (it as GridView).childCount > 0 }
            screen.onActivity { it.findViewById<ViewPager2>(R.id.pager).setCurrentItem(2, false) }
            screen.shot("19-stories", R.id.recycler_view_children_fairy_tales) { list ->
                list as RecyclerView
                (0 until list.childCount).all { index ->
                    list.getChildAt(index).findViewById<ImageView>(R.id.fairy_tale_image).drawable != null
                }
            }
            screen.onActivity {
                it.findViewById<RecyclerView>(R.id.recycler_view_children_fairy_tales).getChildAt(0).performClick()
            }
            screen.shot("20-story-player", R.id.recycler_view_children_fairy_tale_columns_to)
            screen.onActivity {
                it.assertFullyVisible(R.id.fairy_tale_play_button)
                val play = it.visible(R.id.fairy_tale_play_button)!!
                assertTrue(play.width >= 48 * it.resources.displayMetrics.density)
            }
            screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        }
    }

    @Test
    fun about() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.onActivity { it.binding.bottomNavigation.selectedItemId = R.id.nav_about }
            screen.shot("21-settings", R.id.native_language_choice)
            screen.onActivity { it.findViewById<View>(R.id.team).performClick() }
            screen.shot("22-team", R.id.text_team_section_name)
        }
    }
}
