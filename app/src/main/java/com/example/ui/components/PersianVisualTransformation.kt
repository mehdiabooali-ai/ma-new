package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.domain.jalali.PersianFormatter

/**
 * Formats a plain numeric string (e.g. "3500000") visually as "۳٬۵۰۰٬۰۰۰"
 * while maintaining exact bidirectional cursor offset mapping.
 */
class PersianThousandsVisualTransformation : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val raw = text.text
    if (raw.isEmpty()) {
      return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
    }

    val sb = StringBuilder(raw.length + raw.length / 3)
    val origToTrans = IntArray(raw.length + 1)
    val transToOrig = mutableListOf<Int>()

    for (i in raw.indices) {
      if (i > 0 && (raw.length - i) % 3 == 0) {
        sb.append('٬')
        transToOrig.add(i)
      }
      origToTrans[i] = sb.length
      sb.append(PersianFormatter.toPersianDigits(raw[i].toString()))
      transToOrig.add(i)
    }
    origToTrans[raw.length] = sb.length
    transToOrig.add(raw.length)

    val mapping = object : OffsetMapping {
      override fun originalToTransformed(offset: Int): Int {
        val clamped = offset.coerceIn(0, raw.length)
        return origToTrans[clamped]
      }

      override fun transformedToOriginal(offset: Int): Int {
        val clamped = offset.coerceIn(0, sb.length)
        return transToOrig[clamped]
      }
    }

    return TransformedText(AnnotatedString(sb.toString()), mapping)
  }
}
