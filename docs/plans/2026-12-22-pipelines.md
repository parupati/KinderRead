# Pipelines implementation plan

**Goal:** build the pipelines in `docs/specs/2026-12-22-pipelines-design.md`, one phase at a time.
Each phase is shown to the person before the next, and reaches `main` only with their OK.

**How it fits together:** `.github/workflows/` says when things run. The logic is small Python
scripts in `tools/pipeline/`, tested without Android. `config/pipelines.yml` holds the settings.

**Constraints:** actions pinned to a full commit and owned by GitHub or Gradle; `contents: read`
unless a job publishes; event values reach scripts through `env`, never pasted into `run`.

## Phase 1: Check

- [x] `settings.py`: strict validation, errors name the line, outputs for later jobs
- [x] `health.py`: health checks 1 to 7 and 11, plus a secrets scan; `--show-names` for the public guard
- [x] `docs_check.py`: warns or blocks when app code changed without docs
- [x] `inspect_apk.py`: package name, permissions and size of the finished APK
- [x] `.github/workflows/check.yml`
- [x] Green on GitHub
- [x] Broken on purpose, each stops the run (2026-12-22): failing test, library that brings permissions, misspelled setting

## Phase 2: Phone build

- [ ] The person adds the signing key as GitHub secrets and keeps an offline backup
- [ ] `version_name` setting; build number = minutes since 2026-01-01, so newer always installs over older
- [ ] Separate signing job (`apksigner`, no repo build code); compare with the expected fingerprint
- [ ] Publish one pre-release per branch; refuse in a public repo with show names; delete after `keep_days`
- [ ] Prove Claude can fetch the APK from GitHub and attach it in chat without the laptop
- [ ] Done when it installs over the current app and the stars are still there

## Phase 3: Family release

- [ ] Same signing job from `main`; numbered release with the change list; keep the last `keep_last`
- [ ] Nothing is released when Check fails
- [ ] Remove the APKs from `releases/` and update `CLAUDE.md`, `README.md` and H5

## Phase 4: Upkeep and letter sounds

- [ ] Monthly library proposals, never merged automatically; monthly Check on `main`
- [ ] On-demand clip rebuild with a listening page

## Review focus

- A brand-new branch has no "before" commit: the docs check compares with `main`.
- YAML reads a bare `off` as false: settings keep it as the word `off`.
- A pull request from this repo must not run everything twice.
- A failed scan must not print the secret it found: it prints the place only.
