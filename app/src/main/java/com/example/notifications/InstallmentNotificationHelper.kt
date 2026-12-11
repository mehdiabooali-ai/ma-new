package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.InstallmentEntity
import com.example.domain.jalali.PersianFormatter

object InstallmentNotificationHelper {

  const val CHANNEL_ID = "installment_reminders"
  const val EXTRA_INSTALLMENT_ID = "extra_installment_id"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          context.getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = context.getString(R.string.notification_channel_description)
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun showDueTomorrowNotification(context: Context, installment: InstallmentEntity) {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return

    val dueDate = installment.toJalaliDate()
    val message = PersianFormatter.formatNotificationBody(
      title = installment.title,
      amountToman = installment.amountToman,
      dueDate = dueDate,
    )

    val detailIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      data = Uri.parse("installment://detail/${installment.id}")
      putExtra(EXTRA_INSTALLMENT_ID, installment.id)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      installment.id.toInt(),
      detailIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(context.getString(R.string.notification_title))
      .setContentText(message)
      .setStyle(NotificationCompat.BigTextStyle().bigText(message))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(installment.id.toInt(), notification)
  }

  fun cancelNotification(context: Context, installmentId: Long) {
    NotificationManagerCompat.from(context).cancel(installmentId.toInt())
  }
}
