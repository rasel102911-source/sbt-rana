package com.example.core.persona

import com.example.core.config.RiyaPersona
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class CompanionNudge(
    val greetingBn: String,
    val nudgeBn: String,
)

/**
 * Generates contextual bilingual greetings and gentle proactive nudges for
 * SBT Rana (রানা ভাই) based on real time-of-day and battery state.
 */
@Singleton
class CompanionGreetingEngine @Inject constructor() {

    fun buildContextualGreeting(
        batteryPercent: Int,
        isPowerSaveMode: Boolean,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ): CompanionNudge {
        val greeting = when (hourOfDay) {
            in 5..11 -> "সুপ্রভাত ${RiyaPersona.OWNER_ADDRESS_BN}! আজকের দিনটা দারুণ কাটুক।"
            in 12..16 -> "শুভ দুপুর ${RiyaPersona.OWNER_ADDRESS_BN}, কেমন চলছে দিনটা?"
            in 17..20 -> "শুভ সন্ধ্যা ${RiyaPersona.OWNER_ADDRESS_BN}, আজকের কাজের চাপ কেমন?"
            else -> "শুভ রাত্রি ${RiyaPersona.OWNER_ADDRESS_BN}, বিশ্রামের সময় হয়ে গেছে।"
        }

        val nudge = when {
            batteryPercent in 1..20 -> "ফোনের চার্জ $batteryPercent% — চার্জার লাগিয়ে নিলে ভালো হবে।"
            isPowerSaveMode -> "পাওয়ার সেভার চালু আছে — রিয়া ব্যাটারি বাঁচিয়ে ধীরে কাজ করছে।"
            hourOfDay >= 23 || hourOfDay < 5 -> "অনেক রাত হয়েছে, রানা ভাই — চাইলে আমি একটা রিমাইন্ডার বা অ্যালার্ম দিয়ে দিই।"
            else -> "বলুন রানা ভাই, কোনো অ্যাপ খুলব নাকি রিমাইন্ডার সেট করব?"
        }

        return CompanionNudge(greetingBn = greeting, nudgeBn = nudge)
    }
}
