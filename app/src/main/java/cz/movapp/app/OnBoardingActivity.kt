package cz.movapp.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayoutMediator
import cz.movapp.app.databinding.ActivityOnBoardingBinding
import cz.movapp.app.ui.onboarding.OnBoardingFragmentAdapter

val ONBOARDING_PASSED_RESULT_CODE = 1
val ONBOARDING_LEFT_RESULT_CODE = 2

class OnBoardingActivity  : AppCompatActivity() {

    lateinit var binding: ActivityOnBoardingBinding

    companion object {
        private const val REMOVED_PAGES = "removedPages"

        fun registerOnBoardingResult(activity: ComponentActivity, onOnBoardingLeft: () -> Unit = {}, onOnBoardingPassed: () -> Unit = {}): ActivityResultLauncher<Intent> {
            return activity.registerForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
                ActivityResultCallback { result ->
                    when (result.resultCode) {
                        ONBOARDING_LEFT_RESULT_CODE -> onOnBoardingLeft()
                        ONBOARDING_PASSED_RESULT_CODE -> onOnBoardingPassed()
                        else -> {}
                    }
                }
            )
        }

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnBoardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.pagerOnBoarding.adapter = OnBoardingFragmentAdapter(
            this, savedInstanceState?.getInt(REMOVED_PAGES) ?: 0
        )

        TabLayoutMediator(binding.dotsOnBoarding,binding.pagerOnBoarding) { tab, position ->
        }.attach()

        onBackPressedDispatcher.addCallback(this) {
            val pager = binding.pagerOnBoarding
            if (pager.currentItem > 0) {
                pager.setCurrentItem(pager.currentItem - 1, true)
            } else {
                setResult(ONBOARDING_LEFT_RESULT_CODE)
                finish()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val adapter = binding.pagerOnBoarding.adapter as OnBoardingFragmentAdapter
        outState.putInt(REMOVED_PAGES, adapter.removed)
        super.onSaveInstanceState(outState)
    }
}
