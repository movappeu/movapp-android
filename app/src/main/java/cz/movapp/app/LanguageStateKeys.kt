package cz.movapp.app

import cz.movapp.android.DataStoreKey
import cz.movapp.app.data.LanguagePair

class LanguageStateKeys {
    companion object{
        val SELECTED_PAIR =
            DataStoreKey<LanguagePair>("LanguagePair", LanguagePair::class.java)
    }
}
