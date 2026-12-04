package com.nexus.animation

import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectSmokeTest {
    @Test
    fun build001ProjectIdentityIsValid() {
        val appId = "com.nexus.animation"
        val version = "0.1.0"
        assertTrue(appId.startsWith("com."))
        assertTrue(version.isNotBlank())
    }
}
