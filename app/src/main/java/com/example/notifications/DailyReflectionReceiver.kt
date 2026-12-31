package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.model.DailyReflectionCatalog
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyReflectionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val appContext = context.applicationContext
    val action = intent.action
    val pendingResult = goAsync()

    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val store = DailyReflectionNotificationStore(appContext)
        val prefs = store.getPrefs()
        if (!prefs.enabled) {
          EventNotificationManager.cancelDailyReflectionAlarm(appContext)
          return@launch
        }

        val isRescheduleOnlyAction =
          action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED

        val nowMillis = System.currentTimeMillis()
        val todayKey = DailyReflectionNotificationStore.localDateKey(nowMillis)

        if (!isRescheduleOnlyAction || DailyReflectionNotificationStore.isDueTodayAndUnnotified(prefs, nowMillis)) {
          if (prefs.lastNotifiedDateKey != todayKey) {
            val reflection = DailyReflectionCatalog.reflectionForCalendar(Calendar.getInstance())
            val posted = EventNotificationManager.notifyDailyReflection(appContext, reflection)
            if (posted) {
              store.markNotifiedToday(todayKey)
              EventNotificationManager.scheduleDailyReflectionAlarm(
                context = appContext,
                hour = prefs.hour,
                minute = prefs.minute,
                lastNotifiedDateKey = todayKey,
                nowMillis = nowMillis,
              )
              return@launch
            }
          }
        }

        EventNotificationManager.scheduleDailyReflectionAlarm(
          context = appContext,
          hour = prefs.hour,
          minute = prefs.minute,
          lastNotifiedDateKey = prefs.lastNotifiedDateKey,
          nowMillis = nowMillis,
        )
      } finally {
        pendingResult.finish()
      }
    }
  }
}
