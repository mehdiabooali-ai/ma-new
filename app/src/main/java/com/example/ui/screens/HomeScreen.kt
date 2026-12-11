package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstallmentEntity
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatter
import com.example.notifications.InstallmentNotificationHelper
import com.example.ui.InstallmentTab
import com.example.ui.MainUiState
import com.example.ui.theme.HeroEmeraldEnd
import com.example.ui.theme.HeroEmeraldStart
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusSoonAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  state: MainUiState,
  snackbarHostState: SnackbarHostState,
  onAddClick: () -> Unit,
  onSelectTab: (InstallmentTab) -> Unit,
  onInstallmentClick: (Long) -> Unit,
  onMarkPaid: (Long, Boolean) -> Unit,
  onAddWidgetClick: () -> Unit,
  onDismissWidgetGuide: () -> Unit,
) {
  val context = LocalContext.current
  var hasNotifPermission by remember {
    mutableStateOf(InstallmentNotificationHelper.hasNotificationPermission(context))
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotifPermission = granted
  }

  val displayedList = if (state.selectedTab == InstallmentTab.UNPAID) {
    state.unpaidInstallments
  } else {
    state.paidInstallments
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "امروز: ${state.today.formatPersian()}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Hero Summary Card
        item(key = "hero_summary") {
          HeroSummaryCard(
            unpaidCount = state.unpaidInstallments.size,
            totalUnpaidToman = state.totalUnpaidToman,
            nearestInstallment = state.unpaidInstallments.firstOrNull(),
            today = state.today,
          )
        }

        // Primary Actions: "+ افزودن قسط" & "افزودن ویجت به صفحه اصلی"
        item(key = "primary_actions") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onAddClick,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("add_installment_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.add_installment_cta),
                style = MaterialTheme.typography.titleMedium,
              )
            }

            OutlinedButton(
              onClick = onAddWidgetClick,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_widget_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Widgets, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.add_widget_cta),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }

        // Notification permission reminder if missing on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
          item(key = "notif_permission_banner") {
            Card(
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
              ),
              shape = RoundedCornerShape(16.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "مجوز اعلان غیرفعال است",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  Text(
                    text = "برای دریافت یادآور سررسید یک روز قبل، دسترسی اعلان را فعال کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
                TextButton(
                  onClick = {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  },
                ) {
                  Text("فعال‌سازی")
                }
              }
            }
          }
        }

        // Filter Tabs
        item(key = "filter_tabs") {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = state.selectedTab == InstallmentTab.UNPAID,
              onClick = { onSelectTab(InstallmentTab.UNPAID) },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier = Modifier.testTag("tab_unpaid"),
            ) {
              Text(
                "پرداخت‌نشده (${
                  PersianFormatter.toPersianDigits(state.unpaidInstallments.size.toString())
                })"
              )
            }
            SegmentedButton(
              selected = state.selectedTab == InstallmentTab.PAID,
              onClick = { onSelectTab(InstallmentTab.PAID) },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.testTag("tab_paid"),
            ) {
              Text(
                "پرداخت‌شده (${
                  PersianFormatter.toPersianDigits(state.paidInstallments.size.toString())
                })"
              )
            }
          }
        }

        // Empty State or Installment Cards
        if (displayedList.isEmpty()) {
          item(key = "empty_list") {
            EmptyInstallmentState(
              isUnpaidTab = state.selectedTab == InstallmentTab.UNPAID,
              onAddClick = onAddClick,
            )
          }
        } else {
          items(
            items = displayedList,
            key = { it.id },
          ) { item ->
            InstallmentCard(
              item = item,
              today = state.today,
              onClick = { onInstallmentClick(item.id) },
              onTogglePaid = { onMarkPaid(item.id, !item.isPaid) },
            )
          }
        }

        item(key = "bottom_spacer") {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }

  if (state.showManualWidgetGuide) {
    AlertDialog(
      onDismissRequest = onDismissWidgetGuide,
      title = { Text(stringResource(R.string.manual_widget_guide_title)) },
      text = { Text(stringResource(R.string.manual_widget_guide_body)) },
      confirmButton = {
        Button(
          onClick = onDismissWidgetGuide,
          modifier = Modifier.testTag("widget_guide_dismiss_button"),
        ) {
          Text(stringResource(R.string.understood_cta))
        }
      },
      modifier = Modifier.testTag("manual_widget_guide_dialog"),
    )
  }
}

@Composable
private fun HeroSummaryCard(
  unpaidCount: Int,
  totalUnpaidToman: Long,
  nearestInstallment: InstallmentEntity?,
  today: JalaliDate,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(Brush.linearGradient(listOf(HeroEmeraldStart, HeroEmeraldEnd)))
      .padding(20.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "جمع اقساط باقی‌مانده",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.88f),
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color.White.copy(alpha = 0.18f),
        ) {
          Text(
            text = "${PersianFormatter.toPersianDigits(unpaidCount.toString())} قسط پیش‌رو",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = PersianFormatter.formatToman(totalUnpaidToman),
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        modifier = Modifier.testTag("hero_total_unpaid"),
      )

      if (nearestInstallment != null) {
        val dueDate = nearestInstallment.toJalaliDate()
        val diff = today.daysUntil(dueDate)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White.copy(alpha = 0.14f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "نزدیک‌ترین سررسید: ${nearestInstallment.title}",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${dueDate.formatPersian()} (${PersianFormatter.formatRelativeDays(diff)})",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InstallmentCard(
  item: InstallmentEntity,
  today: JalaliDate,
  onClick: () -> Unit,
  onTogglePaid: () -> Unit,
) {
  val dueDate = item.toJalaliDate()
  val daysUntil = today.daysUntil(dueDate)

  val (statusText, statusColor) = when {
    item.isPaid -> "پرداخت‌شده" to StatusPaidGreen
    daysUntil < 0L -> PersianFormatter.formatRelativeDays(daysUntil) to StatusOverdueRed
    daysUntil <= 1L -> PersianFormatter.formatRelativeDays(daysUntil) to StatusSoonAmber
    else -> PersianFormatter.formatRelativeDays(daysUntil) to MaterialTheme.colorScheme.primary
  }

  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (!item.isPaid && daysUntil <= 1L) {
        statusColor.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("installment_card_${item.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = PersianFormatter.formatInstallmentNumber(
              item.installmentNumber,
              item.totalInstallments,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = statusColor.copy(alpha = 0.14f),
        ) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = dueDate.formatPersian(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Text(
          text = PersianFormatter.formatToman(item.amountToman),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      if (!item.isPaid) {
        FilledTonalButton(
          onClick = onTogglePaid,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("mark_paid_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.mark_paid_cta))
        }
      }
    }
  }
}

@Composable
private fun EmptyInstallmentState(
  isUnpaidTab: Boolean,
  onAddClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ReceiptLong,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = if (isUnpaidTab) {
          "هیچ قسط پرداخت‌نشده‌ای ندارید"
        } else {
          "هنوز قسطی پرداخت نشده است"
        },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (isUnpaidTab) {
          "برای ثبت قسط جدید از دکمه «+ افزودن قسط» استفاده کنید."
        } else {
          "اقساطی که به‌عنوان پرداخت‌شده علامت بزنید در اینجا نمایش داده می‌شوند."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (isUnpaidTab) {
        TextButton(onClick = onAddClick) {
          Text(stringResource(R.string.add_installment_cta))
        }
      }
    }
  }
}
