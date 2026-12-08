package com.squeng.seemycicd.adapters.build

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CiProvenanceTest {

    private val environment = mapOf(
        "GITHUB_SERVER_URL" to "https://github.com",
        "GITHUB_REPOSITORY" to "SquengAG/SeeMyCICD",
        "GITHUB_SHA" to "6973eca0123456789abcdef0123456789abcdef0",
        "GITHUB_REF_NAME" to "v1.0.0",
        "GITHUB_WORKFLOW" to "Release",
        "GITHUB_WORKFLOW_REF" to "SquengAG/SeeMyCICD/.github/workflows/release.yml@refs/tags/v1.0.0",
        "GITHUB_RUN_ID" to "20000000001",
        "GITHUB_RUN_NUMBER" to "12",
        "GITHUB_RUN_ATTEMPT" to "2",
        "GITHUB_EVENT_NAME" to "push",
        "GITHUB_JOB" to "ios",
        "ImageOS" to "macos26",
        "ImageVersion" to "20261130.0538.1",
    )

    @Test
    fun outsideGitHubActionsThereIsNoProvenance() {
        assertNull(ciProvenanceOf(environment.mapValues { "" }))
    }

    @Test
    fun aGitHubActionsEnvironmentDescribesTheRun() {
        val provenance = assertNotNull(ciProvenanceOf(environment))
        assertEquals("6973eca", provenance.shortSha)
        assertEquals("release.yml", provenance.workflowFile)
        assertEquals(12, provenance.runNumber)
        assertEquals("macos26 20261130.0538.1", provenance.runnerImage)
        assertEquals(
            "https://github.com/SquengAG/SeeMyCICD/commit/6973eca0123456789abcdef0123456789abcdef0",
            provenance.commitUrl,
        )
    }

    @Test
    fun theRunLinkPointsAtTheAttemptThatBuiltTheBinary() {
        val provenance = assertNotNull(ciProvenanceOf(environment))
        assertEquals("https://github.com/SquengAG/SeeMyCICD/actions/runs/20000000001/attempts/2", provenance.runUrl)

        val firstAttempt = assertNotNull(ciProvenanceOf(environment + ("GITHUB_RUN_ATTEMPT" to "1")))
        assertEquals("https://github.com/SquengAG/SeeMyCICD/actions/runs/20000000001", firstAttempt.runUrl)
    }

    @Test
    fun aRunnerWithoutImageVariablesHasNoRunnerImage() {
        val provenance = assertNotNull(ciProvenanceOf(environment - "ImageOS" - "ImageVersion"))
        assertNull(provenance.runnerImage)
    }
}
