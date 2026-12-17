package cz.movapp.app.ui.dictionary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import cz.movapp.app.MainViewModel
import cz.movapp.app.databinding.FragmentDictionaryPhraseSectionsBinding

class DictionaryPhraseSectionsFragment : Fragment() {

    private var _binding: FragmentDictionaryPhraseSectionsBinding? = null
    private val binding get() = _binding!!


    private val dictionarySharedViewModel by dictionaryViewModels()

    private val mainSharedViewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentDictionaryPhraseSectionsBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val recyclerView = binding.recyclerViewDictionarySections
        recyclerView.setHasFixedSize(true)

        dictionarySharedViewModel.sections.observe(viewLifecycleOwner) {
            recyclerView.adapter = it

            dictionarySharedViewModel.sections.value?.onItemClicked = { item ->
                dictionarySharedViewModel.translationsIds.value = ArrayList(item.phrases_ids)
                findNavController()
                    .navigate(DictionaryPhraseSectionsFragmentDirections.toSectionDetail())
            }
        }

        mainSharedViewModel.selectedLanguage.observe(viewLifecycleOwner, dictionarySharedViewModel::onLanguageChanged)

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding.recyclerViewDictionarySections.adapter = null
        dictionarySharedViewModel.sections.value?.onItemClicked = {}
        _binding = null
    }
}