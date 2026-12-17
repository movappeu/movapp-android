package cz.movapp.app.ui.children

import android.widget.GridView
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
        val app = RuntimeEnvironment.getApplication()
        val model = ChildrenMemoryGameViewModel(app)
        model.createNewGame(LanguagePair.CsToUk)
        model.discovered[0][0] = true
        model.toggleVolume()
        model.createNewGame(LanguagePair.UkToCs)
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
        }
    }
}
