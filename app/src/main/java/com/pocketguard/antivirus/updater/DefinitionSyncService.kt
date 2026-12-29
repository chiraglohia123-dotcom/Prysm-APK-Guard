package com.pocketguard.antivirus.updater

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.pocketguard.antivirus.BuildConfig
import com.pocketguard.antivirus.data.ScanRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Schedules and executes battery-friendly periodic background definition updates
 * using Android's native JobScheduler (no extra dependencies, survives reboots).
 */
object DefinitionSyncScheduler {
    const val JOB_ID = 4102

    fun schedule(context: Context, config: UpdateConfig) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val url = config.resolvedDefinitionsUrl
        if (!config.autoUpdateDefinitions || url == null) {
            scheduler.cancel(JOB_ID)
            return
        }

        val intervalMillis = maxOf(
            JobInfo.getMinPeriodMillis(),
            config.normalizedIntervalHours * 60L * 60L * 1000L
        )
        val networkType = if (config.autoUpdateWifiOnly) {
            JobInfo.NETWORK_TYPE_UNMETERED
        } else {
            JobInfo.NETWORK_TYPE_ANY
        }

        val component = ComponentName(context, DefinitionSyncJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(intervalMillis)
            .setRequiredNetworkType(networkType)
            .setRequiresBatteryNotLow(true)
            .setPersisted(true)
            .build()

        scheduler.schedule(jobInfo)
    }

    fun cancel(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        scheduler.cancel(JOB_ID)
    }

    fun isNetworkAllowed(context: Context, wifiOnly: Boolean): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false
        return if (wifiOnly) {
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        } else {
            true
        }
    }
}

class DefinitionSyncJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val repository = ScanRepository(applicationContext.filesDir)
        val config = repository.loadUpdateConfig(BuildConfig.DEFAULT_UPDATE_REPO)
        val feedUrl = config.resolvedDefinitionsUrl
        if (!config.autoUpdateDefinitions || feedUrl == null) {
            jobFinished(params, false)
            return false
        }

        val updater = OnlineUpdater(applicationContext)
        val store = SignatureFeedStore(applicationContext.filesDir)

        activeJob = serviceScope.launch {
            val now = System.currentTimeMillis()
            val result = updater.fetchDefinitionsJson(feedUrl)
                .mapCatching { json -> store.saveFeedJson(json).getOrThrow() }

            result.onSuccess { feed ->
                repository.saveUpdateConfig(
                    config.copy(
                        lastDefinitionsSyncMillis = now,
                        lastAutoSyncAttemptMillis = now,
                        lastAutoSyncResult = "Auto-updated to v${feed.version} (+${feed.sha256.size} SHA-256, +${feed.md5.size} MD5)"
                    )
                )
                jobFinished(params, false)
            }.onFailure { err ->
                repository.saveUpdateConfig(
                    config.copy(
                        lastAutoSyncAttemptMillis = now,
                        lastAutoSyncResult = "Auto-sync failed: ${err.message ?: "network error"}"
                    )
                )
                jobFinished(params, true)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
