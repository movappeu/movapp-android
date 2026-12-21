package cz.movapp.app

import com.google.gson.Gson
import cz.movapp.android.DataStoreKey
import cz.movapp.app.ui.alphabet.AlphabetStateKeys
import cz.movapp.app.ui.children.ChildrenDictionaryStateKeys
import cz.movapp.app.ui.children.ChildrenMemoryGameKeys
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedStateTypesTest {
    private val gson = Gson()

    private fun <T> restore(key: DataStoreKey<T>, json: String): T =
        gson.fromJson(json, requireNotNull(key.type))

    @Test
    fun restoresSavedFlagsAndPositions() {
        assertEquals(true, restore(OnBoardingStateKeys.ON_BOARDING_DONE, "true"))
        assertEquals(false, restore(ChildrenMemoryGameKeys.MUTE, "false"))
        assertEquals(7, restore(ChildrenDictionaryStateKeys.SCROLL_POSITIONS, "7"))

        val positions = """{"uk":3,"cs":5}"""
        val expected = mapOf("uk" to 3, "cs" to 5)
        assertEquals(expected, restore(AlphabetStateKeys.SCROLL_POSITIONS_FROM, positions))
        assertEquals(expected, restore(AlphabetStateKeys.SCROLL_POSITIONS_TO, positions))
    }
}
