# Work log

Append-only. One entry per `/dev-cycle` task, newest at the bottom. Format: `.claude/workflow/templates/log-entry.md`.

## 2026-11-04 — Set up Developer / Reviewer / QA workflow
- **Branch:** feature/movie-reviews
- **Summary:** Added three subagent definitions, prompt templates, the `/dev-cycle` skill, and `CLAUDE.md` so the workflow loads in every session.
- **Files:** `CLAUDE.md`, `.claude/agents/*.md`, `.claude/workflow/**`, `.claude/skills/dev-cycle/SKILL.md`, `docs/ai-workflow/*`
- **Review:** n/a (config only)
- **QA:** n/a
- **Follow-ups:** run a first real task through `/dev-cycle`; compare token cost vs single-agent (TODO.md §1).

## 2026-11-05 — Add Movie Reviews screen
- **Branch:** feature/movie-reviews
- **Summary:** New `:feature:tabs:tmdb:reviews` module (TMDB `3/movie/{id}/reviews`, page 1, network-only) with data/domain/presentation split like toprated. "Reviews" button on the details screen opens `reviews/{mediaId}`; screen shows Loading / list / Empty / Error + Retry.
- **Files:** `settings.gradle.kts`, `app/build.gradle.kts`, `app/.../MainActivity.kt`, `app/.../detailsScreen/MediaDetailScreen.kt`, `feature/tabs/tmdb/reviews/**` (build file, manifest, `data/`, `domain/`, `di/ReviewsModule.kt`, `presentation/`, `src/test/**`)
- **Review:** APPROVE (0 loops) — 3 minors left open: route arg parsed via `Integer.valueOf` (crash on bad id, same as details), double-tap "Reviews" stacks two entries, rating `format` uses device locale.
- **QA:** PASS — 30 tests (mapper 6, repo 8, use case 2, ViewModel 14); `./gradlew lintDebug testDebugUnitTest --continue` → 275 tests, 0 failed, lint clean.
- **Follow-ups:** fix the 3 review minors; Compose UI/nav tests for the screen; offline cache + paging if wanted. Agent cost: dev ~61k tokens/2.6 min, review ~25k/0.6 min, QA ~43k/2.4 min.

## 2026-11-05 — Fix Movie Reviews review minors
- **Branch:** feature/movie-reviews
- **Summary:** Reviews route arg is now `NavType.IntType` read via `getInt` (pop back if missing); Reviews navigation uses `launchSingleTop = true`; rating formatted with `Locale.ROOT` ("8.0/10" on de/fr).
- **Files:** `app/src/main/java/com/example/entertainment/MainActivity.kt`, `feature/tabs/tmdb/reviews/src/main/java/com/example/reviews/presentation/MovieReviewsScreen.kt`
- **Review:** APPROVE (0 loops), Sensitive: none — Developer's claim that a non-Int id "won't match, so can't crash" is wrong: `navigate(String)` throws when no route matches. Only unreachable today because `ROUTE_SCREEN2` already crashes on a non-Int id via `Integer.valueOf`. The `containsKey` pop-back branch is unreachable (harmless).
- **QA:** PASS — no tests added (changes are inline in Compose/NavHost; no UI test infra); `./gradlew lintDebug testDebugUnitTest --continue` → 275 tests, 0 failed, lint clean.
- **Follow-ups:** make `ROUTE_SCREEN2` parse with `toIntOrNull()` (or `IntType`) and pass the Int to details + reviews; manual device checks: de/fr locale rating, double-tap Reviews → single back, push → details → Reviews → back. Agent cost: dev ~14k tokens/26 s, reviewer ~12k/20 s, QA ~13k/28 s.

## 2026-11-05 — Fix details screen id crash
- **Branch:** feature/movie-reviews
- **Summary:** `ROUTE_SCREEN2` now parses `mediaId` once with `toIntOrNull()`; null → pop back once, render nothing. The parsed Int feeds both `MediaDetailScreen` and the reviews route, so a non-numeric id can no longer crash details or make the reviews `navigate()` throw. Closes the follow-up from "Fix Movie Reviews review minors".
- **Files:** `app/src/main/java/com/example/entertainment/MainActivity.kt`
- **Review:** APPROVE (0 loops, sonnet), Sensitive: none — 2 minors, no change needed: theoretical double pop if user hits back in the same frame; `MediaDetailScreen`'s `LaunchedEffect(Unit)` is fine since the entry's id is fixed.
- **QA:** PASS (sonnet) — no tests added (inline NavHost, no UI test infra); `./gradlew lintDebug testDebugUnitTest --continue` → 275 tests, 0 failed, lint clean (counts confirmed by orchestrator; QA didn't capture them).
- **Follow-ups:** manual checks: `screen2/abc` → back to main, details → Reviews → back, double-tap Reviews. Extract route-arg parsing into a pure function if nav logic needs unit coverage. Agent cost: dev ~12k tokens/29 s, reviewer ~11k/20 s, QA ~9k/15 s.

## 2026-11-05 — CI/CD Phase 2: Fastlane setup (files only)
- **Branch:** feature/movie-reviews
- **Summary:** Added Bundler + Fastlane config (`test`, `test_pos`, `build_debug` lanes). CI now runs `bundle exec fastlane test` via `ruby/setup-ruby`. Nothing has run locally because the Mac has no Homebrew/rbenv, only system Ruby 2.6.
- **Files:** `.ruby-version`, `Gemfile`, `fastlane/Appfile`, `fastlane/Fastfile`, `.gitignore`, `.github/workflows/android.yml`, `CICD checklist.md`
- **Review:** n/a (config only) — YAML parses, `ruby -c` passes on `Fastfile`/`Gemfile`
- **QA:** not run — needs Ruby 3.3.6 locally
- **Follow-ups:** user installs Homebrew → rbenv → Ruby 3.3.6; `bundle install` + `bundle lock --add-platform x86_64-linux`; `bundle exec fastlane test`; commit `Gemfile.lock` before pushing.

## 2026-11-05 — CI/CD Phase 2: Ruby toolchain + Fastlane verified locally
- **Branch:** feature/movie-reviews
- **Summary:** Installed rbenv/ruby-build and Ruby 3.3.6 (the user had installed Homebrew), ran `bundle install` (fastlane 2.241.2) and added the `x86_64-linux` lockfile platform for CI. `bundle exec fastlane test` passes.
- **Files:** `Gemfile.lock` (new), `~/.zshrc` (rbenv init, outside repo), `CICD checklist.md`
- **Review:** n/a (toolchain/config)
- **QA:** PASS — `bundle exec fastlane test` → 275 tests, 0 failed, lint clean
- **Follow-ups:** commit Fastlane files + lockfile, push, confirm green on the GitHub runner; Phase 3 (signing + Firebase App Distribution).

## 2026-11-06 — Unit tests: test-data builders + per-class builders
- **Branch:** feature/movie-reviews
- **Summary:** Moved every mock and object construction out of the test classes. Test data now comes from `testdata/*TestData.kt` builders with named, defaulted params; each class under test has a `<Class>Builder.kt` that owns its mocks/fakes with `withX()` setup and `build()`. Test classes are arrange/act/assert only. Behaviour unchanged.
- **Files:** `app` (MovieTestData, HomeViewModel/MediaDetailsViewModel/TrendingUseCase builders), `toprated` (TopRatedTestData, repo + use-case builders), `popular` (PopularTestData, repo builder), `reviews` (ReviewsTestData, repo/use-case/ViewModel builders), `core/session` (FakeTmdb, SessionTestDoubles, GuestSessionApiBuilder), `pos` (PosTestData, PosApiTestData, PosEntityTestData, FakeBarcodeScanner, PosRepositoryScenarios, MockPosHttpClient, TestWorkManager, 8 builders). Convention added to `qa.md` and `CLAUDE.md`.
- **Review:** n/a (done directly, not via /dev-cycle)
- **QA:** PASS — `./gradlew lintDebug testDebugUnitTest --continue` → 275 tests, 0 failed, lint clean (same count as before the refactor)
- **Follow-ups:** `MainDispatcherRule` is still copied in app/pos/reviews (a shared test-fixtures module would remove that); `StorageHealthMonitorTest` and `SimulatedBarcodeScannerTest` left as-is (no-arg / two real objects, a builder adds nothing).

## 2026-11-08 — AI Take on the Reviews screen (cloud, Firebase AI Logic)
- **Branch:** feature/ai-take (off feature/movie-reviews)
- **Summary:** New `:core:ai` module with an `AiTextGenerator` interface (streams `Flow<String>`) and a Firebase AI Logic implementation (`gemini-3.8-flash`, Gemini Developer API). Reviews screen gets an "AI Take" card: the user taps to summarize, the summary streams in, then shows viewers loved/disliked. Reviews are ranked and trimmed to a char budget, wrapped in `<review>` tags with tag-break neutralizing, and parsed from a labelled reply that tolerates partial text. Only one feature (the reviews endpoint) on purpose; on-device, routing, Ask Entertain, Watchlist pitch and Prompt Lab are left for the user to build.
- **Files:** `settings.gradle.kts`, `gradle/libs.versions.toml`, `core/ai/**` (new), `feature/tabs/tmdb/reviews/build.gradle.kts`, `reviews/.../domain/aitake/*` (AiTake, ReviewTrimmer, AiTakePromptBuilder, AiTakeParser, GetAiTakeUseCase), `reviews/.../presentation/{MovieReviewsViewModel,MovieReviewsScreen,AiTakeCard}.kt`, tests under `reviews/src/test/.../domain/aitake/` + `MovieReviewsViewModelAiTakeTest.kt`, `testdata/AiTakeTestData.kt`
- **Review:** n/a (done directly, not via /dev-cycle)
- **QA:** PASS — 30 new tests (trimmer, prompt builder, parser, use case, VM states) with a `FakeAiTextGenerator`; `./gradlew assembleDebug lintDebug testDebugUnitTest --continue` → 305 tests, 0 failed, lint clean
- **Follow-ups:** user enables Firebase AI Logic (Gemini Developer API) in the console, then checks on a device/emulator; App Check (Play Integrity + debug provider) before sharing a build; a half-streamed label (e.g. "LOV") can flash at the end of the summary for one chunk; BoM 34 bump needs `firebase-common-ktx` removed from app/core/presentation; model name to Remote Config.

## 2026-11-12 — Details screen reads the cache of the tapped section
- **Branch:** feature/ai-take
- **Summary:** The user added `MediaSource` to `MediaResults` and narrowed the tap callback to `(id, source)`. Claude finished the wiring: the details route is now `screen2/{mediaId}?source={source}`, where `source` is optional so the id-only push deep link still works. Ids parse with `toIntOrNull` and pop back if bad (on details and reviews). The source parses with `entries.find`. `MediaDetailsViewModel.loadCachedData(id, source)` picks the cache with an exhaustive `when`, and a null source tries every cache. A single `MediaItem.toMediaResults` mapper replaces the Popular-only one.
- **Files:** `app/.../MainActivity.kt`, `app/.../detailsScreen/{MediaDetailScreen,MediaDetailsViewModel}.kt`
- **Review:** n/a (done directly, not via /dev-cycle)
- **QA:** `:app:compileDebugKotlin` passes. Unit tests don't compile yet: the test builder and data are still being updated for `MediaSource` and the new use-case params.
- **Follow-ups:** move id/source into `SavedStateHandle` and load in `init`; remove the `Log.d("POPULAR_ID")` in `OfflineFirstCache`; unused `MediaStore`/`MediaResults`/`PopularMovieEntity` imports; `HomeScreenContent.kt` sits in the default package.

## 2026-11-17 — CI/CD setup steps added to interview prep
- **Branch:** feature/ai-take (no code changes in this repo)
- **Summary:** Added a "Walk me through how you set up CI/CD on the TMDB app, step by step" Q to `01-STUDY.md` §12. It covers the 12 steps across Phase 1 (Gradle CI) and Phase 2 (Fastlane), the 3 local failures and their fixes, Phase 3 as planned work, pitfalls and follow-ups. Source is `CICD checklist.md`, checked against the real `android.yml` / `Fastfile` / `Gemfile`. Added a 3-line brief pointing to it in `1_PRE_INTERVIEW_LOOKUP.md` §11.2.
- **Files:** `ii-mobile-android/inter-prep-android-dev/01-STUDY.md`, `ii-mobile-android/inter-prep-android-dev/1_PRE_INTERVIEW_LOOKUP.md`
- **Review:** n/a (docs only)
- **QA:** n/a
- **Follow-ups:** once CI has actually run on a GitHub runner, update the "Status" line in Step 12.

## 2026-11-17 — Biometric login gate (:feature:auth)
- **Branch:** feature/ai-take
- **Summary:** New `:feature:auth` module that locks the whole app behind a credential-free login screen. Tapping "Log in" checks `BiometricManager.canAuthenticate`, then shows `BiometricPrompt` (BIOMETRIC_STRONG, plus a PIN/pattern fallback on API 30+) with a `CryptoObject` from an auth-gated AES-GCM Keystore key. The first login encrypts a dummy session token (ENROLL). Later logins decrypt it (UNLOCK). A biometric change invalidates the key, which wipes the session and re-enrolls. The in-memory `AppLock` singleton gates `MainActivity` (now a `FragmentActivity`) outside the NavHost, so the app locks again on every cold start, including after process death. The notification permission request and push deep link now wait until unlock.
- **Files:** `settings.gradle.kts`, `gradle/libs.versions.toml` (biometric 1.1.0, fragment 1.8.8), `app/build.gradle.kts`, `app/.../MainActivity.kt`, `feature/auth/**` (new: domain `AppLock`/`BiometricSessionManager`/`CipherProvider`/`EncryptedTokenStore`/`BiometricAvailability`; data `KeystoreCipherProvider`/`SharedPrefsTokenStore`/`AndroidBiometricCapabilityChecker`/`BiometricPolicy`; `di/AuthModule`; presentation `LoginScreen`/`LoginViewModel`/`BiometricPromptLauncher`/`BiometricPromptResult`), tests under `feature/auth/src/test/` (fakes, `testdata/AuthTestData.kt`, 2 builders, 2 test classes)
- **Review:** n/a (done directly, not via /dev-cycle). User chose scope/authenticators/CryptoObject/re-lock up front (auth is a sensitive area).
- **QA:** PASS for auth: 18 new tests (6 session manager with real JVM AES-GCM, 12 ViewModel), `:feature:auth:lintDebug` clean, `:app:assembleDebug` passes. The full `testDebugUnitTest` run still fails at `:app:compileDebugUnitTestKotlin` because of the existing `MediaSource` test-builder gap from 2026-11-12, which this change doesn't touch.
- **Follow-ups:** verify on an emulator (enroll a fingerprint in Settings, then Extended controls → Fingerprint). On API 24–27 the androidx fingerprint dialog needs an AppCompat theme and the app theme is `android:Theme.Material`, so it is untested there. Exclude `auth_session` prefs from backup (a restored ciphertext can't decrypt; it falls back to reset). Optional re-lock-on-background with a timeout. Keystore work runs on the main thread.

## 2026-11-18 — CI fix: Ruby version on the GitHub runner
- **Branch:** feature/ai-take (working tree; needs to land on the PR branch)
- **Summary:** First PR run failed at `ruby/setup-ruby@v1`: `Unavailable version 3.3.6 for ruby on ubuntu-26.04` (newer runner images only ship the latest patch per series). Workflow now passes `ruby-version: '3.3'` instead of reading `.ruby-version`; local stays on 3.3.6.
- **Files:** `.github/workflows/android.yml`, `CICD checklist.md`
- **Review:** n/a (one-line config)
- **QA:** not run locally; verify on the PR re-run
- **Follow-ups:** commit + push to the PR branch and confirm the `test` check goes green.

## 2026-11-21 — Biometric login becomes opt-in (offer screen, enrollment round trip, Profile toggle)
- **Branch:** feature/ai-take
- **Summary:** Reworked the 11-17 gate so it works the way most apps do. Biometrics is now an optional shortcut, not the only way in. Login is a dummy "Continue" sign-in (`SignInService`, standing in for a password/OTP login). After sign-in, a one-time "Log in faster next time" offer shows Enable / Not now. If no biometric is enrolled, it shows **Set up** instead, which opens the system enrollment wizard (`ACTION_BIOMETRIC_ENROLL`, or `ACTION_FINGERPRINT_ENROLL` on API 28–29) through an activity-result launcher. On return the app checks again and goes straight to the enable prompt. Enabling encrypts the *signed-in* token with the Keystore key. Once enabled, a cold start shows the unlock prompt automatically, with "Sign in another way" as the fallback. A changed biometric (key invalidated) turns the feature off and brings the offer back. Profile has a "Biometric login" switch: off deletes the key and token and stops the offer; on runs the same enable/enroll flow. Availability now checks `BIOMETRIC_STRONG` alone, so a PIN-only device counts as "not enrolled". The prompt still allows a PIN fallback on API 30+.
- **Files:** `feature/auth/**` (domain: `BiometricSessionManager` split into enable/unlock/disable, `BiometricOfferStore`, `SignInService`; data: `SharedPrefsBiometricOfferStore`, `DemoSignInService`, `BiometricPolicy`; presentation: `LoginViewModel`/`LoginScreen` (two steps), `BiometricSettingViewModel`/`BiometricLoginSetting`, `BiometricHost` (prompt effect + enrollment launcher), `AuthNotice`, `PromptRequest`; strings), `feature/tabs/profile/build.gradle.kts`, `ProfileScreen.kt`, tests under `feature/auth/src/test/`
- **Review:** n/a (done directly). Flow, auto-prompt and Profile toggle confirmed by the user up front (auth = sensitive).
- **QA:** PASS for auth: 35 tests (9 session manager, 20 login VM, 6 setting VM), `:feature:auth:lintDebug` clean, `:app:assembleDebug` passes. The full `testDebugUnitTest` run is still blocked by the existing `:app` `MediaSource` test gap.
- **Follow-ups:** "Sign in another way" while biometrics is on issues a new token but leaves the old encrypted one in place (a real app would re-wrap the refreshed token). Exclude `auth_session` from backup. Check the enrollment round trip on an emulator and a real device. Note the API 24–27 AppCompat-theme caveat from 11-17.

## 2026-11-21 — Biometric screens redesigned + interview prep doc
- **Branch:** feature/ai-take
- **Summary:** Restyled the auth screens after user feedback ("no icon", plain palette, poor dark theme). Followed the ii-mobile `layout_biometric_auth_bottom_sheet.xml` pattern: the offer is now a `ModalBottomSheet` with an 80dp fingerprint icon badge, three benefit rows, a fingerprint-icon primary button, Not now and a consent disclaimer. The sheet can't be dismissed while the system prompt is up, and swipe-dismiss = Not now. The sign-in screen has a `primaryContainer → surface` gradient, a lock badge, bottom-anchored actions and an error-container notice banner. The Profile row gets a fingerprint badge. Everything uses colour-scheme roles, so light, dark and dynamic colour all work. Material fingerprint/lock/check vectors added to the module. Light/dark `@Preview`s added. Wrote `BIOMETRIC_AUTH_FAQ.md` (cheat sheet, Part A build story, Part B Q1–Q17) in the ii-mobile prep folder, plus a §5.15 brief, a BIO pointer key and a §14 "what's real" row in `1_PRE_INTERVIEW_LOOKUP.md` and a README index entry.
- **Files:** `feature/auth/src/main/res/drawable/{ic_fingerprint,ic_lock,ic_check_circle}.xml`, `values/strings.xml`, `presentation/{AuthComponents,LoginScreen,BiometricLoginSetting}.kt`; `ii-mobile-android/inter-prep-android-dev/{BIOMETRIC_AUTH_FAQ,1_PRE_INTERVIEW_LOOKUP,README}.md`
- **Review:** n/a (UI + docs; no logic changes)
- **QA:** PASS — `:feature:auth` 35 tests, lint clean, `:app:assembleDebug` passes. Not seen on a device (no emulator attached, no screenshot tooling). Check the previews in Android Studio.
- **Follow-ups:** look at it on an emulator in light and dark; consider Roborazzi screenshot tests for the auth screens.

## 2026-11-21 — Biometric prep doc copied into this repo
- **Branch:** feature/ai-take
- **Summary:** User asked for the doc to live in this project as well as ii-mobile. Copied `BIOMETRIC_AUTH_FAQ.md` (same AUTH_LOGIN_FAQ-style format: cheat sheet, Part A build story, Part B Q1–Q17) to `docs/`, with repo-relative links to the code, DECISIONS and WORKLOG. The ii-mobile copy points back here.
- **Files:** `docs/BIOMETRIC_AUTH_FAQ.md`, `ii-mobile-android/inter-prep-android-dev/BIOMETRIC_AUTH_FAQ.md`
- **Review / QA:** n/a (docs only)
- **Follow-ups:** edit both copies together.

## 2026-11-21 — Biometric doc: Keystore / OS internals
- **Branch:** feature/ai-take
- **Summary:** Added A3b to both copies of `BIOMETRIC_AUTH_FAQ.md`: the app only holds an alias. The key is generated in KeyMint (TEE/StrongBox) via the AndroidKeyStore provider → binder → keystore2, and stored as an encrypted blob per app UID. Every Cipher call is a KeyMint operation with a challenge. A biometric or PIN match makes the TEE (fingerprint TA / Gatekeeper) issue an HMAC-signed HardwareAuthToken bound to that challenge, which KeyMint verifies before doFinal. A new enrollment changes the biometric SID, which is what invalidates the key. Added a cheat-sheet row, Q18 (what happens under authenticate) and Q19 (own secrets / API keys in the Keystore). Updated the PRE §5.15 brief and the README row.
- **Files:** `docs/BIOMETRIC_AUTH_FAQ.md`, `ii-mobile-android/inter-prep-android-dev/{BIOMETRIC_AUTH_FAQ,1_PRE_INTERVIEW_LOOKUP,README}.md`
- **Review / QA:** n/a (docs only)
- **Follow-ups:** none

## 2026-11-21 — Biometric offer shown on every sign-in
- **Branch:** feature/ai-take
- **Summary:** At the user's request, the "Log in faster next time" offer now appears on every sign-in while biometric login is off. Not now only skips it that time. Removed `BiometricOfferStore` and its SharedPrefs implementation, DI binding and fake, because nothing reads the flag any more. The Profile switch's "off" no longer suppresses the offer. Once biometrics is on, the cold-start prompt is unchanged (shown every launch).
- **Files:** `feature/auth/.../domain/EncryptedTokenStore.kt`, `di/AuthModule.kt`, `presentation/{LoginViewModel,BiometricSettingViewModel}.kt`, deleted `data/SharedPrefsBiometricOfferStore.kt` + `test/.../fakes/InMemoryOfferStore.kt`, test builders + 3 tests reworded/replaced; both copies of `BIOMETRIC_AUTH_FAQ.md`, PRE §5.15
- **Review:** n/a (done directly; user-requested auth behaviour change)
- **QA:** PASS — `:feature:auth` 35 tests, lint clean, `:app:assembleDebug` passes
- **Follow-ups:** an old `auth_settings` prefs file may linger on devices that ran the previous build (harmless).

## 2026-11-21 — CI/CD write-up: docs/CICD_AND_FASTLANE_FAQ.md
- **Branch:** feature/ai-take
- **Summary:** New `docs/CICD_AND_FASTLANE_FAQ.md` in the BIOMETRIC_AUTH_FAQ format (cheat sheet, Part A how it's built, Part B Q1–Q15), with a synced copy in the ii-mobile prep folder. Part A2 lists what CI gates today (compile, Lint errors, unit tests) and the gaps (detekt/ktlint, coverage, APK, instrumented, release). Phases 1–2 marked green on GitHub per the user. `CICD checklist.md` ticked.
- **Files:** `docs/CICD_AND_FASTLANE_FAQ.md` (new), `CICD checklist.md`, `docs/ai-workflow/{WORKLOG,DECISIONS}.md`
- **Review:** n/a (docs)
- **QA:** n/a (docs)
- **Follow-ups:** Phase 3 signed builds (needs user sign-off on keystore/signing/secrets); optional detekt + Kover gates.

## 2026-11-22 — CI/CD Phase 3: signed builds → Firebase App Distribution (code)
- **Branch:** feature/ai-take
- **Summary:** Release signingConfig from env vars (skipped when absent), `versionCode` from `-PversionCode`, Firebase App Distribution Fastlane plugin, `beta` lane, `beta` job (push to `main`, `environment: release`, needs `test`). The user creates the keystore and the secrets.
- **Files:** `app/build.gradle.kts`, `fastlane/{Fastfile,Pluginfile}`, `Gemfile.lock`, `.github/workflows/android.yml`, `CICD checklist.md`, `docs/CICD_AND_FASTLANE_FAQ.md` (+ ii-mobile copy)
- **Review:** n/a (done directly)
- **QA:** `assembleRelease` unsigned + signed with a throwaway keystore (`apksigner` OK), versionCode override confirmed, `fastlane lanes` lists `beta`, YAML parses. The full unit-test run fails on the unrelated in-progress `MediaSource` test changes.
- **Follow-ups:** user: keystore + 7 secrets + Firebase `qa` group; then merge to main and check the email. R8 + keep rules next.

## 2026-11-25 — Agent rules: architecture, comments, context hygiene
- **Branch:** feature/ai-take
- **Summary:** `developer.md` gets an "Architecture rules" section (modules and allowed feature edges, data/domain/presentation direction, repo interface/impl + `@Binds`, use cases, `Result<T, TRPError>`, MVVM state/events, stateless `…Content`, Hilt scoping, injectable dispatchers, Room as the single source of truth) and a "Comments" section (`/* */`, plain English, no restating). `reviewer.md` checks both, with architecture findings sized minor/major by the cost of the broken rule. `qa.md` points tests at the same comment rules. `workflow.md` + `CLAUDE.md`: the orchestrator suggests `/clear` between unrelated tasks and `/compact` mid-task.
- **Files:** `.claude/agents/{developer,reviewer,qa}.md`, `.claude/workflow/workflow.md`, `CLAUDE.md`
- **Review:** n/a (config)
- **QA:** n/a (config)
- **Follow-ups:** next `/dev-cycle` run is the first real test of the new reviewer checks.

## 2026-11-25 — developer.md: Compose, coroutines and test-run rules
- **Branch:** feature/ai-take
- **Summary:** Adapted a user-supplied proposal to match the codebase. Added: `stateIn(WhileSubscribed(5_000))`, immutable `UiState`, `Screen`/`Content` split with a `modifier` param, lazy-list keys, `derivedStateOf` / deferred reads, edge-to-edge, theme tokens, `contentDescription`, `testTag`, Loading/Success/Error previews, type-safe routes for new graphs only, `@IoDispatcher` (replaces "default to Dispatchers.IO"), `supervisorScope` only for throwing parallel calls, and a module `testDebugUnitTest` run when domain/data/ViewModel code changes. Dropped the "9.5/10" framing and blanket `@Immutable`. Matching checks added to `reviewer.md`.
- **Files:** `.claude/agents/{developer,reviewer}.md`
- **Review:** n/a (config)
- **QA:** n/a (config)
- **Follow-ups:** `:app` unit tests currently don't compile (in-progress `MediaSource` change), so a developer run touching `:app` will report a test failure until that's fixed.

## 2026-11-25 — reviewer.md rewrite
- **Branch:** feature/ai-take
- **Summary:** Merged a user-supplied reviewer prompt with the existing one. Kept from the proposal: `git diff HEAD` (catches staged changes), `git status --short` for new files, a separate Compose section, previews and unhandled error branches. Changed: the review is limited to the Developer's "Files changed" list (the working tree holds unrelated work); the missing-tests check moved to "Notes for QA" because QA writes tests after review; string routes are flagged only in new nav graphs; the report format is kept. `reviewer-task.md` template now carries the file list.
- **Files:** `.claude/agents/reviewer.md`, `.claude/workflow/templates/reviewer-task.md`
- **Review:** n/a (config)
- **QA:** n/a (config)
- **Follow-ups:** none

## 2026-11-25 — qa.md rewrite
- **Branch:** feature/ai-take
- **Summary:** QA now maps every acceptance criterion to a test (or a Gap with a reason), follows a per-layer table (use case / repo impl / ViewModel / mapper / composable), and has coroutine/Flow rules (`MainDispatcherRule`, injected test dispatchers for `@IoDispatcher`, Turbine incl. Loading, collecting `stateIn(WhileSubscribed)` before asserting, virtual time, no sleeps, closing resources). It must never weaken a test, must name the prod change that would fail each key test (without editing prod), and reports failures outside the task as "Pre-existing" without using stash/checkout. Verdicts are defined. Template gains "Modules in scope".
- **Files:** `.claude/agents/qa.md`, `.claude/workflow/templates/qa-task.md`
- **Review:** n/a (config)
- **QA:** n/a (config)
- **Follow-ups:** none

## 2026-11-25 — Reusable android-app-starter template repo
- **Branch:** feature/ai-take (no code changes in this repo; new repo at `~/AndroidStudioProjects/android-app-starter`, `git init` only, nothing committed)
- **Summary:** Pulled the shared parts of this repo's setup into a template for future Play Store apps. Agents keep every coding rule; app-specific bits (module map, allowed feature edges, `Result`/dispatcher names) moved to a per-app `docs/ARCHITECTURE.md`. Added release-safety checks (secrets, logging, new permissions, R8 keep rules) to developer/reviewer. `init.sh` installs it into an Android Studio project, fills `__APP_NAME__`/`__PACKAGE_NAME__`/`__APP_PURPOSE__`, refuses to overwrite and appends `.gitignore`. CI gets an opt-in `internal` job (tag `v*` → Play internal track, draft by default) next to `beta`; Fastlane gets `internal` and `promote_alpha` lanes. `RELEASE_CHECKLIST.md` replaces `Enhancements.md` / `CICD checklist.md`.
- **Files:** `android-app-starter/{README.md,init.sh,gitignore-additions,snippets/app-build-release.gradle.kts,template/**}`
- **Review:** n/a (done directly, not via /dev-cycle)
- **QA:** `init.sh` run on a dummy project under macOS bash 3.2 (25 files, placeholders filled, conflict refusal, bad-package refusal, `.gitignore` dedupe); hook still prompts on `storePassword`; `ruby -c` + YAML parse pass; `bundle exec fastlane lanes` lists all 5 lanes. Not run: the Gradle snippet in a real project, the `internal` job against Play.
- **Follow-ups:** first real app via `init.sh`; push the starter to GitHub if wanted; NEW itself still uses `Enhancements.md` / `CICD checklist.md` and isn't migrated to the template.

## 2026-12-06 — AI Take: generator errors as Result + AiError; commit split
- **Branch:** feature/ai-take
- **Summary:** Finished the half-done switch of `AiTextGenerator.generate` to `Flow<Result<String, AppError>>` (`:core:ai` didn't compile: `Result` resolved to `kotlin.Result`). `FirebaseAiTextGenerator` wraps chunks in `Result.Success` and turns Firebase exceptions into one terminal item: service disabled / API not configured / permission / bad key → `AiError.ServiceDisabled`, quota → `AiError.QuotaExceeded`, prompt/content blocked → `AiError.Blocked`, anything else → `mapExceptionToResult`. `GetAiTakeUseCase` now emits `Result<AiTake, AppError>` and passes errors through; `MovieReviewsViewModel` shows a message per `AiError` and doesn't overwrite it with Done/empty on completion. Uncommitted work split into commits: TRPError→AppError rename, then AI Take; each built in a clean worktree.
- **Files:** `core/ai/.../{AiTextGenerator,FirebaseAiTextGenerator}.kt`, `reviews/.../aitake/GetAiTakeUseCase.kt`, `reviews/.../presentation/MovieReviewsViewModel.kt`, tests: `FakeAiTextGenerator`, `GetAiTakeUseCaseBuilder/Test`, `MovieReviewsViewModelBuilder`, `MovieReviewsViewModelAiTakeTest`
- **Review:** n/a (done directly, not via /dev-cycle)
- **QA:** PASS — `./gradlew assembleDebug testDebugUnitTest :core:ai:lintDebug :feature:tabs:tmdb:reviews:lintDebug` on the commit alone → 307 tests, 0 failed
- **Follow-ups:** thrown exceptions are still caught by the VM's `.catch` (fake still supports throwing); `ResponseStoppedException` (e.g. MAX_TOKENS) falls to the generic message.

## 2026-12-06 — Biometrics moved to a side branch; Favourite tab becomes User Credentials; commits split
- **Branch:** feature/ai-take (biometric snapshot: `wip/biometric-auth`)
- **Summary:** Saved every uncommitted change (incl. `:feature:auth`, `usercredentials/auth`, `docs/BIOMETRIC_AUTH_FAQ.md`) as one snapshot commit on `wip/biometric-auth`, then removed biometrics here: no app lock in `MainActivity` (back to `ComponentActivity`), no Profile toggle, `:feature:auth` module and `biometric`/`fragment` deps gone. The `favourite` module is renamed `usercredentials`; its tab shows the register form + Session Lab without the dummy login. Finished the app tests left mid-way by the MediaSource change. Uncommitted work landed as separate commits: rename, AI Take, agent rules, CI/CD Phase 3, details screen, User Credentials — each built and tested on its own.
- **Files:** `app/.../MainActivity.kt`, `app/build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `feature/tabs/usercredentials/**`, app tests (`MovieTestData`, `MediaDetailsViewModelBuilder/Test`, `HomeViewModelTest`)
- **Review:** n/a (done directly, not via /dev-cycle)
- **QA:** PASS — `./gradlew assembleDebug lintDebug testDebugUnitTest --continue` → 328 tests, 0 failed, lint clean
- **Follow-ups:** the biometric entries above (2026-11-17/21) describe code that now lives only on `wip/biometric-auth`; `HomeScreenContent.kt` still has no `package` line (imported as `import HomeScreenContent`).
