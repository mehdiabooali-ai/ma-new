package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.InstallmentEntity
import com.example.data.repository.InstallmentRepository
import com.example.domain.jalali.JalaliDate
import com.example.notifications.AlarmReminderScheduler
import com.example.widget.InstallmentWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InstallmentTab {
  UNPAID,
  PAID,
}

sealed interface AppScreen {
  data object Loading : AppScreen
  data class AddInstallment(val isFirstLaunch: Boolean) : AppScreen
  data object Home : AppScreen
  data class Detail(val installmentId: Long) : AppScreen
}

data class MainUiState(
  val screen: AppScreen = AppScreen.Loading,
  val unpaidInstallments: List<InstallmentEntity> = emptyList(),
  val paidInstallments: List<InstallmentEntity> = emptyList(),
  val selectedTab: InstallmentTab = InstallmentTab.UNPAID,
  val totalUnpaidToman: Long = 0L,
  val today: JalaliDate = JalaliDate.today(),
  val detailInstallment: InstallmentEntity? = null,
  val detailSeries: List<InstallmentEntity> = emptyList(),
  val showManualWidgetGuide: Boolean = false,
  val snackbarMessage: String? = null,
)

private data class NavState(
  val forceHome: Boolean = false,
  val showAddForm: Boolean = false,
  val detailId: Long? = null,
  val selectedTab: InstallmentTab = InstallmentTab.UNPAID,
  val showManualWidgetGuide: Boolean = false,
  val snackbarMessage: String? = null,
)

class MainViewModel(
  private val repository: InstallmentRepository,
) : ViewModel() {

  private val navState = MutableStateFlow(NavState())

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  private val selectedDetailFlow = navState
    .flatMapLatest { nav ->
      val id = nav.detailId
      if (id == null) flowOf(null) else repository.observeInstallment(id)
    }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  private val selectedSeriesFlow = selectedDetailFlow
    .flatMapLatest { entity ->
      if (entity == null) flowOf(emptyList()) else repository.observeSeries(entity.seriesId)
    }

  val uiState: StateFlow<MainUiState> = combine(
    repository.totalCount,
    repository.unpaidInstallments,
    repository.paidInstallments,
    navState,
    selectedDetailFlow,
    selectedSeriesFlow,
  ) { values ->
    val totalCount = values[0] as Int
    @Suppress("UNCHECKED_CAST")
    val unpaid = values[1] as List<InstallmentEntity>
    @Suppress("UNCHECKED_CAST")
    val paid = values[2] as List<InstallmentEntity>
    val nav = values[3] as NavState
    val detail = values[4] as InstallmentEntity?
    @Suppress("UNCHECKED_CAST")
    val series = values[5] as List<InstallmentEntity>

    val screen = when {
      nav.detailId != null && detail != null -> AppScreen.Detail(detail.id)
      nav.showAddForm -> AppScreen.AddInstallment(isFirstLaunch = totalCount == 0)
      totalCount == 0 && !nav.forceHome -> AppScreen.AddInstallment(isFirstLaunch = true)
      else -> AppScreen.Home
    }

    MainUiState(
      screen = screen,
      unpaidInstallments = unpaid,
      paidInstallments = paid,
      selectedTab = nav.selectedTab,
      totalUnpaidToman = unpaid.sumOf { it.amountToman },
      today = JalaliDate.today(),
      detailInstallment = detail,
      detailSeries = series,
      showManualWidgetGuide = nav.showManualWidgetGuide,
      snackbarMessage = nav.snackbarMessage,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = MainUiState(screen = AppScreen.Loading),
  )

  fun openInstallmentFromIntent(installmentId: Long) {
    if (installmentId > 0L) {
      navState.update {
        it.copy(
          forceHome = true,
          showAddForm = false,
          detailId = installmentId,
        )
      }
    }
  }

  fun openAddInstallment() {
    navState.update { it.copy(showAddForm = true, detailId = null) }
  }

  fun closeAddInstallment() {
    navState.update { it.copy(showAddForm = false, forceHome = true) }
  }

  fun openDetail(installmentId: Long) {
    navState.update { it.copy(detailId = installmentId, showAddForm = false) }
  }

  fun closeDetail() {
    navState.update { it.copy(detailId = null, forceHome = true) }
  }

  fun selectTab(tab: InstallmentTab) {
    navState.update { it.copy(selectedTab = tab) }
  }

  fun showManualWidgetGuide() {
    navState.update { it.copy(showManualWidgetGuide = true) }
  }

  fun dismissManualWidgetGuide() {
    navState.update { it.copy(showManualWidgetGuide = false) }
  }

  fun showMessage(message: String) {
    navState.update { it.copy(snackbarMessage = message) }
  }

  fun clearMessage() {
    navState.update { it.copy(snackbarMessage = null) }
  }

  fun saveInstallmentSeries(
    title: String,
    amountToman: Long,
    firstDueDate: JalaliDate,
    totalCount: Int,
  ) {
    viewModelScope.launch {
      repository.addInstallmentSeries(
        title = title,
        amountToman = amountToman,
        firstDueDate = firstDueDate,
        totalCount = totalCount,
      )
      navState.update {
        it.copy(
          forceHome = true,
          showAddForm = false,
          selectedTab = InstallmentTab.UNPAID,
          snackbarMessage = "اقساط ثبت شد و یادآوری روز قبل ساعت ۹ صبح تنظیم گردید.",
        )
      }
    }
  }

  fun setPaidStatus(id: Long, isPaid: Boolean) {
    viewModelScope.launch {
      repository.setPaidStatus(id, isPaid)
      val msg = if (isPaid) {
        "قسط به‌عنوان پرداخت‌شده ثبت و یادآوری آن لغو شد."
      } else {
        "قسط به فهرست پرداخت‌نشده بازگردانده شد."
      }
      navState.update { it.copy(snackbarMessage = msg) }
    }
  }

  fun deleteInstallment(id: Long) {
    viewModelScope.launch {
      repository.deleteInstallment(id)
      navState.update {
        it.copy(
          detailId = null,
          forceHome = true,
          snackbarMessage = "قسط حذف شد.",
        )
      }
    }
  }

  fun deleteSeries(seriesId: String) {
    viewModelScope.launch {
      repository.deleteSeries(seriesId)
      navState.update {
        it.copy(
          detailId = null,
          forceHome = true,
          snackbarMessage = "مجموعه اقساط حذف شد.",
        )
      }
    }
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val db = AppDatabase.getInstance(application)
      val repo = InstallmentRepository(
        dao = db.installmentDao(),
        reminderScheduler = AlarmReminderScheduler(application),
        widgetUpdater = InstallmentWidgetUpdater(application),
      )
      return MainViewModel(repo) as T
    }
  }
}
