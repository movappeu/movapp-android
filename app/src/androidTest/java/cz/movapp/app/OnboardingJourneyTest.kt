package cz.movapp.app

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.swipeLeft
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.hamcrest.Matchers.allOf
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingJourneyTest {
    @Test
    fun firstLaunchSwipeThroughAllPagesThenRelaunch() {
        val store = ApplicationProvider.getApplicationContext<App>().appModule.dataStore
        val done = stringPreferencesKey(OnBoardingStateKeys.ON_BOARDING_DONE.name)
        val pair = stringPreferencesKey(LanguageStateKeys.SELECTED_PAIR.name)
        val previous = runBlocking { store.data.first() }
        try {
            runBlocking { store.edit { it.remove(done); it.remove(pair) } }
            ActivityScenario.launch(OnBoardingActivity::class.java).use {
                onView(allOf(withId(R.id.image_flag_cz), isDisplayed())).perform(click())
                val titles = listOf(R.string.on_boarding_info_0_title, R.string.on_boarding_info_1_title,
                    R.string.on_boarding_info_2_title, R.string.on_boarding_info_3_title)
                for ((index, title) in titles.withIndex()) {
                    if (index > 0) onView(withId(R.id.pager_on_boarding)).perform(swipeLeft())
                    onView(allOf(withId(R.id.text_info_title), withText(title))).check(matches(isDisplayed()))
                }
                onView(allOf(withId(R.id.button_exit_on_boarding), isDisplayed())).perform(click())
            }
            runBlocking {
                withTimeout(5000) {
                    store.restoreState(OnBoardingStateKeys.ON_BOARDING_DONE).first { it == true }
                    store.restoreState(LanguageStateKeys.SELECTED_PAIR).first { it == LanguagePair.CsToUk }
                }
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                onView(withId(R.id.recycler_view_dictionary_sections)).check(matches(isDisplayed()))
            }
        } finally {
            runBlocking {
                store.edit { prefs ->
                    for (key in listOf(done, pair)) {
                        val value = previous[key]
                        if (value == null) prefs.remove(key) else prefs[key] = value
                    }
                }
            }
        }
    }
}
