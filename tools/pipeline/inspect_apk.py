"""Looks inside the finished APK, after every library has been merged in.

    python tools/pipeline/inspect_apk.py <apk> <max size in MB>
Needs ANDROID_HOME (the Android SDK), for its aapt2 tool.
"""
from __future__ import annotations

import os
import pathlib
import re
import subprocess
import sys

PACKAGE = "app.kinderread"
# AndroidX adds this one for the app's own use. It gives no access to anything on the phone.
ALLOWED_PERMISSIONS = {PACKAGE + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}


def problems(dump: str, size_bytes: int, max_mb: int) -> list[str]:
    found = []
    package = re.search(r"^package: (\S+)", dump, re.MULTILINE)
    if not package or package.group(1) != PACKAGE:
        found.append(f"expected package {PACKAGE}, found {package.group(1) if package else 'none'}")
    asked = set(re.findall(r"^uses-permission[^:]*: name='([^']+)'", dump, re.MULTILINE))
    found += [f"asks for permission {name}" for name in sorted(asked - ALLOWED_PERMISSIONS)]
    if size_bytes > max_mb * 1024 * 1024:
        found.append(f"is {size_bytes / 1024 / 1024:.1f} MB, over the {max_mb} MB limit")
    return found


def aapt2() -> str:
    tools = pathlib.Path(os.environ["ANDROID_HOME"], "build-tools").glob("*/aapt2")
    return str(max(tools, key=lambda p: [int(n) for n in re.findall(r"\d+", p.parent.name)]))


def main(apk: str, max_mb: int) -> int:
    dump = subprocess.run(
        [aapt2(), "dump", "permissions", apk], check=True, capture_output=True, text=True).stdout
    size = pathlib.Path(apk).stat().st_size
    found = problems(dump, size, max_mb)
    for problem in found:
        print(f"::error::The APK {problem}")
    if not found:
        print(f"ok    APK: no permissions, {size / 1024 / 1024:.1f} MB")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], int(sys.argv[2])))
