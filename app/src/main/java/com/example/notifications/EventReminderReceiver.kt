package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class EventReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val eventId = intent.getStringExtra(EventNotificationManager.EXTRA_EVENT_ID).orEmpty()
    val titulo = intent.getStringExtra(EventNotificationManager.EXTRA_EVENT_TITLE).orEmpty()
    val horaTexto = intent.getStringExtra(EventNotificationManager.EXTRA_EVENT_TIME).orEmpty()
    val lugar = intent.getStringExtra(EventNotificationManager.EXTRA_EVENT_PLACE).orEmpty()
    val reminderType =
      intent.getStringExtra(EventNotificationManager.EXTRA_REMINDER_TYPE).orEmpty()

    if (titulo.isBlank()) return

    EventNotificationManager.notifyScheduledReminder(
      context = context.applicationContext,
      eventId = eventId,
      titulo = titulo,
      horaTexto = horaTexto,
      lugar = lugar,
      reminderType = reminderType,
    )
  }
}
