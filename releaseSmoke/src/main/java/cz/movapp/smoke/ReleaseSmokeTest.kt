package cz.movapp.smoke

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReleaseSmokeTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val app = "cz.movapp.app"
    private val timeout = 60_000L

    @Before
    fun onboard() {
        check(listOf("ro.boot.qemu", "ro.kernel.qemu").any {
            device.executeShellCommand("getprop $it").trim() == "1"
        }) { "Use a dedicated emulator. This test clears Movapp data." }

        // The player updates the screen every 200 ms during playback.
        Configurator.getInstance().waitForIdleTimeout = 500
        assertEquals("Success", device.executeShellCommand("pm clear $app").trim())
        device.executeShellCommand("am start -W -n $app/.MainActivity")
        view("image_flag_cz").click()
        view("text_skip").click()
        view("text_dictionary_from_to")
    }

    private fun openChildren() {
        view("nav_children").click()
        view("recycler_view_children")
    }

    private fun view(id: String): UiObject2 =
        device.wait(Until.findObject(By.res(app, id)), timeout)
            ?: error("Missing $id. Foreground package: ${device.currentPackageName}")

    private fun selectTab(index: Int) {
        // Material marks the selected tab as non-clickable. Use the visible labels.
        val tabs = view("tabs").findObjects(By.text(Regex(".+").toPattern()))
        assertEquals("Expected three children's tabs", 3, tabs.size)
        tabs[index].click()
    }

    @Test
    fun discoverFeatures() {
        view("text_dictionary_from_to").click()
        view("text_from")
        view("text_to")
        device.pressBack()
        view("text_dictionary_from_to")

        view("nav_graph_exercise").click()
        view("text_exercise_name").click()
        assertTrue(view("length_10").isChecked)
        view("start").click()
        view("word")
        assertEquals("1/10", view("counter").text)
        // The first question can have text or audio answers.
        val answer = By.res(Regex("$app:id/(text_exercise_name|check)").toPattern())
        assertTrue("No exercise answers", device.wait(Until.hasObject(answer), timeout))
        view("home").click()
        view("start")

        view("nav_alphabet").click()
        view("text_alphabet_letter")
        openChildren()
        view("image_play_sound_to")
        view("nav_about").click()
        view("settings_native_language")
        view("nav_dictionary").click()
        view("text_dictionary_from_to")
    }

    @Test
    fun memory() {
        openChildren()
        selectTab(1)
        view("memory_game_card").click()
        val cards = device.findObjects(By.res(app, "memory_game_card"))
        assertTrue("Expected at least two cards", cards.size >= 2)
        cards[1].click()
        view("button_memory_game_new_game").click()
        view("memory_game_card")
    }

    @Test
    fun stories() {
        openChildren()
        selectTab(2)
        view("fairy_tale_name_from").click()
        view("fairy_tale_column_text")
        val timer = "fairy_tale_player_current_time"
        assertEquals("00:00", view(timer).text)
        view("fairy_tale_play_button").click()
        val advanced = By.res(app, timer).text(Regex("(?!00:00)\\d{2}:\\d{2}").toPattern())
        assertTrue("Story playback did not advance", device.wait(Until.hasObject(advanced), timeout))
        view("fairy_tale_play_button").click()
        device.pressBack()
        view("fairy_tale_name_from")
    }
}
