package com.example.data.repository

import com.example.data.local.InstallmentDao
import com.example.data.local.InstallmentEntity
import com.example.domain.jalali.InstallmentScheduleGenerator
import com.example.domain.jalali.JalaliDate
import kotlinx.coroutines.flow.Flow

class InstallmentRepository(
  private val dao: InstallmentDao,
  private val reminderScheduler: ReminderSchedulerContract,
  private val widgetUpdater: WidgetUpdaterContract,
) {
  val unpaidInstallments: Flow<List<InstallmentEntity>> = dao.observeUnpaidInstallments()
  val paidInstallments: Flow<List<InstallmentEntity>> = dao.observePaidInstallments()
  val totalCount: Flow<Int> = dao.observeTotalCount()

  fun observeInstallment(id: Long): Flow<InstallmentEntity?> = dao.observeInstallmentById(id)

  fun observeSeries(seriesId: String): Flow<List<InstallmentEntity>> =
    dao.observeSeriesInstallments(seriesId)

  suspend fun addInstallmentSeries(
    title: String,
    amountToman: Long,
    firstDueDate: JalaliDate,
    totalCount: Int,
  ): List<Long> {
    val generated = InstallmentScheduleGenerator.generate(
      title = title,
      amountToman = amountToman,
      firstDueDate = firstDueDate,
      totalCount = totalCount,
    )
    val now = System.currentTimeMillis()
    val entities = generated.map { item ->
      InstallmentEntity(
        seriesId = item.seriesId,
        title = item.title,
        amountToman = item.amountToman,
        installmentNumber = item.installmentNumber,
        totalInstallments = item.totalInstallments,
        dueYear = item.dueDate.year,
        dueMonth = item.dueDate.month,
        dueDay = item.dueDate.day,
        dueEpochDay = item.dueEpochDay,
        isPaid = false,
        paidAtMillis = null,
        createdAtMillis = now,
      )
    }
    val ids = dao.insertAll(entities)
    entities.forEachIndexed { index, entity ->
      val persisted = entity.copy(id = ids[index])
      reminderScheduler.scheduleReminder(persisted)
    }
    widgetUpdater.updateWidgets()
    return ids
  }

  suspend fun setPaidStatus(id: Long, isPaid: Boolean) {
    val paidAt = if (isPaid) System.currentTimeMillis() else null
    dao.updatePaidStatus(id = id, isPaid = isPaid, paidAtMillis = paidAt)
    if (isPaid) {
      reminderScheduler.cancelReminder(id)
    } else {
      dao.getByIdSync(id)?.let { reminderScheduler.scheduleReminder(it) }
    }
    widgetUpdater.updateWidgets()
  }

  suspend fun deleteInstallment(id: Long) {
    reminderScheduler.cancelReminder(id)
    dao.deleteById(id)
    widgetUpdater.updateWidgets()
  }

  suspend fun deleteSeries(seriesId: String) {
    val ids = dao.getIdsBySeriesIdSync(seriesId)
    ids.forEach { reminderScheduler.cancelReminder(it) }
    dao.deleteBySeriesId(seriesId)
    widgetUpdater.updateWidgets()
  }

  suspend fun rescheduleAllUnpaid() {
    val unpaid = dao.getAllUnpaidSync()
    reminderScheduler.rescheduleAll(unpaid)
  }
}
