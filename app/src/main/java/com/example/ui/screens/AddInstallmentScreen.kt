package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.jalali.InstallmentScheduleGenerator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatter
import com.example.notifications.InstallmentNotificationHelper
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.PersianThousandsVisualTransformation
import com.example.ui.theme.HeroEmeraldEnd
import com.example.ui.theme.HeroEmeraldStart

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddInstallmentScreen(
  isFirstLaunch: Boolean,
  today: JalaliDate,
  onSave: (title: String, amountToman: Long, firstDueDate: JalaliDate, totalCount: Int) -> Unit,
  onCancel: () -> Unit,
) {
  if (!isFirstLaunch) {
    BackHandler(onBack = onCancel)
  }

  val context = LocalContext.current
  var title by rememberSaveable { mutableStateOf("") }
  var amountDigits by rememberSaveable { mutableStateOf("") }
  var countDigits by rememberSaveable { mutableStateOf("6") }
  var dueYear by rememberSaveable { mutableStateOf(today.plusDays(7).year) }
  var dueMonth by rememberSaveable { mutableStateOf(today.plusDays(7).month) }
  var dueDay by rememberSaveable { mutableStateOf(today.plusDays(7).day) }

  var showDatePicker by remember { mutableStateOf(false) }
  var nameError by remember { mutableStateOf<String?>(null) }
  var amountError by remember { mutableStateOf<String?>(null) }
  var countError by remember { mutableStateOf<String?>(null) }

  val firstDueDate = remember(dueYear, dueMonth, dueDay) {
    JalaliDate(dueYear, dueMonth, dueDay)
  }

  val parsedAmount = amountDigits.toLongOrNull() ?: 0L
  val parsedCount = countDigits.toIntOrNull() ?: 0

  val previewSchedule = remember(title, parsedAmount, firstDueDate, parsedCount) {
    if (parsedAmount > 0L && parsedCount in 1..360) {
      InstallmentScheduleGenerator.generate(
        title = title.ifBlank { "قسط" },
        amountToman = parsedAmount,
        firstDueDate = firstDueDate,
        totalCount = minOf(parsedCount, 4),
      )
    } else {
      emptyList()
    }
  }

  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { _ ->
    // Saving already proceeds regardless; permission enables scheduled notification delivery.
  }

  val submitForm = {
    val cleanTitle = title.trim()
    val validTitle = cleanTitle.isNotEmpty()
    val validAmount = parsedAmount > 0L
    val validCount = parsedCount in 1..360

    nameError = if (validTitle) null else "لطفاً نام قسط را وارد کنید"
    amountError = if (validAmount) null else "مبلغ هر قسط باید بیشتر از صفر باشد"
    countError = if (validCount) null else "تعداد اقساط باید بین ۱ تا ۳۶۰ باشد"

    if (validTitle && validAmount && validCount) {
      if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !InstallmentNotificationHelper.hasNotificationPermission(context)
      ) {
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
      onSave(cleanTitle, parsedAmount, firstDueDate, parsedCount)
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (isFirstLaunch) {
              stringResource(R.string.first_installment_title)
            } else {
              stringResource(R.string.add_installment_title)
            },
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          if (!isFirstLaunch) {
            IconButton(
              onClick = onCancel,
              modifier = Modifier.testTag("add_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "بازگشت",
              )
            }
          }
        },
        actions = {
          if (isFirstLaunch) {
            TextButton(
              onClick = onCancel,
              modifier = Modifier.testTag("skip_first_installment_button"),
            ) {
              Text("صفحه اصلی")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 620.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (isFirstLaunch) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .background(
                Brush.linearGradient(listOf(HeroEmeraldStart, HeroEmeraldEnd))
              )
              .padding(18.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                modifier = Modifier.size(48.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "به یادآور اقساط خوش آمدید",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "قسط اول خود را ثبت کنید تا همه سررسیدهای ماهانه به تاریخ شمسی ساخته شوند و یک روز قبل ساعت ۹ صبح به شما یادآوری شود.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                )
              }
            }
          }
        }

        // 1. نام قسط
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = {
              title = it
              nameError = null
            },
            label = { Text(stringResource(R.string.field_installment_name)) },
            placeholder = { Text("مثلاً: قسط خودرو یا وام مسکن") },
            singleLine = true,
            isError = nameError != null,
            supportingText = nameError?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("installment_name_input"),
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("قسط خودرو", "وام مسکن", "خرید اقساطی", "وام بانکی").forEach { suggestion ->
              FilterChip(
                selected = title == suggestion,
                onClick = {
                  title = suggestion
                  nameError = null
                },
                label = { Text(suggestion) },
              )
            }
          }
        }

        // 2. مبلغ هر قسط (تومان)
        OutlinedTextField(
          value = amountDigits,
          onValueChange = { input ->
            val cleaned = PersianFormatter.extractDigitsOnly(input).take(12)
            amountDigits = cleaned
            amountError = null
          },
          label = { Text(stringResource(R.string.field_installment_amount)) },
          placeholder = { Text("مثلاً: ۳٬۵۰۰٬۰۰۰") },
          suffix = { Text("تومان") },
          singleLine = true,
          isError = amountError != null,
          supportingText = {
            if (amountError != null) {
              Text(amountError!!)
            } else if (parsedAmount > 0L) {
              Text("مبلغ ثبت‌شده: ${PersianFormatter.formatToman(parsedAmount)}")
            } else {
              Text("اعداد با جداکننده هزارگان و به تومان نمایش داده می‌شوند")
            }
          },
          visualTransformation = PersianThousandsVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("installment_amount_input"),
        )

        // 3. تاریخ اولین سررسید (انتخاب‌گر هجری شمسی)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.field_first_due_date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { showDatePicker = true }
              .testTag("first_due_date_button"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = firstDueDate.formatPersian(),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "یادآوری اول: ${firstDueDate.minusDays(1).formatPersian()} ساعت ۹:۰۰ صبح",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = "انتخاب تاریخ شمسی",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        // 4. تعداد کل اقساط
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = countDigits,
              onValueChange = { input ->
                val cleaned = PersianFormatter.extractDigitsOnly(input).take(3)
                countDigits = cleaned
                countError = null
              },
              label = { Text(stringResource(R.string.field_total_count)) },
              singleLine = true,
              isError = countError != null,
              supportingText = countError?.let { msg -> { Text(msg) } },
              visualTransformation = PersianThousandsVisualTransformation(),
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("installment_count_input"),
            )

            Row(
              modifier = Modifier.padding(top = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OutlinedButton(
                onClick = {
                  val next = (parsedCount - 1).coerceAtLeast(1)
                  countDigits = next.toString()
                  countError = null
                },
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
              ) {
                Icon(Icons.Rounded.Remove, contentDescription = "کاهش تعداد")
              }
              OutlinedButton(
                onClick = {
                  val next = (parsedCount + 1).coerceAtMost(360)
                  countDigits = next.toString()
                  countError = null
                },
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزایش تعداد")
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(3, 6, 12, 24).forEach { preset ->
              FilterChip(
                selected = parsedCount == preset,
                onClick = {
                  countDigits = preset.toString()
                  countError = null
                },
                label = { Text("${PersianFormatter.toPersianDigits(preset.toString())} قسط") },
              )
            }
          }
        }

        // Schedule Preview Card
        if (previewSchedule.isNotEmpty()) {
          Card(
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "پیش‌نمایش سررسیدهای ماهانه",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              previewSchedule.forEach { item ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = PersianFormatter.formatInstallmentNumber(
                      item.installmentNumber,
                      parsedCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = item.dueDate.formatPersian(),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
              if (parsedCount > previewSchedule.size) {
                Text(
                  text = "... و ${
                    PersianFormatter.toPersianDigits((parsedCount - previewSchedule.size).toString())
                  } قسط دیگر",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = submitForm,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("save_installment_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Text(
            text = stringResource(R.string.save_installment_cta),
            style = MaterialTheme.typography.titleMedium,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showDatePicker) {
    JalaliDatePickerDialog(
      initialDate = firstDueDate,
      today = today,
      onDismiss = { showDatePicker = false },
      onConfirm = { picked ->
        dueYear = picked.year
        dueMonth = picked.month
        dueDay = picked.day
        showDatePicker = false
      },
    )
  }
}
