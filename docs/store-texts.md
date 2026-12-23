# Store texts

The words on SeeMyCICD's App Store and Google Play listings, in English (U.S.) only, like the app.
Change a text here first and then paste it into the console, so that the two stores keep saying
the same thing. The [MIT License](../LICENSE) doesn't cover these texts (see the
[README](../README.md#licence)).

Entered on 11 December 2026: in App Store Connect, the subtitle under *App Information* and the
rest on the version page; in Play Console, the default store listing, saved as a draft. The
screenshots followed on 21 December 2026, from [brand/](../brand/README.md#store-screenshots).

## Rules

- **Every claim is checked against the app.** If one of these changes, the texts change with it:
  - *This build*: the version and build number, the commit and the run (both links), the runner
    image, and the toolchain: Kotlin and Gradle on both platforms, then the Android Gradle
    plugin and the target SDK, or Xcode and the SDK (`PassportPresenter.thisBuild`, the
    platforms' `PlatformFacts`)
  - a release's build number is its `release.yml` run number
  - *How it got here*: the install channels and their notes (`channelName`, `channelNote`)
  - *Live pipeline*: the ten newest runs (`SeeMyCicd.RECENT_RUNS`), without those a stranger
    can title (`isTitledByThisRepository`), the app's own run highlighted, and whether a newer
    release was uploaded (`UpdateStatus`)
  - pull to refresh on both platforms, and links that open in the browser
  - two requests per refresh, against GitHub's 60 an hour without signing in
  - no account, no ads, no tracking, nothing collected: the same as the stores' privacy answers
    and [the app's page](https://www.squeng.com/seemycicd)
- **Each store's text names only its own platform.** Apple rejects metadata that mentions
  other mobile platforms (App Review Guideline 2.3.10), so the App Store texts never say Android
  or Google Play. The Play texts likewise leave out TestFlight, the App Store and Xcode.
- **No third-party trademarks among the keywords** (Guideline 2.3.7): no GitHub, no Kotlin. The
  descriptions may name them, since they say what the app does.
- **Keywords** are separated by commas without spaces, and leave out the words of the name and
  the subtitle, which Apple indexes anyway. The limit is in **bytes**.
- **No price, rank or "free"** anywhere: Play forbids them in the name, and Guideline 2.3.7 in
  Apple's metadata.
- **US spelling.** The app shows GitHub's own word, *cancelled*, but the texts don't use it.
- **Count before pasting.** On a Mac, copy a text and run
  `pbpaste | python3 -c 'import sys; t=sys.stdin.read().rstrip("\n"); print(len(t), "chars,", len(t.encode()), "bytes")'`.

| Field | Store | Limit | Used |
|---|---|---|---|
| Subtitle | App Store | 30 characters | 26 |
| Promotional text | App Store | 170 characters | 150 |
| Keywords | App Store | 100 bytes | 98 |
| Description | App Store | 4000 characters | 1476 |
| App Review notes | App Store | 4000 characters | 1029 |
| App name | Play | 30 characters | 9 |
| Short description | Play | 80 characters | 79 |
| Full description | Play | 4000 characters | 1535 |

## App Store

The name, *SeeMyCICD*, is already set in App Store Connect.

### Subtitle

```
A build passport for CI/CD
```

### Promotional text

The only text that can change without a new app version.

```
Which commit, which GitHub Actions run and which toolchain made this very build, how it reached your device, and what its pipeline is doing right now.
```

### Keywords

```
pipeline,devops,continuous,integration,delivery,deployment,release,workflow,multiplatform,kmp,demo
```

### Description

```
SeeMyCICD shows where it came from. Every copy carries a build passport: the commit it was built from, the GitHub Actions run that built it, the runner image and the toolchain. And it shows its own pipeline at work, live.

The app exists to demonstrate, and to teach, CI/CD for Kotlin Multiplatform apps: from a public GitHub repository to TestFlight and the App Store. Its code and its workflows are open source, so everything it shows leads back to a run and a commit anyone can inspect.

THIS BUILD
• The version and the build number. For a release, the build number is the number of the workflow run that built it.
• The commit and the workflow run, each a tap away on GitHub.
• The runner image, and the versions of Kotlin, Gradle, Xcode and the iOS SDK that built it.

HOW IT GOT HERE
• TestFlight or the App Store. The build that testers get from TestFlight is the very build that later goes to App Review and to the App Store.

LIVE PIPELINE
• The ten newest workflow runs, with the run that built your copy highlighted while it is among them.
• Whether a newer release build has been uploaded since.
• Pull down to refresh, and tap a run to open it on GitHub.

NOTHING ELSE
• No account, no ads, no tracking. The app collects nothing.
• It only reads GitHub's public API, without signing in. GitHub allows 60 such requests an hour per network address, and a refresh costs two.

The source code, the workflows and a guide to reusing them: github.com/SquengAG/SeeMyCICD
```

### App Review notes

Not public: the version page's *App Review information*, for Apple's reviewers. They explain
the two sections that may look wrong on a review device: StoreKit's sandbox, which
`AppTransactionProbe` shows as TestFlight, and GitHub's allowance on a shared network, which
`PassportPresenter`'s `errorText` reports. Sent with the first submission, 1.0.7, on
22 December 2026.

```
SeeMyCICD is a free teaching app from Squeng AG about CI/CD (continuous integration and delivery) for mobile apps. It shows where this very copy came from: the commit, the GitHub Actions run, the runner image and the toolchain that built it, how it was installed, and the project's pipeline at work. Its code and workflows are open source: https://github.com/SquengAG/SeeMyCICD

There is no account, no sign-in, no purchase and no advertising, and the app collects no data.

Two things may look unusual on a review device:
- "How it got here" asks StoreKit's AppTransaction where the app was installed from. On a review device it may show "TestFlight" (StoreKit's sandbox) or "Unknown", rather than "App Store".
- "Live pipeline" reads GitHub's public REST API without signing in. GitHub allows 60 such requests an hour per IP address, and a refresh costs two, so on a network shared by many devices the allowance may be used up. The section then says so, and when it resets. Everything else works offline.

Links open in Safari.
```

## Google Play

### App name

```
SeeMyCICD
```

### Short description

```
The commit, CI run and toolchain behind this very build, and its live pipeline.
```

### Full description

The App Store description, except for the second paragraph's destination, the toolchain
bullet, and *How it got here*.

```
SeeMyCICD shows where it came from. Every copy carries a build passport: the commit it was built from, the GitHub Actions run that built it, the runner image and the toolchain. And it shows its own pipeline at work, live.

The app exists to demonstrate, and to teach, CI/CD for Kotlin Multiplatform apps: from a public GitHub repository to Google Play. Its code and its workflows are open source, so everything it shows leads back to a run and a commit anyone can inspect.

THIS BUILD
• The version and the build number. For a release, the build number is the number of the workflow run that built it.
• The commit and the workflow run, each a tap away on GitHub.
• The runner image, the versions of Kotlin, Gradle and the Android Gradle plugin that built it, and the target SDK.

HOW IT GOT HERE
• Google Play, or a file installed by hand, such as the debug APK that every test run keeps. Internal testing and production get the very same build: promotion moves it from one track to the next.

LIVE PIPELINE
• The ten newest workflow runs, with the run that built your copy highlighted while it is among them.
• Whether a newer release build has been uploaded since.
• Pull down to refresh, and tap a run to open it on GitHub.

NOTHING ELSE
• No account, no ads, no tracking. The app collects nothing.
• It only reads GitHub's public API, without signing in. GitHub allows 60 such requests an hour per network address, and a refresh costs two.

The source code, the workflows and a guide to reusing them: github.com/SquengAG/SeeMyCICD
```
