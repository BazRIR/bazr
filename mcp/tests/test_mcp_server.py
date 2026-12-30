"""Unit tests for BazR stdio MCP server."""

from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

MCP_DIR = Path(__file__).resolve().parent.parent
if str(MCP_DIR) not in sys.path:
    sys.path.insert(0, str(MCP_DIR))

import bazr_mcp_server as server  # noqa: E402


class BazrMcpServerTests(unittest.TestCase):
    def test_initialize_and_tools_list(self) -> None:
        init_resp = server.handle_request({"jsonrpc": "2.0", "id": 1, "method": "initialize"})
        assert init_resp is not None
        self.assertEqual(init_resp["result"]["serverInfo"]["name"], "bazr-mcp")

        list_resp = server.handle_request({"jsonrpc": "2.0", "id": 2, "method": "tools/list"})
        assert list_resp is not None
        names = [t["name"] for t in list_resp["result"]["tools"]]
        self.assertIn("bazr_search_apps", names)
        self.assertIn("bazr_submit_app", names)
        self.assertIn("bazr_install_app", names)
        self.assertIn("bazr_check_updates", names)

    def test_search_apps_returns_sorted_results(self) -> None:
        res = server.tool_search_apps({"query": "smarttube"})
        self.assertEqual(res["sorted_by"], "stars_desc")
        self.assertEqual(res["count"], 1)
        self.assertEqual(res["apps"][0]["id"], "smarttube")
        self.assertEqual(res["apps"][0]["primary_creator"], "yuliskov")

    def test_get_app_includes_creator_info(self) -> None:
        app = server.tool_get_app({"id_or_repo": "yuliskov/SmartTube"})
        self.assertEqual(app["id"], "smarttube")
        self.assertTrue(app["creator"]["is_primary"])
        self.assertEqual(app["creator"]["login"], "yuliskov")

    def test_submit_app_local_validates_and_writes(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            apps_dir = Path(tmp)
            result = server.tool_submit_app(
                {
                    "repo": "https://github.com/BazRIR/demo-tv-app",
                    "name_fa": "برنامه نمونه تی‌وی",
                    "name_en": "Demo TV App",
                    "category": "tools",
                    "description_fa": "یک برنامه آزمایشی برای تست ثبت از طریق MCP بازآر.",
                    "mode": "local",
                },
                apps_dir=apps_dir,
            )
            self.assertEqual(result["status"], "saved_local")
            saved = Path(result["path"])
            self.assertTrue(saved.exists())
            parsed = json.loads(saved.read_text(encoding="utf-8"))
            self.assertEqual(parsed["repo"], "BazRIR/demo-tv-app")

    def test_submit_app_github_issue_url_without_token(self) -> None:
        old_token = server.os.environ.pop("GITHUB_TOKEN", None)
        old_gh = server.os.environ.pop("GH_TOKEN", None)
        try:
            result = server.tool_submit_app(
                {
                    "repo": "BazRIR/demo-tv-app",
                    "name_fa": "دمو",
                    "name_en": "Demo",
                    "category": "tools",
                    "description_fa": "برنامه تستی برای ساخت لینک ثبت Issue.",
                    "mode": "github_issue",
                }
            )
            self.assertEqual(result["status"], "issue_url_ready")
            self.assertIn("github.com/BazRIR/bazr/issues/new", result["submit_url"])
        finally:
            if old_token is not None:
                server.os.environ["GITHUB_TOKEN"] = old_token
            if old_gh is not None:
                server.os.environ["GH_TOKEN"] = old_gh

    def test_parse_adb_devices_and_select_best_asset(self) -> None:
        sample = "List of devices attached\n192.168.1.25:5555\tdevice\nemulator-5554\toffline\n"
        devices = server.parse_adb_devices(sample)
        self.assertEqual(len(devices), 2)
        self.assertEqual(devices[0]["serial"], "192.168.1.25:5555")

        picked = server.select_best_asset(
            [
                {"name": "app-arm64-v8a-debug.apk", "abi": "arm64-v8a"},
                {"name": "app-universal.apk", "abi": "universal"},
                {"name": "app-arm64-v8a.apk", "abi": "arm64-v8a"},
            ],
            ["arm64-v8a"],
        )
        assert picked is not None
        self.assertEqual(picked["name"], "app-arm64-v8a.apk")


if __name__ == "__main__":
    unittest.main()
