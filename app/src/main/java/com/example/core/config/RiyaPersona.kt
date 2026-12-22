package com.example.core.config

/**
 * Central persona constants for Riya (রিয়া), personalized for SBT Rana (রানা ভাই).
 */
object RiyaPersona {
    const val ASSISTANT_NAME_EN = "Riya"
    const val ASSISTANT_NAME_BN = "রিয়া"
    const val OWNER_NAME_EN = "SBT Rana"
    const val OWNER_ADDRESS_BN = "রানা ভাই"
    const val WAKE_PHRASE = "Hey Riya"

    // Voice response phrases (warm, friendly feminine bilingual style)
    const val WAKE_ACK_BN = "জি রানা ভাই, বলুন কী করতে হবে?"
    const val STOP_ACK_BN = "আচ্ছা রানা ভাই, আমি চুপ করছি। ডাকলেই আবার শুনব।"
    const val PAUSED_BANNER_BN = "রিয়া এখন একটু বিরতিতে আছে"
    const val VOICE_PREVIEW_BN = "হাই রানা ভাই! আমি রিয়া, আপনার পার্সোনাল ভয়েস অ্যাসিস্ট্যান্ট। এখন থেকে এই মিষ্টি কণ্ঠেই আপনার সাথে কথা বলব।"

    // Default warm feminine TTS timbre
    const val DEFAULT_FEMALE_PITCH = 1.18f
    const val DEFAULT_FEMALE_RATE = 0.94f

    val STOP_COMMANDS = setOf(
        "চুপ করো",
        "শোনা বন্ধ করো",
        "থামো",
        "stop listening",
        "be quiet",
        "mute",
    )
}
