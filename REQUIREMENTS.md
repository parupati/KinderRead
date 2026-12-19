# KinderRead requirements

This is the **source of truth** for what KinderRead does. Every change to the app updates this
file in the same commit: add new requirements, change ones that moved, and mark removed ones as
`Removed` instead of deleting them. `docs/ARCHITECTURE.md` describes *how* these are built and
holds the security health check.

Status values: `Done` (on `main`), `Pending` (written, not on `main` yet), `Planned` (agreed,
not built), `Removed`.

Last updated: 2026-12-19.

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
| H-1 | The app opens at Rescue HQ. | Removed (replaced by H-9) |
| H-9 | The first time, the app opens at the pup picker (T-1). After that it opens at the town map, on the neighbourhood the child is in. | Pending |
| H-2 | Rescue HQ shows the badge shelf, a "Visit the pup house" button, the three mission groups (Rescue, Fix-it, Power-up) and a "Practice words" button. | Removed (replaced by H-6) |
| H-3 | Each mission card shows its pup, title and best stars so far. | Removed (chapter cards in ST-2 show this) |
| H-4 | System Back from any screen returns to Rescue HQ. Leaving mid-mission discards that run. | Removed (replaced by H-7) |
| H-5 | Mission group headers on Rescue HQ can be expanded and collapsed. | Removed (never reached `main`; replaced by story mode) |
| H-6 | Rescue HQ is a story map: the five story cards (each showing its chapter badges), then "Pup house" and "Practice" buttons. The story to play next bounces. | Removed (replaced by the level map, L-1) |
| H-8 | System Back, and the 🏠 / ⬅️ / 🗺️ buttons, return to the town map from anywhere (the first-time pup picker has no map to go back to, so Back leaves the app there). Leaving mid-game discards that run. | Pending |
| H-7 | Back from a chapter (briefing, game or Chapter done) returns to its story page; Back from a story page, the story party, Practice or the pup house returns to Rescue HQ. Leaving mid-chapter discards that run. | Removed (replaced by H-8) |

## 3. Practice (word and sentence cards)

| Id | Requirement | Status |
|----|-------------|--------|
| R-1 | Nine decks: Short a, Short i, Short o, Short u & e, sh ch th ee, Sight words, Sentences, More sight words, More sentences (`data/Decks.kt`). The last two hold the town's sight word sets 2 to 5 and read-and-pick sentences (G-8, G-9). | Pending |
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
| L-1 | Rescue HQ is a level map: one winding path of 60 numbered level dots joined by a line, scrolling upward (level 1 at the bottom). A header shows total stars, "Level N of 60", a progress bar, "Pup house" and "Practice" buttons, and a 🔊 button that says what to do. | Removed (replaced by the town map, T-1 to T-12) |
| L-2 | Done levels show 1 to 3 stars and a gold path; the level to play next is orange, bounces, and has the leader pup beside it; later levels are locked (🔒). Tapping a locked level says "Play level N first! It's the bouncing one." Done levels can be replayed. The map opens scrolled to the current level. | Removed (replaced by the town map, T-1 to T-12) |
| L-3 | Each challenge level plays a random game (trace letters, read and match, or build a word), never the same game twice in a row; a small icon on the dot shows which. The map is built from a fixed seed (`game/Levels.kt`), so it is the same every time and saved stars always match their level. | Removed (replaced by the town map, T-1 to T-12) |
| L-4 | Sounds get harder along the path: about 10 levels each of short a, short i, short o, short u & e, then sh ch th ee. Each level reuses that stage's mission story and words; trace levels pick 3 of that stage's letters. | Removed (replaced by the town map, T-1 to T-12) |
| L-5 | Every 5th level is a gift-box bonus round, picked at random (never the same twice in a row; the first one is balloons): **Balloon pop** (pop 10 balloons, the voice counts them), **Counting** (count 2 to 10 pictures, tap the number out of 3), **Adding** (two groups of pictures, sum up to 10, tap the answer out of 3), **Catch the letters** (letters fall in 4 lanes; tap 5 that make the spoken sound; wrong ones just say "Oops"). | Removed (replaced by the town map, T-1 to T-12) |
| L-6 | Every finished level opens a "Level N done!" screen with its stars, balloons to pop, a bouncing "Next level" (or "Next: bonus!") button, "Play again" and "Map". | Removed (replaced by the town map, T-1 to T-12) |
| L-7 | Stars: 3 for no mistakes, 2 for one or two, 1 for more or for finishing a build-a-word level with a hint (M-9). Tracing keeps its neatness stars (M-6). Balloon pop always gives 3. | Removed (replaced by the town map, T-1 to T-12) |
| L-8 | One pup is home from the start, and a new pup moves into the pup house every 10 levels done (7 pups by level 60). The map shows each waiting pup beside its level, and the level done screen announces the new pup. | Removed (replaced by the town map, T-1 to T-12) |

## 2b. Town map adventure (frozen 2026-12-13)

Agreed with the person from the mockups (layout A, one neighbourhood per screen). The family
build uses the show pup names (C-5) with our own drawings (C-6).

| Id | Requirement | Status |
|----|-------------|--------|
| T-1 | **Pick your pup.** "Who will help today?" (spoken) shows all 7 pups as drawn faces with names in a 3-column grid, and a big card for the picked pup with its job, vehicle and hello line. Tapping a pup picks it and plays its hello line. A big "Let's go!" saves the choice and opens the map. The pup button on the map opens the picker again. "Let's go!" stays pinned at the bottom on every screen size; on a short screen the pups scroll above it. | Pending |
| T-2 | **The town** has 5 neighbourhoods, one per sound group, in order: Town Square (short a), Sunny Farm (short i), Pebble Hills (short o), Rainy Woods (short u & e), Seaside (sh ch th ee). Each has 5 places, then a bonus party place: 30 stops in all (`game/Town.kt`). G-1 adds seven more neighbourhoods after these. | Pending |
| T-3 | **The map** shows one neighbourhood on one screen, with no scrolling: a zigzag road from the start (Pup HQ in Town Square, a welcome sign elsewhere) up through its 6 places to a sign for the next neighbourhood. Each place is a building we draw ourselves, with its name and 0 to 3 stars under it. The top bar has the chosen pup (to change pup), the neighbourhood name with 🔊, the star total and the town book. The bottom has one big Go button. | Pending |
| T-4 | **Travel.** The pup stands at the last place finished (at the start before any). The road already travelled is gold. The next place pulses with the friend who needs help there. Go, or tapping that place, drives the pup along the road to it in about 1.5 seconds, then the place opens. Go says "Go!", "Go to the bonus!" or "On to" the next neighbourhood, and "You helped everyone!" at the very end. | Pending |
| T-5 | **Places.** Each place has a friend to help (a kitten at the bakery, a chick at the farm…) and a short story read aloud on arrival that names the chosen pup; the child taps "Go, go, go!" to start. Each place plays a random reading game (read and match, build a word, or trace letters), never the same game twice in a row. The town is built from a fixed seed, so it is the same every time and saved stars always match their place. | Pending |
| T-6 | **Short stops.** A place uses the words (or letters) of its neighbourhood's sound group and lasts 3 words or 3 letters, about 2 minutes. | Pending |
| T-7 | **Order.** Places open one at a time. Tapping a place that isn't open yet says kindly who to help first. A finished place can be tapped to play again; a worse score never lowers its stars. A neighbourhood opens when the party at the end of the one before it is finished. | Pending |
| T-8 | **Bonus party** at the end of each neighbourhood: one of balloon pop (pop 10), counting (2 to 10), adding (sum up to 10) or catch the letters (catch 5 that make the spoken sound). The first party is balloons; never the same bonus twice in a row. A bonus can't be failed. | Pending |
| T-9 | **Stars** at every place: 3 for no mistakes, 2 for one or two, 1 for more, or for a build-a-word stop finished with a hint (M-9). Tracing keeps its neatness stars (M-6). Balloon pop always gives 3. | Pending |
| T-10 | **Place done** screen: "Hooray!", the pup with the friend it helped, 1 to 3 stars, a card showing the next place and its friend, a bouncing "Next stop" (back to the map, where the pup drives on by itself), "Play again" and "Map", and a few balloons to pop. After a party, it says the next neighbourhood is open. | Pending |
| T-11 | **My town book**: total stars with a bar to the next pup house treat, a card per neighbourhood (sound group, stars per place, Done / Here now / Not open yet; an open one can be tapped to show its map), "Friends we helped" (one sticker per finished place) and buttons for the Pup house and Practice. | Pending |
| T-12 | Every screen says what to do when it opens and has a 🔊 to hear it again. Tap targets are at least 64 dp. | Pending |

## 2d. Bigger town: math, sight words, sentences and more (frozen 2026-12-15)

Agreed with the person on 2026-12-15 (the child finished the 30-place town in about an hour).
Mockups: the "KinderRead new games mockups" canvas.

| Id | Requirement | Status |
|----|-------------|--------|
| G-1 | **Seven new neighbourhoods** open after Seaside, in order: Rainbow Park, Candy Lane, Number Street, Snowy Peaks, Jungle, Space Station, Castle. Each has 7 places and a bonus party (8 stops), so the town grows from 30 to 86 stops. The first 30 places, their games and their saved stars do not change (`town-1` to `town-30`); new places are `town-31` to `town-86`. | Pending |
| G-2 | Each new place has its own friend and plays a fixed game (not random), so every neighbourhood mixes reading, math and kindergarten topics and they get harder in order. Each stop is 3 questions. Bonus parties work as before (T-8). | Pending |
| G-3 | **Question game** (one screen for most new topics): the pup asks the question aloud (🔊 repeats it), a picture or sum is shown, and the child taps 1 of 3 (sometimes 2) big answers. A wrong tap greys that answer and says "Try again!"; stars as T-9. | Pending |
| G-4 | **Adding and taking away within 10 and within 20**, drawn as groups of pictures (taken-away ones fade); answer out of 3 close numbers. | Pending |
| G-5 | **Two-digit adding and taking away up to 99**, drawn as tens sticks and ones cubes. Snowy Peaks has no carrying or borrowing (23 + 14); Jungle onwards has carrying and borrowing (38 + 25). Wrong answers include the "forgot to carry" number. | Pending |
| G-6 | **Times tables as groups**: Snowy Peaks uses groups of 1, 2, 5 and 10 (up to 5 groups); Jungle up to 5 x 5; Space Station and Castle up to 9 x 9. The groups are always drawn so the answer can be counted. | Pending |
| G-7 | **Numbers**: count 11 to 20 things, make 10 on a ten frame, which group has more or fewer, and trace the numbers 0 to 9 (same rules as letter tracing, M-4). | Pending |
| G-8 | **Sight words**: 40 kindergarten words in 5 sets of 8 (Practice gets a deck for them). The voice says a word and the child finds it out of 3 written words. | Pending |
| G-9 | **Sentences**: read and pick (read a sentence, tap the picture that matches out of 3 that differ by one word; after a miss the sentence is read aloud), missing word (tap the word that finishes the sentence), and build the sentence (tap word tiles in order, like build-a-word, with the same hint after 4 wrong taps). Sentences use only short-vowel words and sight words. | Pending |
| G-10 | **Colours and shapes**: tap the named colour (red, blue or yellow first), mix two colours (red and yellow make orange, blue and yellow make green, red and blue make purple), tap the named shape (circle, square, triangle, rectangle, star, heart), and "what comes next?" picture patterns. | Pending |
| G-11 | **More fun to learn** (Claude's picks, OK'd by the person): tell the time (o'clock and half past), feelings (how does the friend feel?), opposites, rhyming words, first sounds (uses the letter-sound clips), what happens next (egg, chick, hen), odd one out, animal homes, weather (what to take), seasons, and left and right. Days of the week are left out because they need reading. | Pending |
| G-12 | Pup house treats continue past 80 stars: kite (110), paint set (140), rocket (170), castle (200), rainbow (230). The town has 258 stars in all. | Pending |
| G-13 | On a short phone the map of an 8-stop neighbourhood still shows every place without overlapping (buildings shrink to fit). | Pending |

## 2e. Picnic Meadow: surprise stages (draft 2026-12-19, waiting on the person's OK)

Asked for by the person on 2026-12-19: more stages that come up at random, a "find the missing
animal" game with the answer pictures below, and questions about good food habits. Placement
picked by the person: a new neighbourhood. Mockups: the "New stages: hiding animal and good food
habits" canvas. Not frozen until the person OKs the mockups.

| Id | Requirement | Status |
|----|-------------|--------|
| P-1 | **Picnic Meadow**, a twelfth neighbourhood, opens after Castle: 7 places (Picnic blanket, Hay barn, Berry patch, Frog pond, Veggie garden, Little kitchen, Petting farm) and a Picnic party bonus, so the town grows from 86 to 94 stops (`town-87` to `town-94`). Places `town-1` to `town-86`, their games and saved stars do not change. | Planned |
| P-2 | **Surprise stages**: each Picnic Meadow place picks its question game at random every time it opens, never the same one twice in a row. The pool is "Who is hiding?" and "Good food habits" (each twice as likely as the others) plus earlier favourites: counting, rhymes, colours, shapes, opposites, animal homes, patterns and adding within 10. Each stage is 3 questions; stars as T-9. | Planned |
| P-3 | **Who is hiding?** The child sees friends in a meadow (3 in the first question, then 4, then 5) and the pup says each name. When the child taps "I remember!", a bush covers one friend and the pup asks who is hiding. Three animal pictures below: the hidden one and two that were never in the meadow. No timer; "Peek again" shows the friends again at any time. Right: the friend pops out of the bush. Wrong: "That friend wasn't in the meadow. Try again!" | Planned |
| P-4 | **Good food habits**: the pup asks, the child taps 1 of 3 pictures. Questions: which is an everyday food, a fruit, a vegetable, a good breakfast, a good drink when thirsty (water), what we do before we eat (wash hands), after sweets (brush teeth), and what is missing from a healthy plate. Treats are called "sometimes foods", never "bad"; a wrong tap explains kindly, e.g. "A lollipop is a sometimes food. Let's find an everyday food!" | Planned |
| P-5 | Pup house gains one more treat, a picnic basket at 260 stars. The town has 282 stars in all. | Planned |

## 2c. Sounds and music (agreed 2026-12-13 from the listening page)

| Id | Requirement | Status |
|----|-------------|--------|
| SND-1 | Popping a balloon plays a short bubble pop (our own sound, made by code) instead of the voice saying "Pop!". | Pending |
| SND-2 | Finishing a place or a party plays a short xylophone run with bells (our own sound), then the cheer ("Hooray! You helped the ...") is spoken. | Pending |
| SND-3 | Soft background music loops through the whole app: the person's chosen marimba track (Denis Pavlov, Pixabay 399759), unchanged except for the file format. It is soft on the map, picker, town book, pup house and place-done screens, very quiet during games, bonus rounds and Practice, dips under every spoken word, letter sound and the success tune, and stops when the app goes to the background. | Pending |
| SND-4 | A finished place gives exactly 10 balloons to pop and a party gives 20. A popped balloon never comes back; one that floats away without a tap comes round again. When the last one pops, the screen shows and says "All popped!". The balloon bonus round has exactly 10 balloons, the number needed to finish. | Pending |
| SND-5 | A grown-up switch at the bottom of My town book turns the music on or off. It is the only setting saved, and it stays as set after a restart. Music is on by default. | Pending |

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
| B-5 | The best stars per level (`stars_level-N`) are saved on the phone and survive restarts. A worse score never lowers the best. Stars from the old mission list are no longer counted. | Removed (replaced by B-7) |
| B-7 | The best stars per town place (`stars_town-N`, N = 1 to 86) are saved on the phone and survive restarts. A worse score never lowers the best. Stars from older versions are not counted. | Pending |
| B-2 | The badge shelf on Rescue HQ shows each earned badge. | Removed (each story card shows its earned badges, H-6) |
| B-3 | Pup house: a pup moves in after the child finishes any mission with that pup. Tapping a pup plays its hello line. | Removed (replaced by L-8 and B-6) |
| B-6 | Pup house shows each pup's drawn face once they live there ("Moves in at level N!" before that). Tapping a pup plays its hello line. | Removed (replaced by B-8) |
| B-8 | Pup house: all 7 pups live there from the start, with their drawn faces and the treats earned. Tapping a pup plays its hello line. | Pending |
| B-4 | Total stars unlock treats at 3, 8, 15, 25, 35, 50, 65 and 80 stars (bone, ball, food bowl, teddy, comfy bed, bow, crown, trophy), and the next treat to aim for is shown. Thresholds fit the 30-place town (90 stars max). | Pending |

## 6. Characters and content

| Id | Requirement | Status |
|----|-------------|--------|
| C-1 | Only our own Rescue Crew: **Bolt** (fire pup, 🚒), **Pepper** (farm pup, 🚜), **Tank** (digger pup, 🚧), **Ziggy** (sky pup, 🚁), **Pip** (sea pup, 🚤). | Removed for the family build (replaced by C-5; S-10 brings it back before any release) |
| C-2 | No Paw Patrol (or other franchise) names, art, logos, catchphrases or music. | Removed for the family build (replaced by C-6; S-10 brings it back before any release) |
| C-5 | Family build only: the pups use the TV-show names and personalities the child loves: Chase (police), Marshall (fire), Rubble (digger), Skye (sky), Zuma (sea), Rocky (recycling), Everest (snow). Names and hello lines live **only** in `game/Crew.kt`, so they can be swapped back in one place. | Pending |
| C-6 | No official artwork, logos, theme music or audio from the show. Each pup is our own simple drawing (`ui/PupFace.kt`: face, floppy ears, helmet and collar in the pup's colours, a tag emoji). | Pending |
| C-3 | Pictures are emoji drawn by the phone, plus our own drawn pup faces and balloons; any future art must be our own or properly licensed. | Pending |
| C-7 | Sound effects are our own (made by code). The background music is a Pixabay track used under the Pixabay Content License: allowed in an app, no credit needed, never offered as a separate file to download. | Pending |
| C-4 | Stories and cheers are gentle: animals are helped, nobody is hurt or scared. | Done |

## 7. Privacy and safety (see `docs/ARCHITECTURE.md` section 5)

| Id | Requirement | Status |
|----|-------------|--------|
| S-1 | No Android permissions, including no `INTERNET`. | Done |
| S-2 | No accounts, no sign-in, no personal data (name, age, voice, photo, location, device id). | Done |
| S-3 | No analytics, ads, tracking, crash reporting or third-party SDKs. | Done |
| S-4 | No in-app purchases, web links or store links. | Done |
| S-5 | The only stored data is best stars per town place, which of the 7 pups was picked, and the music on/off switch, in app-private storage. None of it is personal. | Pending |
| S-6 | No microphone, camera or free-text input. | Done |
| S-7 | Phonics clips are replaced with our own or commercially licensed recordings before any store or paid release. Now: single letters are CC0 (nemophones), letter teams are takes from Apache-2.0/MIT voice models (Phonics Studio); the non-commercial MBROLA clips are gone. | Done |
| S-8 | Before a store release: turn off or limit backup (`allowBackup`), enable minify, add release signing, add a parental gate in front of the voice-installer button. | Planned (blocks release) |
| S-10 | Before any store, public or paid release, swap the show names in `game/Crew.kt` back to our own crew (C-1, C-2). The app is private family use until then. | Planned (blocks release) |
| S-9 | Dependencies are pinned to exact versions. Before a store release, turn on Gradle dependency verification and a wrapper checksum. | Done (pinning), Planned (verification) |

## 8. Quality and delivery

| Id | Requirement | Status |
|----|-------------|--------|
| Q-1 | Game and content logic is plain Kotlin with JVM unit tests (84 today). Tests pass before any push to `main`. | Done |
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
| 2026-12-13 | Town map adventure frozen with the person from mockups (T-1 to T-12): pick a pup, travel a town of 5 neighbourhoods and 30 places, bonus party at the end of each. Replaces the level map (L-1 to L-8 removed), which never reached `main`. Opens at the picker the first time (H-9), stars per place (B-7), all pups home (B-8), treats rescaled (B-4), picked pup stored (S-5). |
| 2026-12-13 | Sounds and music picked by the person on a listening page (SND-1 to SND-5, C-7): bubble pop, xylophone success tune, their own soft marimba track that dips under speech, 10 or 20 balloons that don't come back, and a grown-up music switch (S-5 now includes it). |
| 2026-12-15 | Bigger town frozen with the person (G-1 to G-13): 7 new neighbourhoods after Seaside with math (to 99 and times tables to 9 x 9), sight words, sentences, colours, shapes and more kindergarten topics. B-7 now covers 86 places. |
| 2026-12-19 | Draft P-1 to P-5 (Picnic Meadow surprise stages: "Who is hiding?" and good food habits), waiting on the person's OK of the mockups. |
| 2026-12-15 | Pup picker fix (T-1): "Let's go!" was hidden below the pups on smaller phones. It is now pinned at the bottom and the pups scroll above it. |
| 2026-12-13 | Level map (L-1 to L-8) replaces story mode (ST-1 to ST-5, H-6, H-7 removed): 60 levels with random games that get harder, a bonus round every 5 levels (balloons, counting, adding, catching letters), a new pup every 10 levels. Hint now gives 1 star (M-9). Stars saved per level (B-5, S-5), treats rescaled (B-4). Family build uses the show pup names, in `game/Crew.kt` only, with our own drawn faces (C-5, C-6); S-10 swaps them back before any release. |
