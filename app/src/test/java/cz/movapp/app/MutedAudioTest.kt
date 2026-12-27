package cz.movapp.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import cz.movapp.android.playSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowToast
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class MutedAudioTest : MainActivityTest() {
    private val app get() = RuntimeEnvironment.getApplication()
    private val audio get() = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Test
    fun mutedClipsKeepPlayingAndRapidTapsShareOneNotice() {
        fun play() {
            val player = checkNotNull(playSound(app, "memory-game-sounds/card_flip.mp3"))
            assertTrue(player.isPlaying)
            player.release()
        }
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0)
        play()
        assertEquals(0, ShadowToast.shownToastCount())
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        repeat(2) { play() }
        assertEquals(1, ShadowToast.shownToastCount())
        assertEquals(app.getString(R.string.media_volume_muted), ShadowToast.getTextOfLatestToast())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))
        play()
        assertEquals(2, ShadowToast.shownToastCount())
    }

    @Test
    fun mutedStoryWarnsOnPlaybackButNotDuringPreparation() {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        val request = Intent(app, MediaPlayerForegroundService::class.java)
            .putExtra("slug", "husy-lebedi")
            .putExtra("fileName", "stories/husy-lebedi/cs.mp3")
            .putExtra("fromName", "Гуси-лебеді")
            .putExtra("toName", "Husy-labutě")
        val service = Robolectric.buildService(MediaPlayerForegroundService::class.java, request).create()
        try {
            service.startCommand(0, 1)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            assertEquals(0, ShadowToast.shownToastCount())
            LocalBroadcastManager.getInstance(app).sendBroadcastSync(
                Intent("MediaPlayerState").putExtra("state", "start")
            )
            assertEquals(app.getString(R.string.media_volume_muted), ShadowToast.getTextOfLatestToast())
        } finally {
            service.destroy()
        }
    }
}
