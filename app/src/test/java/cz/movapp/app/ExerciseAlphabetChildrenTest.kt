package cz.movapp.app

import android.content.pm.ActivityInfo
import android.view.View
import android.widget.GridView
import android.widget.TextView
import android.view.ViewGroup
import cz.movapp.app.ui.exercise.play.AnswerState
import cz.movapp.app.ui.exercise.play.AudioExercisePlayItem
import cz.movapp.app.ui.exercise.play.ExercisePlayAdapter
import cz.movapp.app.ui.children.ChildrenMemoryGameKeys
import cz.movapp.app.ui.children.ChildrenMemoryGameViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import cz.movapp.app.ui.children.ChildrenMemoryGameAdapter
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import cz.movapp.app.ui.exercise.ExerciseState
import cz.movapp.app.ui.exercise.ExerciseViewModel
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class ExerciseAlphabetChildrenTest : MainActivityTest() {
    private fun MainActivity.open(item: Int, expected: Int) {
        binding.bottomNavigation.selectedItemId = item
        awaitUi(resources.getResourceEntryName(expected)) { findViewById<View>(expected)?.isShown == true }
    }

    @Test
    fun exerciseLengthsSetTheQuestionCounter() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_graph_exercise, R.id.start)
                for ((id, count) in listOf(R.id.length_20 to 20, R.id.length_30 to 30, R.id.length_10 to 10)) {
                    firstRow(R.id.recycler_view_exercise).performClick()
                    val button = findViewById<TextView>(id)
                    assertEquals(count.toString(), button.text.toString())
                    button.performClick()
                    findViewById<View>(R.id.start).performClick()
                    awaitUi("first question") { findViewById<View>(R.id.word)?.isShown == true }
                    assertEquals("1/$count", findViewById<TextView>(R.id.counter).text.toString())
                    findViewById<View>(R.id.home).performClick()
                    awaitUi("setup") { findViewById<View>(R.id.start)?.isShown == true }
                }
            }
        }
    }

    @Test
    fun audioAnswerButtonsDispatchSeparateActions() {
        launchMainActivity().use { controller ->
            val events = mutableListOf<String>()
            val adapter = ExercisePlayAdapter(
                onAnswerSelected = { answer, _ -> events.add("answer ${answer.id}"); AnswerState.CORRECT },
                onPlayNormal = { events.add("normal ${it.id}") },
                onPlaySlow = { events.add("slow ${it.id}") }
            )
            adapter.setData(listOf(AudioExercisePlayItem("phrase", "word")))
            val parent = RecyclerView(controller.get())
            parent.layoutManager = LinearLayoutManager(controller.get())
            val holder = adapter.createViewHolder(parent, adapter.getItemViewType(0))
            adapter.bindViewHolder(holder, 0)
            for (id in listOf(R.id.play_normal, R.id.play_slow, R.id.check)) {
                holder.itemView.findViewById<View>(id).performClick()
            }
            assertEquals(listOf("normal phrase", "slow phrase", "answer phrase"), events)
        }
    }

    @Test
    fun exerciseAnswersAreSelectedByTapAndAudioCanBePlayed() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_graph_exercise, R.id.start)
                firstRow(R.id.recycler_view_exercise).performClick()
                findViewById<View>(R.id.start).performClick()
                awaitUi("exercise answers") { findViewById<RecyclerView>(R.id.recycler_view_exercise)?.adapter?.itemCount == 4 }
                val model = ViewModelProvider(this)[ExerciseViewModel::class.java]
                val question = (model.exerciseState.value as ExerciseState.Exercise).question
                val answers = findViewById<RecyclerView>(R.id.recycler_view_exercise)
                val correctId = question.phrases[question.phraseCorrectIndex].id
                val correctPosition = question.phrases.indexOfFirst { it.id == correctId }
                val wrongPosition = (0 until answers.adapter!!.itemCount).first { it != correctPosition }
                fun answer(position: Int) {
                    answers.scrollToPosition(position)
                    awaitUi("answer $position") { answers.findViewHolderForAdapterPosition(position) != null }
                    val item = answers.findViewHolderForAdapterPosition(position)!!.itemView
                    val check = item.findViewById<View>(R.id.check)
                    if (check != null) {
                        assertTrue(item.findViewById<View>(R.id.play_normal).performClick())
                        assertTrue(item.findViewById<View>(R.id.play_slow).performClick())
                    }
                    assertTrue((check ?: item).performClick())
                }
                repeat(2) {
                    answer(wrongPosition)
                    assertFalse(findViewById<View>(R.id.next).isShown)
                }
                answer(correctPosition)
                assertTrue(findViewById<View>(R.id.next).isShown)
                findViewById<View>(R.id.home).performClick()
                awaitUi("return to exercise setup") { findViewById<View>(R.id.start)?.isShown == true }
            }
        }
    }

    @Test
    fun alphabetCardsHaveFourPixelGapsInBothDirections() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_alphabet, R.id.pager)
                val grid = firstRow(R.id.recycler_view_alphabet).parent as RecyclerView
                awaitUi("second alphabet row") { grid.findViewHolderForAdapterPosition(2) != null }
                fun card(index: Int) = grid.findViewHolderForAdapterPosition(index)!!.itemView
                assertEquals(4, card(1).left - card(0).right)
                assertEquals(4, card(2).top - card(0).bottom)
            }
        }
    }

    @Test
    fun alphabetTabsAndChildDictionaryRowsExposeExamplesAndAudio() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_alphabet, R.id.pager)
                val pager = findViewById<ViewPager2>(R.id.pager)
                val first = firstRow(R.id.recycler_view_alphabet)
                assertTrue(first.isShown)
                assertTrue(first.findViewById<ViewGroup>(R.id.layout_alphabet_examples).childCount > 0)
                first.findViewById<View>(R.id.image_latter_play_sound).performClick()
                val exampleSound = first.findViewById<View>(R.id.layout_alphabet_examples)
                    .findViewById<View>(R.id.image_play_sound_alphabet_example)
                if (exampleSound.visibility == View.VISIBLE) exampleSound.performClick()
                pager.setCurrentItem(1, false)
                awaitUi("second alphabet") { pager.currentItem == 1 }
                assertTrue(firstRow(R.id.recycler_view_alphabet).isShown)
                open(R.id.nav_children, R.id.recycler_view_children)
                val list = findViewById<RecyclerView>(R.id.recycler_view_children)
                awaitUi("children examples") { list.adapter?.itemCount ?: 0 > 2 }
                val row = firstRow(R.id.recycler_view_children)
                assertTrue(row.isShown)
                row.findViewById<View>(R.id.image_play_sound_from).performClick()
                row.findViewById<View>(R.id.image_play_sound_to).performClick()
                val layout = list.layoutManager as LinearLayoutManager
                list.scrollBy(0, list.height * 2)
                val target = layout.findFirstVisibleItemPosition()
                assertTrue("Scroll past the first picture", target > 0)
                val children = findViewById<ViewPager2>(R.id.pager)
                children.setCurrentItem(1, false)
                awaitUi("game") { findViewById<View>(R.id.image_volume)?.isShown == true }
                children.setCurrentItem(0, false)
                awaitUi("dictionary scroll restoration") { layout.findViewByPosition(target) != null }
            }
        }
    }

    @Test
    fun leavingMemoryGameRestoresThePreviousRotationPolicy() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_children, R.id.recycler_view_children)
                val pager = findViewById<ViewPager2>(R.id.pager)
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
                pager.setCurrentItem(1, false)
                awaitUi("portrait game") { requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
                pager.setCurrentItem(0, false)
                awaitUi("restore rotation policy") { requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_USER }
            }
        }
    }

    @Test
    fun completedMemoryGameReplaysBothCardsWithoutChangingTheBoard() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_children, R.id.recycler_view_children)
                findViewById<ViewPager2>(R.id.pager).setCurrentItem(1, false)
                awaitUi("memory cards") { findViewById<GridView>(R.id.grid_view_memory_game)?.count == 16 }
                val grid = findViewById<GridView>(R.id.grid_view_memory_game)
                val adapter = grid.adapter as ChildrenMemoryGameAdapter
                val pairs = (0 until adapter.count).groupBy { adapter.getItem(it).item.id }.values
                val cards = (0 until adapter.count).map {
                    adapter.getView(it, null, grid).findViewById<ImageView>(R.id.memory_game_card)
                }
                pairs.forEach { pair -> pair.forEach { cards[it].performClick() } }
                var plays = 0
                ShadowMediaPlayer.setCreateListener { _, _ -> plays++ }
                try {
                    repeat(2) { pairs.first().forEach { cards[it].performClick() } }
                    assertEquals(4, plays)
                    assertFalse(findViewById<View>(R.id.image_volume).isShown)
                    cards.forEachIndexed { index, card -> assertSame(adapter.getItem(index).drawable, card.drawable) }
                } finally {
                    ShadowMediaPlayer.setCreateListener(null)
                }
            }
        }
    }

    @Test
    fun memoryGameCanMatchMismatchMuteAndRestart() {
        launchMainActivity().use { controller ->
            with(controller.get()) {
                open(R.id.nav_children, R.id.recycler_view_children)
                val pager = findViewById<ViewPager2>(R.id.pager)
                pager.setCurrentItem(1, false)
                awaitUi("memory cards") { findViewById<GridView>(R.id.grid_view_memory_game)?.count == 16 }
                val grid = findViewById<GridView>(R.id.grid_view_memory_game)
                val adapter = grid.adapter as ChildrenMemoryGameAdapter
                val volume = findViewById<ImageView>(R.id.image_volume)
                volume.performClick()
                val store = application.appModule().dataStore
                runBlocking { withTimeout(5000) { store.restoreState(ChildrenMemoryGameKeys.MUTE).first { it == true } } }
                val restored = ChildrenMemoryGameViewModel(application)
                awaitUi("saved mute") { restored.mute.value == true }
                val pairs = (0 until adapter.count).groupBy { adapter.getItem(it).item.id }.values.toList()
                val cards = (0 until adapter.count).map {
                    adapter.getView(it, null, grid).findViewById<ImageView>(R.id.memory_game_card)
                }
                val first = pairs[0][0]
                val mismatch = pairs[1][0]
                cards[first].performClick()
                cards[first].performClick()
                assertSame(adapter.getItem(first).drawable, cards[first].drawable)
                cards[mismatch].performClick()
                cards[first].performClick()
                assertNotSame(adapter.getItem(first).drawable, cards[first].drawable)
                assertNotSame(adapter.getItem(mismatch).drawable, cards[mismatch].drawable)
                for (pair in pairs) {
                    assertTrue(volume.isShown)
                    pair.forEach { cards[it].performClick() }
                    pair.forEach { assertSame(adapter.getItem(it).drawable, cards[it].drawable) }
                }
                assertFalse(volume.isShown)
                ShadowMediaPlayer.setCreateListener { _, _ -> fail("Muted replay started a player") }
                try {
                    cards[first].performClick()
                } finally {
                    ShadowMediaPlayer.setCreateListener(null)
                }
                findViewById<View>(R.id.button_memory_game_new_game).performClick()
                awaitUi("new memory game") { grid.adapter !== adapter && grid.adapter?.count == 16 }
                assertTrue(volume.isShown)
            }
        }
    }
}
