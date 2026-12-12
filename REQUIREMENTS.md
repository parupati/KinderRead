# KinderRead requirements

This is the **source of truth** for what KinderRead does. Every change to the app updates this
file in the same commit: add new requirements, change ones that moved, and mark removed ones as
`Removed` instead of deleting them. `docs/ARCHITECTURE.md` describes *how* these are built and
holds the security health check.

Status values: `Done` (on `main`), `Pending` (written, not on `main` yet), `Planned` (agreed,
not built), `Removed`.

Last updated: 2026-12-12.

---

## 1. Product

| Id | Requirement | Status |
|----|-------------|--------|
| P-1 | An Android app that helps a kindergartner (about 5 years old) learn to read and write. | Done |
| P-2 | App name **KinderRead**, package and application id `app.kinderread`. | Done |
| P-3 | Android 7.0 (API 24) and newer, portrait only. | Done |
| P-4 | Works fully offline once an English text-to-speech voice is installed. | Done |
| P-5 | Child-friendly: big tap targets, no reading needed to navigate (emoji and speech), no failure screens, gentle "Try again!". | Done |

## 2. Rescue HQ (home screen)

| Id | Requirement | Status |
|----|-------------|--------|
| H-1 | The app opens at Rescue HQ. | Done |
| H-2 | Rescue HQ shows the badge shelf, a "Visit the pup house" button, the three mission groups (Rescue, Fix-it, Power-up) and a "Practice words" button. | Done |
| H-3 | Each mission card shows its pup, title and best stars so far. | Done |
| H-4 | System Back from any screen returns to Rescue HQ. Leaving mid-mission discards that run. | Done |
| H-5 | Mission group headers on Rescue HQ can be expanded and collapsed. | Pending (committed on the PC, not pushed yet) |

## 3. Practice (word and sentence cards)

| Id | Requirement | Status |
|----|-------------|--------|
| R-1 | Seven decks: Short a, Short i, Short o, Short u & e, sh ch th ee, Sight words, Sentences (`data/Decks.kt`). | Done |
| R-2 | Swipe left and right (or Back / Next) through the cards of a deck. | Done |
| R-3 | Each card shows a picture (emoji) and the word or sentence. | Done |
| R-4 | **Say it** (or tap the picture) says the whole word or sentence. | Done |
| R-5 | **Sound it out** says each letter group with a pause, lighting it up, then the whole word ("c… a… t… cat"). | Done |
| R-6 | Tapping a letter plays its *sound* (phonics), not its name. Sight-word letters say the letter name. | Done |
| R-7 | Letter sounds use recorded clips for 32 sounds (a e i o u ee oo ai oa, consonants, sh ch th ng); k/ck share c, ay shares ai, ll/ss/ff share l/s/f. | Done |
| R-8 | Letter-sound clips sound clean: no robotic voice, no click or breath at the start or end, no added "uh" after stop sounds, and every clip plays at the same loudness. Built by `tools/phonics/build_clips.py` from the sources in `tools/phonics/sources.json`. | Pending |
| R-8 | On a sentence card, tapping a word says that word; sliding a finger along the sentence reads each word as the finger reaches it, without cutting words off. | Done |
| R-9 | Vowels are red and consonants blue. | Done |
| R-10 | If no English voice is installed, a banner explains it and offers to open the voice installer. | Done |
| R-11 | Speech stops when the app goes to the background. | Done |

## 4. Missions (games)

All missions star our own Rescue Crew (see section 6), have a short spoken story on a briefing
screen, last 5 rounds, and end on a Complete screen with 1 to 3 stars and a badge.

| Id | Requirement | Status |
|----|-------------|--------|
| M-1 | **Rescue missions (read and match)**, one per phonics deck (5): read the word, tap its picture out of 3. The rescue vehicle drives closer each round. | Done |
| M-2 | Words that can't be guessed from an emoji (top, thin, sit, kid, bib) are left out of missions. | Done |
| M-3 | **Fix-it missions (build a word)**, 5: see the picture, hear the word, tap letter tiles in order. Each tile says its sound as it lands. Two decoys: a different vowel and a consonant not in the word. Each word lays a plank on the bridge, boat, fence, ladder or landing pad. | Done |
| M-4 | **Power-up missions (trace letters)**, 5 missions of 5 letters covering 25 letters (all but q): the letter's sound plays and the child traces it with a finger. A letter counts when at least 70% of it is covered and at least 80% of the tracing is on the letter, so scribbling doesn't count. | Done |
| M-5 | Stars for match and fix-it: 3 with no slips, 2 with one or two, 1 otherwise. Tapping the same wrong choice twice counts once. | Done |
| M-6 | Stars for tracing: 3 at average neatness >= 0.92, 2 at >= 0.85, otherwise 1. | Done |
| M-7 | Correct answers get a spoken cheer; taps during the cheer are ignored. | Done |
| M-8 | "Play again" from the Complete screen restarts the same mission with new random words. | Done |

## 5. Progress, badges and pup house

| Id | Requirement | Status |
|----|-------------|--------|
| B-1 | The best stars per mission are saved on the phone and survive restarts. A worse score never lowers the best. | Done |
| B-2 | The badge shelf on Rescue HQ shows each earned badge. | Done |
| B-3 | Pup house: a pup moves in after the child finishes any mission with that pup. Tapping a pup plays its hello line. | Done |
| B-4 | Total stars unlock treats at 3, 6, 10, 15, 20, 26, 33 and 40 stars (bone, ball, food bowl, teddy, comfy bed, bow, crown, trophy), and the next treat to aim for is shown. | Done |

## 6. Characters and content

| Id | Requirement | Status |
|----|-------------|--------|
| C-1 | Only our own Rescue Crew: **Bolt** (fire pup, 🚒), **Pepper** (farm pup, 🚜), **Tank** (digger pup, 🚧), **Ziggy** (sky pup, 🚁), **Pip** (sea pup, 🚤). | Done |
| C-2 | No Paw Patrol (or other franchise) names, art, logos, catchphrases or music. | Done |
| C-3 | Pictures are emoji drawn by the phone; any future art must be our own or properly licensed. | Done |
| C-4 | Stories and cheers are gentle: animals are helped, nobody is hurt or scared. | Done |

## 7. Privacy and safety (see `docs/ARCHITECTURE.md` section 5)

| Id | Requirement | Status |
|----|-------------|--------|
| S-1 | No Android permissions, including no `INTERNET`. | Done |
| S-2 | No accounts, no sign-in, no personal data (name, age, voice, photo, location, device id). | Done |
| S-3 | No analytics, ads, tracking, crash reporting or third-party SDKs. | Done |
| S-4 | No in-app purchases, web links or store links. | Done |
| S-5 | The only stored data is best stars per mission, in app-private storage. | Done |
| S-6 | No microphone, camera or free-text input. | Done |
| S-7 | Phonics clips are replaced with our own or commercially licensed recordings before any store or paid release. Now: single letters are CC0 (nemophones), letter teams are takes from Apache-2.0/MIT voice models (Phonics Studio); the non-commercial MBROLA clips are gone. | Pending |
| S-8 | Before a store release: turn off or limit backup (`allowBackup`), enable minify, add release signing, add a parental gate in front of the voice-installer button. | Planned (blocks release) |
| S-9 | Dependencies are pinned to exact versions. Before a store release, turn on Gradle dependency verification and a wrapper checksum. | Done (pinning), Planned (verification) |

## 8. Quality and delivery

| Id | Requirement | Status |
|----|-------------|--------|
| Q-1 | Game and content logic is plain Kotlin with JVM unit tests (37 today). Tests pass before any push to `main`. | Done |
| Q-2 | Each change is tested by the person on a real phone using a debug APK delivered in the project chat. | Done |
| Q-3 | `REQUIREMENTS.md` and `docs/ARCHITECTURE.md` are updated in the same commit as the code change. | Done |

---

## Change log

| Date | Change |
|------|--------|
| 2026-12-12 | First version, written from the code on `main` (`d78b456`): practice decks, swipe-to-read, recorded phonics, rescue, fix-it and power-up missions, badges, pup house. Added H-5 as pending. |
| 2026-12-12 | CLAUDE.md now carries the senior designer and security-first rules, adapted to an offline kids app. Added S-9 (supply chain), a STRIDE threat model and health checks 10 and 11 in the architecture doc. |
| 2026-12-12 | Cleaner letter sounds: replaced the robotic, non-commercial MBROLA clips with CC0 and Apache-2.0/MIT recordings, trimmed and loudness-matched by a new build script. Added R-8; S-7 moves to Pending. |
