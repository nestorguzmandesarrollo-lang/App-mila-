package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.ComunicadoRepository
import com.example.data.DiscipuladoRepository
import com.example.data.EventRepository
import com.example.data.SermonRepository
import com.example.data.isFirestoreOfflineOrTransientError
import com.example.model.DailyReflectionCatalog
import com.google.firebase.FirebaseApp
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Trabajador periódico (cada 15 min) de respaldo para sincronizar "discipulados", "eventos"
 * y "predicas" desde Firebase Firestore cuando la app no está en primer plano y notificar novedades sin repetir.
 */
class FirestoreSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    runCatching {
      if (FirebaseApp.getApps(applicationContext).isEmpty()) {
        FirebaseApp.initializeApp(applicationContext)
      }
    }

    EventNotificationManager.ensureChannel(applicationContext)

    ComunicadoRepository.enableFirestoreNetwork(applicationContext)

    val discipuladoRepo = DiscipuladoRepository(applicationContext)
    val eventRepo = EventRepository(applicationContext)
    val sermonRepo = SermonRepository(applicationContext)

    var transientFailure = false
    val now = System.currentTimeMillis()

    val discipuladosResult = discipuladoRepo.fetchCloudDiscipuladosOnce()
    discipuladosResult.fold(
      onSuccess = { items ->
        val newlyAdded = discipuladoRepo.claimUnnotifiedDiscipulados(items, nowMillis = now)
        newlyAdded.forEach { newItem ->
          EventNotificationManager.notifyNewDiscipulado(applicationContext, newItem)
        }
      },
      onFailure = { err ->
        if (isFirestoreOfflineOrTransientError(err)) {
          transientFailure = true
        }
      },
    )

    val eventsResult = eventRepo.fetchCloudEventsOnce()
    eventsResult.fold(
      onSuccess = { events ->
        val newlyAdded = eventRepo.claimUnnotifiedEvents(events)
        newlyAdded.forEach { newEvent ->
          if (newEvent.fechaMillis > now - 86_400_000L) {
            EventNotificationManager.notifyNewEvent(applicationContext, newEvent)
          }
        }
        events.forEach { item ->
          if (item.fechaMillis > now) {
            EventNotificationManager.scheduleRemindersForEvent(applicationContext, item, now)
          }
        }
      },
      onFailure = { err ->
        if (isFirestoreOfflineOrTransientError(err)) {
          transientFailure = true
        }
      },
    )

    val sermonsResult = sermonRepo.fetchCloudSermonsOnce()
    sermonsResult.fold(
      onSuccess = { sermons ->
        val newlyAdded = sermonRepo.claimUnnotifiedSermons(sermons, nowMillis = now)
        newlyAdded.forEach { newSermon ->
          EventNotificationManager.notifyNewSermon(applicationContext, newSermon)
        }
      },
      onFailure = { err ->
        if (isFirestoreOfflineOrTransientError(err)) {
          transientFailure = true
        }
      },
    )

    val reflectionStore = DailyReflectionNotificationStore(applicationContext)
    val reflectionPrefs = reflectionStore.getPrefs()
    if (DailyReflectionNotificationStore.isDueTodayAndUnnotified(reflectionPrefs, now)) {
      val todayKey = DailyReflectionNotificationStore.localDateKey(now)
      val reflection = DailyReflectionCatalog.reflectionForCalendar(Calendar.getInstance())
      if (EventNotificationManager.notifyDailyReflection(applicationContext, reflection)) {
        reflectionStore.markNotifiedToday(todayKey)
        EventNotificationManager.scheduleDailyReflectionAlarm(
          context = applicationContext,
          hour = reflectionPrefs.hour,
          minute = reflectionPrefs.minute,
          lastNotifiedDateKey = todayKey,
          nowMillis = now,
        )
      }
    }

    return if (transientFailure &&
      discipuladosResult.isFailure &&
      eventsResult.isFailure &&
      sermonsResult.isFailure &&
      runAttemptCount < 3
    ) {
      Result.retry()
    } else {
      Result.success()
    }
  }
}

object FirestoreSyncScheduler {
  private const val WORK_NAME = "lazos_de_amor_firestore_sync_15m"

  fun schedulePeriodicSync(context: Context) {
    runCatching {
      val appContext = context.applicationContext
      val constraints =
        Constraints.Builder()
          .setRequiredNetworkType(NetworkType.CONNECTED)
          .build()

      val workRequest =
        PeriodicWorkRequestBuilder<FirestoreSyncWorker>(15, TimeUnit.MINUTES)
          .setConstraints(constraints)
          .build()

      WorkManager.getInstance(appContext)
        .enqueueUniquePeriodicWork(
          WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          workRequest,
        )
    }
  }
}
