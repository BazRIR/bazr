"""Unit tests for scripts/resolve_release_version.py."""

from __future__ import annotations

import sys
import tempfile
import unittest
from pathlib import Path

SCRIPTS_DIR = Path(__file__).resolve().parent.parent
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

from resolve_release_version import (
    parse_gradle_defaults,
    resolve_release,
    validate_tag,
    write_github_output,
)


class ResolveReleaseVersionTests(unittest.TestCase):
    def test_parse_gradle_defaults_with_property_overrides(self) -> None:
        sample = """
        android {
            defaultConfig {
                applicationId = "ir.bazr.tv"
                versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 3
                versionName = (project.findProperty("versionName") as String?)?.takeIf { it.isNotBlank() } ?: "0.2.1"
            }
        }
        """
        self.assertEqual(parse_gradle_defaults(sample), (3, "0.2.1"))

    def test_parse_gradle_defaults_with_plain_literals(self) -> None:
        sample = """
        defaultConfig {
            versionCode = 1
            versionName = "0.1.0"
        }
        """
        self.assertEqual(parse_gradle_defaults(sample), (1, "0.1.0"))

    def test_parse_gradle_defaults_missing_raises(self) -> None:
        with self.assertRaises(ValueError):
            parse_gradle_defaults("defaultConfig {}")

    def test_validate_tag_rejects_unsafe_values(self) -> None:
        self.assertEqual(validate_tag("v0.1.0"), "v0.1.0")
        self.assertEqual(validate_tag("v0.1.0-build.4"), "v0.1.0-build.4")
        for bad in ("", "0.1.0", "v0.1..0", "v0.1.0;rm", "v0.1.0/extra", "v"):
            with self.assertRaises(ValueError, msg=f"Should reject {bad!r}"):
                validate_tag(bad)

    def test_first_main_push_uses_clean_base_tag(self) -> None:
        res = resolve_release(
            base_version_code=1,
            base_version_name="0.1.0",
            existing_tags=[],
            ref="refs/heads/main",
            event_name="push",
            run_number=1,
        )
        self.assertEqual(
            res,
            {
                "tag": "v0.1.0",
                "version_name": "0.1.0",
                "version_code": 1,
                "is_auto_build": False,
            },
        )

    def test_subsequent_main_push_creates_build_tag_and_avoids_collisions(self) -> None:
        res = resolve_release(
            base_version_code=1,
            base_version_name="0.1.0",
            existing_tags=["v0.1.0", "v0.1.0-build.2"],
            ref="refs/heads/main",
            event_name="push",
            run_number=2,
        )
        self.assertEqual(
            res,
            {
                "tag": "v0.1.0-build.3",
                "version_name": "0.1.0-build.3",
                "version_code": 3,
                "is_auto_build": True,
            },
        )

    def test_bumped_base_version_uses_clean_tag_with_monotonic_version_code(self) -> None:
        res = resolve_release(
            base_version_code=2,
            base_version_name="0.2.0",
            existing_tags=["v0.1.0", "v0.1.0-build.2", "v0.1.0-build.3"],
            ref="refs/heads/main",
            event_name="push",
            run_number=4,
        )
        self.assertEqual(
            res,
            {
                "tag": "v0.2.0",
                "version_name": "0.2.0",
                "version_code": 4,
                "is_auto_build": False,
            },
        )

    def test_explicit_tag_push_wins(self) -> None:
        res = resolve_release(
            base_version_code=1,
            base_version_name="0.1.0",
            existing_tags=["v0.1.0"],
            ref="refs/tags/v1.0.0",
            event_name="push",
            run_number=5,
        )
        self.assertEqual(
            res,
            {
                "tag": "v1.0.0",
                "version_name": "1.0.0",
                "version_code": 5,
                "is_auto_build": False,
            },
        )

    def test_manual_dispatch_tag_override(self) -> None:
        res = resolve_release(
            base_version_code=10,
            base_version_name="0.1.0",
            existing_tags=["v0.1.0"],
            ref="refs/heads/main",
            event_name="workflow_dispatch",
            run_number=3,
            manual_tag="v0.1.1-rc1",
        )
        self.assertEqual(
            res,
            {
                "tag": "v0.1.1-rc1",
                "version_name": "0.1.1-rc1",
                "version_code": 10,
                "is_auto_build": False,
            },
        )

    def test_write_github_output_formats_booleans(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "output.txt"
            write_github_output(out, {"tag": "v0.1.0", "version_code": 1, "is_auto_build": False})
            self.assertEqual(
                out.read_text(encoding="utf-8"),
                "tag=v0.1.0\nversion_code=1\nis_auto_build=false\n",
            )


if __name__ == "__main__":
    unittest.main()
