#!/usr/bin/env python3
"""Resolve an immutable GitHub Release tag, versionName, and versionCode for BazR."""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path
from typing import Iterable

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_GRADLE_FILE = REPO_ROOT / "app" / "build.gradle.kts"

TAG_PATTERN = re.compile(r"^v[A-Za-z0-9._-]+$")
VERSION_CODE_PATTERN = re.compile(
    r"^\s*versionCode\s*=\s*(?:.*?\?:\s*)?(\d+)\s*$",
    re.MULTILINE,
)
VERSION_NAME_PATTERN = re.compile(
    r'^\s*versionName\s*=\s*(?:.*?\?:\s*)?"([^"]+)"\s*$',
    re.MULTILINE,
)


def parse_gradle_defaults(gradle_text: str) -> tuple[int, str]:
    """Extract default versionCode and versionName literals from app/build.gradle.kts."""
    code_match = VERSION_CODE_PATTERN.search(gradle_text)
    name_match = VERSION_NAME_PATTERN.search(gradle_text)
    if not code_match:
        raise ValueError("Could not find default versionCode in app/build.gradle.kts")
    if not name_match:
        raise ValueError("Could not find default versionName in app/build.gradle.kts")

    version_code = int(code_match.group(1))
    version_name = name_match.group(1).strip()
    if version_code < 1:
        raise ValueError(f"versionCode must be >= 1, got {version_code}")
    if not version_name:
        raise ValueError("versionName must not be empty")
    return version_code, version_name


def validate_tag(tag: str) -> str:
    """Validate that a release tag is safe, starts with 'v', and avoids traversal."""
    cleaned = tag.strip()
    if not cleaned or ".." in cleaned or len(cleaned) > 128 or not TAG_PATTERN.match(cleaned):
        raise ValueError(f"Invalid release tag: {tag!r} (expected format like 'v0.1.0')")
    return cleaned


def resolve_release(
    *,
    base_version_code: int,
    base_version_name: str,
    existing_tags: Iterable[str],
    ref: str,
    event_name: str,
    run_number: int,
    manual_tag: str = "",
) -> dict[str, object]:
    """Determine tag, version_name, version_code, and is_auto_build deterministically."""
    if base_version_code < 1:
        raise ValueError(f"base_version_code must be >= 1, got {base_version_code}")
    clean_base_name = base_version_name.strip().lstrip("vV")
    if not clean_base_name:
        raise ValueError("base_version_name must not be empty")

    tags_set = {t.strip() for t in existing_tags if t and t.strip()}
    safe_run = max(1, int(run_number))

    if manual_tag.strip():
        tag = validate_tag(manual_tag)
        return {
            "tag": tag,
            "version_name": tag[1:],
            "version_code": max(base_version_code, safe_run),
            "is_auto_build": False,
        }

    if event_name == "push" and ref.startswith("refs/tags/"):
        raw_tag = ref[len("refs/tags/") :]
        tag = validate_tag(raw_tag)
        return {
            "tag": tag,
            "version_name": tag[1:],
            "version_code": max(base_version_code, safe_run),
            "is_auto_build": False,
        }

    base_tag = validate_tag(f"v{clean_base_name}")
    if base_tag not in tags_set:
        return {
            "tag": base_tag,
            "version_name": clean_base_name,
            "version_code": max(base_version_code, safe_run),
            "is_auto_build": False,
        }

    suffix = safe_run
    while f"{base_tag}-build.{suffix}" in tags_set:
        suffix += 1
    tag = validate_tag(f"{base_tag}-build.{suffix}")
    return {
        "tag": tag,
        "version_name": tag[1:],
        "version_code": max(base_version_code + 1, suffix),
        "is_auto_build": True,
    }


def list_git_tags(repo_root: Path) -> list[str]:
    result = subprocess.run(
        ["git", "tag", "--list", "v*"],
        cwd=repo_root,
        capture_output=True,
        text=True,
        check=True,
    )
    return [line.strip() for line in result.stdout.splitlines() if line.strip()]


def write_github_output(path: Path, data: dict[str, object]) -> None:
    with path.open("a", encoding="utf-8") as handle:
        for key, value in data.items():
            if isinstance(value, bool):
                encoded = "true" if value else "false"
            else:
                encoded = str(value)
            handle.write(f"{key}={encoded}\n")


def main() -> int:
    parser = argparse.ArgumentParser(description="Resolve BazR release tag and version metadata.")
    parser.add_argument("--gradle-file", type=Path, default=DEFAULT_GRADLE_FILE)
    parser.add_argument("--ref", default=os.environ.get("GITHUB_REF", "refs/heads/main"))
    parser.add_argument("--event", default=os.environ.get("GITHUB_EVENT_NAME", "push"))
    parser.add_argument("--run-number", type=int, default=int(os.environ.get("GITHUB_RUN_NUMBER", "1")))
    parser.add_argument("--manual-tag", default=os.environ.get("MANUAL_TAG", ""))
    parser.add_argument("--github-output", type=Path, default=None)
    args = parser.parse_args()

    gradle_text = args.gradle_file.read_text(encoding="utf-8")
    base_code, base_name = parse_gradle_defaults(gradle_text)
    existing_tags = list_git_tags(args.gradle_file.parent.parent)
    resolved = resolve_release(
        base_version_code=base_code,
        base_version_name=base_name,
        existing_tags=existing_tags,
        ref=args.ref,
        event_name=args.event,
        run_number=args.run_number,
        manual_tag=args.manual_tag,
    )

    if args.github_output is not None:
        write_github_output(args.github_output, resolved)

    print(json.dumps(resolved, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
