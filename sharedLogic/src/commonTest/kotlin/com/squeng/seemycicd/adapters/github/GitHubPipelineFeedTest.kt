package com.squeng.seemycicd.adapters.github

import com.squeng.seemycicd.domain.PipelineError
import com.squeng.seemycicd.domain.PipelineUnavailable
import com.squeng.seemycicd.domain.RunState
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class GitHubPipelineFeedTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun feed(handler: MockRequestHandler) = GitHubPipelineFeed(
        engine = MockEngine { request ->
            requests += request
            handler(this, request)
        },
        userAgent = "SeeMyCICD/test",
        apiUrl = "https://api.example",
    )

    private val json = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun readsTheRecentRuns() = runTest {
        val runs = feed { respond(RUNS, HttpStatusCode.OK, json) }.recentRuns("SquengAG/SeeMyCICD", 10)

        assertEquals("https://api.example/repos/SquengAG/SeeMyCICD/actions/runs?per_page=30", requests.single().url.toString())
        assertEquals(2, runs.size)
        with(runs.first()) {
            assertEquals(20000000002, id)
            assertEquals("Release", workflowName)
            assertEquals("release.yml", workflowFile)
            assertEquals("Release v1.0.0", title)
            assertEquals(12, runNumber)
            assertEquals(RunState.WAITING, state)
            assertEquals("v1.0.0", branch)
            assertEquals(Instant.parse("2026-12-08T10:00:00Z"), createdAt)
        }
        assertEquals(RunState.SUCCEEDED, runs[1].state)
        assertEquals("test.yml", runs[1].workflowFile)
    }

    @Test
    fun leavesOutAForksPullRequestButStillFillsTheList() = runTest {
        val runs = feed {
            respond(runs(run(4), run(3, event = "pull_request", headRepositoryId = FORK), run(2), run(1)), HttpStatusCode.OK, json)
        }.recentRuns("SquengAG/SeeMyCICD", 2)

        assertEquals("https://api.example/repos/SquengAG/SeeMyCICD/actions/runs?per_page=6", requests.single().url.toString())
        assertEquals(listOf(4L, 2L), runs.map { it.id })
    }

    @Test
    fun keepsPullRequestsFromItsOwnBranches() = runTest {
        val runs = feed { respond(runs(run(1, event = "pull_request")), HttpStatusCode.OK, json) }
            .recentRuns("SquengAG/SeeMyCICD", 10)

        assertEquals(listOf(1L), runs.map { it.id })
    }

    @Test
    fun leavesOutRunsThatAnyoneCanTitle() = runTest {
        val strangers = listOf("pull_request_target", "issues", "issue_comment", "discussion", "discussion_comment")
        val runs = feed {
            respond(runs(*strangers.mapIndexed { i, event -> run(10L + i, event = event) }.toTypedArray(), run(1)), HttpStatusCode.OK, json)
        }.recentRuns("SquengAG/SeeMyCICD", 10)

        assertEquals(listOf(1L), runs.map { it.id })
    }

    @Test
    fun leavesOutARunThatDoesNotSayWhereItsCodeComesFrom() = runTest {
        val runs = feed { respond(runs(run(2, headRepositoryId = null), run(1)), HttpStatusCode.OK, json) }
            .recentRuns("SquengAG/SeeMyCICD", 10)

        assertEquals(listOf(1L), runs.map { it.id })
    }

    @Test
    fun neverAsksForMoreThanAPage() = runTest {
        feed { respond(runs(run(1)), HttpStatusCode.OK, json) }.recentRuns("SquengAG/SeeMyCICD", 50)

        assertEquals("https://api.example/repos/SquengAG/SeeMyCICD/actions/runs?per_page=100", requests.single().url.toString())
    }

    @Test
    fun identifiesItselfTheWayGitHubAsks() = runTest {
        feed { respond(RUNS, HttpStatusCode.OK, json) }.recentRuns("SquengAG/SeeMyCICD", 10)

        val headers = requests.single().headers
        assertEquals("application/vnd.github+json", headers[HttpHeaders.Accept])
        assertEquals("2022-11-28", headers["X-GitHub-Api-Version"])
        assertEquals("SeeMyCICD/test", headers[HttpHeaders.UserAgent])
    }

    @Test
    fun asksForTheNewestSuccessfulRunOfOneWorkflow() = runTest {
        val run = feed { respond(RUNS, HttpStatusCode.OK, json) }.latestSuccessfulRun("SquengAG/SeeMyCICD", "release.yml")

        assertEquals(
            "https://api.example/repos/SquengAG/SeeMyCICD/actions/workflows/release.yml/runs?status=success&per_page=1",
            requests.single().url.toString(),
        )
        assertEquals(20000000002, run?.id)
    }

    @Test
    fun aWorkflowThatDoesNotExistYetHasNoRuns() = runTest {
        assertNull(feed { respond("""{"message":"Not Found"}""", HttpStatusCode.NotFound, json) }
            .latestSuccessfulRun("SquengAG/SeeMyCICD", "release.yml"))
    }

    @Test
    fun aUsedUpAllowanceIsARateLimit() = runTest {
        val failure = assertFailsWith<PipelineUnavailable> {
            feed {
                respond(
                    """{"message":"API rate limit exceeded"}""",
                    HttpStatusCode.Forbidden,
                    headersOf(
                        "x-ratelimit-remaining" to listOf("0"),
                        "x-ratelimit-reset" to listOf("1796731200"),
                    ),
                )
            }.recentRuns("SquengAG/SeeMyCICD", 10)
        }
        assertEquals(PipelineError.RateLimited(Instant.fromEpochSeconds(1796731200)), failure.reason)
    }

    @Test
    fun anotherForbiddenIsAnHttpFailure() = runTest {
        val failure = assertFailsWith<PipelineUnavailable> {
            feed { respond("{}", HttpStatusCode.Forbidden, headersOf("x-ratelimit-remaining", "59")) }
                .recentRuns("SquengAG/SeeMyCICD", 10)
        }
        assertEquals(PipelineError.HttpFailure(403), failure.reason)
    }

    @Test
    fun aServerErrorIsAnHttpFailure() = runTest {
        val failure = assertFailsWith<PipelineUnavailable> {
            feed { respond("", HttpStatusCode.ServiceUnavailable) }.recentRuns("SquengAG/SeeMyCICD", 10)
        }
        assertEquals(PipelineError.HttpFailure(503), failure.reason)
    }

    @Test
    fun noConnectionMeansUnreachable() = runTest {
        val failure = assertFailsWith<PipelineUnavailable> {
            feed { error("no route to host") }.recentRuns("SquengAG/SeeMyCICD", 10)
        }
        assertIs<PipelineError.Unreachable>(failure.reason)
    }

    @Test
    fun anUnexpectedAnswerIsMalformed() = runTest {
        val failure = assertFailsWith<PipelineUnavailable> {
            feed { respond("""{"unexpected":true}""", HttpStatusCode.OK, json) }.recentRuns("SquengAG/SeeMyCICD", 10)
        }
        assertIs<PipelineError.Malformed>(failure.reason)
    }

    @Test
    fun mapsStatusAndConclusionToAState() {
        assertEquals(RunState.SUCCEEDED, runStateOf("completed", "success"))
        assertEquals(RunState.FAILED, runStateOf("completed", "timed_out"))
        assertEquals(RunState.CANCELLED, runStateOf("completed", "cancelled"))
        assertEquals(RunState.SKIPPED, runStateOf("completed", "skipped"))
        assertEquals(RunState.RUNNING, runStateOf("in_progress", null))
        // An environment's required reviewer keeps a run waiting.
        assertEquals(RunState.WAITING, runStateOf("waiting", null))
        assertEquals(RunState.OTHER, runStateOf("something_new", null))
    }

    private companion object {
        const val OWN = 1488347119L
        const val FORK = 999L

        fun runs(vararg runs: String) =
            """{ "total_count": ${runs.size}, "workflow_runs": [${runs.joinToString(",")}] }"""

        /** A completed run of test.yml in repository [OWN], whose code comes from [headRepositoryId]. */
        fun run(id: Long, event: String = "push", headRepositoryId: Long? = OWN): String {
            val headRepository = headRepositoryId?.let { """"head_repository": { "id": $it },""" }.orEmpty()
            return """
            {
              "id": $id, "name": "Test", "display_title": "run $id", "run_number": $id, "event": "$event",
              "status": "completed", "conclusion": "success", "head_branch": "main",
              "head_sha": "6973eca0123456789abcdef0123456789abcdef0", "path": ".github/workflows/test.yml",
              "created_at": "2026-12-08T09:00:00Z",
              "html_url": "https://github.com/SquengAG/SeeMyCICD/actions/runs/$id",
              $headRepository
              "repository": { "id": $OWN }
            }
            """
        }

        // Trimmed from a real response of GET /repos/{owner}/{repo}/actions/runs.
        const val RUNS = """
        {
          "total_count": 2,
          "workflow_runs": [
            {
              "id": 20000000002,
              "name": "Release",
              "display_title": "Release v1.0.0",
              "run_number": 12,
              "run_attempt": 1,
              "event": "push",
              "status": "waiting",
              "conclusion": null,
              "head_branch": "v1.0.0",
              "head_sha": "6973eca0123456789abcdef0123456789abcdef0",
              "path": ".github/workflows/release.yml",
              "created_at": "2026-12-08T10:00:00Z",
              "html_url": "https://github.com/SquengAG/SeeMyCICD/actions/runs/20000000002",
              "repository": { "id": 1488347119, "full_name": "SquengAG/SeeMyCICD" },
              "head_repository": { "id": 1488347119, "full_name": "SquengAG/SeeMyCICD" }
            },
            {
              "id": 20000000001,
              "name": "Test",
              "display_title": "set up continuous integration for both lanes",
              "run_number": 1,
              "event": "push",
              "status": "completed",
              "conclusion": "success",
              "head_branch": "main",
              "head_sha": "6973eca0123456789abcdef0123456789abcdef0",
              "path": ".github/workflows/test.yml",
              "created_at": "2026-12-08T09:00:00Z",
              "html_url": "https://github.com/SquengAG/SeeMyCICD/actions/runs/20000000001",
              "repository": { "id": 1488347119, "full_name": "SquengAG/SeeMyCICD" },
              "head_repository": { "id": 1488347119, "full_name": "SquengAG/SeeMyCICD" }
            }
          ]
        }
        """
    }
}
