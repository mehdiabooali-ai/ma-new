package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.InstallmentNotificationHelper
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.screens.AddInstallmentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstallmentDetailScreen
import com.example.ui.theme.InstallmentReminderTheme
import com.example.widget.PinWidgetOutcome
import com.example.widget.WidgetPinHelper

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels {
    MainViewModel.Factory(application)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    InstallmentNotificationHelper.ensureChannel(this)
    handleIntent(intent)

    setContent {
      InstallmentReminderTheme {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(state.snackbarMessage) {
          val msg = state.snackbarMessage
          if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
          }
        }

        when (val screen = state.screen) {
          AppScreen.Loading -> {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }

          is AppScreen.AddInstallment -> {
            AddInstallmentScreen(
              isFirstLaunch = screen.isFirstLaunch,
              today = state.today,
              onSave = { title, amountToman, firstDueDate, totalCount ->
                viewModel.saveInstallmentSeries(
                  title = title,
                  amountToman = amountToman,
                  firstDueDate = firstDueDate,
                  totalCount = totalCount,
                )
              },
              onCancel = { viewModel.closeAddInstallment() },
            )
          }

          AppScreen.Home -> {
            HomeScreen(
              state = state,
              snackbarHostState = snackbarHostState,
              onAddClick = { viewModel.openAddInstallment() },
              onSelectTab = { viewModel.selectTab(it) },
              onInstallmentClick = { viewModel.openDetail(it) },
              onMarkPaid = { id, isPaid -> viewModel.setPaidStatus(id, isPaid) },
              onAddWidgetClick = {
                when (WidgetPinHelper.requestPinInstallmentWidget(this@MainActivity)) {
                  PinWidgetOutcome.PIN_DIALOG_LAUNCHED -> {
                    viewModel.showMessage("پنجره تأیید افزودن ویجت باز شد.")
                  }
                  PinWidgetOutcome.UNSUPPORTED_SHOW_MANUAL_GUIDE -> {
                    viewModel.showManualWidgetGuide()
                  }
                }
              },
              onDismissWidgetGuide = { viewModel.dismissManualWidgetGuide() },
            )
          }

          is AppScreen.Detail -> {
            val detail = state.detailInstallment
            if (detail != null) {
              InstallmentDetailScreen(
                installment = detail,
                series = state.detailSeries,
                today = state.today,
                onBack = { viewModel.closeDetail() },
                onTogglePaid = { id, isPaid -> viewModel.setPaidStatus(id, isPaid) },
                onSelectInstallment = { viewModel.openDetail(it) },
                onDeleteSingle = { viewModel.deleteInstallment(it) },
                onDeleteSeries = { viewModel.deleteSeries(it) },
              )
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntent(intent)
  }

  private fun handleIntent(intent: Intent?) {
    val installmentId = intent?.getLongExtra(
      InstallmentNotificationHelper.EXTRA_INSTALLMENT_ID,
      -1L,
    ) ?: -1L
    if (installmentId > 0L) {
      viewModel.openInstallmentFromIntent(installmentId)
    }
  }
}
