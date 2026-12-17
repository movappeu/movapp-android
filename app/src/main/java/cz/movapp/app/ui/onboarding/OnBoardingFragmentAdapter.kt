package cz.movapp.app.ui.onboarding

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnBoardingFragmentAdapter(fa: FragmentActivity, removedPages: Int = 0) : FragmentStateAdapter(fa) {
    val originalSize = 6
    var removed = removedPages
        private set
    val size get() = originalSize - removed
    override fun getItemCount(): Int {
        return size
    }

    override fun createFragment(position: Int): Fragment {
        return when (val page = position + removed) {
            0 -> OnBoardingLanguageNativeFragment()
            1 -> OnBoardingLanguageLearnFragment()
            else -> OnBoardingInfoFragment.newInstance(page - 2)
        }
    }

    // Keep the original page IDs after removing language screens. This lets the pager
    // restore the correct fragment even when its visible position changes.
    override fun containsItem(itemId: Long): Boolean =
        itemId >= removed && itemId < originalSize

    override fun getItemId(position: Int): Long {
        return super.getItemId(position + removed)
    }

    fun removeFirst() {
        removed += 1
        notifyDataSetChanged()
    }
}