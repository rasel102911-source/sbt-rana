package com.example.core.model

/**
 * Strictly separates Android OS capability tiers so Riya never assumes
 * unsupported silent bypasses.
 */
enum class PrivilegeTier(
    val tierNumber: Int,
    val title: String,
    val subtitleBn: String,
    val description: String,
    val grantRequirement: String,
) {
    NORMAL(
        tierNumber = 1,
        title = "Normal App Permissions",
        subtitleBn = "সাধারণ অনুমতি",
        description = "Audio mic, CameraX, Notifications, Torch, Volume, Alarms, and app launches via PackageManager.",
        grantRequirement = "Standard runtime permission dialogs",
    ),
    ACCESSIBILITY(
        tierNumber = 2,
        title = "AccessibilityService",
        subtitleBn = "স্ক্রিন অটোমেশন",
        description = "Screen context reading, UI click/gesture actions, and screenshot intents only on explicit command.",
        grantRequirement = "Manual user toggle in Android Accessibility Settings",
    ),
    DEVICE_ADMIN(
        tierNumber = 3,
        title = "Device Admin / DPC",
        subtitleBn = "ডিভাইস অ্যাডমিন",
        description = "Screen lock policy controls. Note: Device Owner cannot be self-granted by a normal APK.",
        grantRequirement = "User activation (Admin) or manual ADB provisioning (Owner)",
    ),
    PRIVILEGED(
        tierNumber = 4,
        title = "Root / Shizuku (Optional)",
        subtitleBn = "প্রিভিলেজড স্তর",
        description = "Silent reboot/shutdown, airplane mode toggle, or silent install/uninstall on modern Android.",
        grantRequirement = "Shizuku service binder or rooted device consent",
    ),
}

enum class TierStatus {
    GRANTED,
    PARTIAL,
    NOT_GRANTED,
    UNAVAILABLE,
}

data class PrivilegeTierHealth(
    val tier: PrivilegeTier,
    val status: TierStatus,
    val detail: String,
)
