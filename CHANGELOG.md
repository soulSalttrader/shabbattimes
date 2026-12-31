<!--
  This file owns the *history* of shabbattimes: what and when changed.
  It is the single source of truth for the chronological record of the shabbat-times.

  CONTRIBUTING.md owns *how* to write entries and the versioning rules.
  MAINTAINER.md owns *how* a release is actually cut and tagged.
  If you're about to write process steps or bump rules here, they
  belong in one of those files instead - link to them rather than
  duplicating.

  DRIFT GUARD: Keep entries feat-scoped and outcome-oriented.
  Do not put installation instructions, wiring details, or design
  rationale in this file. Those live in ARCHITECTURE.md.
-->

# Changelog

All notable changes to shabbattimes are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
This project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
Each entry links to the PR that introduced it; each release links to a diff against the previous one.

Versions v0.0.1 to v0.6.0 are milestones reconstructed from the history before the shabbattimes feature was extracted into this project.
They predate pull requests and the Gradle project, so they carry no PR links and cannot be built.

Later versions were renumbered from the original tags.

## [Unreleased]

### Changed

- Refactored contract test fixtures to support namespaced areas
- Extracted AutocompleteRepository from GeocodingRepository
- Handled SearchResultState in the UI panel and filtered out stale asynchronous responses
- Removed Geoapify autocomplete endpoints and repository
- Replaced GeocodingRepository with ReverseRepository interface and updated GPS location use case
- Placed new GPS location cards first and preserved order on update
- Removed legacy Geoapify API client, DTO models, and build configuration
- Resolved Shabbat dates per location time zone
- Encapsulated Instant and ZoneId in TimeState.Available
- Organized data and core domain packages

### Added

- Introduced backendLanguageFor device language subtag normalizer
- Synchronized geocoding contract test JSON fixtures from backend server
- Implemented LocationSuggestion domain model and supporting address description to autocomplete UI
- Added backend client for autocomplete endpoint (/v1/geocoding/autocomplete)
- Wired BackendAutocompleteRepository in Hilt and enforced max query length constraint
- Handled missing nearby locations with a dedicated NoPlace state and GPS location clearing
- Cached reverse geocoding results and prevented loading flicker on resubscription
- Added backend client for reverse endpoint (/v1/geocoding/reverse)
- Wired BackendReverseRepository in Hilt and removed legacy GeocodingReverseRepository
- Introduced GpsConfig and split monolithic RepositoryModule
- Added data provider attributions for geocoding and solar times

## [v0.13.0] - 2026-12-16

### Changed

- Updated AGP, Kotlin, Hilt, and Gradle wrapper [pull/32](https://github.com/soulSalttrader/shabbattimes/pull/32)
- Updated project dependencies and SDK configuration [pull/33](https://github.com/soulSalttrader/shabbattimes/pull/33)
- Migrated solar times repository to Ktor backend API [pull/38](https://github.com/soulSalttrader/shabbattimes/pull/38)
- Distinguished between offline state and server connection failure [pull/39](https://github.com/soulSalttrader/shabbattimes/pull/39)
- Optimized connectivity observer to register default network callback [pull/40](https://github.com/soulSalttrader/shabbattimes/pull/40)
- Reordered debounce before distinctUntilChanged in network observer [pull/41](https://github.com/soulSalttrader/shabbattimes/pull/41)
- Expired replay buffer immediately on stop in DebouncedInternetAccessObserver [pull/42](https://github.com/soulSalttrader/shabbattimes/pull/42)
- Extracted solar times providers into BackendSolarTimesModule [pull/46](https://github.com/soulSalttrader/shabbattimes/pull/46)
- Migrated network connectivity module to InternetAccessModule using Binds [pull/47](https://github.com/soulSalttrader/shabbattimes/pull/47)
- Extracted installation ID components to dedicated package structure [pull/48](https://github.com/soulSalttrader/shabbattimes/pull/48)
- Removed dead Failure state and handled load errors via toast [pull/49](https://github.com/soulSalttrader/shabbattimes/pull/49)
- Renamed SolarTimesRequest to SolarTimesQuery [pull/50](https://github.com/soulSalttrader/shabbattimes/pull/50)

### Added

- Introduced anonymous installation ID repository and storage [pull/34](https://github.com/soulSalttrader/shabbattimes/pull/34)
- Implemented core backend client and contract test infrastructure [pull/35](https://github.com/soulSalttrader/shabbattimes/pull/35)
- Validated BackendApiConfig and increased client read timeout [pull/36](https://github.com/soulSalttrader/shabbattimes/pull/36)
- Introduced suspendRunCatching and direct cause unwrapping in NetworkResult [pull/37](https://github.com/soulSalttrader/shabbattimes/pull/37)
- Implemented backend connection status polling and transition handling [pull/43](https://github.com/soulSalttrader/shabbattimes/pull/43)
- Triggered on-demand backend reachability probe on request failure [pull/44](https://github.com/soulSalttrader/shabbattimes/pull/44)
- Paused backend reachability polling while app is in the background [pull/45](https://github.com/soulSalttrader/shabbattimes/pull/45)
- Implemented core ReadThroughCache infrastructure framework [pull/51](https://github.com/soulSalttrader/shabbattimes/pull/51)
- Integrated CachedSolarTimesRepository decorator and DI bindings [pull/52](https://github.com/soulSalttrader/shabbattimes/pull/52)
- Added pull-to-refresh support and cache invalidation flow [pull/53](https://github.com/soulSalttrader/shabbattimes/pull/53)

## [v0.12.4] - 2026-08-23

### Changed

- Bumped skills submodule to v0.1.1 [pull/30](https://github.com/soulSalttrader/shabbat-times/pull/30)

## [v0.12.3] - 2026-08-19

### Changed

- Restructured agent guidelines and adopted shared skill-kit [pull/28](https://github.com/soulSalttrader/shabbat-times/pull/28)

## [v0.12.2] - 2026-08-02

### Added

- Standardized Kotlin code style and introduced ktlint enforcement [pull/26](https://github.com/soulSalttrader/shabbat-times/pull/26)

## [v0.12.1] - 2026-07-28

### Added

- Introduced automated pull request generation workflow and agent skill [pull/24](https://github.com/soulSalttrader/shabbat-times/pull/24)

## [v0.12.0] - 2026-07-26

### Added

- Expanded Shabbat preferences, location handling, and connectivity support [pull/22](https://github.com/soulSalttrader/shabbat-times/pull/22)

## [v0.11.2] - 2026-06-13

### Changed

- Established comprehensive permission and UI testing infrastructure [pull/20](https://github.com/soulSalttrader/shabbat-times/pull/20)

## [v0.11.1] - 2026-05-25

### Changed

- Upgraded project infrastructure and standardized build configuration [pull/18](https://github.com/soulSalttrader/shabbat-times/pull/18)

## [v0.11.0] - 2026-05-24

### Added

- Introduced community traditions, settings screen, and improveded user feedback [pull/16](https://github.com/soulSalttrader/shabbat-times/pull/16)

## [v0.10.0] - 2026-05-16

### Added

- Introduced Room persistence and refined location permission handling [pull/14](https://github.com/soulSalttrader/shabbat-times/pull/14)

## [v0.9.1] - 2026-05-07

### Changed

- Introduced location-based architecture and decoupled GPS, search, and Shabbat flows [pull/12](https://github.com/soulSalttrader/shabbat-times/pull/12)

## [v0.9.0] - 2026-04-27

### Added

- Implemented reactive current location and decouple permission management [pull/9](https://github.com/soulSalttrader/shabbat-times/pull/9)

## [v0.8.0] - 2026-04-04

### Added

- Added reorderable location management and swipe-to-delete [pull/7](https://github.com/soulSalttrader/shabbat-times/pull/7)

## [v0.7.0] - 2026-03-14

### Changed

- Modernized Shabbat screen and introduce multi-location support [pull/4](https://github.com/soulSalttrader/shabbat-times/pull/4)

### Added

- Introduced reactive city search and modernize Shabbat data flows [pull/5](https://github.com/soulSalttrader/shabbat-times/pull/5)

## [v0.6.1] - 2026-01-31

### Added

- Added Gradle configuration and app shell after git filter-repo extraction [pull/1](https://github.com/soulSalttrader/shabbat-times/pull/1)
- Extracted NavController handlers with logging [pull/2](https://github.com/soulSalttrader/shabbat-times/pull/2)

## [v0.6.0] - 2026-01-22

### Added

- Introduced MVI-based runtime permission and location handling

## [v0.5.0] - 2025-12-23

### Added

- Unified MVI event handling and centralized app state management

## [v0.4.0] - 2025-12-03

### Added

- Implemented halachic times calculation and display

## [v0.3.0] - 2025-12-01

### Added

- Introduced Shabbat repository layer and MVVM/MVI comparison

## [v0.2.0] - 2025-11-30

### Added

- Added Shabbat screen with reactive UI state handling

## [v0.1.0] - 2025-11-25

### Added

- Introduced debug flag and state transition logging
- Introduced decoupled navigation architecture

## [v0.0.1] - 2025-10-15

- initial commit

[v0.13.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.12.4...v0.13.0
[v0.12.4]: https://github.com/soulSalttrader/shabbat-times/compare/v0.12.3...v0.12.4
[v0.12.3]: https://github.com/soulSalttrader/shabbat-times/compare/v0.12.2...v0.12.3
[v0.12.2]: https://github.com/soulSalttrader/shabbat-times/compare/v0.12.1...v0.12.2
[v0.12.1]: https://github.com/soulSalttrader/shabbat-times/compare/v0.12.0...v0.12.1
[v0.12.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.11.2...v0.12.0
[v0.11.2]: https://github.com/soulSalttrader/shabbat-times/compare/v0.11.1...v0.11.2
[v0.11.1]: https://github.com/soulSalttrader/shabbat-times/compare/v0.11.0...v0.11.1
[v0.11.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.10.0...v0.11.0
[v0.10.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.9.1...v0.10.0
[v0.9.1]: https://github.com/soulSalttrader/shabbat-times/compare/v0.9.0...v0.9.1
[v0.9.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.8.0...v0.9.0
[v0.8.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.7.0...v0.8.0
[v0.7.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.6.1...v0.7.0
[v0.6.1]: https://github.com/soulSalttrader/shabbat-times/compare/v0.6.0...v0.6.1
[v0.6.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.5.0...v0.6.0
[v0.5.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.4.0...v0.5.0
[v0.4.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.3.0...v0.4.0
[v0.3.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.2.0...v0.3.0
[v0.2.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.1.0...v0.2.0
[v0.1.0]: https://github.com/soulSalttrader/shabbat-times/compare/v0.0.1...v0.1.0
[v0.0.1]: https://github.com/soulSalttrader/shabbat-times/releases/tag/v0.0.1
