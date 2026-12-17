package cz.movapp.app

import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DictionaryNavigationTest : MainActivityTest() {
    @Test
    fun openSectionGoBackAndReopen() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            repeat(2) {
                activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
                val phrase = activity.firstRow(R.id.recycler_view_dictionary_translations)
                assertTrue(phrase.findViewById<TextView>(R.id.text_from).text.isNotBlank())
                assertTrue(phrase.findViewById<TextView>(R.id.text_to).text.isNotBlank())
                activity.onBackPressedDispatcher.onBackPressed()
            }
            activity.firstRow(R.id.recycler_view_dictionary_sections)
        }
    }

    @Test
    fun recreateActivityWithSectionOpen() {
        launchMainActivity().use { controller ->
            controller.get().firstRow(R.id.recycler_view_dictionary_sections).performClick()
            val list = R.id.recycler_view_dictionary_translations
            val original = controller.get().firstRow(list).findViewById<TextView>(R.id.text_from).text.toString()
            controller.recreate()
            val restored = controller.get().firstRow(list).findViewById<TextView>(R.id.text_from)
            assertEquals(original, restored.text.toString())
        }
    }

    @Test
    fun switchToFavoritesThenSearchAndClear() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            val tabs = activity.findViewById<TabLayout>(R.id.tabs)
            tabs.getTabAt(1)!!.select()
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(activity.findViewById<View>(R.id.recycler_view_dictionary_favorites).isShown)
            tabs.getTabAt(0)!!.select()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            val search = activity.findViewById<EditText>(R.id.searchView)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
            search.setText("a")
            activity.firstRow(R.id.recycler_view_dictionary_search)
            search.text.clear()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
        }
    }

    @Test
    fun starPhraseReopenFavoritesAndRemoveIt() {
        val phrase = launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
            val row = activity.firstRow(R.id.recycler_view_dictionary_translations)
            val text = row.findViewById<TextView>(R.id.text_from).text.toString()
            row.findViewById<View>(R.id.image_favorites).performClick()
            activity.findViewById<TabLayout>(R.id.tabs).getTabAt(1)!!.select()
            val favorite = activity.firstRow(R.id.recycler_view_dictionary_favorites)
            assertEquals(text, favorite.findViewById<TextView>(R.id.text_from).text.toString())
            text
        }
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            activity.findViewById<TabLayout>(R.id.tabs).getTabAt(1)!!.select()
            val id = R.id.recycler_view_dictionary_favorites
            val row = activity.firstRow(id)
            assertEquals(phrase, row.findViewById<TextView>(R.id.text_from).text.toString())
            row.findViewById<View>(R.id.image_favorites).performClick()
            awaitUi("empty favorites") { activity.findViewById<RecyclerView>(id).adapter?.itemCount == 0 }
        }
    }
}
