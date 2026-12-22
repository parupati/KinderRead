"""Did a change to the app also update the docs (CLAUDE.md, docs in the same change)?

    python tools/pipeline/docs_check.py <base commit> <off|warn|block>
"""
from __future__ import annotations

import subprocess
import sys


def docs_missing(changed: list[str]) -> bool:
    app_changed = any(path.startswith("app/src/main/") for path in changed)
    return app_changed and not any(path.endswith(".md") for path in changed)


def main(base: str, level: str) -> int:
    if level == "off":
        return 0
    diff = subprocess.run(
        ["git", "diff", "--name-only", base, "HEAD"], check=True, capture_output=True, text=True)
    if not docs_missing(diff.stdout.splitlines()):
        print("ok    Docs are updated with the app")
        return 0
    kind = "error" if level == "block" else "warning"
    print(f"::{kind}::App code changed but no .md file did. Update REQUIREMENTS.md and docs/ARCHITECTURE.md.")
    return 1 if level == "block" else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
