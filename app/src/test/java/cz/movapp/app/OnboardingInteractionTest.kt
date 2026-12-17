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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys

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

    @Test
    fun allSixLanguageChoicesReachTheFinalPage() {
        val nativeCases = listOf(
            R.id.image_flag_cz to LanguagePair.CsToUk,
            R.id.image_flag_sk to LanguagePair.SkToUk,
            R.id.image_flag_pl to LanguagePair.PlToUk
        )
        for ((flag, pair) in nativeCases) {
            Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
                val activity = controller.get()
                activity.tap(flag)
                assertEquals(pair, ViewModelProvider(activity)[MainViewModel::class.java].selectedLanguage.value)
                assertEquals(4, activity.binding.pagerOnBoarding.adapter!!.itemCount)
                activity.binding.pagerOnBoarding.setCurrentItem(3, false)
                activity.tap(R.id.button_exit_on_boarding)
            }
        }
        val learningCases = listOf(
            R.id.image_flag_cz to LanguagePair.UkToCs,
            R.id.image_flag_sk to LanguagePair.UkToSk,
            R.id.image_flag_pl to LanguagePair.UkToPl
        )
        for ((flag, pair) in learningCases) {
            Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
                val activity = controller.get()
                activity.tap(R.id.image_flag_ua)
                activity.tap(flag)
                assertEquals(pair, ViewModelProvider(activity)[MainViewModel::class.java].selectedLanguage.value)
                assertEquals(4, activity.binding.pagerOnBoarding.adapter!!.itemCount)
                activity.binding.pagerOnBoarding.setCurrentItem(3, false)
                activity.tap(R.id.button_exit_on_boarding)
            }
        }
    }

    @Test
    fun backMovesBetweenPagesThenLeavesWithoutCompletingOnboarding() {
        Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.binding.pagerOnBoarding.setCurrentItem(1, false)
            activity.onBackPressedDispatcher.onBackPressed()
            assertEquals(0, activity.binding.pagerOnBoarding.currentItem)
            activity.onBackPressedDispatcher.onBackPressed()
            assertEquals(ONBOARDING_LEFT_RESULT_CODE, shadowOf(activity).resultCode)
            assertTrue(activity.isFinishing)
        }
    }

    @Test
    fun skipPersistsSelectedLanguageAndOnboardingCompletion() = runBlocking<Unit> {
        Robolectric.buildActivity(OnBoardingActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.tap(R.id.image_flag_sk)
            activity.tap(R.id.text_skip)
        }
        val dataStore = org.robolectric.RuntimeEnvironment.getApplication().appModule().dataStore
        withTimeout(5000) {
            dataStore.restoreState(OnBoardingStateKeys.ON_BOARDING_DONE).first { it == true }
            dataStore.restoreState(LanguageStateKeys.SELECTED_PAIR).first { it == LanguagePair.SkToUk }
        }
    }

    private fun OnBoardingActivity.tap(id: Int) {
        awaitUi(resources.getResourceEntryName(id)) { findViewById<View>(id)?.isShown == true }
        assertTrue(findViewById<View>(id).performClick())
    }
}
