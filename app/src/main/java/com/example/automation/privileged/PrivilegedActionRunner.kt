package com.example.automation.privileged

import com.example.automation.device.DeviceActionOutcome
import com.example.capability.PrivilegeManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure allowlist validator for Tier 4 privileged shell actions.
 * Blocks arbitrary command injection and validates package names strictly.
 */
object PrivilegedCommandValidator {
    private val validPackageRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    fun isValidPackageName(pkg: String): Boolean = validPackageRegex.matches(pkg.trim())

    fun buildRebootArgs(): List<String> = listOf("su", "-c", "reboot")
    fun buildShutdownArgs(): List<String> = listOf("su", "-c", "reboot -p")

    fun buildUninstallArgs(packageName: String): List<String>? {
        val clean = packageName.trim()
        if (!isValidPackageName(clean)) return null
        return listOf("su", "-c", "pm uninstall $clean")
    }
}

/**
 * Safe Tier 4 Root / Shizuku execution wrapper.
 *
 * - Strictly requires explicit Confirmation Gate approval (`confirmedByUser = true`).
 * - Never executes arbitrary user strings; only allowlisted validated commands.
 * - Reports honest OS errors on unrooted devices or when Shizuku binder isn't granted.
 */
@Singleton
class PrivilegedActionRunner @Inject constructor(
    private val privilegeManager: PrivilegeManager,
) {
    fun runReboot(confirmedByUser: Boolean): DeviceActionOutcome =
        runAllowlisted(
            confirmedByUser = confirmedByUser,
            actionLabel = "Reboot",
            commandArgs = PrivilegedCommandValidator.buildRebootArgs(),
        )

    fun runShutdown(confirmedByUser: Boolean): DeviceActionOutcome =
        runAllowlisted(
            confirmedByUser = confirmedByUser,
            actionLabel = "Shutdown",
            commandArgs = PrivilegedCommandValidator.buildShutdownArgs(),
        )

    fun runUninstall(packageName: String, confirmedByUser: Boolean): DeviceActionOutcome {
        val args = PrivilegedCommandValidator.buildUninstallArgs(packageName)
            ?: return DeviceActionOutcome(
                succeeded = false,
                messageBnEn = "অবৈধ প্যাকেজ নাম — নিরাপত্তার কারণে আনইনস্টল বাতিল করা হয়েছে ($packageName)।",
            )
        return runAllowlisted(
            confirmedByUser = confirmedByUser,
            actionLabel = "Uninstall $packageName",
            commandArgs = args,
        )
    }

    private fun runAllowlisted(
        confirmedByUser: Boolean,
        actionLabel: String,
        commandArgs: List<String>,
    ): DeviceActionOutcome {
        if (!confirmedByUser) {
            return DeviceActionOutcome(
                succeeded = false,
                messageBnEn = "নিরাপত্তা গেট: $actionLabel চালানোর আগে রানা ভাইয়ের অনুমতি প্রয়োজন।",
            )
        }
        val report = privilegeManager.refresh()
        if (!report.suBinaryDetected) {
            val shizukuNote = if (report.shizukuInstalled) {
                "Shizuku পাওয়া গেছে, তবে সাইলেন্ট $actionLabel এর জন্য Root (su) অথবা Shizuku binder অনুমতি প্রয়োজন।"
            } else {
                "এই ডিভাইসে Root (su) বা Shizuku নেই — সাধারণ অ্যাপ নীরবে $actionLabel করতে পারে না।"
            }
            return DeviceActionOutcome(succeeded = false, messageBnEn = shizukuNote)
        }
        return runCatching {
            val process = ProcessBuilder(commandArgs)
                .redirectErrorStream(true)
                .start()
            val exitCode = process.waitFor()
            if (exitCode == 0) {
                DeviceActionOutcome(true, "রানা ভাই, $actionLabel কমান্ড সম্পন্ন হয়েছে।")
            } else {
                DeviceActionOutcome(false, "$actionLabel ব্যর্থ হয়েছে (exit $exitCode) — Root অনুমতি যাচাই করুন।")
            }
        }.getOrElse { err ->
            DeviceActionOutcome(false, "$actionLabel চালানো যায়নি: ${err.localizedMessage ?: "denied"}")
        }
    }
}
