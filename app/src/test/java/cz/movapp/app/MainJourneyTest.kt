package cz.movapp.app

import android.content.Intent
import android.view.View
import android.widget.Spinner
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import cz.movapp.app.data.Language
import cz.movapp.app.ui.exercise.ExerciseState
import cz.movapp.app.ui.exercise.ExerciseViewModel
import cz.movapp.app.ui.exercise.play.TextExercisePlayItem
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class MainJourneyTest : MainActivityTest() {
    private fun MainActivity.open(item: Int, expected: Int) {
        binding.bottomNavigation.selectedItemId = item
        awaitUi(resources.getResourceEntryName(expected)) { findViewById<View>(expected)?.isShown == true }
    }

    @Test
    fun alphabetAndChildrenTabsReturnToDictionary() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                firstRow(R.id.recycler_view_dictionary_sections)
                open(R.id.nav_alphabet, R.id.pager)
                val alphabet = findViewById<ViewPager2>(R.id.pager)
                assertEquals(2, alphabet.adapter!!.itemCount)
                firstRow(R.id.recycler_view_alphabet)
                alphabet.setCurrentItem(1, false)
                awaitUi("native alphabet") { alphabet.currentItem == 1 }
                firstRow(R.id.recycler_view_alphabet)
                open(R.id.nav_children, R.id.recycler_view_children)
                firstRow(R.id.recycler_view_children)
                val children = findViewById<ViewPager2>(R.id.pager)
                children.setCurrentItem(1, false)
                awaitUi("memory game") { findViewById<View>(R.id.image_volume)?.isShown == true }
                findViewById<View>(R.id.image_volume).performClick()
                findViewById<View>(R.id.button_memory_game_new_game).performClick()
                children.setCurrentItem(2, false)
                val story = firstRow(R.id.recycler_view_children_fairy_tales)
                val title = story.findViewById<TextView>(R.id.fairy_tale_name_from).text.toString()
                assertTrue(title.isNotBlank())
                story.performClick()
                awaitUi("selected story") {
                    findViewById<TextView>(R.id.fairy_tale_player_name_from)?.text?.toString() == title
                }
                onBackPressedDispatcher.onBackPressed()
                firstRow(R.id.recycler_view_children_fairy_tales)
                open(R.id.nav_dictionary, R.id.recycler_view_dictionary_sections)
                firstRow(R.id.recycler_view_dictionary_sections)
            }
        }
    }

    @Test
    fun aboutLanguageWebsiteAndTeam() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                firstRow(R.id.recycler_view_dictionary_sections)
                open(R.id.nav_about, R.id.team)
                findViewById<Spinner>(R.id.native_language_choice).setSelection(Language.Slovak.ordinal)
                awaitUi("Ukrainian as only learning option") { findViewById<Spinner>(R.id.learn_choice).count == 1 }
                findViewById<View>(R.id.text_about_web).performClick()
                val intent = shadowOf(this).nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, intent.action)
                assertEquals("https://www.movapp.cz", intent.dataString)
                findViewById<View>(R.id.team).performClick()
                awaitUi("team toolbar") { findViewById<View>(R.id.top_about_bar) != null }
                onBackPressedDispatcher.onBackPressed()
                awaitUi("About") { findViewById<View>(R.id.team) != null }
                assertEquals(Language.Slovak.ordinal, findViewById<Spinner>(R.id.native_language_choice).selectedItemPosition)
            }
        }
    }

    @Test
    fun validateExerciseSetupFinishRestartAndReturn() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_graph_exercise, R.id.start)
                val category = firstRow(R.id.recycler_view_exercise)
                val start = findViewById<View>(R.id.start)
                val error = findViewById<TextView>(R.id.error)
                start.performClick()
                assertEquals(getString(R.string.exercise_setup_error_select_categories), error.text.toString())
                assertTrue(findViewById<android.widget.RadioButton>(R.id.length_10).isChecked)
                category.performClick()
                start.performClick()
                val model = ViewModelProvider(this)[ExerciseViewModel::class.java]
                for (action in listOf(R.id.restart, R.id.setup)) {
                    awaitUi("exercise play") { findViewById<View>(R.id.home)?.isShown == true }
                    val next = findViewById<View>(R.id.next)
                    repeat(10) { index ->
                        val counter = findViewById<TextView>(R.id.counter)
                        assertEquals("${index + 1}/10", counter.text.toString())
                        assertFalse(next.isShown)
                        val question = (model.exerciseState.value as ExerciseState.Exercise).question
                        val phrase = question.phrases[question.phraseCorrectIndex]
                        model.onAnswerSelected(TextExercisePlayItem(phrase.id, phrase.main_translation))
                        assertTrue(next.isShown)
                        assertEquals("${index + 1}/10", counter.text.toString())
                        next.performClick()
                    }
                    awaitUi("exercise finish") { findViewById<View>(action)?.isShown == true }
                    findViewById<View>(action).performClick()
                }
                awaitUi("exercise setup") { findViewById<View>(R.id.start)?.isShown == true }
            }
        }
    }
}
