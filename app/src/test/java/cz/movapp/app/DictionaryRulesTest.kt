package cz.movapp.app

import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import cz.movapp.android.stripDiacritics
import cz.movapp.app.data.DictionaryDatasource
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.dictionary.DictionaryPhrasesSearchAllAdapter
import cz.movapp.app.ui.dictionary.DictionaryTranslationsData
import cz.movapp.app.ui.dictionary.DictionaryViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DictionaryRulesTest : MainActivityTest() {
    @Test
    fun polishDoctorSectionListsHandOnce() {
        val dictionary = DictionaryDatasource.load(RuntimeEnvironment.getApplication(), LanguagePair.UkToPl)
        val doctor = dictionary.sections.single { it.main == "U lekarza" }
        val translations = dictionary.translations.associateBy { it.id }
        assertEquals(1, doctor.phrases_ids.count { id ->
            val phrase = translations.getValue(id)
            phrase.main_translation == "ręka" && phrase.source_translation == "рука"
        })
    }

    @Test
    fun accentsBothLanguagesRankingAndFavoritesFilter() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val favorites = ViewModelProvider(activity)[FavoritesViewModel::class.java]
            fun phrase(main: String, source: String) = DictionaryTranslationsData(
                main, main, "", stripDiacritics(main), "", "",
                source, "", stripDiacritics(source), "", ""
            )
            val data = listOf(phrase("dobrý den", "добрий день"), phrase("dobrý", "добрий"), phrase("čaj", "чай"))
            fun results(query: String, stars: List<String> = emptyList(), onlyStars: Boolean = false): List<String> {
                val adapter = DictionaryPhrasesSearchAllAdapter(activity, data, favorites, LanguagePair.CsToUk)
                adapter.favoritesIds = stars.toMutableList()
                adapter.search(query, onlyStars)
                return adapter.currentList.map { it.id }
            }
            assertEquals(listOf("čaj"), results(" ČAJ "))
            assertEquals(listOf("čaj"), results("caj"))
            assertEquals(listOf("čaj"), results("чай"))
            assertEquals(listOf("dobrý", "dobrý den"), results("dobry"))
            assertEquals(listOf("dobrý den", "dobrý"), results("dobry", listOf("dobrý den")))
            assertEquals(listOf("dobrý"), results("dobry", listOf("dobrý", "čaj"), true))
            assertEquals(data.map { it.id }, results(" "))
            assertTrue(results("missing").isEmpty())
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun latestLanguageWinsAndRepeatedRequestKeepsSelection() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            // Isolate these requests from the activity's asynchronous language restore.
            val io = StandardTestDispatcher()
            val model = DictionaryViewModel(
                activity.application,
                ViewModelProvider(activity)[FavoritesViewModel::class.java],
                SavedStateHandle(),
                io
            )
            fun finishLoads() {
                io.scheduler.runCurrent()
                shadowOf(Looper.getMainLooper()).idle()
            }

            model.onLanguageChanged(LanguagePair.UkToCs)
            finishLoads()
            val previous = model.sections.value!!
            model.onLanguageChanged(previous.langPair)
            finishLoads()
            assertSame(previous, model.sections.value)
            val ids = arrayListOf("second", "first")
            model.translationsIds.value = ids
            val emitted = mutableListOf<LanguagePair>()
            model.translations.observe(activity) { emitted.add(it.langPair) }
            emitted.clear()
            // Keep the first load pending even when the dictionary is already cached.
            model.onLanguageChanged(LanguagePair.UkToSk)
            model.onLanguageChanged(LanguagePair.PlToUk)
            model.onLanguageChanged(LanguagePair.PlToUk)
            finishLoads()
            assertEquals(listOf(LanguagePair.PlToUk), emitted)
            assertEquals(LanguagePair.PlToUk, model.sections.value!!.langPair)
            assertEquals(LanguagePair.PlToUk, model.favoritesSearches.value!!.langPair)
            assertEquals(ids, model.translationsIds.value)
        }
    }
}
