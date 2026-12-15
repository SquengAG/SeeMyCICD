package com.squeng.seemycicd.domain

import com.squeng.seemycicd.FakeInstallSources
import com.squeng.seemycicd.FakePipelineFeed
import com.squeng.seemycicd.FakePlatformFacts
import com.squeng.seemycicd.provenance
import com.squeng.seemycicd.run
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SeeMyCicdTest {

    private fun app(
        provenance: CiProvenance? = null,
        buildNumber: Long = 1,
        feed: PipelineFeed = FakePipelineFeed(),
        installSources: InstallSourceLookup = FakeInstallSources(),
    ) = SeeMyCicd(
        platform = FakePlatformFacts(buildNumber = buildNumber),
        provenance = provenance,
        installSources = installSources,
        pipelineFeed = feed,
        fallbackRepository = "SquengAG/SeeMyCICD",
    )

    @Test
    fun aReleaseBuildIsNumberedByTheReleaseRunThatBuiltIt() {
        assertTrue(app(provenance("release.yml", runNumber = 12), buildNumber = 12).passport().isReleaseBuild)
    }

    @Test
    fun aBuildByAnotherWorkflowIsNoReleaseBuild() {
        assertFalse(app(provenance("test.yml", runNumber = 12), buildNumber = 12).passport().isReleaseBuild)
    }

    @Test
    fun aBuildThatKeptTheDefaultBuildNumberIsNoReleaseBuild() {
        // test.yml's jobs, when release.yml calls them, run under release.yml's name and number.
        assertFalse(app(provenance("release.yml", runNumber = 12), buildNumber = 1).passport().isReleaseBuild)
    }

    @Test
    fun aLocalBuildIsNoReleaseBuild() {
        assertFalse(app(provenance = null).passport().isReleaseBuild)
    }

    @Test
    fun aNewerReleaseRunMeansANewerBuildWasUploaded() {
        val passport = app(provenance("release.yml", runNumber = 12), buildNumber = 12).passport()
        val newer = run(runNumber = 13)
        assertEquals(UpdateStatus.NewerBuildUploaded(newer), updateStatus(passport, newer))
    }

    @Test
    fun theSameReleaseRunMeansUpToDate() {
        val passport = app(provenance("release.yml", runNumber = 12), buildNumber = 12).passport()
        assertEquals(UpdateStatus.UpToDate, updateStatus(passport, run(runNumber = 12)))
    }

    @Test
    fun withoutAnySuccessfulReleaseRunThereIsNoReleaseYet() {
        assertEquals(UpdateStatus.NoReleaseYet, updateStatus(app().passport(), null))
    }

    @Test
    fun aNonReleaseBuildIsToldAboutTheNewestRelease() {
        val latest = run(runNumber = 12)
        assertEquals(UpdateStatus.NotAReleaseBuild(latest), updateStatus(app().passport(), latest))
    }

    @Test
    fun aCiBuildAsksAboutTheRepositoryThatBuiltIt() = runTest {
        val feed = FakePipelineFeed()
        app(provenance(repository = "someone/fork"), feed = feed).pipeline()
        assertEquals(listOf("someone/fork"), feed.requestedRepositories.distinct())
    }

    @Test
    fun aLocalBuildAsksAboutTheFallbackRepository() = runTest {
        val feed = FakePipelineFeed()
        app(provenance = null, feed = feed).pipeline()
        assertEquals(listOf("SquengAG/SeeMyCICD"), feed.requestedRepositories.distinct())
    }

    @Test
    fun thePipelineKnowsWhichRunBuiltThisBinary() = runTest {
        val feed = FakePipelineFeed(recentRuns = listOf(run(id = 1001), run(id = 1000)))
        val overview = app(provenance(runId = 1001), feed = feed).pipeline()
        assertIs<PipelineOverview.Available>(overview)
        assertEquals(1001, overview.ownRunId)
        assertEquals(2, overview.recentRuns.size)
    }

    @Test
    fun aFeedThatCantDeliverMakesThePipelineUnavailableInsteadOfThrowing() = runTest {
        val error = PipelineError.RateLimited(resetsAt = null)
        val feed = FakePipelineFeed(failure = PipelineUnavailable(error))
        assertEquals(PipelineOverview.Unavailable(error), app(feed = feed).pipeline())
    }

    @Test
    fun anInstallSourceThatFailsIsUnknownAndSaysWhy() = runTest {
        val failing = InstallSourceLookup { error("no answer") }
        assertEquals(
            InstallSource(InstallChannel.UNKNOWN, detail = "no answer"),
            app(installSources = failing).installSource(),
        )
    }
}
