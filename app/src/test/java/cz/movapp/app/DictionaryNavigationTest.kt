package cz.movapp.app

import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.ViewModelProvider
import cz.movapp.app.data.DictionaryDatasource
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.dictionary.DictionaryViewModel
import cz.movapp.app.ui.dictionary.DictionaryPhraseSectionDetailAdapter
import com.google.android.material.tabs.TabLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DictionaryNavigationTest : MainActivityTest() {
    @Test
    fun slovakChildrenSectionStartsAtTopAfterFairyTales() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                val pair = LanguagePair.UkToSk
                firstRow(R.id.recycler_view_dictionary_sections)
                val model = ViewModelProvider(this)[DictionaryViewModel::class.java]
                ViewModelProvider(this)[MainViewModel::class.java].selectLanguage(pair)
                awaitUi("Slovak dictionary") { model.sections.value?.langPair == pair }
                val sections = DictionaryDatasource.load(this, pair).sections
                fun openSection(name: String): View {
                    val position = sections.indexOfFirst { it.main == name }
                    assertTrue("Missing $name", position >= 0)
                    val list = findViewById<RecyclerView>(R.id.recycler_view_dictionary_sections)
                    list.scrollToPosition(position)
                    awaitUi(name) { list.findViewHolderForAdapterPosition(position) != null }
                    list.findViewHolderForAdapterPosition(position)!!.itemView.performClick()
                    val expected = sections[position].phrases_ids
                    awaitUi("ordered phrases in $name") {
                        model.translations.value?.currentList?.map { it.id } == expected
                    }
                    val phrases = findViewById<RecyclerView>(R.id.recycler_view_dictionary_translations)
                    val layout = phrases.layoutManager as LinearLayoutManager
                    awaitUi("visible rows in $name") {
                        !phrases.hasPendingAdapterUpdates() && layout.findFirstVisibleItemPosition() >= 0
                    }
                    assertEquals("First visible phrase in $name", 0, layout.findFirstVisibleItemPosition())
                    return firstRow(R.id.recycler_view_dictionary_translations)
                }
                openSection("Rozprávky")
                onBackPressedDispatcher.onBackPressed()
                val first = openSection("Pre deti")
                assertEquals("bábika", first.findViewById<TextView>(R.id.text_to).text.toString())
            }
        }
    }

    @Test
    fun openSectionGoBackAndReopen() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            repeat(2) {
                activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
                val phrase = activity.firstRow(R.id.recycler_view_dictionary_translations)
                assertTrue(phrase.findViewById<TextView>(R.id.text_from).text.isNotBlank())
                assertTrue(phrase.findViewById<TextView>(R.id.text_to).text.isNotBlank())
                activity.onBackPressedDispatcher.onBackPressed()
            }
            activity.firstRow(R.id.recycler_view_dictionary_sections)
        }
    }

    @Test
    fun recreateActivityWithSectionOpen() {
        launchMainActivity().use { controller ->
            controller.get().firstRow(R.id.recycler_view_dictionary_sections).performClick()
            val list = R.id.recycler_view_dictionary_translations
            val original = controller.get().firstRow(list).findViewById<TextView>(R.id.text_from).text.toString()
            controller.recreate()
            val restored = controller.get().firstRow(list).findViewById<TextView>(R.id.text_from)
            assertEquals(original, restored.text.toString())
        }
    }

    @Test
    fun switchToFavoritesThenSearchAndClear() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            val tabs = activity.findViewById<TabLayout>(R.id.tabs)
            tabs.getTabAt(1)!!.select()
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(activity.findViewById<View>(R.id.recycler_view_dictionary_favorites).isShown)
            tabs.getTabAt(0)!!.select()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            val search = activity.findViewById<EditText>(R.id.searchView)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
            search.setText("a")
            activity.firstRow(R.id.recycler_view_dictionary_search)
            search.text.clear()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
        }
    }

    @Test
    fun starPhraseReopenFavoritesAndRemoveIt() {
        val phrase = launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
            val row = activity.firstRow(R.id.recycler_view_dictionary_translations)
            val text = row.findViewById<TextView>(R.id.text_from).text.toString()
            row.findViewById<View>(R.id.image_favorites).performClick()
            activity.findViewById<TabLayout>(R.id.tabs).getTabAt(1)!!.select()
            val favorite = activity.firstRow(R.id.recycler_view_dictionary_favorites)
            assertEquals(View.GONE, activity.findViewById<View>(R.id.empty_favorites).visibility)
            assertEquals(text, favorite.findViewById<TextView>(R.id.text_from).text.toString())
            text
        }
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            activity.findViewById<TabLayout>(R.id.tabs).getTabAt(1)!!.select()
            val id = R.id.recycler_view_dictionary_favorites
            activity.firstRow(id)
            val search = activity.findViewById<EditText>(R.id.searchView)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
            search.setText("no_such_phrase")
            awaitUi("favorite filtered out") { activity.findViewById<RecyclerView>(id).adapter?.itemCount == 0 }
            search.setText(phrase)
            val row = activity.firstRow(id)
            assertEquals(phrase, row.findViewById<TextView>(R.id.text_from).text.toString())
            val model = ViewModelProvider(activity)[DictionaryViewModel::class.java]
            val saved = model.favoritesViewModel.favorites
            row.findViewById<View>(R.id.image_favorites).performClick()
            awaitUi("removed from storage") { saved.value?.isEmpty() == true }
            assertEquals(phrase, activity.firstRow(id).findViewById<TextView>(R.id.text_from).text.toString())
            search.text.clear()
            awaitUi("clear filter") { model.searchQuery.value.isNullOrEmpty() }
            assertEquals(View.GONE, activity.findViewById<View>(R.id.empty_favorites).visibility)
            activity.firstRow(id).findViewById<View>(R.id.image_favorites).performClick()
            awaitUi("added back") { saved.value?.size == 1 }
            activity.firstRow(id).findViewById<View>(R.id.image_favorites).performClick()
            awaitUi("removed again") { saved.value?.isEmpty() == true }
            val tabs = activity.findViewById<TabLayout>(R.id.tabs)
            tabs.getTabAt(0)!!.select()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            tabs.getTabAt(1)!!.select()
            awaitUi("show how to add favorites") {
                activity.findViewById<View>(R.id.empty_favorites).isShown
            }
        }
    }

    @Test
    fun latestRapidQueryWinsAndClearReturnsToSections() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            val search = activity.findViewById<EditText>(R.id.searchView)
            val searchList = R.id.recycler_view_dictionary_search
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
            search.setText("no_such_phrase")
            awaitUi("empty search") { activity.findViewById<RecyclerView>(searchList)?.adapter?.itemCount == 0 }
            search.setText("добрий")
            search.setText("дякую")
            val result = activity.firstRow(searchList).findViewById<TextView>(R.id.text_from)
            assertTrue(result.text.contains("дякую", ignoreCase = true))
            search.text.clear()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
            activity.firstRow(R.id.recycler_view_dictionary_sections)
        }
    }

    @Test
    fun switchBetweenTwoSectionsAndPlayAudioControls() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val sections = R.id.recycler_view_dictionary_sections
            activity.firstRow(sections).performClick()
            var phrase = activity.firstRow(R.id.recycler_view_dictionary_translations)
            val first = phrase.findViewById<TextView>(R.id.text_from).text.toString()
            phrase.findViewById<View>(R.id.image_play_sound_from).performClick()
            activity.onBackPressedDispatcher.onBackPressed()
            activity.firstRow(sections)
            val secondSection = activity.findViewById<RecyclerView>(sections)
                .findViewHolderForAdapterPosition(1)!!.itemView
            secondSection.performClick()
            phrase = activity.firstRow(R.id.recycler_view_dictionary_translations)
            assertTrue(phrase.findViewById<TextView>(R.id.text_from).text.toString() != first)
            phrase.findViewById<View>(R.id.image_play_sound_to).performClick()
        }
    }

    @Test
    fun reversingLanguagesSwapsTextAndTranscriptionInTheSameSection() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
            val list = R.id.recycler_view_dictionary_translations
            val row = activity.firstRow(list)
            val fields = listOf(R.id.text_from, R.id.text_from_trans, R.id.text_to, R.id.text_to_trans)
            val original = fields.map { row.findViewById<TextView>(it).text.toString() }
            val model = ViewModelProvider(activity)[DictionaryViewModel::class.java]
            val selection = model.translationsIds.value!!.toList()
            ViewModelProvider(activity)[MainViewModel::class.java].selectLanguage(LanguagePair.CsToUk)
            awaitUi("reversed phrases") {
                val adapter = activity.findViewById<RecyclerView>(list).adapter as? DictionaryPhraseSectionDetailAdapter
                adapter?.langPair == LanguagePair.CsToUk && adapter.itemCount > 0
            }
            val reversed = activity.firstRow(list)
            assertEquals(original.drop(2) + original.take(2), fields.map {
                reversed.findViewById<TextView>(it).text.toString()
            })
            assertEquals(selection, model.translations.value!!.currentList.map { it.id })
        }
    }
}
