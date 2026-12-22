package com.example

import com.example.automation.privileged.PrivilegedCommandValidator
import com.example.routine.RoutineScheduleCalculator
import com.example.voice.tts.FemaleVoiceRanker
import com.example.voice.wakeword.LocalWakeWordEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PhaseSevenFeaturesTest {

    @Test
    fun `female voice ranker strongly prefers female Bangla over male Bangla and English`() {
        val bnFemale = FemaleVoiceRanker.scoreVoice("bn-bd-x-ban-local", "bn", "BD")
        val bnMale = FemaleVoiceRanker.scoreVoice("bn-in-x-bnm-local", "bn", "IN")
        val enFemale = FemaleVoiceRanker.scoreVoice("en-us-x-sfg-local", "en", "US")

        assertTrue("Expected female bn-BD > male bn-IN", bnFemale > bnMale)
        assertTrue("Expected female bn-BD > female en-US", bnFemale > enFemale)
        assertTrue(FemaleVoiceRanker.isLikelyFemale("bn-bd-x-ban-local"))
        assertTrue(FemaleVoiceRanker.isLikelyMale("bn-in-x-bnm-local"))
    }

    @Test
    fun `female voice ranker honors explicit user voice override`() {
        val explicit = FemaleVoiceRanker.scoreVoice(
            voiceName = "en-us-x-sfg-local",
            languageCode = "en",
            countryCode = "US",
            preferredVoiceName = "en-us-x-sfg-local",
        )
        assertEquals(10_000, explicit)
    }

    @Test
    fun `routine schedule calculator returns positive delay within 24 hours`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val toMorning = RoutineScheduleCalculator.millisUntilNextHour(8, cal.timeInMillis)
        val toNight = RoutineScheduleCalculator.millisUntilNextHour(22, cal.timeInMillis)

        val oneDayMs = 24L * 60L * 60L * 1000L
        assertTrue(toMorning in 1L..oneDayMs)
        assertTrue(toNight in 1L..oneDayMs)
        assertTrue(toNight < toMorning)
    }

    @Test
    fun `privileged command validator blocks shell injection and validates package names`() {
        assertTrue(PrivilegedCommandValidator.isValidPackageName("com.example.demo"))
        assertFalse(PrivilegedCommandValidator.isValidPackageName("com.example; rm -rf /"))
        assertFalse(PrivilegedCommandValidator.isValidPackageName("bad package"))

        assertNotNull(PrivilegedCommandValidator.buildUninstallArgs("com.example.demo"))
        assertNull(PrivilegedCommandValidator.buildUninstallArgs("com.example && reboot"))
        assertEquals(listOf("su", "-c", "reboot"), PrivilegedCommandValidator.buildRebootArgs())
        assertEquals(listOf("su", "-c", "reboot -p"), PrivilegedCommandValidator.buildShutdownArgs())
    }

    @Test
    fun `rms energy helper returns 0 for silence and bounded positive value for audio`() {
        val silence = ShortArray(512) { 0 }
        assertEquals(0f, LocalWakeWordEngine.computeNormalizedRms(silence, silence.size), 0.0001f)

        val loud = ShortArray(512) { 16_000 }
        val energy = LocalWakeWordEngine.computeNormalizedRms(loud, loud.size)
        assertTrue(energy in 0.5f..1.0f)
    }
}
