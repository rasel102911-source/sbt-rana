package com.example

import com.example.brain.offline.OfflineIntentParser
import com.example.brain.schema.PlanSource
import com.example.brain.schema.ToolName
import com.example.core.config.RiyaPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineIntentParserTest {

    private val parser = OfflineIntentParser()

    @Test
    fun `wake phrase alone returns exact Bangla acknowledgement`() {
        val plan = parser.tryParse("Hey Riya")
        assertNotNull(plan)
        assertEquals(PlanSource.OFFLINE_RULE, plan!!.source)
        assertEquals(RiyaPersona.WAKE_ACK_BN, plan.spokenSummaryBn)
        assertEquals(1, plan.steps.size)
        assertEquals(ToolName.CHAT_REPLY, plan.steps.first().toolName)
    }

    @Test
    fun `chained Bangla command strips wake phrase and normalizes Bangla digits`() {
        val plan = parser.tryParse("Hey Riya, টর্চ জ্বালাও এবং ভলিউম ৭০ শতাংশ করো")
        assertNotNull(plan)
        assertEquals(2, plan!!.steps.size)

        val torchStep = plan.steps[0]
        assertEquals(ToolName.TOGGLE_TORCH, torchStep.toolName)
        assertEquals("true", torchStep.arguments["enabled"])

        val volumeStep = plan.steps[1]
        assertEquals(ToolName.SET_VOLUME, volumeStep.toolName)
        assertEquals("70", volumeStep.arguments["percent"])
    }

    @Test
    fun `English chained command opens YouTube and sets volume`() {
        val plan = parser.tryParse("open YouTube and set volume to 55%")
        assertNotNull(plan)
        assertEquals(2, plan!!.steps.size)
        assertEquals(ToolName.OPEN_APP, plan.steps[0].toolName)
        assertEquals("com.google.android.youtube", plan.steps[0].arguments["package"])
        assertEquals(ToolName.SET_VOLUME, plan.steps[1].toolName)
        assertEquals("55", plan.steps[1].arguments["percent"])
    }

    @Test
    fun `stop phrase triggers immediate STOP_LISTENING step`() {
        val plan = parser.tryParse("চুপ করো")
        assertNotNull(plan)
        assertEquals(ToolName.STOP_LISTENING, plan!!.steps.single().toolName)
        assertEquals(RiyaPersona.STOP_ACK_BN, plan.spokenSummaryBn)
    }

    @Test
    fun `high impact commands enforce Confirmation Gate flag`() {
        val reboot = parser.tryParse("ফোন রিবুট করো")
        assertNotNull(reboot)
        assertEquals(ToolName.REBOOT_DEVICE, reboot!!.steps.single().toolName)
        assertTrue(reboot.steps.single().toolName.requiresConfirmation)

        val call = parser.tryParse("call Mom")
        assertNotNull(call)
        assertEquals(ToolName.DIAL_CONTACT, call!!.steps.single().toolName)
        assertTrue(call.steps.single().toolName.requiresConfirmation)

        val uninstall = parser.tryParse("uninstall Foo")
        assertNotNull(uninstall)
        assertEquals(ToolName.UNINSTALL_APP, uninstall!!.steps.single().toolName)
        assertTrue(uninstall.steps.single().toolName.requiresConfirmation)
    }

    @Test
    fun `companion greetings jokes and comfort return friendly offline replies`() {
        val morning = parser.tryParse("সুপ্রভাত")
        assertNotNull(morning)
        assertEquals(ToolName.CHAT_REPLY, morning!!.steps.single().toolName)
        assertTrue(morning.spokenSummaryBn.contains(RiyaPersona.OWNER_ADDRESS_BN))

        val joke = parser.tryParse("tell me a joke")
        assertNotNull(joke)
        assertEquals(ToolName.CHAT_REPLY, joke!!.steps.single().toolName)

        val comfort = parser.tryParse("মন খারাপ")
        assertNotNull(comfort)
        assertEquals(ToolName.CHAT_REPLY, comfort!!.steps.single().toolName)
    }

    @Test
    fun `unknown open ended prompt returns null so caller can fall back to AI layer`() {
        assertNull(parser.tryParse("explain quantum entanglement in detail"))
    }
}
