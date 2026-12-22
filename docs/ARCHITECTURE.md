# KinderRead architecture and health check

This document describes how KinderRead is built and how it keeps a child's data safe.
It is also a **health check**: every diagram and rule below states something that must be
true of the code. The [checklist](#7-health-check-checklist) at the end says how to verify each one.
If a change makes any of it untrue, update this file in the same commit (see `CLAUDE.md`).

Last verified against `main`: 2026-12-13 (story mode and cleaner letter sounds merged). Sections 6 and 7
verified 2026-12-22 (Check pipeline).

---

## 1. System context

KinderRead is a single offline Android app. It has no server, no accounts and no network access.
The only things it talks to are parts of the phone itself.

```mermaid
flowchart LR
    child([Child]) -- taps, swipes, traces --> app
    parent([Parent]) -- installs APK, installs English voice --> phone

    subgraph phone [Android phone]
        app[KinderRead app<br/>app.kinderread]
        tts[System text-to-speech engine<br/>e.g. Google Speech Services]
        prefs[(SharedPreferences<br/>rescue_progress.xml<br/>private to the app)]
        settings[System TTS settings screen]
    end

    app -- "speak(text) / playEarcon(clip)" --> tts
    app -- "best stars per mission id" --> prefs
    app -. "only if no English voice:<br/>ACTION_INSTALL_TTS_DATA" .-> settings

    internet((Internet)):::offline
    app x--x internet
    classDef offline stroke-dasharray: 5 5,color:#999
```

There is deliberately **no** arrow to the internet. The app does not declare the
`INTERNET` permission, so Android will not let it open a network connection.

---

## 2. Code structure

Kotlin + Jetpack Compose, one activity, one ViewModel, no dependency-injection framework.
`minSdk 24`, `targetSdk 36`. Dependencies are AndroidX core, activity, lifecycle and Compose only
(`gradle/libs.versions.toml`); there are no analytics, ads, crash-reporting or network libraries.

```mermaid
flowchart TB
    subgraph ui [ui/ : Jetpack Compose screens]
        App[App.kt<br/>screen switch + Back]
        Home[HomeScreen<br/>Rescue HQ story map]
        StoryUI[StoryScreens + Balloons<br/>story page, party]
        Reader[ReaderScreen + WordCard<br/>Practice decks]
        Mission[MissionScreens<br/>briefing, match, complete]
        Build[BuildScreen<br/>fix-it tiles]
        Trace[TraceScreen<br/>letter tracing]
        House[PupHouseScreen]
    end

    VM[ReaderViewModel<br/>screen state, runs, stars]

    subgraph game [game/ : pure game logic]
        Missions[Missions<br/>15 missions]
        Stories[Stories<br/>5 stories x 3 chapters]
        MissionRun[MissionRun]
        BuildRun[BuildRun]
        TraceRun[TraceRun + TraceGrader]
        PupHouse[PupHouse<br/>crew + treats]
        Store[ProgressStore]
    end

    subgraph data [data/ : pure content]
        Decks[Decks<br/>7 decks]
        Factory[CardFactory]
        Phonics[Phonics<br/>sound table]
        Card[ReadingCard / Part / Deck]
    end

    subgraph speech [speech/]
        Speaker[Speaker<br/>wraps TextToSpeech]
        Clips[PhonicsClips<br/>32 res/raw .ogg]
    end

    Main[MainActivity] --> App
    App --> Home & StoryUI & Reader & Mission & Build & Trace & House
    ui --> VM
    VM --> Missions & Stories & MissionRun & BuildRun & TraceRun & Store
    Stories --> Missions
    House --> PupHouse
    Missions --> Decks
    Decks --> Factory --> Phonics
    VM --> Speaker --> Clips
    Store --> Prefs[(SharedPreferences)]
```

| Layer | Rule | Why |
|-------|------|-----|
| `data/`, `game/` (except `ProgressStore`) | Plain Kotlin, no Android imports | Unit-testable on the JVM without a phone |
| `ReaderViewModel` | The only place that holds screen state and talks to `Speaker` and `ProgressStore` | Survives rotation; one source of truth |
| `ui/` | Draws state and forwards taps; no game rules | Rules stay testable |
| `speech/Speaker` | The only user of `TextToSpeech` | Interrupted speech can't light up the wrong letter (generation counter) |

---

## 3. Screen flow

```mermaid
stateDiagram-v2
    [*] --> Home: app opens
    Home --> Practice: Practice words
    Home --> PupHouse: Visit the pup house
    Home --> StoryPage: tap an open story (intro read aloud)
    StoryPage --> Briefing: tap an open chapter / Play chapter N
    Briefing --> Playing: Start (MATCH)
    Briefing --> Building: Start (BUILD)
    Briefing --> Tracing: Start (TRACE)
    Playing --> Complete: 5 words done
    Building --> Complete: 5 words built
    Tracing --> Complete: 5 letters traced
    Playing --> StoryComplete: story finished
    Building --> StoryComplete: story finished
    Tracing --> StoryComplete: story finished
    Complete --> Briefing: Next chapter / Play again
    Complete --> StoryPage: Story / Back
    StoryComplete --> StoryPage: Next story
    StoryComplete --> Home: Stories / Back
    StoryPage --> Home: Back
    Practice --> Home: Back
    PupHouse --> Home: Back
    Briefing --> StoryPage: Back
    Playing --> StoryPage: Back (run discarded)
    Building --> StoryPage: Back (run discarded)
    Tracing --> StoryPage: Back (run discarded)
```

Back goes from a chapter to its story page and from everywhere else to Rescue HQ
(`ReaderViewModel.goBack`). Leaving mid-chapter throws the run away and saves nothing.
Story and chapter locks, the next chapter and the balloon party are worked out from the saved
stars (`game/Stories.kt`: `StoryProgress`, `Stories.earnsParty`), so story mode stores nothing new. Speech stops whenever the app goes to the background
(`MainActivity.onStop`).

---

## 4. Key workflows

### 4.1 Speaking a card (Practice)

```mermaid
sequenceDiagram
    actor Child
    participant Card as WordCard (UI)
    participant VM as ReaderViewModel
    participant S as Speaker
    participant TTS as System TTS engine

    Child->>Card: tap "Sound it out"
    Card->>VM: soundOut(card)
    VM->>S: soundOut(card)
    S->>S: new generation id, build steps<br/>(part, pause, part, pause, ..., whole word)
    loop each letter group
        S->>TTS: playEarcon("[phonics_c]") if a clip exists<br/>else speak("kuh")
        TTS-->>S: onStart(id) -> highlight that letter
    end
    S->>TTS: speak("cat")
    TTS-->>S: onDone(last id) -> clear highlight
```

Letter sounds come from 32 recorded clips (`res/raw/phonics_*.ogg`) registered as TTS earcons,
because a TTS voice says letter *names* ("em") instead of *sounds* ("mmm"). The clips are built
by `tools/phonics/build_clips.py` from the pinned sources in `tools/phonics/sources.json`: it removes
rumble, trims silence and breath, adds 8 ms / 30 ms fades (no clicks) and sets every clip to the
same K-weighted loudness (-20 LUFS, peak -1 dBFS). Whole words and
sentences use the TTS voice. Sliding a finger along a sentence queues each word without
cutting the previous one off (`Speaker.followPart`).

### 4.2 Playing a mission and saving a badge

```mermaid
sequenceDiagram
    actor Child
    participant UI as Mission screen
    participant VM as ReaderViewModel
    participant Run as MissionRun / BuildRun / TraceRun
    participant Store as ProgressStore
    participant P as SharedPreferences

    Child->>UI: tap picture / tile / finish tracing
    UI->>VM: pick() / tapTile() / traceDone(accuracy)
    VM->>Run: isCorrect / fits / complete
    alt wrong
        Run-->>VM: mistakes + 1 (once per wrong choice)
        VM-->>Child: "Try again!"
    else 4th wrong tap on one word (build only)
        Run-->>VM: showHint, hintTile
        VM-->>Child: right tile glows, "Here's a hint! Find" + letter sound
    else right
        VM-->>Child: cheer, then next word
    end
    Note over VM,Run: after 5 rounds the run is finished
    VM->>Store: record(missionId, stars)
    Store->>P: putInt("stars_<missionId>", max(old, new))
    VM-->>Child: Chapter done (Next chapter), or the balloon party if the story is finished
```

Stars: match and fix-it missions give 3 stars for no slips, 2 for one or two, 1 otherwise
(`starsFor`). Tracing gives 3 stars at average neatness >= 0.92, 2 at >= 0.85, else 1.

### 4.3 Letter tracing grading (on the phone, nothing stored)

```mermaid
flowchart LR
    A[Finger strokes<br/>screen points] --> B[Scale to 60x80 grid]
    B --> C[Resample + stamp finger reach]
    L[Letter drawn to a<br/>glyph mask] --> D
    C --> D{Coverage >= 0.7<br/>and on-letter >= 0.8?}
    D -- yes --> E["traceDone(accuracy)"]
    D -- no --> F[Keep tracing]
```

Finger strokes live only in memory for the current letter and are discarded afterwards.

---

## 5. Security and privacy

KinderRead is for young children, so it follows a "collect nothing, send nothing" design.
This also keeps it simple to meet COPPA, GDPR-K and the Google Play Families policy later.

### 5.1 Data inventory

| Data | Where | Leaves the phone? | Personal? |
|------|-------|-------------------|-----------|
| Best stars per mission (`stars_<missionId>` ints) | `SharedPreferences` file `rescue_progress`, `MODE_PRIVATE` | Only through Android's own backup (see 5.4) | No: no name, age, voice, photo or device id |
| Current screen, deck, mission run | ViewModel memory | No | No |
| Finger strokes while tracing | Compose memory, current letter only | No | No |
| Text sent to speech | Fixed app content (words, stories, cheers) | Handed to the system TTS engine on the phone | No: the child never types or records anything |

The app never asks for the child's name, never uses the microphone or camera, and has no
free-text input.

### 5.2 Permissions workflow

```mermaid
flowchart TD
    A[Change adds a dependency<br/>or edits AndroidManifest.xml] --> B{Does the merged manifest<br/>add a uses-permission?}
    B -- no --> OK[OK to merge]
    B -- yes --> C{Is it INTERNET, RECORD_AUDIO, CAMERA,<br/>location, contacts, storage, AD_ID?}
    C -- yes --> STOP[Stop. Needs the person's explicit approval<br/>and updates to sections 1, 5 and REQUIREMENTS.md]
    C -- no --> D[Document it in 5.1/5.3, then merge]
```

Current state: **no `<uses-permission>` in `AndroidManifest.xml`.** The only manifest entry
that reaches outside the app is a `<queries>` block for the `TTS_SERVICE` intent, which Android 11+
needs so the app can bind to the speech engine.

### 5.3 Trust boundaries

```mermaid
flowchart LR
    subgraph sandbox [KinderRead app sandbox]
        code[App code]
        res[Bundled content<br/>decks, stories, emoji, .ogg clips]
        prefs[(rescue_progress prefs)]
    end
    subgraph os [Android OS]
        tts[TTS engine<br/>separate app]
        backup[Android backup]
        set[Settings: install voice]
    end
    code -->|fixed text only| tts
    prefs -.->|allowBackup=true| backup
    code -.->|one button, only when voice missing| set
```

| Boundary | Risk | Control |
|----------|------|---------|
| App -> TTS engine | Engine is a third-party app the parent chose | We send only fixed app text, never child input. Voice must be installed for offline use. |
| App -> Settings screen | A child could wander out of the app | Only shown when no English voice is installed. No browser links, store links or purchases anywhere in the app. |
| Prefs -> Android backup | Star counts copied to the parent's Google backup | Data is non-personal. See open item H1. |
| Bundled audio | A clip with a licence that forbids paid use, or a clip that is a real person's voice | Single letters: nemophones, CC0. Letter teams (ai ee oa oo sh ch th ng): Phonics Studio takes from Apache-2.0 / MIT voice models, no cloned real voice. Each source and licence is listed in `tools/phonics/sources.json`. See H2. |
| Pictures | Emoji drawn by the phone's font, no bundled third-party art | Keep it that way, or use art we own. |

### 5.4 Open items (known gaps)

| Id | Item | Status |
|----|------|--------|
| H1 | `android:allowBackup="true"` lets Android back up the star counts. Harmless today (no personal data), but set `allowBackup="false"` or add `dataExtractionRules` before any personal data is stored. | Open |
| H2 | Phonics clips were made with the MBROLA us1 voice (non-commercial licence). Replaced with CC0 and Apache-2.0/MIT clips (see 5.3). Before a store release, re-check the model licences named in Phonics Studio's AUDIO-LICENSES.md. | Fixed |
| H3 | Release build has `isMinifyEnabled = false` and no signing config; only debug APKs exist. Needed before a store release. | Open, blocks release |
| H4 | The "install voice" button opens system Settings without a parental gate. Play Families prefers a grown-up check before leaving the app. | Open |
| H5 | `releases/KinderRead-games.apk` is a debug-signed APK committed to the repo (force-added past `.gitignore`). Fine for family testing; never ship it as a release. | Accepted |
| H6 | No Gradle dependency verification (`gradle/verification-metadata.xml`). The Check pipeline confirms the Gradle wrapper is genuine, but the Gradle download has no checksum. Versions are pinned in `libs.versions.toml`, but downloaded artifacts aren't hash-checked. | Open |

### 5.5 Threat model (STRIDE)

Update this table whenever a change adds data, a permission, a dependency, an exported
component, an intent out of the app, or bundled third-party content.

| Threat | Where it could happen | Today's exposure | Control |
|--------|-----------------------|------------------|---------|
| **S**poofing | Another app pretending to be the TTS engine | Low: the parent picks the system engine | We send it only fixed app text |
| **T**ampering | Editing `rescue_progress` prefs on a rooted phone | Low: only star counts change | Values are clamped by `max`; nothing trusts them for security |
| **R**epudiation | n/a | None: no accounts or transactions | n/a |
| **I**nformation disclosure | Backups, logs, TTS engine | Low: no personal data exists | No child data stored or logged; H1 tracks backup |
| **D**enial of service | Speech engine missing or slow; malformed deck data | Medium for UX | `NEEDS_VOICE_DATA` banner, clip fallback to text, `require` checks in `CardFactory` with unit tests |
| **T**ampering (pipeline) | A hijacked build action, or a stranger's pull request | Low | Actions pinned to exact commits, read-only token except in the publish job, pull requests get checks only |
| **I**nformation disclosure (signing key) | The pipeline, or anyone who can push | Medium: someone with push access could change a workflow to read the key | Only the sign job gets the key, and it runs no Gradle, library or repo code. Only the person and Claude can push. Never used for a store release. |
| **E**levation of privilege | Exported components, intents | Low: only the launcher activity is exported; no permissions | Keep it that way (health check 1) |


---

## 6. Build, test and delivery

Pipelines are GitHub Actions, steered by `config/pipelines.yml`. Design and later phases:
`docs/specs/2026-12-22-pipelines-design.md`. Check and Phone build exist; numbered family releases
come in phase 3.

### 6.1 From a push to the phone

```mermaid
flowchart LR
    dev[Claude edits code + docs<br/>on a claude/ branch] --> push[Push to GitHub]
    cfg[(config/pipelines.yml)] -.-> check
    push --> check["Check pipeline<br/>settings, health check, unit tests,<br/>lint, build, APK inspection"]
    check -->|fails| dev
    check -->|"passes, and a claude/ branch<br/>changed the app"| sign["Sign job<br/>has the key, runs no app code"]
    key[(SIGNING_KEYSTORE<br/>GitHub secret)] -.-> sign
    sign -->|signature matches| pub["Publish job<br/>one test build per branch"]
    pub --> chat[APK attached in the project chat]
    chat --> phone[Person tests on a real phone]
    phone -->|person approves| main[Push to main]
    main --> check
```

| Piece | Job |
|-------|-----|
| `.github/workflows/check.yml` | Says when the checks run and in what order. Read-only token, no secrets. |
| `.github/workflows/phone-build.yml` | Signs the APK Check built, compares its certificate, publishes it as a pre-release. |
| `tools/pipeline/phone_plan.py` | Build number, version name, change list, and whether a phone build is wanted. |
| `config/pipelines.yml` | Every setting, with its allowed values. |
| `tools/pipeline/settings.py` | Validates the settings; a mistake stops the run and names the line. |
| `tools/pipeline/health.py` | Health checks 1 to 7 and 11 below, plus a scan for secrets. |
| `tools/pipeline/docs_check.py` | Notices app changes without a docs change. |
| `tools/pipeline/inspect_apk.py` | Reads the finished APK: package, permissions, size. |

The APK from a Check run is signed with a throwaway key, so it won't install over the app on the
phone. It isn't kept on GitHub when the repo is public and the app uses show names.

Build numbers are minutes since 2026-01-01, so any newer pipeline build installs over any older one,
from any branch. A PC build has number 1 and won't install over a pipeline build.

### 6.2 The signing key

Android installs an update only when it has the same signature as the app on the phone; otherwise
the app must be uninstalled, which wipes the stars. Family builds are signed with the debug key from
the person's PC (`%USERPROFILE%\.android\debug.keystore`). Only the person handles that file.

To add it to GitHub (once, or after replacing it):

1. In PowerShell on the PC, copy the key as text:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\.android\debug.keystore")) | Set-Clipboard
   ```
2. On GitHub: Settings, Secrets and variables, Actions, New repository secret. Name it
   `SIGNING_KEYSTORE` and paste.
3. Keep a copy of `debug.keystore` somewhere safe off the PC.

Debug keystores all share the password `android`, so the file itself is the secret. The pipeline
stops if the certificate differs from `signing.certificate_sha256` in `config/pipelines.yml`. Without
the secret, checks still run and the phone build is skipped with a warning. A store release needs its
own key, never this one (H3).

### 6.3 Tests

Unit tests (JUnit, JVM only) live in `app/src/test`: 54 tests covering card building, decks,
phonics clip mapping, mission rounds, fix-it rounds and hints, stories and trace grading. The
pipeline's own tests are in `tools/pipeline/tests`.

---

## 7. Health check checklist

Run these before merging any change. Each line should stay true; if one is intentionally
changed, update the matching section above and `REQUIREMENTS.md` in the same commit.

The Check pipeline runs 1 to 8 and 11 on every push. To run the code checks yourself:
`pip install -r tools/pipeline/requirements.txt`, then `python tools/pipeline/health.py`. The rules
live in that script; the commands below show what each one looks for.

Commands run from the repo root (Git Bash, WSL or Linux shell).

1. **No permissions.** Expected: no output. On the PC also check the built APK with
   `aapt2 dump permissions app-debug.apk` (or Android Studio's merged manifest view).
   ```sh
   grep -n "uses-permission" app/src/main/AndroidManifest.xml
   ```
2. **No network, analytics or ads libraries.** Expected: no output.
   ```sh
   grep -rnE "okhttp|retrofit|ktor|firebase|analytics|crashlytics|ads" gradle/libs.versions.toml app/build.gradle.kts
   ```
3. **No network code.** Expected: no output.
   ```sh
   grep -rnE "java\.net|HttpURLConnection|URL\(|WebView" app/src/main/java
   ```
4. **Only star counts are stored.** Expected: only the two lines in `ProgressStore.kt`.
   ```sh
   grep -rnE "getSharedPreferences|putString|putInt|openFileOutput|androidx\.room|androidx\.datastore" app/src/main/java
   ```
5. **No child input is captured.** Expected: no output.
   ```sh
   grep -rnE "TextField|SpeechRecognizer|MediaRecorder|Camera" app/src/main/java
   ```
6. **Only our own pup crew (no Paw Patrol names).** Expected: no output.
   ```sh
   grep -rniE "paw patrol|chase|marshall|skye|rubble|rocky|zuma|ryder|everest" app/src
   ```
7. **Pure logic stays pure.** Expected: only `ProgressStore.kt`.
   ```sh
   grep -rlE "^import android" app/src/main/java/app/kinderread/data app/src/main/java/app/kinderread/game
   ```
8. **Unit tests pass** in the Check pipeline (54 today, including `PhonicsClipsTest`, which keeps clip keys in sync).
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
9. **Docs are current.** Every feature in the app is in `REQUIREMENTS.md`, the diagrams above
   match the code, and the "Last verified" line at the top is updated.
10. **Open items reviewed.** Table 5.4 still lists every known gap, and the STRIDE table in 5.5 matches the app.
11. **No dynamic versions.** Expected: no output.
   ```sh
   grep -nE '"[^"]*\+"' gradle/libs.versions.toml app/build.gradle.kts
   ```
