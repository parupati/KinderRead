# Pipelines: spec and design

**Status:** approved by madhukar on 2026-12-22, with every recommendation below.
Requirements are `PL-1` to `PL-9` in `REQUIREMENTS.md`. Plan: `docs/plans/2026-12-22-pipelines.md`.

**Goal.** Every KinderRead change is checked, built, signed and delivered by GitHub Actions,
steered by one settings file. The person's PC stops being part of the process.

## Decisions

| # | Decision | Chosen | Why |
|---|----------|--------|-----|
| 1 | Repo visibility | Private (the person switches it in GitHub settings) | Unmerged town branches use the TV-show pup names, approved for private family use only (S-10). |
| 2 | Signing key | Reuse the debug key from the person's PC, as a GitHub secret | Every APK shared up to 2026-12-22 has that signature. Another key forces an uninstall, which wipes the stars. |
| 3 | Family release trigger | Every push to `main` | The person already approves a change before it reaches `main`. |
| 4 | Test APK from a work branch | Automatic when app code changes | There is always a current build to try. |
| 5 | Library updates | Monthly proposal, never merged automatically | A new version could add a permission or network code. |
| 6 | APKs in `releases/` | Stop after the first pipeline release works | Each adds about 10 MB to the repo for good. |
| 7 | Play Store pipeline | Not now | Blocked by S-8 and S-10. A new personal Play account also needs 12 testers for 14 days. |

## Pipelines

| Pipeline | Starts when | What it does | Phase |
|----------|-------------|--------------|-------|
| Check | Any push or pull request | Health check, unit tests, lint, docs check, APK build, APK inspection | 1 |
| Phone build | Check passes on a `claude/` branch with app changes | Signs the APK, publishes it as a test build, replaces that branch's last one | 2 |
| Family release | Check passes on `main` | Signs the APK, publishes a numbered release with a plain-words change list | 3 |
| Upkeep | Monthly or on demand | Proposes library updates, re-runs every check on `main` | 4 |
| Letter sounds | On demand | Rebuilds the clips and makes a listening page; never replaces clips itself | 4 |
| Store release | Not built | Reserved | None |

## Settings

All adjustable behaviour is in `config/pipelines.yml`, documented there and validated on every run.
Each phase adds its own section, so a setting never exists before it does something. Planned:
`version_name`, `phone_build` (enabled, branches, when, keep_days), `family_release` (enabled, when,
keep_last), `upkeep`, `letter_sounds`.

**Fixed on purpose**, with no setting to turn them off: unit tests; no permissions in the finished
APK except AndroidX's internal one; no network, ads or analytics code; no secrets in the repo; show
names never in a public or store build.

## Security

| What could go wrong | Protection |
|---------------------|------------|
| Signing key leaks | GitHub secret only. Used in a separate signing step that runs no Gradle, library or repo build code. |
| Signing key is lost | The person keeps one offline backup. |
| A stranger's pull request runs code | Checks only: no secrets, no publishing. |
| A third-party action is hijacked | Only GitHub's and Gradle's own actions, each pinned to an exact commit. |
| The pipeline token is misused | Read-only by default; only the publish step may write releases. |
| A fake or damaged APK is published | The signature is compared with the expected fingerprint first. |
| Someone with push access changes a pipeline | Not fully prevented. Only the person and Claude can push; history shows every change. |

## Known limits

- On GitHub Free, branch rules and approval gates work only in public repos. In a private repo a bad
  push to `main` can land, but the pipeline won't release it.
- Private repos get $12 of build time a month (about 2,000 Linux minutes). With no payment method,
  builds stop rather than charge.
- Downloads from a private repo need a GitHub sign-in; APKs are also attached in the project chat.
- Pipeline builds (from phase 2) have higher build numbers than PC builds, so a PC build won't
  install over one.
- Android developer verification goes global in 2027. Whether it accepts this debug key is unconfirmed.

## Approaches considered

- **GitHub Actions with a settings file in the repo (chosen).** Lives beside the code; settings have history.
- **The PC as build machine.** Needs the PC on; GitHub advises against self-hosted runners on public repos.
- **Codemagic or Bitrise.** Another company would hold the code and signing key.
