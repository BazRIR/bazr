# Feature Specification: BazR MCP Server

**Feature Branch**: `002-bazr-mcp`  
**Created**: 2026-12-31  
**Status**: Approved  
**Input**: Provide a Model Context Protocol (MCP) server so AI assistants can connect to BazR, browse/search apps (sorted by stars, with primary creator info), register/submit new GitHub apps, and install/update apps on connected Android TV boxes.

## Functional Requirements

- **FR-MCP-001**: Implement a zero-dependency Python 3.11+ JSON-RPC 2.0 **stdio MCP server** (`mcp/bazr_mcp_server.py`) supporting `initialize`, `notifications/initialized`, `tools/list`, and `tools/call`.
- **FR-MCP-002**: Expose `bazr_search_apps` returning apps sorted descending by GitHub `stars`, with `creator` and `contributors`.
- **FR-MCP-003**: Expose `bazr_get_app` returning full metadata, primary creator, contributors, latest release, and APK assets.
- **FR-MCP-004**: Expose `bazr_submit_app` validating via `scripts/validate_catalog.py` and either writing `catalog/apps/<id>.json` (`mode="local"`) or generating/opening a GitHub Issue submission (`mode="github_issue"`).
- **FR-MCP-005**: Expose `bazr_list_devices` via `adb devices`.
- **FR-MCP-006**: Expose `bazr_install_app` selecting the best APK ABI for the connected box, verifying `SHA-256` when available, and installing via `adb install -r`.
- **FR-MCP-007**: Expose `bazr_check_updates` comparing installed package versions on the device against the catalog.

## Success Criteria

- **SC-MCP-001**: All unit tests in `mcp/tests/test_mcp_server.py` pass with 0 errors.
- **SC-MCP-002**: Existing catalog tests in `scripts/tests/` continue to pass (10/10).
- **SC-MCP-003**: `mcp/README.md` provides exact copy-paste MCP client configuration.
