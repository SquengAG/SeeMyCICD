package com.squeng.seemycicd

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.squeng.seemycicd.presentation.PassportPresenter
import com.squeng.seemycicd.presentation.PassportRow
import com.squeng.seemycicd.presentation.PassportSection

/**
 * [presenter] is called once, when the view model is first created. [onShowLicenses] opens the
 * list of third-party libraries, which the app module owns, because it's the app's build that
 * knows them.
 */
@Composable
fun App(presenter: () -> PassportPresenter, onShowLicenses: () -> Unit) {
    val viewModel = viewModel { PassportViewModel(presenter()) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    MaterialTheme {
        PassportScreen(state, onRefresh = viewModel::refresh, onShowLicenses = onShowLicenses)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportScreen(state: PassportUiState, onRefresh: () -> Unit, onShowLicenses: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    PullToRefreshBox(
        // The first load has its own progress bar, in the Live pipeline section.
        isRefreshing = state.refreshing && state.pipeline != null,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeContentPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Text("SeeMyCICD", style = MaterialTheme.typography.headlineMedium)
            }
            item { SectionCard(state.thisBuild, uriHandler::openUri) }
            state.howItGotHere?.let { section -> item { SectionCard(section, uriHandler::openUri) } }
            item {
                val pipeline = state.pipeline
                if (pipeline == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("Live pipeline")
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                } else {
                    SectionCard(pipeline, uriHandler::openUri)
                }
            }
            item {
                TextButton(onClick = onShowLicenses) {
                    Text("Open-source licenses")
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SectionCard(section: PassportSection, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(section.title)
        if (section.rows.isNotEmpty()) {
            Card {
                section.rows.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider()
                    RowItem(row, onOpen)
                }
            }
        }
        section.note?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowItem(row: PassportRow, onOpen: (String) -> Unit) {
    val link = row.link
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (link != null) Modifier.clickable { onOpen(link) } else Modifier)
            .then(
                if (row.highlighted) {
                    Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                row.label,
                modifier = Modifier.weight(1f).padding(end = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (row.highlighted) FontWeight.SemiBold else null,
            )
            Text(
                row.value,
                textAlign = TextAlign.End,
                color = if (link != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
        row.detail?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun PassportScreenPreview() {
    MaterialTheme {
        PassportScreen(
            PassportUiState(
                thisBuild = PassportSection(
                    "This build",
                    listOf(
                        PassportRow("Version", "1.0.0 (build 12)"),
                        PassportRow("Commit", "6973eca", "v1.0.0", link = "https://github.com"),
                        PassportRow("Run", "Release #12", "job android, on push", link = "https://github.com"),
                    ),
                    note = "A release build.",
                ),
                howItGotHere = PassportSection(
                    "How it got here",
                    listOf(PassportRow("Installed from", "Google Play")),
                ),
                pipeline = PassportSection(
                    "Live pipeline",
                    listOf(
                        PassportRow("Updates", "Up to date"),
                        PassportRow("Release #12 (this build)", "succeeded", "Release v1.0.0 · push on v1.0.0 · 2 h ago", highlighted = true),
                    ),
                ),
            ),
            onRefresh = {},
            onShowLicenses = {},
        )
    }
}
