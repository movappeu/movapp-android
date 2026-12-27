package cz.movapp.app.ui.children

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import cz.movapp.app.MainViewModel
import cz.movapp.app.databinding.FragmentChildrenFairyTalesSelectionBinding

class ChildrenFairyTalesFragment : Fragment() {

    private var _binding: FragmentChildrenFairyTalesSelectionBinding? = null

    private val mainSharedViewModel: MainViewModel by activityViewModels()
    private val childrenFairyTalesViewModel: ChildrenFairyTalesViewModel by activityViewModels()

    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChildrenFairyTalesSelectionBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val recyclerView = binding.recyclerViewChildrenFairyTales

        recyclerView.setHasFixedSize(true)
        childrenFairyTalesViewModel.fairyTales.observe(viewLifecycleOwner) { stories ->
            mainSharedViewModel.selectedLanguage.observe(viewLifecycleOwner) { language ->
                recyclerView.adapter = ChildrenFairyTalesAdapter(
                    stories, language, viewLifecycleOwner.lifecycleScope, childrenFairyTalesViewModel::cover
                ) { slug ->
                    findNavController().navigate(ChildrenFragmentDirections.toFairyTalePlayer(slug))
                }
            }
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.recyclerViewChildrenFairyTales.adapter = null
        _binding = null
    }
}