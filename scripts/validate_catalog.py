#!/usr/bin/env python3
"""Validate BazR catalog entries under catalog/apps/*.json."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APPS_DIR = ROOT / "catalog" / "apps"
ANNOUNCEMENT_PATH = ROOT / "catalog" / "announcement.json"

ID_PATTERN = re.compile(r"^[a-z0-9][a-z0-9-]{1,48}$")
ANNOUNCEMENT_ID_PATTERN = re.compile(r"^[a-z0-9][a-z0-9-]{1,63}$")
REPO_PATTERN = re.compile(r"^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
PACKAGE_PATTERN = re.compile(r"^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$")
HTTPS_PATTERN = re.compile(r"^https://.+")

ANNOUNCEMENT_REQUIRED_FIELDS = ("id", "enabled", "title", "message", "type")
ANNOUNCEMENT_ALLOWED_FIELDS = {
    "id",
    "enabled",
    "title",
    "message",
    "type",
    "created_at",
    "action_label",
    "action_url",
}
ALLOWED_ANNOUNCEMENT_TYPES = {"info", "update", "warning", "important"}

REQUIRED_FIELDS = ("id", "name_fa", "name_en", "repo", "category", "description_fa")
ALLOWED_FIELDS = {
    "id",
    "name_fa",
    "name_en",
    "repo",
    "package_name",
    "category",
    "description_fa",
    "description_en",
    "icon_url",
    "banner_url",
    "featured",
    "tags",
    "asset_regex",
    "include_prerelease",
}
ALLOWED_CATEGORIES = {"media", "browser_network", "tools", "games", "education"}


def validate_entry(data: dict, expected_id: str | None = None) -> list[str]:
    """Return a list of validation error messages for a single catalog entry."""
    errors: list[str] = []
    if not isinstance(data, dict):
        return ["entry must be a JSON object"]

    unknown = set(data.keys()) - ALLOWED_FIELDS
    if unknown:
        errors.append(f"unknown fields: {', '.join(sorted(unknown))}")

    for field in REQUIRED_FIELDS:
        val = data.get(field)
        if not isinstance(val, str) or not val.strip():
            errors.append(f"missing or empty required field: {field}")

    app_id = data.get("id")
    if isinstance(app_id, str):
        if not ID_PATTERN.match(app_id):
            errors.append(f"invalid id '{app_id}' (expected lowercase slug)")
        if expected_id is not None and app_id != expected_id:
            errors.append(f"id '{app_id}' does not match filename '{expected_id}.json'")

    repo = data.get("repo")
    if isinstance(repo, str):
        if not REPO_PATTERN.match(repo) or ".." in repo or any(part in ("", ".") for part in repo.split("/")):
            errors.append(f"invalid repo '{repo}' (expected owner/repo)")

    category = data.get("category")
    if isinstance(category, str) and category not in ALLOWED_CATEGORIES:
        errors.append(
            f"invalid category '{category}' (allowed: {', '.join(sorted(ALLOWED_CATEGORIES))})"
        )

    pkg = data.get("package_name")
    if pkg is not None and (not isinstance(pkg, str) or not PACKAGE_PATTERN.match(pkg)):
        errors.append(f"invalid package_name '{pkg}'")

    for url_field in ("icon_url", "banner_url"):
        url = data.get(url_field)
        if url is not None and (not isinstance(url, str) or not HTTPS_PATTERN.match(url)):
            errors.append(f"{url_field} must start with https://")

    if "featured" in data and not isinstance(data["featured"], bool):
        errors.append("featured must be a boolean")

    if "include_prerelease" in data and not isinstance(data["include_prerelease"], bool):
        errors.append("include_prerelease must be a boolean")

    tags = data.get("tags")
    if tags is not None:
        if not isinstance(tags, list) or len(tags) > 8 or not all(isinstance(t, str) and t.strip() for t in tags):
            errors.append("tags must be a list of up to 8 non-empty strings")

    asset_regex = data.get("asset_regex")
    if asset_regex is not None:
        if not isinstance(asset_regex, str):
            errors.append("asset_regex must be a string")
        else:
            try:
                re.compile(asset_regex)
            except re.error as exc:
                errors.append(f"invalid asset_regex: {exc}")

    return errors


def validate_directory(apps_dir: Path = APPS_DIR) -> tuple[int, list[str]]:
    """Validate all JSON files in apps_dir. Returns (count, errors)."""
    if not apps_dir.exists():
        return 0, [f"directory does not exist: {apps_dir}"]

    files = sorted(apps_dir.glob("*.json"))
    all_errors: list[str] = []
    seen_ids: set[str] = set()
    seen_repos: set[str] = set()
    seen_packages: set[str] = set()

    for path in files:
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as exc:
            all_errors.append(f"{path.name}: invalid JSON ({exc})")
            continue

        errs = validate_entry(data, expected_id=path.stem)
        for err in errs:
            all_errors.append(f"{path.name}: {err}")

        app_id = data.get("id")
        if isinstance(app_id, str):
            if app_id in seen_ids:
                all_errors.append(f"{path.name}: duplicate id '{app_id}'")
            seen_ids.add(app_id)

        repo = data.get("repo")
        if isinstance(repo, str):
            repo_key = repo.lower()
            if repo_key in seen_repos:
                all_errors.append(f"{path.name}: duplicate repo '{repo}'")
            seen_repos.add(repo_key)

        package_name = data.get("package_name")
        if isinstance(package_name, str) and package_name.strip():
            pkg_key = package_name.strip().lower()
            if pkg_key in seen_packages:
                all_errors.append(f"{path.name}: duplicate package_name '{package_name}'")
            seen_packages.add(pkg_key)

    return len(files), all_errors


def validate_announcement(data: dict) -> list[str]:
    """Return a list of validation error messages for catalog/announcement.json."""
    errors: list[str] = []
    if not isinstance(data, dict):
        return ["announcement must be a JSON object"]

    unknown = set(data.keys()) - ANNOUNCEMENT_ALLOWED_FIELDS
    if unknown:
        errors.append(f"unknown fields: {', '.join(sorted(unknown))}")

    for field in ANNOUNCEMENT_REQUIRED_FIELDS:
        if field not in data:
            errors.append(f"missing required field: {field}")

    ann_id = data.get("id")
    if not isinstance(ann_id, str) or not ANNOUNCEMENT_ID_PATTERN.match(ann_id):
        errors.append(f"invalid announcement id '{ann_id}' (expected lowercase slug)")

    if "enabled" in data and not isinstance(data["enabled"], bool):
        errors.append("enabled must be a boolean")

    for text_field, max_len in (("title", 120), ("message", 1200)):
        val = data.get(text_field)
        if not isinstance(val, str) or not val.strip():
            errors.append(f"missing or empty required field: {text_field}")
        elif len(val) > max_len:
            errors.append(f"{text_field} exceeds maximum length of {max_len} characters")

    ann_type = data.get("type")
    if not isinstance(ann_type, str) or ann_type not in ALLOWED_ANNOUNCEMENT_TYPES:
        errors.append(
            f"invalid type '{ann_type}' (allowed: {', '.join(sorted(ALLOWED_ANNOUNCEMENT_TYPES))})"
        )

    created_at = data.get("created_at")
    if created_at is not None and not isinstance(created_at, str):
        errors.append("created_at must be a string")

    action_label = data.get("action_label")
    if action_label is not None:
        if not isinstance(action_label, str) or len(action_label) > 60:
            errors.append("action_label must be a string up to 60 characters")

    action_url = data.get("action_url")
    if action_url is not None and (not isinstance(action_url, str) or not HTTPS_PATTERN.match(action_url)):
        errors.append("action_url must start with https://")

    return errors


def validate_announcement_file(path: Path = ANNOUNCEMENT_PATH) -> list[str]:
    """Validate announcement.json if it exists. Returns list of errors."""
    if not path.exists():
        return []
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        return [f"{path.name}: invalid JSON ({exc})"]
    return [f"{path.name}: {err}" for err in validate_announcement(data)]


def main() -> int:
    count, errors = validate_directory()
    errors.extend(validate_announcement_file())
    if errors:
        print(f"Catalog validation FAILED ({len(errors)} error(s) across {count} file(s)):", file=sys.stderr)
        for err in errors:
            print(f"  - {err}", file=sys.stderr)
        return 1
    print(f"Catalog validation PASSED ({count} app(s) verified).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
