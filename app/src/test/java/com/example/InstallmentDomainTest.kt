package com.example

import com.example.data.local.InstallmentDao
import com.example.data.local.InstallmentEntity
import com.example.data.repository.InstallmentRepository
import com.example.data.repository.ReminderSchedulerContract
import com.example.data.repository.WidgetUpdaterContract
import com.example.domain.jalali.InstallmentScheduleGenerator
import com.example.domain.jalali.JalaliCalendar
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatter
import com.example.notifications.ReminderPlan
import com.example.notifications.ReminderTimeCalculator
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallmentDomainTest {

  @Test
  fun `jalali conversion matches known dates and leap years`() {
    assertEquals(JalaliDate(1348, 10, 11), JalaliDate.fromGregorian(1970, 1, 1))
    assertEquals(JalaliDate(1405, 9, 20), JalaliDate.fromGregorian(2026, 12, 11))
    assertEquals(JalaliDate(1405, 10, 5), JalaliDate.fromGregorian(2026, 12, 26))

    assertTrue(JalaliCalendar.isLeapYear(1403))
    assertFalse(JalaliCalendar.isLeapYear(1404))
    assertFalse(JalaliCalendar.isLeapYear(1405))
    assertFalse(JalaliCalendar.isLeapYear(1407))
    assertTrue(JalaliCalendar.isLeapYear(1408))

    assertEquals(30, JalaliCalendar.monthLength(1403, 12))
    assertEquals(29, JalaliCalendar.monthLength(1405, 12))
  }

  @Test
  fun `schedule generator produces monthly dates for 5 Dey 1405`() {
    val schedule = InstallmentScheduleGenerator.generate(
      title = "قسط خودرو",
      amountToman = 3_500_000L,
      firstDueDate = JalaliDate(1405, 10, 5),
      totalCount = 3,
    )
    assertEquals(3, schedule.size)
    assertEquals("۵ دی ۱۴۰۵", schedule[0].dueDate.formatPersian())
    assertEquals("۵ بهمن ۱۴۰۵", schedule[1].dueDate.formatPersian())
    assertEquals("۵ اسفند ۱۴۰۵", schedule[2].dueDate.formatPersian())
  }

  @Test
  fun `schedule generator clamps shorter months and restores anchor day afterward`() {
    val schedule = InstallmentScheduleGenerator.generate(
      title = "وام مسکن",
      amountToman = 10_000_000L,
      firstDueDate = JalaliDate(1405, 6, 31),
      totalCount = 8,
    )
    assertEquals(
      listOf(
        JalaliDate(1405, 6, 31),  // 31 Shahrivar
        JalaliDate(1405, 7, 30),  // 30 Mehr
        JalaliDate(1405, 8, 30),  // 30 Aban
        JalaliDate(1405, 9, 30),  // 30 Azar
        JalaliDate(1405, 10, 30), // 30 Dey
        JalaliDate(1405, 11, 30), // 30 Bahman
        JalaliDate(1405, 12, 29), // 29 Esfand (non-leap)
        JalaliDate(1406, 1, 31),  // Back to 31 Farvardin
      ),
      schedule.map { it.dueDate },
    )
  }

  @Test
  fun `schedule generator respects leap year 30 Esfand 1403 vs non-leap 29 Esfand 1405`() {
    val leapSchedule = InstallmentScheduleGenerator.generate(
      title = "بیمه",
      amountToman = 1_200_000L,
      firstDueDate = JalaliDate(1403, 11, 30),
      totalCount = 3,
    )
    assertEquals(
      listOf(
        JalaliDate(1403, 11, 30),
        JalaliDate(1403, 12, 30), // Leap year has 30 Esfand
        JalaliDate(1404, 1, 30),
      ),
      leapSchedule.map { it.dueDate },
    )

    val nonLeapSchedule = InstallmentScheduleGenerator.generate(
      title = "بیمه",
      amountToman = 1_200_000L,
      firstDueDate = JalaliDate(1405, 11, 30),
      totalCount = 3,
    )
    assertEquals(
      listOf(
        JalaliDate(1405, 11, 30),
        JalaliDate(1405, 12, 29), // Non-leap year clamps to 29 Esfand
        JalaliDate(1406, 1, 30),  // Restores 30th day
      ),
      nonLeapSchedule.map { it.dueDate },
    )
  }

  @Test
  fun `persian formatters produce exact expected strings`() {
    assertEquals("۳٬۵۰۰٬۰۰۰ تومان", PersianFormatter.formatToman(3_500_000L))
    assertEquals("قسط ۲ از ۶", PersianFormatter.formatInstallmentNumber(2, 6))
    assertEquals(
      "قسط خودرو به مبلغ ۳٬۵۰۰٬۰۰۰ تومان فردا، ۵ دی ۱۴۰۵، سررسید می‌شود.",
      PersianFormatter.formatNotificationBody(
        title = "خودرو",
        amountToman = 3_500_000L,
        dueDate = JalaliDate(1405, 10, 5),
      ),
    )
    assertEquals(
      "قسط خودرو به مبلغ ۳٬۵۰۰٬۰۰۰ تومان فردا، ۵ دی ۱۴۰۵، سررسید می‌شود.",
      PersianFormatter.formatNotificationBody(
        title = "قسط خودرو",
        amountToman = 3_500_000L,
        dueDate = JalaliDate(1405, 10, 5),
      ),
    )
  }

  @Test
  fun `reminder time is 9am local time one calendar day before due date`() {
    val tz = TimeZone.getTimeZone("Asia/Tehran")
    val dueDate = JalaliDate(1405, 10, 5) // 2026-12-26
    val triggerMillis = ReminderTimeCalculator.computeTriggerTimeMillis(dueDate, tz)

    val cal = GregorianCalendar(tz).apply { timeInMillis = triggerMillis }
    assertEquals(2026, cal.get(Calendar.YEAR))
    assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH))
    assertEquals(25, cal.get(Calendar.DAY_OF_MONTH))
    assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, cal.get(Calendar.MINUTE))

    val plan = ReminderTimeCalculator.planReminder(
      dueDate = dueDate,
      nowMillis = triggerMillis - 60_000L,
      timeZone = tz,
    )
    assertTrue(plan is ReminderPlan.ScheduleAt)
  }

  @Test
  fun `repository coordinates storage, reminder cancellation on payment, and widget updates`() = runTest {
    val fakeDao = FakeInstallmentDao()
    val scheduledIds = mutableSetOf<Long>()
    val canceledIds = mutableListOf<Long>()
    var widgetRefreshes = 0

    val scheduler = object : ReminderSchedulerContract {
      override fun scheduleReminder(installment: InstallmentEntity) {
        scheduledIds.add(installment.id)
      }

      override fun cancelReminder(installmentId: Long) {
        scheduledIds.remove(installmentId)
        canceledIds.add(installmentId)
      }

      override fun rescheduleAll(installments: List<InstallmentEntity>) {
        installments.forEach { scheduledIds.add(it.id) }
      }
    }
    val widgetUpdater = object : WidgetUpdaterContract {
      override suspend fun updateWidgets() {
        widgetRefreshes++
      }
    }

    val repo = InstallmentRepository(fakeDao, scheduler, widgetUpdater)
    val ids = repo.addInstallmentSeries(
      title = "وام مسکن",
      amountToman = 5_000_000L,
      firstDueDate = JalaliDate(1405, 10, 5),
      totalCount = 4,
    )

    assertEquals(4, ids.size)
    assertEquals(ids.toSet(), scheduledIds)
    assertEquals(1, widgetRefreshes)

    // Mark second installment paid
    repo.setPaidStatus(ids[1], true)
    assertFalse(scheduledIds.contains(ids[1]))
    assertTrue(canceledIds.contains(ids[1]))
    assertEquals(2, widgetRefreshes)

    val unpaid = repo.unpaidInstallments.first()
    assertEquals(3, unpaid.size)
    assertEquals(listOf(ids[0], ids[2], ids[3]), unpaid.map { it.id })

    // Undo paid status -> reminder rescheduled & widget refreshed
    repo.setPaidStatus(ids[1], false)
    assertTrue(scheduledIds.contains(ids[1]))
    assertEquals(3, widgetRefreshes)
  }

  private class FakeInstallmentDao : InstallmentDao {
    private val items = MutableStateFlow<List<InstallmentEntity>>(emptyList())
    private var nextId = 1L

    override fun observeUnpaidInstallments(): Flow<List<InstallmentEntity>> =
      items.map { list ->
        list.filter { !it.isPaid }.sortedWith(
          compareBy<InstallmentEntity>({ it.dueEpochDay }, { it.installmentNumber }, { it.id })
        )
      }

    override fun observePaidInstallments(): Flow<List<InstallmentEntity>> =
      items.map { list -> list.filter { it.isPaid } }

    override fun observeTotalCount(): Flow<Int> = items.map { it.size }

    override fun observeInstallmentById(id: Long): Flow<InstallmentEntity?> =
      items.map { list -> list.firstOrNull { it.id == id } }

    override fun observeSeriesInstallments(seriesId: String): Flow<List<InstallmentEntity>> =
      items.map { list ->
        list.filter { it.seriesId == seriesId }.sortedBy { it.installmentNumber }
      }

    override suspend fun getUpcomingUnpaidSync(limit: Int): List<InstallmentEntity> =
      observeUnpaidInstallments().first().take(limit)

    override suspend fun getAllUnpaidSync(): List<InstallmentEntity> =
      observeUnpaidInstallments().first()

    override suspend fun getUnpaidCountSync(): Int =
      items.value.count { !it.isPaid }

    override suspend fun getByIdSync(id: Long): InstallmentEntity? =
      items.value.firstOrNull { it.id == id }

    override suspend fun getIdsBySeriesIdSync(seriesId: String): List<Long> =
      items.value.filter { it.seriesId == seriesId }.map { it.id }

    override suspend fun insertAll(items: List<InstallmentEntity>): List<Long> {
      val assigned = items.map { entity ->
        val assignedId = if (entity.id == 0L) nextId++ else entity.id
        entity.copy(id = assignedId)
      }
      this.items.value = this.items.value + assigned
      return assigned.map { it.id }
    }

    override suspend fun updatePaidStatus(id: Long, isPaid: Boolean, paidAtMillis: Long?) {
      items.value = items.value.map {
        if (it.id == id) it.copy(isPaid = isPaid, paidAtMillis = paidAtMillis) else it
      }
    }

    override suspend fun deleteById(id: Long) {
      items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteBySeriesId(seriesId: String) {
      items.value = items.value.filterNot { it.seriesId == seriesId }
    }
  }
}
