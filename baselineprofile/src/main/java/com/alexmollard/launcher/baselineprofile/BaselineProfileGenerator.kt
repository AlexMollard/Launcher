package com.alexmollard.launcher.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Records the code Launcher runs on start, Home gestures, Your space, Apps scrolling and Pins. Run: ./gradlew :app:generateBaselineProfile */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test fun generate() = rule.collect(packageName = "com.alexmollard.launcher", includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        device.findObject(By.text("Skip"))?.click()
        device.waitForIdle()
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 10, h / 2, w * 9 / 10, h / 2, 20)
        device.wait(Until.hasObject(By.text("Your space")), 3_000)
        device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 15)
        device.pressBack(); device.waitForIdle()
        device.swipe(w / 5, h * 9 / 10, w / 5, h / 3, 15)
        device.wait(Until.hasObject(By.text("Recents")), 3_000)
        repeat(3) { device.swipe(w / 2, h * 8 / 10, w / 2, h * 2 / 10, 10); device.waitForIdle() }
        repeat(3) { device.swipe(w / 2, h * 2 / 10, w / 2, h * 8 / 10, 10); device.waitForIdle() }
        device.pressBack(); device.waitForIdle()
        device.swipe(w * 9 / 10, h / 2, w / 10, h / 2, 20)
        device.wait(Until.hasObject(By.text("Pins")), 3_000)
        device.pressBack(); device.waitForIdle()
    }
}
