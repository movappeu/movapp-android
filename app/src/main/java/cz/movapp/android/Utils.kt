package cz.movapp.android

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import cz.movapp.app.App
import cz.movapp.app.R
import cz.movapp.app.data.LanguagePair
import java.text.Normalizer


private const val MUTED_NOTICE_INTERVAL_MS = 5_000L

// Card taps and their reward sounds can start several players in quick succession.
internal class MutedVolumeNotice {
    private var lastNotice = -MUTED_NOTICE_INTERVAL_MS

    fun showIfMuted(context: Context) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) != 0) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastNotice < MUTED_NOTICE_INTERVAL_MS) return
        lastNotice = now
        Toast.makeText(context, R.string.media_volume_muted, Toast.LENGTH_SHORT).show()
    }
}

internal fun MediaPlayer.startWithVolumeCheck(context: Context) {
    start()
    val app = context.applicationContext as App
    app.mutedVolumeNotice.showIfMuted(app)
}

/**
 * @return null if failed
 */
fun playSound(
    context: Context,
    assetFileName: String,
    playbackSpeed: Float = 1.0f
): MediaPlayer? {
    val afd: AssetFileDescriptor = context.assets.openFd(assetFileName)
    var player: MediaPlayer? = MediaPlayer()
    player?.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length);
    afd.close()

    player?.setOnCompletionListener { mp ->
        mp?.reset()
        mp?.release()
        player = null
    }
    player?.prepare()
    // FIXME will not work on lower Android versions
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        player?.playbackParams?.apply {
            speed = playbackSpeed
            player?.playbackParams = this
        }
    }
    player?.startWithVolumeCheck(context)

    return player
}

fun hideKeyboard(view: View, activity: FragmentActivity?) {
    val inputMethodManager =
        activity?.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    inputMethodManager.hideSoftInputFromWindow(view.windowToken, 0)
}

fun createLangAssetsString(langPair: LanguagePair): String {
    return if (langPair.isReversed) {
        "${langPair.from.langCode}-${langPair.to.langCode}"
    } else {
        "${langPair.to.langCode}-${langPair.from.langCode}"
    }
}

// Reuse the pattern because each phrase needs a search key in both languages.
private val combiningMarks = Regex("\\p{InCombiningDiacriticalMarks}+")

fun stripDiacritics(input: String): String =
    Normalizer.normalize(input, Normalizer.Form.NFD).replace(combiningMarks, "")
