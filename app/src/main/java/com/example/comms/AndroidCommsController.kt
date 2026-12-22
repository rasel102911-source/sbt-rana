package com.example.comms

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Confirmation-Gated communications & reminder controller.
 *
 * Uses safe user-facing intents (ACTION_DIAL / ACTION_SENDTO) so calls and SMS
 * never dispatch silently in the background.
 */
@Singleton
class AndroidCommsController @Inject constructor(
    @ApplicationContext private val context: Context,
) : CommsController {

    override suspend fun prepareDialIntent(phoneNumber: String): Boolean = runCatching {
        val cleaned = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        val uri = if (cleaned.isNotEmpty()) Uri.parse("tel:$cleaned") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun prepareSmsDraft(body: String, recipient: String = ""): Boolean = runCatching {
        val uri = Uri.parse("smsto:$recipient")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override suspend fun scheduleReminder(spec: ReminderSpec): Boolean = runCatching {
        val cal = Calendar.getInstance().apply { timeInMillis = spec.triggerAtEpochMs }
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, cal.get(Calendar.HOUR_OF_DAY))
            putExtra(AlarmClock.EXTRA_MINUTES, cal.get(Calendar.MINUTE))
            putExtra(AlarmClock.EXTRA_MESSAGE, spec.title)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
