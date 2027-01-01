package com.tanyiqu.tanlist.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.domain.isoToMillis
import com.tanyiqu.tanlist.domain.reminderAtMillis
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs = context.getSharedPreferences("tanlist_alarm_state", Context.MODE_PRIVATE)

    /**
     * 将缓存中的待办任务与已注册闹钟集合比对：
     * 只注册提醒时刻晚于当前时间的任务；任务完成、删除、清空提醒或修改时间后取消旧闹钟。
     */
    fun sync(tasks: List<TaskDto>) {
        val now = System.currentTimeMillis()
        val desired = LinkedHashMap<Long, Long>()
        for (task in tasks) {
            val remindAt = reminderAtMillis(task) ?: continue
            if (task.isPending && remindAt > now) {
                desired[task.id] = remindAt
            }
        }
        val previous = loadPrevious()
        for (oldId in previous.keys) {
            if (!desired.containsKey(oldId)) cancelAlarm(oldId)
        }
        for ((taskId, remindAt) in desired) {
            scheduleAlarm(taskId, remindAt, tasks.first { it.id == taskId }.let { isoToMillis(it.dueAt) ?: -1L })
        }
        savePrevious(desired)
    }

    fun clearAll() {
        val previous = loadPrevious()
        for (id in previous.keys) cancelAlarm(id)
        prefs.edit().remove(KEY_SCHEDULED).apply()
    }

    private fun scheduleAlarm(taskId: Long, triggerAt: Long, dueMillis: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_REMINDER)
            .putExtra(AlarmReceiver.EXTRA_TASK_ID, taskId)
            .putExtra(AlarmReceiver.EXTRA_DUE_AT, dueMillis)
            .putExtra(AlarmReceiver.EXTRA_REMIND_AT, triggerAt)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    private fun cancelAlarm(taskId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_REMINDER)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun loadPrevious(): Map<Long, Long> {
        val raw = prefs.getString(KEY_SCHEDULED, null) ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        return raw.split(",").mapNotNull { part ->
            val pieces = part.split(":")
            if (pieces.size != 2) return@mapNotNull null
            val id = pieces[0].toLongOrNull() ?: return@mapNotNull null
            val at = pieces[1].toLongOrNull() ?: return@mapNotNull null
            id to at
        }.toMap()
    }

    private fun savePrevious(map: Map<Long, Long>) {
        val raw = map.entries.joinToString(",") { "${it.key}:${it.value}" }
        prefs.edit().putString(KEY_SCHEDULED, raw).apply()
    }

    companion object {
        private const val KEY_SCHEDULED = "scheduled_alarms"
    }
}
