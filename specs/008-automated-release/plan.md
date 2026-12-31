# Implementation Plan: Automated GitHub Releases

## Approach
1. **Version & Tag Resolution (`scripts/resolve_release_version.py`)**:
   - Pure Python stdlib script parsing default `versionCode` and `versionName` from `app/build.gradle.kts`.
   - Resolves `tag`, `version_name`, `version_code`, `is_auto_build`, and `prerelease` across `push` (`main` and `tags`), and `workflow_dispatch`.
   - Validates explicit tags strictly (`v` prefix, safe characters only, no `..`).
   - Supports collision-free `v<base>-build.<n>` tags when `v<base>` already exists.
   - Emits JSON or GitHub Actions `GITHUB_OUTPUT` format.
   - Unit tested in `scripts/tests/test_release_version.py`.
2. **Gradle Overrides & Optional Release Signing (`app/build.gradle.kts`)**:
   - Support optional `-PversionCode` and `-PversionName` project properties with literals preserved as defaults (`1`, `"0.1.0"`).
   - Support optional `BAZR_KEYSTORE_FILE`, `BAZR_KEYSTORE_PASSWORD`, `BAZR_KEY_ALIAS`, `BAZR_KEY_PASSWORD` env vars to attach a `release` signing config only when all four are present and the file exists.
3. **GitHub Actions Workflow (`.github/workflows/release.yml`)**:
   - Triggers: `push` to `main` (path-filtered to app/gradle/release script/workflow), `push` tags `v*`, `workflow_dispatch` (optional `tag`, `prerelease` inputs).
   - `concurrency` guard to serialize publishes per ref.
   - `fetch-depth: 0` checkout so existing tags are visible.
   - Runs `python3 scripts/resolve_release_version.py`, Python unit tests, and `gradle testDebugUnitTest --no-daemon`.
   - Uses signed `assembleRelease` + `apksigner verify` when all `ANDROID_KEYSTORE_*` secrets are present; otherwise falls back to `assembleDebug` packaged honestly as `bazr-tv-debug-universal.apk` with a clear release-note notice.
   - Generates `release-assets/*.sha256` and `release-notes.md` (with SHA-256 checksum).
   - Cleans up decoded keystore in an `if: always()` step.
   - Publishes via `softprops/action-gh-release@v2` with `tag_name`, `target_commitish: ${{ github.sha }}`, `body_path`, and `generate_release_notes: true` (creating the tag via `GITHUB_TOKEN`, avoiding infinite workflow recursion).
4. **Documentation (`BUILD.md`)**:
   - Document automated releases, signing secret setup, and manual tag version bumping.

## Verification
- `python3 scripts/validate_catalog.py`
- `python3 -m unittest discover -s scripts/tests -v`
- `gradle testDebugUnitTest --no-daemon`
- `gradle assembleRelease -PversionCode=1 -PversionName=0.1.0 --no-daemon`
- Re-index `codebase-memory-mcp`
- Push to `origin main`, wait for `Release Android TV APK` workflow run, and verify the live GitHub Release and assets via `https://api.github.com/repos/BazRIR/bazr/releases`.
