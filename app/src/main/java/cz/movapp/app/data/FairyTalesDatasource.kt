package cz.movapp.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.WorkerThread
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.IOException

data class MetaFairyTaleTitle(
    @SerializedName("cs") val cs: String? = null,
    @SerializedName("uk") val uk: String? = null,
    @SerializedName("sk") val sk: String? = null,
) {
    fun getValue(lang: String): String? = when (lang) {
        "cs" -> cs
        "uk" -> uk
        "sk" -> sk
        else -> null
    }
}

data class MetaFairyTale(
    @SerializedName("title") val title: MetaFairyTaleTitle,
    @SerializedName("slug") val slug: String,
    @SerializedName("duration") val duration: String,
    @SerializedName("origin") val origin: String,
    @SerializedName("supportedLanguages") val supportedLanguages: List<String>,
)

data class MetaFairyTales(
    @SerializedName("stories") val stories: List<MetaFairyTale>? = null
)

data class Column(
    @SerializedName("text") val text: String,
    @SerializedName("start") val start: Float,
    @SerializedName("end") val end: Float,
)

data class TimeData(
    @SerializedName("cs") val cs: Column,
    @SerializedName("uk") val uk: Column,
    @SerializedName("sk") val sk: Column,
) {
    fun getValue(lang: String): Column? = when (lang) {
        "cs" -> cs
        "uk" -> uk
        "sk" -> sk
        else -> null
    }
}

data class FairyTale(
    @SerializedName("timeline") val sections: List<TimeData>? = null
) {
    fun positionAt(seconds: Float, language: Language): Int =
        sections.orEmpty().indexOfFirst { row ->
            val line = row.getValue(language.langCode)
            line != null && seconds >= line.start && seconds <= line.end
        }

    fun timestampAt(index: Int, language: Language): Float =
        sections?.getOrNull(index)?.getValue(language.langCode)?.start ?: 0f
}

class FairyTalesDatasource(private val context: Context) {
    private val gson = Gson()
    private val stories by lazy {
        context.assets.open("stories/metadata.json").bufferedReader().use {
            gson.fromJson(it, MetaFairyTales::class.java).stories.orEmpty()
        }
    }
    private val covers = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    @WorkerThread
    fun loadFairyTales() = stories

    @WorkerThread
    fun getFairyTale(slug: String): FairyTale? {
        if (stories.none { it.slug == slug }) return null
        return context.assets.open("stories/$slug/metadata.json").bufferedReader().use {
            gson.fromJson(it, FairyTale::class.java)
        }
    }

    fun cachedCover(slug: String): Bitmap? = covers.get(slug)

    @WorkerThread
    fun loadCover(slug: String): Bitmap? {
        cachedCover(slug)?.let { return it }
        return try {
            context.assets.open("images/android/$slug/$slug.webp").use {
                BitmapFactory.decodeStream(it)?.also { bitmap -> covers.put(slug, bitmap) }
            }
        } catch (_: IOException) {
            null
        }
    }
}
