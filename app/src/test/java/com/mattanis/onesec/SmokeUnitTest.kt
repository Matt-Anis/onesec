package com.mattanis.onesec

import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeUnitTest {
    @Test
    fun packageNamespaceIsConfigured() {
        assertEquals("com.mattanis.onesec", OneSecApp::class.java.`package`?.name)
    }
}
