package cz.movapp.app.ui.dictionary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import cz.movapp.android.hideKeyboard
import cz.movapp.app.MainViewModel
import cz.movapp.app.databinding.FragmentDictionaryFavoritesBinding

class DictionaryFavoritesFragment : Fragment() {

    private var _binding: FragmentDictionaryFavoritesBinding? = null

    private val dictionarySharedViewModel by dictionaryViewModels()
    private val mainSharedViewModel: MainViewModel by activityViewModels()
    private val favoritesViewModel get() = dictionarySharedViewModel.favoritesViewModel

    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentDictionaryFavoritesBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val recyclerView = binding.recyclerViewDictionaryFavorites
        recyclerView.setHasFixedSize(true)

        dictionarySharedViewModel.favoritesSearches.observe(viewLifecycleOwner) {
            recyclerView.adapter = it
            refreshFavorites()
        }
        favoritesViewModel.favorites.observe(viewLifecycleOwner) { refreshFavorites() }
        dictionarySharedViewModel.searchQuery.observe(viewLifecycleOwner) { refreshFavorites() }
        mainSharedViewModel.selectedLanguage.observe(viewLifecycleOwner, dictionarySharedViewModel::onLanguageChanged)

        return root
    }

    private fun refreshFavorites() {
        val adapter = dictionarySharedViewModel.favoritesSearches.value ?: return
        adapter.favoritesIds = favoritesViewModel.favorites.value.orEmpty().map { it.translationId }.toMutableList()
        val query = dictionarySharedViewModel.searchQuery.value
        if (query.isNullOrBlank()) adapter.setFavorites() else adapter.search(query, true)
    }

    override fun onPause() {
        super.onPause()

        hideKeyboard(requireView(), requireActivity())
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding.recyclerViewDictionaryFavorites.adapter = null
        _binding = null
    }

}