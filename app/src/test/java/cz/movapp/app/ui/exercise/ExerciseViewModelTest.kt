package cz.movapp.app.ui.exercise

import cz.movapp.app.awaitUi
import cz.movapp.app.ui.exercise.play.AnswerState
import cz.movapp.app.ui.exercise.play.TextExercisePlayItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class ExerciseViewModelTest {

    private fun start(length: Int): ExerciseViewModel {
        val model = ExerciseViewModel()
        awaitUi("exercise dictionary") { model.dictionary.value != null }
        val sections = model.dictionary.value!!.sections.map { it.id }.toMutableList()
        model.prepareExercise(sections, length)
        model.startNewExercise()
        return model
    }

    @Test
    fun answersAdvanceAndFinishAfterOneQuestion() {
        val viewModel = start(1)
        val active = viewModel.exerciseState.value as ExerciseState.Exercise
        val correct = active.question.phrases[active.question.phraseCorrectIndex]
        val wrong = active.question.phrases.first { it.id != correct.id }

        assertEquals(AnswerState.WRONG, viewModel.onAnswerSelected(TextExercisePlayItem(wrong.id, wrong.main_translation)))
        assertTrue(viewModel.exerciseState.value is ExerciseState.Exercise)
        assertEquals(AnswerState.CORRECT, viewModel.onAnswerSelected(TextExercisePlayItem(correct.id, correct.main_translation)))
        assertSame(ExerciseState.Complete, viewModel.exerciseState.value)

        viewModel.onNextButtonClick()
        assertSame(ExerciseState.End, viewModel.exerciseState.value)
    }

    @Test
    fun restartCreatesFirstQuestionAndRetainsRequestedLength() {
        for (length in listOf(5, 10)) {
            val model = start(length)
            model.onNextButtonClick()
            model.restartExercise()
            repeat(length) {
                val state = model.exerciseState.value as ExerciseState.Exercise
                assertEquals(4, state.question.phrases.size)
                model.onNextButtonClick()
            }
            assertSame(ExerciseState.End, model.exerciseState.value)
        }
    }

    @Test
    fun shortSectionsSupplyEachOtherWithEligiblePhrases() {
        val model = ExerciseViewModel()
        awaitUi("dictionary") { model.dictionary.value != null }
        val dictionary = model.dictionary.value!!
        val eligible = dictionary.translations.filter {
            it.main_translation.trim().count { ch -> ch == ' ' } < 2
        }.map { it.id }.toSet()
        val small = dictionary.sections.filter { section ->
            section.phrases_ids.count { it in eligible } in 1 until 20
        }
        val allowed = small.flatMap { it.phrases_ids }.toSet().intersect(eligible)
        assertTrue("Need at least 20 eligible phrases across sections", allowed.size >= 20)
        model.prepareExercise(small.map { it.id }.toMutableList(), 5)
        model.startNewExercise()
        repeat(5) {
            val state = model.exerciseState.value as ExerciseState.Exercise
            assertEquals(4, state.question.phrases.size)
            assertTrue(state.question.phrases.all { it.id in allowed })
            model.onNextButtonClick()
        }
        assertSame(ExerciseState.End, model.exerciseState.value)
    }

    @Test
    fun everySelectableCategoryCanSupplyTheLongestExercise() {
        for (pair in cz.movapp.app.data.LanguagePair.values()) {
            val data = cz.movapp.app.data.DictionaryDatasource.load(
                org.robolectric.RuntimeEnvironment.getApplication(), pair
            )
            val eligible = data.translations.filter {
                it.main_translation.trim().count { c -> c == ' ' } < 2
            }.map { it.id }.toSet()
            for (category in data.metaCategories) {
                val choices = data.sections.filter { it.id in category.metaCategories }
                    .flatMap { it.phrases_ids }.toSet().intersect(eligible)
                assertTrue("$pair ${category.id} has only ${choices.size} choices", choices.size >= 40)
            }
        }
    }
}
