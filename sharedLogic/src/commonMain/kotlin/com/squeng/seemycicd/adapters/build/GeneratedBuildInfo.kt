package com.squeng.seemycicd.adapters.build

import com.squeng.seemycicd.domain.CiProvenance
import com.squeng.seemycicd.domain.ToolchainFact
import com.squeng.seemycicd.generated.CiBuildInfo

/**
 * Reads [CiBuildInfo], which the generateCiBuildInfo task in sharedLogic/build.gradle.kts writes
 * at build time from the GitHub Actions environment. On Android, Gradle runs in the job itself;
 * on iOS, Xcode's "Compile Kotlin Framework" build phase runs it and passes the job's
 * environment on.
 */
internal object GeneratedBuildInfo {
    val provenance: CiProvenance? = ciProvenanceOf(
        mapOf(
            "GITHUB_SERVER_URL" to CiBuildInfo.GITHUB_SERVER_URL,
            "GITHUB_REPOSITORY" to CiBuildInfo.GITHUB_REPOSITORY,
            "GITHUB_SHA" to CiBuildInfo.GITHUB_SHA,
            "GITHUB_REF_NAME" to CiBuildInfo.GITHUB_REF_NAME,
            "GITHUB_WORKFLOW" to CiBuildInfo.GITHUB_WORKFLOW,
            "GITHUB_WORKFLOW_REF" to CiBuildInfo.GITHUB_WORKFLOW_REF,
            "GITHUB_RUN_ID" to CiBuildInfo.GITHUB_RUN_ID,
            "GITHUB_RUN_NUMBER" to CiBuildInfo.GITHUB_RUN_NUMBER,
            "GITHUB_RUN_ATTEMPT" to CiBuildInfo.GITHUB_RUN_ATTEMPT,
            "GITHUB_EVENT_NAME" to CiBuildInfo.GITHUB_EVENT_NAME,
            "GITHUB_JOB" to CiBuildInfo.GITHUB_JOB,
            "ImageOS" to CiBuildInfo.IMAGE_OS,
            "ImageVersion" to CiBuildInfo.IMAGE_VERSION,
        ),
    )

    /** The parts of the toolchain both platforms share. */
    val sharedToolchain: List<ToolchainFact> = listOf(
        ToolchainFact("Kotlin", KotlinVersion.CURRENT.toString()),
        ToolchainFact("Gradle", CiBuildInfo.GRADLE_VERSION),
    )

    const val ANDROID_GRADLE_PLUGIN_VERSION: String = CiBuildInfo.ANDROID_GRADLE_PLUGIN_VERSION
}

/**
 * The run described by GitHub Actions' default environment variables, or `null` outside GitHub
 * Actions, where they are blank.
 */
internal fun ciProvenanceOf(environment: Map<String, String>): CiProvenance? {
    fun value(name: String): String? = environment[name]?.takeIf { it.isNotBlank() }

    val commitSha = value("GITHUB_SHA") ?: return null
    val runId = value("GITHUB_RUN_ID")?.toLongOrNull() ?: return null
    val repository = value("GITHUB_REPOSITORY") ?: return null
    return CiProvenance(
        serverUrl = value("GITHUB_SERVER_URL") ?: "https://github.com",
        repository = repository,
        commitSha = commitSha,
        refName = value("GITHUB_REF_NAME").orEmpty(),
        workflowName = value("GITHUB_WORKFLOW").orEmpty(),
        workflowRef = value("GITHUB_WORKFLOW_REF").orEmpty(),
        runId = runId,
        runNumber = value("GITHUB_RUN_NUMBER")?.toLongOrNull() ?: 0,
        runAttempt = value("GITHUB_RUN_ATTEMPT")?.toIntOrNull() ?: 1,
        event = value("GITHUB_EVENT_NAME").orEmpty(),
        job = value("GITHUB_JOB").orEmpty(),
        runnerImage = listOfNotNull(value("ImageOS"), value("ImageVersion"))
            .joinToString(" ")
            .ifEmpty { null },
    )
}
