package com.wateera.app

import android.os.Build
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 100% Free Automated Emulator QA Audit for Wateera Neo (no paid LLM API keys required).
 * Launches MainActivity, walks through Onboarding & every primary tab/sub-screen,
 * captures PNG screenshots to /sdcard/Download/wateera_qa/, and fails on any uncaught crash.
 */
@RunWith(AndroidJUnit4::class)
class WateeraEmulatorAuditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun saveShot(device: UiDevice, dir: File, name: String) {
        composeRule.waitForIdle()
        Thread.sleep(900)
        val out = File(dir, "$name.png")
        device.takeScreenshot(out)
    }

    private fun clickFirstIfExists(vararg labels: String): Boolean {
        for (label in labels) {
            val byText = composeRule.onAllNodesWithText(label, substring = true, ignoreCase = true)
            if (byText.fetchSemanticsNodes().isNotEmpty()) {
                runCatching { byText[0].performClick() }.onSuccess {
                    composeRule.waitForIdle()
                    return true
                }
            }
            val byDesc = composeRule.onAllNodesWithContentDescription(label, substring = true, ignoreCase = true)
            if (byDesc.fetchSemanticsNodes().isNotEmpty()) {
                runCatching { byDesc[0].performClick() }.onSuccess {
                    composeRule.waitForIdle()
                    return true
                }
            }
        }
        return false
    }

    @Test
    fun auditAllPrimaryScreensAndCaptureScreenshots() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(inst)
        val dir = File("/sdcard/Download/wateera_qa").apply { mkdirs() }

        // Allow splash animation to finish cleanly
        Thread.sleep(2600)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { device.executeShellCommand("pm grant ${inst.targetContext.packageName} android.permission.POST_NOTIFICATIONS") }
        }

        // 1. Initial launch (Onboarding or Today)
        saveShot(device, dir, "01_launch_screen")

        // Pass onboarding if shown
        clickFirstIfExists("Skip", "تخطّي", "Get Started", "ابدأ", "Enter Wateera", "دخول")
        Thread.sleep(700)
        saveShot(device, dir, "02_today_dashboard")

        // 2. Primary bottom navigation capsule tabs
        clickFirstIfExists("Calendar", "التقويم")
        saveShot(device, dir, "03_calendar_tab")

        clickFirstIfExists("Insights", "الإحصائيات")
        saveShot(device, dir, "04_insights_tab")

        clickFirstIfExists("Settings", "الإعدادات")
        saveShot(device, dir, "05_settings_tab")

        // 3. Return to Today & open sub-screens via pastel quick-action tiles / header
        clickFirstIfExists("Today", "اليوم")
        if (clickFirstIfExists("Focus", "التركيز")) {
            saveShot(device, dir, "06_focus_screen")
            device.pressBack()
        }

        if (clickFirstIfExists("Notebook", "الدفتر")) {
            saveShot(device, dir, "07_notebook_screen")
            device.pressBack()
        }

        if (clickFirstIfExists("Life Hub", "مركز الحياة")) {
            saveShot(device, dir, "08_life_hub_screen")
            device.pressBack()
        }

        if (clickFirstIfExists("Search", "بحث")) {
            saveShot(device, dir, "09_search_screen")
            device.pressBack()
        }

        saveShot(device, dir, "10_final_today_state")
    }
}
