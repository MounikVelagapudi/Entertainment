# Decisions

Append-only. Non-obvious calls only. Format: `.claude/workflow/templates/log-entry.md`.

## 2026-11-04 — Reviewer is read-only and runs in a fresh context
- **Context:** The agent that writes code is a poor reviewer of it; its context is full of its own reasoning.
- **Decision:** Reviewer has no Edit/Write tools and only sees the diff plus the Developer's stated decisions.
- **Alternatives:** single agent self-reviewing; reviewer allowed to fix things directly.
- **Why:** independent judgment, and fixes stay attributable to the Developer step.
- **Task:** Set up Developer / Reviewer / QA workflow

## 2026-11-05 — Reviews: network-only page 1, own module, code-only error text
- **Context:** First feature through `/dev-cycle`; needed to pick module placement, data strategy, and how to surface TMDB errors.
- **Decision:** New `:feature:tabs:tmdb:reviews` module with its own Hilt module; network-only, page 1. API errors show only the HTTP code ("Couldn't load reviews (401)").
- **Alternatives:** put it in `:app/detailsScreen`; offline-first via `OfflineFirstCache`; Paging 3; show the server message.
- **Why:** matches the toprated/popular module pattern and keeps scope small (user chose). TMDB's error JSON doesn't match core's `ErrorResponse`, so the parsed message would be the raw body.
- **Task:** Add Movie Reviews screen

## 2026-11-05 — Details route keeps a String arg, parsed with toIntOrNull
- **Context:** `ROUTE_SCREEN2` crashed on a non-numeric id. The obvious fix is `NavType.IntType`, which the reviews route uses.
- **Decision:** Keep `NavType.StringType` and parse in the destination with `toIntOrNull()`; pop back on null.
- **Alternatives:** `IntType` on screen2 too.
- **Why:** With `IntType`, a non-Int route doesn't match and `navigate(String)` throws at the caller (push path, tab click). A String arg always matches, so bad input is handled in one place instead of at every caller.
- **Task:** Fix details screen id crash

## 2026-11-05 — Fastlane files hand-written, Ruby 3.3, workflow switched early
- **Context:** Phase 2 setup, but the Mac has no Homebrew/rbenv. `fastlane init` is interactive and needs Ruby 3.x.
- **Decision:** Wrote `Appfile`/`Fastfile` by hand, pinned Ruby 3.3.6, and switched CI to `bundle exec fastlane test` before verifying locally.
- **Alternatives:** wait for a local Ruby and run `fastlane init`; Ruby 3.4.
- **Why:** `init` only generates those two files, and a hand-written version stays minimal. On Ruby 3.4, gems that fastlane depends on (e.g. `abbrev`, `mutex_m`) moved out of the default set. The branch isn't pushed, so switching the workflow early is free as long as `Gemfile.lock` is committed before the first push.
- **Task:** CI/CD Phase 2: Fastlane setup (files only)

## 2026-11-06 — Test builders: Kotlin default-arg functions for data, builder classes for the class under test
- **Context:** User asked for all mocking/object creation out of test classes, using the builder pattern where possible.
- **Decision:** Data objects use `aThing(field = ...)` functions with named, defaulted params (Kotlin's idiomatic test-data builder). Classes under test use a `<Class>Builder` with `withX()` methods returning `this` and `build()`, owning the mocks/fakes.
- **Alternatives:** Java-style fluent builder classes for every data object; one shared "fixture" object per module.
- **Why:** Default args give the same readability as a fluent data builder with no boilerplate. SUT builders keep mock wiring in one place, so constructor changes touch one file instead of every test. Tests that check a model's own constructor defaults still call the constructor directly, otherwise they'd test the builder's defaults.
- **Task:** Unit tests: test-data builders + per-class builders

## 2026-11-08 — AI behind an interface in :core:ai, firebase-ai pinned outside the BoM
- **Context:** First LLM feature; on-device (Gemini Nano) and other features will follow. BoM 33.7 doesn't include `firebase-ai`; BoM 34 drops the `-ktx` artifacts three modules still declare.
- **Decision:** `:core:ai` owns the `AiTextGenerator` interface and the Firebase implementation; features only see the interface. `firebase-ai:18.1.0` is pinned directly instead of bumping the BoM. Labelled plain-text reply (SUMMARY/LOVED/DISLIKED) instead of JSON structured output. Generation is user-triggered, never automatic.
- **Alternatives:** generator inside the reviews module; BoM 34 bump now; `responseSchema` JSON; auto-generate on screen open.
- **Why:** a later on-device or routing implementation only changes `AiModule`'s binding. Pinning keeps this change out of unrelated modules. Labelled text can be parsed while it streams, which JSON can't do cleanly; JSON schema is saved for Ask Entertain, where the output drives an API call. A tap per generation keeps quota use predictable.
- **Task:** AI Take on the Reviews screen (cloud, Firebase AI Logic)

## 2026-11-17 — Biometric gate: in-memory AppLock outside the NavHost, CryptoObject-bound token
- **Context:** App must show nothing until biometric login succeeds; user wanted the real-world crypto-backed pattern with a PIN fallback.
- **Decision:** `MainActivity` switches between `LoginScreen` and `EntertainmentApp` on a `@Singleton AppLock` StateFlow. Login is not a nav destination. The prompt carries a `CryptoObject` for a Keystore AES-GCM key (`setUserAuthenticationRequired`, invalidated by new biometric enrollment, auth on every use). Success means the cipher actually decrypted the stored token, not just that the callback fired. Authenticators are `BIOMETRIC_STRONG | DEVICE_CREDENTIAL` on API 30+ and `BIOMETRIC_STRONG` + Cancel below that. Crypto runs synchronously in the ViewModel.
- **Alternatives:** `login` as the NavHost start destination, popped on success; a plain prompt with no CryptoObject; a credential fallback on every API level; injecting a dispatcher for the Keystore calls.
- **Why:** after process death the NavHost restores its back stack and would skip a login destination. An in-memory flag always starts locked. Without a CryptoObject, a hooked callback can fake success. BiometricPrompt doesn't support STRONG|DEVICE_CREDENTIAL (or a credential with crypto) before API 30. A single AES-GCM op on a 36-byte token is cheap, and keeping it synchronous keeps the ViewModel free of coroutines in tests.
- **Task:** Biometric login gate (:feature:auth)

## 2026-11-21 — Biometrics as an opt-in shortcut, not the only gate
- **Context:** The user pointed out that the 11-17 version forced biometrics and sent users to generic Settings. Apps can't enroll a fingerprint themselves. Enrollment always happens in the system wizard.
- **Decision:** Sign in first, then offer biometrics once (Enable / Set up / Not now). "Set up" goes through `ACTION_BIOMETRIC_ENROLL` with an activity-result launcher and re-checks on return. The Keystore cipher encrypts the token the sign-in produced. Key invalidation turns the feature off and re-arms the offer. Turning it off in Profile counts as declining. The offer and enrollment check `BIOMETRIC_STRONG` only, while the prompt keeps the PIN fallback on API 30+.
- **Alternatives:** keep biometrics mandatory; plain `startActivity` to Settings; offer on every sign-in; count a PIN-only device as "available".
- **Why:** this matches how banking and other apps behave: sign-in always works, biometrics only saves a step. Without the result callback, the user has to come back and tap again. Offering on every sign-in nags. Treating a PIN as "biometric login" would show an "Enable fingerprint" offer on devices with no fingerprint.
- **Task:** Biometric login becomes opt-in (offer screen, enrollment round trip, Profile toggle)

## 2026-11-21 — Offer biometric login on every sign-in (supersedes "offer once")
- **Context:** The user wants the enable offer to appear every time they sign in, so it's never missed.
- **Decision:** Offer whenever the device can do biometrics and the feature is off. No "declined" flag is stored.
- **Alternatives:** keep the remembered Not-now flag (common in production); a "Don't ask again" checkbox.
- **Why:** user preference for discoverability over minimal prompting. The doc (Q16) covers both approaches as a product trade-off.
- **Task:** Biometric offer shown on every sign-in

## 2026-11-18 — CI pins the Ruby series, not the patch
- **Context:** First runner run failed: `setup-ruby` couldn't find 3.3.6 on `ubuntu-26.04` (newer images only ship the latest patch per series).
- **Decision:** Workflow passes `ruby-version: '3.3'`; `.ruby-version` stays `3.3.6` for local rbenv. Gems stay pinned by `Gemfile.lock`.
- **Trade-off:** Laptop and runner can differ by a Ruby patch; acceptable since every gem is locked.

## 2026-11-22 — Release signing is optional at configuration time
- **Context:** PR jobs, fork PRs and local builds have no keystore.
- **Decision:** The `release` signingConfig is only created when `KEYSTORE_PATH` points at an existing file; otherwise `assembleRelease` produces an unsigned APK instead of failing configuration.
- **Trade-off:** Gradle alone would quietly build an unsigned APK when the secret is missing, so the `beta` lane checks `KEYSTORE_PATH` first and fails with a clear error.

## 2026-11-25 — Architecture rules live in developer.md only
- **Context:** Developer and Reviewer both need the same rules.
- **Decision:** The full rules are in `developer.md`; `reviewer.md` lists what to look for and points to that section. `CLAUDE.md` only points to them.
- **Trade-off:** The Reviewer reads one extra section per run, but there's a single copy to keep current.
- **Also:** `/clear` and `/compact` are only suggested by the main session. Subagents start fresh on every spawn, and only the user can run those commands.

## 2026-11-25 — Starter template: copy-in repo, not user-level ~/.claude
- **Context:** Planning several Play Store apps with the same coding rules and agent workflow.
- **Decision:** A separate `android-app-starter` repo installed per app by `init.sh`. Shared rules stay in the agents; per-app facts go in `docs/ARCHITECTURE.md`. Release CI jobs are opt-in via repo variables; Play uploads default to `draft`.
- **Alternatives:** user-level `~/.claude/agents` + skills shared live by all projects; copying NEW's `.claude/` and editing by hand.
- **Why:** a shipped app's build and review rules shouldn't change because another app's rules were edited, and each app keeps its own versioned copy. Opt-in jobs mean a fresh repo is green before any release secrets exist; draft status means nothing reaches testers without a click in Play Console.
- **Task:** Reusable android-app-starter template repo

## 2026-12-06 — AI generator reports errors as a Result item, not a throw
- **Decision:** `AiTextGenerator` emits `Result.Success` chunks and ends with a single `Result.Error`/`Failure` on failure; Firebase exceptions map to `AiError` in `:core:ai`.
- **Alternatives:** keep `Flow<String>` and let callers catch Firebase exceptions.
- **Why:** callers stay free of Firebase types and the UI can tell quota / disabled / blocked apart; matches the `Result<T, AppError>` rule used everywhere else.
- **Task:** 2026-12-06 — AI Take: generator errors as Result + AiError; commit split

## 2026-12-06 — Biometric login parked on a side branch
- **Decision:** biometric gate removed from `feature/ai-take`; full snapshot kept on `wip/biometric-auth`.
- **Alternatives:** keep the dummy login gate; delete the code outright.
- **Why:** the login was a demo with no real backend and blocked the app; the code was never committed, so a snapshot is the only way to keep it (the biometric prep doc points at it).
- **Task:** 2026-12-06 — Biometrics moved to a side branch; Favourite tab becomes User Credentials; commits split
