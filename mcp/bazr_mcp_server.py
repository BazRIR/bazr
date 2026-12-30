#!/usr/bin/env python3
"""BazR MCP Server (stdio, JSON-RPC 2.0, stdlib-only).

Allows AI assistants to:
- Search and inspect BazR catalog apps (sorted descending by GitHub stars)
- Submit/register new open-source GitHub repositories into the catalog
- Discover connected Android TV / Android Box devices via adb
- Download, SHA-256 verify, and install/update apps via adb
"""

from __future__ import annotations

import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
SCRIPTS_DIR = ROOT / "scripts"
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

from build_catalog import infer_abi, sort_apps_by_stars  # noqa: E402
from validate_catalog import validate_entry  # noqa: E402

CATALOG_LOCAL_PATH = ROOT / "catalog" / "dist" / "catalog.json"
CATALOG_APPS_DIR = ROOT / "catalog" / "apps"
CATALOG_REMOTE_URL = "https://bazrir.github.io/bazr/catalog.json"
SUBMIT_ISSUE_URL = "https://github.com/BazRIR/bazr/issues/new?template=submit-app.yml"
SERVER_INFO = {"name": "bazr-mcp", "version": "0.1.0"}
PROTOCOL_VERSION = "2024-11-05"


def load_catalog_apps(catalog_path: Path = CATALOG_LOCAL_PATH, allow_remote: bool = False) -> list[dict[str, Any]]:
    if allow_remote:
        try:
            req = urllib.request.Request(
                CATALOG_REMOTE_URL,
                headers={"User-Agent": "BazR-MCP/0.1"},
            )
            with urllib.request.urlopen(req, timeout=10) as resp:
                data = json.loads(resp.read().decode("utf-8"))
                return sort_apps_by_stars(data.get("apps", []))
        except (urllib.error.URLError, TimeoutError, json.JSONDecodeError):
            pass

    if catalog_path.exists():
        data = json.loads(catalog_path.read_text(encoding="utf-8"))
        return sort_apps_by_stars(data.get("apps", []))
    return []


def slugify_id(name_en: str, repo: str) -> str:
    base = name_en.strip() or repo.split("/", 1)[-1]
    slug = re.sub(r"[^a-z0-9]+", "-", base.lower()).strip("-")
    if len(slug) < 2:
        slug = re.sub(r"[^a-z0-9]+", "-", repo.lower()).strip("-")
    return slug[:48]


def select_best_asset(assets: list[dict[str, Any]], supported_abis: list[str]) -> dict[str, Any] | None:
    if not assets:
        return None
    release_assets = [
        a for a in assets if "debug" not in a.get("name", "").lower() and "unsigned" not in a.get("name", "").lower()
    ]
    pool = release_assets or assets
    for abi in supported_abis:
        for asset in pool:
            if str(asset.get("abi") or infer_abi(asset.get("name", ""))).lower() == abi.lower():
                return asset
    for asset in pool:
        if str(asset.get("abi") or infer_abi(asset.get("name", ""))).lower() == "universal":
            return asset
    return pool[0]


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def run_adb(args: list[str], serial: str | None = None) -> subprocess.CompletedProcess[str]:
    adb = shutil.which("adb")
    if not adb:
        raise RuntimeError("adb not found in PATH. Install Android platform-tools first.")
    cmd = [adb]
    if serial:
        cmd.extend(["-s", serial])
    cmd.extend(args)
    return subprocess.run(cmd, capture_output=True, text=True, check=False, timeout=60)


def parse_adb_devices(output: str) -> list[dict[str, str]]:
    devices: list[dict[str, str]] = []
    for line in output.splitlines()[1:]:
        line = line.strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) >= 2:
            devices.append({"serial": parts[0], "state": parts[1]})
    return devices


def tool_search_apps(args: dict[str, Any]) -> dict[str, Any]:
    query = str(args.get("query") or "").strip().lower()
    category = str(args.get("category") or "").strip().lower()
    limit = max(1, min(int(args.get("limit") or 20), 50))
    allow_remote = bool(args.get("live", False))

    apps = load_catalog_apps(allow_remote=allow_remote)
    if category:
        apps = [a for a in apps if str(a.get("category", "")).lower() == category]
    if query:
        apps = [
            a
            for a in apps
            if query in str(a.get("name_fa", "")).lower()
            or query in str(a.get("name_en", "")).lower()
            or query in str(a.get("repo", "")).lower()
            or query in str(a.get("description_fa", "")).lower()
            or any(query in str(t).lower() for t in a.get("tags", []))
        ]

    apps = sort_apps_by_stars(apps)[:limit]
    compact = [
        {
            "id": a.get("id"),
            "name_fa": a.get("name_fa"),
            "name_en": a.get("name_en"),
            "repo": a.get("repo"),
            "category": a.get("category"),
            "stars": a.get("stars", 0),
            "primary_creator": (a.get("creator") or {}).get("login") or str(a.get("repo", "")).split("/")[0],
            "latest_version": (a.get("latest_release") or {}).get("version"),
        }
        for a in apps
    ]
    return {"count": len(compact), "sorted_by": "stars_desc", "apps": compact}


def tool_get_app(args: dict[str, Any]) -> dict[str, Any]:
    target = str(args.get("id_or_repo") or "").strip().lower()
    if not target:
        raise ValueError("id_or_repo is required")
    apps = load_catalog_apps(allow_remote=bool(args.get("live", False)))
    for app in apps:
        if str(app.get("id", "")).lower() == target or str(app.get("repo", "")).lower() == target:
            return app
    raise LookupError(f"App '{target}' not found in BazR catalog.")


def tool_submit_app(args: dict[str, Any], apps_dir: Path = CATALOG_APPS_DIR) -> dict[str, Any]:
    repo = str(args.get("repo") or "").strip()
    repo_match = re.match(r"^(?:https?://github\.com/)?([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+?)(?:\.git)?/?$", repo)
    if not repo_match:
        raise ValueError("Invalid GitHub repository format. Expected owner/repo or https://github.com/owner/repo")
    normalized_repo = repo_match.group(1)

    name_fa = str(args.get("name_fa") or "").strip()
    name_en = str(args.get("name_en") or "").strip()
    category = str(args.get("category") or "tools").strip()
    description_fa = str(args.get("description_fa") or "").strip()
    package_name = str(args.get("package_name") or "").strip() or None
    app_id = str(args.get("id") or "").strip().lower() or slugify_id(name_en, normalized_repo)
    mode = str(args.get("mode") or "local").strip().lower()

    entry: dict[str, Any] = {
        "id": app_id,
        "name_fa": name_fa,
        "name_en": name_en,
        "repo": normalized_repo,
        "category": category,
        "description_fa": description_fa,
        "featured": bool(args.get("featured", False)),
    }
    if package_name:
        entry["package_name"] = package_name
    tags = args.get("tags")
    if isinstance(tags, list) and tags:
        entry["tags"] = [str(t).strip() for t in tags[:8] if str(t).strip()]

    errors = validate_entry(entry, expected_id=app_id)
    if errors:
        raise ValueError("Validation failed: " + "; ".join(errors))

    if mode == "github_issue":
        token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
        body = (
            f"### مخزن گیت‌هاب\n{normalized_repo}\n\n"
            f"### نام فارسی\n{name_fa}\n\n"
            f"### نام انگلیسی\n{name_en}\n\n"
            f"### دسته‌بندی\n{category}\n\n"
            f"### توضیح فارسی\n{description_fa}\n"
        )
        if package_name:
            body += f"\n### نام پکیج\n{package_name}\n"

        if token:
            payload = json.dumps(
                {
                    "title": f"[App] {name_en} ({name_fa})",
                    "body": body,
                    "labels": ["app-submission"],
                }
            ).encode("utf-8")
            req = urllib.request.Request(
                "https://api.github.com/repos/BazRIR/bazr/issues",
                data=payload,
                method="POST",
                headers={
                    "Accept": "application/vnd.github+json",
                    "Authorization": f"Bearer {token}",
                    "Content-Type": "application/json",
                    "User-Agent": "BazR-MCP/0.1",
                },
            )
            with urllib.request.urlopen(req, timeout=15) as resp:
                issue = json.loads(resp.read().decode("utf-8"))
            return {"status": "issue_created", "issue_url": issue.get("html_url"), "entry": entry}

        prefill = f"{SUBMIT_ISSUE_URL}&title=" + urllib.parse.quote(f"[App] {name_en}")
        return {
            "status": "issue_url_ready",
            "message": "GITHUB_TOKEN is not set; open this URL to submit the Issue.",
            "submit_url": prefill,
            "entry": entry,
        }

    apps_dir.mkdir(parents=True, exist_ok=True)
    target_path = apps_dir / f"{app_id}.json"
    if target_path.exists() and not args.get("overwrite", False):
        raise FileExistsError(f"Entry already exists: {target_path.name} (pass overwrite=true to replace)")
    target_path.write_text(json.dumps(entry, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return {"status": "saved_local", "path": str(target_path), "entry": entry}


def tool_list_devices(_args: dict[str, Any]) -> dict[str, Any]:
    res = run_adb(["devices"])
    if res.returncode != 0:
        raise RuntimeError(res.stderr.strip() or "adb devices failed")
    return {"devices": parse_adb_devices(res.stdout)}


def tool_install_app(args: dict[str, Any]) -> dict[str, Any]:
    app = tool_get_app({"id_or_repo": args.get("id_or_repo"), "live": args.get("live", True)})
    serial = str(args.get("serial") or "").strip() or None
    preferred_abi = str(args.get("abi") or "").strip()

    release = app.get("latest_release") or {}
    assets = release.get("assets") or []
    if not assets:
        raise RuntimeError(f"No APK assets found in latest release for {app.get('repo')}.")

    if preferred_abi:
        abis = [preferred_abi]
    else:
        abi_res = run_adb(["shell", "getprop", "ro.product.cpu.abilist"], serial=serial)
        abis = [x.strip() for x in abi_res.stdout.strip().split(",") if x.strip()] or ["arm64-v8a", "armeabi-v7a"]

    asset = select_best_asset(assets, abis)
    if not asset:
        raise RuntimeError("No matching APK asset found.")

    with tempfile.TemporaryDirectory() as tmp:
        apk_path = Path(tmp) / asset["name"]
        req = urllib.request.Request(asset["download_url"], headers={"User-Agent": "BazR-MCP/0.1"})
        with urllib.request.urlopen(req, timeout=120) as resp, apk_path.open("wb") as out:
            shutil.copyfileobj(resp, out)

        expected_sha = asset.get("sha256")
        verified = False
        if expected_sha:
            actual_sha = sha256_file(apk_path)
            if actual_sha.lower() != str(expected_sha).lower():
                raise RuntimeError(f"SHA-256 mismatch for {asset['name']}: expected {expected_sha}, got {actual_sha}")
            verified = True

        install_res = run_adb(["install", "-r", str(apk_path)], serial=serial)
        if install_res.returncode != 0:
            raise RuntimeError(install_res.stderr.strip() or install_res.stdout.strip() or "adb install failed")

    return {
        "status": "installed",
        "app": app.get("id"),
        "version": release.get("version"),
        "asset": asset["name"],
        "abi": asset.get("abi"),
        "sha256_verified": verified,
    }


def tool_check_updates(args: dict[str, Any]) -> dict[str, Any]:
    serial = str(args.get("serial") or "").strip() or None
    apps = load_catalog_apps(allow_remote=bool(args.get("live", False)))
    updates: list[dict[str, Any]] = []
    for app in apps:
        pkg = app.get("package_name")
        latest = (app.get("latest_release") or {}).get("version")
        if not pkg or not latest:
            continue
        res = run_adb(["shell", "dumpsys", "package", pkg], serial=serial)
        match = re.search(r"versionName=([^\s]+)", res.stdout)
        if not match:
            continue
        installed = match.group(1)
        if installed.lstrip("vV") != str(latest).lstrip("vV"):
            updates.append(
                {
                    "id": app.get("id"),
                    "name_fa": app.get("name_fa"),
                    "package_name": pkg,
                    "installed_version": installed,
                    "latest_version": latest,
                }
            )
    return {"updates_available": len(updates), "apps": updates}


TOOLS = [
    {
        "name": "bazr_search_apps",
        "description": "Search or list BazR catalog apps sorted descending by GitHub stars, including primary creator.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "query": {"type": "string", "description": "Optional Persian/English name, repo, or tag filter"},
                "category": {
                    "type": "string",
                    "enum": ["media", "browser_network", "tools", "games", "education"],
                },
                "limit": {"type": "integer", "minimum": 1, "maximum": 50, "default": 20},
                "live": {"type": "boolean", "default": False, "description": "Fetch live catalog.json from GitHub Pages"},
            },
        },
    },
    {
        "name": "bazr_get_app",
        "description": "Get full metadata for a BazR app including primary creator, contributors, latest release, and APKs.",
        "inputSchema": {
            "type": "object",
            "required": ["id_or_repo"],
            "properties": {
                "id_or_repo": {"type": "string", "description": "Catalog app id or GitHub owner/repo"},
                "live": {"type": "boolean", "default": False},
            },
        },
    },
    {
        "name": "bazr_submit_app",
        "description": "Validate and register a new open-source GitHub repo into BazR (locally or via GitHub Issue).",
        "inputSchema": {
            "type": "object",
            "required": ["repo", "name_fa", "name_en", "category", "description_fa"],
            "properties": {
                "repo": {"type": "string", "description": "GitHub owner/repo or full GitHub URL"},
                "name_fa": {"type": "string"},
                "name_en": {"type": "string"},
                "category": {"type": "string", "enum": ["media", "browser_network", "tools", "games", "education"]},
                "description_fa": {"type": "string"},
                "package_name": {"type": "string"},
                "mode": {"type": "string", "enum": ["local", "github_issue"], "default": "local"},
                "overwrite": {"type": "boolean", "default": False},
            },
        },
    },
    {
        "name": "bazr_list_devices",
        "description": "List Android TV / Android Box devices connected over adb.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "bazr_install_app",
        "description": "Select the best ABI APK, verify SHA-256 when available, and install an app via adb.",
        "inputSchema": {
            "type": "object",
            "required": ["id_or_repo"],
            "properties": {
                "id_or_repo": {"type": "string"},
                "serial": {"type": "string"},
                "abi": {"type": "string"},
                "live": {"type": "boolean", "default": True},
            },
        },
    },
    {
        "name": "bazr_check_updates",
        "description": "Compare installed package versions on a connected Android Box against the BazR catalog.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "serial": {"type": "string"},
                "live": {"type": "boolean", "default": False},
            },
        },
    },
]

TOOL_HANDLERS = {
    "bazr_search_apps": tool_search_apps,
    "bazr_get_app": tool_get_app,
    "bazr_submit_app": tool_submit_app,
    "bazr_list_devices": tool_list_devices,
    "bazr_install_app": tool_install_app,
    "bazr_check_updates": tool_check_updates,
}


def handle_request(message: dict[str, Any]) -> dict[str, Any] | None:
    method = message.get("method")
    msg_id = message.get("id")
    params = message.get("params") or {}

    if method == "notifications/initialized":
        return None

    if method == "initialize":
        return {
            "jsonrpc": "2.0",
            "id": msg_id,
            "result": {
                "protocolVersion": PROTOCOL_VERSION,
                "capabilities": {"tools": {}},
                "serverInfo": SERVER_INFO,
            },
        }

    if method == "tools/list":
        return {"jsonrpc": "2.0", "id": msg_id, "result": {"tools": TOOLS}}

    if method == "tools/call":
        name = params.get("name")
        arguments = params.get("arguments") or {}
        handler = TOOL_HANDLERS.get(name)
        if not handler:
            return {
                "jsonrpc": "2.0",
                "id": msg_id,
                "error": {"code": -32601, "message": f"Unknown tool: {name}"},
            }
        try:
            result = handler(arguments)
            return {
                "jsonrpc": "2.0",
                "id": msg_id,
                "result": {
                    "content": [{"type": "text", "text": json.dumps(result, ensure_ascii=False, indent=2)}],
                    "isError": False,
                },
            }
        except Exception as exc:
            return {
                "jsonrpc": "2.0",
                "id": msg_id,
                "result": {
                    "content": [{"type": "text", "text": str(exc)}],
                    "isError": True,
                },
            }

    return {
        "jsonrpc": "2.0",
        "id": msg_id,
        "error": {"code": -32601, "message": f"Method not found: {method}"},
    }


def main() -> int:
    for raw_line in sys.stdin:
        line = raw_line.strip()
        if not line:
            continue
        try:
            message = json.loads(line)
        except json.JSONDecodeError:
            continue
        response = handle_request(message)
        if response is not None:
            sys.stdout.write(json.dumps(response, ensure_ascii=False) + "\n")
            sys.stdout.flush()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
