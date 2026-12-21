package com.squeng.seemycicd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode

/**
 * The third-party libraries in this build, each with its licence, which those licences ask the
 * app to pass on. AboutLibraries' plugin writes them into raw/aboutlibraries.json from the
 * variant's runtime classpath (see build.gradle.kts), and its Material 3 list shows them. It's an
 * activity of its own, so the system's back gesture returns to the passport.
 *
 * A tap on a library shows its licence's text in a dialog. The list's default, a row that expands,
 * offers "View license", which opens the licence's URL in a browser whenever there is one, so the
 * text the build carries would never show.
 */
class LicensesActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Scaffold(
                    topBar = { TopAppBar(title = { Text("Open-source licenses") }) },
                ) { padding ->
                    val libraries by produceLibraries(R.raw.aboutlibraries)
                    LibrariesContainer(
                        libraries,
                        Modifier.fillMaxSize(),
                        contentPadding = padding,
                        detailMode = LibraryDetailMode.Dialog,
                    )
                }
            }
        }
    }
}
