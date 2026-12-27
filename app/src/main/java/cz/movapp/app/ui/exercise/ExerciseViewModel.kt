package cz.movapp.app.ui.exercise

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import cz.movapp.android.playSound
import cz.movapp.app.App
import cz.movapp.app.BuildConfig
import cz.movapp.app.data.DictionaryDatasource
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.ui.dictionary.DictionaryTranslationsData
import cz.movapp.app.ui.exercise.play.AnswerState
import cz.movapp.app.ui.exercise.play.ExercisePlayItem
import timber.log.Timber
import kotlin.random.Random

class ExerciseViewModel(private val random: Random = Random.Default) : ViewModel() {

    private val _dictionary = MutableLiveData<DictionaryDatasource.Dictionary>()
    val dictionary: LiveData<DictionaryDatasource.Dictionary> = _dictionary

    init {
        viewModelScope.launch {
            val loadedDictionary: DictionaryDatasource.Dictionary = withContext(Dispatchers.IO) {
                DictionaryDatasource.load(App.ctx, LanguagePair.getDefault())
            }
            _dictionary.value = loadedDictionary
        }
    }

    private val _exerciseState = MutableLiveData<ExerciseState>()
    val exerciseState: LiveData<ExerciseState> = _exerciseState

    private val level: Level = levels[0]

    private lateinit var exercise: ExerciseData

    private var currentExerciseIndex: Int = 0
    private var currentExerciseType: ExerciseType = ExerciseType.random()

    // startup params
    private lateinit var selectedCategories: MutableList<String>
    private var numQuestions: Int = 0


    fun prepareExercise(
        selectedCategories: MutableList<String>,
        numQuestions: Int
    ): Boolean {
        if (selectedCategories.isEmpty()) return false

        val category = selectedCategories.random(random)

        val data = checkNotNull(dictionary.value)
        val sections = data.sections

        val section = sections.find { category.contentEquals(it.id) }

        val translations = data.translations

        val phrases = mutableListOf<DictionaryTranslationsData>()
        fillPhrases(phrases, section?.phrases_ids, translations)

        Timber.d("numPhrases matching word limit ${phrases.size}")

        val numRequiredPhrases = level.choiceLimit * numQuestions
        if (phrases.size < numRequiredPhrases) {
            Timber.i("out of required phrases count ${phrases.size} < $numRequiredPhrases")

            val numberOfPhrasesToFill = numRequiredPhrases - phrases.size

            val fillPhrasesIDs = sections
                .filter { selectedCategories.contains(it.id) && it.id != category }
                .map { it.phrases_ids }
                .flatten()
                .shuffled(random)

            fillPhrases(phrases, fillPhrasesIDs, translations, numberOfPhrasesToFill)
        }

        // A small topic can run out of phrases before a long session ends.
        // Refill between questions so a choice cannot appear twice in one question.
        val pool = phrases.distinctBy { it.id }
        if (pool.size < level.choiceLimit) return false
        this.selectedCategories = selectedCategories
        this.numQuestions = numQuestions
        val remaining = pool.toMutableList()
        val questions = List(numQuestions) {
            if (remaining.size < level.choiceLimit) {
                remaining.addAll(pool.filterNot { it in remaining })
            }
            val choices = List(level.choiceLimit) {
                remaining.removeAt(random.nextInt(remaining.size))
            }
            Question(random.nextInt(choices.size), choices)
        }

        exercise = ExerciseData(
            numQuestions,
            questions
        )
        return true
    }

    private fun fillPhrases(phrases: MutableList<DictionaryTranslationsData>, phrasesIds: List<String>?, translations: List<DictionaryTranslationsData>, limit: Int? = null) {
        var addedPhrases = 0
        run loop@{
            phrasesIds?.forEach { phraseId ->
                translations.find {
                    phraseId.contentEquals(it.id)
                }?.let {
                    val numWords = it.main_translation.trim().count { it == ' ' } + 1
                    if (numWords >= level.wordLimitMin && numWords <= level.wordLimitMax) {
                        phrases.add(it)
                        addedPhrases++
                    }
                }

                limit?.takeIf { addedPhrases >= it }?.let {
                    return@loop
                }
            }
        }
    }

    fun startNewExercise(type: ExerciseType = ExerciseType.random()) {
        currentExerciseIndex = 0
        currentExerciseType = type
        showQuestion()
    }

    private fun showQuestion() {
        _exerciseState.value = ExerciseState.Exercise(
            currentExerciseType,
            exercise.questions[currentExerciseIndex],
            currentExerciseIndex + 1,
            exercise.numExercises
        )
    }

    fun restartExercise() {
        if (prepareExercise(selectedCategories, numQuestions)) startNewExercise()
    }

    fun onAnswerSelected(answer: ExercisePlayItem): AnswerState {
        val question = exercise.questions[currentExerciseIndex]
        val correctAnswer = question.phrases[question.phraseCorrectIndex]
        if (answer.id == correctAnswer.id) {
            _exerciseState.value = ExerciseState.Complete
            return AnswerState.CORRECT
        }
        return AnswerState.WRONG
    }

    fun onNextButtonClick() {
        currentExerciseIndex++
        if (currentExerciseIndex >= exercise.numExercises) {
            // end of game
            _exerciseState.value = ExerciseState.End
        } else {
            showQuestion()
        }
    }

    fun playLocalSound(context: Context, localId: String, playbackSpeed: Float = 1.0f) {
        val question = exercise.questions[currentExerciseIndex]
        val phrase = question.phrases.firstOrNull { it.id == localId } ?: return
        val toPlay = phrase.source_sound_local
        Timber.d("toPlay $toPlay")
        playSound(context, toPlay, playbackSpeed)
    }
}
