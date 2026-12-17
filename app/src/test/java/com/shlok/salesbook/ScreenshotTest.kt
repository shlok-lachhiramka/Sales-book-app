package com.shlok.salesbook

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.shlok.salesbook.data.PaymentMode
import com.shlok.salesbook.data.SaleEntry
import com.shlok.salesbook.util.Dates
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the real screens with sample data so the UI can be checked without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class ScreenshotTest {

    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun seed() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<SalesBookApp>()
        val repo = app.repository
        val today = Dates.today()
        var t = System.currentTimeMillis()
        fun e(date: String, item: String, q: Double, a: Double, m: PaymentMode) =
            SaleEntry(date = date, itemName = item, quantity = q, amount = a, payment = m, createdAt = t++)
        listOf(
            e(today, "School Bag", 2.0, 900.0, PaymentMode.CASH),
            e(today, "Lunch Box", 1.0, 250.0, PaymentMode.ONLINE),
            e(today, "Water Bottle", 3.0, 450.0, PaymentMode.CASH),
            e(today, "पानी की बोतल", 1.0, 120.0, PaymentMode.ONLINE),
            e(today, "Trolley Bag", 1.0, 1850.0, PaymentMode.ONLINE),
            e(today, "Pencil Box", 4.0, 320.0, PaymentMode.CASH),
        ).forEach { repo.addSale(it) }
        for (d in 1L..4L) {
            val date = Dates.shift(today, -d)
            repo.addSale(e(date, "School Bag", 1.0, 450.0 * d, PaymentMode.CASH))
            repo.addSale(e(date, "Purse", 2.0, 300.0, PaymentMode.ONLINE))
            repo.closeDay(date)
        }
    }

    private fun settle() {
        rule.waitForIdle(); Thread.sleep(400); rule.waitForIdle()
    }

    @Test fun screens() {
        seed(); settle()
        val app = ApplicationProvider.getApplicationContext<SalesBookApp>()
        println("DIAG sales today in DB: " + runBlocking { app.repository.salesFor(Dates.today()).size })
        rule.onRoot().captureRoboImage("../screenshots/0-first-frame.png")
        println("DIAG tree: " + rule.onRoot().printToString(maxDepth = 6).take(3000))
        rule.waitUntil(5_000) { rule.onAllNodesWithText("School Bag").fetchSemanticsNodes().isNotEmpty() }
        settle()
        rule.onRoot().captureRoboImage("../screenshots/1-sale-sheet.png")

        rule.onNodeWithText("End sale day").performClick(); settle()
        rule.onRoot().captureRoboImage("../screenshots/2-end-day.png")
        rule.onNodeWithText("Not yet").performClick(); settle()

        rule.onNodeWithText("School Bag").performClick(); settle()
        rule.onRoot().captureRoboImage("../screenshots/3-edit-sale.png")
        rule.activity.onBackPressedDispatcher.onBackPressed(); settle()

        rule.onNodeWithText("History").performClick(); settle()
        rule.onRoot().captureRoboImage("../screenshots/4-history.png")
        rule.onNodeWithText("Months").performClick(); settle()
        rule.onRoot().captureRoboImage("../screenshots/5-months.png")

        rule.onNodeWithText("Settings").performClick(); settle()
        rule.onRoot().captureRoboImage("../screenshots/6-settings.png")
    }
}
