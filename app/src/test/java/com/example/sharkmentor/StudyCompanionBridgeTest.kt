package com.example.sharkmentor

import com.example.sharkmentor.core.bridge.StudyCompanionBridgeProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StudyCompanionBridgeTest {

    @Test
    fun bridgeProtocol_parsesCommandsAndFormatsCountdownDays() {
        val parsed = StudyCompanionBridgeProtocol.parseCommandJson(
            """{"cmd":"timer_start","minutes":45,"breakMinutes":10,"subject":"Fizik"}"""
        )
        assertNotNull(parsed)
        assertEquals("TIMER_START", parsed!!.cmd)
        assertEquals(45, parsed.intOrNull("minutes"))
        assertEquals(10, parsed.intOrNull("breakMinutes"))
        assertEquals("Fizik", parsed.str("subject"))

        val toggle = StudyCompanionBridgeProtocol.parseCommandJson(
            """{"cmd":"TOGGLE_TASK_BY_ID","taskId":"abc-1","completed":true}"""
        )
        assertNotNull(toggle)
        assertEquals("abc-1", toggle!!.str("taskId"))
        assertTrue(toggle.bool("completed", false))

        assertNull(StudyCompanionBridgeProtocol.parseCommandJson(""))
        assertNull(StudyCompanionBridgeProtocol.parseCommandJson("{}"))

        val now = 1_700_000_000_000L
        assertEquals("5 gün", StudyCompanionBridgeProtocol.formatDaysRemaining(now + 5L * 86_400_000L, now))
        assertEquals("", StudyCompanionBridgeProtocol.formatDaysRemaining(0L, now))
    }

    @Test
    fun manifest_protectsCompanionBridgeWithSignaturePermissionAndZeroPersonalBranding() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("com.example.sharkmentor.permission.COMPANION_BRIDGE"))
        assertTrue(manifest.contains("""android:protectionLevel="signature""""))
        assertTrue(manifest.contains("StudyCompanionBridgeProvider"))
        assertTrue(manifest.contains("""android:authorities="com.example.sharkmentor.companion_bridge""""))
        assertTrue(manifest.contains("StudyCompanionBridgeService"))
        assertTrue(manifest.contains("com.example.sharkmentor.action.COMPANION_BRIDGE_BIND"))
        assertTrue(manifest.contains("StudyCompanionWakeActivity"))
        assertTrue(manifest.contains("com.example.sharkmentor.action.COMPANION_WAKE"))
        assertEquals(2, StudyCompanionBridgeProtocol.BRIDGE_VERSION)

        val bridgeSources = listOf(
            "src/main/java/com/example/sharkmentor/core/bridge/StudyCompanionBridgeProvider.kt",
            "src/main/java/com/example/sharkmentor/core/bridge/StudyCompanionBridgeService.kt",
            "src/main/java/com/example/sharkmentor/core/bridge/StudyCompanionWakeActivity.kt"
        )
        bridgeSources.forEach { path ->
            val src = File(path).readText()
            assertFalse("Public Mark 88 bridge ($path) must contain zero personal assistant branding", src.contains("JARVIS", ignoreCase = true))
            assertFalse("Public Mark 88 bridge ($path) must contain zero personal assistant branding", src.contains("FRIDAY", ignoreCase = true))
            assertFalse("Public Mark 88 bridge ($path) must contain zero personal assistant branding", src.contains("Stark", ignoreCase = true))
        }
    }
}
