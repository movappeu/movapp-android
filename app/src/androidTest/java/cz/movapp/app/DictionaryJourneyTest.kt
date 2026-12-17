package cz.movapp.app

import android.os.SystemClock
import android.view.View
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.sameInstance
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DictionaryJourneyTest {
    @Test
    fun openPhraseSectionAndReturn() {
        val store = ApplicationProvider.getApplicationContext<App>().appModule.dataStore
        val key = stringPreferencesKey(OnBoardingStateKeys.ON_BOARDING_DONE.name)
        var previous: String? = null
        runBlocking {
            store.edit {
                previous = it[key]
                it[key] = store.gson.toJson(true)
            }
        }
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                onView(sameInstance(scenario.firstRow(R.id.recycler_view_dictionary_sections)))
                    .perform(click())
                val row = scenario.firstRow(R.id.recycler_view_dictionary_translations)
                for (id in listOf(R.id.text_from, R.id.text_to)) {
                    onView(sameInstance(row)).check(matches(hasDescendant(
                        allOf(withId(id), isDisplayed(), not(withText("")))
                    )))
                }
                pressBack()
                onView(sameInstance(scenario.firstRow(R.id.recycler_view_dictionary_sections)))
                    .check(matches(isDisplayed()))
            }
        } finally {
            runBlocking {
                store.edit { prefs ->
                    previous?.let { prefs[key] = it } ?: prefs.remove(key)
                }
            }
        }
    }

    // Espresso does not track the dictionary load on Dispatchers.IO.
    private fun ActivityScenario<MainActivity>.firstRow(id: Int): View {
        val deadline = SystemClock.elapsedRealtime() + 10000
        while (SystemClock.elapsedRealtime() < deadline) {
            var row: View? = null
            onActivity { activity ->
                row = activity.findViewById<RecyclerView>(id)
                    ?.findViewHolderForAdapterPosition(0)?.itemView
            }
            row?.let { return it }
            SystemClock.sleep(32)
        }
        error("Timed out waiting for the first row of list $id")
    }
}
