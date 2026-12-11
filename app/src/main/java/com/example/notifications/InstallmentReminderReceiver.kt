package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class InstallmentReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val installmentId = intent.getLongExtra(InstallmentNotificationHelper.EXTRA_INSTALLMENT_ID, -1L)
    if (installmentId <= 0L) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val dao = AppDatabase.getInstance(context).installmentDao()
        val installment = dao.getByIdSync(installmentId)
        if (installment != null && !installment.isPaid) {
          InstallmentNotificationHelper.showDueTomorrowNotification(context, installment)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
