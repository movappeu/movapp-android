package cz.movapp.app

import android.view.View
import androidx.lifecycle.ViewModelProvider
import cz.movapp.app.data.LanguagePair
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class OnboardingInteractionTest {
    @org.junit.Before
    fun firstLaunch() = setLaunchPreferences(false)

    @Test
    fun nativeChoiceSkipsLearningPageAndAllowsSkip() {
        Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.tap(R.id.image_flag_cz)
            activity.tap(R.id.text_skip)
            assertEquals(LanguagePair.CsToUk, ViewModelProvider(activity)[MainViewModel::class.java].selectedLanguage.value)
            assertEquals(4, activity.binding.pagerOnBoarding.adapter!!.itemCount)
            assertEquals(ONBOARDING_PASSED_RESULT_CODE, shadowOf(activity).resultCode)
            assertTrue(activity.isFinishing)
        }
    }

    @Test
    fun ukrainianSpeakerSelectsPolishAndFinishesLastPage() {
        Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.tap(R.id.image_flag_ua)
            activity.tap(R.id.image_flag_pl)
            assertEquals(LanguagePair.UkToPl, ViewModelProvider(activity)[MainViewModel::class.java].selectedLanguage.value)
            activity.binding.pagerOnBoarding.setCurrentItem(3, false)
            activity.tap(R.id.button_exit_on_boarding)
            assertEquals(ONBOARDING_PASSED_RESULT_CODE, shadowOf(activity).resultCode)
            assertTrue(activity.isFinishing)
        }
    }

    private fun OnBoardingActivity.tap(id: Int) {
        awaitUi(resources.getResourceEntryName(id)) { findViewById<View>(id)?.isShown == true }
        assertTrue(findViewById<View>(id).performClick())
    }
}
