"""Reads and validates config/pipelines.yml.

Run from the repo root:
    python tools/pipeline/settings.py            check the file and print the settings
    python tools/pipeline/settings.py --github   also pass them to later GitHub Actions jobs
"""
from __future__ import annotations

import os
import pathlib
import re
import sys

import yaml

SETTINGS_FILE = pathlib.Path("config/pipelines.yml")
LEVELS = ("off", "warn", "block")
SWITCH = ("true", "false")

# Every setting and what it may be: a tuple of allowed values, a range of whole numbers, or a
# pattern the whole value must match.
SCHEMA = {
    "version_name": re.compile(r"[0-9]{1,4}\.[0-9]{1,4}"),
    "toolchain.java": (17, 21),
    "toolchain.runner": ("ubuntu-24.04", "ubuntu-latest"),
    "check.lint": LEVELS,
    "check.docs_updated": LEVELS,
    "check.max_apk_mb": range(1, 201),
    "check.keep_apk_days": range(1, 91),
    "phone_build.enabled": SWITCH,
    "phone_build.branches": re.compile(r"[A-Za-z0-9._/*-]+"),
    "phone_build.when": ("app_changed", "every_push", "manual"),
    "phone_build.keep_days": range(1, 366),
    "signing.certificate_sha256": re.compile(r"[0-9a-f]{64}"),
    "characters": ("family", "own_crew"),
}


class SettingsError(Exception):
    pass


def _flatten(node: yaml.Node, prefix: str = ""):
    """Yields (name, value node, line), keeping line numbers for error messages."""
    if not isinstance(node, yaml.MappingNode):
        raise SettingsError(f"line {node.start_mark.line + 1}: expected 'setting: value' lines")
    for key, value in node.value:
        name = prefix + str(key.value)
        line = key.start_mark.line + 1
        if isinstance(value, yaml.MappingNode) and name not in SCHEMA:
            if not any(known.startswith(name + ".") for known in SCHEMA):
                raise SettingsError(f"line {line}: unknown setting '{name}'")
            yield from _flatten(value, name + ".")
        else:
            yield name, value, line


def _describe(allowed) -> str:
    if isinstance(allowed, re.Pattern):
        return f"text matching {allowed.pattern}"
    if isinstance(allowed, range):
        return f"a whole number from {allowed.start} to {allowed.stop - 1}"
    return " or ".join(str(v) for v in allowed)


def parse(text: str) -> dict[str, str | int]:
    try:
        root = yaml.compose(text, Loader=yaml.SafeLoader)
    except yaml.YAMLError as error:
        raise SettingsError(f"not valid YAML: {error}") from error
    if root is None:
        raise SettingsError("the file is empty")

    settings: dict[str, str | int] = {}
    for name, node, line in _flatten(root):
        if name not in SCHEMA:
            raise SettingsError(f"line {line}: unknown setting '{name}'")
        if name in settings:
            raise SettingsError(f"line {line}: '{name}' is set twice")
        allowed = SCHEMA[name]
        # Compare the text as written: YAML would turn a bare `off` into False.
        written = node.value if isinstance(node, yaml.ScalarNode) else None
        if isinstance(allowed, re.Pattern):
            match = written if written is not None and allowed.fullmatch(written) else None
        else:
            match = next((v for v in allowed if str(v) == written), None)
        if match is None:
            raise SettingsError(f"line {line}: '{name}' must be {_describe(allowed)}")
        settings[name] = match

    missing = [name for name in SCHEMA if name not in settings]
    if missing:
        raise SettingsError(f"missing setting: {', '.join(missing)}")
    return settings


def load(path: pathlib.Path = SETTINGS_FILE) -> dict[str, str | int]:
    return parse(path.read_text(encoding="utf-8"))


def main() -> int:
    try:
        settings = load()
    except (SettingsError, OSError) as error:
        print(f"::error file={SETTINGS_FILE}::{SETTINGS_FILE}: {error}")
        return 1
    lines = [f"{name.replace('.', '_')}={value}" for name, value in settings.items()]
    print("\n".join(lines))
    if "--github" in sys.argv:
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
            out.write("\n".join(lines) + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
