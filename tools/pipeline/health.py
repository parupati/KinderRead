"""The code part of the health check in docs/ARCHITECTURE.md section 7.

Run from the repo root:
    python tools/pipeline/health.py                 run every check
    python tools/pipeline/health.py --show-names    exit 1 if the app uses TV-show names at all
                                                    (used to keep such builds out of public view)
"""
from __future__ import annotations

import pathlib
import re
import subprocess
import sys
from typing import Callable, Iterable, NamedTuple

import settings as pipeline_settings

APP = "app/src/main/java/app/kinderread/"
CREW = APP + "game/Crew.kt"
STORE = APP + "game/ProgressStore.kt"
SHOW_NAMES = r"paw patrol|chase|marshall|skye|rubble|rocky|zuma|ryder|everest"
GRADLE_FILES = re.compile(r"(^|/)(libs\.versions\.toml|[^/]+\.gradle(\.kts)?)$")
SECRET_FILES = re.compile(r"\.(keystore|jks|p12|pfx|pem)$|(^|/)(google-services\.json|local\.properties)$")
SECRET_TEXT = (
    r"-----BEGIN [A-Z ]*PRIVATE KEY-----|\bAKIA[0-9A-Z]{16}\b|\bAIza[0-9A-Za-z_-]{35}\b"
    r"|\bgh[pousr]_[0-9A-Za-z]{36,}|\bgithub_pat_[0-9A-Za-z_]{50,}"
)


class Check(NamedTuple):
    name: str
    pattern: str
    applies_to: Callable[[str], bool]
    allowed_in: tuple[str, ...] = ()
    ignore_case: bool = False


def in_main(path: str) -> bool:
    return path.startswith("app/src/main/java/")


def checks(characters: str) -> list[Check]:
    return [
        Check("No permissions in the manifest", r"uses-permission",
              lambda p: p.endswith("AndroidManifest.xml")),
        Check("No network, analytics or ads libraries",
              r"okhttp|retrofit|ktor|firebase|analytics|crashlytics|\bads\b|play-services",
              lambda p: bool(GRADLE_FILES.search(p)), ignore_case=True),
        Check("No network code", r"java\.net|HttpURLConnection|URL\(|WebView", in_main),
        Check("Storage only in ProgressStore",
              r"getSharedPreferences|putString|putInt|putBoolean|openFileOutput|androidx\.room|androidx\.datastore",
              in_main, (STORE,)),
        Check("No child input is captured", r"TextField|SpeechRecognizer|MediaRecorder|Camera", in_main),
        Check("Show names only where allowed", SHOW_NAMES, lambda p: p.startswith("app/src/"),
              (CREW,) if characters == "family" else (), ignore_case=True),
        Check("Pure logic has no Android imports", r"^import android",
              lambda p: p.startswith((APP + "data/", APP + "game/")), (STORE,)),
        Check("No dynamic dependency versions", r'"[^"]*\+"|latest\.(release|integration)',
              lambda p: bool(GRADLE_FILES.search(p))),
        Check("No secrets in the repo", SECRET_TEXT, lambda p: True),
    ]


def find(check: Check, files: dict[str, str]) -> list[str]:
    pattern = re.compile(check.pattern, re.IGNORECASE if check.ignore_case else 0)
    return [
        f"{path}:{number}"
        for path, text in files.items()
        if check.applies_to(path) and path not in check.allowed_in
        for number, line in enumerate(text.splitlines(), 1)
        if pattern.search(line)
    ]


def run(files: dict[str, str], characters: str, all_paths: Iterable[str] = ()) -> dict[str, list[str]]:
    """Returns every check's name with the places that break it."""
    results = {check.name: find(check, files) for check in checks(characters)}
    results["No secrets in the repo"] += [p for p in all_paths if SECRET_FILES.search(p)]
    return results


def uses_show_names(files: dict[str, str]) -> bool:
    return any(
        path.startswith("app/src/main/") and re.search(SHOW_NAMES, text, re.IGNORECASE)
        for path, text in files.items()
    )


def tracked_files() -> tuple[list[str], dict[str, str]]:
    listed = subprocess.run(["git", "ls-files", "-z"], check=True, capture_output=True, text=True)
    paths = [p for p in listed.stdout.split("\0") if p]
    files = {}
    for path in paths:
        data = pathlib.Path(path).read_bytes()
        if b"\0" not in data:
            files[path] = data.decode("utf-8", errors="replace")
    return paths, files


def main() -> int:
    paths, files = tracked_files()
    if "--show-names" in sys.argv:
        return 1 if uses_show_names(files) else 0
    failed = False
    for name, places in run(files, str(pipeline_settings.load()["characters"]), paths).items():
        print(f"{'FAIL' if places else 'ok  '}  {name}")
        for place in places:
            # The place only, never the matching text: it could be a secret.
            print(f"::error::{name}: {place}")
        failed = failed or bool(places)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
