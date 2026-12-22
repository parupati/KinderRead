# KinderRead

An Android app for an early reader (about 5 years old). Swipe through word cards and
sentence cards. Tap a card to hear how it's pronounced, or sound it out letter by letter.

- **Swipe** left and right (or use Back / Next) to move through the cards in a deck.
- **Decks:** Short a, i, o, u & e (CVC words), sh/ch/th/ee, Sight words, Sentences.
- **🔊 Say it**: says the whole word or sentence. Tapping the picture does the same.
- **🐢 Sound it out**: "c… a… t… cat", lighting up each letter group as it is spoken.
- **Tap a letter** to hear just its sound. On a sentence card, tap a word to hear that word.
- Vowels are red and consonants are blue, as on many phonics charts.

### Rescue missions

The app opens at **Rescue HQ**. Each mission stars a pup from our own Rescue Crew
(Bolt, Pepper, Tank, Ziggy and Pip) and practises one deck. The child reads a word,
taps the matching picture out of three, and the rescue vehicle drives closer to the animal.
Five words finish the mission and earn a badge with 1 to 3 stars (fewer slips, more stars).
Badges are kept on the phone and shown on the HQ shelf. Missions live in `game/Missions.kt`.

**Fix-it missions** practise spelling. The child sees a picture (and can hear the word),
then taps letter tiles in order to fill the slots. Each tile says its sound as it lands.
Two decoy tiles are mixed in: a different vowel and a consonant that isn't in the word.
Every finished word lays a plank to repair the bridge, boat, fence, ladder or landing pad.

**Power-up missions** practise writing. A big grey letter appears and its sound plays; the
child traces it with a finger. The app checks how much of the letter was covered and how much
of the tracing stayed on it (`game/TraceRun.kt`), so scribbling doesn't count. Each traced
letter charges the pup's gadget. Neater tracing earns more stars.

**Pup house** shows the crew. A pup moves in once the child finishes a mission with them;
tap a pup to hear it say hello. Stars from all missions unlock treats (bone, ball, bed, crown…).

Speech comes from the phone's built-in text-to-speech engine, so it works offline once
an English voice is installed. No permissions and no internet are needed.

## Project docs

- [REQUIREMENTS.md](REQUIREMENTS.md): what the app does (source of truth, updated with every change)
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): diagrams, privacy and security design, health check
- [CLAUDE.md](CLAUDE.md): working rules for Claude on this repo

## Open in Android Studio

File → Open → pick this folder. Studio creates `local.properties` with your SDK path.
Press ▶ Run to install it on a phone or emulator.

## Build from the command line

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`. Copy it to the phone and
open it to install, or run `adb install -r app\build\outputs\apk\debug\app-debug.apk`.

## Pipelines

Every push to GitHub is checked, tested and built automatically. Results are on the repo's
**Actions** tab. A work branch that changes the app also gets a signed test APK under **Releases**. To change how the pipelines behave, edit
[config/pipelines.yml](config/pipelines.yml); each setting is explained there. The design and
later phases are in [docs/specs/2026-12-22-pipelines-design.md](docs/specs/2026-12-22-pipelines-design.md).

## Add words

Edit `app/src/main/java/app/kinderread/data/Decks.kt`:

```kotlin
phonicsCard("f-r-o-g", "🐸")      // "-" separates the sounds
sightWordCard("said", "💬")       // tapping a letter says the letter's name
sentenceCard("The frog can hop.", "🐸")
```

Letter sounds are tuned in `data/Phonics.kt`.

## Layout

| Path | What it does |
|------|--------------|
| `data/` | Card model, phonics sound table, built-in decks (plain Kotlin, unit-tested) |
| `speech/Speaker.kt` | Wraps Android `TextToSpeech` and reports which part is being spoken |
| `ReaderViewModel.kt` | Keeps the chosen deck and the speech engine alive through screen rotation |
| `game/` | Missions, the mission round logic and saved badge stars |
| `ui/` | Jetpack Compose screens: Rescue HQ, missions, the deck chooser, the swipe pager and the word card |
