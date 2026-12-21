package cz.movapp.app

import cz.movapp.android.DataStoreKey
import cz.movapp.app.data.LanguagePair

class LanguageStateKeys {
    companion object{
        // Gson can use the Java class directly for this enum.
        // A TypeToken needs a generic signature that R8 can strip in release builds.
        val SELECTED_PAIR =
            DataStoreKey<LanguagePair>("LanguagePair", LanguagePair::class.java)
    }
}
