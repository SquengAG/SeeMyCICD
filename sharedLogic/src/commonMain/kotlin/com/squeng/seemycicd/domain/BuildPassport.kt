package com.squeng.seemycicd.domain

/**
 * What the running binary knows about itself: its version, the CI run that produced it (if
 * any), and the toolchain that built it.
 */
data class BuildPassport(
    val appVersion: String,
    val buildNumber: Long,
    /** `null` for a local build, which no CI run produced. */
    val provenance: CiProvenance?,
    val toolchain: List<ToolchainFact>,
) {
    /**
     * A release build is one that release.yml built and numbered: its build number is that
     * run's number. A build that test.yml made while release.yml called it keeps the default
     * build number, so it doesn't count.
     */
    val isReleaseBuild: Boolean
        get() = provenance != null &&
            provenance.workflowFile == RELEASE_WORKFLOW_FILE &&
            provenance.runNumber == buildNumber

    companion object {
        const val RELEASE_WORKFLOW_FILE = "release.yml"
    }
}

/** The GitHub Actions run that produced a binary, as its environment described it. */
data class CiProvenance(
    val serverUrl: String,
    /** `owner/name` */
    val repository: String,
    val commitSha: String,
    /** The branch or tag, e.g. `main` or `v1.0.0`. */
    val refName: String,
    val workflowName: String,
    /** e.g. `SquengAG/SeeMyCICD/.github/workflows/release.yml@refs/tags/v1.0.0` */
    val workflowRef: String,
    val runId: Long,
    val runNumber: Long,
    val runAttempt: Int,
    /** e.g. `push`, `pull_request`, `schedule` */
    val event: String,
    /** The job's ID in its workflow, e.g. `android` or `ios`. */
    val job: String,
    /** The runner image, e.g. `macos26 20261130.0538.1`, if the runner said. */
    val runnerImage: String?,
) {
    val shortSha: String get() = commitSha.take(7)

    /** The workflow's file name, e.g. `release.yml`. */
    val workflowFile: String get() = workflowRef.substringBefore('@').substringAfterLast('/')

    val commitUrl: String get() = "$serverUrl/$repository/commit/$commitSha"

    val runUrl: String
        get() = "$serverUrl/$repository/actions/runs/$runId" +
            if (runAttempt > 1) "/attempts/$runAttempt" else ""
}

/** One line about the toolchain, e.g. `Kotlin` and `2.5.0`. */
data class ToolchainFact(val tool: String, val version: String)
