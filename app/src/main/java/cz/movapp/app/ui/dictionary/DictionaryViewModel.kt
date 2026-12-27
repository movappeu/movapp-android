package cz.movapp.app.ui.dictionary

import android.app.Application
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.movapp.app.FavoritesViewModel
import cz.movapp.app.FavoritesViewModelFactory
import cz.movapp.app.data.DictionaryDatasource
import cz.movapp.app.data.FavoritesDatabase
import cz.movapp.app.data.LanguagePair
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Any nested destination can be restored before its parent requests the models.
fun Fragment.dictionaryViewModels(): Lazy<DictionaryViewModel> {
    val favorites by activityViewModels<FavoritesViewModel> {
        FavoritesViewModelFactory(FavoritesDatabase.getDatabase(requireContext()).favoritesDao())
    }
    return activityViewModels {
        viewModelFactory {
            initializer {
                DictionaryViewModel(requireActivity().application, favorites, createSavedStateHandle())
            }
        }
    }
}

class DictionaryViewModel(
    private val app: Application,
    val favoritesViewModel: FavoritesViewModel,
    state: SavedStateHandle,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AndroidViewModel(app) {
    val sections = MutableLiveData<DictionaryPhraseSectionsAdapter>()
    val translations = MutableLiveData<DictionaryPhraseSectionDetailAdapter>()
    val translationsSearches = MutableLiveData<DictionaryPhrasesSearchAllAdapter>()
    val favoritesSearches = MutableLiveData<DictionaryPhrasesSearchAllAdapter>()
    // Save only the selection and query. Android can restore them before the dictionary loads.
    val translationsIds = state.getLiveData("translationIds", arrayListOf<String>())
    val searchQuery = state.getLiveData<String>("searchQuery")

    private var requestedLanguage: LanguagePair? = null
    private var loadJob: Job? = null

    fun onLanguageChanged(lang: LanguagePair) {
        if (lang == requestedLanguage) return
        requestedLanguage = lang
        // A slow load for the previous language must not replace the new results.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Keep file reads, JSON parsing and search key generation off the UI thread.
            val data = withContext(ioDispatcher) {
                DictionaryDatasource.load(app, lang)
            }
            sections.value = DictionaryPhraseSectionsAdapter(data.sections, lang)
            translations.value = DictionaryPhraseSectionDetailAdapter(data.translations, favoritesViewModel, lang)
            translationsSearches.value = DictionaryPhrasesSearchAllAdapter(app, data.translations, favoritesViewModel, lang)
            favoritesSearches.value = DictionaryPhrasesSearchAllAdapter(app, data.translations, favoritesViewModel, lang)
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }
}
