"""
Builds the phonics sound clips in app/src/main/res/raw/phonics_*.ogg from the
recordings listed in tools/phonics/sources.json.

Why recorded sources: a text-to-speech voice can't say a letter *sound* on its
own (asked for "mmm" it says "em"), and the old MBROLA clips sounded robotic and
were licensed for non-commercial use only. Every source in sources.json is CC0,
Apache-2.0 or MIT, so the clips can ship in a paid app.

What the cleanup does to every clip, so they all sound the same in the app:
  1. removes DC offset and low rumble (high-pass at 70 Hz)
  2. trims silence and breath before and after the sound
  3. smooth 8 ms fade in and 30 ms fade out (no clicks)
  4. matches loudness: every clip is set to the same K-weighted level over its
     voiced part, then limited to a -1 dBFS peak
  5. adds 15 ms of silence in front and 60 ms after, so the phone's player
     never cuts the start or the tail

Setup:  pip install numpy scipy soundfile pyloudnorm   (and ffmpeg on PATH)
Run from the repo root:  python tools/phonics/build_clips.py
Downloads are pinned to a commit and cached in tools/phonics/.cache (git-ignored).
"""
from __future__ import annotations

import hashlib
import json
import pathlib
import subprocess
import sys
import urllib.request

import numpy as np
import pyloudnorm
import soundfile as sf
from scipy.signal import butter, sosfiltfilt

SR = 24000
TARGET_LUFS = -20.0      # K-weighted level of the voiced part
PEAK_DBFS = -1.0
FADE_IN_MS, FADE_OUT_MS = 8, 30
PAD_IN_MS, PAD_OUT_MS = 15, 60
FRAME_MS = 10
GATE_DB = 35             # frames more than this below the loudest frame count as silence
KEEP_MS = 20             # keep this much before the first and after the last voiced frame

HERE = pathlib.Path(__file__).parent
CACHE = HERE / ".cache"
OUT_DIR = pathlib.Path("app/src/main/res/raw")


def fetch(url: str) -> pathlib.Path:
    CACHE.mkdir(exist_ok=True)
    path = CACHE / (hashlib.sha1(url.encode()).hexdigest()[:16] + pathlib.Path(url).suffix)
    if not path.exists():
        with urllib.request.urlopen(url, timeout=60) as r:
            path.write_bytes(r.read())
    return path


def decode(path: pathlib.Path) -> np.ndarray:
    raw = subprocess.run(
        ["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
        check=True, capture_output=True,
    ).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)


def frame_db(x: np.ndarray) -> np.ndarray:
    n = int(SR * FRAME_MS / 1000)
    frames = x[: len(x) // n * n].reshape(-1, n)
    return 10 * np.log10(np.mean(frames**2, axis=1) + 1e-12)


def k_weighted_db(x: np.ndarray) -> float:
    """Mean K-weighted power of the voiced part (BS.1770 filters, without the 400 ms blocks)."""
    meter = pyloudnorm.Meter(SR)
    y = x.copy()
    for f in meter._filters.values():
        y = f.apply_filter(y)
    db = frame_db(y)
    voiced = db > db.max() - GATE_DB
    n = int(SR * FRAME_MS / 1000)
    power = np.mean([np.mean(y[i * n:(i + 1) * n] ** 2) for i in np.flatnonzero(voiced)])
    return -0.691 + 10 * np.log10(power)


def clean(x: np.ndarray) -> np.ndarray:
    x = x - x.mean()
    x = sosfiltfilt(butter(4, 70, "highpass", fs=SR, output="sos"), x)

    db = frame_db(x)
    voiced = np.flatnonzero(db > db.max() - GATE_DB)
    n = int(SR * FRAME_MS / 1000)
    keep = int(SR * KEEP_MS / 1000)
    start = max(0, voiced[0] * n - keep)
    end = min(len(x), (voiced[-1] + 1) * n + keep)
    x = x[start:end].copy()

    fi, fo = int(SR * FADE_IN_MS / 1000), int(SR * FADE_OUT_MS / 1000)
    x[:fi] *= 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, fi))
    x[-fo:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, fo))

    x *= 10 ** ((TARGET_LUFS - k_weighted_db(x)) / 20)
    peak_limit = 10 ** (PEAK_DBFS / 20)
    if np.abs(x).max() > peak_limit:
        x *= peak_limit / np.abs(x).max()

    return np.concatenate([np.zeros(int(SR * PAD_IN_MS / 1000)), x, np.zeros(int(SR * PAD_OUT_MS / 1000))])


def build(url: str) -> np.ndarray:
    return clean(decode(fetch(url)))


def main() -> None:
    sources = json.loads((HERE / "sources.json").read_text())
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    keys = set()
    for key, src in sources["clips"].items():
        clip = build(src["url"])
        sf.write(OUT_DIR / f"phonics_{key}.ogg", clip, SR, format="OGG", subtype="VORBIS")
        keys.add(key)
        print(f"{key:3} {len(clip) / SR:.2f}s  {src['license']:10} {src['credit']}")
    stale = [p for p in OUT_DIR.glob("phonics_*.ogg") if p.stem.removeprefix("phonics_") not in keys]
    for p in stale:
        print(f"note: {p.name} has no source and was left as is", file=sys.stderr)


if __name__ == "__main__":
    main()
