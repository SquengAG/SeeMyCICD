package com.squeng.seemycicd

import com.squeng.seemycicd.domain.InstallSource
import com.squeng.seemycicd.domain.InstallChannel
import com.squeng.seemycicd.domain.PipelineFeed
import com.squeng.seemycicd.domain.PlatformFacts
import com.squeng.seemycicd.domain.SeeMyCicd
import com.squeng.seemycicd.domain.ToolchainFact
import com.squeng.seemycicd.domain.WorkflowRun
import com.squeng.seemycicd.presentation.PassportPresenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class PassportViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feed = CountingFeed()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = PassportViewModel(
        PassportPresenter(
            SeeMyCicd(
                platform = object : PlatformFacts {
                    override val appVersion = "1.0.0"
                    override val buildNumber = 1L
                    override val toolchain = listOf(ToolchainFact("Kotlin", "2.5.0"))
                },
                provenance = null,
                installSources = { InstallSource(InstallChannel.SIDELOADED) },
                pipelineFeed = feed,
                fallbackRepository = "SquengAG/SeeMyCICD",
            ),
            Clock.System,
        ),
    )

    @Test
    fun showsThisBuildAtOnceAndTheRestOnceLoaded() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals("This build", viewModel.state.value.thisBuild.title)
        assertNull(viewModel.state.value.pipeline)

        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("How it got here", assertNotNull(state.howItGotHere).title)
        assertEquals("Live pipeline", assertNotNull(state.pipeline).title)
        assertFalse(state.refreshing)
        assertEquals(1, feed.recentRunsCalls)
    }

    @Test
    fun aRefreshWhileRefreshingIsIgnored() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.refresh()
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, feed.recentRunsCalls)

        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(2, feed.recentRunsCalls)
    }

    private class CountingFeed : PipelineFeed {
        var recentRunsCalls = 0

        override suspend fun recentRuns(repository: String, limit: Int): List<WorkflowRun> {
            recentRunsCalls++
            return emptyList()
        }

        override suspend fun latestSuccessfulRun(repository: String, workflowFile: String): WorkflowRun? = null
    }
}
