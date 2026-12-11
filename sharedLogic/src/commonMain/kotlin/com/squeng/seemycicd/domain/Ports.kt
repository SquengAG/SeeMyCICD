package com.squeng.seemycicd.domain

// The driven ports: what the domain needs from the world around it. Adapters live outside
// domain/: the platform ones in androidMain and iosMain (one of them in Swift), the GitHub one in
// adapters/github.

/** Facts only the platform knows about the running binary. */
interface PlatformFacts {
    val appVersion: String
    val buildNumber: Long

    /** The platform's part of the toolchain, e.g. Xcode and the SDK, or AGP and the target SDK. */
    val toolchain: List<ToolchainFact>
}

fun interface InstallSourceLookup {
    suspend fun installSource(): InstallSource
}

/** The repository's workflow runs. Throws [PipelineUnavailable] when it can't deliver. */
interface PipelineFeed {
    /**
     * The newest runs of all workflows, newest first, up to [limit]. Leaves out runs whose title
     * or branch name a stranger may have written, such as those of a fork's pull request.
     */
    suspend fun recentRuns(repository: String, limit: Int): List<WorkflowRun>

    /** The newest successful run of one workflow, or `null` if there is none (or no such workflow). */
    suspend fun latestSuccessfulRun(repository: String, workflowFile: String): WorkflowRun?
}
