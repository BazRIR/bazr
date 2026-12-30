"""Unit tests for BazR catalog validation and build helpers."""

from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPTS_DIR = Path(__file__).resolve().parent.parent
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

from build_catalog import (
    build_catalog,
    extract_contributors,
    extract_creator,
    extract_release,
    infer_abi,
    normalize_version,
    sort_apps_by_stars,
)
from validate_catalog import validate_directory, validate_entry


class CatalogValidationTests(unittest.TestCase):
    def test_repo_catalog_is_valid(self) -> None:
        count, errors = validate_directory()
        self.assertGreaterEqual(count, 5)
        self.assertEqual(errors, [])

    def test_valid_entry_passes(self) -> None:
        entry = {
            "id": "demo-app",
            "name_fa": "برنامه نمونه",
            "name_en": "Demo App",
            "repo": "BazRIR/demo-app",
            "package_name": "ir.bazr.demo",
            "category": "tools",
            "description_fa": "یک برنامه آزمایشی برای تست ساختار کاتالوگ بازآر.",
        }
        self.assertEqual(validate_entry(entry, expected_id="demo-app"), [])

    def test_invalid_repo_and_category_fail(self) -> None:
        entry = {
            "id": "bad",
            "name_fa": "بد",
            "name_en": "Bad",
            "repo": "https://github.com/not-short-format",
            "category": "invalid_cat",
            "description_fa": "توضیح تست",
        }
        errors = validate_entry(entry, expected_id="bad")
        self.assertTrue(any("invalid repo" in e for e in errors))
        self.assertTrue(any("invalid category" in e for e in errors))

    def test_duplicate_repo_detected(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = Path(tmp)
            for idx in (1, 2):
                (d / f"app-{idx}.json").write_text(
                    json.dumps(
                        {
                            "id": f"app-{idx}",
                            "name_fa": "اپ",
                            "name_en": "App",
                            "repo": "Owner/SameRepo",
                            "category": "media",
                            "description_fa": "توضیح تستی برای بررسی تکرار مخزن.",
                        }
                    ),
                    encoding="utf-8",
                )
            _, errors = validate_directory(d)
            self.assertTrue(any("duplicate repo" in e for e in errors))


class CatalogBuildTests(unittest.TestCase):
    def test_infer_abi(self) -> None:
        self.assertEqual(infer_abi("SmartTube_stable_arm64-v8a.apk"), "arm64-v8a")
        self.assertEqual(infer_abi("app-armeabi-v7a-release.apk"), "armeabi-v7a")
        self.assertEqual(infer_abi("app-x86_64.apk"), "x86_64")
        self.assertEqual(infer_abi("app-x86.apk"), "x86")
        self.assertEqual(infer_abi("app-universal.apk"), "universal")

    def test_normalize_version(self) -> None:
        self.assertEqual(normalize_version("v24.10"), "24.10")
        self.assertEqual(normalize_version(" V1.2.3 "), "1.2.3")

    def test_extract_release_filters_apks_and_parses_digest(self) -> None:
        digest = "a" * 64
        payload = {
            "tag_name": "v1.5.0",
            "name": "Release 1.5.0",
            "published_at": "2026-12-01T10:00:00Z",
            "body": "Bug fixes",
            "html_url": "https://github.com/BazRIR/demo/releases/tag/v1.5.0",
            "assets": [
                {
                    "name": "demo-arm64-v8a.apk",
                    "browser_download_url": "https://github.com/BazRIR/demo/releases/download/v1.5.0/demo-arm64-v8a.apk",
                    "size": 123456,
                    "digest": f"sha256:{digest}",
                },
                {
                    "name": "checksums.txt",
                    "browser_download_url": "https://github.com/BazRIR/demo/releases/download/v1.5.0/checksums.txt",
                    "size": 100,
                },
            ],
        }
        rel = extract_release(payload)
        assert rel is not None
        self.assertEqual(rel["version"], "1.5.0")
        self.assertEqual(len(rel["assets"]), 1)
        self.assertEqual(rel["assets"][0]["abi"], "arm64-v8a")
        self.assertEqual(rel["assets"][0]["sha256"], digest)

    def test_sort_apps_by_stars_descending(self) -> None:
        apps = [
            {"id": "low", "name_fa": "آ", "featured": True, "stars": 120},
            {"id": "high", "name_fa": "ب", "featured": False, "stars": 25000},
            {"id": "mid", "name_fa": "پ", "featured": False, "stars": 3400},
        ]
        sorted_ids = [a["id"] for a in sort_apps_by_stars(apps)]
        self.assertEqual(sorted_ids, ["high", "mid", "low"])

    def test_extract_creator_and_contributors_filters_bots(self) -> None:
        creator = extract_creator(
            {
                "owner": {
                    "login": "yuliskov",
                    "avatar_url": "https://avatars.githubusercontent.com/u/1",
                    "html_url": "https://github.com/yuliskov",
                }
            },
            "yuliskov/SmartTube",
        )
        self.assertTrue(creator["is_primary"])
        self.assertEqual(creator["login"], "yuliskov")

        contributors = extract_contributors(
            [
                {"login": "yuliskov", "type": "User", "contributions": 900},
                {"login": "dependabot[bot]", "type": "Bot", "contributions": 40},
                {"login": "alice", "type": "User", "contributions": 25},
                {"login": "bob", "type": "User", "contributions": 10},
            ],
            primary_login="yuliskov",
        )
        self.assertEqual([c["login"] for c in contributors], ["alice", "bob"])

    def test_offline_build_succeeds(self) -> None:
        catalog = build_catalog(offline=True)
        self.assertEqual(catalog["schema_version"], 1)
        self.assertEqual(catalog["source_repo"], "BazRIR/bazr")
        self.assertGreaterEqual(len(catalog["apps"]), 5)
        self.assertIn("stars", catalog["apps"][0])
        self.assertTrue(catalog["apps"][0]["creator"]["is_primary"])


if __name__ == "__main__":
    unittest.main()
