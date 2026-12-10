package com.wearcast.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal fun scheduleAppUpdates(context: Context) = AppUpdateWorker.schedule(context, launch = true)

internal enum class UpdateFrequency(val label: String, val hours: Long) {
    MANUAL("Manual only", 0), LAUNCH("On launch", 0), SIX("Every 6 hours", 6),
    TWELVE("Every 12 hours", 12), DAILY("Daily", 24), WEEKLY("Weekly", 168)
}

internal fun updatePreferences(context: Context) = context.getSharedPreferences("app_updates", Context.MODE_PRIVATE)

internal fun updateFrequency(context: Context) = UpdateFrequency.entries.firstOrNull {
    it.name == updatePreferences(context).getString("frequency", UpdateFrequency.DAILY.name)
} ?: UpdateFrequency.DAILY

class AppUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        val prefs = updatePreferences(ctx)
        val repository = AppUpdateRepository(ctx)
        if (!repository.canUseGithubInstaller() || updateFrequency(ctx) == UpdateFrequency.MANUAL) return@withContext Result.success()
        try {
            val update = repository.latest()
            val local = StableVersion.parse(repository.installedVersion) ?: return@withContext Result.success()
            val remote = StableVersion.parse(update.version) ?: return@withContext Result.failure()
            if (remote <= local || prefs.getString("skipTag", null) == update.tag ||
                System.currentTimeMillis() < prefs.getLong("remindAfter", 0)) return@withContext Result.success()
            if (prefs.getBoolean("autoDownload", false)) enqueueDownload(ctx)
            if (prefs.getBoolean("notifyUpdates", true) && prefs.getString("notifiedTag", null) != update.tag &&
                notifyUpdate(ctx, "WearCast update available", "${update.tag} is available in App updates.", 33)) {
                prefs.edit().putString("notifiedTag", update.tag).apply()
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val PERIODIC = "wearcast_app_updates_periodic"
        private const val LAUNCH = "wearcast_app_updates_launch"
        private const val DOWNLOAD = "wearcast_app_updates_download"

        fun schedule(context: Context, launch: Boolean = false) {
            val work = WorkManager.getInstance(context)
            val frequency = updateFrequency(context)
            if (!AppUpdateRepository(context).canUseGithubInstaller() || frequency == UpdateFrequency.MANUAL) {
                work.cancelUniqueWork(PERIODIC)
                work.cancelUniqueWork(LAUNCH)
                work.cancelUniqueWork(DOWNLOAD)
                return
            }
            val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            if (frequency == UpdateFrequency.LAUNCH) {
                work.cancelUniqueWork(PERIODIC)
                if (launch && System.currentTimeMillis() - AppUpdateRepository(context).lastChecked >= 3_600_000L) {
                    work.enqueueUniqueWork(LAUNCH, ExistingWorkPolicy.KEEP,
                        OneTimeWorkRequestBuilder<AppUpdateWorker>().setConstraints(connected).build())
                }
            } else {
                work.cancelUniqueWork(LAUNCH)
                val request = PeriodicWorkRequestBuilder<AppUpdateWorker>(frequency.hours, TimeUnit.HOURS)
                    .setConstraints(connected).build()
                work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
            }
            if (!updatePreferences(context).getBoolean("autoDownload", false)) work.cancelUniqueWork(DOWNLOAD)
        }

        internal fun enqueueDownload(context: Context) {
            val prefs = updatePreferences(context)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (prefs.getBoolean("mobileDownloads", false)) NetworkType.CONNECTED else NetworkType.UNMETERED)
                .setRequiresCharging(prefs.getBoolean("chargingOnly", false))
                .setRequiresBatteryNotLow(true)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(DOWNLOAD, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<AppUpdateDownloadWorker>().setConstraints(constraints).build())
        }
    }
}

class AppUpdateDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        val prefs = updatePreferences(ctx)
        val repository = AppUpdateRepository(ctx)
        if (!repository.canUseGithubInstaller() || !prefs.getBoolean("autoDownload", false) ||
            updateFrequency(ctx) == UpdateFrequency.MANUAL) return@withContext Result.success()
        try {
            val update = repository.cachedRelease() ?: return@withContext Result.success()
            val local = StableVersion.parse(repository.installedVersion) ?: return@withContext Result.success()
            val remote = StableVersion.parse(update.version) ?: return@withContext Result.failure()
            if (remote <= local || prefs.getString("skipTag", null) == update.tag ||
                System.currentTimeMillis() < prefs.getLong("remindAfter", 0)) return@withContext Result.success()
            val job = coroutineContext
            val alreadyDownloaded = repository.findVerified(update) != null
            if (!alreadyDownloaded) repository.download(update) { job.ensureActive() }
            if (prefs.getBoolean("notifyUpdates", true) && prefs.getString("readyTag", null) != update.tag &&
                notifyUpdate(ctx, "Verified WearCast update ready", "Open App updates to install ${update.tag}.", 34)) {
                prefs.edit().putString("readyTag", update.tag).apply()
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

private fun notifyUpdate(context: Context, title: String, text: String, id: Int): Boolean {
    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
    val manager = context.getSystemService(NotificationManager::class.java)
    if (!manager.areNotificationsEnabled()) return false
    manager.createNotificationChannel(NotificationChannel("app_updates", "WearCast app updates", NotificationManager.IMPORTANCE_DEFAULT))
    val open = PendingIntent.getActivity(context, 3, Intent(context, MainActivity::class.java)
        .putExtra("openAppUpdates", true), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    manager.notify(id, Notification.Builder(context, "app_updates").setSmallIcon(android.R.drawable.stat_sys_download_done)
        .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true).build())
    return true
}
