package cz.movapp.app.ui.alphabet

import com.google.gson.reflect.TypeToken
import cz.movapp.android.DataStoreKey

class AlphabetStateKeys {
    companion object {
        private val positionsType = TypeToken.getParameterized(
            Map::class.java, String::class.java, Int::class.javaObjectType
        ).type

        val SCROLL_POSITIONS_FROM =
            DataStoreKey<Map<String, Int>>("AlphabetState.scrollPositionsFrom", positionsType)

        val SCROLL_POSITIONS_TO =
            DataStoreKey<Map<String, Int>>("AlphabetState.scrollPositionsTo", positionsType)
    }
}