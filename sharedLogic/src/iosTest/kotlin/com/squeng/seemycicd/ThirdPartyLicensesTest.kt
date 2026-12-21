package com.squeng.seemycicd

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThirdPartyLicensesTest {

    private val exported = Json.parseToJsonElement(IosComposition.thirdPartyLicenses).jsonObject
    private val libraries = exported.getValue("libraries").jsonArray.map { it.jsonObject }
    private val ids = libraries.map { it.getValue("uniqueId").jsonPrimitive.content }

    @Test
    fun listsTheLibrariesTheFrameworkLinks() {
        assertContains(ids, "io.ktor:ktor-client-darwin")
        assertContains(ids, "org.jetbrains.kotlinx:kotlinx-coroutines-core")
        assertContains(ids, "org.jetbrains.kotlin:kotlin-stdlib")
    }

    @Test
    fun leavesOutAndroidsLibraries() {
        assertFalse("io.ktor:ktor-client-okhttp" in ids)
        assertFalse("com.squareup.okhttp3:okhttp" in ids)
        assertFalse(ids.any { it.startsWith("androidx.") })
    }

    @Test
    fun everyLicenceHasItsText() {
        val licenses: JsonObject = exported.getValue("licenses").jsonObject
        for (library in libraries) {
            for (license in library.getValue("licenses").jsonArray.map { it.jsonPrimitive.content }) {
                val text = licenses[license]?.jsonObject?.get("content")?.jsonPrimitive?.content
                assertTrue(!text.isNullOrBlank(), "$license has no text")
            }
        }
    }
}
