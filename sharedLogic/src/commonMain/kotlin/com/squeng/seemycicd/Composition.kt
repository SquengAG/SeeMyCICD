package com.squeng.seemycicd

// Shared by the two composition roots, AndroidComposition and IosComposition, which wire the
// domain to each platform's adapters.

/** The repository a local build asks about. CI builds ask about the repository that built them. */
internal const val FALLBACK_REPOSITORY = "SquengAG/SeeMyCICD"

internal fun userAgent(appVersion: String): String =
    "SeeMyCICD/$appVersion (+https://github.com/$FALLBACK_REPOSITORY)"
