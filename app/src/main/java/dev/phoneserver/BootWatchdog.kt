package dev.phoneserver

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.util.concurrent.TimeUnit

/**
 * A persisted periodic job that repairs the one case a boot receiver cannot cover: Android or an
 * OEM battery manager stopping the server after it started. It is not a wake lock and does no work
 * when the server is already running.
 */
object BootWatchdog {
    fun schedule(ctx: Context) {
        val scheduler = ctx.getSystemService(JobScheduler::class.java) ?: return
        val job = JobInfo.Builder(BootCore.WATCHDOG_JOB_ID, ComponentName(ctx, BootJobService::class.java))
            .setPersisted(true)
            .setPeriodic(TimeUnit.MINUTES.toMillis(BootCore.WATCHDOG_MINUTES))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_NONE)
            .build()
        runCatching { scheduler.schedule(job) }
    }

    fun cancel(ctx: Context) {
        runCatching { ctx.getSystemService(JobScheduler::class.java)?.cancel(BootCore.WATCHDOG_JOB_ID) }
    }
}

/** Runs on the JobScheduler thread and only starts the server when autostart is still on. */
class BootJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        try {
            if (Config(this).autostart && !ServerService.active) ServerService.start(this)
        } catch (e: Exception) {
            Jobs.line("Autostart watchdog failed: ${e.message ?: e.javaClass.simpleName}")
        }
        jobFinished(params, false)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = true
}
