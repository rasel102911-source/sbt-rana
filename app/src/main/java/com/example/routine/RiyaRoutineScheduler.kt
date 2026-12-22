package com.example.routine

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure delay calculator for daily WorkManager routines (easily JVM-testable).
 */
object RoutineScheduleCalculator {
    fun millisUntilNextHour(targetHour: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.timeInMillis <= now.timeInMillis) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }
}

/**
 * Schedules and cancels Riya's recurring daily routines using Android WorkManager.
 */
@Singleton
class RiyaRoutineScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private fun workManager(): WorkManager? = runCatching { WorkManager.getInstance(context) }.getOrNull()

    fun syncMorningRoutine(enabled: Boolean, hour: Int) {
        val wm = workManager() ?: return
        if (!enabled) {
            wm.cancelUniqueWork(WORK_MORNING)
            return
        }
        val delayMs = RoutineScheduleCalculator.millisUntilNextHour(hour)
        val request = PeriodicWorkRequestBuilder<RiyaRoutineWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(RiyaRoutineWorker.KEY_ROUTINE_KIND to RiyaRoutineWorker.KIND_MORNING))
            .build()
        wm.enqueueUniquePeriodicWork(WORK_MORNING, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun syncNightRoutine(enabled: Boolean, hour: Int) {
        val wm = workManager() ?: return
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NIGHT)
            return
        }
        val delayMs = RoutineScheduleCalculator.millisUntilNextHour(hour)
        val request = PeriodicWorkRequestBuilder<RiyaRoutineWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(RiyaRoutineWorker.KEY_ROUTINE_KIND to RiyaRoutineWorker.KIND_NIGHT))
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NIGHT, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun syncHydrationRoutine(enabled: Boolean) {
        val wm = workManager() ?: return
        if (!enabled) {
            wm.cancelUniqueWork(WORK_HYDRATION)
            return
        }
        val request = PeriodicWorkRequestBuilder<RiyaRoutineWorker>(2, TimeUnit.HOURS)
            .setInitialDelay(2, TimeUnit.HOURS)
            .setInputData(workDataOf(RiyaRoutineWorker.KEY_ROUTINE_KIND to RiyaRoutineWorker.KIND_HYDRATION))
            .build()
        wm.enqueueUniquePeriodicWork(WORK_HYDRATION, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    companion object {
        const val WORK_MORNING = "riya_routine_morning"
        const val WORK_NIGHT = "riya_routine_night"
        const val WORK_HYDRATION = "riya_routine_hydration"
    }
}
