# Release Automation — Runbook

Label-driven GitHub Releases with generated notes, on two tracks: **staging**
and **production**. Both draft off `main` — `develop` is retired and the branch
no longer exists. Built on
[Release Drafter](https://github.com/release-drafter/release-drafter).

Everything here is checked against the workflows in `.github/`. When this file
and a workflow disagree, **the workflow wins** and this file gets fixed in the
same PR — that is CLAUDE.md rule 13, and this runbook has been on the losing
side of it before (see [Troubleshooting](#troubleshooting)).

## Mobile release policy

Apply the [project decision](docs/product/decisions.md) before publishing a
staging or production draft.

- **Backend-only fix** — deploy the server only. Skip the mobile release,
  TestFlight build and app version bump.
- **App bugfix** — use the next available patch on `0.13.x`, for example
  `0.13.2`, then `0.13.3`.
- **Move to `0.14.0`** — wait for Jin’s explicit approval. Release Drafter
  can suggest a minor bump based on a feature label. If that happens, pause
  before publishing and check the intended version with Jin.

## The loop

```
merge a PR   →  autolabeler labels it from the PR title
             →  both drafts refresh (nothing tagged, nothing built)

ready to ship?
   1. Publish the draft      → creates the tag + the note.  No build.
   2. Merge the version-sync PR
   3. Actions → Distribute   → the build reads the new tag
```

Three separate acts. Steps 1 and 3 are both deliberate and both manual; the
automation never joins them for you.

## One release, one note

**Every distribution gets a published GitHub release note first — staging and
production alike.** Publish the draft, *then* dispatch the build.

The [member announcement](#member-announcement) comes later, once the
version is publicly available in a store.

Publishing costs nothing. `distribute.yml` runs on `workflow_dispatch` only, so
creating the tag starts no build and spends no runner minutes. There is no
situation in which skipping it saves anything.

The order matters because the build reads its version from the tag:

```
Publish draft  →  tag vX.Y.Z-st now exists
               →  Actions → Distribute → ios-testflight
               →  git describe finds the new tag
               →  TestFlight shows X.Y.Z (<run number>)
```

Dispatch a build without publishing first and it silently inherits the previous
tag. That is not hypothetical. Builds **76, 77, 78 and 79** all reached
TestFlight as marketing version **0.7.1** with materially different content — 76
had none of the registration fixes, 79 had all of them — telling them apart
required reading the build number. Twenty-three merged PRs went to testers with
no note saying what had changed.

If you are about to dispatch a build and the top draft is empty, that is the
signal that the last publish already covered `main` — not a reason to skip the
step.

## Publishing a release

**Before you publish**

- [ ] The proposed tag follows the [mobile release policy](#mobile-release-policy),
      including the numeric version of any `-st` tag.
- [ ] The draft's version is above everything already shipped —
      `git describe --tags --abbrev=0 origin/main` shows what a build would use
      *right now*, and the new tag must sort above it.
- [ ] The notes read as a changelog, not a commit dump. Edit them; the drafter's
      output is a starting point, not the deliverable.
- [ ] Nothing sits in the uncategorised block above `## 🚀 Features` — an entry
      there means its PR carries no category label (see
      [Labels](#how-the-version-is-decided-labels)).

**Publish**

1. **Releases** tab → the relevant draft is at the top with its computed version
   and categorised notes.
2. Review and edit. This is the last cheap moment to fix wording.
3. **Publish release.** This creates the tag and publishes the note. It starts
   **no build** — no tag and no push triggers `distribute.yml`.
4. `version-sync` opens a PR bumping Android `versionName` to match. **Merge
   it.** No status checks are required on `main`, so `gh pr merge <n> --squash`
   goes through immediately; still let `pr-check` finish if you can.
5. **Actions → Distribute → Run workflow**, pick the lane. The build resolves
   its marketing version from the tag you just created.

**After the build**

- [ ] `git describe --tags --abbrev=0 origin/main` equals the version you meant
      to ship.
- [ ] The store/TestFlight entry shows that version, with the run number as the
      build number.

## Member announcement

The release owner writes one post per public version in the existing admin
portal ([HDT-304](https://hanmaum.atlassian.net/browse/HDT-304)). Copy this
checklist into the release record. Skip staging, TestFlight and test tracks.

**Before the first public post**, verify the [notification rules](docs/product/decisions.md)
in a test environment. The existing server can send a news push on publication.
Confirm that the server excludes release notes even when pinned and that other
notifications still follow their usual push rules.

| Unread items | Home bell | Dots on unread rows in the notification list |
|---|---|---|
| None | None | None |
| Release notes only | None | Purple |
| Other notifications only | Red | Red |
| Both kinds | Red | Purple for release notes, red for the rest |

Opening the list leaves the dots unchanged. Read the last regular notification
while a release note is still unread. The bell should clear and the release
note should keep its purple dot until read.

- [ ] Confirm the version, public release date and availability in each store.
      Compare the shipped changes with the previous public version on that
      platform and verify them against the related tickets.
- [ ] Look for the version under 소식 → 릴리스 노트 (`RELEASE_NOTE`). Create a post
      when the first platform goes live. If the other follows later, edit
      the same post and add its date. Keep the original date too.
- [ ] Select **Release Notes** (릴리스 노트). Tags are optional and have no
      effect on delivery. A regular notice can still send a push with any tag.
- [ ] Replace the placeholders below. Keep only available platforms and
      relevant sections. Write in friendly Korean (해요체), one or two short
      sentences per bullet. Omit internal IDs, commit titles and technical details.
- [ ] After publishing or editing, open 소식 → 릴리스 노트 in the Korean app.
      Check the category, phone icon with upward arrow, version, dates, platforms and wording.
      Read the bullets on a phone and try the paths to new features.
- [ ] Record the post link here → ____________________

**Title**

```text
앱 [버전] 업데이트 소식을 알려드려요
```

**Body**

```text
iOS · [년]년 [월]월 [일]일
Android · [년]년 [월]월 [일]일

새로운 기능
• 이제 [화면]에서 [버튼]을 누르면 [기능]을 이용할 수 있어요.

개선 사항
• [화면]에서 [달라진 점] 덕분에 [작업]이 더 쉬워졌어요.

오류 수정
• [상황]에서 [증상]이 나타나던 문제를 고쳤어요.
```

## How the version is decided (labels)

The next version is resolved from the labels on PRs merged since the last
release **on that track**. The highest bump wins; unlabeled PRs default to
**patch**. The autolabeler applies the label from your Conventional-Commit PR
title, so normal commit discipline drives the bump; a manual `major` / `minor` /
`patch` label on a PR overrides it.

| PR title (Conventional Commit) | Auto label | Note category | Bump (pre-1.0) |
|---|---|---|---|
| `feat!: …` / body has `BREAKING CHANGE` | `breaking` | 💥 Breaking Changes | **minor** (capped, see below) |
| `feat(scope): …` | `feature` | 🚀 Features | minor |
| `fix(scope): …` / `perf: …` | `fix` | 🐛 Fixes | patch |
| `chore/docs/style/refactor/test/ci/build: …` | `chore` | 🧹 Maintenance | patch |
| anything else, no label | — | *(uncategorised, top of the note)* | patch |

Note that `feat!:` gets `breaking` **only** — the `feature` pattern requires a
`:` straight after the scope, so the `!` form does not match it. That is why
`breaking` needs a category of its own; without one, the single most important
kind of change lands in the uncategorised block.

The configs also list `enhancement`, `bug`, `documentation`, `refactor`,
`dependencies`, `ci` and `perf` as accepted labels. Only the first three exist
in the repo — `refactor`, `dependencies`, `ci` and `perf` do **not**, so nothing
can ever carry them. They are harmless (an unmatched label matches nothing) but
do not read them as available; the autolabeler folds all of those PR types into
`chore` anyway. Create the GitHub label first if you want to apply one by hand.

### The 1.0.0 guard (pre-1.0 "zerover")

We are on the `0.x` beta line and **`1.0.0` is reserved for the first App Store
launch**. Every automatic bump — including breaking changes — is intentionally
**capped at `minor`**; nothing the automation does can jump to `1.0.0`. To
release `1.0.0`, publish a `v1.0.0` draft by hand at launch time.

**After 1.0.0 ships:** in both `.github/release-drafter-*.yml`, move the
`major` / `breaking` labels out of the `minor:` group into a real `major:` group
to restore standard SemVer.

## The two tracks

| | Staging | Production |
|---|---|---|
| Branch | `main` | `main` |
| Draft title | `ST-Release vX.Y.Z-st` | `PROD-Release vX.Y.Z` |
| Tag on publish | `vX.Y.Z-st` (pre-release) | `vX.Y.Z` |
| Config | `release-drafter-st.yml` | `release-drafter-prod.yml` |
| On publish | tag + note only | tag + note only |
| How it ships | `Distribute → ios-testflight` / `android-st` | `Distribute → ios-appstore` / `android-play` (bundle) / `android-prod` (Firebase APK) |

Both lines draft off the same branch and are kept apart by **tag shape** alone.
They share one ascending version base: `release-drafter-prod.yml` sets
`include-pre-releases: true`, so the prod line counts the `-st` releases too.

It used to be left at the default (false), on the idea that the prod line
deserved a base of its own. What that produced was a prod draft numbered
**below** what was already in TestFlight — `v0.6.0` while `v0.7.1-st` was live —
regenerated on every push to `main`. A production release must never be numbered
under what has shipped.

The staging config carries no such key, and must not: its action step passes
`prerelease: true`, and `include-pre-releases` has no effect in that case.

## Preparing an Android App Bundle for Google Play

1. Confirm the latest reachable production tag matches the synced Android
   versionName. Check the highest versionCode in Play before dispatching.
   The Distribute run number must exceed it. Always start a fresh run for a
   new bundle. Re-running an old job is rejected. ST keeps its separate input.
2. On main choose **Actions → Distribute → android-play** and approve the
   prod environment. This only builds a bundle. Firebase uses android-prod.
   The job verifies the upload certificate (HDT-289), package, version,
   production endpoints and approved PROD_PRIVACY_POLICY_URL.
3. Download the encrypted play-<run number> artifact within three days.
   Only the public PEM certificate PLAY_RECIPIENT_CERT belongs in the prod
   environment. Keep its matching private key on the release workstation.
   With OpenSSL 3 or newer, from the extracted artifact directory run

```bash
umask 077
dir="$HOME/.config/hanmaum/play-artifacts"
openssl cms -decrypt -binary -inform DER -in play.aab.cms \
  -recip "$dir/cert.pem" -inkey "$dir/key.pem" -out play.aab &&
  jarsigner -verify play.aab
```

4. Upload the verified file to [Play Console](https://play.google.com/console/)
   under **Test and release → Testing → Internal testing**. Confirm the package
   com.hanmaum.dn.mobile and compare the upload certificate with HDT-289.
   Test the installed build against PROD before considering promotion.
   See [Google’s test track guide](https://support.google.com/googleplay/android-developer/answer/9845334).

## Shipping production to the App Store

Publishing the `PROD-Release` draft only cuts the `vX.Y.Z` tag — it does **not**
submit to the App Store (CLAUDE.md prod-lane invariant). When you mean to ship:
**Actions → Distribute → Run workflow → `ios-appstore`** (gated by the `prod`
environment approval). The build derives its marketing version from the latest
`v*` tag via `git describe`.

The lane uploads the build; submitting it for review stays a manual step in App
Store Connect.

## Which iOS target builds what

The two iOS targets are started separately and never trigger each other.

| Target | fastlane lane | Scheme / configuration | Environment |
|---|---|---|---|
| `ios-testflight` | `beta` | `iosApp-ST` / `Release-ST` | `st` |
| `ios-appstore` | `release` | `iosApp-PROD` / `Release-PROD` | `prod` |

They are two apps, so a tester can keep both on one phone (HDT-262):

| | PROD | ST |
|---|---|---|
| Name | DN | DN TEST |
| Bundle ID | `com.hanmaum.dn.mobile.HanmaumDnApp` | `com.hanmaum.dn.mobile.ios.st` |
| Login scheme | `com.hanmaum.dn.mobile` | `com.hanmaum.dn.mobile.st` |
| Firebase file | `iosApp/Firebase/prod/` | `iosApp/Firebase/st/` |

URLs, realm and login redirect come from `config/environments.properties`. Between build and
upload, `scripts/verify-ios-ipa.py` reads them back out of the IPA; a missing or
foreign value, or the identity of the other app, stops the lane before anything is uploaded.
It also requires `iosApp/iosApp/PrivacyInfo.xcprivacy` with a reason for every
API listed in the script. When the app starts sending a new kind of personal data,
update that file and the App Privacy answers in App Store Connect together.

## Troubleshooting

Every row below actually happened in this repo.

| Symptom | Cause | Fix |
|---|---|---|
| Drafter is green on every run, draft never grows | `commitish` points at a branch that no longer exists — finding nothing to add is not an error | Check `commitish` in the config **first**; it must be `refs/heads/main` |
| TestFlight shows the same version for builds with different content | A build was dispatched without publishing a draft; `git describe` returned the old tag | Publish first — see [One release, one note](#one-release-one-note) |
| Prod draft keeps reappearing with a version below what shipped | `include-pre-releases` was false, so the base ignored every `-st` release | Already fixed; if it returns, check that key in `release-drafter-prod.yml` |
| `version-sync` fails: *GitHub Actions is not permitted to create or approve pull requests* | Repo setting is off | **Settings → Actions → General → Workflow permissions** → enable "Allow GitHub Actions to create and approve pull requests" |
| `version-sync` is green but nothing changed | Its no-downgrade guard skipped the run — the tag's version is not above the current `versionName` | Expected; only a real bump opens a PR |
| iOS build stops with *Choose iosApp-ST or iosApp-PROD* | The plain `Release` configuration was built; it has no environment | Build through the lanes, or pick `iosApp-ST` / `iosApp-PROD` in Xcode |
| An entry sits above `## 🚀 Features` with no category | Its PR has no label in any category | Label the PR and re-run the drafter (`Actions → Release Drafter → Run workflow`) |

## Files

- `.github/workflows/release-drafter.yml` — autolabels PRs, refreshes both
  drafts on every push to `main`, and can be dispatched by hand to refresh.
- `.github/workflows/version-sync.yml` — on publish, opens a PR aligning Android
  `versionName` with the tag. Has a no-downgrade guard.
- `.github/release-drafter-st.yml` / `-prod.yml` — per-track config.
- `.github/workflows/distribute.yml` — every lane is a manual
  `workflow_dispatch`; no push and no tag starts a build.
- `iosApp/fastlane/Fastfile` — the `beta` and `release` lanes behind the two iOS
  targets.
- `scripts/verify-ios-ipa.py` — checks the environment inside an IPA.

## Caveats / things to watch

- **`version-sync` needs the PR permission.** It pushes a bot branch and opens a
  PR — `main` carries a ruleset requiring pull requests, so it cannot commit
  directly. See the Troubleshooting row above.
- **Labels must exist before you apply one.** Four names in the configs
  (`refactor`, `dependencies`, `ci`, `perf`) have no GitHub label behind them.
- **No status checks are required on `main`.** The ruleset requires a PR and
  zero approvals, so `gh pr merge --auto` merges immediately rather than
  waiting. To merge on green:
  `gh pr checks <n> --watch --fail-fast && gh pr merge <n> --squash --delete-branch`.
- **First run on a track.** With no release yet, the drafter starts from `0.0.0`
  plus the first bump. Seed the line by publishing the first draft with the
  version you actually want.
