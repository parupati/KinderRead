# Working on KinderRead (rules for Claude)

KinderRead is an offline Android reading and writing app for a kindergartner (about 5).
Kotlin + Jetpack Compose, one activity, package `app.kinderread`. Read these files first:

- `REQUIREMENTS.md`: the source of truth for what the app does.
- `docs/ARCHITECTURE.md`: how it is built, the security and privacy design, and the health check.
- `README.md`: build steps and how to add words.

## 1. Every change keeps the docs true

1. Before coding, find the requirement ids the change touches in `REQUIREMENTS.md`.
2. In the **same commit** as the code:
   - Update `REQUIREMENTS.md`: add or edit rows, set the status, add a line to the change log,
     update "Last updated". Never delete a requirement; mark it `Removed`.
   - Update `docs/ARCHITECTURE.md` when screens, classes, data stored, permissions, dependencies,
     speech or the build flow change. Keep the Mermaid diagrams matching the code, and bump
     "Last verified" after running the health check.
   - Update `README.md` if what a parent or developer does changes.
3. If code and docs disagree, the code is what ships: fix the docs, and tell the person if it
   looks like the code is wrong.

## 2. Run the health check and tests

- Run the health check in `docs/ARCHITECTURE.md` section 7 before every push. The grep checks
  run in the cloud; report any check that fails.
- Unit tests and APK builds **can't run in the cloud** (it can't reach `dl.google.com`). They run
  on the person's PC (`C:\Users\madhu\Documents\git\KinderRead`) through Remote Control:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat testDebugUnitTest assembleDebug
  ```
- Add or update JVM unit tests for any game or content logic you change. Keep that logic in
  `data/` and `game/` as plain Kotlin (no Android imports, except `ProgressStore`).
- Never skip, delete or weaken a test to get a green build. Report failures honestly.
- After a failure, re-run only the failing tests while fixing.

## 3. Privacy and safety are not negotiable

This is a children's app. Without the person's explicit approval, do not:

- add any `<uses-permission>`, especially `INTERNET`, microphone, camera, location or `AD_ID`;
- add analytics, ads, crash reporting, Firebase, network or other third-party SDKs;
- store anything about the child beyond star counts (no names, ages, recordings, photos, ids);
- add web links, store links, purchases, sign-in or free-text input.

If a request needs one of these, stop and ask, and update `docs/ARCHITECTURE.md` section 5
and `REQUIREMENTS.md` section 7 once approved.

## 4. Characters and content

- Use **only our own Rescue Crew**: Bolt (fire pup), Pepper (farm pup), Tank (digger pup),
  Ziggy (sky pup), Pip (sea pup). New pups need the person's OK and must be original.
- **No Paw Patrol** (or any other franchise) names, art, logos, catchphrases or music, even
  though the child loves it. Health check 6 guards this.
- Pictures are emoji. Any new art or audio must be our own or properly licensed. Note the
  licence in `docs/ARCHITECTURE.md` section 5.
- Phonics clips (`res/raw/phonics_*.ogg`) come from `tools/phonics/generate_clips.py` with the
  MBROLA us1 voice, which is **non-commercial only**. Keep clip keys in sync with
  `data/Phonics.kt`. They must be replaced before any store or paid release.
- Keep stories gentle and words decodable for a 5-year-old. Text-to-speech says letter names,
  not sounds, so letter sounds must use clips.

## 5. Git, review and delivery

- Work on the `claude/...` branch for the session. Don't push to `main` until the person approves.
- Show the person the change first. They test on a **real phone**, not an emulator.
- After tests pass on the PC, build the debug APK and **attach it in the project chat** so the
  person can download it on their phone. Getting a file off the PC can need an "Allow" click on
  the laptop; say so plainly when it happens.
- Once the person approves, pushing straight to `main` is fine (no PR needed unless asked).
- Commit messages say what changed for the child or parent, in plain words.
- Never commit secrets, keystores, `local.properties` or `google-services.json`.
  `releases/KinderRead-games.apk` is a deliberate exception (debug build for family testing).

## 6. Writing style

- Talk to the person in plain, short sentences. Lead with the result.
- In the app, write for a 5-year-old: short words, spoken aloud, encouraging, never scolding.
