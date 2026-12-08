package com.squeng.seemycicd.adapters.platform

import com.squeng.seemycicd.domain.ToolchainFact
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class IosPlatformFactsTest {

    @Test
    fun xcodePacksItsVersionIntoDigits() {
        assertEquals("26.6", xcodeVersionOf("2660"))
        assertEquals("26.0.1", xcodeVersionOf("2601"))
        assertEquals("27.2", xcodeVersionOf("2720"))
        assertEquals("16.2", xcodeVersionOf("1620"))
        assertEquals("unexpected", xcodeVersionOf("unexpected"))
    }

    @Test
    fun readsVersionAndToolchainFromTheInfoPlist() {
        val facts = IosPlatformFacts(
            info = mapOf(
                "CFBundleShortVersionString" to "1.0.0",
                "CFBundleVersion" to "12",
                "DTXcode" to "2660",
                "DTXcodeBuild" to "17F113",
                "DTSDKName" to "iphoneos26.5",
            ),
            systemVersion = "26.5",
        )
        assertEquals("1.0.0", facts.appVersion)
        assertEquals(12, facts.buildNumber)
        assertContains(facts.toolchain, ToolchainFact("Xcode", "26.6 (17F113)"))
        assertContains(facts.toolchain, ToolchainFact("SDK", "iphoneos26.5"))
        assertContains(facts.toolchain, ToolchainFact("Running on", "iOS 26.5"))
    }

    @Test
    fun theRealInfoPlistOfTheTestRunnerIsReadable() {
        // Under test, the main bundle is the test runner's: this only proves the NSBundle access works.
        IosPlatformFacts.current()
    }
}
