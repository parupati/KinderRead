# KinderRead requirements

This is the **source of truth** for what KinderRead does. Every change to the app updates this
file in the same commit: add new requirements, change ones that moved, and mark removed ones as
`Removed` instead of deleting them. `docs/ARCHITECTURE.md` describes *how* these are built and
holds the security health check.

Status values: `Done` (on `main`), `Pending` (written, not on `main` yet), `Planned` (agreed,
not built), `Removed`.

Last updated: 2026-12-13.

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
| H-2 | Rescue HQ shows the badge shelf, a "Visit the pup house" button, the three mission groups (Rescue, Fix-it, Power-up) and a "Practice words" button. | Removed (replaced by H-6) |
| H-3 | Each mission card shows its pup, title and best stars so far. | Removed (chapter cards in ST-2 show this) |
| H-4 | System Back from any screen returns to Rescue HQ. Leaving mid-mission discards that run. | Removed (replaced by H-7) |
| H-5 | Mission group headers on Rescue HQ can be expanded and collapsed. | Removed (never reached `main`; replaced by story mode) |
| H-6 | Rescue HQ is a story map: the five story cards (each showing its chapter badges), then "Pup house" and "Practice" buttons. The story to play next bounces. | Removed (replaced by the level map, L-1) |
| H-8 | System Back, and the 🏠 / ⬅️ / 🗺️ buttons, return to the level map from anywhere. Leaving mid-level discards that run. | Pending |
| H-7 | Back from a chapter (briefing, game or Chapter done) returns to its story page; Back from a story page, the story party, Practice or the pup house returns to Rescue HQ. Leaving mid-chapter discards that run. | Removed (replaced by H-8) |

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
| R-12 | Letter-sound clips sound clean: no robotic voice, no click or breath at the start or end, no added "uh" after stop sounds, and every clip plays at the same loudness. Built by `tools/phonics/build_clips.py` from the sources in `tools/phonics/sources.json`. | Done |
| R-8 | On a sentence card, tapping a word says that word; sliding a finger along the sentence reads each word as the finger reaches it, without cutting words off. | Done |
| R-9 | Vowels are red and consonants blue. | Done |
| R-10 | If no English voice is installed, a banner explains it and offers to open the voice installer. | Done |
| R-11 | Speech stops when the app goes to the background. | Done |

## 2a. Level map

| Id | Requirement | Status |
|----|-------------|--------|
| L-1 | Rescue HQ is a level map: one winding path of 60 numbered level dots joined by a line, scrolling upward (level 1 at the bottom). A header shows total stars, "Level N of 60", a progress bar, "Pup house" and "Practice" buttons, and a 🔊 button that says what to do. | Pending |
| L-2 | Done levels show 1 to 3 stars and a gold path; the level to play next is orange, bounces, and has the leader pup beside it; later levels are locked (🔒). Tapping a locked level says "Play level N first! It's the bouncing one." Done levels can be replayed. The map opens scrolled to the current level. | Pending |
| L-3 | Each challenge level plays a random game (trace letters, read and match, or build a word), never the same game twice in a row; a small icon on the dot shows which. The map is built from a fixed seed (`game/Levels.kt`), so it is the same every time and saved stars always match their level. | Pending |
| L-4 | Sounds get harder along the path: about 10 levels each of short a, short i, short o, short u & e, then sh ch th ee. Each level reuses that stage's mission story and words; trace levels pick 3 of that stage's letters. | Pending |
| L-5 | Every 5th level is a gift-box bonus round, picked at random (never the same twice in a row; the first one is balloons): **Balloon pop** (pop 10 balloons, the voice counts them), **Counting** (count 2 to 10 pictures, tap the number out of 3), **Adding** (two groups of pictures, sum up to 10, tap the answer out of 3), **Catch the letters** (letters fall in 4 lanes; tap 5 that make the spoken sound; wrong ones just say "Oops"). | Pending |
| L-6 | Every finished level opens a "Level N done!" screen with its stars, balloons to pop, a bouncing "Next level" (or "Next: bonus!") button, "Play again" and "Map". | Pending |
| L-7 | Stars: 3 for no mistakes, 2 for one or two, 1 for more or for finishing a build-a-word level with a hint (M-9). Tracing keeps its neatness stars (M-6). Balloon pop always gives 3. | Pending |
| L-8 | One pup is home from the start, and a new pup moves into the pup house every 10 levels done (7 pups by level 60). The map shows each waiting pup beside its level, and the level done screen announces the new pup. | Pending |

## 3a. Story mode

| Id | Requirement | Status |
|----|-------------|--------|
| ST-1 | Five stories (`game/Stories.kt`), one per phonics deck: Busy rescue day (short a), Trouble on the farm (short i), Rocks on the road (short o), The stormy night (short u & e), Sea and sky (sh ch th ee). Every mission is a chapter of exactly one story. | Removed (story mode replaced by the level map) |
| ST-2 | Each story has three chapters in order: trace the letters (power-up), read the words (rescue), build the words (fix-it). The story page reads the intro aloud, shows the chapters as a path with stars, and a big "Play chapter N" button. | Removed (story mode replaced by the level map) |
| ST-3 | Chapters open in order and stories open in order (the first story is always open). Tapping a locked one says kindly what to finish first. Finished chapters can be replayed. Progress is worked out from the saved stars, so nothing new is stored. | Removed (story mode replaced by the level map) |
| ST-4 | The Chapter done screen has a bouncing "Next chapter" button, "Play again" and "Story", and a few balloons to pop. | Removed (story mode replaced by the level map) |
| ST-5 | Finishing a story (the first time, in any order, or replaying its last chapter) opens a balloon party: balloons float up, a tap pops one with a bang and a spoken "Pop!", popped balloons come back, a counter shows how many were popped, the happy ending is read aloud, and "Next story" / "Stories" buttons. Balloons are drawn shapes, no image or sound files. | Removed (story mode replaced by the level map) |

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
| M-9 | Build-a-word hint: after 4 wrong taps on one word (repeats count, so a stuck child always gets help), the right tile glows and bounces, the prompt says "Psst! Tap the glowing letter", and the voice says "Here's a hint! Find" plus the letter's sound. The hint follows each next slot until the word is built and resets on the next word. A level finished with a hint earns 1 star (L-7). | Pending |

## 5. Progress, badges and pup house

| Id | Requirement | Status |
|----|-------------|--------|
| B-1 | The best stars per mission are saved on the phone and survive restarts. A worse score never lowers the best. | Removed (replaced by B-5) |
| B-5 | The best stars per level (`stars_level-N`) are saved on the phone and survive restarts. A worse score never lowers the best. Stars from the old mission list are no longer counted. | Pending |
| B-2 | The badge shelf on Rescue HQ shows each earned badge. | Removed (each story card shows its earned badges, H-6) |
| B-3 | Pup house: a pup moves in after the child finishes any mission with that pup. Tapping a pup plays its hello line. | Removed (replaced by L-8 and B-6) |
| B-6 | Pup house shows each pup's drawn face once they live there ("Moves in at level N!" before that). Tapping a pup plays its hello line. | Pending |
| B-4 | Total stars unlock treats at 5, 15, 30, 50, 75, 100, 135 and 170 stars (bone, ball, food bowl, teddy, comfy bed, bow, crown, trophy), and the next treat to aim for is shown. Thresholds were raised for the 60-level map (180 stars max). | Pending |

## 6. Characters and content

| Id | Requirement | Status |
|----|-------------|--------|
| C-1 | Only our own Rescue Crew: **Bolt** (fire pup, 🚒), **Pepper** (farm pup, 🚜), **Tank** (digger pup, 🚧), **Ziggy** (sky pup, 🚁), **Pip** (sea pup, 🚤). | Removed for the family build (replaced by C-5; S-10 brings it back before any release) |
| C-2 | No Paw Patrol (or other franchise) names, art, logos, catchphrases or music. | Removed for the family build (replaced by C-6; S-10 brings it back before any release) |
| C-5 | Family build only: the pups use the TV-show names and personalities the child loves: Chase (police), Marshall (fire), Rubble (digger), Skye (sky), Zuma (sea), Rocky (recycling), Everest (snow). Names and hello lines live **only** in `game/Crew.kt`, so they can be swapped back in one place. | Pending |
| C-6 | No official artwork, logos, theme music or audio from the show. Each pup is our own simple drawing (`ui/PupFace.kt`: face, floppy ears, helmet and collar in the pup's colours, a tag emoji). | Pending |
| C-3 | Pictures are emoji drawn by the phone, plus our own drawn pup faces and balloons; any future art must be our own or properly licensed. | Pending |
| C-4 | Stories and cheers are gentle: animals are helped, nobody is hurt or scared. | Done |

## 7. Privacy and safety (see `docs/ARCHITECTURE.md` section 5)

| Id | Requirement | Status |
|----|-------------|--------|
| S-1 | No Android permissions, including no `INTERNET`. | Done |
| S-2 | No accounts, no sign-in, no personal data (name, age, voice, photo, location, device id). | Done |
| S-3 | No analytics, ads, tracking, crash reporting or third-party SDKs. | Done |
| S-4 | No in-app purchases, web links or store links. | Done |
| S-5 | The only stored data is best stars per level, in app-private storage. | Pending |
| S-6 | No microphone, camera or free-text input. | Done |
| S-7 | Phonics clips are replaced with our own or commercially licensed recordings before any store or paid release. Now: single letters are CC0 (nemophones), letter teams are takes from Apache-2.0/MIT voice models (Phonics Studio); the non-commercial MBROLA clips are gone. | Done |
| S-8 | Before a store release: turn off or limit backup (`allowBackup`), enable minify, add release signing, add a parental gate in front of the voice-installer button. | Planned (blocks release) |
| S-10 | Before any store, public or paid release, swap the show names in `game/Crew.kt` back to our own crew (C-1, C-2). The app is private family use until then. | Planned (blocks release) |
| S-9 | Dependencies are pinned to exact versions. Before a store release, turn on Gradle dependency verification and a wrapper checksum. | Done (pinning), Planned (verification) |

## 8. Quality and delivery

| Id | Requirement | Status |
|----|-------------|--------|
| Q-1 | Game and content logic is plain Kotlin with JVM unit tests (56 today). Tests pass before any push to `main`. | Done |
| Q-2 | Each change is tested by the person on a real phone using a debug APK delivered in the project chat. | Done |
| Q-3 | `REQUIREMENTS.md` and `docs/ARCHITECTURE.md` are updated in the same commit as the code change. | Done |

---

## Change log

| Date | Change |
|------|--------|
| 2026-12-12 | First version, written from the code on `main` (`d78b456`): practice decks, swipe-to-read, recorded phonics, rescue, fix-it and power-up missions, badges, pup house. Added H-5 as pending. |
| 2026-12-12 | Story mode (ST-1 to ST-5) with balloon party, build-a-word hint (M-9). Rescue HQ is now a story map (H-6, H-7); expand/collapse headers (H-5), mission groups (H-2, H-3), HQ badge shelf (B-2) and Back-always-home (H-4) removed. |
| 2026-12-12 | CLAUDE.md now carries the senior designer and security-first rules, adapted to an offline kids app. Added S-9 (supply chain), a STRIDE threat model and health checks 10 and 11 in the architecture doc. |
| 2026-12-12 | Cleaner letter sounds: replaced the robotic, non-commercial MBROLA clips with CC0 and Apache-2.0/MIT recordings, trimmed and loudness-matched by a new build script. Added R-12 (first written as R-8, renumbered on merge); S-7 is Done. |
| 2026-12-13 | Merged story mode and the cleaner letter sounds into `main`; their rows are now Done. |
| 2026-12-13 | Level map (L-1 to L-8) replaces story mode (ST-1 to ST-5, H-6, H-7 removed): 60 levels with random games that get harder, a bonus round every 5 levels (balloons, counting, adding, catching letters), a new pup every 10 levels. Hint now gives 1 star (M-9). Stars saved per level (B-5, S-5), treats rescaled (B-4). Family build uses the show pup names, in `game/Crew.kt` only, with our own drawn faces (C-5, C-6); S-10 swaps them back before any release. |
