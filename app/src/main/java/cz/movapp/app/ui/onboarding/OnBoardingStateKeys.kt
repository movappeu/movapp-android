package cz.movapp.app.ui.onboarding

import cz.movapp.android.DataStoreKey

class OnBoardingStateKeys {
    companion object {
        val ON_BOARDING_DONE =
            DataStoreKey<Boolean>(
                "OnBoardingState.done",
                Boolean::class.javaObjectType
            )
    }
}