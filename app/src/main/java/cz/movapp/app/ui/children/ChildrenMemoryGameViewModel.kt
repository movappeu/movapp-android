package cz.movapp.app.ui.children

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import cz.movapp.app.App
import cz.movapp.app.appModule
import cz.movapp.app.data.ChildrenDatasource
import cz.movapp.app.data.LanguagePair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class ChildrenMemoryGameViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext

    private fun appModule() = getApplication<App>().appModule()

    val mute = MutableLiveData<Boolean>().apply { value = false }

    val edgeSize = 4

    lateinit var discovered: List<MutableList<Boolean>>

    private val source = ChildrenDatasource()
    private val sourceLock = Mutex()
    private var loading: Job? = null
    val memoryGameAdapter = MutableLiveData<ChildrenMemoryGameAdapter>()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val storedMute =
                appModule().dataStore.restoreState(ChildrenMemoryGameKeys.MUTE)

            val muteValue = storedMute.first()
            withContext(Dispatchers.Main) {
                muteValue?.let { mute.value = it }
            }
        }
    }

    private suspend fun loadCards(language: LanguagePair): MutableList<MemoryGameGridViewData> {
        val words = sourceLock.withLock { source.loadChildren(context, language) }
        val cards = mutableListOf<MemoryGameGridViewData>()
        for (word in words.shuffled().take(edgeSize * edgeSize / 2)) {
            currentCoroutineContext().ensureActive()
            val image = try {
                context.assets.open(word.image_path).use { Drawable.createFromStream(it, null) }
            } catch (_: IOException) {
                null
            }
            // Each ImageView needs its own drawable, but the pair can share bitmap data.
            for (mainSound in listOf(true, false)) {
                val index = cards.size
                val drawable = if (mainSound) image else image?.constantState?.newDrawable(context.resources)
                cards.add(MemoryGameGridViewData(index % edgeSize, index / edgeSize, word, mainSound, drawable))
            }
        }
        cards.shuffle()
        return cards
    }

    fun createNewGame(lanPair: LanguagePair) {
        loading?.cancel()
        loading = viewModelScope.launch {
            val cards = withContext(Dispatchers.IO) { loadCards(lanPair) }
            discovered = List(edgeSize) { MutableList(edgeSize) { false } }
            memoryGameAdapter.value = ChildrenMemoryGameAdapter(cards)
        }
    }

    fun toggleVolume() {
        mute.value = !mute.value!!
    }

    fun store() {
        appModule().dataStore.saveState(
            ChildrenMemoryGameKeys.MUTE,
            mute.value!!
        )
    }

    override fun onCleared() {
        store()
    }
}