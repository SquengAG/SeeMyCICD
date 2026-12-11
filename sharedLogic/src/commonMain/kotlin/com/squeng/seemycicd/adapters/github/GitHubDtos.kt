package com.squeng.seemycicd.adapters.github

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// The parts of GitHub's REST API responses this app reads. Everything else is ignored.
// https://docs.github.com/en/rest/actions/workflow-runs

@Serializable
internal data class WorkflowRunsResponse(
    @SerialName("total_count") val totalCount: Int,
    @SerialName("workflow_runs") val workflowRuns: List<WorkflowRunDto>,
)

@Serializable
internal data class WorkflowRunDto(
    val id: Long,
    val name: String? = null,
    @SerialName("display_title") val displayTitle: String? = null,
    @SerialName("run_number") val runNumber: Long,
    @SerialName("run_attempt") val runAttempt: Int = 1,
    val event: String,
    val status: String? = null,
    val conclusion: String? = null,
    @SerialName("head_branch") val headBranch: String? = null,
    @SerialName("head_sha") val headSha: String,
    /** e.g. `.github/workflows/release.yml`, or `.github/workflows/release.yml@refs/heads/main` */
    val path: String = "",
    @SerialName("created_at") val createdAt: String,
    @SerialName("html_url") val htmlUrl: String,
    /** The repository the run belongs to. */
    val repository: RepositoryDto? = null,
    /** The repository the run's code comes from: a fork, for a fork's pull request. */
    @SerialName("head_repository") val headRepository: RepositoryDto? = null,
)

@Serializable
internal data class RepositoryDto(
    val id: Long,
)
