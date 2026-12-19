package com.example

import com.example.core.FeatureModuleRegistry
import com.example.core.MokFeatureId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureModuleRegistryTest {

    @Test
    fun registryHasNoCircularDependencies() {
        val registry = FeatureModuleRegistry()
        assertFalse(registry.hasCircularDependencies())
    }

    @Test
    fun coreModulesCannotBeDisabled() {
        val registry = FeatureModuleRegistry()
        val report = registry.tryDisable(MokFeatureId.CORE_SHELL)
        assertFalse(report.canDisableSafely)
        assertTrue(registry.isEnabled(MokFeatureId.CORE_SHELL))

        val authReport = registry.tryDisable(MokFeatureId.AUTH_RBAC)
        assertFalse(authReport.canDisableSafely)
        assertTrue(registry.isEnabled(MokFeatureId.AUTH_RBAC))
    }

    @Test
    fun disablingLeafOptionalModuleLeavesOtherModulesUnaffected() {
        val registry = FeatureModuleRegistry()
        val report = registry.tryDisable(MokFeatureId.SUPPORT_VOICE_MESSAGES)
        assertTrue(report.canDisableSafely)
        assertFalse(registry.isEnabled(MokFeatureId.SUPPORT_VOICE_MESSAGES))
        assertTrue(registry.isEnabled(MokFeatureId.SUPPORT_TICKETS))
        assertTrue(registry.isEnabled(MokFeatureId.CHAT_REALTIME))
    }

    @Test
    fun disablingModuleWithActiveDependentIsBlockedUntilDependentDisabled() {
        val registry = FeatureModuleRegistry()
        val blocked = registry.evaluateSafeDisable(MokFeatureId.SUPPORT_TICKETS)
        assertFalse(blocked.canDisableSafely)
        assertEquals(listOf(MokFeatureId.SUPPORT_VOICE_MESSAGES), blocked.blockingDependents)

        assertTrue(registry.tryDisable(MokFeatureId.SUPPORT_VOICE_MESSAGES).canDisableSafely)
        val allowed = registry.tryDisable(MokFeatureId.SUPPORT_TICKETS)
        assertTrue(allowed.canDisableSafely)
        assertFalse(registry.isEnabled(MokFeatureId.SUPPORT_TICKETS))

        // Cannot re-enable child while parent dependency is disabled.
        assertFalse(registry.tryEnable(MokFeatureId.SUPPORT_VOICE_MESSAGES))
        assertTrue(registry.tryEnable(MokFeatureId.SUPPORT_TICKETS))
        assertTrue(registry.tryEnable(MokFeatureId.SUPPORT_VOICE_MESSAGES))
    }
}
