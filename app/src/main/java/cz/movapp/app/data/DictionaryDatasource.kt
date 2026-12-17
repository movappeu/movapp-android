package cz.movapp.app.data

import android.content.Context
import cz.movapp.android.createLangAssetsString
import cz.movapp.android.stripDiacritics
import cz.movapp.app.ui.dictionary.DictionaryMetaCategoryData
import cz.movapp.app.ui.dictionary.DictionarySectionsData
import cz.movapp.app.ui.dictionary.DictionaryTranslationsData
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.Locale

object DictionaryDatasource {

    data class Dictionary(
        val sections: List<DictionarySectionsData>,
        val translations: List<DictionaryTranslationsData>,
        val metaCategories: List<DictionaryMetaCategoryData>
    )

    // Dictionary and exercise screens can load the same asset on separate threads.
    // Cache all three lists together so each screen can reuse the parsed file.
    private val cache = ConcurrentHashMap<String, Dictionary>()

    fun load(context: Context, langPair: LanguagePair): Dictionary {
        val key = createLangAssetsString(langPair)
        return cache.getOrPut(key) {
            val json = context.assets.open("$key-dictionary.json").bufferedReader().use {
                JSONObject(it.readText())
            }
            Dictionary(readSections(json), readTranslations(json), readMetaCategories(json))
        }
    }

    private fun readSections(json: JSONObject): List<DictionarySectionsData> {
        val dict = mutableListOf<DictionarySectionsData>()
        val jsonArr = json.getJSONArray("categories")

        for (i in 0 until jsonArr.length()) {
            val jsonObj = jsonArr.getJSONObject(i)

            if (jsonObj.optBoolean("hidden") || jsonObj.optBoolean("metaOnly")) continue

            var phrases = mutableListOf<String>()

            val jsonPhrasesArr = jsonObj.getJSONArray("phrases")

            for (j in 0 until jsonPhrasesArr.length()) {
                phrases.add(jsonPhrasesArr.getString(j))
            }

            val jsonNameObj = jsonObj.getJSONObject("name")

            dict.add(DictionarySectionsData(
                jsonObj.getString("id"),
                jsonNameObj.getString("main"),
                jsonNameObj.getString("source"),
                phrases)
            )
         }

        return dict
    }

    private fun readTranslations(json: JSONObject): List<DictionaryTranslationsData> {
        val translations = mutableListOf<DictionaryTranslationsData>()
        val jsonObj = json.getJSONObject("phrases")

        for (i in jsonObj.keys()) {
            val jsonItemObj = jsonObj.getJSONObject(i)
            val jsonObjMainItem = jsonItemObj.getJSONObject("main")
            val jsonObjSourceItem = jsonItemObj.getJSONObject("source")

            translations.add(
                DictionaryTranslationsData(
                    jsonItemObj.getString("id"),

                    jsonObjMainItem.getString("translation"),
                    jsonObjMainItem.getString("transcription"),
                    stripDiacritics(jsonObjMainItem.getString("translation").lowercase(Locale.getDefault())),
                    jsonObjMainItem.getString("sound_url"),
                    jsonObjMainItem.getString("sound_url").replace("https://data.movapp.eu/", ""),

                    jsonObjSourceItem.getString("translation"),
                    jsonObjSourceItem.getString("transcription"),
                    stripDiacritics(jsonObjSourceItem.getString("translation").lowercase(Locale.getDefault())),
                    jsonObjSourceItem.getString("sound_url"),
                    jsonObjSourceItem.getString("sound_url").replace("https://data.movapp.eu/", "")
                )
            )
        }

        return translations
    }

    private fun readMetaCategories(json: JSONObject): List<DictionaryMetaCategoryData> {
        val dict = mutableListOf<DictionaryMetaCategoryData>()
        val jsonArr = json.getJSONArray("categories")

        for (i in 0 until jsonArr.length()) {
            val jsonObj = jsonArr.getJSONObject(i)

            if (!jsonObj.optBoolean("metaOnly", false)) {
                continue
            }

            val id = jsonObj.getString("id")
            val jsonNameObj = jsonObj.getJSONObject("name")

            val metaCategories = mutableListOf<String>()
            val jsonMetaCatsArr = jsonObj.getJSONArray("metacategories")
            for (j in 0 until jsonMetaCatsArr.length()) {
                metaCategories.add(jsonMetaCatsArr.getString(j))
            }

            dict.add(DictionaryMetaCategoryData(
                id,
                jsonNameObj.getString("main"),
                jsonNameObj.getString("source"),
                metaCategories)
            )
        }

        return dict
    }
}
