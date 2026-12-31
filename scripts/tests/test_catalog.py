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
    aggregate_project_contributors,
    build_catalog,
    extract_contributors,
    extract_creator,
    extract_release,
    infer_abi,
    is_allowed_release_url,
    load_active_announcement,
    normalize_version,
    sort_apps_by_stars,
)
from validate_catalog import validate_announcement, validate_announcement_file, validate_directory, validate_entry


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

    def test_repo_path_traversal_rejected(self) -> None:
        entry = {
            "id": "bad-repo",
            "name_fa": "بد",
            "name_en": "Bad",
            "repo": "../secret",
            "category": "tools",
            "description_fa": "توضیح تست برای بررسی مسیر نامعتبر مخزن.",
        }
        errors = validate_entry(entry, expected_id="bad-repo")
        self.assertTrue(any("invalid repo" in e for e in errors))

    def test_duplicate_package_name_detected(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = Path(tmp)
            for idx in (1, 2):
                (d / f"app-{idx}.json").write_text(
                    json.dumps(
                        {
                            "id": f"app-{idx}",
                            "name_fa": "اپ",
                            "name_en": "App",
                            "repo": f"Owner/Repo{idx}",
                            "package_name": "com.example.SamePkg",
                            "category": "media",
                            "description_fa": "توضیح تستی برای بررسی تکرار شناسه پکیج.",
                        }
                    ),
                    encoding="utf-8",
                )
            _, errors = validate_directory(d)
            self.assertTrue(any("duplicate package_name" in e for e in errors))


class CatalogBuildTests(unittest.TestCase):
    def test_is_allowed_release_url(self) -> None:
        self.assertTrue(
            is_allowed_release_url(
                "https://github.com/BazRIR/demo/releases/download/v1.0/demo.apk",
                repo="BazRIR/demo",
            )
        )
        self.assertFalse(
            is_allowed_release_url(
                "http://github.com/BazRIR/demo/releases/download/v1.0/demo.apk",
                repo="BazRIR/demo",
            )
        )
        self.assertFalse(
            is_allowed_release_url(
                "https://evil.example.com/BazRIR/demo/releases/download/v1.0/demo.apk",
                repo="BazRIR/demo",
            )
        )
        self.assertFalse(
            is_allowed_release_url(
                "https://github.com/OtherOwner/OtherRepo/releases/download/v1.0/demo.apk",
                repo="BazRIR/demo",
            )
        )
        self.assertFalse(
            is_allowed_release_url(
                "https://github.com/BazRIR/demo/releases/download/../evil.apk",
                repo="BazRIR/demo",
            )
        )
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

    def test_aggregate_project_contributors_ranks_by_pr_count(self) -> None:
        pulls = [
            {
                "user": {"login": "sara", "type": "User", "avatar_url": "https://img/sara", "html_url": "https://github.com/sara"},
                "merged_at": "2026-12-01T10:00:00Z",
            },
            {
                "user": {"login": "dependabot[bot]", "type": "Bot", "avatar_url": "https://img/bot"},
                "merged_at": "2026-12-02T10:00:00Z",
            },
            {
                "user": {"login": "ali", "type": "User", "avatar_url": "https://img/ali", "html_url": "https://github.com/ali"},
                "merged_at": "2026-12-03T10:00:00Z",
            },
            {
                "user": {"login": "ali", "type": "User", "avatar_url": "https://img/ali"},
                "merged_at": None,
            },
            {
                "user": {"login": "ali", "type": "User", "avatar_url": "https://img/ali"},
                "merged_at": "2026-12-05T10:00:00Z",
            },
            {
                "user": {"login": "reza", "type": "User", "avatar_url": "https://img/reza"},
                "merged_at": None,
            },
            {"user": None, "merged_at": None},
        ]
        result = aggregate_project_contributors(pulls, user_names={"ali": "Ali Rahimi", "sara": "Sara N."})
        self.assertEqual([c["login"] for c in result], ["ali", "sara", "reza"])
        self.assertEqual(result[0]["name"], "Ali Rahimi")
        self.assertEqual(result[0]["pr_count"], 3)
        self.assertEqual(result[0]["merged_pr_count"], 2)
        self.assertEqual(result[1]["name"], "Sara N.")
        self.assertEqual(result[1]["pr_count"], 1)
        self.assertEqual(result[1]["merged_pr_count"], 1)
        self.assertEqual(result[2]["name"], "reza")
        self.assertEqual(result[2]["pr_count"], 1)
        self.assertEqual(result[2]["merged_pr_count"], 0)

    def test_offline_build_succeeds(self) -> None:
        catalog = build_catalog(offline=True)
        self.assertEqual(catalog["schema_version"], 1)
        self.assertEqual(catalog["source_repo"], "BazRIR/bazr")
        self.assertIn("project_contributors", catalog)
        self.assertEqual(catalog["project_contributors"], [])
        self.assertIn("announcement", catalog)
        self.assertIsNone(catalog["announcement"])
        self.assertGreaterEqual(len(catalog["apps"]), 5)
        self.assertIn("stars", catalog["apps"][0])
        self.assertTrue(catalog["apps"][0]["creator"]["is_primary"])

    def test_repo_announcement_file_is_valid(self) -> None:
        self.assertEqual(validate_announcement_file(), [])

    def test_announcement_validation_rules(self) -> None:
        valid = {
            "id": "notice-2026-12",
            "enabled": True,
            "title": "اطلاعیه جدید",
            "message": "نسخه جدید بازآر در دسترس است.",
            "type": "update",
            "created_at": "2026-12-31",
            "action_label": "مشاهده در گیت‌هاب",
            "action_url": "https://github.com/BazRIR/bazr",
        }
        self.assertEqual(validate_announcement(valid), [])

        invalid = {
            "id": "Invalid ID!",
            "enabled": "yes",
            "title": " ",
            "message": "",
            "type": "urgent",
            "action_url": "http://insecure.example.com",
        }
        errors = validate_announcement(invalid)
        self.assertTrue(any("invalid announcement id" in e for e in errors))
        self.assertTrue(any("enabled must be a boolean" in e for e in errors))
        self.assertTrue(any("title" in e for e in errors))
        self.assertTrue(any("message" in e for e in errors))
        self.assertTrue(any("invalid type" in e for e in errors))
        self.assertTrue(any("https://" in e for e in errors))

    def test_load_active_announcement_states(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            missing = Path(tmp) / "missing.json"
            self.assertIsNone(load_active_announcement(missing))

            disabled = Path(tmp) / "disabled.json"
            disabled.write_text(
                json.dumps(
                    {
                        "id": "notice-off",
                        "enabled": False,
                        "title": "خاموش",
                        "message": "نباید نمایش داده شود.",
                        "type": "info",
                    }
                ),
                encoding="utf-8",
            )
            self.assertIsNone(load_active_announcement(disabled))

            enabled = Path(tmp) / "enabled.json"
            enabled.write_text(
                json.dumps(
                    {
                        "id": "notice-on",
                        "enabled": True,
                        "title": "روشن",
                        "message": "یک‌بار نمایش داده شود.",
                        "type": "important",
                        "created_at": "2026-12-31",
                    }
                ),
                encoding="utf-8",
            )
            loaded = load_active_announcement(enabled)
            assert loaded is not None
            self.assertEqual(loaded["id"], "notice-on")
            self.assertEqual(loaded["type"], "important")
            self.assertTrue(loaded["enabled"])


if __name__ == "__main__":
    unittest.main()
