package cz.movapp.app

import android.content.Context
import androidx.lifecycle.asFlow
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.movapp.app.data.Favorites
import cz.movapp.app.data.FavoritesDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DictionaryFavoritesRoomTest {
    @Test
    fun insertDeleteAndReloadFavoritesFromRoom() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dao = FavoritesDatabase.getDatabase(context).favoritesDao()
        val id = UUID.randomUUID().toString()
        fun reloadCount() = runBlocking {
            withTimeout(5000) { dao.getAllFavorites().asFlow().first().count { it.translationId == id } }
        }
        try {
            dao.insert(Favorites(translationId = id))
            assertEquals(1, reloadCount())
        } finally {
            dao.deleteTranslationId(id)
        }
        assertEquals(0, reloadCount())
    }
}
