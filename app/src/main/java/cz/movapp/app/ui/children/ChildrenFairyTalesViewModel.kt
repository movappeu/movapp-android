package cz.movapp.app.ui.children

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.liveData
import cz.movapp.app.appModule
import cz.movapp.app.data.FairyTale
import cz.movapp.app.data.MetaFairyTale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ChildrenFairyTalesViewModel(application: Application) : AndroidViewModel(application) {
    private val source = application.appModule().fairyTales

    val fairyTales = liveData(Dispatchers.IO) { emit(source.loadFairyTales()) }

    suspend fun cover(slug: String) = source.cachedCover(slug)
        ?: withContext(Dispatchers.IO) { source.loadCover(slug) }

    data class Story(val metadata: MetaFairyTale, val timeline: FairyTale, val cover: Bitmap?)

    fun story(slug: String) = liveData(Dispatchers.IO) {
        val metadata = source.loadFairyTales().first { it.slug == slug }
        emit(Story(metadata, requireNotNull(source.getFairyTale(slug)), source.loadCover(slug)))
    }
}
