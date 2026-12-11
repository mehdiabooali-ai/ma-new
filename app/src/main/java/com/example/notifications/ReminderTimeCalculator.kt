package com.example.notifications

import com.example.domain.jalali.JalaliDate
import java.util.TimeZone

sealed interface ReminderPlan {
  data class ScheduleAt(val triggerAtMillis: Long) : ReminderPlan
  data object TriggerImmediatelyForTomorrow : ReminderPlan
  data object SkipPast : ReminderPlan
}

object ReminderTimeCalculator {
  const val DEFAULT_REMINDER_HOUR = 9
  const val DEFAULT_REMINDER_MINUTE = 0

  /**
   * Computes when the reminder for [dueDate] should fire:
   * one calendar day before [dueDate] at 09:00 AM local time.
   */
  fun computeTriggerTimeMillis(
    dueDate: JalaliDate,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    val reminderDate = dueDate.minusDays(1)
    return reminderDate.toLocalDateTimeMillis(
      hour = DEFAULT_REMINDER_HOUR,
      minute = DEFAULT_REMINDER_MINUTE,
      second = 0,
      timeZone = timeZone,
    )
  }

  fun planReminder(
    dueDate: JalaliDate,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
    allowImmediateForTodayAfterNine: Boolean = true,
  ): ReminderPlan {
    val triggerMillis = computeTriggerTimeMillis(dueDate, timeZone)
    if (triggerMillis > nowMillis) {
      return ReminderPlan.ScheduleAt(triggerMillis)
    }
    if (allowImmediateForTodayAfterNine) {
      val today = JalaliDate.today(timeZone)
      val reminderDay = dueDate.minusDays(1)
      if (today == reminderDay) {
        return ReminderPlan.TriggerImmediatelyForTomorrow
      }
    }
    return ReminderPlan.SkipPast
  }
}
