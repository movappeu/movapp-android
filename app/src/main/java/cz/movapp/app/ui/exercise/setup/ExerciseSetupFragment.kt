package cz.movapp.app.ui.exercise.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import cz.movapp.app.BuildConfig
import cz.movapp.app.R
import cz.movapp.app.databinding.FragmentExerciseSetupBinding
import cz.movapp.app.ui.dictionary.DictionaryMetaCategoryData
import cz.movapp.app.ui.exercise.ExerciseConfig
import cz.movapp.app.ui.exercise.ExerciseViewModel
import kotlinx.coroutines.launch
import timber.log.Timber

class ExerciseSetupFragment : Fragment() {

    private lateinit var binding: FragmentExerciseSetupBinding

    private val exerciseViewModel: ExerciseViewModel by activityViewModels()


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentExerciseSetupBinding.inflate(inflater, container, false)

        binding.apply {
            val lengths = listOf(length10, length20, length30).zip(ExerciseConfig.sizeList.toList())
            lengths.forEach { (button, count) ->
                button.text = count.toString()
                if (count == ExerciseConfig.sizeDefault) groupLength.check(button.id)
            }
            // Start needs the category adapter and phrases from the same dictionary.
            start.isEnabled = false
            start.setOnClickListener {
                lifecycleScope.launch {
                    val selectedCategories = (binding.recyclerViewExercise.adapter as ExerciseSetupAdapter).selectedCategories()
                    val numExercises = lengths.firstOrNull { it.first.isChecked }?.second ?: 0
                    val error = when {
                        selectedCategories.isEmpty() -> getString(R.string.exercise_setup_error_select_categories)
                        numExercises == 0 -> getString(R.string.exercise_setup_error_select_length)
                        !exerciseViewModel.prepareExercise(selectedCategories, numExercises) ->
                            getString(R.string.exercise_setup_error_more_topics)
                        else -> null
                    }
                    if (error == null) {
                        binding.error.visibility = View.GONE
                        exerciseViewModel.startNewExercise()
                        findNavController().navigate(R.id.to_play)
                    }
                    else {
                        binding.error.visibility = View.VISIBLE
                        binding.error.text = error
                    }
                }
            }
        }

        exerciseViewModel.dictionary.observe(viewLifecycleOwner) { data ->
            if (BuildConfig.DEBUG) {
                Timber.d("metaCats:\n${data.metaCategories.joinToString("\n")}")
            }
            setupButtons(data.metaCategories)
            binding.start.isEnabled = true
        }

        return binding.root
    }

    private fun setupButtons(metaCategories: List<DictionaryMetaCategoryData>) {

        val items = metaCategories.map {
            ExerciseSetupAdapter.Item(
                topicName(it),
                it.metaCategories
            )
        }

        binding.recyclerViewExercise.adapter = ExerciseSetupAdapter(items)
    }

    // Topic IDs are shared across dictionary files. Labels follow the interface locale.
    private fun topicName(topic: DictionaryMetaCategoryData) = when (topic.id) {
        "rec3szGa8lQjYuHmu" -> getString(R.string.exercise_topic_basics)
        "recc9dFMMaTAnceNp" -> getString(R.string.exercise_topic_city)
        "recUYHnsZAPYR7J2H" -> getString(R.string.exercise_topic_nature)
        "recezTNSU3bjXnkR9" -> getString(R.string.exercise_topic_children)
        "rec3PjGjNinujiOjc" -> getString(R.string.exercise_topic_education)
        "rec5CyU5OvVOmnXuB" -> getString(R.string.exercise_topic_health)
        "recf0uqwveprzjeBc" -> getString(R.string.exercise_topic_work)
        "rec5ljk9hvOjM5oUi" -> getString(R.string.exercise_topic_other)
        else -> topic.nameSource
    }
}
