package com.example.domain.jalali

import java.util.UUID

data class GeneratedInstallment(
  val seriesId: String,
  val title: String,
  val amountToman: Long,
  val installmentNumber: Int,
  val totalInstallments: Int,
  val dueDate: JalaliDate,
  val dueEpochDay: Long,
)

/**
 * Generates monthly Solar Hijri installment schedules.
 *
 * Keeps [firstDueDate.day] as the anchor day across the entire series. If a target
 * month has fewer days (e.g., 30-day second-half months or 29/30-day Esfand), that
 * installment is placed on the last day of that month, while subsequent months
 * return to the original anchor day whenever available.
 */
object InstallmentScheduleGenerator {

  fun generate(
    title: String,
    amountToman: Long,
    firstDueDate: JalaliDate,
    totalCount: Int,
    seriesId: String = UUID.randomUUID().toString(),
  ): List<GeneratedInstallment> {
    require(title.isNotBlank()) { "Title must not be blank" }
    require(amountToman > 0L) { "Amount must be positive" }
    require(totalCount in 1..360) { "Total count must be between 1 and 360" }

    val anchorDay = firstDueDate.day
    val trimmedTitle = title.trim()

    return (0 until totalCount).map { monthOffset ->
      val zeroBasedMonth = (firstDueDate.month - 1) + monthOffset
      val targetYear = firstDueDate.year + (zeroBasedMonth / 12)
      val targetMonth = (zeroBasedMonth % 12) + 1
      val monthLen = JalaliCalendar.monthLength(targetYear, targetMonth)
      val targetDay = minOf(anchorDay, monthLen)
      val dueDate = JalaliDate(targetYear, targetMonth, targetDay)

      GeneratedInstallment(
        seriesId = seriesId,
        title = trimmedTitle,
        amountToman = amountToman,
        installmentNumber = monthOffset + 1,
        totalInstallments = totalCount,
        dueDate = dueDate,
        dueEpochDay = dueDate.toEpochDay(),
      )
    }
  }
}
