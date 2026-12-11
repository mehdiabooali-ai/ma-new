package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.data.local.InstallmentEntity
import com.example.data.repository.ReminderSchedulerContract

class AlarmReminderScheduler(
  private val context: Context,
) : ReminderSchedulerContract {

  private val appContext = context.applicationContext
  private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

  override fun scheduleReminder(installment: InstallmentEntity) {
    scheduleInternal(installment, allowImmediate = true)
  }

  override fun cancelReminder(installmentId: Long) {
    val pendingIntent = buildAlarmPendingIntent(
      installmentId = installmentId,
      flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
    InstallmentNotificationHelper.cancelNotification(appContext, installmentId)
  }

  override fun rescheduleAll(installments: List<InstallmentEntity>) {
    installments.forEach { installment ->
      if (!installment.isPaid) {
        scheduleInternal(installment, allowImmediate = false)
      }
    }
  }

  private fun scheduleInternal(installment: InstallmentEntity, allowImmediate: Boolean) {
    if (installment.isPaid || installment.id <= 0L) return

    when (
      val plan = ReminderTimeCalculator.planReminder(
        dueDate = installment.toJalaliDate(),
        allowImmediateForTodayAfterNine = allowImmediate,
      )
    ) {
      is ReminderPlan.ScheduleAt -> {
        val pendingIntent = buildAlarmPendingIntent(
          installmentId = installment.id,
          flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        val canScheduleExact =
          Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        if (canScheduleExact) {
          alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            plan.triggerAtMillis,
            pendingIntent,
          )
        } else {
          alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            plan.triggerAtMillis,
            pendingIntent,
          )
        }
      }

      ReminderPlan.TriggerImmediatelyForTomorrow -> {
        InstallmentNotificationHelper.showDueTomorrowNotification(appContext, installment)
      }

      ReminderPlan.SkipPast -> Unit
    }
  }

  fun buildAlarmPendingIntent(installmentId: Long, flags: Int): PendingIntent? {
    val intent = Intent(appContext, InstallmentReminderReceiver::class.java).apply {
      action = ACTION_INSTALLMENT_REMINDER
      data = Uri.parse("installment://reminder/$installmentId")
      putExtra(InstallmentNotificationHelper.EXTRA_INSTALLMENT_ID, installmentId)
    }
    return PendingIntent.getBroadcast(
      appContext,
      installmentId.toInt(),
      intent,
      flags,
    )
  }

  companion object {
    const val ACTION_INSTALLMENT_REMINDER = "com.example.action.INSTALLMENT_REMINDER"
  }
}
