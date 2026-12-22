"""Works out the build's version, and whether this run should end in a signed phone build.

    python tools/pipeline/phone_plan.py <notes file>
Reads GitHub's own variables, writes the answers to GITHUB_OUTPUT and the change list to the file.
"""
from __future__ import annotations

import datetime
import fnmatch
import os
import pathlib
import re
import subprocess
import sys

import settings as pipeline_settings

BUILD_INPUTS = ("app/", "gradle/", "build.gradle", "settings.gradle", "gradle.properties")


def version_code(now: datetime.datetime) -> int:
    """Minutes since 2026 began. It only grows, on every branch, so a newer build always installs."""
    start = datetime.datetime(2026, 1, 1, tzinfo=datetime.timezone.utc)
    return int((now - start).total_seconds() // 60)


def tag(ref: str) -> str:
    return "phone-" + re.sub(r"[^A-Za-z0-9]+", "-", ref.removeprefix("refs/heads/")).strip("-")


def wanted(settings: dict, event: str, ref: str, changed: list[str]) -> bool:
    branch = ref.removeprefix("refs/heads/")
    if settings["phone_build.enabled"] != "true" or event not in ("push", "workflow_dispatch"):
        return False
    if branch == "main" or not fnmatch.fnmatchcase(branch, str(settings["phone_build.branches"])):
        return False
    if event == "workflow_dispatch" or settings["phone_build.when"] == "every_push":
        return True
    return settings["phone_build.when"] == "app_changed" and any(
        path.startswith(BUILD_INPUTS) and not path.startswith("app/src/test/") for path in changed)


def git(*args: str) -> list[str]:
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout.splitlines()


def main(notes_file: str) -> int:
    settings = pipeline_settings.load()
    ref = os.environ["GITHUB_REF"]
    commit = os.environ["GITHUB_SHA"][:7]
    changed = git("diff", "--name-only", "origin/main...HEAD")
    phone = wanted(settings, os.environ["GITHUB_EVENT_NAME"], ref, changed)
    subjects = git("log", "--no-merges", "--format=- %s", "-n", "20", "origin/main..HEAD")

    name = f"{settings['version_name']}-{commit}"
    pathlib.Path(notes_file).write_text(
        f"Test build {name} from `{ref.removeprefix('refs/heads/')}`. Not a release.\n\n"
        "**Changes since main**\n\n" + "\n".join(subjects or ["- none"]) + "\n", encoding="utf-8")
    lines = [
        f"phone={'true' if phone else 'false'}",
        f"version_code={version_code(datetime.datetime.now(datetime.timezone.utc))}",
        f"version_name={name}",
        f"tag={tag(ref)}",
    ]
    print("\n".join(lines))
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        out.write("\n".join(lines) + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
