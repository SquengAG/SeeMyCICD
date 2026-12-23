# TODO

The plan, stage by stage, as agreed on 8 December 2026. Each stage ends with its changes staged
for review. The next one starts once the previous one is committed, pushed and green.

Store and account rules change, so recheck them before acting on them.

## ✅ Stage 1: continuous integration

`test.yml` (Linux and macOS lanes, zizmor), `codeql.yml` (GitHub Actions and Swift),
`dependabot.yml`, the shared Xcode scheme, and the Squeng AG team and bundle ID.

## ✅ Stage 2: the build passport app

See [docs/code.md](docs/code.md).

## ✅ Stage 2b: quality and security basics

Added on 8 December 2026, before the stores, so the pipeline that will ship the apps is watched
from the start.

Done by Claude:

- [x] `dependency-submission.yml`: the Gradle build's resolved dependencies go to the dependency
      graph, so Dependabot alerts cover them.
- [x] `scorecard.yml`: OpenSSF Scorecard, weekly and on pushes to `main`, with a badge in the
      README.
- [x] `SECURITY.md`: public issues for the apps, private reports for the pipeline.
- [x] The iOS app is built in Swift 6 language mode.
- [x] The README and [docs/adopting.md](docs/adopting.md) describe all of the above.

Paul, by hand:

- [x] Choose a licence: MIT. Claude added `LICENSE` and a README section.

*Settings* → *Security and quality* → *Advanced Security*, walked through on 9 December 2026.
[docs/adopting.md](docs/adopting.md#security-settings) explains each choice.

- [x] Dependency graph on. It was off, although the repository is public, and
      `dependency-submission.yml` fails until it's on. Then re-run that workflow's failed job.
- [x] Dependabot alerts on
- [x] Malware alerts on. Dependabot security updates tried, then switched off again: for Gradle,
      they can't fix indirect dependencies, and each attempt was a failed run (see
      [docs/adopting.md](docs/adopting.md#dependabot)). Grouped security updates stay off.
- [x] Automatic dependency submission stays off, since `dependency-submission.yml` does that
- [x] Secret Protection and push protection on
- [x] Private vulnerability reporting on, since `SECURITY.md` points to it for the pipeline, and
      the repository watched for security alerts, so that reports and alerts reach Paul
- [x] Code scanning: CodeQL in advanced setup (default setup off)

- [x] Review Scorecard's first findings (6.3 on 9 December 2026). Claude added an explicit Gradle
      wrapper validation step and a 28-day acknowledgement in `SECURITY.md`. Which low scores
      stay low, and why: [docs/adopting.md](docs/adopting.md#reading-scorecards-score).
- [x] A ruleset on `main` that blocks deletion and force pushes, with an empty bypass list
      (moved up from Stage 3, for Scorecard's Branch-Protection check). See
      [docs/adopting.md](docs/adopting.md#a-ruleset-on-main).

## ✅ Stage 3: accounts, stores and settings (Paul, by hand)

Squeng AG's developer accounts with Apple and Google exist, and the company's other apps share
them. This stage covers SeeMyCICD's own part, in the order of what each step waits for. It runs
alongside Stages 4 and 5, as long as each step is done before the stage that needs it. The
secret and variable names below are proposals that Stages 4 and 5 will settle.

**The app's page, right away:**

- [x] A page of SeeMyCICD's own, [www.squeng.com/seemycicd](https://www.squeng.com/seemycicd)
      (live since 9 December 2026), rather than the company's general pages. The stores check
      a privacy policy against the app's privacy answers, so it describes this app: Squeng AG
      collects nothing, the app calls only `api.github.com`, and GitHub sees the device's IP
      address. The page also gives the support email address, `seemycicd@squeng.com`, and links
      to the repository. Both stores take it as the privacy policy URL, and Apple as the
      support URL too.

**Assets, right away:**

- [x] The icon: the S of SeeMyCICD drawn as a pipeline, designed on 9 December 2026. Claude made
      the iOS icons (default, dark and tinted), Android's adaptive icon with its monochrome
      layer, and Play's 512 × 512 icon and 1024 × 500 feature graphic. What is where:
      [brand/README.md](brand/README.md).
- [x] Screenshots for both stores, after Stages 4 and 5, so the build passport shows a real
      release. Taken on 21 December 2026 from build 7: `brand/play/screenshots/` and
      `brand/app-store/screenshots/`, three each. How: [brand/README.md](brand/README.md).
  - Play: a build installed from the internal track, on an Android phone or the emulator.
    Play takes phone screenshots only in 9:16, e.g. 1080 × 1920, which today's phones aren't,
    so use an emulator with a 9:16 screen. Tablet and foldable screenshots are optional. Paul's
    Mac has one since 21 December 2026: the AVD `SeeMyCICD_9x16` (1080 × 1920, 420 dpi,
    Android 17 with Google Play), which can install the build from the internal track once
    signed in to a tester's Google account.
  - App Store: there is no iPhone, and the iPad mini can't take iPhone-sized screenshots. So a
    Release build in the iPhone 17 Pro Simulator (1206 × 2622), given a real release run's
    values through the `GITHUB_*` variables. Only the install channel differs from a TestFlight
    build. Deposplit's screenshots found that the required slot, *iPhone with Dynamic Island
    (medium display)*, refuses 1320 × 2868, and that Apple refuses an alpha channel, which
    `simctl` screenshots have, so make them opaque before uploading.

**Keys and Google Cloud, right away:**

- [x] The upload keystore, generated on 9 December 2026 with `keytool -genkeypair`: PKCS12,
      alias `upload`, RSA 4096, valid until 26 April 2054. Its certificate's SHA-256
      fingerprint, which Play Console will show once it knows the upload key:
      `11:47:20:33:87:65:43:C5:A9:D2:11:2D:DC:B4:03:22:3F:C5:71:9F:3D:0D:CB:D9:E5:A7:48:E0:44:2E:05:06`.
      It exists in two places only: the `testing` environment (below) and the backup, an
      encrypted disk image with copies in two places, whose password, and the keystore's, are
      in Paul's password manager (since 23 December 2026; docs/adopting.md, *Signing material:
      what to keep*). No computer needs it, since only CI signs releases, and it never goes
      into git (`.gitignore` excludes `*.jks` and `*.keystore`, as well as `*.p8` for Apple's
      API key).
- [x] In Google Cloud, a project of SeeMyCICD's own, apart from Deposplit's:
  - [x] Project **SeeMyCICD**, ID `seemycicd`, number `315246444048`, created on 10 December
        2026 by the Google account that owns Squeng AG's Play developer account. No
        organization and no billing account. Play no longer needs the project linked.
  - [x] Enable the Google Play Android Developer API, IAM Service Account Credentials API,
        Security Token Service API, IAM API and Cloud Resource Manager API. The other APIs
        Google turns on in a new project stay as they are; without billing they cost nothing.
  - [x] Two service accounts with no Cloud roles and no keys, one for the testing tracks and
        one for production. Play Console invites them by email (below), which is why they
        exist: a federated GitHub identity has no email address.
    - `play-testing@seemycicd.iam.gserviceaccount.com`
    - `play-production@seemycicd.iam.gserviceaccount.com`
  - [x] A Workload Identity Federation pool `github` with an OIDC provider `seemycicd`, whose
        full name is
        `projects/315246444048/locations/global/workloadIdentityPools/github/providers/seemycicd`:
    - Issuer `https://token.actions.githubusercontent.com`, with the default audience.
    - Mapping: `google.subject` = `assertion.sub` only.
    - Condition: `assertion.repository_id == '1488347119' && assertion.repository_owner_id ==
      '100080071' && assertion.ref.startsWith('refs/tags/v')`. IDs rather than names, so a
      renamed or re-created repository of the same name gets nothing, and only runs from `v*`
      tags, as the environments require.
  - [x] Each environment may impersonate its own service account, and nothing else: Workload
        Identity User (`roles/iam.workloadIdentityUser`) on `play-testing` for
        `principal://iam.googleapis.com/projects/315246444048/locations/global/workloadIdentityPools/github/subject/repo:SquengAG@100080071/SeeMyCICD@1488347119:environment:testing`,
        and on `play-production` for the same with `environment:production`. No project-wide
        roles.
    - The subject carries the owner's and the repository's IDs, because GitHub gives
      repositories created after mid-2026 its immutable subject claims.
      `GET /repos/SquengAG/SeeMyCICD/actions/oidc/customization/sub`, which needs no sign-in for
      a public repository, shows the prefix: `"use_immutable_subject": true` and
      `repo:SquengAG@100080071/SeeMyCICD@1488347119`.
    - The bindings first named `repo:SquengAG/SeeMyCICD:environment:…`, which GitHub never
      sends for this repository. Paul replaced them on 15 December 2026, after the first
      automatic upload failed (Stage 4).

**GitHub settings, right away.** Create the environments now, and add each secret once what it
holds exists.

- [x] Environment `testing` (created on 9 December 2026): no reviewers, deployments from tags
      `v*` only.
  - [x] Secrets `ANDROID_UPLOAD_KEYSTORE_BASE64` and `ANDROID_UPLOAD_KEYSTORE_PASSWORD`, and the
        variable `ANDROID_UPLOAD_KEY_ALIAS` (`upload`, not a secret). PKCS12 uses the keystore's
        password for the key, so there is no key password of its own.
  - [x] Variables `GCP_WORKLOAD_IDENTITY_PROVIDER` (the provider's full name, above) and
        `GCP_SERVICE_ACCOUNT` (`play-testing@seemycicd.iam.gserviceaccount.com`). Variables,
        not secrets: they only work from this repository's environment on a `v*` tag, and the
        logs show them in full.
  - [x] Secrets `ASC_KEY_ID`, `ASC_ISSUER_ID` and `ASC_KEY_P8_BASE64` (11 December 2026), from
        the App Store Connect API key below.
- [x] Environment `production` (created on 9 December 2026): Paul as required reviewer, with
      self-review allowed (he starts promotions himself) and no bypass for administrators;
      deployments from tags `v*` only. Promoting signs nothing, so it holds no keystore.
  - [x] Variables `GCP_WORKLOAD_IDENTITY_PROVIDER` (the same provider) and
        `GCP_SERVICE_ACCOUNT` (`play-production@seemycicd.iam.gserviceaccount.com`).
- [x] Two rulesets on tags `v*` (created on 10 December 2026), because a ruleset's bypass list
      applies to all its rules. See [docs/adopting.md](docs/adopting.md#rulesets-on-the-release-tags).
  - *Release tags: who may create them*: Restrict creations, bypassed by organization and
    repository admins.
  - *Release tags: never moved or deleted*: Restrict updates, Restrict deletions and Block
    force pushes, with nobody on the bypass list.
- [x] *Actions* → *General* (10 December 2026): approval for fork pull request workflows from
      all external contributors; workflow permissions read-only; Actions may not create or
      approve pull requests.
- [x] Keep CodeQL's default setup off, because `codeql.yml` is the advanced setup (checked on
      9 December 2026).

**Google Play, once the account is ready.** Stage 4 needs the app to exist.

- [x] Wait until Play Console's home page shows Squeng AG's account as an organization, with no
      closed test required before production. Personal accounts created after 13 November 2023
      must first run one, with at least 12 testers for 14 days. (Ready on 10 December 2026: an
      organization account, inviting its first app.)
- [x] Create the app (10 December 2026): name SeeMyCICD, package name `com.squeng.seemycicd`
      (permanent, and the same as `applicationId`), default language English (United States),
      an app, free. Accepted the Developer Program Policies, Play App Signing's terms and the US
      export laws. Play's automatic protection stays on: it adds an installer check to the APKs
      Play delivers. The countries, **Switzerland only**, are set on the production track, once
      there is one; internal testing has no country list.
- [x] *Store settings* (10 December 2026): category **Software & Demos** (*Libraries & Demo*;
      Play has no developer tools category), no tags; contact email `seemycicd@squeng.com`,
      website `https://www.squeng.com/seemycicd`, no phone number; external marketing on.
- [x] Main store listing: the name, a short description (80 characters at most) and a full one,
      the icon and the feature graphic from `brand/play/`, and the screenshots. Saved as a
      draft on 11 December 2026 with the texts from [docs/store-texts.md](docs/store-texts.md),
      the icon and the feature graphic. Only the screenshots are missing: at least two, from a
      phone or a tablet.
  - [x] Uploaded the three PNGs in `brand/play/screenshots/` as phone screenshots, in their
        order, on 21 December 2026: *Mehr Nutzer gewinnen* → the store listing → *Bearbeiten*,
        then the screenshots under the graphics, and **Als Entwurf speichern**.
  - [x] Finished the listing with **Weiter** later that day, because a draft doesn't count:
        the dashboard kept *Store-Eintrag einrichten* open, and Play wouldn't save the first
        production release ("Füge zum Speichern eine vollständige Beschreibung hinzu",
        although the description was there). *Weiter* leads to *Bewerten* and a declaration
        about AI: **Assets als mit KI erstellt oder bearbeitet kennzeichnen**, then the icon
        and the feature graphic, whose geometry Claude wrote. Play asks about no other asset,
        and shows the label in the store. Then **Speichern**: the change waits in
        *Veröffentlichungen – Übersicht*, and went to review with the first production
        release (Stage 6).
- [x] Complete *App content* (all eleven declarations saved on 10 December 2026):
  - privacy policy: `https://www.squeng.com/seemycicd`
  - ads: none
  - app access: everything works without special access
  - content rating: the IARC questionnaire, category *All other app types*, no to every
    question. PEGI 3 in Europe, Switzerland included, and the lowest rating everywhere else.
    The certificates go to `seemycicd@squeng.com`.
  - target audience: 18 and over only. It says who the app is for, not who may install it,
    and leaving out the age groups under 13 keeps the Families policy out.
  - data safety: no data collected or shared. The app's only network traffic is anonymous
    requests to GitHub's public API, whose User-Agent names nothing but the app's version;
    the build details and the install source are read on the device and stay there.
  - advertising ID: not used
  - government apps, financial features, health: none apply
  - trader status: the developer account is a trader (Squeng AG, with the company's contact
    details only), and that applies to this app too. No terms of use: the app has neither
    accounts nor purchases, and Play would show the link worldwide.
- [x] Keep Play App Signing on (the default; checked on 11 December 2026). Play Console moved it:
      *App-Integrität* now points to *Mit Google Play geschützt* (German Console labels), card
      *Google Play Store-Schutz*, service *App-Signaturschlüssel schützen*.
  - App signing key: Google's, created on 10 December 2026. Its certificate's SHA-256:
    `2B:DC:70:7E:C9:2E:B9:6D:1A:BA:6E:CE:13:2A:67:B1:9B:9E:8F:23:21:D2:AB:9A:4C:1D:49:44:8F:DA:CD:7A`.
  - The Console calls the key *Quantenbereit (Beta)*, with a classical and a post-quantum
    part, and that is already in use: the APKs Play delivers carry that certificate as their
    v3.0 signer, and, for Android 17 (API 37) and later only, a v3.2 *hybrid* signer with
    two more certificates, one classical and one post-quantum. Plus Play's source stamp.
  - Upload key: Play registered the key that signed the first upload, the bundle of release
    run 1, whose certificate `release.yml` had checked (`11:47:20:33:…`).
  - The card's one inactive service, *Installationen auf riskanten Geräten verhindern*, stays
    off: it would hide the app from rooted phones and custom ROMs, and the app has no accounts,
    purchases or secrets to protect.
- [x] Invite both service accounts, with permissions for this app only (10 December 2026,
      *Users and permissions*, no account permissions, no expiry):
  - `play-testing`: *View app information (read-only)* and *Release apps to testing tracks*.
  - `play-production`: *View app information (read-only)* and *Release to production, exclude
    devices, and use Play App Signing*. Play adds *Manage policy declarations* and *Manage deep
    links* to the production permission and won't let them be unticked. Publishing to
    production outweighs both, and only the `production` environment, behind Paul's approval,
    can use the account.
- [x] After the first upload (Stage 4), check that `com.squeng.seemycicd` is registered for
      Android developer verification, which ties the package name and the signing keys to
      Squeng AG (checked on 11 December 2026). It's not on the home page or the app's
      dashboard, and Play Console has no search: it's under *Konto verwalten* →
      *Identitätsbestätigung für Android-Entwickler* (German Console labels).
  - The package is *Registriert* since 10 December 2026, the day the app was created. Play did
    that by itself.
  - Three keys, each *Bestätigt*: exactly the three certificates on the APKs Play delivers
    (above), `2B:DC:70:7E…` (v3.0) and the hybrid pair `40:74:9B:0C…` (classical) and
    `83:A2:63:73…` (post-quantum). The upload key isn't among them, and needn't be: it signs
    only what goes to Play, never what users install.
  - A key that signs the app outside Play would have to be registered there too.

**Apple, before Stage 5** (team `2R4VM7C354`):

- [x] Register the explicit App ID `com.squeng.seemycicd` (11 December 2026, by hand, as
      *SeeMyCICD*). No capabilities beyond In-App Purchase, which Apple turns on by default:
      the app has no entitlements.
- [x] Create the App Store Connect record (11 December 2026): iOS, name SeeMyCICD, primary
      language English (U.S.), as on Play, bundle ID `com.squeng.seemycicd`, SKU
      `SEEMYCICD-IOS`, full access. The **Apple ID is `6845942560`**, so the product page will
      be `https://apps.apple.com/app/id6845942560`.
- [x] *App Information* (11 December 2026):
  - category **Developer Tools**, with **Education** as the secondary one (Play has no
    developer category)
  - content rights: the app accesses third-party content, GitHub's API answers about this
    repository, and Squeng AG has the rights to it
  - Apple's standard licence agreement
- [x] Pricing and availability (11 December 2026): free (CHF 0.00, base country Switzerland),
      available in **Switzerland only**, not in new countries automatically. Not on Apple
      Silicon Macs or Apple Vision Pro, since the app is built for iPhone only and untested
      there. No pre-orders.
- [x] *App Privacy*, published on 11 December 2026: privacy policy URL
      `https://www.squeng.com/seemycicd`, no privacy choices URL, and **Data Not Collected**.
      In Apple's terms, data is collected when it leaves the device and the developer or its
      partners can keep it beyond answering the request. Squeng AG receives nothing, and the
      app's only requests go anonymously to GitHub's public API, the same answer as Play's
      data safety form. Recheck before submitting.
- [x] Age rating (11 December 2026): *No* or *None* to every question, including social media
      feeds, location sharing and dating. Links open in Safari, which isn't unrestricted web
      access, and the app's users create nothing. Apple calculated **4+**, with no age
      category, no override and no age suitability URL.
- [x] The version page (11 December 2026): support URL `https://www.squeng.com/seemycicd`, no
      marketing URL, copyright `2026 Squeng AG`, and version **1.0.0**. The texts, screenshots
      and App Review details come with the product page.
  - `v1.0.0` and `v1.0.1` predate the iOS lane, so the first iOS build carries a later
    version. TestFlight takes it anyway, but before submitting (Stage 6), the version page must
    show the version of the build that is submitted.
- [x] An App Store Connect API key for this repository alone (11 December 2026): the team key
      *SeeMyCICD GitHub Actions* under *Users and Access* → *Integrations* → *App Store Connect
      API*, with the role **App Manager**. It was the team's first key, so the Account Holder
      first had to request API access for the team, which Apple granted at once.
  - A team key can't be limited to one app, so it reaches the team's other apps as well; a key
    of its own can at least be revoked without breaking theirs (see
    [docs/adopting.md](docs/adopting.md#if-your-store-accounts-publish-other-apps-too)).
  - Apple doesn't say whether an App Manager key may sign with cloud-managed certificates, and
    a key, unlike a user, has no option for it. Stage 5 finds out (below).
  - The `.p8`, which Apple lets you download once only, exists in two places: the `testing`
    environment and the upload keystore's disk image (above), with its key ID and issuer ID.
- [x] A TestFlight internal testing group (11 December 2026): *Internal*, like Play's internal
      track, with automatic distribution, so every build CI uploads reaches it. Its one tester
      is Paul, whose test device is an iPad mini: iPadOS runs the iPhone-only app in its
      compatibility mode.
- [x] The product page: subtitle, promotional text, description, keywords and the screenshots.
      The icon comes with the build. The texts from [docs/store-texts.md](docs/store-texts.md)
      were entered on 11 December 2026: the subtitle under *App Information*, the rest on the
      version page. Only the screenshots are missing.
  - [x] Uploaded the three PNGs in `brand/app-store/screenshots/` on 21 December 2026: version
        1.0.0's page, *Vorschauen und Screenshots*, *iPhone*, slot **iPhone mit Dynamic Island
        (mittleres Display)**, in their order. App Store Connect saves screenshots as they
        upload, so *Sichern* stays disabled; a reload shows them. The *grosses Display* slot
        stays empty, and Apple scales these up for it. *Zur Prüfung hinzufügen* waits for
        Stage 6.

## ✅ Stage 4: the Android release lane (Claude)

- [x] Before the first build reaches a store, keep runs from forks out of the live pipeline
      (decided and done on 11 December 2026; see [docs/code.md](docs/code.md)). A pull request
      from a fork starts a run in this repository, even one still waiting for approval, and the
      app shows each run's title and branch (`PassportPresenter.runRow`). So a stranger's pull-request title or branch name
      would reach every user's screen. App Review could treat that as user-generated content
      without moderation (guideline 1.2), and it would contradict the age rating's "no".
  - In `GitHubPipelineFeed.recentRuns`, keep only runs whose `head_repository.id` equals
    `repository.id`. Pull requests from this repository's own branches, Dependabot's
    included, stay.
  - Ask GitHub for more runs than `limit` and keep the first `limit` that remain, so forks
    don't shorten the list. That still costs a single request.
  - A test with a fork's run in the response.
  - Done the same way for events that run on this repository's code but take their title from
    whoever opened an issue, a discussion or a pull request (`pull_request_target`), or
    commented on one. No workflow listens to them yet.

- [x] `androidApp/build.gradle.kts` (11 December 2026; see
      [docs/code.md](docs/code.md#the-android-release-build)):
  - `versionName` and `versionCode` from `-Pseemycicd.versionName` and `-Pseemycicd.buildNumber`
  - a release `signingConfig` that exists only when the upload key's variables are set:
    `ANDROID_UPLOAD_KEYSTORE_PATH`, `ANDROID_UPLOAD_KEYSTORE_PASSWORD` and
    `ANDROID_UPLOAD_KEY_ALIAS`
  - R8 for the release build (`isMinifyEnabled = true`, `isShrinkResources = true`), which
    makes the app smaller and harder to take apart. R8 can break code that relies on
    reflection, kotlinx.serialization and Ktor among them. Checked with a build signed by a
    throwaway key: R8 reported no missing rules, and on an Android 16 phone every section
    worked, the live pipeline included.
- [x] How to upload (decided on 11 December 2026): the **Google Play Developer API** directly,
      with `curl`, not Gradle Play Publisher (GPP).
  - Neither Google, JetBrains, GitHub nor Gradle offers an upload tool of its own. The API is
    the official interface. GPP, fastlane's `supply` and `r0adkll/upload-google-play` are all
    unofficial.
  - GPP 4.1.2 would have worked: it supports AGP 9 and the configuration cache (checked here
    with AGP 9.5.3 and Gradle 9.9.3), and Application Default Credentials since 3.12. But it
    calls itself unofficial and is in maintenance mode, where "issues are ignored", so a
    future AGP that breaks it could leave the lane stuck. And it runs inside the Gradle build
    that holds the signing key.
  - With the API, the upload is four requests: open an edit, upload the bundle, put it on the
    track, commit the edit. `google-github-actions/auth` provides an access token with the
    scope `https://www.googleapis.com/auth/androidpublisher`. Promotion (Stage 6) is three
    requests on the same pattern. Every step shows in the workflow, which suits a teaching
    project, and nothing needs Dependabot.
  - R8's mapping file travels inside the AAB
    (`BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map`), and Play reads it
    from there, so it needs no upload of its own.
- [x] `release.yml`, on tags `v*` (written on 11 December 2026):
  - `guard`: the tag has the form `v1.2.3`, and its commit is on `main`.
  - `test`: calls `test.yml`, with GitHub's self-repository syntax `uses: $/…`, which runs it
    from the tag's own commit.
  - `android`, in environment `testing`: `bundleRelease` with Gradle's caches off, the
    signature checked against the upload key's certificate, `actions/attest` on the AAB (GitHub
    now recommends it over `attest-build-provenance`, which wraps it), and the AAB kept as the
    artifact `SeeMyCICD-aab`.
    - The keystore is decoded from `ANDROID_UPLOAD_KEYSTORE_BASE64` into `$RUNNER_TEMP`, and
      removed after the build.
    - No configuration cache: it would store the signing config's password with the task
      graph.
  - `play`, also in `testing`, which never sees the upload key: it downloads the AAB, gets an
    access token for `play-testing` through Workload Identity Federation (no credentials
    file), and makes the four requests with `curl`, with `status: completed` and a release
    note naming the build and the commit. If Play refuses, the log shows Play's reason.
    - It runs only once the repository variable `PLAY_UPLOADS` is `true` (below). Until then,
      it is skipped.
    - The track's API name is `internal`, which the first automatic upload confirmed. The
      Console says *Internal testing*, GPP and others send `internal`, and Google's track
      table lists `qa`.
  - Checked before the first tag: zizmor (pedantic) and shellcheck find nothing, and the upload
    script ran against a local stand-in for the API, including a wrong version code and an
    unknown package.
- [x] The first tag, `v1.0.0` on `72820c1`, created by Paul on 11 December 2026. Release run 1
      ([48778307927](https://github.com/SquengAG/SeeMyCICD/actions/runs/48778307927)) passed:
      the guard, all of `test.yml` through `$/`, and the signed, checked and attested AAB. Its
      `play` job was skipped. GitHub reports "Bypassed rule violations" when an admin pushes a
      tag: that is the creation ruleset, bypassed as intended.
- [x] Play's API can't upload an app's very first bundle, so Paul uploaded the artifact
      `SeeMyCICD-aab` from run 1 by hand under *Test and release* → *Internal testing*, and
      published it there on 11 December 2026. Even the first upload is a CI build.
  - Release name `1.0.0 (1)`, as `release.yml` names its releases (Play suggests `1 (1.0.0)`),
    and the release notes `release.yml` would write: "Build 1 of 1.0.0, from commit 72820c1."
  - Play's two warnings: no testers yet, fixed with an email list on the track's *Testers*
    tab; and native code without debug symbols. The only native library is AndroidX's
    `libandroidx.graphics.path.so`, which Compose brings along for four processor types and
    which AndroidX ships without symbols, so there is nothing to upload. R8's mapping, inside
    the bundle, covers the app's own code.
  - A new install is 1.26 MB.
  - Until the app has been reviewed, Play shows internal testers a temporary name,
    `com.squeng.seemycicd (unreviewed)`, instead of SeeMyCICD. The dashboard says so.
  - A phone with a build signed by another key, such as a local release build, must uninstall
    it before installing from Play.
- [x] Then set the repository variable `PLAY_UPLOADS` to `true` (*Settings* → *Secrets and
      variables* → *Actions* → *Variables*; 11 December 2026). From the next tag on,
      `release.yml` uploads by itself.
- [x] Check:
  - [x] A build installed from the internal track shows its build number, commit and Release
        run, and "Google Play" (11 December 2026, on a Pixel 7a with Android 17): 1.0.0 (build
        1), `72820c1` with the tag `v1.0.0`, *Release #1* from the job `android`, and *Installed
        from: Google Play*. Android reports the installer `com.android.vending`, and the APKs
        carry Play's signatures (above).
  - [x] The AAB's attestation holds (11 December 2026). `gh attestation verify
        SeeMyCICD-1.0.0-1.aab --repo SquengAG/SeeMyCICD` does it in one command; without `gh`:
    - The zip downloaded from run 1 has the SHA-256 GitHub lists for the artifact, and the AAB
      inside it has `9b17b47b…`, signed with the upload key.
    - `GET /repos/SquengAG/SeeMyCICD/attestations/sha256:<the AAB's SHA-256>`, which needs no
      sign-in for a public repository, returned one Sigstore bundle: SLSA provenance v1 for
      `SeeMyCICD-1.0.0-1.aab`, from `release.yml` at `refs/tags/v1.0.0`, commit `72820c1`, run
      48778307927.
    - Sigstore's own client verified it: `sigstore verify github --bundle <bundle> --cert-identity
      https://github.com/SquengAG/SeeMyCICD/.github/workflows/release.yml@refs/tags/v1.0.0
      --repository SquengAG/SeeMyCICD --ref refs/tags/v1.0.0 --sha <commit> --trigger push
      --name Release SeeMyCICD-1.0.0-1.aab` answered `OK`. A copy with one byte appended
      failed: "in-toto statement has no subject for digest".
- [x] The first automatic upload: `v1.0.1` on `ab83520`, tagged by Paul on 11 December 2026.
      Release run 2 ([48790629943](https://github.com/SquengAG/SeeMyCICD/actions/runs/48790629943))
      passed on 15 December 2026, in its fifth attempt. Each time, *Re-run failed jobs* ran only
      what had failed. The run number, and with it the build number 2, stayed the same.
  - Attempts 1 and 3 (11 December): `actions/attest` failed with "unexpected result from
    transparency log" (HTTP 500). Sigstore's Rekor v1 log had hit a storage limit; see
    [status.sigstore.dev](https://status.sigstore.dev). Attestation stays required, so we
    waited for Sigstore's fix.
  - Attempt 2 (11 December): Gradle reported "Plugin [id: 'org.jetbrains.compose', version:
    '1.13.0'] was not found", although the Plugin Portal had it. A one-off.
  - Attempt 4 (15 December): the bundle was built, signed and attested. Then
    `google-github-actions/auth` failed with "Permission 'iam.serviceAccounts.getAccessToken'
    denied": the Workload Identity User bindings named a subject that GitHub doesn't send for
    this repository (Stage 3). Google's IAM Troubleshooter couldn't help ("principal not
    found").
  - Attempt 5 (15 December): the `play` job alone, with the bundle from attempt 4. Play
    accepted it on the track `internal`.
- [x] Check (15 December 2026):
  - [x] Play Console lists the release `1.0.1 (2)` on *Internal testing*, fully rolled out, and
        the bundle with version code 2 as active. Bundle 1 is inactive now.
  - [x] The release notes (en-US) read "Build 2 of 1.0.1, from commit ab83520.", as
        `release.yml` wrote them. A new install is 1.26 MB, an update from build 1 is 138 KB.
  - [x] Paul's Pixel 7a updated from Play to 1.0.1 (build 2).

## ✅ Stage 5: the iOS release lane (Claude)

- [x] An `ios` job in `release.yml`, on `macos-26` with Xcode 26.6, in environment `testing`
      (written on 15 December 2026, signing by hand since the first run):
  - `xcodebuild archive` **unsigned** (`CODE_SIGNING_ALLOWED=NO`), with `MARKETING_VERSION`
    from the tag and `CURRENT_PROJECT_VERSION` from the run number. The signing material is
    installed only afterwards, so the build, with Gradle and its plugins, never sees it.
    Gradle's caches are off, as on Android.
  - Not an archive with automatic signing: on a fresh runner, Xcode would create a new
    development certificate ("Created via API") in every run. Its private key dies with the
    runner, and such certificates are reported to pile up and to break later runs.
  - The distribution certificate goes into a keychain of the run's own, with a random
    password, from which the private key can't be exported again (`security import -x`), and
    which only `codesign` may use. The App Store profile is checked first: its name, the app's
    ID, no devices, not expired.
  - Signed only by `-exportArchive`, with `iosApp/ExportOptions.plist`: `app-store-connect`,
    manual signing with *Apple Distribution* and the profile `SeeMyCICD App Store`, team
    `2R4VM7C354`, and the build number left alone. That needs no account and no API key.
  - The signature checked, like the AAB's: team `2R4VM7C354`, a distribution certificate,
    `application-identifier` `2R4VM7C354.com.squeng.seemycicd`, `get-task-allow` false, and
    the tag's version and the run's build number in `Info.plist`.
  - `actions/attest` on the IPA, kept as the artifact `SeeMyCICD-ipa`.
  - Uploaded with Apple's `xcrun altool --upload-package` (`--upload-app` is deprecated), with
    the app's Apple ID, bundle ID, version and build number. The API key is decoded in that
    step only. Xcode 26's altool has been reported to exit with 0 after a failed upload, so an
    `ERROR:` in its log fails the step too.
  - altool rather than the App Store Connect API's build uploads with `curl`: unlike Google,
    Apple has an upload tool of its own, and the API would need a JWT signed with the key and
    an upload in several parts.
  - A last step, even after a failure, deletes the keychain, the key and the installed
    profile.
  - `release.yml` runs every step with `shell: bash`, which adds `-o pipefail`. GitHub's
    default on Linux and macOS is a plain `bash -e`, which ignores a failure inside a
    pipeline, such as altool's before `| tee`.
  - Checked before the first tag: zizmor (pedantic) and shellcheck find nothing. The unsigned
    archive, built locally with Xcode 27.2, has version 1.0.2 and build 3 as passed. The
    signature check, run on an ad-hoc signed copy, reads the entitlements and stops a wrong
    build number. Before the second: a `.p12` made with macOS's `openssl` imports into a
    throwaway keychain as the job does it, and the profile check, run on stand-in profiles,
    stops one with devices, one for another team and an expired one. The cleanup removes only
    the job's own copies of the profile.
- [x] Prove on the first run that cloud-managed signing works with the App Manager key: it
      doesn't. Release run 3
      ([49496500905](https://github.com/SquengAG/SeeMyCICD/actions/runs/49496500905), `v1.0.2`
      on `a9bbdc4`, 15 December 2026) archived the app, then the export with automatic signing
      failed: "Cloud signing permission error", then "No profiles for 'com.squeng.seemycicd'
      were found". Everything else passed, and build 3 went to Play's internal track.
  - The options: an Admin team key, which may sign in Apple's cloud but can also manage the
    team's users and certificates for all its apps, Deposplit's included; or signing by hand
    with the App Manager key for uploads only. Individual keys are no way out: altool
    reportedly doesn't take them, and `xcodebuild` fails with them too.
  - Paul chose signing by hand on 15 December 2026. Recorded in
    [docs/adopting.md](docs/adopting.md#if-your-store-accounts-publish-other-apps-too).
- [x] Privacy manifest: none needed (checked on 15 December 2026). App Store Connect rejects an
      upload that uses one of Apple's "required reason" APIs without declaring why in a
      `PrivacyInfo.xcprivacy` (ITMS-91053). The locally archived binary uses none of them:
      `nm -u` lists no `stat`, `fstat`, `lstat`, `getattrlist`, `statfs`, `statvfs` or
      `mach_absolute_time`, and its strings name no `systemUptime`, `UserDefaults`, file date,
      volume capacity or `activeInputModes` API. Kotlin/Native's runtime uses `clock_gettime`,
      which isn't on Apple's list, and Compose, which brings `stat` and `mach_absolute_time`
      into other Kotlin Multiplatform apps, doesn't run on iOS here. Check again when the
      dependencies change.

**Apple, for signing by hand** (Paul, team `2R4VM7C354`):

- [x] An Apple Distribution certificate of SeeMyCICD's own (15 December 2026), from a private
      key that never enters a keychain on the Mac. In an empty folder outside the repository, with macOS's
      own `/usr/bin/openssl` (LibreSSL, whose `.p12` files macOS's `security` imports, as
      checked; OpenSSL 3's defaults may not be):
      ```shell
      cd "$(mktemp -d)"
      /usr/bin/openssl req -new -newkey rsa:2048 -nodes -keyout distribution.key \
        -out distribution.csr -subj "/CN=SeeMyCICD distribution/O=Squeng AG/C=CH"
      ```
  - In the developer account, *Certificates, Identifiers & Profiles* → *Certificates* → *+* →
    **Apple Distribution**: upload `distribution.csr`, then download `distribution.cer`. If
    Apple says the team has reached its limit of distribution certificates, stop: revoking
    one could break Deposplit's signing.
  - Then the `.p12`, with a new password from the password manager, in the same folder. The
    browser saves `distribution.cer` elsewhere, usually in `~/Downloads`, so move it next to
    `distribution.key` first. Otherwise `openssl` reports "Error opening private key".
    ```shell
    mv ~/Downloads/distribution.cer .
    /usr/bin/openssl x509 -inform DER -in distribution.cer -out distribution.pem
    /usr/bin/openssl pkcs12 -export -inkey distribution.key -in distribution.pem \
      -name "SeeMyCICD distribution" -out distribution.p12
    ```
- [x] An App Store profile: *Profiles* → *+* → **App Store Connect** (under *Distribution*) →
      App ID `com.squeng.seemycicd` → the new certificate → the name **`SeeMyCICD App Store`**,
      exactly, because `iosApp/ExportOptions.plist` asks for it by name → *Generate* →
      download.
- [x] Three secrets in the `testing` environment (`base64 -i <file> | pbcopy` copies a file as
      one line):
  - `IOS_DISTRIBUTION_P12_BASE64`, from `distribution.p12`
  - `IOS_DISTRIBUTION_P12_PASSWORD`
  - `IOS_APP_STORE_PROFILE_BASE64`, from the downloaded `.mobileprovision`
- [x] Keep `distribution.p12` next to the upload keystore and the `.p8`, in their disk image,
      with its password in the password manager, and note when the certificate and the profile
      expire, a year after their creation. Then delete the folder: the private key exists
      nowhere else. Kept so on 23 December 2026, with the three files checked in the image
      (`keytool` and `openssl`). What to keep and what to delete: docs/adopting.md, *Signing
      material: what to keep*.
  - [x] Deleted the working files on 23 December 2026, and emptied the Bin. They had ended up
        in `~/Downloads`, where the browser saves: the three kept ones, `distribution.key`,
        `.cer` and `.pem`, the profile, and build 5's IPA from the attestation check.
- [x] `v1.0.3` went onto `a9bbdc4` by mistake, the commit that still signs in Apple's cloud,
      because the tag command from `v1.0.2` named that commit. Release run 4
      ([49506627460](https://github.com/SquengAG/SeeMyCICD/actions/runs/49506627460)) was
      cancelled during its tests, before any upload, so build number 4 stays unused. The tag
      stays too: nobody may move or delete one.
- [x] Then tag `v1.0.4` on the commit that signs by hand (`704ce08`, 15 December 2026). Release
      run 5 ([49528669009](https://github.com/SquengAG/SeeMyCICD/actions/runs/49528669009))
      uploaded build 5 to both stores:
  - iOS, in the first attempt: archived in 6 minutes, then signed, checked and attested within
    15 seconds, and uploaded by altool in 2. The profile step printed `Profile "SeeMyCICD App
    Store" (c8fd7033-d05d-43c2-a690-cc2ee18baf9f), valid until 2027-12-15T08:56:29Z.` App Store
    Connect lists the upload 1.0.4 (5) as *Abgeschlossen*, and the build as testable for 90
    days. It asked nothing about export compliance.
  - Apple warned (90725) that build 5 used the iOS 26.5 SDK, and that from April 2027 uploads
    need the iOS 27 SDK (*Later*).
  - Android, in the second attempt: the first failed with Gradle's "Plugin [id:
    'org.jetbrains.compose', version: '1.13.0'] was not found", like run 2 on 11 December
    (CLAUDE.md). `release.yml` now runs that Gradle build with `--stacktrace`.
  - After *Re-run failed jobs*, the run's page lists only the latest attempt's artifacts.
    `SeeMyCICD-ipa` is on attempt 1's page
    ([attempts/1](https://github.com/SquengAG/SeeMyCICD/actions/runs/49528669009/attempts/1)),
    and the API lists all of them.
- [ ] Check: the TestFlight build shows "TestFlight" and the same build number as Android's, and
      the IPA's attestation holds.
  - [x] The same build number: 1.0.4 (5) on TestFlight, and Play accepted build 5 on the track
        `internal`.
  - [x] The IPA's attestation holds (15 December 2026), checked like the AAB's in Stage 4. The
        artifact's zip has the SHA-256 GitHub lists (`47dafe78…`), and the IPA inside it,
        `SeeMyCICD-1.0.4-5.ipa`, has `9682faf7…`.
        `GET /repos/SquengAG/SeeMyCICD/attestations/sha256:<that>` returned one Sigstore bundle:
        SLSA provenance v1 from `release.yml` at `refs/tags/v1.0.4`, commit `704ce08`, run
        49528669009 attempt 1. `sigstore verify github` (identity
        `…/release.yml@refs/tags/v1.0.4`, `--sha`, `--trigger push`, `--name Release`)
        answered `OK`, and a copy with one byte appended failed.
  - [ ] "Installed from: TestFlight". **A known issue, left open on purpose** (18 December
        2026): the cause is StoreKit's, and the app is a means to an end. On Paul's iPad mini,
        build 5 from TestFlight shows its version, commit, tag and *Release #5*, but
        *Installed from: Unknown*, on 15 December and again on 18 December. The device's log
        (Console.app, filtered on `AppTransaction`) says why:
        - storekitd knew the app as a TestFlight app and asked for its app transaction with
          `CreateAppTransactionRequest(accountRequirement: …required(signIn: false, …))`.
        - It then logged "Missing account token for AppTransaction request", and within 25 ms,
          too soon for a request to Apple, the app got "Failed to fetch AppTransaction: Error
          Domain=SKInternalErrorDomain Code=13 … UserInfo={storefront-country-code=USA,
          client-environment-type=Sandbox}". On 15 December, the filter `SeeMyCICD` hid the
          line about the token.
        - Apple doesn't document the code. *Medien & Käufe* is signed in, with Switzerland, and
          no sandbox account is signed in under *Entwicklung*.
        - Others see the same: a TestFlight install on iOS 26.6 logged the same two lines, and
          later reads were throttled, so retrying doesn't help
          ([mobile-app-qa-sdk#5](https://github.com/monjar/mobile-app-qa-sdk/pull/5)).
        - The app said only "Unknown", because the probe dropped StoreKit's error.
        - docs/code.md lists the issue under *Known limits*, and *Later* has a workaround.
  - [x] `v1.0.5` with the probe that passes StoreKit's error on (18 December 2026): release
        run 6 ([50282333311](https://github.com/SquengAG/SeeMyCICD/actions/runs/50282333311))
        on `e3f7750`, every job in its first attempt, in 16 minutes, about 5 of them waiting for
        a macOS runner. Apple warned 90725 again. On the iPad mini, build 6 says *Installed from:
        Unknown* and "The system couldn't tell. (StoreKit: unknown)". StoreKit throws
        `StoreKitError.unknown`, which carries no underlying error, so the
        `SKInternalErrorDomain 13` is only in the device's log.

## Stage 6: promotion (Claude, then Paul)

The order, agreed on 21 December 2026: the licences, then `v1.0.6`, then the screenshots of that
build (Stage 3), then `promote.yml`, and then the App Store.

- [x] Before the first production release, list the third-party licences in the app. Ktor,
      kotlinx and AndroidX are under Apache 2.0, which asks a distributed binary to carry
      their licence and notices. Neither store asks for it.
  - [x] Built on 21 December 2026 with AboutLibraries 15.3.0, which both builds run: *Open-source
        licenses* at the end of the passport, 122 libraries on Android and 26 on iOS, with the
        texts from `aboutlibraries/licenses/`. A licence other than Apache-2.0, or MIT outside
        slf4j, fails the build. No library ships a NOTICE file. How it works:
        [docs/code.md](docs/code.md#open-source-licences).
  - [x] Checked the R8 release build (1.0.6, build 7, signed with a throwaway key) on a 9:16
        emulator on 21 December 2026: the list, the texts of both licences, and the back
        gesture work. That check found that AboutLibraries' *View license* opened apache.org in
        the browser instead of the text, so a tap on a library now opens a dialog with the text.
  - [x] `v1.0.6` (21 December 2026): release run 7
        ([50778776681](https://github.com/SquengAG/SeeMyCICD/actions/runs/50778776681)) on
        `1ee50c6`, every job in its first attempt, in 11½ minutes. Build 7 passes on the Pixel
        from the internal track and on the iPad mini from TestFlight: *Open-source licenses*
        lists the libraries, a tap shows a licence's text, and back returns to the passport.
- [x] `promote.yml` (built on 21 December 2026): `workflow_dispatch`, in environment
      `production`. It promotes the build from Play's internal track to production as a staged
      rollout, through the Play Developer API like the upload (`edits.tracks.update` with
      `status: inProgress` and a `userFraction`). Later runs raise the share, complete the
      rollout or halt it. How it behaves: [README.md](README.md#promotion).
  - It runs from a release's tag only. Google's token exchange (Stage 3) and the `production`
    environment accept `v*` tags only, and a run uses the workflow file as it is at that tag.
    So build 7 (`v1.0.6`), tagged before the file existed, can't be promoted with it.
  - Play stages updates only, so an app's first production release goes to everyone
    ([Play Console Help](https://support.google.com/googleplay/android-developer/answer/6346149)).
    The workflow refuses anything but 100% while production is empty.
  - It commits with `changesInReviewBehavior=ERROR_IF_IN_REVIEW`. The API's default cancels a
    review that's under way and starts it again.
  - Tested on 21 December 2026 against a fake Play API: the first release at 100% and refused
    at 10%, an update at 10%, raised to 50%, halted, an unknown version, a completed release,
    a review under way, and a commit that Play won't send for review. zizmor finds nothing.
- [x] Production's countries: **Switzerland only**, before the first run (21 December 2026):
      *Produktion* → *Länder/Regionen*, which now shows *Ausgerichtet (1)*: *Schweiz*. Until
      Google has reviewed the app, testers see it as "com.squeng.seemycicd (unreviewed)".
- [x] `v1.0.7` (21 December 2026), the first release that contains `promote.yml`: release run 8
      ([50814105784](https://github.com/SquengAG/SeeMyCICD/actions/runs/50814105784)) on
      `9686b04`. In the first attempt, *Test / iOS (macOS)* got no macOS runner within 15
      minutes ("not acquired by Runner", with GitHub's notice about macOS arm64 capacity),
      so the release jobs were skipped. *Re-run failed jobs*: the second attempt passed, the
      TestFlight job after another 5 minutes' wait for a runner. Build 8 passes on the Pixel
      from the internal track.
  - [x] Build 8 passes on the iPad mini from TestFlight (22 December 2026), its run shown as
        attempt 2.
- [x] Ran *Promote* from tag `v1.0.7` with **100%** and approved it (run
      [50823735797](https://github.com/SquengAG/SeeMyCICD/actions/runs/50823735797)). It failed
      at the track update with "Only releases with status draft may be created on draft
      app.": as long as Play has never published an app, its API takes no production release
      but a draft. The internal track is the exception. Nothing changed on Play, because the
      edit was never committed. The workflow now explains this error.
- [x] So the first production release was made in Play Console (21 December 2026), as
      [docs/adopting.md](docs/adopting.md#the-first-production-release) describes:
  - *Testen und veröffentlichen* → *Testen* → *Interner Test* → the release 1.0.7 (8) →
    **Release hochstufen** → **Produktion**, which copies the bundle, the name and the notes.
    *Weiter* listed two errors first, the dashboard's open steps and the full description,
    which both came from the unfinished store listing (Stage 3). Once it was finished, the
    production draft was under *Produktion* → *Release bearbeiten* → *Weiter*, with only the
    warning about native code without symbols (docs/adopting.md, *The first release*), then
    **Speichern**.
  - *Veröffentlichungen – Übersicht* listed exactly what goes to review: production 1.0.7 (8)
    (*Vollständigen Roll-out starten*), the country Switzerland, the store listing (en-US),
    seven *App content* declarations and the category. The other four declarations are
    listed under *Deine Angaben*, which Google considers but doesn't publish. Sent for
    review, with quick pre-checks of 14 minutes at most first.
  - *Verwaltete Veröffentlichung* stays off: an approved change goes live at once, so an
    update that `promote.yml` sends needs no click in Play Console.
  - [ ] Google's review, which can take days for a new app. Afterwards, Play shows SeeMyCICD
        in Switzerland under its own name, no longer "com.squeng.seemycicd (unreviewed)".
- [ ] A later version is `promote.yml`'s first run to reach Play, and shows the staged rollout:
      from its tag, 10%, then 50%, then 100%.
- [x] Submitted to the App Store by hand the first time (22 December 2026), on version 1.0.0's
      page (Stage 3):
  - the version changed from 1.0.0 to 1.0.7 first, so both stores have the same version, and
    because *Build* only offers builds of the page's version. Then build 8 under *Build*, with
    no question about export compliance, since the build declares no non-exempt encryption.
  - *App Review information*: no sign-in, Paul's contact details, and the notes from
    [docs/store-texts.md](docs/store-texts.md#app-review-notes), which explain StoreKit's
    sandbox and GitHub's allowance on a shared network.
  - released automatically once approved, like Play with managed publishing off: **Diese
    Version automatisch nach der App-Prüfung veröffentlichen, frühestens am** 22 Dec. 2026,
    09:00 GMT. That time is past before Apple can approve, so the version goes live as soon
    as it's approved. A phased release only paces automatic updates for existing users, so it
    starts with the next version.
  - **Zur Prüfung hinzufügen** leads to a *Übermittlungsentwurf* that holds the version and
    its build, 1.0.7 (8), then **Zur Prüfung übermitteln**. Apple says review can take up to
    48 hours, and emails the result.
  - [x] Approved on 23 December 2026 at 00:26 CET, about 15 hours after the submission, on the
        first attempt: "eligible for distribution", and Apple's "Welcome to the App Store".
        The product page is <https://apps.apple.com/app/seemycicd/id6845942560>, which Apple
        says can take up to 24 hours to appear.
  - [ ] A copy from the App Store says *Installed from: App Store*, which no build has shown
        yet.
- [ ] Optionally, automate App Store submission through the App Store Connect API.

## Later

- [ ] In November 2027, before the Apple Distribution certificate and the App Store profile
      expire on 15 December 2027 (the profile at 08:56 UTC, Stage 5): a new CSR and
      certificate, a new profile with the same name, both secrets replaced, then the old
      certificate revoked. The `ios` job stops with "The profile expired" otherwise.
- [ ] UI tests:
  - Compose UI tests with Robolectric or Roborazzi on the JVM
  - then an emulator, on KVM-enabled runners
  - XCUITest on the Simulator
- [ ] Linters in CI:
  - Kotlin: detekt or ktlint. Check first that they support Kotlin 2.5, the way CodeQL didn't.
  - Swift: `swift format lint`, which ships with Xcode.
  - Then treat warnings as errors: `allWarningsAsErrors` for Kotlin, and `warningsAsErrors` for
    Android lint once the template's launcher icons are replaced.
- [ ] Optionally, the OpenSSF Best Practices badge: a self-assessment at bestpractices.dev, which
      Scorecard's CII-Best-Practices check looks for.
- [ ] Optionally, SonarQube Cloud (free for public repositories with an open-source licence):
      a dashboard, duplication and coverage trends, and a quality gate on pull requests. It pays
      off once changes arrive as pull requests.
- [ ] Give the dependency graph scopes, so the Security tab tells what ships in the apps
      (runtime) from the build tools (development): `DEPENDENCY_GRAPH_RUNTIME_EXCLUDE_CONFIGURATIONS`
      in `dependency-submission.yml`, matching the build classpath, `androidLintTool`,
      `swiftExportClasspathResolvable`, the Kotlin compiler's and the test configurations. A
      configuration the pattern misses stays runtime, which is the safe side. GitHub's preset
      auto-triage rule then dismisses low-impact alerts about the build tools.
- [ ] A link from the app to its build's attestation.
- [ ] Optionally, work around StoreKit's failure on TestFlight (Stage 5, *Installed from*), as
      [mobile-app-qa-sdk#5](https://github.com/monjar/mobile-app-qa-sdk/pull/5) does, in
      `AppTransactionProbe.swift` alone. First check on each new iPadOS whether StoreKit still
      fails.
      - A build that carries `embedded.mobileprovision` is a development or ad hoc build, and
        the probe can say so without asking StoreKit. That would probably also fix a build that
        Xcode installs on a device: StoreKit likely reports `.sandbox` for it, which the app
        shows as TestFlight. Check that first.
      - If `AppTransaction` fails, the last path component of `Bundle.main.appStoreReceiptURL`
        decides, whether the file exists or not: `sandboxReceipt` is TestFlight, `receipt` the
        App Store. The note then says that the receipt's name decided, and why StoreKit couldn't.
      - Apple deprecated `appStoreReceiptURL` in iOS 18, and the deployment target is 18.2, so
        calling it directly adds a warning. Calling it through a protocol should avoid that.
        Check it in the build.
- [ ] Add `java-kotlin` back to `codeql.yml` once CodeQL supports Kotlin 2.5.
- [ ] Move CI to Xcode 27 before April 2027. From then, App Store Connect takes only builds made
      with the iOS 27 SDK (warning 90725 on build 5, Stage 5). If CodeQL supports Xcode 27's
      Swift by then, move `test.yml`, `codeql.yml` and the `ios` job together. If it doesn't
      by March, split the pin: `release.yml` and `test.yml` on Xcode 27, `codeql.yml` alone on
      26.6. Either way, check that `macos-26` has an Xcode 27, or move to the next image.
- [ ] Optionally, rebuild `:sharedUI` with plain Jetpack Compose. It applies the Compose
      Multiplatform plugin for an Android-only target. That's scaffolding, so Paul's call.
