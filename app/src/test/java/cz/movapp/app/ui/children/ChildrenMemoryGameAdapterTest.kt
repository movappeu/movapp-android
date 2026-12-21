package cz.movapp.app.ui.children

import android.widget.GridView
import cz.movapp.app.awaitUi
import cz.movapp.app.setLaunchPreferences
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
class ChildrenMemoryGameAdapterTest {
    @Test
    fun newGameClearsDiscoveredCardsAndPairsBothLanguages() {
        // Other game journeys persist the mute preference. Start from the default.
        setLaunchPreferences(true)
        val app = RuntimeEnvironment.getApplication()
        val model = ChildrenMemoryGameViewModel(app)
        model.createNewGame(LanguagePair.CsToUk)
        awaitUi("initial board") { model.memoryGameAdapter.value != null }
        val firstBoard = model.memoryGameAdapter.value
        model.discovered[0][0] = true
        model.toggleVolume()
        model.createNewGame(LanguagePair.UkToCs)
        awaitUi("replacement board") { model.memoryGameAdapter.value !== firstBoard }
        assertTrue(model.discovered.flatten().none { it })
        assertEquals(true, model.mute.value)

        val grid = GridView(app)
        val adapter = model.memoryGameAdapter.value!!
        val cards = mutableListOf<MemoryGameGridViewData>()
        adapter.setHandlers(null) { _, card -> cards.add(card.data) }
        repeat(adapter.count) { adapter.getView(it, null, grid) }
        assertEquals(16, cards.map { it.coordinateX to it.coordinateY }.distinct().size)
        val pairs = cards.groupBy { it.item.id }
        assertEquals(8, pairs.size)
        pairs.values.forEach { pair ->
            assertEquals(2, pair.size)
            assertEquals(1, pair.count { it.mainSound })
            pair.forEach { assertNotNull(it.drawable) }
            assertNotSame(pair.first().drawable, pair.last().drawable)
        }
    }
}
