package cz.movapp.app

import android.os.Looper
import org.robolectric.Shadows.shadowOf
import java.time.Duration

// IO and Room run on background threads while Robolectric pauses the UI clock.
fun awaitUi(description: String, ready: () -> Boolean) {
    val deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos()
    do {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(32))
        if (ready()) return
    } while (System.nanoTime() < deadline)
    error("Timed out waiting for $description")
}
