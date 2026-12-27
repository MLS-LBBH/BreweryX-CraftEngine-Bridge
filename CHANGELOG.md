# Changelog

## v1.2.2 — 2026-12-27

### Packaging

- Added a comment-only `plugin.yml` to the JAR root so Modrinth's server-plugin validator can identify the upload as a server project. It declares no `main`, `name`, or `version`; it is metadata for Modrinth only, not a runnable Bukkit entry point. The parameterless BreweryX add-on remains in `plugins/BreweryX/addons/`.
- `build.ps1` now copies files from `src/main/resources/` into the JAR after compilation. Output filenames and the add-on version are updated to `1.2.2`.
- README (English and Simplified Chinese) documents the distribution note. Runtime ingredient matching, configuration keys, commands, and recipe syntax are unchanged from v1.2.1.

### Distributions

- Folia 26.3 build 31: `BreweryX-CraftEngine-Bridge-1.2.2-folia26.3.jar`, with the comment-only metadata descriptor; runtime-tested against the local BreweryX 3.7.1 stack.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.2.2-folia26.2.jar`, compiled from the same sources against the Folia 26.2 API; compile-validated only.
- Modrinth server-project files must use these v1.2.2 JARs. The GitHub v1.2.1 release and its files remain unchanged.

## v1.2.1 — 2026-12-27

### Fixed

- `/brewery bridgecheck` no longer reports a false failure when the sample `vegetable_juice` recipe uses a valid `|` tomato list. The diagnostic finds a configured CraftEngine ingredient when any candidate in its list matches, while the pure single-ID negative checks keep using their own Farmer's Delight tomato matcher.
- The diagnostic now warns when a later candidate after `|` repeats the `craftengine:` prefix. BreweryX removes only the first prefix; the correct form is `craftengine:farmersdelight:tomato|kaleidoscopecookery:tomato/3`, not `craftengine:farmersdelight:tomato|craftengine:kaleidoscopecookery:tomato/3`.

### Added

- Four tomato OR-list regression checks: real Farmer's Delight tomato, real KaleidoscopeCookery tomato, legacy renamed-apple compatibility, and rejection of ordinary paper without a CraftEngine ID. The default self-test now has 53 checks with the sample recipes present.
- English and Simplified Chinese README examples and warnings for the single-prefix rule and against using vanilla `paper` as a workaround.

### Distributions

- Folia 26.3 build 31: `BreweryX-CraftEngine-Bridge-1.2.1-folia26.3.jar`, runtime-tested with BreweryX 3.7.1. The live vegetable-juice recipes were corrected to list Farmer's Delight tomato and KaleidoscopeCookery tomato in one OR entry; reload and a full restart both parsed the combined entry, and `/brewery bridgecheck` passed 53/53.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.2.1-folia26.2.jar`, compiled from the same sources against the Folia 26.2 API; compile-validated only. Install only the build matching your server core.
- Runtime matching behaviour is unchanged from v1.2.0. This patch fixes diagnostics and documentation only.

## v1.2.0 — 2026-12-27

### Added

- Specific player-head ingredients via `playerhead:<player-name>` or `playerhead:<uuid>`, including quoted `|` lists such as `'playerhead:Alice|Bob/1'`. The matcher reads the real `PLAYER_HEAD`'s stored player profile (with legacy owning-player fallback), ignores display name/lore/model data, compares names case-insensitively, and rejects another player's head, renamed lookalikes, ownerless heads, mob heads, and non-head items.
- Ten player-head checks in `/brewery bridgecheck`, bringing the default self-test to 49 checks. The optional `/brewery bridgecheck <recipe-id>` now detects loaded `playerhead:` ingredients and validates the parsed owner tokens against constructed matching and non-matching heads.

### Changed

- Bridge add-on version is `1.2.0`. It registers a third ingredient prefix, `playerhead:`, alongside `craftengine:` and `mcpotion:`. BreweryX's built-in generic `PLAYER_HEAD` behaviour is unchanged.
- README (English and Simplified Chinese) and build output names updated for v1.2.0.

### Distributions

- Folia 26.3 build 31: `BreweryX-CraftEngine-Bridge-1.2.0-folia26.3.jar`, runtime-tested with BreweryX 3.7.1. Default `/brewery bridgecheck` passed 49/49. A normal recipe containing `playerhead:MLS_LBBH/1` was temporarily enabled; `/brewery bridgecheck test` passed 51/51 (the 49 base checks plus loaded-recipe acceptance and unrelated-owner rejection), after which the recipe was restored to `enabled: false`.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.2.0-folia26.2.jar`, compiled from the same sources against the Folia 26.2 API; compile-validated only. Install only the build matching your server core.

## v1.1.2 — 2026-12-27

### Changed

- Updated the optional `/brewery bridgecheck` development samples for a juice recipe switched from KaleidoscopeCookery tomato and vanilla cabbage to Farmer's Delight `farmersdelight:tomato` and `farmersdelight:cabbage`.
- Expanded the self-test from 33 to 39 checks: real raw-component Farmer's Delight tomato and cabbage samples, renamed-item acceptance, cross-ID and wrong-material rejection, and separate legacy KaleidoscopeCookery matcher coverage.
- The runtime matcher and recipe syntax are unchanged. Existing v1.1.1 users do not need to update unless they want the new diagnostics; users with the original sample recipe can keep v1.1.1.

### Distributions

- Folia 26.3 build 31: `BreweryX-CraftEngine-Bridge-1.1.2-folia26.3.jar`, loaded and self-tested successfully against the updated local stack.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.1.2-folia26.2.jar`, compiled from the same sources against the Folia 26.2 API; compile-validated only.
- Both artifacts now carry their target Folia version in the filename; `build.ps1` requires `-FoliaVersion` so a build cannot be silently given the wrong core label.

## v1.1.1 — 2026-12-27

### Fixed

- Read `craftengine:id` from the root of the raw `minecraft:custom_data` item component. Real CraftEngine items store it there, outside the nested Bukkit persistent-data container, so the previous matcher parsed recipes successfully but rejected the actual items. A Bukkit PDC fallback is retained for legacy/synthetic items.
- The CraftEngine matcher no longer depends on the ingredient's vanilla material or its display name. A real CraftEngine tomato or cabbage is identified by its configured `craftengine:` ID.

### Changed

- Expanded `/brewery bridgecheck` from 5 to 33 checks. The regression samples now use the real root `minecraft:custom_data` shape and assert that their Bukkit PDC value is absent. The new checks cover renamed items, lookalikes, backwards compatibility, potion data, and OR lists.
- Rewrote the primary GitHub README in English and added a v1.1.1 update to the repository documentation.
- Added `CraftEngineItemIds.java`, the reflection-based raw component reader with persistent-data fallback.

### Distributions

- Folia 26.3 build 31: `BreweryX-CraftEngine-Bridge-1.1.1.jar`, loaded and self-tested successfully against the full local test stack.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.1.1-folia26.2.jar`, compiled from the same sources against the Folia 26.2 API. Version 1.1.0 was runtime-tested on this core; the v1.1.1 companion is compile-validated. Install only the JAR matching the server core.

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
