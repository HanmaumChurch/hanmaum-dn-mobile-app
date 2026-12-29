# Lessons Learned

> Updated after every user correction. Reviewed at session start.

## Format
- **Mistake**: what went wrong
- **Rule**: what to do instead (permanent prevention)

## Lessons
<!-- Claude appends here after each correction -->

### 주보-Veröffentlichung und Member-Sichtbarkeit sind getrennt
- **Mistake**: Veröffentlichte zukünftige Ausgaben waren in der Historie auswählbar; die aktuelle Ausgabe konnte bereits vor Freitag erscheinen.
- **Rule**: Sonntagsausgaben sind für Mitglieder erst ab Freitag 00:00 Europe/Berlin sichtbar (`serviceDate <= Berliner Heute + 2 Kalendertage`). Die Regel gilt für aktuelle Ausgabe, Direktabruf, Historie und bereits gespeicherte Offline-Kopien. Veröffentlichung durch Admins allein reicht nicht; Grenzen und alle Zugriffspfade testen.

### Remote-Branch nach dem PR-Merge löschen
- **Mistake**: PR #273 wurde erfolgreich gemergt, aber der Remote-Feature-Branch blieb bestehen.
- **Rule**: Zum Merge gehört die anschließende Löschung des PR-Branches auf GitHub und die Prüfung, dass er entfernt wurde. Zuerst offene gestapelte PRs auf `main` umhängen. Die verbindliche Git-Regel steht in `AGENTS.md`; lokale Branches, Worktrees und User-Änderungen bleiben erhalten.

### Bearer token leaking to external APIs
- **Mistake**: Ktor's `sendWithoutRequest` only skipped auth for paths containing "register" or "openid-connect". Every other request — including pCloud and Google Calendar — received the Keycloak `Authorization: Bearer` header. pCloud returned error 2094 (invalid token); Google Calendar would also reject it.
- **Rule**: `sendWithoutRequest` must check the **host**, not just the path. Only send the bearer token when the request targets our own backend host (`BuildKonfig.BACKEND_URL`). External APIs (pCloud, Google Calendar, any third-party) must never receive our auth header. Pattern:
  ```kotlin
  sendWithoutRequest { request ->
      val backendHost = Url(BuildKonfig.BACKEND_URL).host
      val host = request.url.host
      val path = request.url.encodedPath
      val isBackend = host.isBlank() || host == backendHost
      val isAuthEndpoint = path.contains("register") || path.contains("openid-connect")
      isBackend && !isAuthEndpoint
  }
  ```

### AI identity in Git authorship
- **Mistake**: Git metadata or commit messages may accidentally include Codex/OpenAI/ChatGPT/Claude as author, co-author, co-committer, contributor, or `Co-Authored-By` trailer.
- **Rule**: Never add an AI/tool identity to Git authorship or commit trailers. If an explicit author is required, use Seungjin/SJ's existing Git identity only, and do not change Git config unless explicitly asked.

### BuildKonfig androidMain actual is rewritten by a doLast hook (known debt / footgun)
- **Mistake**: buildkonfig does not support Android product flavors in KMP, so `composeApp/build.gradle.kts` registers a `tasks.whenTaskAdded { if (name == "generateBuildKonfig") doLast { ... } }` hook that **overwrites the generated `androidMain/.../BuildKonfig.kt` with a hardcoded source string** delegating each field to AGP's per-flavor `BuildConfig`. The field list inside that string is hardcoded — nothing keeps it in sync with the real buildkonfig field set.
- **Rule**:
  1. If you add/rename a `buildConfigField` in `buildkonfig { defaultConfigs { ... } }`, you **must** also update the hardcoded `delegatingSource` string in the `whenTaskAdded` block, or the Android actual silently misses the field and fails to compile (or ships a stale value).
  2. The `doLast` action must capture only configuration-time values (`Provider<RegularFile>`, `String`) — **never reference `layout`/`project` inside `doLast`**, or it captures `DefaultProject` and breaks the configuration cache (`cannot serialize object of type 'DefaultProject'`). Resolve paths/content in the `whenTaskAdded` scope and capture those locals.
  3. **Preferred long-term fix** (not yet done): move only the 3 flavor fields (`BACKEND_URL`, `KEYCLOAK_URL`, `KEYCLOAK_REALM`) out of buildkonfig into a hand-written `expect object AppConfig` (androidMain actual reads `BuildConfig`, iosMain actual hardcoded), leave the 4 static `.env` fields in buildkonfig, and delete the `doLast` rewrite entirely. Touches `NetworkClient.kt` + `AuthRepositoryImpl.kt` (4 refs). Verify both Android variants + `iosSimulatorArm64Test`.

### No ktlint in this project — the real format/lint gate is `./gradlew lint`
- **Mistake**: Asked to "run ktlint format", assumed a ktlint/spotless task exists. There is **no ktlint, spotless, or detekt** configured — not in `gradle/libs.versions.toml`, the build files, or as a standalone binary.
- **Rule**:
  1. The actual formatting/lint gate CI enforces (`.github/workflows/pr-check.yml` → `android-common-check`) is **`./gradlew lint`** (Android Lint), plus a TODO grep (`grep -r "TODO" ./composeApp/src` fails the build if any match). When asked to "lint/format" before pushing, run `./gradlew lint` and confirm no `TODO` in `composeApp/src`.
  2. `./gradlew lint` is **clean — 0 errors**, verified 2026-08-19 on AGP 8.13.2 (warning counts drift — read them from the report, don't quote them from here). Treat any error as your regression. (Superseded: this bullet used to grant a standing 3-error exemption for geofence `MissingPermission` ×2 + `CoarseFineLocation` — see the stale-baseline entry below.)
  3. Product flavors (`dev`/`prod`/`st`) make bare task names ambiguous: use **`testDevDebugUnitTest`** / **`assembleDevDebug`**, not `testDebugUnitTest` / `assembleDebug`. `:composeApp:allTests` additionally fails at the native iOS link step (`linkDebugTestIosSimulatorArm64`, `xcrun` exit 72) when only Command Line Tools are installed — needs full Xcode via `xcode-select`; the shared `commonTest` is still validated on the JVM/Android target.

### buildkonfig targetConfigs match by exact target name — "ios" was dead config
- **Mistake**: `buildkonfig { targetConfigs { create("ios") { ... } } }` was assumed to apply to the iOS targets. It does **not** — buildkonfig matches `targetConfigs` entries by the **exact Kotlin target name**, and the real targets are `iosArm64` and `iosSimulatorArm64`. There is no `"ios"` group. The `create("ios")` block silently never applied, so every iOS build fell through to `defaultConfigs` and shipped `BACKEND_URL=http://10.0.2.2:8080` (an Android-emulator alias, useless on iOS).
- **Rule**: To set per-iOS values in buildkonfig, create a config for **each** target name (`iosArm64`, `iosSimulatorArm64`) — e.g. `listOf("iosArm64","iosSimulatorArm64").forEach { create(it) { ... } }`. After any buildkonfig change, **verify the generated actual**: `./gradlew :composeApp:generateBuildKonfig --rerun-tasks` then inspect `composeApp/build/buildkonfig/iosArm64Main/.../BuildKonfig.kt`. Never trust that a target-config name "looks right".

### Local Codex configuration in repository commits
- **Mistake**: Repo setup included `.codex/config.toml`, which is local Codex application configuration and should not be shared by default.
- **Rule**: Before pushing agent/Codex setup, decide what is shared repo policy versus local developer config. Commit only shared repo assets such as `AGENTS.md`, docs, and reusable project commands/skills. Gitignore local config, caches, personal MCP settings, secrets, and machine-specific files.

### Modifying other agent instruction files
- **Mistake**: Replaced/simplified `CLAUDE.md` while setting up Codex instructions, which couples Claude and Codex and prevents both tools from working independently.
- **Rule**: Keep agent instruction files independent. Codex setup belongs in `AGENTS.md` and Codex-specific assets. Do not modify `CLAUDE.md` or other tool-specific instruction files unless explicitly requested.

### `ios-check` CI was red on every PR — Kotlin/Native auto-links private `_LocationEssentials`
- **Mistake**: Spent CI cycles on wrong theories: first added the SDK `PrivateFrameworks` dir to `linkerOpts` (the dir doesn't exist in the simulator SDK), then pinned CI to Xcode 15.4 (failed identically). The `_LocationEssentials` reference is baked into **Kotlin/Native 2.3.0's bundled CoreLocation platform lib**, so it is **independent of the selected Xcode/SDK version**, and the framework is absent from the iOS simulator at **both link and runtime** (a plain stub linked at its real install path then aborts in `dyld` with "Library not loaded").
- **Rule**:
  1. The `ld: framework '_LocationEssentials' not found` failure at `linkDebugTestIosSimulatorArm64` is fixed by a build-time-generated `.tbd` stub under `composeApp/build/ci-frameworks/_LocationEssentials.framework/` (git-ignored via `**/build/`), added to the linker search path with `linkerOpts("-F", …)` on the **`iosSimulatorArm64` target only** — **never** `iosArm64` (device links the real framework). The stub's `install-name` must point at a dylib that exists in the simulator (`/usr/lib/libSystem.B.dylib`) so the runtime load command resolves; no `_LocationEssentials` symbols are actually referenced. See the documented block in `composeApp/build.gradle.kts` (upstream: KT-71566). Remove it once a Kotlin upgrade drops the auto-link.
  2. Before this fix, `ios-check` had been failing on **every** PR (incl. already-merged ones), so PRs were merged on `android-common-check` (lint + TODO grep + `testDevDebugUnitTest`) alone. The iOS gate is now green and enforcing again — treat an `ios-check` failure as a real regression, not background noise.
  3. iOS link/run cannot be validated locally with Command Line Tools only — validate iOS-CI changes via the PR's `ios-check` (≈8 min/cycle), so make each push count.

### iOS TestFlight (Fastlane/gym) signing + the Swift-target compile gap
- **Mistake**: The TestFlight job failed for days with a cascade of errors, each one masking the next because the archive never got far enough to reveal them. Diagnosed in sequence: (a) `No Accounts` / `No provisioning profiles`, (b) App Group entitlement mismatch, (c) a Swift compile error (`missing argument for parameter 'appDeclaration'`). All three were independent.
- **Rule**:
  1. **gym/`build_app` does NOT forward the App Store Connect API key to the `xcodebuild archive` command.** `app_store_connect_api_key` only populates the lane context (used by `upload_to_testflight`). For `-allowProvisioningUpdates` to authenticate during the archive, decode the `.p8` to a file and pass `-authenticationKeyPath/-authenticationKeyID/-authenticationKeyIssuerID` explicitly via `build_app(xcargs: ...)`. Symptom when missing: `error: No Accounts: Add a new account`. (The project's `Config.xcconfig` uses Xcode-16 synchronized-folder syntax — `baseConfigurationReferenceAnchor`/`RelativePath` — which is valid and DOES apply `TEAM_ID`; don't chase the team setting.)
  2. **Automatic provisioning (`-allowProvisioningUpdates`) can toggle capabilities but cannot invent an App Group identifier.** If entitlements request `com.apple.security.application-groups` for a group not registered in the Apple account, the archive fails (`profile doesn't match the entitlements ... application-groups`). For MVP the App Group was unused (no extension/widget targets, no `group.*` code refs) and was removed from both `.entitlements`. It is deferred for a future attendance widget — re-register the group in the portal + re-add the entitlement then. Push (`aps-environment`) is auto-satisfied and kept.
  3. **`ios-check` compiled only the Kotlin side** (`iosSimulatorArm64Test` + `linkReleaseFrameworkIosSimulatorArm64`) — neither touches the Swift `iosApp` target, so Swift↔Kotlin interop breaks only surfaced in the post-merge TestFlight archive (~15 min). Added a PR-time `xcodebuild build -scheme iosApp -sdk iphonesimulator ... CODE_SIGNING_ALLOWED=NO` step (no certs/secrets) to `pr-check.yml`. Keep it — it catches this class of bug before merge.
  4. **Kotlin/Native's Obj-C export drops Kotlin default-parameter values**, so a Kotlin `fun f(x: T = default)` is callable from Swift only as `f(x:)` with an explicit arg. Also, functions whose name starts with `init` are exported with a `do` prefix (`initKoin` → `doInitKoin`, `initKoinIos` → `doInitKoinIos`). Provide an explicit no-arg wrapper for Swift entrypoints (this repo already has `initKoinIos()` in `KoinHelper.kt`).
  5. **Automatic signing is unsustainable for TestFlight on ephemeral CI runners.** With `CODE_SIGN_IDENTITY=Apple Development` + automatic + `-allowProvisioningUpdates`, every run tries to create a new Apple Development cert in the fresh keychain. It archives once, orphaning a cert whose private key dies with the runner; the next run fails with `Revoke certificate: ... private key is not installed` / `No profiles found` (and the 2-cert Development limit). Fix = **fastlane match** (PR #64): a persistent App Store **Distribution** cert + profile in an encrypted git repo, pulled `readonly` into a temp keychain via `setup_ci`, with `update_code_signing_settings(use_automatic_signing: false, code_sign_identity: "Apple Distribution", profile_name: ENV["sigh_<bundleid>_appstore_profile-name"])` before `build_app`. Requires secrets `MATCH_PASSWORD`/`MATCH_GIT_URL`/`MATCH_GIT_BASIC_AUTHORIZATION` and a one-time local `fastlane match appstore` to populate the store. Distribution certs have a separate limit from Development — clean up the orphaned Development certs in the portal too.
  6. **Setting up match on this Mac (the gotchas hit on 2026-06-11):** (a) System Ruby is **2.6.10**, so bundler pins fastlane to **2.230** — and match 2.230's default **V2 (AES-256-GCM) encryption crashes on OpenSSL 3.x** with `couldn't set additional authenticated data`. Run match with **`--force_legacy_encryption true`** (V1 works; CI's newer fastlane still decrypts V1). (b) `bundle install` defaults to the system gem path needing sudo — install locally with `BUNDLE_PATH=vendor/bundle` (git-ignored). (c) match needs **full Xcode**, but `xcode-select` points at CommandLineTools — prefix commands with `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`. (d) match stores on the **`master`** branch even though the GitHub repo default is `main` (so `main` looks empty — check `origin/master`). (e) match creates a NEW distribution cert if storage is empty; each failed run orphans one (lost key) — revoke orphans via Spaceship (`Spaceship::ConnectAPI::Token.from_json_file` + `Certificate.all` + `c.delete!`). Identify the live match cert and the two older distribution certs in the Apple Developer portal (Certificates → Distribution); specific IDs are deliberately not recorded here because this repo is public. Verify a cert is unused before revoking it. (f) To run `fastlane match appstore` non-interactively with an API key, build the JSON via `--api_key_path` (`{key_id, issuer_id, key:<.p8 contents>, in_house:false}`).
  7. **App Store Connect requires the iOS 26 SDK (Xcode 26+).** Uploads built with an older SDK are rejected at upload validation: `Validation failed (409) ... This app was built with the iOS 18.2 SDK. All iOS apps must be built with the iOS 26 SDK or later`. Xcode 26 needs macOS 15+, so the iOS CI jobs run on `runs-on: macos-15` and select Xcode via `maxim-lobanov/setup-xcode@v1` `latest-stable` (resolved to 26.3 on the runner). `ios-check` was bumped to the same so the Swift-compile gate matches the archive's SDK.
  8. **Xcode 26 toolchain crashes the Kotlin/Native static-cache builder** on navigation-compose 2.8.0-alpha10's inline `getBackStackEntry`: `e: Failed to build cache ... Function ... getBackStackEntry ... [inline] is not found`. Fix in `gradle.properties`: `kotlin.native.cacheKind.iosSimulatorArm64=none` + `kotlin.native.cacheKind.iosArm64=none`. The cache is a build-time optimization only — binaries are identical, builds just lose the cache speedup. Reproduce/verify locally (this Mac has Xcode 26.0.1): `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./gradlew :composeApp:linkReleaseFrameworkIosArm64` (and the SimulatorArm64 debug variant). Revisit (drop the cache-disable) when navigation-compose is upgraded past the alpha or Kotlin fixes the cache builder.

### iOS-only launch crash: `IrLinkageError` from misaligned compose-ecosystem versions
- **Mistake**: The first real iOS run crashed instantly with `kotlin.internal.IrLinkageError: Can not read value from backing field of property 'androidx_lifecycle_viewmodel_compose_LocalViewModelStoreOwner$stable' ... can not be accessed in module <navigation-compose>` (then again in `koin-compose-viewmodel`). Cause: `lifecycle` was pinned to **2.9.6** but `navigation-compose 2.8.0-alpha10` and `koin 4.0.0` were compiled against **lifecycle 2.8.x**; the private `$stable` field ABI changed between 2.8 and 2.9. **Android tolerates this skew; Kotlin/Native's strict IR linkage throws at runtime** (the mismatch shows up only as harmless compile-time "can not be accessed" *notes*). The whole compose stack must be version-aligned for iOS.
- **Rule**:
  1. Keep `lifecycle`, `navigation-compose`, and `koin-compose-viewmodel` on the **same lifecycle line**. For lifecycle 2.9.6 / CMP 1.10.0 / Kotlin 2.3.0: `navigation-compose = 2.9.2` (requires lifecycle 2.9.6), `koin = 4.1.1` (requires lifecycle 2.9.3). Verify a candidate's lifecycle requirement from its `.module` on Maven before bumping. When you bump lifecycle, bump its dependents too.
  2. ~~Reproduce iOS runtime crashes locally on the simulator instead of via TestFlight.~~ **Superseded 2026-09-15** (see „TestFlight statt Simulator“ below): the user checks iOS runtime on TestFlight, and the simulator is started only when the user asks for it. What still catches this class of bug before a build is `iosSimulatorArm64Test` plus the version alignment in rule 1.

### foojay daemon-JVM toolchain broke ALL CI builds (external API 400) — and xcpretty hid it on iOS
- **Mistake**: Both Android (`assembleStDebug`) and iOS (TestFlight archive) CI builds suddenly failed ~5s in, on a commit that built fine locally. Wasted theories first: blamed the marketing-version downgrade (1.1.x → 0.2.0 / "Apple won't allow it"), an Xcode bump, and a poisoned gradle cache — all wrong. The iOS failure surfaced only as `PhaseScriptExecution 'Compile Kotlin Framework' failed, exit 65 / ARCHIVE FAILED` because **fastlane's xcpretty swallowed the real gradle error**. The Android job (no xcpretty) showed the true cause: `Unable to download toolchain (languageVersion=21, vendor=JetBrains) from api.foojay.io ... 400 Bad Request`.
- **Rule**:
  1. Root cause was `gradle/gradle-daemon-jvm.properties` (a Gradle 8.8+ **daemon JVM criteria** file, generated by `./gradlew updateDaemonJvm`) pinning the daemon to `toolchainVendor=JETBRAINS` / `toolchainVersion=21` with **hardcoded `api.foojay.io` redirect URLs**. It worked until foojay started returning 400 for those IDs; fresh CI runners (setup-java = Temurin 17, can't match the JetBrains vendor) must download JBR 21 from foojay and fail at daemon startup — *before any compile*. It passed locally only because JBR 21 was already cached in `~/Library/Java/JavaVirtualMachines`. **Fix: delete the file** so the daemon runs on the installed `setup-java` JDK (17 is fine for Gradle 8.14/AGP 8.13/Kotlin 2.3). Don't re-add `updateDaemonJvm` output — it bakes in foojay URLs and a vendor CI doesn't have. The `foojay-resolver-convention` plugin in `settings.gradle.kts` is inert here (no `jvmToolchain()` in the build) and was left in place.
  2. **When an iOS CI archive fails at the "Compile Kotlin Framework" script phase with a generic `PhaseScriptExecution ... exit 65`, the real gradle error is hidden by xcpretty.** Get it from the matching `android-*` job (plain gradle, unfiltered), or reproduce the gradle task directly — don't trust the xcpretty summary. If a failure hits BOTH platforms on the same commit, suspect shared Gradle/toolchain config, not platform- or Apple-specific causes.
  3. **A marketing-version "downgrade" (e.g. 1.1.1 → 0.2.0) does NOT break the build or get rejected by Apple at archive time.** TestFlight only validates version/build-number at the *upload* step, and accepts a lower `CFBundleShortVersionString` as long as `CFBundleVersion` (here `github.run_number`) stays unique/monotonic. A build-step failure is never an Apple/version issue.

### `gh pr merge --auto` merges IMMEDIATELY when no checks are branch-protection-required
- **Mistake**: Asked to "merge once it's green," ran `gh pr merge 74 --squash --auto`. This repo's `develop` branch protection does **not** mark `android-common-check` / `ios-check` as *required* status checks, so GitHub had no gate to wait on and `--auto` fell back to an **instant merge** while checks were still pending — violating the "once green" condition.
- **Rule**: `--auto` only waits when there is at least one *required* check (or required review) configured in branch protection. When checks are informational (not required), gate the merge yourself: `gh pr checks <n> --watch --fail-fast && gh pr merge <n> --squash --delete-branch`. `gh pr checks --watch` exits non-zero if any check fails, so the `&&` guarantees merge-only-on-green. Don't assume `--auto` enforces a wait.

## 2026-07-02 — Target screenshots define the feature, not a restyle
When the user provides target screenshots for an existing feature area, do not assume they describe a redesign of the current screens. Ask (or state explicitly) whether the screenshots mean **refine the existing feature** or **replace it with a new kind of feature**. Today the Instagram grid + story-archive-calendar screenshots meant "transform the album feature into a completely new photo hub," while I had framed it as a visual redesign of the existing album screens.

### Mobile DTO wire names drifted from the backend contract (zip_code, missing houseNumber)
- **Mistake**: `UpdateMyProfileRequest` (mobile) was written without checking the server DTO: it omitted `houseNumber` entirely and used `@SerialName("zip_code")` although the backend is default-Jackson camelCase. Both failed silently — the backend ignores unknown keys and treats missing keys as "keep old value" — so zip edits never saved and users embedded the house number in the street field (then saw it duplicated).
- **Rule**: When writing or changing any request DTO, open the matching DTO in `../hanmaum-dn-server` and copy the exact field names (camelCase, no naming strategy is configured server-side). For PATCH-style endpoints, add a MockEngine test asserting the serialized body's exact keys, and remember null=keep semantics: `encodeDefaults=false` must stay so nulls are omitted.

### `[skip ci]` in a PR body silently skipped ALL workflows on the squash-merge
- **Mistake**: The release-automation PR body had a bullet documenting that version-sync commits carry `[skip ci]`. On squash-merge that body became the commit message, and GitHub scans the **entire** commit message for `[skip ci]`/`[ci skip]` — finding it, it skipped **every** workflow on the develop push (both `distribute.yml` AND the new `release-drafter.yml`), so no ST distribution ran and no release draft was created. Looked like the pipeline "didn't trigger"; the real cause was the merge commit opting out of CI.
- **Rule**: Never let the literal token `[skip ci]` (or `[ci skip]`, `[no ci]`, `[skip actions]`) appear anywhere in a PR title/body that will become a squash-commit message — quote it as `skip-ci` / `\[skip ci\]` / backticked-in-a-way-that-still-contains-it is NOT safe (GitHub matches the substring regardless of backticks). If a push must genuinely be re-triggered after this happens, push a fresh commit to the branch (the config change itself already merged fine as a git operation — only the workflow runs were skipped). Give a workflow a `workflow_dispatch:` trigger so it can be re-run manually without a dummy commit.

### Screen chrome drifted because the spacing scale existed only in prose
- **Mistake**: Every screen built its own header and picked its own padding, so the app read as 20 independent screens that shared a palette. Horizontal padding ran 4/8/10/16/20/24/28/32dp against DESIGN.md §10's mandated 16dp; five different header implementations coexisted (custom Row, title-less `AppTopBar`, raw Material `TopAppBar`, hand-rolled Rows, and no bar at all); three different back glyphs were in use against §9's chevron-only rule. Root cause: `AppColors`/`AppTypography`/`AppShapes`/`AppMotion` all existed as token files, but **there was no `AppSpacing`** — §10's scale lived only in the design doc, so nothing made it enforceable.
- **Rule**:
  1. Every screen renders through `core/presentation/components/AppScreen.kt`. It owns the collapsing large title, the one back glyph (chevron-left, 44dp target), page background, and scrolled-state separation by surface shift. A new screen is consistent by default; opting out needs a comment saying why (`PhotoViewerScreen` opts out because a photo viewer has no title — it still uses the shared back affordance).
  2. **A literal `dp` in a screen file is a review failure.** Spacing comes from `AppSpacing`; if a value isn't in the scale, either it's wrong or the scale needs extending — decide deliberately, don't inline it.
  3. A design rule that exists only in `DESIGN.md` prose will drift. If a rule is meant to hold across screens, it needs a token file or a shared component backing it, otherwise it is a suggestion.
  4. Don't apply window insets in a screen. `App.kt` already wraps the whole `NavHost` in `statusBarsPadding()` and pads it by 80dp when the pill nav shows. Screens that re-applied either got a doubled inset (`AnnouncementDetail`, `MinistryDetail` pushed their overlay controls down by a second status-bar height) or doubled clearance (`ProfileScreen` stacked 160dp of dead space).

### Release Drafter reads its config only from the DEFAULT branch
- **Mistake**: Set up `release-drafter-*.yml` on a feature branch and expected the drafter to work once merged to `develop`. The action failed with *"Configuration file … must reside in your default branch."* Release Drafter's `getConfig` always reads from the repo's **default branch**, regardless of the `commitish` input or which branch triggered the run. The default was the stale `main` (39 commits behind, its `distribute.yml`/lint fixes not yet promoted), so the config was unreachable and `main`'s own `pr-check` was red on pre-existing geofence lint.
- **Rule**: For Release Drafter (and probot-style config actions), the config file must live on the **default branch**. Here the default branch was changed to `develop` (where all CI + activity lives) so the drafter reads config from `develop`; `main` stays the production release branch. When wiring any config-from-default-branch action, confirm `gh repo view --json defaultBranchRef` first and put the config there.

### A documented "known baseline" outlived the problem and became an excuse
- **Mistake**: `CLAUDE.md` and this file both carried a standing exemption — "`./gradlew lint` reports 3 pre-existing errors (geofence `MissingPermission` ×2, `CoarseFineLocation`); not your regression, don't fix them here." It was true when written. By 2026-08-03 lint reported **0 errors**: `ACCESS_COARSE_LOCATION` was added to the manifest in #86, and AGP 8.13.2's lint follows the `checkSelfPermission` + `SecurityException` guards already in `GeofenceManager.android.kt` / `NotificationService.android.kt`. Nobody noticed because the exemption made a green lint run *look* expected. I repeated the stale figure at session start as fact, having read it in a doc rather than a report. A standing "ignore N errors" note silently authorizes ignoring the next N *real* errors.
- **Rule**:
  1. Verify a documented baseline before quoting it — the check is one command and the report is at `composeApp/build/reports/lint-results-devDebug.xml` (`grep -c 'severity="Error"'`). Never restate a numeric baseline from memory or from prose.
  2. Any exemption written into `CLAUDE.md`/`lessons.md` must name the condition that retires it. This one now reads "baseline is 0; any error is yours" — an exemption with no expiry outlives its cause and inverts into a blind spot.
  3. This generalizes past lint: **a doc and a tool that disagree means the doc is wrong.** Fix the doc in the same session you notice, via its own PR (`CLAUDE.md` changes never ride along in a feature PR — §6 rule 19).

### Retiring an exemption in CLAUDE.md left it alive in every file that duplicated it
- **Mistake**: #96 retired the stale 3-error geofence lint baseline from `CLAUDE.md` and `tasks/lessons.md` — and stopped there. The same exemption was still written into `.claude/skills/verifying-kmp-changes/SKILL.md` ("Only NEW errors are yours"), `.claude/commands/done.md`, and `.claude/commands/pr-review.md`. That skill is the file `CLAUDE.md` §9 and both of those commands name as the single source of truth for verification, so for two weeks a session that followed the documented process was still served the retired exemption from the most authoritative place available to it. The `CLAUDE.md` fix looked complete because nobody grepped. Found on 2026-08-19 while fixing two unrelated `/onboard` bugs; fixed in #97.
- **Rule**:
  1. Retiring or changing a documented rule is a **repo-wide grep**, not an edit to the file where you noticed it. Before claiming it retired: `grep -rn "<distinctive phrase>" CLAUDE.md AGENTS.md CONTRIBUTING.md tasks/ .claude/ docs/` — agent instructions live in at least five places here (`CLAUDE.md`, `.claude/commands/*.md`, `.claude/skills/*/SKILL.md`, `CONTRIBUTING.md`, `tasks/lessons.md`) and they duplicate each other freely.
  2. **Duplication is the root cause.** Four files each carried their own copy of the verification gates, so all four drifted independently. Where a rule must appear in more than one file, the secondary copies should *point at* the owner (e.g. "run the ladder in `verifying-kmp-changes`") instead of restating it. A restated rule is a rule that will go stale.
  3. **Never write a bare number into a doc.** Baselines and counts drift; the tool is authoritative. State the gate ("0 errors — any error is yours") and the command that reads the real value (`grep -c 'severity="Error"' composeApp/build/reports/lint-results-devDebug.xml`), not a figure a future session will quote back as fact.

## Ein ganzes File kopieren, um eine Zeile zu bekommen

**2026-08-30.** `ios-check` scheiterte mit `Cannot locate tasks that match
':composeApp:assembleReleaseX64'`. Ursache war kein iOS-Problem: beim Portieren des
v2-Redesigns wurde `pr-check.yml` komplett von `screen-makover` geholt, nur um die
gelockerte TODO-Regel mitzunehmen. Damit fiel die gepflegte Fassung des iOS-Jobs weg —
`macos-15` wurde zu `macos-latest`, die Xcode-Auswahl verschwand, der Swift-Interop-Build
wurde durch eine Gradle-Task ersetzt, die es nicht gibt.

Der Fehler blieb zwei PRs lang unbemerkt, weil `ios-check` nur bei geändertem iOS-Code
überhaupt scharf wird — und weil lokal alles grün war.

**Regel:** beim Übernehmen aus einem anderen Branch den *Hunk* nehmen, nie die Datei.
Dasselbe Muster hat in derselben Session dreimal Funktionen verschwinden lassen
(EventRsvpHost, RSVP-CTA, Push-Toggle) — ein fehlender Aufruf und eine ersetzte
Konfiguration erzeugen beide keinen Compile-Fehler.

## Ein OOM heißt nicht, dass der Prozess mehr Speicher braucht

**2026-08-30.** Der TestFlight-Archivlauf starb mit `Compilation failed: Java heap space`
beim Linken des Kotlin/Native-Frameworks. Der Reflex — dem Compiler mehr Heap geben — wäre
falsch gewesen: `gradle.properties` forderte 4 GB Gradle plus 3 GB Kotlin-Daemon an, also
exakt die 7 GB, die ein `macos-15-arm64`-Runner insgesamt hat. Am Kotlin-Daemon
hochzudrehen hätte es verschlimmert.

Bewiesen hat das eine lokale Reproduktion: derselbe Task, auf dasselbe 4-GB-Limit
festgenagelt, lief in 6m39s durch. Der Bedarf lag also unter der Grenze — es war
Verdrängung, nicht Appetit.

**Regel:** bei OOM in CI zuerst prüfen, ob die konfigurierten Grenzen zusammen überhaupt
auf die Maschine passen, und den Bedarf lokal mit demselben `-Xmx` messen. Ein 15-Minuten-
Archivlauf ist der teuerste Ort, um eine Vermutung zu testen.

## Ein dokumentiertes Gate ist nicht das Gate

**2026-09-01.** CLAUDE.md, AGENTS.md, `/commit`, `/done`, `/pr-review` und der
Skill `verifying-kmp-changes` dokumentierten den TODO-Gate an acht Stellen als
`grep -rn "TODO" composeApp/src` — „darf nichts ausgeben". Ausgeführt meldete er
neun Treffer und damit FAIL. Der Gate in `pr-check.yml` ist aber
`grep -rn "TODO" ./composeApp/src | grep -v "TODO("`: ein TODO, das sein Ticket
nennt (`TODO(hanmaum-dn-server#115)`), ist ausdrücklich erlaubt und bewusst
stehen gelassen worden. Alle neun hatten diese Form.

Die Doku war damit schlimmer als keine: Wer ihr folgt, hat genau zwei Auswege —
neun absichtlich getrackte TODOs löschen, um den Gate „grün" zu bekommen, oder
lernen, dass der TODO-Gate immer rot ist und man ihn ignorieren darf. Beides
richtet Schaden an, und das zweite untergräbt jeden anderen Gate gleich mit.

**Regel:** Ein Gate wird aus dem Workflow gelesen, der ihn ausführt, nicht aus
der Prosa, die ihn beschreibt. Widersprechen sich Werkzeug und Doku, gewinnt das
Werkzeug und die Doku wird im selben PR korrigiert — an *allen* Stellen, denn
dieselbe Zeile stand hier sechsfach kopiert herum. Das ist Regel 13 aus
CLAUDE.md, angewandt auf den TODO-Gate statt auf die Lint-Baseline.

## Ein Build ohne vorher publishte Note erbt stillschweigend die alte Version

**2026-09-07.** Neun Tags standen im Repo, aber nur fünf Releases — und deren Inhalt
passte zu keinem Tag. Die `PROD-Release v0.6.0` listete alles seit v0.5.0, inklusive
der PRs, die längst als v0.7.0-st und v0.7.1-st ausgeliefert waren. Zwei identische
Drafts lagen daneben.

Die Ursache war nicht Schlamperei beim Schreiben, sondern die Reihenfolge: Die Builds
76, 77, 78 und 79 wurden per `workflow_dispatch` losgeschickt, **ohne vorher den Draft
zu publishen**. `distribute.yml` liest die Marketing-Version über
`git describe --tags --abbrev=0`, findet also den letzten *erreichbaren* Tag. Der stand
seit dem 30.08. still. Vier Builds mit deutlich verschiedenem Inhalt landeten damit als
`0.7.1` in TestFlight, unterscheidbar allein an der Build-Nummer — 23 gemergte PRs
erreichten Tester ohne jede Notiz darüber, was sich geändert hatte.

Verschärfend: Ein Tag `v0.6.0` auf dem neuesten Commit machte `git describe` zu
`v0.6.0`. Der nächste Upload wäre also *hinter* die schon ausgelieferte 0.7.1
zurückgefallen. Eine Versionsnummer unterhalb des Ausgelieferten ist kein
Schönheitsfehler, sie bricht den nächsten Upload.

Bemerkenswert ist, wie leise das war: Publishen ist gratis (`distribute.yml` hört auf
nichts als `workflow_dispatch`), es hätte also nie einen Grund gegeben, den Schritt zu
überspringen. Er wurde übersprungen, weil nichts ihn erzwingt und nichts sich beschwert.

**Regel:** Vor jedem Dispatch wird der Draft publisht — auf beiden Spuren, ST wie PROD.
Erst der Tag, dann der Build; die Version kommt aus dem Tag, nicht aus der Absicht. Wer
prüfen will, ob es stimmt: `git describe --tags --abbrev=0 origin/main` muss die Version
liefern, die im Store stehen soll. Und ein Draft, der nach dem Publish leer ist, ist die
Bestätigung — nicht der Anlass, den Schritt zu sparen.

## Bei Zustandsvielfalt zuerst das Figma-Board, dann der Code

**2026-09-10.** Für „주간 암송 구절 soll nie unsichtbar sein" hatte ich den Entwurf
in Prosa beschrieben und angeboten, ihn direkt zu bauen — Figma wahlweise „vor oder
nach dem Code". Die Antwort war eindeutig: erst Figma, dann prüfen, dann Code.

Das war nicht Geschmack, es hat die Lösung verändert. Auf dem Board wurden aus meinen
drei Zuständen fünf. Erst als die Karten nebeneinander lagen, war zu sehen, dass „leer"
und „Fehler" ohne Fußzeile identisch aussehen, dass der Rückgriff auf den gemerkten Vers
überhaupt nötig ist, dass die Erstinstallation ein eigener Fall bleibt und dass der
laufende Aufruf sonst kurz „nichts veröffentlicht" behauptet hätte. Vier Erkenntnisse,
die in Prosa alle unter „die Karte bleibt sichtbar" verschwunden waren.

Der Grund ist strukturell: Ein Zustand, den man nicht zeichnet, wird im Code zum
`else`-Zweig — und `else` ist genau der Ort, an dem verschiedene Wirklichkeiten gleich
aussehen. Das war ja der ursprüngliche Fehler dieser Karte.

**Regel:** Sobald eine Änderung mehr als zwei Darstellungszustände hat, entsteht zuerst
ein `· Zustände`-Board in Figma (Dark **und** Light, jeder Zustand mit Label und
Caption, die sagt, wann er auftritt), und das wird abgenommen, bevor eine Zeile Code
entsteht. Laden zählt als Zustand. Vorbild: `오늘의 말씀 · Zustände` (316:3104) und
`주간 암송 구절 · Zustände` (337:3120).

## TestFlight statt Simulator

**2026-09-15.** Für PR #237 waren alle Gates grün, danach lief noch der Simulator-Start
aus CLAUDE.md §4 los: Build, Boot, Install, Launch. Die Antwort: „ich teste alles auf
testflight. versuche nicht zu starten mit ios Simulator.“

Ausgelöst hat den Lauf die Doku, nicht ein Einfall. Der Start stand an sieben Stellen:
CLAUDE.md §4 und die UI-Checkliste in §7, Gate 6 im Skill `verifying-kmp-changes`,
`AGENTS.md`, `/done`, Regel 2 zum `IrLinkageError` weiter oben und
`debugging-ci-failures`. Die Laufzeitprüfung auf iOS passiert aber längst woanders, und
ein Simulator, den niemand ansieht, verbraucht nur Minuten und blockiert den Gradle-Lock
für den nächsten Schritt.

**Regel:** Kein Simulator-Start als Standard-Gate. iOS-Laufzeit prüft der User auf
TestFlight; im PR steht, dass sie noch aussteht. `iosSimulatorArm64Test` und der
Swift-Interop-`xcodebuild build` bleiben, denn sie starten nichts. Den Simulator nur
starten, wenn der User es ausdrücklich verlangt. Einen TestFlight-Build stößt man nie
selbst an.

## Das Design legt die Form fest, die Server-Daten nur den Inhalt

**2026-09-15.** Auf TestFlight 0.9.0 (86) wich das 양육-Anmeldeformular (#174) vom
Gewollten ab: 성별 und 거주지 standen unter 교회 정보 statt 기본 정보, 성별 und 세례 waren
Freitextfelder statt Segment und Auswahl, 이름 und 생년월일 ließen sich bearbeiten (#242).

Die Ursache lag im Ansatz, nicht in einem Tippfehler. Das Formular wurde 1:1 aus
`formFields` gebaut: Abschnitt und Reihenfolge aus der Liste des Servers, der Eingabetyp
aus den mitgelieferten Optionen. Die live laufende externe API schickt aber keine
Optionen, also wurde aus jedem Auswahlfeld ein Textfeld. Alle Tests waren grün, denn sie
prüften genau diese Ableitung. Dazu kam, dass schon das Figma-Board 성별 und 거주지 falsch
gruppiert hatte. Das Design war also nicht einmal der Maßstab, an dem der Code hätte
auffallen können.

**Regel:** Server-Daten bestimmen, *welche* Felder erscheinen. Abschnitt, Reihenfolge,
Eingabetyp und was gesperrt ist, legt das abgenommene Design fest, und das steht fest im
Code. Fehlt eine Option vom Server, greift ein bekannter Wertesatz, nie ein Freitextfeld.
Vor dem PR wird die gebaute UI Zustand für Zustand gegen das Figma-Board gehalten, nicht
nur die Logik getestet. Und ein Figma-Board, das man selbst zeichnet, wird fachlich
abgenommen, bevor es als Vorlage gilt.

## Ein gestapelter PR stirbt mit seiner Basis

**2026-09-26.** #256 war auf den Branch von #255 gestapelt. `gh pr merge 255 --squash
--delete-branch` löschte diesen Branch, und GitHub schloss #256 automatisch, weil seine
Basis nicht mehr existierte. Ein geschlossener PR lässt sich danach nicht mehr auf `main`
umhängen; er musste als #259 neu eröffnet werden.

**Regel:** Vor dem Merge der Basis den gestapelten PR umhängen:
`gh pr edit <stacked> --base main`. Erst danach die Basis mit `--delete-branch` mergen.

## Erst suchen, dann ein Issue anlegen

**2026-09-26.** In dieser Session entstanden Issues, die es schon gab, und mussten als
Duplikat wieder geschlossen werden. Board und Issue-Liste bekamen dadurch Rauschen.

**Regel:** Vor jedem `gh issue create` suchen:
`gh issue list --state all --search "<Stichwort>" --limit 10`. Gibt es einen Treffer, wird
er ergänzt statt dupliziert.

## Kein AI-Trailer, auch nicht im Server

**2026-09-26.** Die Squash-Commits von hanmaum-dn-server #220, #225, #227 und #230 tragen
`Co-Authored-By: Claude Opus 5.5` — die Harness-Erinnerung verlangt den Trailer, die Session
folgte ihr statt der Regel aus §6.15. Dazu kam `feat(members)` als PR-Titel: der Squash
übernimmt den Titel, und nur die Branch-Commits wurden gelintet.

**Regel:** Die Harness-Attribution wird immer überstimmt — in jedem der vier Repos, auch im
Squash-Body. Beide Repos blocken den Trailer jetzt im `commit-msg`-Hook; der Server lintet
zusätzlich den PR-Titel (server #231).

## Web-Screens gehören in DN-Web, nicht in die App-Datei

**2026-10-27.** Die Album-Verwaltung (Web-Admin) wurde neben die App-Screens in die
Mobile-Datei `DN-App` gebaut. Jin wollte sie in `DN-Web` (`KSEMYc00jcgvyQ6qWt1cm4`),
Seite 26:11 — die 8 Frames mussten dort neu gebaut und in der App-Datei gelöscht werden.

**Regel:** Web-Admin-Screens immer in `DN-Web` Seite 26:11, eigene nummerierte Section.
In `DN-App` landen nur App-Screens.

## Komponenten gehören auf die Components-Seite

**2026-10-27.** Neue Komponenten (Album-Board, PhotoTile, Dropzone) entstanden zuerst
neben den Screens. Beide Dateien haben eigene Komponenten-Seiten (`DN-App`: 03 · Components,
3:2; `DN-Web`: 26:4–26:6).

**Regel:** Neue Komponenten direkt auf der Components-Seite der jeweiligen Datei anlegen;
Screen-Sections enthalten nur Instanzen.

## Neuer Bereich = eigener Sidebar-Eintrag

**2026-10-27.** Die Album-Web-Screens zeigten `이벤트` als aktiven Sidebar-Eintrag, weil
`앨범` in der Sidebar fehlte. `이벤트` führt aber zum RSVP-Screen, nicht zu den Alben.

**Regel:** Ein neuer Feature-Bereich bekommt einen eigenen NavItem in der Sidebar-Komponente
(`DN-Web` 157:1651, alle Varianten). Den Active-State eines fremden Tabs nie als Platzhalter borgen.

## Jeder neue Screen kommt zuerst nach Figma, auch der einfache

**2026-10-14.** Für die Sprachauswahl beim ersten Start (#159) habe ich „kein Figma"
empfohlen: der Screen habe kaum Zustände, die Regel oben greife erst ab mehr als zwei.
Die Antwort: immer zuerst Figma — alle Screens sollen in Figma zu sehen sein, und das
Design muss stimmen.

Die Schwelle „mehr als zwei Zustände" war meine Lesart, nicht die Absicht. Figma ist
nicht nur das Werkzeug, Zustände zu finden, sondern das vollständige Abbild der App.
Ein Screen, der nur im Code existiert, fehlt dort, und das nächste Redesign übersieht ihn.

**Regel:** Jeder neue oder geänderte Screen bekommt zuerst einen Frame in der Figma-Datei
(Dark **und** Light), wird abgenommen, dann gebaut. Keine Ausnahme nach Größe oder
Zustandszahl; die Zustandsregel oben bestimmt nur, ob es ein ganzes `· Zustände`-Board wird.

## Vor Design oder Spec: erst `origin/main` und die letzten PRs prüfen

**2026-10-24.** Für #159 (Sprachauswahl) habe ich in Figma ein eigenes Design mit
Auswahlzustand und Weiter-Button gebaut. Auf `main` war der Screen da schon gemergt
(#289), mit einem anderen, einfacheren Ablauf. Die Frage danach: „wieso gabs eine
UI-Änderung? Wollte man nicht nur am Anfang die Sprachauswahl?" Ich hatte auf einem
veralteten Branch gearbeitet (6 Commits hinter `origin/main`) und nicht nachgesehen.

**Regel:** Bevor ein Issue entworfen oder gespeckt wird: `git fetch` und
`gh pr list --state merged --search "<issue-nr>"` bzw. `git log origin/main --grep`.
Ist es schon gebaut, wird Figma an den Code angeglichen, nicht umgekehrt.

## Zustand beim Neuaufbau vollständig mitnehmen; „einmal pro X" mit stabilem Schlüssel

**2026-11-01.** Review #315: `saveProfile` baute `Success(...)` neu und kopierte nur
`avatarActivity` zurück. `avatarPreview` und `isOffline` gingen verloren, der
Retry-Button des Fotos war danach tot. Die URL-Erneuerung war „einmal pro URL"
geschützt, aber jede Erneuerung liefert eine neue URL, also nie begrenzt. Nach
`reconcile` war „unverändert" beim Löschen ein stiller Erfolg statt ein Fehlschlag.

**Regel:** Zustand aus dem *aktuellen* State per `copy` ableiten (nicht aus dem Stand
vor dem Request). Einmal-Schutz mit Schlüssel, der pro Versuch gleich bleibt
(Cache-Key/Version), nie mit presigned URL. Nach Server-Abgleich braucht jede
Operation (Upload/Delete) ihr eigenes „unverändert"-Ergebnis.

## Migrate response envelopes through compatible consumers first

- **Mistake:** A server response wrapped in ApiResponse cannot be decoded by clients expecting a raw list or location DTO; a list fallback can hide this as an empty screen.
- **Rule:** Before a response-envelope rollout, release a client that accepts both wire formats at the affected repository boundaries. Test both formats and reject failed envelopes, missing data and HTTP errors. Record the actual client release as the prerequisite for server rollout; merge alone is insufficient.

## ActivityResult-Callbacks nicht an die Composition binden

- **Mistake:** Der Android-Foto-Picker wartete auf ein `CompletableDeferred` in `remember { }`. Bei Activity-Neuerstellung (Drehen, Dark Mode, Sprache) bei offenem Picker lieferte der Launcher das Ergebnis an die neue Composition, dort war das Deferred `null`: Foto verworfen, ViewModel-Job hing in `Picking`.
- **Rule:** Ein Callback, auf den ein ViewModel-Job wartet, liefert in einen Holder, der die Recreation überlebt (`viewModel { }` im selben Store). Offene Warteschlangen schließt `onCleared`, nicht `onDispose` – `onDispose` läuft auch bei der Recreation und würde das Ergebnis wieder verwerfen.

## Owner-Transfer betrifft alle Verwendungen und ausführbaren Abfragen

**2026-12-03 · PR #326, B1/S1.** `github_owner` wurde als reiner Board-Schlüssel
behandelt, obwohl Skills ihn auch für persönliche Rückfragen und Merge-Erwähnungen
verwenden. Vor einer Owner-Umstellung alle Verwendungen und Vorlagen suchen,
Board-Owner vom menschlichen Empfänger trennen und die Kombination aus Org-Board
und persönlichem Login prüfen. Bis dahin bleibt die Umstellung gesperrt.

Eine Transfer-Inventur beginnt mit einer repo-weiten Suche nach altem Owner und
Project-Nummer, einschließlich ausführbarer Befehlsvorlagen. Bei GraphQL reicht
Textersatz nicht: `user`/`organization` und der zugehörige Ergebnispfad müssen zum
Ziel passen. Konkrete Fundstellen und lesende Nachprüfungen im Runbook nennen.

## Ein offener Zwischenzustand hat genau eine Auflösung

- **Mistake:** `loadProfile()` setzte „Ergebnis unklar“ auf `Idle`, behielt aber die Vorschau: Das lokale Bild lag mit „noch nicht gespeichert“ über dem Server-Avatar. Der Vergleich „hat sich etwas geändert“ nutzte außerdem die angezeigte Version, die sich während des offenen Zustands weiterbewegen kann.
- **Rule:** Jeder Weg, der einen Zwischenzustand (`Uncertain`) auflöst, geht durch dieselbe Funktion, die auch die Begleitdaten (Vorschau, temporäre Datei) auflöst. Den Ausgangswert für den Vergleich beim Start der Aktion merken, nicht später aus dem State lesen.

## Eine widerlegte Zahl nicht als aktuell zeigen

**PR #348, Review Punkt 4.** Nach der Ablehnung „voll" und fehlgeschlagenem
Neuladen stand die alte Zahl (11/12) neben 마감. Widerspricht der Server den
geladenen Daten, gelten abgeleitete Werte erst nach einem erfolgreichen Neuladen
wieder; ein Test prüft den **angezeigten** Wert, nicht nur den Zustand.

## `ui`-Tickets nicht ohne Figma-Zugriff bauen

**PR #348.** Ohne Figma-MCP entstand die UI aus vorhandenen Komponenten und
selbst formulierten Texten und wich in Aufbau, Zuständen und Texten von den
abgenommenen Frames ab. Fehlt der Zugriff, das **vor dem PR** im Ticket melden;
Layout und Texte nicht nachempfinden.

## Optimistic Updates: Erfolg und Fehler nach derselben Regel

**PR #358, Review Punkt 2.** Bei mehreren laufenden Speichervorgängen fasste der
Erfolgszweig die UI erst nach dem letzten an, der Fehlerzweig sofort. Ein früher
Fehler ließ den Schalter springen und die Fehlerzeile trotz gespeichertem Wert
stehen. Nur der letzte Vorgang der Warteschlange setzt Wert und Fehler; ein Test
prüft auch den Zwischenstand.

### Übersetzungen für Bildzustände (#350)

- **Mistake**: Ein Default-Getter mit Sprachabfrage verdeckte fehlende Übersetzungen und enthielt eine nicht auswählbare Sprache.
- **Rule**: Neue Texte als Pflichtfeld in AppStrings deklarieren, in jeder unterstützten Sprache implementieren und im Vollständigkeitstest prüfen.

### Lokale iOS-Overrides bei Umgebungsmatrizen erhalten
- **Mistake**: Die ST-/PROD-Konfliktprüfung lief auch für implizites dev und blockierte mit vorhandener LAN-Konfiguration sämtliche Gradle-Aufrufe, einschließlich Android.
- **Rule**: Lokales dev behält seine `.env`-Overrides und Defaults. Nur explizites ST/PROD gegen die versionierte Matrix prüfen; dev mit LAN-Override und widersprüchliches ST/PROD als echte Gradle-Regressionstests abdecken.

### Xcode-Schemes und Distributions-Lanes gemeinsam ändern
- **Mistake**: PR #320 ersetzte die Configuration `Release` durch ST/PROD, die fastlane-Lanes bauten aber weiter `iosApp` / `Release`. `ios-testflight` und `ios-appstore` waren damit nach dem Merge blockiert; der PR-Check bemerkte es nicht.
- **Rule**: Wer Schemes, Configurations oder die Umgebungsmatrix ändert, passt Lanes und `distribute.yml` im selben PR an. `tests/test_ios_distribution.py` prüft die Zuordnung ohne Signierung oder Upload.

### Asynchrone Sitzungswechsel an Anfrage und Speicherung absichern (#407)
- **Mistake**: Der Refresh-Handler prüfte die Sitzung erst beim Refresh, nicht an der ursprünglichen Anfrage; Vergleich, Dekodierung und zwei Schreibzugriffe waren getrennt. Ein spätes 401 der alten Sitzung refreshte mit dem Token der neuen Anmeldung, ein Logout zwischen Lesen und Schreiben ließ sich überschreiben.
- **Rule**: Bei jeder asynchronen Antwort, die Sitzungszustand schreibt, beide Stellen schützen: die Sitzung der Originalanfrage (aus ihrem gesendeten Header) und das Speichern der Antwort. Antwort zuerst dekodieren, dann Token-Paar per Compare-and-Swap unter demselben Lock wie Login und Logout ersetzen. Regressionstest mit Sitzungswechsel mitten im Aufruf; Pfade mit Geräte-Token nie loggen.

### Optimistische Meldungen an den Server brauchen einen Nachholweg (HDT-86)
- **Mistake**: Ein offline geöffneter Push blieb auf dem Server ungelesen: Der Tipp war verbraucht, das fehlgeschlagene Ergebnis von `markRead` wurde ignoriert, und „erneut versuchen“ lud nur den Inhalt.
- **Rule**: Wer ein Ergebnis bewusst nicht anzeigt, merkt sich trotzdem den Fehlschlag und holt ihn nach, sobald der Server wieder antwortet; nur für dasselbe Mitglied, mit Test für Logout vor dem Retry. Navigationslogik gehört nicht direkt in `App.kt`, sondern in eine testbare Funktion (`NotificationTapEffectTest`).

### Neuladen und Speichern derselben Liste gegeneinander absichern (HDT-288)
- **Mistake**: `refresh()` ersetzte die ganze Liste samt `respondingTo`. Eine Ladeantwort von vor dem Speichern machte die bestätigte RSVP-Antwort wieder unbeantwortet und gab die Tasten während des Speicherns frei. Erst der neue „Erneut versuchen“-Knopf machte das leicht auslösbar.
- **Rule**: Wer neben einer bedienbaren Liste ein Neuladen anbietet, behält beim Übernehmen alles, was seit dem Start des Ladens geändert wurde, und lässt nur die jüngste Ladeantwort schreiben. Test mit zurückgehaltener Lade- und Speicherantwort, nicht nur nacheinander.
