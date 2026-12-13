# KinderRead architecture and health check

This document describes how KinderRead is built and how it keeps a child's data safe.
It is also a **health check**: every diagram and rule below states something that must be
true of the code. The [checklist](#7-health-check-checklist) at the end says how to verify each one.
If a change makes any of it untrue, update this file in the same commit (see `CLAUDE.md`).

Last verified against `main`: 2026-12-13 (level map, bonus rounds, family-build pup names).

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
        Home[HomeScreen<br/>Rescue HQ level map]
        BonusUI[BonusScreens + Balloons<br/>gift-box rounds, party]
        Face[PupFace<br/>drawn pups]
        Reader[ReaderScreen + WordCard<br/>Practice decks]
        Mission[MissionScreens<br/>briefing, match, complete]
        Build[BuildScreen<br/>fix-it tiles]
        Trace[TraceScreen<br/>letter tracing]
        House[PupHouseScreen]
    end

    VM[ReaderViewModel<br/>screen state, runs, stars]

    subgraph game [game/ : pure game logic]
        Missions[Missions<br/>15 missions]
        Levels[LevelMap<br/>60 levels]
        Bonus[NumberRun / CatchRun / PopRun]
        Crew[Crew<br/>pup names, one place]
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
    App --> Home & BonusUI & Reader & Mission & Build & Trace & House
    ui --> VM
    VM --> Levels & Bonus & MissionRun & BuildRun & TraceRun & Store
    Levels --> Missions --> Crew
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
    Home --> Briefing: tap an open challenge level (story read aloud)
    Home --> Bonus: tap an open gift-box level
    Briefing --> Playing: Start (MATCH)
    Briefing --> Building: Start (BUILD)
    Briefing --> Tracing: Start (TRACE)
    Playing --> LevelComplete: 5 words done
    Building --> LevelComplete: 5 words built
    Tracing --> LevelComplete: 3 letters traced
    Bonus --> LevelComplete: bonus done
    LevelComplete --> Briefing: Next level / Play again (challenge)
    LevelComplete --> Bonus: Next level / Play again (gift box)
    LevelComplete --> Home: Map / Back
    Practice --> Home: Back
    PupHouse --> Home: Back
    Briefing --> Home: Back
    Playing --> Home: Back (run discarded)
    Building --> Home: Back (run discarded)
    Tracing --> Home: Back (run discarded)
    Bonus --> Home: Back (run discarded)
```

Back always returns to the level map (`ReaderViewModel.goBack`). Leaving mid-level throws the
run away and saves nothing. The map (`game/Levels.kt`) is built from a fixed seed, so level N is
always the same game; locks, the current level and pups at home are worked out from the saved
stars, so the map stores nothing but stars. Speech stops whenever the app goes to the background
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
    Store->>P: putInt("stars_level-<N>", max(old, new))
    VM-->>Child: Level N done: stars, balloons, maybe a new pup, Next level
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
| Best stars per level (`stars_level-<N>` ints, 0 to 3) | `SharedPreferences` file `rescue_progress`, `MODE_PRIVATE` | Only through Android's own backup (see 5.4) | No: no name, age, voice, photo or device id |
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
| H7 | The family build uses TV-show character names (trademarked). Fine for private family use; names live only in `game/Crew.kt` and must be swapped before any store, public or paid release (REQUIREMENTS S-10). No show artwork, logos or audio are bundled. | Accepted (family use), blocks release |
| H6 | No Gradle dependency verification (`gradle/verification-metadata.xml`) and no wrapper checksum check. Versions are pinned in `libs.versions.toml`, but downloaded artifacts aren't hash-checked. | Open |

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
| **E**levation of privilege | Exported components, intents | Low: only the launcher activity is exported; no permissions | Keep it that way (health check 1) |


---

## 6. Build, test and delivery

```mermaid
flowchart LR
    dev[Claude edits code + docs<br/>cloud session, on a claude/ branch] --> push[Push branch to GitHub]
    push --> pc[Person's PC pulls the branch]
    pc --> gradle["gradlew testDebugUnitTest assembleDebug<br/>(cloud can't reach dl.google.com)"]
    gradle -->|tests pass| apk[app-debug.apk]
    apk --> chat[APK attached in the project chat]
    chat --> phone[Person installs on a real phone and tests]
    phone -->|person approves| main[Push to main]
```

Unit tests (JUnit, JVM only) live in `app/src/test`: 56 tests covering card building, decks,
phonics clip mapping, mission rounds, fix-it rounds and hints, the level map, bonus rounds, pup house and trace grading.

---

## 7. Health check checklist

Run these before merging any change. Each line should stay true; if one is intentionally
changed, update the matching section above and `REQUIREMENTS.md` in the same commit.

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
6. **Show pup names stay in one file.** The family build uses the TV-show names (REQUIREMENTS C-5); they may appear only in `game/Crew.kt`, and must be swapped out before any release (S-10). Expected: no output.
   ```sh
   grep -rniE "paw patrol|chase|marshall|skye|rubble|rocky|zuma|ryder|everest" app/src --exclude=Crew.kt
   ```
7. **Pure logic stays pure.** Expected: only `ProgressStore.kt`.
   ```sh
   grep -rlE "^import android" app/src/main/java/app/kinderread/data app/src/main/java/app/kinderread/game
   ```
8. **Unit tests pass** on the PC (56 today, including `PhonicsClipsTest`, which keeps clip keys in sync).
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
