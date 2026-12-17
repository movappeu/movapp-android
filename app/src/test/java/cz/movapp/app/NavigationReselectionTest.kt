package cz.movapp.app

import android.view.View
import android.widget.ImageButton
import androidx.appcompat.widget.Toolbar
import androidx.core.view.children
import androidx.navigation.findNavController
import org.junit.Assert.assertSame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class NavigationReselectionTest : MainActivityTest() {
    @Test
    fun tabReselectionAndBackPreserveTopLevelNavigation() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
            awaitUi("dictionary detail") { activity.findViewById<View>(R.id.recycler_view_dictionary_translations)?.isShown == true }
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_alphabet
            awaitUi("alphabet tab") { activity.findViewById<View>(R.id.pager)?.isShown == true }
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_alphabet
            assertEquals(R.id.nav_alphabet, activity.binding.bottomNavigation.selectedItemId)
            activity.onBackPressedDispatcher.onBackPressed()
            activity.firstRow(R.id.recycler_view_dictionary_translations)
            activity.onBackPressedDispatcher.onBackPressed()
            awaitUi("dictionary after back") { activity.findViewById<View>(R.id.recycler_view_dictionary_sections)?.isShown == true }
            assertTrue(activity.findViewById<View>(R.id.recycler_view_dictionary_translations) == null ||
                !activity.findViewById<View>(R.id.recycler_view_dictionary_translations).isShown)
        }
    }

    @Test
    fun selectedTabAndNestedDestinationRestoreAfterRecreation() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_children
            awaitUi("children") { activity.findViewById<View>(R.id.recycler_view_children)?.isShown == true }
            controller.recreate()
            val restored = controller.get()
            awaitUi("restored children") { restored.findViewById<View>(R.id.recycler_view_children)?.isShown == true }
            assertEquals(R.id.nav_children, restored.binding.bottomNavigation.selectedItemId)
        }
    }

    @Test
    fun reselectEachBottomTabWithoutAddingDestinations() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            val tabs = activity.binding.bottomNavigation
            val nav = activity.findNavController(R.id.nav_host_fragment_activity_main)
            for (index in 0 until tabs.menu.size()) {
                val id = tabs.menu.getItem(index).itemId
                tabs.selectedItemId = id
                awaitUi("tab $id") { tabs.selectedItemId == id }
                val entry = nav.currentBackStackEntry!!
                tabs.selectedItemId = id
                assertSame(entry, nav.currentBackStackEntry)
            }
        }
    }

    @Test
    fun toolbarUpReturnsToSections() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.firstRow(R.id.recycler_view_dictionary_sections).performClick()
            activity.firstRow(R.id.recycler_view_dictionary_translations)
            val toolbar = activity.findViewById<Toolbar>(R.id.top_app_bar)
            toolbar.children.filterIsInstance<ImageButton>().first().performClick()
            activity.firstRow(R.id.recycler_view_dictionary_sections)
            assertEquals(null, toolbar.navigationIcon)
        }
    }
}
