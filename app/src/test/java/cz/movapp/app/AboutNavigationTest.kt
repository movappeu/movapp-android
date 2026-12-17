package cz.movapp.app

import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import android.widget.Spinner
import androidx.cardview.widget.CardView
import androidx.core.view.children
import android.widget.TextView
import kotlinx.coroutines.withTimeout
import cz.movapp.app.data.Language
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.about.AboutFragment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AboutNavigationTest : MainActivityTest() {
    @Test
    fun eachCardHasSpaceForItsShadow() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_about
            awaitUi("Settings layout") { activity.findViewById<View>(R.id.linearLayout)?.isLaidOut == true }
            val column = activity.findViewById<LinearLayout>(R.id.linearLayout)
            val cards = column.children.filterIsInstance<CardView>().toList()
            assertEquals(4, cards.size)
            val left = if (column.clipToPadding) column.paddingLeft else 0
            val right = column.width - if (column.clipToPadding) column.paddingRight else 0
            val bottom = column.height - if (column.clipToPadding) column.paddingBottom else 0
            for (card in cards) {
                assertTrue("Left shadow", card.left - left >= card.cardElevation)
                assertTrue("Right shadow", right - card.right >= card.cardElevation)
                assertTrue("Bottom shadow", bottom - card.bottom >= 2 * card.cardElevation)
            }
        }
    }

    @Test
    fun allAboutLinksOpenTheirConfiguredUrlsAndVersionIsShown() {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_about
            awaitUi("About") { activity.findViewById<View>(R.id.text_about_version)?.isShown == true }
            val version = activity.findViewById<TextView>(R.id.text_about_version).text.toString()
            assertTrue(version.contains(BuildConfig.VERSION_NAME))
            assertTrue(version.contains(BuildConfig.VERSION_CODE.toString()))
            val links = listOf(
                R.id.text_about_web to AboutFragment.HTTP_MOVAPP_WEB,
                R.id.text_about_twitter to AboutFragment.HTTP_MOVAPP_TWITTER,
                R.id.text_about_facebook to AboutFragment.HTTP_MOVAPP_FACEBOOK,
                R.id.text_about_instagram to AboutFragment.HTTP_MOVAPP_INSTAGRAM,
                R.id.text_about_linkedin to AboutFragment.HTTP_MOVAPP_LINKEDIN,
                R.id.text_about_telegram to AboutFragment.HTTP_MOVAPP_TELEGRAM,
                R.id.text_about_suggestion to AboutFragment.HTTP_MOVAPP_SUGGESTION,
                R.id.text_about_license to AboutFragment.HTTP_MOVAPP_LICENCE,
                R.id.text_about_stand_by_ukraine to AboutFragment.HTTP_MOVAPP_STAND_BY_UKRAINE,
                R.id.text_about_umapa to AboutFragment.HTTP_MOVAPP_UMAPA
            )
            for ((id, url) in links) {
                activity.findViewById<View>(id).performClick()
                val intent = shadowOf(activity).nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, intent.action)
                assertEquals(url, intent.dataString)
            }
        }
    }

    @Test
    fun changingNativeLanguageTwiceUpdatesPairAndPersists() = runBlocking {
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_about
            awaitUi("About language controls") { activity.findViewById<Spinner>(R.id.native_language_choice)?.isShown == true }
            val native = activity.findViewById<Spinner>(R.id.native_language_choice)
            native.setSelection(Language.Slovak.ordinal)
            awaitUi("Slovak pair") {
                activity.findViewById<Spinner>(R.id.learn_choice)?.count == 1 &&
                    activity.findViewById<Spinner>(R.id.learn_choice).selectedItemPosition == 0
            }
            native.setSelection(Language.Czech.ordinal)
            awaitUi("Czech pair") { activity.findViewById<Spinner>(R.id.learn_choice)?.count == 1 }
        }
        val store = org.robolectric.RuntimeEnvironment.getApplication().appModule().dataStore
        withTimeout(5000) { store.restoreState(LanguageStateKeys.SELECTED_PAIR).first { it == LanguagePair.CsToUk } }
        launchMainActivity().use { controller ->
            val activity = controller.get()
            activity.binding.bottomNavigation.selectedItemId = R.id.nav_about
            awaitUi("restored Czech selection") {
                activity.findViewById<Spinner>(R.id.native_language_choice)?.selectedItemPosition == Language.Czech.ordinal
            }
        }
    }
}
