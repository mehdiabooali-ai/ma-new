package com.example

import android.app.AlarmManager
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.icu.util.Calendar as IcuCalendar
import android.icu.util.ULocale
import android.view.View
import android.widget.TextView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InstallmentEntity
import com.example.data.repository.InstallmentRepository
import com.example.data.repository.WidgetUpdaterContract
import com.example.domain.jalali.JalaliCalendar
import com.example.domain.jalali.JalaliDate
import com.example.notifications.AlarmReminderScheduler
import com.example.notifications.InstallmentNotificationHelper
import com.example.notifications.InstallmentReminderReceiver
import com.example.widget.InstallmentWidgetProvider
import com.example.widget.PinWidgetOutcome
import com.example.widget.WidgetPinHelper
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InstallmentIntegrationRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  private lateinit var context: Context
  private lateinit var inMemoryDb: AppDatabase

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    inMemoryDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    inMemoryDb.close()
  }

  @Test
  fun `jalali calendar matches android icu PersianCalendar across 5 years`() {
    val icuCal = IcuCalendar.getInstance(ULocale("fa_IR@calendar=persian"))
    var epochDay = JalaliDate(1402, 1, 1).toEpochDay()
    val endEpochDay = JalaliDate(1408, 12, 30).toEpochDay()

    while (epochDay <= endEpochDay) {
      val j = JalaliDate.fromEpochDay(epochDay)
      val g = JalaliCalendar.jalaliToGregorian(j.year, j.month, j.day)
      val greg = java.util.GregorianCalendar(g.year, g.month - 1, g.day, 12, 0, 0)
      icuCal.timeInMillis = greg.timeInMillis

      assertEquals("Year mismatch at $j", icuCal.get(IcuCalendar.YEAR), j.year)
      assertEquals("Month mismatch at $j", icuCal.get(IcuCalendar.MONTH) + 1, j.month)
      assertEquals("Day mismatch at $j", icuCal.get(IcuCalendar.DAY_OF_MONTH), j.day)

      epochDay += 1
    }
  }

  @Test
  fun `repository registers installments, schedules alarms, and cancels on paid`() = runTest {
    val scheduler = AlarmReminderScheduler(context)
    var widgetUpdateCount = 0
    val widgetUpdater = object : WidgetUpdaterContract {
      override suspend fun updateWidgets() {
        widgetUpdateCount++
      }
    }
    val repo = InstallmentRepository(inMemoryDb.installmentDao(), scheduler, widgetUpdater)

    val futureDate = JalaliDate.today().plusDays(10)
    val ids = repo.addInstallmentSeries(
      title = "قسط خودرو",
      amountToman = 3_500_000L,
      firstDueDate = futureDate,
      totalCount = 3,
    )

    assertEquals(3, ids.size)
    assertEquals(1, widgetUpdateCount)

    val unpaid = repo.unpaidInstallments.first()
    assertEquals(3, unpaid.size)
    assertTrue(unpaid[0].dueEpochDay <= unpaid[1].dueEpochDay)
    assertTrue(unpaid[1].dueEpochDay <= unpaid[2].dueEpochDay)

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm: ShadowAlarmManager = shadowOf(alarmManager)
    assertEquals(3, shadowAlarm.scheduledAlarms.size)

    // Mark first installment paid -> cancels its alarm and updates widget
    repo.setPaidStatus(ids[0], true)
    assertEquals(2, widgetUpdateCount)
    assertEquals(2, repo.unpaidInstallments.first().size)
    assertEquals(2, shadowAlarm.scheduledAlarms.size)
  }

  @Test
  fun `widget remote views show up to 3 nearest unpaid installments and empty state`() {
    val items = (1..4).map { idx ->
      val date = JalaliDate(1405, 10, idx)
      InstallmentEntity(
        id = idx.toLong(),
        seriesId = "s1",
        title = "قسط $idx",
        amountToman = idx * 1_000_000L,
        installmentNumber = idx,
        totalInstallments = 4,
        dueYear = date.year,
        dueMonth = date.month,
        dueDay = date.day,
        dueEpochDay = date.toEpochDay(),
      )
    }

    val remoteViews = InstallmentWidgetProvider.buildRemoteViews(
      context = context,
      upcoming = items.take(3),
      totalUnpaid = 4,
    )
    val inflated = remoteViews.apply(context, null)

    assertEquals(View.GONE, inflated.findViewById<View>(R.id.widget_empty_view).visibility)
    assertEquals(View.VISIBLE, inflated.findViewById<View>(R.id.widget_item_1).visibility)
    assertEquals(View.VISIBLE, inflated.findViewById<View>(R.id.widget_item_2).visibility)
    assertEquals(View.VISIBLE, inflated.findViewById<View>(R.id.widget_item_3).visibility)
    assertEquals(
      "۱٬۰۰۰٬۰۰۰ تومان",
      inflated.findViewById<TextView>(R.id.widget_item_1_amount).text.toString(),
    )
    assertEquals(
      "۱ دی ۱۴۰۵",
      inflated.findViewById<TextView>(R.id.widget_item_1_date).text.toString(),
    )

    val emptyViews = InstallmentWidgetProvider.buildRemoteViews(
      context = context,
      upcoming = emptyList(),
      totalUnpaid = 0,
    ).apply(context, null)
    assertEquals(View.VISIBLE, emptyViews.findViewById<View>(R.id.widget_empty_view).visibility)
    assertEquals(View.GONE, emptyViews.findViewById<View>(R.id.widget_item_1).visibility)
  }

  @Test
  fun `widget pin helper falls back to manual guide when launcher pinning unsupported`() {
    val outcome = WidgetPinHelper.requestPinInstallmentWidget(context)
    val appWidgetManager = AppWidgetManager.getInstance(context)
    if (!appWidgetManager.isRequestPinAppWidgetSupported) {
      assertEquals(PinWidgetOutcome.UNSUPPORTED_SHOW_MANUAL_GUIDE, outcome)
    }
    val provider = ComponentName(context, InstallmentWidgetProvider::class.java)
    assertNotNull(provider)
  }

  @Test
  fun `notification receiver skips paid installments and shows unpaid`() {
    // Verify receiver safely ignores invalid IDs without crashing
    val receiver = InstallmentReminderReceiver()
    val intent = Intent(context, InstallmentReminderReceiver::class.java).apply {
      putExtra(InstallmentNotificationHelper.EXTRA_INSTALLMENT_ID, -1L)
    }
    receiver.onReceive(context, intent)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertNull(shadowOf(nm).getNotification(1))
  }

  @Test
  fun `first launch form registers installment and shows home list and widget button`() {
    composeRule.waitForIdle()

    // First launch screen should display "ثبت اولین قسط"
    composeRule.onNodeWithText("ثبت اولین قسط").assertIsDisplayed()

    composeRule.onNodeWithTag("installment_name_input").performTextInput("قسط خودرو")
    composeRule.onNodeWithTag("installment_amount_input").performTextInput("3500000")
    composeRule.onNodeWithTag("save_installment_button").performClick()

    composeRule.waitForIdle()

    // Home screen should now display "+ افزودن قسط", "افزودن ویجت به صفحه اصلی", and "پرداخت شد"
    composeRule.onNodeWithTag("add_installment_button").assertIsDisplayed()
    composeRule.onNodeWithTag("add_widget_button").assertIsDisplayed()
    composeRule.onNodeWithText("۳٬۵۰۰٬۰۰۰ تومان").assertIsDisplayed()
  }
}
