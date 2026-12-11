package com.example.data.repository

import com.example.data.local.InstallmentEntity

interface ReminderSchedulerContract {
  fun scheduleReminder(installment: InstallmentEntity)
  fun cancelReminder(installmentId: Long)
  fun rescheduleAll(installments: List<InstallmentEntity>)
}

interface WidgetUpdaterContract {
  suspend fun updateWidgets()
}
