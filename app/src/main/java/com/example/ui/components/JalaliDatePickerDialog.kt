package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.jalali.JalaliCalendar
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatter

@Composable
fun JalaliDatePickerDialog(
  initialDate: JalaliDate,
  today: JalaliDate = JalaliDate.today(),
  onDismiss: () -> Unit,
  onConfirm: (JalaliDate) -> Unit,
) {
  var selectedDate by remember { mutableStateOf(initialDate) }
  var displayYear by remember { mutableIntStateOf(initialDate.year) }
  var displayMonth by remember { mutableIntStateOf(initialDate.month) }
  var showYearSelector by remember { mutableStateOf(false) }

  val monthDays = JalaliCalendar.monthLength(displayYear, displayMonth)
  val firstDayOfWeekOffset = JalaliDate(displayYear, displayMonth, 1).persianDayOfWeek()
  val weekdayName = JalaliCalendar.FULL_WEEKDAY_NAMES[selectedDate.persianDayOfWeek()]

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("jalali_date_picker_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Colored Header
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
          Text(
            text = "انتخاب تاریخ سررسید (هجری شمسی)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "$weekdayName، ${selectedDate.formatPersian()}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("jalali_picker_selected_preview"),
          )
        }

        // Month & Year Controls
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          // In RTL, Right arrow goes to previous month, Left arrow goes to next month
          IconButton(
            onClick = {
              if (displayMonth == 1) {
                displayMonth = 12
                displayYear -= 1
              } else {
                displayMonth -= 1
              }
            },
            modifier = Modifier.testTag("jalali_prev_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = "ماه قبل",
            )
          }

          TextButton(
            onClick = { showYearSelector = !showYearSelector },
            modifier = Modifier.testTag("jalali_year_toggle"),
          ) {
            Text(
              text = "${JalaliCalendar.MONTH_NAMES[displayMonth - 1]} ${
                PersianFormatter.toPersianDigits(displayYear.toString())
              }",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
              imageVector = Icons.Rounded.ArrowDropDown,
              contentDescription = "انتخاب سال",
            )
          }

          IconButton(
            onClick = {
              if (displayMonth == 12) {
                displayMonth = 1
                displayYear += 1
              } else {
                displayMonth += 1
              }
            },
            modifier = Modifier.testTag("jalali_next_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "ماه بعد",
            )
          }
        }

        if (showYearSelector) {
          val years = remember(today.year) { ((today.year - 5)..(today.year + 15)).toList() }
          LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 260.dp),
          ) {
            items(years) { year ->
              val isSelectedYear = year == displayYear
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelectedYear) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.surfaceContainerLow
                },
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    displayYear = year
                    showYearSelector = false
                  },
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(vertical = 12.dp),
                ) {
                  Text(
                    text = PersianFormatter.toPersianDigits(year.toString()),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelectedYear) {
                      MaterialTheme.colorScheme.onPrimary
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                  )
                }
              }
            }
          }
        } else {
          // Weekday Header
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            JalaliCalendar.SHORT_WEEKDAY_NAMES.forEach { dayName ->
              Text(
                text = dayName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          // Calendar Day Grid
          val totalCells = firstDayOfWeekOffset + monthDays
          val rows = (totalCells + 6) / 7
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            for (row in 0 until rows) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                for (col in 0 until 7) {
                  val cellIndex = row * 7 + col
                  val dayNumber = cellIndex - firstDayOfWeekOffset + 1
                  if (dayNumber in 1..monthDays) {
                    val cellDate = JalaliDate(displayYear, displayMonth, dayNumber)
                    val isSelected = cellDate == selectedDate
                    val isToday = cellDate == today

                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .then(
                          when {
                            isSelected -> Modifier.background(MaterialTheme.colorScheme.primary)
                            isToday -> Modifier.border(
                              BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                              CircleShape,
                            )
                            else -> Modifier
                          }
                        )
                        .clickable { selectedDate = cellDate }
                        .testTag("jalali_day_$dayNumber"),
                    ) {
                      Text(
                        text = PersianFormatter.toPersianDigits(dayNumber.toString()),
                        style = MaterialTheme.typography.bodyMedium.copy(
                          fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = when {
                          isSelected -> MaterialTheme.colorScheme.onPrimary
                          isToday -> MaterialTheme.colorScheme.primary
                          else -> MaterialTheme.colorScheme.onSurface
                        },
                      )
                    }
                  } else {
                    Spacer(
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                    )
                  }
                }
              }
            }
          }
        }

        // Actions
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = {
              selectedDate = today
              displayYear = today.year
              displayMonth = today.month
              showYearSelector = false
            },
            modifier = Modifier.testTag("jalali_picker_today"),
          ) {
            Text("امروز")
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("jalali_picker_cancel"),
            ) {
              Text("انصراف")
            }
            Button(
              onClick = { onConfirm(selectedDate) },
              modifier = Modifier.testTag("jalali_picker_confirm"),
            ) {
              Text("تأیید")
            }
          }
        }
      }
    }
  }
}
