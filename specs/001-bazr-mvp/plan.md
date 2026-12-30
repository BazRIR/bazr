# Implementation Plan: BazR (بازآر) MVP

**Branch**: `001-bazr-mvp` | **Date**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

## Summary

Build **بازآر (BazR)** as a monorepo at `https://github.com/BazRIR/bazr` combining:
1. A zero-server Git-based open-source app catalog (`catalog/apps/*.json`) validated and enriched via Python scripts + GitHub Actions, published as `catalog.json` to GitHub Pages.
2. Community submission automation via GitHub Issue Form + validation workflow + QR code inside the TV app.
3. A native RTL Persian **Android TV / Android Box** client built with **Kotlin + Jetpack Compose for TV** (`androidx.tv.material3`), supporting `minSdk 24`, smart ABI selection, SHA-256 verification, optional proxy/mirror rewriting, updates tracking, self-update, and local personal GitHub repos.

## Technical Context

- **Catalog Pipeline**: Python 3.11+ (stdlib-only for zero-dependency reliability in CI and locally), GitHub Actions, GitHub Pages
- **Android Client**: Kotlin 2.0, AGP 8.7+, Jetpack Compose + `androidx.tv:tv-material`, `androidx.compose.material3`, Navigation Compose, Kotlinx Serialization, OkHttp 4, Coil, DataStore Preferences, ZXing Core (QR code generation)
- **Target Platform**: Android TV / Android Box (`minSdk 24`, `compileSdk 34`, `targetSdk 34`)
- **UI & Theme**: Persian (RTL) with Vazirmatn font fallback-safe typography, dark cinema palette (`#0E1116` background, `#161B22` surface, `#10B981` emerald accent, `#2DD4BF` teal secondary)
- **Testing**: `unittest` (Python catalog validation/build/ABI tests) + JUnit 4 (Kotlin domain logic tests)
- **Constraints**: Lightweight footprint for 1–2 GB RAM Android boxes; zero proprietary backend; strict D-Pad focusability on every interactive element

## Constitution Check

- [x] Zero-Server Open Catalog — static JSON on GitHub Pages via GitHub Actions
- [x] TV-First D-Pad Ergonomics & RTL Persian UX — `androidx.tv.material3`, RTL layout direction, high-contrast focus indicators
- [x] Verifiable Integrity & Transparent Security — SHA-256 verification before install, opt-in proxy only
- [x] Lightweight Native Performance — native Kotlin/Compose, `minSdk 24`, no heavy SDKs
- [x] Smart ABI Selection & Resilient Downloads — `Build.SUPPORTED_ABIS` matching + streaming download with proxy support

## Project Structure

Monorepo layout at `/Users/ricksabchez/Desktop/BazR`:
- `.github/` — Issue template, PR template, and CI/Catalog/Validation workflows
- `catalog/` — JSON schema, 9 curated open-source Android TV app entries, and generated `dist/catalog.json`
- `scripts/` — `validate_catalog.py`, `build_catalog.py`, and `tests/test_catalog.py`
- `app/` — Native Android TV Kotlin/Compose application with offline bundled `assets/catalog.json` and JUnit unit tests
- Root config & docs — Gradle wrapper config (`libs.versions.toml`), `README.md`, `CONTRIBUTING.md`, `LICENSE`, `.gitignore`
