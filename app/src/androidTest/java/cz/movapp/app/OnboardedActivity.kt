package cz.movapp.app

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import cz.movapp.app.ui.onboarding.OnBoardingStateKeys
import kotlinx.coroutines.runBlocking

internal fun withOnboardedActivity(test: (ActivityScenario<MainActivity>) -> Unit) {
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
        ActivityScenario.launch(MainActivity::class.java).use(test)
    } finally {
        runBlocking {
            store.edit { prefs ->
                previous?.let { prefs[key] = it } ?: prefs.remove(key)
            }
        }
    }
}
