package com.example.routine

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.core.config.RiyaPersona
import com.example.voice.notification.RiyaNotificationHelper

/**
 * WorkManager worker delivering Riya's scheduled morning briefing, night
 * wind-down, and hydration nudges in a warm feminine Bangla persona.
 */
class RiyaRoutineWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val kind = inputData.getString(KEY_ROUTINE_KIND) ?: return Result.failure()
        val helper = RiyaNotificationHelper(applicationContext)

        when (kind) {
            KIND_MORNING -> helper.postRoutineNotification(
                notificationId = RiyaNotificationHelper.NOTIFICATION_ID_MORNING,
                title = "সুপ্রভাত ${RiyaPersona.OWNER_ADDRESS_BN} • রিয়া",
                body = "নতুন একটা সুন্দর সকাল! পানি খেয়ে নিন, আর আজকের কাজের কোনো রিমাইন্ডার লাগলে আমাকে ডাকুন।",
            )
            KIND_NIGHT -> helper.postRoutineNotification(
                notificationId = RiyaNotificationHelper.NOTIFICATION_ID_NIGHT,
                title = "শুভ রাত্রি ${RiyaPersona.OWNER_ADDRESS_BN} • রিয়া",
                body = "অনেক রাত হয়েছে, এখন একটু বিশ্রাম নিন। চাইলে সকালের অ্যালার্ম সেট করে দিতে পারি।",
            )
            KIND_HYDRATION -> helper.postRoutineNotification(
                notificationId = RiyaNotificationHelper.NOTIFICATION_ID_HYDRATION,
                title = "ছোট্ট ব্রেক • রিয়া",
                body = "${RiyaPersona.OWNER_ADDRESS_BN}, এক গ্লাস পানি খেয়ে নিন আর চোখ দুটো একটু বিশ্রাম দিন!",
            )
            else -> return Result.failure()
        }
        return Result.success()
    }

    companion object {
        const val KEY_ROUTINE_KIND = "routine_kind"
        const val KIND_MORNING = "morning"
        const val KIND_NIGHT = "night"
        const val KIND_HYDRATION = "hydration"
    }
}
