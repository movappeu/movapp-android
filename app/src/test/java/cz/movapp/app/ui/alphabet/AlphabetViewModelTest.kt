package cz.movapp.app.ui.alphabet

import android.view.View
import android.widget.FrameLayout
import cz.movapp.app.R
import cz.movapp.app.appModule
import cz.movapp.app.awaitUi
import cz.movapp.app.data.LanguagePair
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AlphabetViewModelTest {
    @Test
    fun bothTabsLoadTheCorrectAlphabetForEveryPair() {
        for (pair in LanguagePair.values()) {
            for (direction in AlphabetDirection.values()) {
                val model = AlphabetViewModel(RuntimeEnvironment.getApplication(), pair, direction)
                awaitUi("$pair $direction") { model.alphabetsState.value!!.isLoaded }
                val letters = model.alphabetsState.value!!.alphabetData
                val expected = if (direction == AlphabetDirection.TO) pair.to else pair.from
                assertTrue(letters.isNotEmpty())
                assertTrue(letters.all { it.language == expected.langCode })
            }
        }
    }

    @Test
    fun recycledRowClearsPreviousSoundAndExamples() {
        val app = RuntimeEnvironment.getApplication()
        val letter = app.appModule().alphabetDataSource.loadByLanguage("cs", "uk")
            .first { it.letterSoundAssetFile != null && it.examples.isNotEmpty() }
        val adapter = AlphabetAdapter(listOf(letter, letter.copy(letterSoundAssetFile = null, examples = emptyList())))
        val holder = adapter.onCreateViewHolder(FrameLayout(android.view.ContextThemeWrapper(app, R.style.Theme_Movapp)), 0)
        val sound = holder.itemView.findViewById<View>(R.id.image_latter_play_sound)
        adapter.onBindViewHolder(holder, 0)
        assertTrue(sound.hasOnClickListeners())
        adapter.onBindViewHolder(holder, 1)
        assertEquals(View.GONE, sound.visibility)
        assertFalse(sound.hasOnClickListeners())
        assertEquals(0, holder.binding.layoutAlphabetExamples.childCount)
    }
}
