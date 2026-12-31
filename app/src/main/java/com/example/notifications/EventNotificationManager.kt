package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ChurchEventItem
import com.example.model.DailyReflection
import com.example.model.DailyReflectionCatalog
import com.example.model.DiscipuladoItem
import com.example.model.PastoralChatThread
import com.example.model.PrayerRequestItem
import com.example.model.SermonItem
import java.util.concurrent.TimeUnit

data class ScheduledReminderSpec(
  val reminderType: String,
  val triggerAtMillis: Long,
  val requestCode: Int,
)

object EventNotificationManager {
  const val CHANNEL_ID = "mila_toluca_eventos_channel"
  const val CHANNEL_NAME = "Eventos y Recordatorios"
  const val CHANNEL_DESCRIPTION = "Avisos de nuevos eventos y recordatorios cercanos en Lazos de amor"

  const val PASTORAL_CHAT_CHANNEL_ID = "mila_toluca_consejeria_channel"
  const val PASTORAL_CHAT_CHANNEL_NAME = "Consejería Pastoral"
  const val PASTORAL_CHAT_CHANNEL_DESCRIPTION =
    "Respuestas privadas del Equipo Pastoral de Lazos de amor"

  const val DISCIPULADO_CHANNEL_ID = "mila_toluca_discipulados_channel"
  const val DISCIPULADO_CHANNEL_NAME = "Discipulados"
  const val DISCIPULADO_CHANNEL_DESCRIPTION =
    "Avisos cuando hay un nuevo estudio de Discipulado disponible en Lazos de amor"

  const val SERMON_CHANNEL_ID = "lazos_amor_predicas_channel"
  const val SERMON_CHANNEL_NAME = "Prédicas y Transmisiones"
  const val SERMON_CHANNEL_DESCRIPTION =
    "Avisos de nuevas prédicas y transmisiones en vivo en Lazos de amor"

  const val DAILY_REFLECTION_CHANNEL_ID = "lazos_amor_reflexion_diaria_channel"
  const val DAILY_REFLECTION_CHANNEL_NAME = "Reflexión del día"
  const val DAILY_REFLECTION_CHANNEL_DESCRIPTION =
    "Versículo bíblico y reflexión devocional diaria en Lazos de amor"

  const val ACTION_DAILY_REFLECTION_ALARM =
    "com.example.notifications.ACTION_DAILY_REFLECTION_ALARM"

  const val EXTRA_OPEN_EVENTS = "extra_open_events"
  const val EXTRA_OPEN_PASTORAL_CHAT = "extra_open_pastoral_chat"
  const val EXTRA_OPEN_DISCIPULADO = "extra_open_discipulado"
  const val EXTRA_OPEN_SERVICES = "extra_open_services"
  const val EXTRA_OPEN_DAILY_REFLECTION = "extra_open_daily_reflection"
  const val EXTRA_OPEN_PASTORAL_PANEL_CHAT = "extra_open_pastoral_panel_chat"
  const val EXTRA_OPEN_PASTORAL_PANEL_PRAYER = "extra_open_pastoral_panel_prayer"
  const val EXTRA_ADMIN_CHAT_ID = "extra_admin_chat_id"
  const val EXTRA_DISCIPULADO_ID = "extra_discipulado_id"
  const val EXTRA_EVENT_ID = "extra_event_id"
  const val EXTRA_EVENT_TITLE = "extra_event_title"
  const val EXTRA_EVENT_TIME = "extra_event_time"
  const val EXTRA_EVENT_PLACE = "extra_event_place"
  const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

  const val REMINDER_TYPE_ONE_DAY = "1d"
  const val REMINDER_TYPE_TWO_HOURS = "2h"

  private const val DAILY_REFLECTION_NOTIFICATION_ID = 7023
  private const val DAILY_REFLECTION_ALARM_REQUEST_CODE = 7024

  private val ONE_DAY_MS = TimeUnit.DAYS.toMillis(1)
  private val TWO_HOURS_MS = TimeUnit.HOURS.toMillis(2)

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(true)
          }
        manager.createNotificationChannel(channel)
      }
      if (manager.getNotificationChannel(PASTORAL_CHAT_CHANNEL_ID) == null) {
        val chatChannel =
          NotificationChannel(
            PASTORAL_CHAT_CHANNEL_ID,
            PASTORAL_CHAT_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = PASTORAL_CHAT_CHANNEL_DESCRIPTION
            enableVibration(true)
          }
        manager.createNotificationChannel(chatChannel)
      }
      if (manager.getNotificationChannel(DISCIPULADO_CHANNEL_ID) == null) {
        val discipuladoChannel =
          NotificationChannel(
            DISCIPULADO_CHANNEL_ID,
            DISCIPULADO_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = DISCIPULADO_CHANNEL_DESCRIPTION
            enableVibration(true)
          }
        manager.createNotificationChannel(discipuladoChannel)
      }
      if (manager.getNotificationChannel(SERMON_CHANNEL_ID) == null) {
        val sermonChannel =
          NotificationChannel(
            SERMON_CHANNEL_ID,
            SERMON_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = SERMON_CHANNEL_DESCRIPTION
            enableVibration(true)
          }
        manager.createNotificationChannel(sermonChannel)
      }
      if (manager.getNotificationChannel(DAILY_REFLECTION_CHANNEL_ID) == null) {
        val reflectionChannel =
          NotificationChannel(
            DAILY_REFLECTION_CHANNEL_ID,
            DAILY_REFLECTION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = DAILY_REFLECTION_CHANNEL_DESCRIPTION
            enableVibration(true)
          }
        manager.createNotificationChannel(reflectionChannel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  fun canPostNotifications(context: Context): Boolean =
    hasNotificationPermission(context) &&
      NotificationManagerCompat.from(context).areNotificationsEnabled()

  fun notifyDailyReflection(
    context: Context,
    reflection: DailyReflection = DailyReflectionCatalog.reflectionForOffset(0),
  ): Boolean {
    ensureChannel(context)
    if (!canPostNotifications(context)) return false

    val body = "\"${reflection.verseText}\" — ${reflection.verseReference}"
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_DAILY_REFLECTION, true)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        DAILY_REFLECTION_NOTIFICATION_ID,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, DAILY_REFLECTION_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle("Reflexión del día · Lazos de amor")
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(DAILY_REFLECTION_NOTIFICATION_ID, notification)
      true
    }.getOrDefault(false)
  }

  fun scheduleDailyReflectionAlarm(
    context: Context,
    hour: Int,
    minute: Int,
    lastNotifiedDateKey: String = "",
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    ensureChannel(context)
    val triggerAt =
      DailyReflectionNotificationStore.computeNextTriggerAtMillis(
        hour = hour,
        minute = minute,
        nowMillis = nowMillis,
        lastNotifiedDateKey = lastNotifiedDateKey,
      )
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return triggerAt
    val pendingIntent = buildDailyReflectionAlarmPendingIntent(context)
    runCatching {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAt,
        pendingIntent,
      )
    }
    return triggerAt
  }

  fun cancelDailyReflectionAlarm(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent =
      Intent(context, DailyReflectionReceiver::class.java).apply {
        action = ACTION_DAILY_REFLECTION_ALARM
      }
    val existing =
      PendingIntent.getBroadcast(
        context,
        DAILY_REFLECTION_ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (existing != null) {
      alarmManager.cancel(existing)
      existing.cancel()
    }
  }

  private fun buildDailyReflectionAlarmPendingIntent(context: Context): PendingIntent {
    val intent =
      Intent(context, DailyReflectionReceiver::class.java).apply {
        action = ACTION_DAILY_REFLECTION_ALARM
      }
    return PendingIntent.getBroadcast(
      context,
      DAILY_REFLECTION_ALARM_REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun notifyNewEvent(context: Context, event: ChurchEventItem): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val body = "${event.titulo} • ${event.formattedDateTimeSummary} en ${event.lugar}"
    return postNotification(
      context = context,
      notificationId = ("new_${event.id}").hashCode(),
      title = "📅 Nuevo evento en Lazos de amor",
      body = body,
      eventId = event.id,
    )
  }

  fun notifyNewDiscipulado(context: Context, discipulado: DiscipuladoItem): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val notificationId = ("discipulado_${discipulado.id}").hashCode()
    val cleanTitle = discipulado.titulo.trim().ifBlank { "Estudio bíblico disponible en Lazos de amor" }
    val cleanPasaje = discipulado.pasaje.trim()
    val body = if (cleanPasaje.isNotBlank()) "$cleanTitle • $cleanPasaje" else cleanTitle
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_DISCIPULADO, true)
        putExtra(EXTRA_DISCIPULADO_ID, discipulado.id)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, DISCIPULADO_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle("Nuevo Discipulado disponible")
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    }.getOrDefault(false)
  }

  fun notifyPastorReply(
    context: Context,
    senderName: String,
    messagePreview: String,
    messageId: String,
  ): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val cleanSender = senderName.trim().ifBlank { "Equipo Pastoral Lazos de amor" }
    val cleanPreview = messagePreview.trim().ifBlank { "Tienes una nueva respuesta pastoral." }
    val notificationId = ("pastor_reply_$messageId").hashCode()

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_PASTORAL_CHAT, true)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, PASTORAL_CHAT_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle("💬 $cleanSender te respondió")
        .setContentText(cleanPreview)
        .setStyle(NotificationCompat.BigTextStyle().bigText(cleanPreview))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    }.getOrDefault(false)
  }

  fun notifyNewSermon(context: Context, sermon: SermonItem): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val notificationId = ("predica_${sermon.id}").hashCode()
    val title =
      if (sermon.esEnVivo) "🔴 Transmisión en vivo • Lazos de amor"
      else "🎬 Nueva prédica disponible"
    val body =
      buildString {
        append(sermon.titulo.trim().ifBlank { "Nueva enseñanza disponible" })
        if (sermon.predicador.isNotBlank()) {
          append(" • ")
          append(sermon.predicador.trim())
        }
      }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_SERVICES, true)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, SERMON_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    }.getOrDefault(false)
  }

  fun notifyAdminNewCongregantMessage(context: Context, thread: PastoralChatThread): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val notificationId = ("admin_chat_${thread.chatId}").hashCode()
    val cleanSender = thread.nombreCongregante.trim().ifBlank { "Congregante" }
    val cleanPreview =
      thread.ultimoMensaje.trim().ifBlank { "Envió un nuevo mensaje en Consejería Pastoral." }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_PASTORAL_PANEL_CHAT, true)
        putExtra(EXTRA_ADMIN_CHAT_ID, thread.chatId)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, PASTORAL_CHAT_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle("📩 Mensaje pastoral de $cleanSender")
        .setContentText(cleanPreview)
        .setStyle(NotificationCompat.BigTextStyle().bigText(cleanPreview))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    }.getOrDefault(false)
  }

  fun notifyAdminNewPrayerRequest(context: Context, request: PrayerRequestItem): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val notificationId = ("admin_prayer_${request.id}").hashCode()
    val cleanSender = request.nombre.trim().ifBlank { "Miembro de Lazos de amor" }
    val cleanPreview = request.mensaje.trim().ifBlank { "Envió una nueva petición de oración." }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_PASTORAL_PANEL_PRAYER, true)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, PASTORAL_CHAT_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle("🙏 Nueva petición de oración de $cleanSender")
        .setContentText(cleanPreview)
        .setStyle(NotificationCompat.BigTextStyle().bigText(cleanPreview))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    }.getOrDefault(false)
  }

  fun notifyScheduledReminder(
    context: Context,
    eventId: String,
    titulo: String,
    horaTexto: String,
    lugar: String,
    reminderType: String,
  ): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val title =
      if (reminderType == REMINDER_TYPE_TWO_HOURS) {
        "⛪ En 2 horas inicia el evento"
      } else {
        "⏰ Mañana es el evento en Lazos de amor"
      }
    val timeInfo = horaTexto.ifBlank { "Horario por confirmar" }
    val placeInfo = lugar.ifBlank { "Iglesia Lazos de amor" }
    val body = "$titulo • $timeInfo en $placeInfo"

    return postNotification(
      context = context,
      notificationId = ("rem_${eventId}_$reminderType").hashCode(),
      title = title,
      body = body,
      eventId = eventId,
    )
  }

  fun computeReminderSpecs(
    event: ChurchEventItem,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ScheduledReminderSpec> {
    if (event.id.isBlank() || event.fechaMillis <= nowMillis) return emptyList()
    val specs = mutableListOf<ScheduledReminderSpec>()
    val oneDayAt = event.fechaMillis - ONE_DAY_MS
    if (oneDayAt > nowMillis) {
      specs.add(
        ScheduledReminderSpec(
          reminderType = REMINDER_TYPE_ONE_DAY,
          triggerAtMillis = oneDayAt,
          requestCode = ("${event.id}_$REMINDER_TYPE_ONE_DAY").hashCode(),
        )
      )
    }
    val twoHoursAt = event.fechaMillis - TWO_HOURS_MS
    if (twoHoursAt > nowMillis) {
      specs.add(
        ScheduledReminderSpec(
          reminderType = REMINDER_TYPE_TWO_HOURS,
          triggerAtMillis = twoHoursAt,
          requestCode = ("${event.id}_$REMINDER_TYPE_TWO_HOURS").hashCode(),
        )
      )
    }
    return specs
  }

  fun scheduleRemindersForEvent(
    context: Context,
    event: ChurchEventItem,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val specs = computeReminderSpecs(event, nowMillis)
    specs.forEach { spec ->
      val pendingIntent = buildReminderPendingIntent(context, event, spec.reminderType, spec.requestCode)
      runCatching {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          spec.triggerAtMillis,
          pendingIntent,
        )
      }
    }
  }

  fun cancelRemindersForEvent(context: Context, eventId: String) {
    if (eventId.isBlank()) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    listOf(REMINDER_TYPE_ONE_DAY, REMINDER_TYPE_TWO_HOURS).forEach { type ->
      val requestCode = ("${eventId}_$type").hashCode()
      val intent = Intent(context, EventReminderReceiver::class.java)
      val existing =
        PendingIntent.getBroadcast(
          context,
          requestCode,
          intent,
          PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
      if (existing != null) {
        alarmManager.cancel(existing)
        existing.cancel()
      }
    }
  }

  private fun buildReminderPendingIntent(
    context: Context,
    event: ChurchEventItem,
    reminderType: String,
    requestCode: Int,
  ): PendingIntent {
    val intent =
      Intent(context, EventReminderReceiver::class.java).apply {
        putExtra(EXTRA_EVENT_ID, event.id)
        putExtra(EXTRA_EVENT_TITLE, event.titulo)
        putExtra(EXTRA_EVENT_TIME, event.horaTexto)
        putExtra(EXTRA_EVENT_PLACE, event.lugar)
        putExtra(EXTRA_REMINDER_TYPE, reminderType)
      }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun postNotification(
    context: Context,
    notificationId: Int,
    title: String,
    body: String,
    eventId: String,
  ): Boolean {
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_EVENTS, true)
        putExtra(EXTRA_EVENT_ID, eventId)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_event_calendar_notification)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    }.getOrDefault(false)
  }
}
