package com.tanyiqu.tanlist.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tanyiqu.tanlist.work.WorkScheduler
import com.tanyiqu.tanlist.work.appEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        WorkScheduler.ensurePeriodic(context)
        WorkScheduler.enqueueImmediate(context)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appContext.appEntryPoint().repository().rescheduleRemindersFromCache()
            } catch (_: Throwable) {
                // 开机后缓存不可用时等待周期同步重新注册
            } finally {
                pendingResult.finish()
            }
        }
    }
}
