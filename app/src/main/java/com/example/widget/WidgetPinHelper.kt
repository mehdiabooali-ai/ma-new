package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

enum class PinWidgetOutcome {
  PIN_DIALOG_LAUNCHED,
  UNSUPPORTED_SHOW_MANUAL_GUIDE,
}

object WidgetPinHelper {

  fun requestPinInstallmentWidget(context: Context): PinWidgetOutcome {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return PinWidgetOutcome.UNSUPPORTED_SHOW_MANUAL_GUIDE
    }
    val appWidgetManager = AppWidgetManager.getInstance(context) ?: return PinWidgetOutcome.UNSUPPORTED_SHOW_MANUAL_GUIDE
    if (!appWidgetManager.isRequestPinAppWidgetSupported) {
      return PinWidgetOutcome.UNSUPPORTED_SHOW_MANUAL_GUIDE
    }
    val provider = ComponentName(context, InstallmentWidgetProvider::class.java)
    val accepted = try {
      appWidgetManager.requestPinAppWidget(provider, null, null)
    } catch (_: IllegalStateException) {
      false
    } catch (_: UnsupportedOperationException) {
      false
    }
    return if (accepted) {
      PinWidgetOutcome.PIN_DIALOG_LAUNCHED
    } else {
      PinWidgetOutcome.UNSUPPORTED_SHOW_MANUAL_GUIDE
    }
  }
}
