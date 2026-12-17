package cz.movapp.app

import android.view.View
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import cz.movapp.app.data.Favorites
import cz.movapp.app.data.FavoritesDAO
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.Robolectric

// The preferencesDataStore delegate can survive activity and application recreation.
fun setLaunchPreferences(onboarded: Boolean) = runBlocking {
    val store = RuntimeEnvironment.getApplication().appModule().dataStore
    store.edit {
        it.clear()
        if (onboarded) {
            it[stringPreferencesKey(OnBoardingStateKeys.ON_BOARDING_DONE.name)] = "true"
            it[stringPreferencesKey(LanguageStateKeys.SELECTED_PAIR.name)] = store.gson.toJson(LanguagePair.UkToCs)
        }
    }
    Unit
}

abstract class MainActivityTest {
    // Robolectric ships no SQLite runtime for Linux ARM64. Keep one DAO per test
    // across activity launches and use the real FavoritesViewModel.
    private val favorites = object : FavoritesDAO {
        private val entries = MutableLiveData<List<Favorites>>(emptyList())
        override fun getAllFavorites() = entries
        override fun insert(item: Favorites) = entries.postValue(entries.value.orEmpty() + item)
        override fun delete(item: Favorites) = entries.postValue(entries.value.orEmpty() - item)
        override fun deleteTranslationId(translationId: String) =
            entries.postValue(entries.value.orEmpty().filterNot { it.translationId == translationId })
    }

    protected fun launchMainActivity() = Robolectric.buildActivity(MainActivity::class.java).apply {
        ViewModelProvider(get(), FavoritesViewModelFactory(favorites))[FavoritesViewModel::class.java]
        setup()
    }

    @Before
    fun completeOnboarding() {
        setLaunchPreferences(true)
        ShadowMediaPlayer.setMediaInfoProvider {
            ShadowMediaPlayer.MediaInfo(180000, 1)
        }
    }

    protected fun MainActivity.firstRow(id: Int): View {
        var row: View? = null
        awaitUi(resources.getResourceEntryName(id)) {
            row = findViewById<RecyclerView>(id)?.findViewHolderForAdapterPosition(0)?.itemView
            row?.isShown == true
        }
        return checkNotNull(row)
    }
}
