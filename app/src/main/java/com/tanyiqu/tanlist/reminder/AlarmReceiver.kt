package com.tanyiqu.tanlist.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tanyiqu.tanlist.domain.describeDateTime
import com.tanyiqu.tanlist.domain.isoToMillis
import com.tanyiqu.tanlist.domain.reminderAtMillis
import com.tanyiqu.tanlist.work.appEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMINDER) return
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val dueMillis = intent.getLongExtra(EXTRA_DUE_AT, -1L)
        val remindAt = intent.getLongExtra(EXTRA_REMIND_AT, -1L)
        if (taskId <= 0L) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = appContext.appEntryPoint().repository().getCachedTask(taskId)
                if (task != null && task.isPending && !task.isAllDay && task.reminderMinutesBefore != null) {
                    val actualDue = isoToMillis(task.dueAt)
                    val expectedRemind = reminderAtMillis(task)
                    if (actualDue == dueMillis && expectedRemind == remindAt) {
                        Notifications.showTaskReminder(
                            appContext,
                            task.id,
                            task.title,
                            describeDateTime(task.dueAt),
                        )
                    }
                }
            } catch (_: Throwable) {
                // 收到旧闹钟或缓存不可用时静默忽略
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.tanyiqu.tanlist.action.TASK_REMINDER"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_DUE_AT = "due_at_millis"
        const val EXTRA_REMIND_AT = "remind_at_millis"
    }
}
