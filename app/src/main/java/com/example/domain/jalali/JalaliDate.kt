package com.example.domain.jalali

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/**
 * Immutable Solar Hijri (Jalali / هجری شمسی) calendar date with exact conversion
 * to/from Gregorian dates and Unix epoch days.
 */
data class JalaliDate(
  val year: Int,
  val month: Int,
  val day: Int,
) : Comparable<JalaliDate> {

  init {
    require(month in 1..12) { "Jalali month must be in 1..12, was $month" }
    val maxDay = JalaliCalendar.monthLength(year, month)
    require(day in 1..maxDay) { "Jalali day must be in 1..$maxDay for $year/$month, was $day" }
  }

  override fun compareTo(other: JalaliDate): Int =
    compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)

  fun toEpochDay(): Long = JalaliCalendar.jalaliToEpochDay(year, month, day)

  fun plusDays(days: Int): JalaliDate = JalaliCalendar.epochDayToJalali(toEpochDay() + days)

  fun minusDays(days: Int): JalaliDate = plusDays(-days)

  fun daysUntil(other: JalaliDate): Long = other.toEpochDay() - this.toEpochDay()

  /**
   * Day of week index in Persian week: 0 = شنبه (Saturday) ... 6 = جمعه (Friday).
   */
  fun persianDayOfWeek(): Int {
    // 1970-01-01 (epochDay = 0) was Thursday.
    // Persian week: Sat=0, Sun=1, Mon=2, Tue=3, Wed=4, Thu=5, Fri=6
    val mod = ((toEpochDay() + 5L) % 7L + 7L) % 7L
    return mod.toInt()
  }

  fun monthName(): String = JalaliCalendar.MONTH_NAMES[month - 1]

  fun formatPersian(): String =
    "${PersianFormatter.toPersianDigits(day.toString())} ${monthName()} ${PersianFormatter.toPersianDigits(year.toString())}"

  fun formatShortPersian(): String =
    "${PersianFormatter.toPersianDigits(day.toString())} ${monthName()}"

  fun formatNumericPersian(): String {
    val y = year.toString().padStart(4, '0')
    val m = month.toString().padStart(2, '0')
    val d = day.toString().padStart(2, '0')
    return PersianFormatter.toPersianDigits("$y/$m/$d")
  }

  /**
   * Returns local midnight timestamp (epoch millis) in [timeZone] at [hour]:[minute].
   */
  fun toLocalDateTimeMillis(
    hour: Int = 0,
    minute: Int = 0,
    second: Int = 0,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(year, month, day)
    val cal = GregorianCalendar(timeZone).apply {
      clear()
      set(gy, gm - 1, gd, hour, minute, second)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  companion object {
    fun fromEpochDay(epochDay: Long): JalaliDate = JalaliCalendar.epochDayToJalali(epochDay)

    fun today(timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
      val cal = GregorianCalendar(timeZone)
      return fromGregorian(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun fromGregorian(year: Int, month: Int, day: Int): JalaliDate =
      JalaliCalendar.gregorianToJalali(year, month, day)
  }
}

data class GregorianDate(val year: Int, val month: Int, val day: Int)

object JalaliCalendar {

  val MONTH_NAMES = listOf(
    "فروردین",
    "اردیبهشت",
    "خرداد",
    "تیر",
    "مرداد",
    "شهریور",
    "مهر",
    "آبان",
    "آذر",
    "دی",
    "بهمن",
    "اسفند",
  )

  val SHORT_WEEKDAY_NAMES = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

  val FULL_WEEKDAY_NAMES = listOf(
    "شنبه",
    "یکشنبه",
    "دوشنبه",
    "سه‌شنبه",
    "چهارشنبه",
    "پنج‌شنبه",
    "جمعه",
  )

  // Kazimierz M. Borkowski's Jalaali breaks table
  private val BREAKS = intArrayOf(
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
    1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
  )

  private const val EPOCH_JDN = 2440588L // JDN for 1970-01-01

  private data class JalCalResult(val leap: Int, val gy: Int, val march: Int)

  private fun jalCal(jy: Int): JalCalResult {
    val gy = jy + 621
    var leapJ = -14
    var jp = BREAKS[0]
    var jump = 0

    for (i in 1 until BREAKS.size) {
      val jm = BREAKS[i]
      jump = jm - jp
      if (jy < jm) break
      leapJ += (jump / 33) * 8 + (jump % 33) / 4
      jp = jm
    }

    var n = jy - jp
    leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
    if (jump % 33 == 4 && jump - n == 4) {
      leapJ += 1
    }

    val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
    val march = 20 + leapJ - leapG

    if (jump - n < 6) {
      n = n - jump + ((jump + 4) / 33) * 33
    }
    var leap = (((n + 1) % 33) - 1) % 4
    if (leap == -1) {
      leap = 4
    }

    return JalCalResult(leap = leap, gy = gy, march = march)
  }

  fun isLeapYear(jy: Int): Boolean = jalCal(jy).leap == 0

  fun monthLength(jy: Int, jm: Int): Int = when {
    jm in 1..6 -> 31
    jm in 7..11 -> 30
    jm == 12 -> if (isLeapYear(jy)) 30 else 29
    else -> throw IllegalArgumentException("Invalid Jalali month: $jm")
  }

  fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Long {
    var d = ((gy + (gm - 8) / 6 + 100100L) * 1461L) / 4L +
      (153L * ((gm + 9) % 12) + 2L) / 5L + gd - 34840408L
    d = d - (((gy + 100100L + (gm - 8) / 6) / 100L) * 3L) / 4L + 752L
    return d
  }

  fun jdnToGregorian(jdn: Long): GregorianDate {
    var j = 4L * jdn + 139361631L
    j += (((4L * jdn + 183187720L) / 146097L) * 3L) / 4L * 4L - 3908L
    val i = ((j % 1461L) / 4L) * 5L + 308L
    val gd = ((i % 153L) / 5L + 1L).toInt()
    val gm = (((i / 153L) % 12L) + 1L).toInt()
    val gy = (j / 1461L - 100100L + (8 - gm) / 6).toInt()
    return GregorianDate(gy, gm, gd)
  }

  fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Long {
    val r = jalCal(jy)
    return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31L - (jm / 7) * (jm - 7).toLong() + jd - 1L
  }

  fun jdnToJalali(jdn: Long): JalaliDate {
    val gy = jdnToGregorian(jdn).year
    var jy = gy - 621
    val r = jalCal(jy)
    val jdn1f = gregorianToJdn(gy, 3, r.march)
    var k = jdn - jdn1f
    val jm: Int
    val jd: Int
    if (k >= 0L) {
      if (k <= 185L) {
        jm = 1 + (k / 31L).toInt()
        jd = (k % 31L).toInt() + 1
        return JalaliDate(jy, jm, jd)
      } else {
        k -= 186L
      }
    } else {
      jy -= 1
      k += 179L
      if (r.leap == 1) {
        k += 1L
      }
    }
    jm = 7 + (k / 30L).toInt()
    jd = (k % 30L).toInt() + 1
    return JalaliDate(jy, jm, jd)
  }

  fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): GregorianDate =
    jdnToGregorian(jalaliToJdn(jy, jm, jd))

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate =
    jdnToJalali(gregorianToJdn(gy, gm, gd))

  fun jalaliToEpochDay(jy: Int, jm: Int, jd: Int): Long =
    jalaliToJdn(jy, jm, jd) - EPOCH_JDN

  fun epochDayToJalali(epochDay: Long): JalaliDate =
    jdnToJalali(epochDay + EPOCH_JDN)
}
