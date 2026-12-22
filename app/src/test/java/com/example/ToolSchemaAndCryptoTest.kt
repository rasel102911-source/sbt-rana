package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.brain.schema.ToolName
import com.example.brain.schema.ToolSchemaRegistry
import com.example.core.config.RiyaPersona
import com.example.core.persona.CompanionGreetingEngine
import com.example.data.vault.KeystoreCryptoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ToolSchemaAndCryptoTest {

    @Test
    fun `app name matches Riya brand identity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Riya", context.getString(R.string.app_name))
    }

    @Test
    fun `plan JSON schema parses cleanly and includes every ToolName wire name`() {
        val schema = ToolSchemaRegistry.buildPlanJsonSchema()
        assertEquals("RiyaExecutionPlan", schema.getString("title"))
        val enumArray = schema
            .getJSONObject("properties")
            .getJSONObject("steps")
            .getJSONObject("items")
            .getJSONObject("properties")
            .getJSONObject("toolName")
            .getJSONArray("enum")

        val schemaToolNames = (0 until enumArray.length()).map { enumArray.getString(it) }.toSet()
        val expectedToolNames = ToolName.entries.map { it.wireName }.toSet()
        assertEquals(expectedToolNames, schemaToolNames)
    }

    @Test
    fun `keystore crypto helper round trips plaintext safely`() {
        val helper = KeystoreCryptoHelper()
        val secret = "sample-vault-value-9876"
        val encoded = helper.encrypt(secret)
        assertEquals(secret, helper.decrypt(encoded))
    }

    @Test
    fun `companion greeting engine adapts to morning night and low battery`() {
        val engine = CompanionGreetingEngine()

        val morning = engine.buildContextualGreeting(
            batteryPercent = 82,
            isPowerSaveMode = false,
            hourOfDay = 8,
        )
        assertTrue(morning.greetingBn.contains("সুপ্রভাত"))
        assertTrue(morning.greetingBn.contains(RiyaPersona.OWNER_ADDRESS_BN))

        val night = engine.buildContextualGreeting(
            batteryPercent = 65,
            isPowerSaveMode = false,
            hourOfDay = 23,
        )
        assertTrue(night.greetingBn.contains("শুভ রাত্রি"))
        assertTrue(night.nudgeBn.contains("অনেক রাত"))

        val lowBattery = engine.buildContextualGreeting(
            batteryPercent = 12,
            isPowerSaveMode = false,
            hourOfDay = 14,
        )
        assertTrue(lowBattery.nudgeBn.contains("12%"))

        val powerSave = engine.buildContextualGreeting(
            batteryPercent = 50,
            isPowerSaveMode = true,
            hourOfDay = 14,
        )
        assertTrue(powerSave.nudgeBn.contains("পাওয়ার সেভার"))
    }
}
