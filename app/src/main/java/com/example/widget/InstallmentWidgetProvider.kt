package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.InstallmentEntity
import com.example.data.repository.WidgetUpdaterContract
import com.example.domain.jalali.PersianFormatter
import com.example.notifications.InstallmentNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class InstallmentWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val dao = AppDatabase.getInstance(context).installmentDao()
        val upcoming = dao.getUpcomingUnpaidSync(limit = 3)
        val totalUnpaid = dao.getUnpaidCountSync()
        val views = buildRemoteViews(context, upcoming, totalUnpaid)
        appWidgetIds.forEach { widgetId ->
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    private data class SlotIds(
      val containerId: Int,
      val titleId: Int,
      val dateId: Int,
      val amountId: Int,
    )

    private val SLOTS = listOf(
      SlotIds(
        R.id.widget_item_1,
        R.id.widget_item_1_title,
        R.id.widget_item_1_date,
        R.id.widget_item_1_amount,
      ),
      SlotIds(
        R.id.widget_item_2,
        R.id.widget_item_2_title,
        R.id.widget_item_2_date,
        R.id.widget_item_2_amount,
      ),
      SlotIds(
        R.id.widget_item_3,
        R.id.widget_item_3_title,
        R.id.widget_item_3_date,
        R.id.widget_item_3_amount,
      ),
    )

    fun buildRemoteViews(
      context: Context,
      upcoming: List<InstallmentEntity>,
      totalUnpaid: Int,
    ): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_installments)

      val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val openAppPendingIntent = PendingIntent.getActivity(
        context,
        0,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      views.setOnClickPendingIntent(R.id.widget_header, openAppPendingIntent)
      views.setOnClickPendingIntent(R.id.widget_empty_view, openAppPendingIntent)

      val badgeText = if (totalUnpaid == 0) {
        context.getString(R.string.widget_badge_all_paid)
      } else {
        context.getString(
          R.string.widget_badge_count,
          PersianFormatter.toPersianDigits(totalUnpaid.toString()),
        )
      }
      views.setTextViewText(R.id.widget_count_badge, badgeText)

      if (upcoming.isEmpty()) {
        views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
        SLOTS.forEach { slot -> views.setViewVisibility(slot.containerId, View.GONE) }
      } else {
        views.setViewVisibility(R.id.widget_empty_view, View.GONE)
        SLOTS.forEachIndexed { index, slot ->
          val item = upcoming.getOrNull(index)
          if (item == null) {
            views.setViewVisibility(slot.containerId, View.GONE)
          } else {
            views.setViewVisibility(slot.containerId, View.VISIBLE)
            val titleWithNumber =
              "${item.title} (${PersianFormatter.formatInstallmentNumber(item.installmentNumber, item.totalInstallments)})"
            views.setTextViewText(slot.titleId, titleWithNumber)
            views.setTextViewText(slot.dateId, item.toJalaliDate().formatPersian())
            views.setTextViewText(slot.amountId, PersianFormatter.formatToman(item.amountToman))

            val detailIntent = Intent(context, MainActivity::class.java).apply {
              flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
              data = Uri.parse("installment://detail/${item.id}")
              putExtra(InstallmentNotificationHelper.EXTRA_INSTALLMENT_ID, item.id)
            }
            val detailPendingIntent = PendingIntent.getActivity(
              context,
              item.id.toInt(),
              detailIntent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(slot.containerId, detailPendingIntent)
          }
        }
      }

      return views
    }
  }
}

class InstallmentWidgetUpdater(
  private val context: Context,
) : WidgetUpdaterContract {

  private val appContext = context.applicationContext

  override suspend fun updateWidgets() {
    val manager = AppWidgetManager.getInstance(appContext)
    val component = ComponentName(appContext, InstallmentWidgetProvider::class.java)
    val widgetIds = manager.getAppWidgetIds(component)
    if (widgetIds.isEmpty()) return

    val dao = AppDatabase.getInstance(appContext).installmentDao()
    val upcoming = dao.getUpcomingUnpaidSync(limit = 3)
    val totalUnpaid = dao.getUnpaidCountSync()
    val views = InstallmentWidgetProvider.buildRemoteViews(appContext, upcoming, totalUnpaid)
    widgetIds.forEach { widgetId ->
      manager.updateAppWidget(widgetId, views)
    }
  }
}
