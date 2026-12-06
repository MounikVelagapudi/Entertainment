# CICD_AND_FASTLANE_FAQ — GitHub Actions, Fastlane & signed builds

> **5-minute pre-interview read.** Scan the cheat sheet, read A2 and Q1, then skim the 🔑 lines.
> Built in this repo: [`.github/workflows/android.yml`](../.github/workflows/android.yml), [`fastlane/Fastfile`](../fastlane/Fastfile),
> `Gemfile`, `.ruby-version`. Step-by-step log: [`CICD checklist.md`](../CICD%20checklist.md); plan: [`Enhancements.md`](../Enhancements.md).
> Phases 1–2 (Gradle CI + Fastlane) green on GitHub Actions; Phase 3 (signed builds → testers) in progress.
> Prep copy: `~/AndroidStudioProjects/ii-mobile-android/inter-prep-android-dev/CICD_AND_FASTLANE_FAQ.md`. Keep both in sync.

---

## 🔑 60-SECOND CHEAT SHEET

| Topic | One-line answer |
|---|---|
| **Shape** | **Pipeline-as-code.** PR → lint + unit tests gate the merge. Merge to `main` → signed build → testers. Production is human-approved with a **staged rollout**. |
| **Layers** | GitHub Actions = **when** (event, clean runner), Fastlane lane = **what** (checked into the repo), Gradle = **how** (the build). Same `bundle exec fastlane test` on laptop and runner. |
| **What CI checks today** | Every module **compiles** (main + test), **Android Lint** errors fail the PR, **every unit test** (JVM + Robolectric) must pass. `--continue` shows all failures in one run. Reports kept 14 days. |
| **What it doesn't (yet)** | No ktlint/detekt (Kotlin style and code smells), no coverage gate, no APK packaged, no instrumented tests, no release/R8 build. |
| **Reproducible** | JDK 21 (`gradle-daemon-jvm.properties`), Gradle wrapper, Ruby **3.3** series on CI, `Gemfile.lock` (with the Linux platform) pins every gem. |
| **Ruby on CI** | Pin the **series** (`ruby-version: '3.3'`), not the exact patch. New runner images only ship the latest patch of each series. |
| **Secrets** | Through `env:`, never inlined into `run:`. Fork PRs get none, so the API key falls back to `""` and nothing calls the real API. |
| **Signing (Phase 3)** | Base64 keystore in a CI secret → decoded to `$RUNNER_TEMP`. With **Play App Signing**, CI only holds the **upload key**. |
| **Testers** | `beta` lane (after the `test` job): signed release APK (`versionCode` = `run_number`) → **Firebase App Distribution** `qa` group. Runs only on push to `main`. |
| **Keep it fast** | Measure (build scan) → cache (Gradle, Robolectric jars, gems) → test affected modules → split jobs → instrumented tests nightly. |
| **Bad build shipped** | Halt the staged rollout, Remote Config kill switch, fix forward. |
| How did you set it up? | Ran the CI command locally first, fixed 3 real failures, then the workflow, then a pinned Ruby + Fastlane lane; signed builds → testers next |
| Versioning in CI | `versionCode` from `run_number` via `-PversionCode`, `versionName` from the tag |
| Flaky tests | Quarantine + fix the root cause; retries only for device suites |

---

## PART A — How it's built (TMDB app)

### A1. Pipeline at a glance

```
PR into main / push to main / manual run
  └─ GitHub Actions job "test"  (ubuntu-latest, 30 min cap, stale runs cancelled)
       ├─ checkout → setup-java 21 → setup-gradle (cache) → setup-ruby 3.3 (bundle install, cached)
       ├─ restore Robolectric jars cache
       ├─ write keys.properties from the TMDB_API_KEY secret (via env:)
       ├─ bundle exec fastlane test
       │     └─ ./gradlew lintDebug testDebugUnitTest --continue --stacktrace
       └─ upload test-reports artifact (always, even on failure)

Phase 3, push to main only (environment: release):
  job "beta"  needs: test
       └─ decode keystore → bundle exec fastlane beta
             └─ assembleRelease (signed, versionCode = run_number) → Firebase App Distribution → "qa"
```

### A2. What CI checks today

| Check | How | Fails the PR? | Where to look |
|---|---|---|---|
| Every module compiles, main + test sources | Compiling is part of `lintDebug` and `testDebugUnitTest` | Yes | Job log |
| **Android Lint**: correctness, security, performance, accessibility, i18n, API-level misuse, missing permissions | `lintDebug` with AGP defaults (`abortOnError = true`, no baseline) | **Errors yes, warnings no** | `test-reports` artifact → `<module>/build/reports/lint-results-debug.html` |
| **Unit tests**, every module (JVM + Robolectric) | `testDebugUnitTest` | **Yes, any failure** | Artifact → `<module>/build/reports/tests/testDebugUnitTest/index.html`; JUnit XML in `build/test-results/` |
| All failures in one run | `--continue` | n/a | One run shows every red module |
| Stale runs | `concurrency` + `cancel-in-progress` | n/a | Actions tab shows "cancelled" |
| Least privilege | `permissions: contents: read` | n/a | n/a |

**Not covered yet**

| Gap | What adds it |
|---|---|
| Kotlin style + code smells (long methods, complexity, magic numbers, unused code) | **detekt** (smells, complexity) and/or **ktlint** (formatting) as a `lint` lane step |
| Coverage gate | **Kover** with `minBound(60)` on the POS module first |
| An installable APK | `assembleDebug` (the `build_debug` lane exists, CI doesn't call it) |
| Instrumented / UI tests | Gradle Managed Devices or **Firebase Test Lab**, nightly, not a required check |
| Release / R8 build | Phase 3 `beta` lane |
| Test results on the PR page | A JUnit report action (e.g. `mikepenz/action-junit-report`) to annotate failures inline |

### A3. The workflow

```yaml
# .github/workflows/android.yml (trimmed)
on:
  pull_request: { branches: [main] }
  push: { branches: [main] }
  workflow_dispatch:
concurrency: { group: ${{ github.workflow }}-${{ github.ref }}, cancel-in-progress: true }
permissions: { contents: read }
jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: 21 }
      - uses: gradle/actions/setup-gradle@v4
      - uses: ruby/setup-ruby@v1
        with: { ruby-version: '3.3', bundler-cache: true }
      - uses: actions/cache@v4            # Robolectric android-all jars
        with:
          path: ~/.m2/repository/org/robolectric
          key: robolectric-${{ hashFiles('gradle/libs.versions.toml') }}
      - name: Write keys.properties
        env: { TMDB_API_KEY: ${{ secrets.TMDB_API_KEY }} }
        run: echo "TMDB_API_KEY=${TMDB_API_KEY}" > keys.properties
      - run: bundle exec fastlane test
      - uses: actions/upload-artifact@v4
        if: always()
        with:
          name: test-reports
          path: |
            **/build/reports/
            **/build/test-results/
          retention-days: 14
```

### A4. Fastlane lanes

```ruby
# fastlane/Fastfile
default_platform(:android)
platform :android do
  lane :test        do gradle(task: "lintDebug testDebugUnitTest", flags: "--continue --stacktrace") end
  lane :test_pos    do gradle(task: ":feature:tabs:pos:testDebugUnitTest") end
  lane :build_debug do gradle(task: "assembleDebug") end
  # CI runs it after the test job passes, so tests aren't repeated here
  lane :beta do
    gradle(task: "assembleRelease", properties: { "versionCode" => ENV.fetch("BUILD_NUMBER", "1") })
    firebase_app_distribution(app: ENV.fetch("FIREBASE_APP_ID"),
                              service_credentials_file: ENV.fetch("FIREBASE_SA_PATH"),
                              groups: "qa", release_notes: last_git_commit[:message])
  end
end
```

### A5. What pins the toolchain

| Piece | Pinned by | Laptop | Runner |
|---|---|---|---|
| JDK | `gradle/gradle-daemon-jvm.properties` (`toolchainVersion=21`) | Android Studio JBR 21 | Temurin 21 |
| Gradle | `gradle/wrapper/gradle-wrapper.properties` | wrapper | wrapper |
| Ruby | `.ruby-version` locally, `ruby-version: '3.3'` on CI | rbenv 3.3.6 | latest 3.3.x |
| Fastlane + gems | `Gemfile` + `Gemfile.lock` (`x86_64-linux` platform added) | `bundle exec` | `bundler-cache: true` |
| Robolectric SDK | `robolectric.properties` `sdk=35` | same | same |

### A6. Setup log, step by step

**🔑** "Three phases, in this order: plain Gradle CI first, Fastlane on top, signed builds last.
Before writing any YAML I ran the exact CI command locally. That turned up three real failures, and I
fixed them instead of baselining them. Then I added the GitHub Actions workflow, installed a pinned
Ruby, and moved the test step into a Fastlane lane, so the same command runs on my laptop and on the
runner. Result: `bundle exec fastlane test` gives 275 unit tests, 0 failures, lint clean."

**Phase 1: CI with plain Gradle**

**Step 1: Choose the CI tool and the JDK.**
- The repo is on GitHub, so I used GitHub Actions. There's no Jenkins to reuse.
- JDK **21**, not 17. `gradle/gradle-daemon-jvm.properties` has `toolchainVersion=21`, so the Gradle
  daemon must be 21, and Robolectric needs 21 to run SDK 35.
- My shell's default `java` was 17, so I ran Gradle with Android Studio's bundled JDK:
  `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.

**Step 2: Run the CI command locally before writing the workflow.**
- Command: `./gradlew lintDebug testDebugUnitTest --continue`.
- `--continue` makes Gradle run every module even after one fails, so I saw all the problems in one
  run.
- The first run failed on 3 tasks:

| Task | Error | Cause | Fix |
|---|---|---|---|
| `:core:compileDebugUnitTestKotlin` | `Unresolved reference 'mockwebserver3'` | `SessionRefreshFlowTest` uses MockWebServer, but `core` never declared the dependency (the catalog entry already existed) | `testImplementation(libs.okhttp.mockwebserver)` in `core/build.gradle.kts` |
| `:feature:tabs:pos:lintDebug` | 3 × `MissingPermission` (`ACCESS_NETWORK_STATE`) | `AndroidNetworkMonitor` calls `ConnectivityManager`, but the POS manifest didn't declare the permission. It only worked at runtime because WorkManager's manifest merges it in. | Declared `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />` in the POS module's own manifest |
| `:app:lintDebug` | `MissingPermission` on `NotificationManagerCompat.notify` | `canPost()` was checked, but lint can't follow that check, and the user can revoke the permission between the check and `notify()` | Wrapped `notify()` in `try { } catch (_: SecurityException) { }` |

- I fixed the real errors instead of adding a lint baseline. A baseline on a small project just hides
  bugs. Warnings were left as they were.

**Step 3: Give the Gradle daemon more memory.**
- In `gradle.properties`, changed `org.gradle.jvmargs` from `-Xmx2048m` to `-Xmx4g -Dfile.encoding=UTF-8`.
  Lint plus unit tests across every module in one invocation needs the heap. See Q4.

**Step 4: Rerun and get a green baseline.**
- `BUILD SUCCESSFUL`: 245 unit tests then (pos 195, app 17, toprated 16, core 11, others 1 each),
  0 lint errors.

**Step 5: Write `.github/workflows/android.yml`.**
- **Triggers:** `pull_request` and `push` on `main`, plus `workflow_dispatch` to run it by hand from
  the Actions tab.
- **`concurrency`** with `cancel-in-progress: true`: a new push cancels the outdated run on the same
  branch.
- **`permissions: contents: read`:** the token gets the least access it needs.
- **One job named `test`**, `ubuntu-latest`, `timeout-minutes: 30`. The job name is what you require
  in branch protection.
- **Steps, in order:**
  1. `actions/checkout@v4`
  2. `actions/setup-java@v4`: Temurin 21
  3. `gradle/actions/setup-gradle@v4`: Gradle cache
  4. `actions/cache@v4` on `~/.m2/repository/org/robolectric`, keyed on
     `hashFiles('gradle/libs.versions.toml')`. The first Robolectric run downloads a large SDK jar.
  5. **Write `keys.properties`** from the `TMDB_API_KEY` secret. The secret goes through `env:` and
     not straight into `run:` with `${{ }}`, which keeps it out of the shell script text.
  6. Run lint + unit tests
  7. `actions/upload-artifact@v4` with `if: always()`: reports and test results are kept 14 days,
     even when the build fails
- **Checked before pushing:** the YAML parses, `gradlew` is executable, and `gradle-wrapper.jar` and
  `gradle-daemon-jvm.properties` are tracked in git.

**Step 6: GitHub-side setup** (needs the first push).
- Add the repo secret `TMDB_API_KEY` under Settings → Secrets and variables → Actions. This doesn't
  block anything: without it the key falls back to `""` and the build still compiles.
- Push, open a PR, and see the `test` check go green. Then break a test on purpose in a throwaway PR
  and confirm it goes red.
- Branch protection on `main`: require a PR, require the `test` check, block force pushes. The check
  only appears in the list after the workflow has run once.

**Phase 2: Fastlane on top**

**Step 7: Install a pinned Ruby.** The macOS system Ruby is 2.6, and Fastlane needs 3.1+.
```bash
brew install rbenv ruby-build openssl@3 libyaml
echo 'eval "$(rbenv init - zsh)"' >> ~/.zshrc        # rbenv shims on PATH
RUBY_CONFIGURE_OPTS="--with-openssl-dir=$(brew --prefix openssl@3)" rbenv install 3.3.6
echo "3.3.6" > .ruby-version                         # rbenv and CI both read this
```
- 3.3, not 3.4: Ruby 3.4 stopped bundling some gems Fastlane depends on.
- The openssl/libyaml flags make sure Ruby compiles with working SSL and YAML (Bundler needs both).

**Step 8: Pin Fastlane with Bundler.**
```ruby
# Gemfile
source "https://rubygems.org"
gem "fastlane", "~> 2.225"
plugins_path = File.join(File.dirname(__FILE__), "fastlane", "Pluginfile")
eval_gemfile(plugins_path) if File.exist?(plugins_path)   # ready for add_plugin in Phase 3
```
```bash
bundle install                               # writes Gemfile.lock (fastlane 2.241.2)
bundle lock --add-platform x86_64-linux      # so the Linux runner can use the same lock
```
- `Gemfile.lock` is committed, and every command is `bundle exec fastlane ...`, so every machine runs
  the exact same gem versions.

**Step 9: Write `fastlane/Appfile` and `fastlane/Fastfile` by hand.**
- I skipped `fastlane init`. It's interactive and only generates these two files anyway.
- Appfile: `package_name("com.example.entertainment")`. There's no `json_key` until there's a Play
  lane.
- Fastfile lanes:
  - `test`: `gradle(task: "lintDebug testDebugUnitTest", flags: "--continue --stacktrace")`. Same
    command as Phase 1.
  - `test_pos`: `:feature:tabs:pos:testDebugUnitTest`
  - `build_debug`: `assembleDebug`

**Step 10: Update `.gitignore`.**
- Fastlane output: `fastlane/report.xml`, `fastlane/README.md`, `fastlane/test_output`
- `vendor/bundle`
- Signing material, before any exists: `*.jks`, `*.keystore`, `*service-account*.json`

**Step 11: Verify locally, then switch CI over.**
- `bundle exec fastlane test` (with JAVA_HOME on JDK 21): BUILD SUCCESSFUL, 275 tests, 0 failures,
  lint clean.
- In the workflow, added `ruby/setup-ruby@v1` with `ruby-version: '3.3'` and `bundler-cache: true`
  after setup-gradle. It installs the latest 3.3.x, runs `bundle install` and caches the gems. The
  test step became `bundle exec fastlane test`.
- Why `'3.3'` and not `.ruby-version`'s 3.3.6: newer runner images (`ubuntu-26.04`) only ship the
  latest patch of each Ruby series, so an exact old patch 404s at setup. The series pin keeps CI on
  a supported build; the Gemfile.lock still pins every gem.

**Step 12: Commit and push.**
- Everything the build needs has to be in git: `.github/`, `.ruby-version`, `Gemfile`,
  `Gemfile.lock`, `fastlane/`, and all module sources. An untracked module builds empty on the runner.
- **Status:** green on GitHub Actions (first PR into `main`, Nov 2026).

**Phase 3: Signed builds to testers (in progress, flow in A7)**
1. Create the keystore with
   `keytool -genkey -v -keystore release.jks -alias entertainment -keyalg RSA -keysize 2048 -validity 10000`,
   and back it up outside the repo.
2. In `app/build.gradle.kts`, add a release `signingConfig` that reads `KEYSTORE_PATH`,
   `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` from env vars, and take `versionCode` from
   `-PversionCode` (default 1).
3. Turn on R8 (`isMinifyEnabled = true`) and fix the keep rules for kotlinx.serialization, Retrofit and
   Hilt.
4. Add secrets: `KEYSTORE_BASE64` (`base64 -i release.jks`), the three passwords/alias,
   `FIREBASE_APP_ID`, and `FIREBASE_SA_JSON` (a service account with the App Distribution Admin role).
5. Run `bundle exec fastlane add_plugin firebase_app_distribution`, then add a `beta` lane: `test` →
   release build with `versionCode = BUILD_NUMBER` → `firebase_app_distribution` to the `qa` group.
6. Add a `beta` job: `needs: test`, runs only on push to `main`, decodes the keystore into
   `$RUNNER_TEMP/release.jks`, and sets `BUILD_NUMBER: ${{ github.run_number }}`.
7. Check the release key signed it: `apksigner verify --print-certs app-release.apk`.
8. Later: upload the first AAB to the Play internal track by hand (Play requires that), then add an
   `internal` lane with `upload_to_play_store`. Firebase Test Lab gets its own non-required job:
   1–2 devices on PRs, the full matrix nightly.

**Pitfalls I planned for**
- **Robolectric vs compileSdk 37:** `robolectric.properties` pins `sdk=35`. Removing it breaks the
  tests.
- **SDK platform 37.1 missing on the runner:** if AGP's auto-download is flaky, add a step before
  Gradle: `sdkmanager "platforms;android-37.1"`.
- **Path-filtered required checks:** put the filter in the job's `if:` (`dorny/paths-filter`), not in
  `on.paths`. If `on.paths` skips the workflow, a required check sits on "pending" forever.
- **Ruby patch versions on the runner:** `setup-ruby` only finds the latest patch per series on new
  images, so the workflow pins `'3.3'`; `.ruby-version` stays exact for local rbenv.
- **The TMDB key ships inside the APK** no matter how CI handles it. The real protection is
  restricting the key on the provider side.

**Follow-ups**
- *Why run it locally first?* It's a faster loop than push-and-wait, and it showed the failures were
  real code problems (a missing dependency, an undeclared permission), not CI problems.
- *Why fix the lint errors instead of baselining?* All 4 were real bugs. A baseline makes sense for a
  large legacy codebase you're adopting lint into, not for 4 errors.
- *Why Fastlane when the `test` lane is one Gradle call?* Today it adds little. It's groundwork: the
  `beta` and `internal` lanes, the secrets and the plugins all live in Fastlane, and the CI YAML stays
  a thin trigger.
- *How did you make the Mac and the runner match?* Ruby 3.3 on both (exact patch locally via
  `.ruby-version`, latest 3.3.x on the runner), `Gemfile.lock` (with the Linux platform) pins the gems, `gradle-daemon-jvm.properties` pins the JDK, and the Gradle wrapper
  pins Gradle.

### A7. Phase 3: signed builds to testers

**Status:** signingConfig, `beta` lane (with `fastlane-plugin-firebase_app_distribution`) and `beta` job are built.
Verified locally: without a keystore `assembleRelease` gives an unsigned APK; with one, `apksigner` shows the
keystore's cert; `-PversionCode=7` lands in the manifest. Waiting on the real keystore + secrets for the first run.

```
one-time, on the laptop                      every push to main, on the runner
───────────────────────                      ─────────────────────────────────
keytool → release.jks (upload key)           KEYSTORE_BASE64 secret → $RUNNER_TEMP/release.jks
back up .jks + passwords outside the repo    KEYSTORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD via env:
base64 -i release.jks → GitHub secret        ./gradlew assembleRelease -PversionCode=$BUILD_NUMBER
Firebase: app id + service account           firebase_app_distribution(groups: "qa")
  (App Distribution Admin role)              testers get an email + install link
```

| Who holds what | Where |
|---|---|
| Upload keystore + passwords | Password manager / vault, and GitHub secrets. **Never** the repo (`*.jks`, `*.keystore` are gitignored). |
| App signing key | Google, once the app is on Play with **Play App Signing**. Firebase App Distribution APKs are signed with the upload key. |
| `FIREBASE_APP_ID`, `FIREBASE_SA_JSON` | GitHub secrets, ideally scoped to a `release` Environment |
| `versionCode` | `github.run_number`, passed in as `-PversionCode`; local builds fall back to `1` |

Gradle side: a release `signingConfig` that reads the four env vars and is skipped when they're absent, so
local `assembleRelease` and PR jobs still work without secrets:

```kotlin
val releaseKeystore = providers.environmentVariable("KEYSTORE_PATH").orNull?.let(::file)?.takeIf { it.exists() }
signingConfigs { if (releaseKeystore != null) create("release") { storeFile = releaseKeystore; /* + 3 env vars */ } }
buildTypes { release { signingConfig = signingConfigs.findByName("release") } }
defaultConfig { versionCode = (findProperty("versionCode") as String?)?.toIntOrNull() ?: 1 }
```

Next (not built yet): R8 on (`isMinifyEnabled = true`) with keep rules for
kotlinx.serialization, Retrofit and Hilt. Verify with `apksigner verify --print-certs app-release.apk`.

### A8. Say this

> "CI is GitHub Actions calling a Fastlane lane that calls Gradle, so the same command runs on my laptop and on
> the runner. Every PR into `main` has to compile, pass Android Lint with zero errors and pass every unit test,
> JVM and Robolectric, across all modules; the reports are kept as an artifact. The toolchain is pinned end to
> end: JDK 21, the Gradle wrapper, Ruby 3.3 and a lockfile for the gems. Next is the `beta` lane: a signed
> release build with the versionCode from the run number, pushed to Firebase App Distribution for testers."

---

## PART B — Interview Q&A

### Q1. ⭐ "Describe a CI/CD pipeline for an Android app."

**🔑** "**Pipeline-as-code**, triggered by the SCM — a `Jenkinsfile` where the org already
runs Jenkins, a GitHub Actions workflow otherwise. On every PR: **lint + ktlint + unit
tests**. On merge to a release branch: build the **signed AAB**, then upload to a distribution track.
Signing keys live in **Jenkins Credentials**, never in the repo. The structure matters more than the
tool — the same stages map to GitHub Actions/GitLab CI/Bitrise."

**Step 1 — Stand up the build infrastructure**
- A **Jenkins agent** (or Docker image) with the JDK + Android SDK/command-line tools + the right
  build-tools version. Pin versions so builds are reproducible.
- Store secrets in **Jenkins Credentials**: the base64-encoded keystore (as a *secret file*) plus
  `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` (as *secret text*). Decode at build time.
- Wire the SCM webhook so a push/PR triggers the job (multibranch pipeline = one job per branch/PR).

**Step 2 — The PR pipeline (fast feedback, gates the merge)**
```groovy
// Jenkinsfile — declarative pipeline, lives in the repo (pipeline-as-code)
pipeline {
  agent { label 'android' }                    // an agent with JDK + Android SDK
  options { timeout(time: 30, unit: 'MINUTES') }
  stages {
    stage('Static checks') {
      steps { sh './gradlew ktlintCheck lint' ; sh './check-copyright.sh' }
    }
    stage('Unit tests') {
      steps { sh './gradlew testQlDebugUnitTest' }
      post { always { junit '**/test-results/**/*.xml' } }   // publish results
    }
    stage('Build (sanity)') {
      steps { sh './gradlew :app:assembleQlDebug' }          // does it compile/assemble?
    }
  }
  post { failure { /* notify Slack/email */ } }
}
```
- **Branch protection / status check:** PR can't merge unless this job is green + ≥1 review.
- **Instrumented/UI tests** (Firebase Test Lab / Gradle Managed Devices) are slower — run them
  **nightly or on merge**, not on every PR, to keep PR feedback under ~10–15 min.

**Step 3 — The release pipeline (on merge to `main`/release branch — CD)**
```groovy
stage('Version') {                               // bump versionCode/versionName
  steps { sh './gradlew ...' }                   // e.g. from Jenkins BUILD_NUMBER or a git tag
}
stage('Build signed AAB') {
  steps {
    withCredentials([file(credentialsId: 'release-keystore', variable: 'KEYSTORE'),
                     string(credentialsId: 'keystore-pwd', variable: 'STORE_PWD')]) {
      sh './gradlew :app:bundleQlRelease'        // R8 minify + sign with the injected keystore
    }
  }
}
stage('Distribute') {
  steps { sh './gradlew publishQlReleaseBundle --track internal' }   // Gradle Play Publisher (see below)
}
```

**Step 4 — Distribution & monitoring**
- Upload the signed AAB to an **internal/QA channel** first (Firebase App Distribution or the Play
  internal track — or an enterprise release portal in front of Play Console, see §13), then promote
  toward production with a **staged rollout** (1% → 5% → 20% → 50% → 100%).
- After release, watch **Crashlytics + Play Vitals**; **halt/rollback** on a regression.

**Two ways to do the Play upload step:**
- **Fastlane:** `upload_to_play_store` (the `supply` action) inside a lane. Ruby toolchain, big plugin
  ecosystem. See Q2.
- **Gradle Play Publisher plugin** (`com.github.triplet.play`): `./gradlew publishBundle` straight from
  the build, no Ruby.
- Either way, authenticate with a Play **service-account JSON** kept in the CI secret store.

**Caching & speed (senior detail):** Gradle build cache + configuration cache, dependency caching on
the agent, parallel modules — keep PR feedback under ~10–15 min. This is where a multi-module
architecture pays off (only changed modules rebuild). KSP over KAPT also speeds annotation processing.

**Follow-ups**
- *How do you introduce CI to a team that releases manually, without disrupting it?* — Start
  small and prove value: first just **PR gating with lint + unit tests** (cheap, immediate quality
  win), get the team used to green-required-to-merge, then layer in the signed-build + distribution
  stages once trust is there. Incremental, like any migration.
- *Signing keys location?* — Jenkins Credentials (keystore as a secret file + passwords as secret
  text), injected at build time via `withCredentials`. Never committed.
- *Keep CI fast?* — Cache Gradle/deps, unit tests on PR and the expensive instrumented suite on
  merge/nightly, parallelize modules, fail fast on lint, Gradle Managed Devices for emulators.
- *Crashes spiked after a release — what do you do?* — Halt the staged rollout immediately, flip the
  feature **kill switch** (Remote Config) if it's one feature, triage Crashlytics with the mapping
  file, hotfix or roll back, post-mortem + add a regression test.
- *How do testers get builds?* — Firebase App Distribution / Play internal track (or an internal
  portal), ideally automated from the CD job so QA always has the latest green build.
- *Why pipeline-as-code (`Jenkinsfile`) over clicking in the Jenkins UI?* — Versioned with the code,
  reviewable in PRs, reproducible, and survives a Jenkins rebuild. Same reason we keep Gradle config in
  the repo.

### Q2. "Why put Fastlane on top of GitHub Actions? What does each tool do?"

**🔑** "Actions decides **when** to run, Fastlane decides **what** runs, and Gradle does the
build. The pipeline lives in lanes in the repo, so `bundle exec fastlane test` behaves the same on my
laptop and on the runner, and moving CI vendors only means rewriting the thin trigger."

**The layers:**
```
push / PR
  → GitHub Actions          when: clean Ubuntu runner, triggered by the event
     → setup-java 21, setup-gradle, setup-ruby ('3.3' = latest 3.3.x, installs from Gemfile.lock)
       → bundle exec fastlane test     what: a named lane, checked into the repo
          → ./gradlew lintDebug testDebugUnitTest     how: the actual build
```
- **rbenv + `.ruby-version`:** pins Ruby locally. Use 3.3; Ruby 3.4 moved some gems Fastlane needs out
  of the default set. On CI, pin the series (`ruby-version: '3.3'`), not the exact patch.
- **Bundler + `Gemfile.lock`:** pins Fastlane and all its dependencies, which is why it's always
  `bundle exec fastlane`. Add the CI platform with `bundle lock --add-platform x86_64-linux`.
- **Fastlane (`Fastfile`, `Appfile`):** lanes such as `test`, `beta`, `internal`.
- **Firebase App Distribution** for testers, **Firebase Test Lab** for instrumented tests on real
  devices (1–2 devices on PRs, the full matrix nightly).

**Benefits:**
1. **Same command locally and in CI**, so you can reproduce a red build without touching YAML.
2. **Vendor-neutral:** the lanes move unchanged to Bitrise, GitLab or Jenkins.
3. **Release steps are one-liners:** a `beta` lane is `test` → bump `versionCode` →
   `gradle(task: "bundle", build_type: "Release")` → `firebase_app_distribution`. Play upload is the
   built-in `upload_to_play_store`.
4. **Secrets in one place:** keystore and service-account JSONs come from CI secrets as env vars, are
   used only in the release lanes, and never go into git or the APK.
5. **Plugins:** Firebase, Slack, Test Lab, version bumping.

**Costs:** a Ruby toolchain to maintain, and when it fails you read Fastlane output wrapped around
Gradle output. With only a `test` lane it adds little over plain Gradle; it pays off once there are
several lanes, environments or platforms.

**📂 In our code (TMDB app, `~/AndroidStudioProjects/NEW`):**
- `.github/workflows/android.yml`: one `test` job on PR / push to `main` / manual dispatch.
  `concurrency` cancels superseded runs, `permissions: contents: read`, 30-min timeout, JDK 21
  (Robolectric `sdk=35` needs it), Gradle + Robolectric jar caching, `TMDB_API_KEY` written to
  `keys.properties` from a secret via `env:`, reports uploaded as an artifact even on failure.
- `fastlane/Fastfile`: lanes `test` (lint + unit tests, `--continue`), `test_pos`, `build_debug`.
  `bundle exec fastlane test` → 275 tests, 0 failures, lint clean.
- Order of work: plain Gradle CI first, Fastlane on top, signed builds + Firebase last.

```ruby
default_platform(:android)

platform :android do
  lane :test do
    gradle(task: "lintDebug testDebugUnitTest", flags: "--continue --stacktrace")
  end
end
```

**Follow-ups**
- *Why not just Gradle Play Publisher?* For one app with one release lane it's simpler: no Ruby. I'd
  pick Fastlane once there are several lanes or environments, or iOS in the picture.
- *Why `--continue`?* So one module's lint failure doesn't hide test failures in another; you see
  everything in one run.
- *Fork PRs don't get secrets, so what happens?* The key falls back to `""` and the build still
  compiles. No unit test calls the real API.
- *What's the first thing you'd check if CI is red but local is green?* Uncommitted files. CI only
  sees what's in git, so an untracked module builds empty.

### Q3. "Walk me through how you set up CI/CD on the TMDB app, step by step."

**🔑 Run the exact CI command locally first and fix what it finds, then the workflow, then Fastlane on top, then signed builds.**
- Full step log: A6. The 30-second version: A8.
- Three real failures came out of the local run (missing test dependency, two `MissingPermission` lint errors);
  fixed, not baselined.
- The same lane runs on the laptop and the runner, so "green locally, red on CI" is almost always uncommitted files.

### Q4. "What does `org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8` do, and why raise it?"

**🔑** "It sets JVM options for the **Gradle daemon**, the process that runs the build. `-Xmx4g`
caps its heap at 4 GB and `-Dfile.encoding=UTF-8` makes file I/O UTF-8 on every machine. I raised the
heap from 2 GB because CI runs lint and unit tests across every module in one invocation, and lint is
memory-heavy."

- **`-Xmx`:** max heap. Gradle holds the whole configured project model there, plus lint's analysis.
  Too small → `OutOfMemoryError: Java heap space` or a build crawling under constant GC.
- **`-Dfile.encoding=UTF-8`:** sources and resources are read the same way regardless of OS locale, so
  non-ASCII strings and comments don't get garbled. Android Studio adds it to new projects.
- **The Kotlin compile daemon** inherits these args unless `kotlin.daemon.jvmargs` is set.
- **Why 4 GB:** 10+ modules with Compose, Hilt/KSP and Room, and `lintDebug testDebugUnitTest` in one
  run. Safe on GitHub runners and a dev Mac. It was a preventive change; 2 GB is borderline for this
  shape of project.

**Follow-ups**
- *Does this cover unit tests?* No. Test tasks fork their own JVMs; their heap is `maxHeapSize` on the
  `Test` task (default 512 MB). Raise that if Robolectric tests run out of memory.
- *Other speed levers in `gradle.properties`?* `org.gradle.caching=true` (build cache),
  `org.gradle.configuration-cache=true`, `org.gradle.parallel=true`.

### Q5. "Where does the release keystore live, and what if it leaks?"

**🔑** "With **Play App Signing**, the key in CI is only the **upload key**; Google holds the app
signing key. A leaked upload key gets reset through Play Console, not a lost app."

- CI stores the keystore as a base64 secret, decodes it into `$RUNNER_TEMP` (deleted with the runner),
  and passes passwords through `env:`, never as command-line args that land in logs.
- Put release secrets in a **GitHub Environment** (`release`) with required reviewers, so only the
  `main` release job can read them; PR jobs never see them.
- Back the keystore and passwords up outside the repo (password manager / vault).
- *Follow-up — lost upload key?* Generate a new one, export its cert, request an upload-key reset in
  Play Console. Without Play App Signing, a lost key means a new app listing.

### Q6. "How do you version builds coming out of CI?"

**🔑** "`versionCode` must only ever go up, so CI owns it: `github.run_number` (or a commit
count) passed in as `-PversionCode`. `versionName` comes from the git tag."

- Local builds fall back to `1`, so they can never collide with a store build.
- If a second pipeline ever uploads, add an offset per pipeline instead of sharing a counter.
- Fastlane can also read the highest code on a track (`google_play_track_version_codes`) and add 1.

### Q7. "How do you keep the pipeline secure (supply chain)?"

**🔑** "Pin everything, give the token the least access, and never run untrusted code with
secrets."

- Pin third-party actions to a **commit SHA**, not a tag; Dependabot keeps the SHAs current.
- `Gemfile.lock` pins Fastlane and its gems; the Gradle wrapper is validated
  (`gradle/actions/wrapper-validation`); Gradle dependency verification for stricter setups.
- `permissions: contents: read` by default, widened per job only when needed.
- Never use `pull_request_target` to build fork code: it runs with the base repo's secrets.

### Q8. "CI has grown to 25 minutes. How do you bring it down?"

**🔑** "Measure first, then cut work: cache, skip what didn't change, and split what's left."

- **Measure:** Gradle build scans / `--profile` show where the time goes (configuration, lint, a slow
  test module).
- **Cache:** configuration cache, Gradle build cache (remote cache shared with devs), Robolectric jars.
- **Do less:** test only affected modules (module dependency graph or path filters inside the job's
  `if:`); run lint on the changed variant only.
- **Split:** parallel jobs or a matrix (lint / unit tests / assemble), test sharding.
- **Move slow work out of the PR path:** instrumented tests nightly or on merge.

### Q9. "How do you handle flaky tests in CI?"

**🔑** "A flaky test erodes trust in the whole pipeline, so it gets quarantined and fixed, not
retried forever."

- Track flake rate from the JUnit reports; a test that fails and passes on the same commit is flaky.
- Quarantine it (separate non-required job or `@Ignore` + ticket), fix the root cause (shared state,
  real time, unclosed WorkManager DB, missing `MainDispatcherRule`).
- Retries only for genuinely non-deterministic suites (device tests on Test Lab), never as the default.

### Q10. "A release-only crash: debug works, the R8 build crashes. How does CI catch that?"

**🔑** "Build and smoke-test the **minified** variant in CI, not just debug."

- `assembleRelease` (or a `benchmark`/`staging` build type with R8 on) runs on every merge to `main`.
- Missing keep rules for reflection users (kotlinx.serialization, Retrofit, Hilt) are the usual cause.
- Upload `mapping.txt` to Crashlytics from the same lane so release stack traces are readable.

### Q11. "How do you stop a bad build from reaching every user?"

**🔑** "Promotion ladder plus staged rollout plus a halt rule: internal → closed → production at
a small percentage, then widen while crash-free stays green."

- Fastlane: `upload_to_play_store(track: "production", rollout: "0.05")`, then promote / raise the
  rollout in later runs.
- Production promotion stays **human-approved** (GitHub Environment reviewers).
- Halt on Crashlytics / Play Vitals regression; flip a Remote Config kill switch if it's one feature.

### Q12. "Why Fastlane instead of marketplace actions (e.g. a Firebase Distribution action)?"

**🔑** "Portability and local reproducibility: the lane runs the same on my laptop, on GitHub
Actions, or on Jenkins, and the YAML stays a thin trigger."

- Marketplace actions tie the release logic to one CI vendor and can't be run locally.
- Fastlane also covers iOS with the same lane names if the app goes cross-platform.
- The cost is a Ruby toolchain to maintain (pinned Ruby series on CI, `Gemfile.lock`).

### Q13. "Who is allowed to ship a release?"

**🔑** "Separation of duties: anyone can merge a green, reviewed PR; only approvers can let the
release job touch production."

- Branch protection on `main`: PR required, `test` check required, no force pushes.
- Release job bound to a protected Environment with required reviewers; every release is a tagged,
  audited run.

### Q14. "How do dependency updates stay safe?"

**🔑** "Dependabot / Renovate opens the PRs, CI is the gate."

- Group related updates (Compose BOM, AGP + Kotlin) so they're tested together.
- Patch updates can auto-merge when green; major updates get a human review and changelog read.

### Q15. "What does your CI catch today, and what would you add next?"

**🔑 Compile + Android Lint errors + every unit test gate the PR. Next: detekt for code smells, Kover for coverage, a signed `beta` build.**
- Lint covers Android-specific bugs (missing permissions, API levels, leaks, accessibility). It isn't a Kotlin
  style or complexity checker; that's **detekt** (smells, complexity) and **ktlint** (formatting).
- Coverage: Kover with a floor on the module that carries the business logic, not a repo-wide number.
- Instrumented tests go nightly on Test Lab, not on every PR.
- Order matters: each new gate starts as a warning, gets cleaned up, then becomes required, so the team never
  sees a wall of red on day one.

### Related
- Play Store publishing: `APPSTORE_DEPLOYMENT_PROCESS.md`, `01-STUDY.md` §13
- Testing that CI runs: `UNIT_TESTING_CHEATSHEET.md`
- Agent pipeline that writes and reviews the code CI checks: `AI_ASSISTED_DEVELOPMENT_FAQ.md`
