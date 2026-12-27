# BreweryX CraftEngine Bridge

A small BreweryX add-on that lets BreweryX recipes use **custom CraftEngine items** as ingredients and select poison potions by their **real potion data**, not their display names. Since v1.1.0, one ingredient entry can also accept several item qualities or variants.

> Community project. Not affiliated with or endorsed by BreweryX, Paper, Folia, CraftEngine, or any other project mentioned here. This repository contains the bridge add-on's source code only; it does not bundle or redistribute those projects or any server configuration.

## Features

| Matcher | Purpose |
| --- | --- |
| `craftengine:<item-id>` | Reads the item's `craftengine:id` from its `minecraft:custom_data` component and matches the ID exactly, independently of its display name or vanilla material. |
| `craftengine:<id1>\|<id2>\|...` | Accepts any one of the explicitly listed CraftEngine IDs in a single ingredient entry (v1.1.0+). |
| `mcpotion:poison` and variants | Matches poison potions by their real effect, base potion type, and bottle form, independently of the display name. |

- No implicit wildcards. Unlisted IDs, seeds, ordinary items, and unrelated items merely renamed to the same text do not match.
- No network requests, extra files, or telemetry. Item data, effects, and brewing times are not modified.
- No server addresses, accounts, secrets, or world data are included.

## Compatibility

- **Tested locally:** BreweryX 3.7.1, Java 25, Folia 26.3 (build 31), CraftEngine 26.12.1, and KaleidoscopeCookery 26.12.25. Version 1.1.1 loaded on this stack, ran its 33-check self-test successfully, and passed the real-data regression checks described below.
- **Folia 26.3:** use `BreweryX-CraftEngine-Bridge-1.1.1.jar`.
- **Folia 26.2:** use `BreweryX-CraftEngine-Bridge-1.1.1-folia26.2.jar`, compiled separately from the same source against the Folia 26.2 API. Version 1.1.0 had previously been runtime-tested on an isolated Folia 26.2 (build 7) server. The v1.1.1 companion build is compile-validated; run `/brewery bridgecheck` after installing and test your actual recipes before relying on it in production.
- As of 2026-12-27, PaperMC lists Folia 26.2 as `UNSUPPORTED` (last build 26.2-7, 2026-08-25). The companion JAR is provided for existing servers; new deployments should prefer supported Folia 26.3.
- Other BreweryX, Paper, Folia, Minecraft, or CraftEngine versions have not been tested. Recompile against the exact BreweryX and server API versions you use, then test on a staging server.
- The package name remains `local.folia.bridge` for upgrade continuity. It does not refer to a local server path or deployment.

## Installation

1. Stop the server and back up `plugins/BreweryX/` and your world data.
2. Choose one JAR for your server core: `BreweryX-CraftEngine-Bridge-1.1.1.jar` for Folia 26.3, or `BreweryX-CraftEngine-Bridge-1.1.1-folia26.2.jar` for Folia 26.2. Place it in `plugins/BreweryX/addons/` (create that directory if needed).
3. Fully restart the server. Confirm the log contains `BreweryX-CraftEngine-Bridge` and `Ingredient matchers ready`.
4. Keep only one bridge JAR installed. Remove older versions and never install both core-specific builds together. Do not overwrite BreweryX's main JAR with the add-on.

To roll back, stop the server and remove the add-on JAR. If you also want to revert recipe changes, restore your backed-up `recipes.yml` and/or `cauldron.yml`, then restart and check the log.

## Using CraftEngine items

CraftEngine stores the ID in the root of `minecraft:custom_data`, for example `craftengine:id: "kaleidoscopecookery:tomato"`. The underlying vanilla item may be paper, cooked beef, apple, or another material; the bridge does not match on that material or on the display name.

### One ID

```yaml
ingredients:
- craftengine:kaleidoscopecookery:tomato/3
```

The `craftengine:` prefix is followed by the value of `craftengine:id`. The `/3` is BreweryX's ingredient amount.

### Several variants in one ingredient

Use a `|`-separated list for an explicit "any of these" entry. **Quote the whole value and do not put spaces around `|`.**

Normal brewing (`recipes.yml`), needing four normal/gold-star/silver-star dragon fruits:

```yaml
  dragon_fruit_wine:
    ingredients:
    - 'craftengine:customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star/4'
    - sugar/2
```

Cauldron brewing (`cauldron.yml`) is a separate recipe file and normally omits amounts:

```yaml
  dragon_fruit_wine:
    ingredients:
    - 'craftengine:customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star'
    - sugar
```

- Each listed ID counts as one item. For an amount of four, you can use four of one variant or any mix of the listed variants.
- ID comparison is case-insensitive; whitespace around each entry is ignored. Empty entries and unknown IDs match nothing.
- There is no prefix wildcard or automatic quality inheritance. Listing only `customcrops:pitaya` does not accept the gold-star or silver-star variants.
- Keep the real quantity difference between normal and cauldron recipes and change only the ingredient you need.
- Do not use BreweryX's comma/semicolon list for plugin item IDs: it passes only the first part to the plugin matcher. `|` is syntax provided by this add-on, not general BreweryX syntax.

### Legacy renamed-apple tomatoes

When an ingredient's ID list includes `kaleidoscopecookery:tomato`, the matcher also accepts the renamed apples distributed earlier (`minecraft:apple` with a display name of `番茄`, `番茄（银星）`, or `番茄（金星）`, ignoring color codes). Previously issued items therefore continue to work. No other ID has this fallback, and an ordinary apple is not accepted merely because it was renamed.

## Real potions as ingredients

`mcpotion:` checks `PotionMeta`; it does not check the potion item's display name.

| Ingredient | Potion accepted |
| --- | --- |
| `mcpotion:poison/1` | Any bottle form whose real potion data contains poison (POISON). |
| `mcpotion:poison_potion/1` | Drinkable bottle form only, with real poison data. |
| `mcpotion:splash_poison/1` | Splash form only, with real poison data. |
| `mcpotion:lingering_poison/1` | Lingering form only, with real poison data. |
| `mcpotion:long_poison/1` | Base potion type `LONG_POISON`. |
| `mcpotion:strong_poison/1` | Base potion type `STRONG_POISON`. |

For cauldron recipes, omit `/1`, for example `- mcpotion:poison`.

Matching rules:

- A potion counts as poison if its base type is `POISON`, `LONG_POISON`, or `STRONG_POISON`, or if a custom effect includes `PotionEffectType.POISON`.
- Renaming a healing potion to "Poison" does not match.
- `poison`, `poison_potion`, `splash_poison`, and `lingering_poison` ignore strength and duration; they check poison data and bottle form. The splash/lingering matchers also accept extended or strong poison in that bottle form.
- `long_poison` and `strong_poison` check only the base potion type: not custom effect level/duration and not bottle form. Use the first four entries if you need to restrict the form.
- In v1.1.0+, `|` is for CraftEngine ID lists; do not use it for `mcpotion:`.

## Administrator diagnostics

A player with `brewery.admin` or the server console can run:

```text
/brewery bridgecheck
/brewery bridgecheck <recipe-id>
```

- Without an argument, this tests the built-in matcher samples and also reports whether the development sample recipes `douzhi` and `vegetable_juice` are loaded. Those recipe IDs and KaleidoscopeCookery tomato are **not installation requirements**. Missing sample recipes on your server do not mean the matcher is broken. Focus on the independent behavior checks or your own recipes.
- Since v1.1.1, the check records whether raw custom-data access is available and builds its CraftEngine samples in the real root `minecraft:custom_data` shape. It also verifies that those samples have no nested Bukkit PDC value, that renamed items with the right ID still match, that ordinary paper/other IDs do not match, that legacy nested PDC samples remain readable, and that the renamed-apple fallback still works.
- With a recipe ID, it checks the loaded normal/cauldron matcher for that recipe against the sample dragon-fruit ID group: normal, gold-star, and silver-star should be accepted while seeds are rejected. This is tied to that sample ID group and does not replace testing your own items.
- The command only diagnoses; it does not edit recipes or give items.

## Build from source

You need the JDK, server API (Folia or Paper), and BreweryX JAR matching the target server. Third-party binaries are not bundled. The build script currently targets v1.1.1 and does not download dependencies or install into the server.

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 `
  -ServerDir "D:\path\to\server" `
  -JdkHome "C:\path\to\jdk-25" `
  -AnnotationsJar "C:\path\to\annotations-26.0.2.jar" `
  -JavaRelease 25
```

- `ServerDir` is the server root. The script finds `plugins/BreweryX-*.jar`, then `paper-api` or `folia-api` and the other dependencies under `libraries/`.
- `JdkHome` is the JDK root; `javac` and `jar` come from its `bin/` directory. Adjust `JavaRelease` for older APIs.
- `AnnotationsJar` supplies compile-time `org.jetbrains:annotations` (for example 26.0.2 from Maven Central). It is optional if an `annotations-*.jar` already exists under the server's `libraries/`.
- Output is `dist/BreweryX-CraftEngine-Bridge-1.1.1.jar`. Hash values can differ between rebuilds because of archive timestamps. For a Folia 26.2 companion build, point `ServerDir` at an instance with the Folia 26.2 API and compatible BreweryX, compile with Java 25, and rename the artifact to include `-folia26.2` before publishing. Do not install different-core builds together.
- The project intentionally uses a small PowerShell build script rather than a Gradle wrapper or automatic release workflow.

## Project layout

```text
src/main/java/local/folia/bridge/
  BridgeAddon.java              Registers matchers, commands, and lifecycle
  CraftEngineItemIds.java       Raw custom_data reader, PDC fallback, test sample helper
  CraftEnginePluginItem.java    Single ID, OR list, legacy tomato fallback
  PotionEffectPluginItem.java   Real potion data matching
  BridgeCheckCommand.java       /brewery bridgecheck diagnostic
build.ps1                       Compiles against installed server dependencies
CHANGELOG.md
LICENSE
SECURITY.md
```

## License and notices

Project code is licensed under the [MIT License](LICENSE). BreweryX, Paper, Folia, CraftEngine, KaleidoscopeCookery, and other names belong to their respective owners and are not distributed in this repository. Check the licenses and rules of your server, plugins, and resource packs before use.
