package cz.movapp.app.ui.dictionary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import cz.movapp.app.MainViewModel
import cz.movapp.app.databinding.FragmentDictionaryPhraseSectionDetailBinding

class DictionaryPhraseSectionDetailFragment : Fragment() {

    private var _binding: FragmentDictionaryPhraseSectionDetailBinding? = null

    private val dictionarySharedViewModel by dictionaryViewModels()
    private val favoritesViewModel get() = dictionarySharedViewModel.favoritesViewModel
    private val mainSharedViewModel: MainViewModel by activityViewModels()

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentDictionaryPhraseSectionDetailBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val recyclerView = binding.recyclerViewDictionaryTranslations
        recyclerView.setHasFixedSize(true)

        dictionarySharedViewModel.translations.observe(viewLifecycleOwner) {
            recyclerView.adapter = it
            it.favoritesIds = favoritesViewModel.favorites.value.orEmpty().map { fav -> fav.translationId }.toMutableList()
            // The selection may already have arrived while the adapter was still loading.
            it.selectTranslations(dictionarySharedViewModel.translationsIds.value.orEmpty())
        }

        favoritesViewModel.favorites.observe(viewLifecycleOwner) { it ->
            dictionarySharedViewModel.translations.value?.favoritesIds = it.map { it.translationId }.toMutableList()
        }

        mainSharedViewModel.selectedLanguage.observe(viewLifecycleOwner, dictionarySharedViewModel::onLanguageChanged)

        dictionarySharedViewModel.translationsIds.observe(viewLifecycleOwner) {
            if (it.isNotEmpty()) {
                //FIXME use adapter without diff - it blinks when going to different section
                dictionarySharedViewModel.translations.value?.selectTranslations(it)
            }
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding.recyclerViewDictionaryTranslations.adapter = null
        _binding = null
    }
}