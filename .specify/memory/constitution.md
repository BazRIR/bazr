# BazR (بازآر) Constitution

## Core Principles

### I. Zero-Server Open Catalog (with Scoped OTP Gate)
All public app listings live in this Git repository (`catalog/apps/*.json`). GitHub Actions automatically fetches the latest release metadata and APK assets from upstream GitHub repositories and publishes a static `catalog.json` to GitHub Pages (`https://bazrir.github.io/bazr/catalog.json`). Browsing, searching, downloading, updating, and adding local custom GitHub repositories MUST work without any proprietary backend server, account, or paid hosting. Only **public catalog submission** may require an external SMS OTP verification Worker (`sms.ir`) so SMS credentials never reside in the client APK.

### II. TV-First D-Pad Ergonomics & RTL Persian UX
Every screen, dialog, card, and action MUST be designed for 10-foot viewing on Android TV / Android Box devices controlled exclusively by a D-Pad remote (no touch dependency). All UI text MUST use Persian (RTL) in MVP with Vazirmatn typography and clear focus rings, high contrast, and smooth focus animations. String resources MUST stay centralized in `strings.xml` for future localization.

### III. Verifiable Integrity & Transparent Security
Before installing any APK, BazR MUST support SHA-256 digest verification (when provided by the release or catalog) and clearly display repository source, version, ABI architecture, and file size. Public catalog submissions enter through a GitHub Issue Form with automated validation before maintainer review via Pull Request. No closed-source or obfuscated third-party mirrors may be silently substituted; custom proxy/mirror URLs are strictly opt-in by the user.

### IV. Lightweight Native Performance
The Android TV client MUST be built natively with Kotlin and Jetpack Compose for TV (`androidx.tv.material3`) targeting `minSdk 24` (Android 7.0+) and optimized for low-RAM Android boxes (1–2 GB RAM). Unnecessary background services, heavy analytics SDKs, and bloated dependencies are prohibited.

### V. Smart ABI Selection & Resilient Downloads
APK selection MUST match the device's `Build.SUPPORTED_ABIS` order (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, `universal`), preferring exact matches over universal APKs and falling back cleanly when ambiguous. Downloads MUST support optional user-configured proxy/mirror base URLs and stream with SHA-256 hashing and progress reporting.

## Technical & Repository Constraints

- **Repository**: Monorepo at `https://github.com/BazRIR/bazr`
- **Catalog Source**: `catalog/apps/<id>.json` (validated against `catalog/schema/app-entry.schema.json`)
- **Published Catalog**: `catalog/dist/catalog.json` → GitHub Pages `https://bazrir.github.io/bazr/catalog.json`
- **Client Stack**: Kotlin, Jetpack Compose for TV, Navigation Compose, Kotlinx Serialization, OkHttp, Coil, DataStore Preferences, ZXing QR generation
- **Theme**: Dark TV-native cinema palette (deep charcoal surface `#0E1116` / `#161B22`, emerald/teal accent `#10B981` / `#2DD4BF`)
- **Open-Source License**: GPL-3.0 or MIT (MIT chosen for maximum community adoption)

## Development Workflow & Quality Gates

1. All catalog changes MUST pass `scripts/validate_catalog.py` before merge.
2. Python catalog tooling MUST have unit tests covering URL parsing, ABI classification, and schema validation.
3. Android Kotlin code MUST have unit tests for ABI selector, version comparison, proxy URL rewriting, and GitHub URL parsing.
4. Structural changes MUST keep `codebase-memory-mcp` re-indexed and specs updated under `specs/`.

## Governance

This constitution supersedes ad-hoc design choices. Amendments require updating this file, bumping the version, and documenting the rationale in the commit or PR.

**Version**: 1.1.0 | **Ratified**: 2026-12-30 | **Last Amended**: 2026-12-31
