package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstallmentEntity
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatter
import com.example.ui.theme.StatusPaidGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentDetailScreen(
  installment: InstallmentEntity,
  series: List<InstallmentEntity>,
  today: JalaliDate,
  onBack: () -> Unit,
  onTogglePaid: (Long, Boolean) -> Unit,
  onSelectInstallment: (Long) -> Unit,
  onDeleteSingle: (Long) -> Unit,
  onDeleteSeries: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  var showDeleteDialog by remember { mutableStateOf(false) }

  val dueDate = installment.toJalaliDate()
  val reminderDate = dueDate.minusDays(1)
  val daysUntil = today.daysUntil(dueDate)

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text("جزئیات قسط") },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "بازگشت",
            )
          }
        },
        actions = {
          IconButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.testTag("detail_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "حذف",
              tint = MaterialTheme.colorScheme.error,
            )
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
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = installment.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
              )
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (installment.isPaid) {
                  StatusPaidGreen.copy(alpha = 0.14f)
                } else {
                  MaterialTheme.colorScheme.primaryContainer
                },
              ) {
                Text(
                  text = if (installment.isPaid) "پرداخت‌شده" else "در انتظار پرداخت",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (installment.isPaid) {
                    StatusPaidGreen
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  },
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
            }

            Text(
              text = PersianFormatter.formatInstallmentNumber(
                installment.installmentNumber,
                installment.totalInstallments,
              ),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
              text = PersianFormatter.formatToman(installment.amountToman),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.primary,
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "سررسید: ${dueDate.formatPersian()} (${
                  if (installment.isPaid) "پرداخت‌شده" else PersianFormatter.formatRelativeDays(daysUntil)
                })",
                style = MaterialTheme.typography.bodyMedium,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
              )
              Text(
                text = if (installment.isPaid) {
                  "اعلان یادآوری لغو شده است"
                } else {
                  "زمان یادآوری: ${reminderDate.formatPersian()} ساعت ۹:۰۰ صبح"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (!installment.isPaid) {
          Button(
            onClick = { onTogglePaid(installment.id, true) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("detail_mark_paid_button"),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.mark_paid_cta))
          }
        } else {
          OutlinedButton(
            onClick = { onTogglePaid(installment.id, false) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("detail_mark_unpaid_button"),
          ) {
            Icon(Icons.Rounded.Undo, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.mark_unpaid_cta))
          }
        }

        if (series.size > 1) {
          Text(
            text = "جدول اقساط این مجموعه",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            series.forEach { sibling ->
              val isCurrent = sibling.id == installment.id
              Card(
                onClick = { onSelectInstallment(sibling.id) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isCurrent) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                  },
                ),
                border = if (isCurrent) {
                  BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                  null
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = if (sibling.isPaid) {
                        Icons.Rounded.CheckCircle
                      } else {
                        Icons.Rounded.RadioButtonUnchecked
                      },
                      contentDescription = null,
                      tint = if (sibling.isPaid) StatusPaidGreen else MaterialTheme.colorScheme.outline,
                      modifier = Modifier.size(20.dp),
                    )
                    Column {
                      Text(
                        text = PersianFormatter.formatInstallmentNumber(
                          sibling.installmentNumber,
                          sibling.totalInstallments,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                      )
                      Text(
                        text = sibling.toJalaliDate().formatPersian(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  Text(
                    text = PersianFormatter.formatToman(sibling.amountToman),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("حذف قسط") },
      text = {
        Text(
          if (series.size > 1) {
            "آیا فقط این قسط حذف شود یا کل مجموعه اقساط «${installment.title}»؟"
          } else {
            "آیا از حذف این قسط مطمئن هستید؟"
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDeleteSingle(installment.id)
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
          ),
        ) {
          Text("حذف همین قسط")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (series.size > 1) {
            TextButton(
              onClick = {
                showDeleteDialog = false
                onDeleteSeries(installment.seriesId)
              },
            ) {
              Text("حذف کل مجموعه", color = MaterialTheme.colorScheme.error)
            }
          }
          TextButton(onClick = { showDeleteDialog = false }) {
            Text("انصراف")
          }
        }
      },
    )
  }
}
