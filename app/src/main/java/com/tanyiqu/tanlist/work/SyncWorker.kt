package com.tanyiqu.tanlist.work

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tanyiqu.tanlist.data.repository.TanListRepository
import com.tanyiqu.tanlist.data.session.SessionManager
import com.tanyiqu.tanlist.data.session.SessionState
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    fun repository(): TanListRepository
    fun sessionManager(): SessionManager
}

fun Context.appEntryPoint(): AppEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, AppEntryPoint::class.java)

object WorkScheduler {
    private const val PERIODIC_NAME = "tanlist-periodic-sync"
    private const val IMMEDIATE_NAME = "tanlist-immediate-sync"

    fun ensurePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    fun enqueueImmediate(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}

/** 周期同步：仅在已登录且联网时刷新清单、任务与本地提醒。 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val entryPoint = applicationContext.appEntryPoint()
        if (entryPoint.sessionManager().state.value !is SessionState.LoggedIn) {
            return Result.success()
        }
        return try {
            val result = entryPoint.repository().syncForReminders()
            if (result.isSuccess) {
                Result.success()
            } else if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.success()
            }
        } catch (e: Throwable) {
            Log.w("TanListSync", "同步失败", e)
            if (runAttemptCount < 3) Result.retry() else Result.success()
        }
    }
}
