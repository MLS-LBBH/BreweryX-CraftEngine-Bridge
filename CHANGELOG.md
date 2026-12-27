# Changelog

## v1.1.0 — 2026-12-27

### Distributions

- Added a companion binary built from the same v1.1.0 sources against Folia 26.2 build 7 and BreweryX 3.7.1: `BreweryX-CraftEngine-Bridge-1.1.0-folia26.2.jar`. The original JAR remains the Folia 26.3 build. Both report version 1.1.0 and have identical features; install only the one matching the server’s Folia version.

### Added

- Explicit OR lists for CraftEngine item IDs using `craftengine:<id>|<id>|...`, with exact per-ID matching and no implicit wildcard.
- Optional `/brewery bridgecheck <recipeId>` check for the loaded normal/cauldron matcher, including acceptance of normal, gold-star and silver-star dragon fruit and rejection of seeds.

### Changed

- The CraftEngine matcher reads a list of allowed IDs instead of one ID. A single configured ID behaves as before.
- Documentation, build output name and self-check coverage updated for v1.1.0.
- Existing legacy renamed-apple tomato compatibility remains limited to configurations that explicitly include `kaleidoscopecookery:tomato`.

### Fixed

- The README build instructions for the standalone source package now use a portable PowerShell script.

## v1.0.0 — 2026-12-27

### Added

- BreweryX addon registering `craftengine:` item matching by persistent CraftEngine ID, plus compatibility for previously issued renamed-apple tomatoes.
- `mcpotion:` matchers for real poison potion effect/base type and bottle form, independent of item display name.
- `/brewery bridgecheck` diagnostic and standalone PowerShell build.
