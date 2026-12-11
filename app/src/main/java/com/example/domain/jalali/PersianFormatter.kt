package com.example.domain.jalali

object PersianFormatter {
  private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
  private const val THOUSANDS_SEP = '٬' // U+066C Arabic Thousands Separator

  fun toPersianDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '0'..'9' -> sb.append(PERSIAN_DIGITS[ch - '0'])
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun toLatinDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
        in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun extractDigitsOnly(input: String): String {
    val latin = toLatinDigits(input)
    return buildString(latin.length) {
      for (ch in latin) {
        if (ch in '0'..'9') append(ch)
      }
    }
  }

  fun formatNumber(value: Long): String {
    val negative = value < 0
    val raw = kotlin.math.abs(value).toString()
    val grouped = buildString(raw.length + raw.length / 3) {
      for (i in raw.indices) {
        if (i > 0 && (raw.length - i) % 3 == 0) {
          append(THOUSANDS_SEP)
        }
        append(raw[i])
      }
    }
    val persian = toPersianDigits(grouped)
    return if (negative) "-$persian" else persian
  }

  fun formatToman(amountToman: Long, includeUnit: Boolean = true): String {
    val formatted = formatNumber(amountToman)
    return if (includeUnit) "$formatted تومان" else formatted
  }

  fun formatInstallmentNumber(installmentNumber: Int, totalInstallments: Int): String =
    "قسط ${toPersianDigits(installmentNumber.toString())} از ${toPersianDigits(totalInstallments.toString())}"

  fun normalizedInstallmentTitle(title: String): String {
    val trimmed = title.trim()
    return if (trimmed.startsWith("قسط")) trimmed else "قسط $trimmed"
  }

  fun formatNotificationBody(
    title: String,
    amountToman: Long,
    dueDate: JalaliDate,
  ): String {
    val displayTitle = normalizedInstallmentTitle(title)
    val amountText = formatToman(amountToman, includeUnit = true)
    val dateText = dueDate.formatPersian()
    return "$displayTitle به مبلغ $amountText فردا، $dateText، سررسید می‌شود."
  }

  fun formatRelativeDays(daysUntilDue: Long): String = when {
    daysUntilDue < -1 -> "${toPersianDigits(kotlin.math.abs(daysUntilDue).toString())} روز گذشته"
    daysUntilDue == -1L -> "دیروز (معوق)"
    daysUntilDue == 0L -> "امروز"
    daysUntilDue == 1L -> "فردا"
    else -> "${toPersianDigits(daysUntilDue.toString())} روز مانده"
  }
}
