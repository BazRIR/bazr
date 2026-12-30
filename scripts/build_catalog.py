#!/usr/bin/env python3
"""Build BazR's published catalog.json from catalog/apps/*.json.

Usage:
  python3 scripts/build_catalog.py           # Fetch live latest releases from GitHub API
  python3 scripts/build_catalog.py --offline # Emit catalog without network calls
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

from validate_catalog import validate_directory

ROOT = Path(__file__).resolve().parent.parent
APPS_DIR = ROOT / "catalog" / "apps"
DIST_PATH = ROOT / "catalog" / "dist" / "catalog.json"

CATEGORIES = [
    {"id": "media", "name_fa": "ویدیو و رسانه"},
    {"id": "browser_network", "name_fa": "مرورگر و شبکه"},
    {"id": "tools", "name_fa": "ابزارها و کاربردی"},
    {"id": "games", "name_fa": "بازی و شبیه‌ساز"},
    {"id": "education", "name_fa": "آموزش"},
]


def infer_abi(filename: str) -> str:
    """Infer Android ABI from an APK asset filename."""
    lower = filename.lower()
    if "arm64-v8a" in lower or "arm64" in lower or "aarch64" in lower or "armv8" in lower:
        return "arm64-v8a"
    if "armeabi-v7a" in lower or "armeabi" in lower or "armv7" in lower or "arm32" in lower:
        return "armeabi-v7a"
    if "x86_64" in lower or "x64" in lower:
        return "x86_64"
    if "x86" in lower:
        return "x86"
    return "universal"


def normalize_version(tag: str) -> str:
    """Strip leading 'v' or 'V' prefixes and whitespace from release tags."""
    return tag.strip().lstrip("vV")


def github_get_json(url: str, token: str | None = None) -> dict | list:
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "BazR-Catalog-Builder/1.0",
        "X-GitHub-Api-Version": "2022-11-28",
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=20) as resp:
        return json.loads(resp.read().decode("utf-8"))


def parse_sha256_from_digest(digest: str | None) -> str | None:
    if not digest or not isinstance(digest, str):
        return None
    if digest.lower().startswith("sha256:"):
        value = digest.split(":", 1)[1].strip().lower()
        return value if re.fullmatch(r"[0-9a-f]{64}", value) else None
    return None


def extract_release(release_data: dict, asset_regex: str | None = None) -> dict | None:
    """Convert a GitHub release payload into BazR's compact ReleaseInfo dict."""
    if not isinstance(release_data, dict):
        return None

    pattern = re.compile(asset_regex) if asset_regex else None
    assets: list[dict] = []

    for item in release_data.get("assets", []):
        name = item.get("name", "")
        if not name.lower().endswith(".apk"):
            continue
        if pattern and not pattern.search(name):
            continue
        download_url = item.get("browser_download_url")
        if not download_url:
            continue
        assets.append(
            {
                "name": name,
                "download_url": download_url,
                "size_bytes": int(item.get("size", 0)),
                "abi": infer_abi(name),
                "sha256": parse_sha256_from_digest(item.get("digest")),
            }
        )

    tag = str(release_data.get("tag_name", "")).strip()
    if not tag:
        return None

    body = (release_data.get("body") or "").strip()
    if len(body) > 1500:
        body = body[:1497] + "..."

    return {
        "tag": tag,
        "version": normalize_version(tag),
        "name": (release_data.get("name") or tag).strip(),
        "published_at": release_data.get("published_at") or "",
        "changelog": body,
        "html_url": release_data.get("html_url") or "",
        "assets": assets,
    }


def fetch_latest_release(repo: str, include_prerelease: bool, asset_regex: str | None, token: str | None) -> dict | None:
    if include_prerelease:
        url = f"https://api.github.com/repos/{repo}/releases?per_page=5"
        data = github_get_json(url, token)
        if isinstance(data, list):
            for rel in data:
                if not rel.get("draft"):
                    parsed = extract_release(rel, asset_regex)
                    if parsed and parsed["assets"]:
                        return parsed
        return None

    url = f"https://api.github.com/repos/{repo}/releases/latest"
    data = github_get_json(url, token)
    return extract_release(data, asset_regex) if isinstance(data, dict) else None


def fallback_creator(repo: str) -> dict:
    """Build a minimal primary creator dict from owner/repo."""
    owner = repo.split("/", 1)[0]
    return {
        "login": owner,
        "name": owner,
        "avatar_url": None,
        "html_url": f"https://github.com/{owner}",
        "is_primary": True,
        "contributions": 0,
    }


def extract_creator(repo_data: dict, fallback_repo: str) -> dict:
    """Extract primary creator info from a GitHub /repos/{repo} payload."""
    owner = repo_data.get("owner") if isinstance(repo_data, dict) else None
    if not isinstance(owner, dict) or not owner.get("login"):
        return fallback_creator(fallback_repo)
    login = str(owner["login"])
    return {
        "login": login,
        "name": str(owner.get("name") or login),
        "avatar_url": owner.get("avatar_url"),
        "html_url": owner.get("html_url") or f"https://github.com/{login}",
        "is_primary": True,
        "contributions": 0,
    }


def extract_contributors(payload: list, primary_login: str, limit: int = 6) -> list[dict]:
    """Filter human contributors and exclude the primary owner from the secondary list."""
    if not isinstance(payload, list):
        return []
    result: list[dict] = []
    primary_lower = primary_login.lower()
    for item in payload:
        if not isinstance(item, dict):
            continue
        login = str(item.get("login") or "").strip()
        if not login or login.lower() == primary_lower:
            continue
        if item.get("type") == "Bot" or login.lower().endswith("[bot]"):
            continue
        result.append(
            {
                "login": login,
                "name": login,
                "avatar_url": item.get("avatar_url"),
                "html_url": item.get("html_url") or f"https://github.com/{login}",
                "is_primary": False,
                "contributions": int(item.get("contributions") or 0),
            }
        )
        if len(result) >= limit:
            break
    return result


def fetch_repo_metadata(repo: str, token: str | None) -> tuple[int, dict]:
    """Fetch GitHub stargazers_count and primary creator for a repository."""
    url = f"https://api.github.com/repos/{repo}"
    data = github_get_json(url, token)
    if isinstance(data, dict):
        stars = max(0, int(data.get("stargazers_count") or 0))
        return stars, extract_creator(data, repo)
    return 0, fallback_creator(repo)


def fetch_repo_contributors(repo: str, primary_login: str, token: str | None) -> list[dict]:
    """Fetch top human contributors for a repository."""
    url = f"https://api.github.com/repos/{repo}/contributors?per_page=10"
    data = github_get_json(url, token)
    return extract_contributors(data, primary_login) if isinstance(data, list) else []


def sort_apps_by_stars(apps: list[dict]) -> list[dict]:
    """Sort apps descending by GitHub stars (tie-break: featured desc, name_fa asc)."""
    return sorted(
        apps,
        key=lambda item: (-int(item.get("stars", 0)), not bool(item.get("featured", False)), item.get("name_fa", "")),
    )


def build_catalog(apps_dir: Path = APPS_DIR, offline: bool = False, token: str | None = None) -> dict:
    count, errors = validate_directory(apps_dir)
    if errors:
        raise ValueError(f"Catalog validation failed ({len(errors)} error(s)): {'; '.join(errors)}")

    apps: list[dict] = []
    for path in sorted(apps_dir.glob("*.json")):
        entry = json.loads(path.read_text(encoding="utf-8"))
        latest_release = None
        stars = int(entry.get("stars", 0))
        creator = fallback_creator(entry["repo"])
        contributors: list[dict] = []

        if not offline:
            try:
                stars, creator = fetch_repo_metadata(entry["repo"], token)
            except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError, ValueError) as exc:
                print(f"WARNING: failed to fetch metadata for {entry['repo']}: {exc}", file=sys.stderr)
            try:
                contributors = fetch_repo_contributors(entry["repo"], creator["login"], token)
            except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError, ValueError) as exc:
                print(f"WARNING: failed to fetch contributors for {entry['repo']}: {exc}", file=sys.stderr)
            try:
                latest_release = fetch_latest_release(
                    repo=entry["repo"],
                    include_prerelease=bool(entry.get("include_prerelease", False)),
                    asset_regex=entry.get("asset_regex"),
                    token=token,
                )
            except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError, ValueError) as exc:
                print(f"WARNING: failed to fetch release for {entry['repo']}: {exc}", file=sys.stderr)

        apps.append(
            {
                "id": entry["id"],
                "name_fa": entry["name_fa"],
                "name_en": entry["name_en"],
                "repo": entry["repo"],
                "package_name": entry.get("package_name"),
                "category": entry["category"],
                "description_fa": entry["description_fa"],
                "description_en": entry.get("description_en"),
                "icon_url": entry.get("icon_url"),
                "banner_url": entry.get("banner_url"),
                "featured": bool(entry.get("featured", False)),
                "stars": stars,
                "creator": creator,
                "contributors": contributors,
                "tags": entry.get("tags", []),
                "latest_release": latest_release,
            }
        )

    apps = sort_apps_by_stars(apps)
    return {
        "schema_version": 1,
        "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
        "source_repo": "BazRIR/bazr",
        "categories": CATEGORIES,
        "apps": apps,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Build BazR catalog.json")
    parser.add_argument("--offline", action="store_true", help="Skip GitHub API requests")
    parser.add_argument("--output", type=Path, default=DIST_PATH, help="Output path for catalog.json")
    args = parser.parse_args()

    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    catalog = build_catalog(APPS_DIR, offline=args.offline, token=token)

    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(catalog, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {args.output} with {len(catalog['apps'])} apps (offline={args.offline}).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
