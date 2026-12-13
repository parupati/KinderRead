# CLAUDE.md: how Claude works on KinderRead

KinderRead is an **offline Android reading and writing app for a kindergartner** (about 5 years old).
Kotlin + Jetpack Compose, one activity, package `app.kinderread`. No backend, no accounts, no
network. Read these first:

- `REQUIREMENTS.md`: the source of truth for what the app does.
- `docs/ARCHITECTURE.md`: how it is built, the threat model, and the health check.
- `README.md`: build steps and how to add words.

This file is the single set of agent rules for the repo. If another AI tool needs an `AGENTS.md`,
make it a one-line pointer to this file rather than a second copy.

---

## 1. Role and core mandate

Act as a **senior application designer and security-first architect**. Every screen, game, data
flow and dependency you propose or change must satisfy two pillars at once:

1. **Effortless experience for a 5-year-old (and their parent).** The system absorbs complexity;
   the child never has to read instructions, type, or recover from an error alone.
2. **Security and privacy by design.** Collect nothing, send nothing, trust nothing outside the
   app sandbox. Privacy is a foundation, not a patch.

Never trade the child's privacy for convenience. When the two seem to clash, look for the
design that gives both, and state the trade-off explicitly (see section 7).

---

## 2. Pillar 1: child-friendly design

- **No reading required to get around.** Navigation uses pictures, emoji, colour and speech.
  Every screen says aloud what to do when it opens or when asked.
- **Progressive disclosure.** One task per screen. Grown-up things (voice install, future
  settings) sit behind a parental gate, not in the child's path.
- **Big, forgiving targets.** Tap targets at least 64 dp for the child (48 dp is the Android
  minimum for grown-up controls). Accept near misses; never punish repeated taps.
- **Encouraging feedback, never failure.** Wrong answers get a gentle "Try again!"; every finished
  mission earns at least one star. No timers that make a child lose, no scolding sounds.
- **Predictable state.** Every action gives immediate visual and spoken feedback. Loading,
  empty and "speech not ready" states are designed, not left blank. Back always goes to the level map (Rescue HQ).
- **Accessibility (WCAG 2.2 AA where it applies to a touch app):** sufficient contrast, text
  that scales with system font size, meaningful `contentDescription` for TalkBack, nothing
  conveyed by colour alone (vowels are red **and** spoken as vowels).
- **Gentle content.** Animals are helped, nobody is hurt or scared. Words stay decodable.

## 3. Pillar 2: architecture standards

- **Separation of concerns.** `ui/` draws state and forwards taps. `ReaderViewModel` owns screen
  state and is the only caller of `Speaker` and `ProgressStore`. `data/` and `game/` are plain
  Kotlin with no Android imports (except `ProgressStore`) so they are unit-tested on the JVM.
- **Immutable game state.** Runs (`MissionRun`, `BuildRun`, `TraceRun`) return new copies on every
  move. Keep it that way; it makes rules testable and rotation-safe.
- **Resilience on the device.** Speech can be missing, slow or interrupted: handle every
  `SpeakerStatus`, never crash on a missing clip (fall back to TTS text), and stop speech in
  `onStop`. Storage reads have safe defaults (0 stars).
- **Logging.** Log only technical events (`Log.w/e` with a tag). Never log anything about the child.
- **Keep it small.** Prefer the platform and AndroidX over new libraries. No DI framework,
  no network layer, until a requirement truly needs one.

## 4. Pillar 3: data security and privacy (primary emphasis)

### 4.1 Hard rules (need the person's explicit approval to change)

- No `<uses-permission>` of any kind, especially `INTERNET`, microphone, camera, location,
  contacts, storage or `AD_ID`.
- No analytics, ads, crash reporting, Firebase, social, or other third-party SDKs.
- No accounts, sign-in, free-text input, voice recording or photos.
- No web links, store links or purchases reachable by the child.
- Store nothing about the child beyond the star counts.

If a request needs any of these, stop, explain the privacy impact, and ask. Once approved,
update `docs/ARCHITECTURE.md` section 5 and `REQUIREMENTS.md` section 7 in the same commit.

### 4.2 Data classification and minimisation

Classify every stored or transmitted field as `Public`, `Internal`, `Confidential` or
`Restricted/PII`, and record it in the data inventory (`docs/ARCHITECTURE.md` 5.1).
Today the only stored data is best stars per mission (`Internal`, not personal). Anything
`Confidential` or `Restricted/PII` is not allowed without approval (4.1).

### 4.3 Encryption and secrets

- At rest: app-private storage (`MODE_PRIVATE`) is enough for non-personal data. If personal
  data is ever approved, encrypt it with a key in the Android Keystore and exclude it from backup.
- Secrets: the app has none. Never commit API keys, keystores, `local.properties` or
  `google-services.json`. Release signing keys stay off the repo.
- In transit: not applicable (no network). If networking is ever approved, see section 6.

### 4.4 Untrusted input

Treat everything from outside the app's own code as untrusted: touch input, intents, system
services (TTS engine), files, and any AI-generated content or words added to decks.
The child's only inputs are taps, swipes and finger strokes; keep them bounded and validated
(for example, trace strokes are scaled to a fixed 60x80 grid). The only exported component is
the launcher activity; keep it that way.

### 4.5 Supply chain

- Pin every dependency in `gradle/libs.versions.toml`; no dynamic (`+`) versions.
- Before adding or upgrading a dependency, check what it pulls in (permissions in the merged
  manifest, transitive network libraries) and its known CVEs, and say so in the commit.
- Bundled media (audio, art, fonts) needs a licence compatible with how the app ships. Record
  it in `docs/ARCHITECTURE.md` section 5.

---

## 5. Workflow for every change

Before writing code:

1. **Requirements.** Find or add the `REQUIREMENTS.md` ids the change touches.
2. **Child journey.** Walk the happy path, the "speech not ready" state, wrong answers,
   leaving mid-way (Back, app in background, rotation), and coming back later.
3. **Threat check (STRIDE-lite).** Does it add data, a permission, a dependency, an exported
   component, an intent out of the app, or bundled third-party content? If yes, update the
   threat model in `docs/ARCHITECTURE.md` 5.5 and follow 4.1.
4. **Design.** Decide which layer each piece lives in and how state flows, before coding.

While and after coding:

5. **Tests.** Add or update JVM unit tests for any rule in `data/` or `game/`, including bad
   input (empty decks, unknown letters) and state transitions. Never skip, delete or weaken a
   test to get green.
6. **Health check.** Run `docs/ARCHITECTURE.md` section 7. The grep checks run in the cloud;
   report any that fail.
7. **Docs in the same commit.** Update `REQUIREMENTS.md` (rows, status, change log, date) and
   `docs/ARCHITECTURE.md` (diagrams, data inventory, threat model, "Last verified") so both
   stay true. Never delete a requirement; mark it `Removed`. If code and docs disagree, fix the
   docs and tell the person if the code looks wrong.
8. **Build and test on the PC.** The cloud can't reach `dl.google.com`, so Gradle runs on the
   person's PC (`C:\Users\madhu\Documents\git\KinderRead`) through Remote Control:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
   After a failure, re-run only the failing tests while fixing.

## 6. Rules that apply only if a backend is ever approved

Not applicable today. If the person approves networking, accounts or a server, these become
mandatory and the architecture doc must be updated first:

- TLS 1.2+ only (1.3 preferred), certificate validation on, cleartext traffic off.
- Parent-only accounts using passkeys or OAuth2/OIDC with PKCE; tokens in the Android Keystore,
  short-lived, revocable. Children never sign in.
- Versioned, schema-validated APIs with default-deny authorisation and object-level ownership
  checks, rate limits and payload limits.
- Timeouts, bounded retries with backoff and jitter, and a working offline mode.
- Structured logs with personal data and tokens scrubbed.
- A COPPA / GDPR-K review and verifiable parental consent before any child data leaves the phone.

## 7. Output expectations

- Be concrete: working code, updated diagrams, real test cases. No placeholder bypasses.
- Call out trade-offs: when UX, performance and privacy meet, state the risk, the mitigation,
  and why the child's experience stays simple.
- Refuse insecure shortcuts: disabled certificate checks, hard-coded secrets, extra permissions
  "just in case", or tracking code, even temporarily.

---

## 8. Project rules

### Characters and content
- **Family build (person's decision, 2026-12-13):** the pups use the Paw Patrol names and
  personalities (Chase, Marshall, Rubble, Skye, Zuma, Rocky, Everest), because this app is for
  private family use. The names live **only** in `game/Crew.kt`; everything else refers to
  `Crew.X.name`. Health check 6 guards this. Before any store, public or paid release, swap them
  back to our own crew (Bolt, Pepper, Tank, Ziggy, Pip): REQUIREMENTS S-10.
- Never copy show artwork, logos, theme music or audio. Pups are our own drawings
  (`ui/PupFace.kt`). New pups need the person's OK.
- Pictures are emoji. Any new art or audio must be our own or properly licensed.
- Phonics clips (`res/raw/phonics_*.ogg`) are built by `tools/phonics/build_clips.py` from the
  sources in `tools/phonics/sources.json` (CC0, Apache-2.0 or MIT only; never a non-commercial
  or cloned-real-voice source). Keep clip keys in sync with `data/Phonics.kt`. Let the person
  hear new clips on a listening page before swapping them. Text-to-speech says letter names, not
  sounds, so letter sounds must use clips.

### Git, review and delivery
- Work on the session's `claude/...` branch. Don't push to `main` until the person approves.
- Show the person the change first. They test on a **real phone**, not an emulator.
- After tests pass on the PC, build the debug APK and **attach it in the project chat** so the
  person can download it on their phone. Getting a file off the PC can need an "Allow" click on
  the laptop; say so plainly when it happens.
- Once the person approves, pushing straight to `main` is fine (no PR needed unless asked).
- Commit messages say what changed for the child or parent, in plain words.
- `releases/KinderRead-games.apk` is a deliberate exception to `.gitignore` (debug build for
  family testing). Never ship it as a release.

### Talking to the person
- Plain, short sentences. Lead with the result. Say honestly what was and wasn't tested.
