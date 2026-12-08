package com.squeng.seemycicd.domain

import kotlin.time.Instant

/** One run of one of the repository's workflows. */
data class WorkflowRun(
    val id: Long,
    val workflowName: String,
    /** The workflow file's name, e.g. `release.yml`. */
    val workflowFile: String,
    /** What GitHub shows as the run's title: a commit message, a pull request or a `run-name`. */
    val title: String,
    val runNumber: Long,
    val runAttempt: Int,
    val event: String,
    val state: RunState,
    val branch: String?,
    val commitSha: String,
    val createdAt: Instant,
    val url: String,
)

enum class RunState {
    /** Queued, or waiting, e.g. for an environment's required reviewer. */
    WAITING,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    SKIPPED,
    OTHER,
}

/** What the pipeline has done, as far as the binary can find out. */
sealed interface PipelineOverview {
    data class Available(
        /** The newest runs first. */
        val recentRuns: List<WorkflowRun>,
        /** The run that produced this binary, if CI produced it. */
        val ownRunId: Long?,
        val update: UpdateStatus,
    ) : PipelineOverview

    data class Unavailable(val reason: PipelineError) : PipelineOverview
}

/** How this binary compares with the newest successful run of release.yml. */
sealed interface UpdateStatus {
    /** release.yml has not succeeded yet. */
    data object NoReleaseYet : UpdateStatus

    /** This binary isn't a release build (see [BuildPassport.isReleaseBuild]). */
    data class NotAReleaseBuild(val latestRelease: WorkflowRun) : UpdateStatus

    data object UpToDate : UpdateStatus

    /** A newer build has been uploaded. Whether it has reached this device's track is up to promotion. */
    data class NewerBuildUploaded(val latestRelease: WorkflowRun) : UpdateStatus
}

sealed interface PipelineError {
    /** GitHub allows 60 requests an hour without signing in. */
    data class RateLimited(val resetsAt: Instant?) : PipelineError

    data class HttpFailure(val status: Int) : PipelineError

    /** No connection, DNS failure, TLS failure and the like. */
    data class Unreachable(val detail: String?) : PipelineError

    /** GitHub answered, but not with what was expected. */
    data class Malformed(val detail: String?) : PipelineError
}

/** Thrown by a [PipelineFeed] when it can't deliver. */
class PipelineUnavailable(val reason: PipelineError, cause: Throwable? = null) :
    Exception(reason.toString(), cause)
