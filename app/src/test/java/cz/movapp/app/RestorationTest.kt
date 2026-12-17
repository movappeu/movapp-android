package cz.movapp.app

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import cz.movapp.android.stripDiacritics
import cz.movapp.app.data.DictionaryDatasource
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.dictionary.DictionaryFavoritesFragment
import cz.movapp.app.ui.dictionary.DictionaryPhraseSectionDetailFragment
import cz.movapp.app.ui.onboarding.OnBoardingFragmentAdapter
import cz.movapp.app.ui.onboarding.OnBoardingInfoFragment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class RestorationTest {
    @Test
    fun onboardingRestoresInfoPageAfterLanguageSelection() {
        Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
            val pager = controller.get().binding.pagerOnBoarding
            val adapter = pager.adapter as OnBoardingFragmentAdapter
            adapter.removeFirst()
            adapter.removeFirst()
            pager.setCurrentItem(1, false)
            controller.recreate()
            val restored = controller.get().binding.pagerOnBoarding
            assertEquals(4, restored.adapter!!.itemCount)
            assertEquals(1, restored.currentItem)
            assertTrue(controller.get().supportFragmentManager.findFragmentByTag("f3") is OnBoardingInfoFragment)
        }
    }

    @Test
    fun favoritesCanOpenBeforeDictionaryParent() = openFirst(DictionaryFavoritesFragment())

    @Test
    fun sectionDetailCanOpenBeforeDictionaryParent() = openFirst(DictionaryPhraseSectionDetailFragment())

    private fun openFirst(fragment: Fragment) {
        Robolectric.buildActivity(FragmentActivity::class.java).setup().pause().stop().use { controller ->
            controller.get().supportFragmentManager.beginTransaction()
                .add(android.R.id.content, fragment).commitNowAllowingStateLoss()
            assertTrue(fragment.view != null)
        }
    }

    @Test
    fun dictionariesLoadForBothDirectionsAndNormalizeSearchText() {
        for (pair in LanguagePair.values()) {
            val data = DictionaryDatasource.load(RuntimeEnvironment.getApplication(), pair)
            assertTrue(data.sections.isNotEmpty())
            assertTrue(data.translations.isNotEmpty())
            assertTrue(data.metaCategories.isNotEmpty())
            for (phrase in data.translations) {
                assertEquals(stripDiacritics(phrase.main_translation.lowercase()), phrase.main_stripped)
            }
        }
        assertEquals("prilis", stripDiacritics("příliš"))
    }
}
