"""
Regenerates the phonics sound clips in app/src/main/res/raw/phonics_*.ogg.

Why clips: the phone's text-to-speech voice can't say a letter *sound* on its
own. Given "mmm" or "ih" it says "em" or spells "I H", and neural voices add a
vowel to a lone consonant ("fff" comes out as "eff"). MBROLA is different: it
stitches together recordings of a real speaker and plays exactly the phonemes
and durations it is given, so "m for 450 ms" is a pure held "mmm", and "b"
can be a short "b" with only a breath of vowel instead of "buh".

Setup (Debian/Ubuntu or WSL):
    sudo apt-get install mbrola mbrola-us1
    pip install numpy soundfile

Run from the repo root:
    python tools/phonics/generate_clips.py

To tune a sound, edit its row below. Phonemes are MBROLA us1 SAMPA:
  {=a(cat) E=e(bed) I=i(pig) A=o(hot) V=u(sun) i=ee u=oo EI=ay @U=oa @=schwa
  S=sh T=th(thin) N=ng tS=ch dZ=j j=y
Each row is a list of (phoneme, milliseconds). Keep the keys in sync with Phonics.kt.
"""
import pathlib
import subprocess
import tempfile

import numpy as np
import soundfile as sf

VOICE = "/usr/share/mbrola/us1/us1"  # US English, female
PITCH_HZ = 220

VOWEL_MS = 420
HELD_MS = 500
HINT = ("@", 70)  # the smallest vowel that lets a stop consonant be heard

SOUNDS: dict[str, list[tuple[str, int]]] = {
    # short vowels
    "a": [("{", VOWEL_MS)], "e": [("E", VOWEL_MS)], "i": [("I", VOWEL_MS)],
    "o": [("A", VOWEL_MS)], "u": [("V", VOWEL_MS)],
    # long vowels / vowel teams
    "ee": [("i", VOWEL_MS)], "oo": [("u", VOWEL_MS)], "ai": [("EI", VOWEL_MS)],
    "oa": [("@U", VOWEL_MS)],
    # held (continuous) consonants: pure sound, no vowel
    "f": [("f", HELD_MS)], "l": [("l", HELD_MS)], "m": [("m", HELD_MS)],
    "n": [("n", HELD_MS)], "r": [("r", HELD_MS)], "s": [("s", HELD_MS)],
    "v": [("v", HELD_MS)], "z": [("z", HELD_MS)], "sh": [("S", HELD_MS)],
    "th": [("T", HELD_MS)], "ng": [("N", HELD_MS)],
    "x": [("k", 70), ("s", 380)],
    # stop consonants: clipped, with just a hint of vowel ("b", not "buh")
    "b": [("b", 70), HINT], "c": [("k", 80), HINT], "d": [("d", 70), HINT],
    "g": [("g", 70), HINT], "p": [("p", 80), HINT], "t": [("t", 80), HINT],
    "h": [("h", 120), HINT], "j": [("dZ", 110), HINT], "ch": [("tS", 120), HINT],
    "w": [("w", 130), ("@", 60)], "y": [("j", 130), ("@", 60)],
}
# Graphemes that make the same sound share a clip (mapped in Phonics.kt).
#   k, ck -> c    ay -> ai    ll -> l    ss -> s    ff -> f

EDGE_MS = 40  # silence around each sound


def pho(phones: list[tuple[str, int]]) -> str:
    lines = [f"_ {EDGE_MS}"]
    for i, (phone, ms) in enumerate(phones):
        # A gentle fall in pitch sounds natural; a flat pitch sounds robotic.
        start = PITCH_HZ + (15 if i == 0 else 0)
        lines.append(f"{phone} {ms} 0 {start} 100 {PITCH_HZ - 10}")
    lines.append(f"_ {EDGE_MS}")
    return "\n".join(lines) + "\n"


def synthesize(phones: list[tuple[str, int]]) -> tuple[np.ndarray, int]:
    with tempfile.TemporaryDirectory() as tmp:
        src, wav = pathlib.Path(tmp, "in.pho"), pathlib.Path(tmp, "out.wav")
        src.write_text(pho(phones))
        subprocess.run(["mbrola", VOICE, str(src), str(wav)], check=True)
        return sf.read(wav)


def finish(clip: np.ndarray, sr: int) -> np.ndarray:
    fade_in, fade_out = int(sr * 0.01), int(sr * 0.03)
    clip = clip.copy()
    clip[:fade_in] *= np.linspace(0, 1, fade_in)
    clip[-fade_out:] *= np.linspace(1, 0, fade_out)
    # Quiet sounds (f, th) are boosted to the same loudness as the rest.
    return clip / np.abs(clip).max() * 0.9


def main() -> None:
    out_dir = pathlib.Path("app/src/main/res/raw")
    out_dir.mkdir(parents=True, exist_ok=True)
    for old in out_dir.glob("phonics_*.ogg"):
        old.unlink()
    for key, phones in SOUNDS.items():
        clip, sr = synthesize(phones)
        sf.write(out_dir / f"phonics_{key}.ogg", finish(clip, sr), sr, format="OGG", subtype="VORBIS")
        print(f"{key:3} {' '.join(p for p, _ in phones):8} {len(clip) / sr:.2f}s")


if __name__ == "__main__":
    main()
