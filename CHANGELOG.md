# Changelog

## v1.7.2 — 2027-01-02

### Changed — vanilla Wind Burst impact sound for high falls

- Corrected the high-fall mace-smash sound after clarifying that the intended reference was the vanilla Wind Burst enchantment impact. At fall distance **3 blocks or more**, the strike now keeps the normal heavy mace landing (`ITEM_MACE_SMASH_GROUND_HEAVY`, volume 1.0, pitch 1.0) and adds the vanilla Wind Burst sound `ENTITY_WIND_CHARGE_WIND_BURST` on the `BLOCKS` channel (volume 4.0, pitch 1.0). The previous slowed, louder heavy smash and the deep `ENTITY_GENERIC_BIG_FALL` thud were removed.
- Fall distances above 1.5 blocks and below 3 blocks still use the heavy smash at volume 1.05, pitch 1.0; 1.5 blocks or less still uses the ordinary mace ground impact. Damage, cooldowns, quality-tier windows, particles, PVP rules and the #ffc857 messages are unchanged. The PVP-disabled sound-only path calls the same impact sound selector but changes no damage.
- Added one deterministic bridge check for the high-fall boundary (-1, 1.5 and 2.999 blocks do not use Wind Burst; 3.0 and 10.0 blocks do) and the fixed volume/pitch constants. The default `bridgecheck` total is now **114**.
- Raised the add-on build version and output name to **v1.7.2**. Only the standard Folia 26.3 JAR is built and published. No Folia 26.2 companion and no Potato edition was produced, uploaded, or attached to this release; the latest private Potato build remains v1.6.7.

### Validation and local deployment

- Built the standard Folia 26.3 JAR with JDK 25: **99,762 bytes**, SHA-256 `d251a2c26f167a0a70f9b8afa457288916e5798573649dea9b2914f19647beaa`, class major 69. Only javac deprecation notes were emitted.
- Backed up the live v1.7.1 JAR, `macesmash.yml`, `recipes.yml`, and `tiered-effects.yml` to `D:\folia\backups\pre-windburst-20270102-172036\` before replacing the add-on. The live `macesmash.yml` tiers (60/120/180 seconds) were not changed.
- Standard **v1.7.2** loaded on Folia 26.3 (`Done (26.890s)!`) at 17:21 with one configured event recipe. `/brewery bridgecheck` logged **114 passed, 0 failed**. Bytecode inspection confirms the high-fall branch calls `ENTITY_WIND_CHARGE_WIND_BURST` with the `BLOCKS` channel and no longer references `ENTITY_GENERIC_BIG_FALL`; actual client audio audibility should still be confirmed by a player landing a high-fall strike.

## v1.7.1 — 2027-01-02

### Added — quality-tier mace-smash windows

- `MaceSmashManager` now accepts either a single legacy duration or a `low` / `normal` / `high` map per recipe in `macesmash.yml`. BreweryX quality 0–3 selects `low`, 4–7 selects `normal`, and 8–10 selects `high`. A missing tier, zero, or a negative value disables that tier; positive values are clamped to 1–180 seconds. A single scalar still applies the same duration to every quality for compatibility with v1.7.0 and earlier.
- The drinking player's actual BreweryX quality is passed to the window calculation. Renewal keeps the later absolute expiry across tiers and does not reset an attack cooldown or add charges.
- Added three deterministic checks for tier selection, missing-tier/clamping behavior, and the shared color constant. The default `bridgecheck` total is now **113**.

### Changed — consistent #ffc857 feedback

- Activation, the live per-second countdown, and the PVP-disabled sound-only action bar now all use bold `#ffc857` (`TextColor.color(0xffc857)`). Previously the activation and PVP messages were light purple while the countdown was gold; that split was unintentional for the event.
- The local `compound5` configuration now sets `macesmash.yml` to `low: 60`, `normal: 120`, `high: 180`. Its BreweryX `drinkmessage` is now `&#ffc857&l警告：五号化合物正在改写你的身体……`; the tooltip already states the three durations.
- Raised the add-on build version and output name to **v1.7.1**.

### Validation and local deployment

- Built the standard Folia 26.3 JAR with JDK 25: **99,418 bytes**, SHA-256 `21752281747d892da3788ff1f46e7047a1cae6f84b8d842ae5f52492fe6d793e`, class major 69. Only javac deprecation notes were emitted.
- Backed up the live v1.7.0 JAR, `macesmash.yml`, and `recipes.yml` to `D:\folia\backups\pre-compound5-tier-20270102-165846\` before deployment.
- Standard **v1.7.1** started on Folia 26.3 at about 17:00 (`Done (28.850s)!`) with one configured mace-smash event recipe. `/brewery bridgecheck` logged **113 passed, 0 failed**.
- The live YAML parses to 69 normal recipes and 73 cauldron recipes; the mace-smash tiers resolve to 60/120/180 seconds for poor/good/excellent quality. A direct in-game drink across all three new tiers and confirmation of the `#ffc857` client rendering are still pending; do not treat the configuration checks as a substitute for that end-to-end test.
- Standard Folia 26.3 is the only artifact for v1.7.1. No Folia 26.2 companion and no Potato edition were produced, uploaded, or attached to this release. The latest private Potato build remains v1.6.7.

## v1.7.0 — 2027-01-02

### Added — optional fixed-tier native potion effects

- Added `TieredEffectsManager` and its optional mapping file `tiered-effects.yml`. The bundled template has `enabled: true` and `recipes: {}`: it is inert until a recipe is explicitly bound. A recipe ID can bind independent lists for BreweryX's `+` (quality 0–3), `++` (4–7), and `+++` (8–10) tiers. Tokens use `TYPE/LEVEL/SECONDS` or `TYPE/LEVEL/infinite`; level is converted to the Bukkit amplifier, finite durations accept 1–86400 seconds, and `infinite` uses `PotionEffect.INFINITE_DURATION`. Invalid entries are warned and skipped.
- The manager listens at `MONITOR` for `BrewDrinkEvent`, applies only the drinking player's matching tier directly through the server API, and logs `Tiered potion effects: recipe=..., quality=..., tier=..., applied=n/m`. It does not issue commands, does not replace recipe `effects`, and is inactive for recipes that are not explicitly bound.
- Added five deterministic bridge checks for finite and infinite parsing, level conversion, tier boundaries, and invalid-type/level/duration rejection. The default check total is now **110**.
- Raised the add-on build version and output name to **v1.7.0**. No Folia 26.2 or Potato-edition artifact was built for this release.

### Changed — unified mace-smash feedback and local event recipes

- `MaceSmashManager` now renders its activation message, per-second live countdown, and PVP-disabled feedback in the same **light-purple bold** action bar. Previously the activation was light purple while the countdown was gold; that abrupt color change was removed. Timing, sound choices, damage rules, and the 180-second limit are unchanged.
- The local `compound5` tooltip now uses a coherent warm fire palette across all five lore lines (red → orange → gold → warm beige), and still declares three minutes and `-66` alcohol. Its title and mechanical recipe fields were not changed by this update.
- The local event recipe `pink_fairy_miss` is now available as a full normal + cauldron recipe: seven ingredients (amethyst block, bow, nether star, sweet berries, pink petals, honey bottle, wither rose), cooking time 13, 11 distill runs at 11 seconds, any wood, aging 120, color `ff9ecf`, difficulty 5, alcohol 13, glint, the single-line lore, and the drink message `英桀们的谢幕，必须盛大而壮丽！`.
- Because the user explicitly allowed effect commands, `pink_fairy_miss` applies its effects through BreweryX's built-in `servercommands` and vanilla `effect give`, with **18 commands, six per tier**. This is direct BreweryX configuration, not a JAR default. The bridge's `tiered-effects.yml` deliberately leaves the recipe unbound, so effects are not applied twice.

### Local recipe effect tiers

| Tier | Quality | Effects from `effect give` |
|---|---|---|
| `+` low | 0–3 | Strength II, Absorption II, Regeneration II, Glowing I, Resistance II, Wither I for 60 seconds |
| `++` normal | 4–7 | the same levels for 120 seconds |
| `+++` high | 8–10 | Strength III, Absorption III, Regeneration III, Glowing I, Resistance III, Wither I for 300 seconds; **Wither is infinite** |

### Validation and distribution

- Built the standard Folia 26.3 JAR with JDK 25. Final build: **98,475 bytes**, SHA-256 `72b4aecf954e13d1c2b06aabd4336149de200a854351d69ac10c302b06e390a6`, class major 69. Existing live recipes, cauldron, bridge config, and the previous v1.7.0 JAR were backed up before replacement.
- Final standard **v1.7.0** started alone on Folia 26.3 with BreweryX 3.7.1 at 15:44:44 (`Done (31.644s)!`). The bridge reported the mace-smash buff enabled with one local recipe and the optional tiered manager enabled with **zero** bindings. `/brewery bridgecheck` completed at 15:47:35 with **110 passed, 0 failed**.
- The edited live YAML parses to 69 normal recipes and 73 cauldron recipes. The `pink_fairy_miss` block contains exactly 18 `servercommands`: six `+`, six `++`, and six `+++`, with no native `effects` list. All six effect command forms were individually accepted by the running server on a temporary test pig, including `wither infinite 0`; the pig was removed afterwards.
- An earlier v1.7.0 test while the recipe was briefly bridge-bound did apply six of six effects to a real high-tier player drink at 15:37:49. After switching the recipe to effect commands, a direct player-drink confirmation of all three tiers is still pending; do not treat the parsed command counts or temporary-pig syntax check as a substitute for that end-to-end test.
- Standard Folia 26.3 is the only artifact for v1.7.0. No Folia 26.2 companion and no Potato edition were produced, uploaded, or attached to this release. The latest private Potato build remains v1.6.7 and is not part of the public package.

## v1.6.9 — 2027-01-02

### Changed — longer event-buff window, live countdown, and heavier high-fall impact

- Raised the configurable event-buff duration ceiling from 120 to **180 seconds** in `MaceSmashManager`, the `macesmash` command and its tab completion, the generated configuration template, and the deterministic clamp checks. The local live configuration now binds BreweryX recipe `compound5` to 180 seconds instead of 30 seconds.
- An active event-buff window now keeps one player-bound repeating task and refreshes a gold bold action bar once per second with `五号化合物 · 重锤震荡已激活（剩余 N 秒）`, matching the Q.E.D. guard countdown style. Remaining seconds are derived from the real wall-clock deadline with `Math.ceil`, not by counting fixed ticks. Extending the window reuses the same task; expiry, death, quit, reload, and addon shutdown cancel it. The one-time purple activation message and beacon sound are unchanged.
- Accepted strikes at a fall distance of 1.5 blocks or more keep the heavy `ITEM_MACE_SMASH_GROUND_HEAVY` impact. At **3 blocks or more**, the impact now uses that heavy smash at a slower, louder pitch (`volume 1.25`, `pitch 0.78`) layered with a deep `ENTITY_GENERIC_BIG_FALL` body thud (`volume 1.0`, `pitch 0.62`). Lower distances retain the normal or heavy ground sounds. PVP-disabled worlds still use only the sound path and never receive the damage bonus.
- The local live recipe `compound5` now has `alcohol: -66` and lore stating that the window lasts three minutes. This is server configuration, not a JAR default: the bridge does not ship `compound5` or force negative alcohol values. BreweryX 3.7.1 parses the integer without a range check; its `alcohol > 0` predicate therefore classifies this value as non-alcoholic. The bridge's duration, damage, cooldown, and PVP rules are independent of the recipe's alcohol field.
- Updated the event-buff self-check descriptions for the 180-second ceiling and countdown-rounding boundaries. The total remains **105** because these checks extend existing cases rather than adding a new category.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1 and Java 25: standard **v1.6.9** loaded as the sole bridge JAR at 15:19:36; the mace-smash addon reported enabled with one configured recipe; Folia loaded successfully (`Done (29.460s)!`). `/brewery bridgecheck` completed with **105 passed, 0 failed**, including the changed 180-second boundary checks.
- The v1.6.8 live results remain the reference for actual hit mechanics: 30-second windows, 2-second cooldown, logged bonuses from 6.00 through 12.24, and no bonus after expiry. v1.6.9's live configuration was loaded, but a real 180-second player session, the rendered per-second action bar, and the new layered high-fall sound have not yet been visually or audibly confirmed by a player. The deterministic checks do not simulate drinking, client rendering, or sound playback.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.9-folia26.3.jar`, 91,166 bytes, SHA-256 `8d4a57b21d2c016942d6b15a17e28503c7a0f68aec04f0cd4d5c4b9d5e89c408`, class major 69. Installed JAR hash matches the repository `dist` artifact. Existing configurations and worlds should be backed up before upgrading.
- No Folia 26.2 companion was built for v1.6.9; the latest 26.2 companion remains v1.6.4, compile-validated only. No v1.6.9 Potato-edition build was produced or published. The v1.6.7 Potato build remains private to the Potato server and is not attached to any public GitHub Release.
- Updated README in English and Simplified Chinese with the 180-second ceiling, live countdown behavior, three-tier impact sound, command ranges, validation scope, and standard-only distribution notes.

## v1.6.8 — 2027-01-02

### Added — opt-in event/easter-egg brew hit effect

- Added `MaceSmashManager` and `/brewery macesmash <player> <seconds>` (permission `bridge.macesmash`, console allowed). On first enable the add-on generates `plugins/BreweryX/addons/BridgeAddon/macesmash.yml`; the shipped template is disabled and contains no recipe IDs. BreweryX recipe IDs are opted in by server configuration. The feature does not require holding a mace, does not replace BreweryX or its core, and is not vanilla mace code.
- Positive recipe window values clamp to 1–120 seconds. A grant takes the later absolute expiry and never stacks charges or resets an existing attack cooldown. A valid strike spends only the cooldown. Cooldown defaults to 2000 ms; zero or negative restores that default, and other values clamp to 250–30000 ms. Expiry, death, quit, reload, and addon shutdown clear the window and cooldown.
- The extra damage is `clamp(base-bonus + min(max-fall-bonus, fall-bonus-per-block * fall distance), 0, 40)`, with non-finite settings treated as zero and each setting clamped to 0–40. Defaults are base 6, fall bonus 2 per block, and fall contribution cap 18. The manager handles ordinary player `ENTITY_ATTACK` events at `HIGH`, ignores already-cancelled events, excludes invalid targets, and calls `event.setDamage(original + bonus)`. Normal armor, enchantment, resistance, absorption, and protection-plugin handling remain in effect; it never calls `setHealth` or `generic_kill`. Other living mobs are not limited by a whitelist, so availability of the event drink is the server's control.
- Accepted strikes play the heavy or normal mace-smash ground sound according to fall distance, plus a best-effort burst of crit particles and a gust. Cosmetic failures cannot roll back damage or cooldown. When both combatants are players, the victim is a valid target, and the victim's world has PVP disabled, a separate `LOWEST` observer leaves damage untouched, consumes the ready attack cooldown, plays only the mace sound, sends the purple action bar `五号化合物 · PVP已关闭：仅播放重锤音效`, and logs a `sound-only` line. Non-player targets remain eligible for the normal damage path.
- The PVP-disabled branch only observes and reports; it does not cancel damage and does not by itself guarantee that another plugin exposes a victim as a PVP target. Server owners should test permissions, world PVP flags, and other protection plugins before relying on it in a two-player fight.
- The recipe matcher now supports `mcpotion:strength` for real strength potions, including renamed potions and base/splash/lingering form variants. This only matches real potion data; it does not create a drink.
- Startup diagnostics now advertise the `mcpotion:strength` and `macesmash` additions. Existing installations keep their existing `onehitkill.yml` and recipe data. The new `macesmash.yml` template is disabled by default.

### Validation and distribution

- Deterministic self-checks increased from 94 to 105: six event-buff checks cover duration clamping, cooldown defaults and bounds, capped bonus arithmetic, expiry and cooldown boundaries, and empty state; five strength-matcher checks cover real Strength II, a renamed lookalike, the exact strong variant, a splash LONG potion, and custom strength data.
- Local Folia 26.3 build 31 with BreweryX 3.7.1 and Java 25: standard v1.6.8 loaded as the sole bridge JAR; `/brewery bridgecheck` reported **105 passed, 0 failed**. These checks validate pure timer, cap, boundary, and matcher logic; they do not simulate a player drinking or striking.
- Live event configuration on the local server enables `macesmash.yml`, binds BreweryX recipe `compound5` to 30 seconds, and was exercised with a `+++` activity drink against a real iron golem. Applied-hit logs include a 6.00 bonus at zero fall distance, 8.03 at 1.02 blocks, and 6.36, 7.33, 8.46, 12.24, and 6.93 on earlier strikes. Successful hits were at least two seconds apart under the default cooldown, and strikes after the window expired logged no bonus. A spawned test golem with NoAI, no invulnerability flag, Resistance IV, and Regeneration V accepted hits and remained available for repeated testing. The PVP-disabled sound-only branch was code-reviewed and covered by deterministic boundaries, not live-tested with two players.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.8-folia26.3.jar`, 89,988 bytes, SHA-256 `6bfa35c43db4557d30c5c254659e3a98c3f26705edce7c16e857627daecba44f`, class major 69. The build script targets v1.6.8. Existing configurations and worlds should be backed up before upgrading.
- No Folia 26.2 companion was built for v1.6.8; the latest 26.2 companion remains v1.6.4, compile-validated only. No v1.6.8 Potato-edition build was produced. The previous v1.6.7 Potato build remains private to the Potato server and is not attached to this or any public GitHub Release.
- Updated README in English and Simplified Chinese with the event-buff configuration, behavior, safety boundaries, command, matcher addition, 105-check diagnostics, artifact names, and private Potato-edition separation.

## v1.6.7 — 2027-01-02

### Added — live Q.E.D. guard action-bar countdown

- An active Q.E.D. guard now keeps a player-bound repeating task that refreshes the gold action bar once per second with `证毕 · 不灭论证已就绪（剩余 N 秒）`. The displayed seconds are calculated from the real remaining wall-clock milliseconds and rounded up, rather than counting ticks or restarting a fixed visible timer.
- The countdown and the guard share the same per-player expiry. Re-granting extends that expiry and reuses the existing countdown task, so repeated grants never stack or accelerate the displayed countdown. The task removes itself on use, expiry, death, quit, addon shutdown, reload, or a state clear. A failed cosmetic message never changes guard state or protection.
- The grant sound and the triggered action bar/cosmetics are unchanged. The built-in fallback durations remain 3, 6, and 10 seconds when a recipe omits a duration; the local recipe's explicit values are 5 seconds for `+`, 10 seconds for `++`, and 30 seconds for `+++`.
- Added one deterministic self-check for countdown rounding and expiry (`1000 ms → 1`, `1001 ms → 2`, partial seconds rounded up, and zero at/after expiry), bringing the standard self-check total to 94.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1 and Java 25: standard v1.6.7 loaded as the sole bridge JAR; `/brewery bridgecheck` reported **94 passed, 0 failed**. The new check validates countdown arithmetic; it does not inspect the client's rendered action bar, so visual rendering should still be confirmed in game.
- With player MLS_LBBH online, an actual `+++` Q.E.D. drink at 01:24:18 invoked `qedguard` for 30 seconds, and the existing reward helper handled the same completion without issuing a duplicate certificate. The updated recipe had already invoked the 30-second guard tier in live play.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.7-folia26.3.jar`, 76,798 bytes, SHA-256 `2f4997bcd805eb09c0ad99ce3ab288d2d8a3db74c632ecc68b3a5bafdb15e9f1`, class major 69. Deployed on the local server with a clean restart.
- A v1.6.7 build for the Potato server's custom core was compiled privately with one-hit-kill hard-locked, and is supplied only to that server. It was not runtime-tested on the Potato core and must not be attached to a public GitHub Release.
- Updated README in English and Simplified Chinese, including the live countdown behavior, self-check totals, private Potato build note, and the explicit recipe-versus-default `qedguard` durations.

## v1.6.6 — 2027-01-02

### Added — Q.E.D. guard skill「不灭论证」

- Added `/brewery qedguard <player> <seconds>` (alias `breweryx qedguard ...`, permission `bridge.qedguard`, console allowed). It prepares one timed defensive charge for an online player; it needs no configuration file.
- Durations clamp to 1–60 seconds. Re-granting merges with `Math.max` on the expiry: it extends a window but never stacks charges or shortens a longer existing window.
- While active, the first otherwise-lethal ordinary damage (priority `HIGHEST`, cancelled events ignored, `finalDamage >= health`) is cancelled, fire ticks are cleared, health is restored to the current `MAX_HEALTH` attribute, and the charge is consumed atomically. Void, world-border, and direct `KILL` damage bypass this ordinary damage listener.
- Grant cue: delayed gold action bar `证毕 · 不灭论证已就绪（剩余 N 秒）` and beacon-activate sound. Trigger cue: totem and end-rod particles, totem and beacon sounds, and action bar `证毕 · 此身即证明`. Cosmetics are best-effort and cannot undo the cancellation or heal.
- Added a bridge-only LaoWu interaction in the standard edition: before the bridge's one-hit-kill applies `generic_kill`, it checks the victim's Q.E.D. guard. When the guard is active, the attacker's charge and defender's guard are both consumed and the victim survives at full health. The attacker receives `必杀被「证毕 · 不灭论证」抵消了`. This does not intercept a custom core's native kill path.
- Guard state is cleared on use, expiry, death, quit, addon shutdown, or `/brewery reload`. The Q.E.D. recipe now invokes `qedguard` for 3 seconds at `+`, 6 seconds at `++`, and 10 seconds at `+++`.
- Added five side-effect-free self-checks for duration clamping, default 3/6/10 tiers, fatal-damage boundary, expiry boundary, and empty state.

### Changed — Q.E.D. recipe uses effective buff-level caps

- Updated the live `recipes.yml` Q.E.D. effect levels only where higher levels add no gameplay effect: Regeneration VIII–X → VI (every-tick healing already reached), Resistance VI–VII → V (full reduction), Fire Resistance IV–V → I (immunity already complete), and Conduit Power IV–V → I (no extra benefit). Speed, Haste, Strength, Absorption, Health Boost, Saturation, Night Vision, and Dolphin's Grace retain their existing ranges.
- The recipe already granted resistance/regeneration values above the effective caps from the previous balance change; those over-cap values are now removed.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1 and Java 25: standard v1.6.6 loaded as the sole bridge JAR; `/brewery bridgecheck` reported **93 passed, 0 failed** (88 existing checks plus 5 new guard checks). Console smoke tests confirmed the qedguard usage message and offline-player rejection.
- With player MLS_LBBH online, the deployed Q.E.D. recipe's `+++` completion invoked the new command twice (00:19:30 and 00:20:03) and the log recorded a 10-second `/brewery qedguard` grant both times. The existing Q.E.D. reward helper still handled the same completions correctly (`first_time=false, paper_given=false`).
- The deterministic checks validate pure rules; the actual lethal-hit trigger, atomic consumption, heal, and LaoWu trade require live combat and were not simulated by the self-check. Verify those interactions on staging with backups before production reliance.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.6-folia26.3.jar`, 75,524 bytes, SHA-256 `effbcb4da7b1b9183687544f82ec94ef90700bc7eeb18202a1a449f140b66256`, class major 69. Deployed on the local server with a clean restart.
- The public v1.6.6 distribution contains only the standard Folia 26.3 build; no Folia 26.2 v1.6.6 build was produced. A separate Potato-edition v1.6.6 build exists for the Potato server's custom core only, is supplied privately, and is not attached to this GitHub Release. It is compile-validated only.
- Updated README (English and Simplified Chinese).

## v1.6.5 — 2027-01-01

### Added — Q.E.D. reward helper

- Added `/brewery qedreward <player>` for BreweryX `servercommands`, such as the Q.E.D. recipe's existing `+++ breweryx qedreward %player_name%` line. On the first successful call it adds the online player to the gold-prefixed `[解出者] ` team `solvers`, records the persistent scoreboard tag `qed_solver`, and gives one gold, bold, glinting paper certificate named `Q.E.D.` with the purple italic lore `答案不是终点，提问才是。`. If the inventory is full, the certificate drops naturally at the player's location.
- A first-time grant moves the player out of any other scoreboard team before joining `solvers`. Later calls ensure the team colour and prefix without giving another certificate or duplicating the tag. Existing Q.E.D. certificates in the inventory are counted but never reissued.
- Added `/brewery qedreward status <player>` to report the player's team, persistent tag, and certificate count, and `/brewery qedreward reset <player>` to remove the `solvers` membership, `qed_solver` tag, and matching certificates. The command is registered as `qedreward` with permission node `bridge.qedreward`; it works from the console and can be invoked by BreweryX recipe commands.
- **Folia compatibility:** Folia 26.3 rejects `Scoreboard.registerNewTeam(...)` with `UnsupportedOperationException`. The bridge therefore creates `solvers` through the server scoreboard's `addPlayerTeam` method and then uses the ordinary Bukkit `Team` wrapper for colour, prefix, and membership. If team creation fails, the error is logged and no partial reward is issued.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1 and Java 25: standard v1.6.5 loaded as the sole bridge JAR; `/brewery bridgecheck` reported **88 passed, 0 failed**.
- In-game validation with an online player:
  - Q.E.D. `+` (quality 1) and `++` (quality 4) did not grant the reward; only the recipe's `+++` command triggers it.
  - The first `+++` completion (quality 8) logged `first_time=true, paper_given=true` and changed status from `team=none, tag=false, certificates=0` to `team=solvers, tag=true, certificates=1`.
  - A second `+++` completion (quality 10) logged `first_time=false, paper_given=false` and kept the certificate count at 1.
  - A reset removed the team membership, tag, and one certificate; the final status returned to `team=none, tag=false, certificates=0`.
- An earlier pre-release build of this change failed on first grant with `UnsupportedOperationException` from `CraftScoreboard.registerNewTeam`. The final JAR contains the server-handle team creation described above and is the build used for the successful validation above.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.5-folia26.3.jar`, 67,280 bytes, SHA-256 `d0c775c333450e266ca1ce11d005aa72dd3ca89b9ec9479e844471c60059bd51`, class major 69. Runtime-tested and deployed on the local server.
- v1.6.5 distribution in this change is the standard Folia 26.3 build only. No Folia 26.2 or Potato-edition v1.6.5 artifact was built or tested.
- Updated README (English and Simplified Chinese).

## v1.6.4 — 2027-01-01

### Changed — gunpowder stays untouched in the brewing stand

- Gunpowder unsealing no longer consumes, clears, or returns the triggering stack. After a successful snapshot save, the complete original stack remains exactly where it was in the brewing stand's ingredient slot: nothing is deducted, nothing is added to the player's inventory, and nothing drops near the stand. This replaces the v1.6.3 reusable-catalyst return-to-inventory behaviour as well as the earlier single-use consumption.
- The snapshot write and save check from v1.6.2 are unchanged. The bridge restores only eligible bottles and their snapshot data, resets the snapshot brew time, and calls `stand.update()` once. A failed save leaves bottles, brewing state, and the ingredient stack untouched.
- The `consume-gunpowder` setting is no longer read. It has been removed from the supplied `unseal.yml` template; extra keys left in existing installations are ignored, so every installation uses the same untouched-stack behaviour. `send-messages: false` and the other unseal settings are unchanged. The success log field is now `gunpowder-retained=<count>`.
- Leaving the gunpowder in place does not start ordinary brewing: BreweryX 3.7.1's brewing-stand distiller checks only for glowstone dust in the ingredient slot, and its gunpowder recipe entries are cauldron ingredients rather than stand distillation inputs.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1 and Java 25: standard v1.6.4 loaded with the default silent configuration. `/brewery bridgecheck` reported **88 passed, 0 failed**, including the updated gunpowder-retention policy check. The real-block `/brewery bridgecheck live-unseal` reported **10 passed, 0 failed**, logged `Gunpowder unseal: full=1, partial=0, failed=0, gunpowder-retained=3`, and cleaned up with `block=AIR, nearbyItems=0`. The probe verified that the actual block's ingredient slot still contained all three GUNPOWDER and that no gunpowder was dropped.
- A player was online during the live run and the server log recorded four player-triggered successful unseals, each with `gunpowder-retained=64`. The automated probe does not simulate a player clicking the GUI; those live interactions supplement the automated checks.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.4-folia26.3.jar`, 61,854 bytes, SHA-256 `43a4241322579cdbeaa6236f4015678251600735c17a6903e13c42890c72d162`, class major 69. Runtime-tested as described above and deployed as the sole bridge JAR on the local server.
- Standard Folia 26.2 JAR: `BreweryX-CraftEngine-Bridge-1.6.4-folia26.2.jar`, 61,849 bytes, SHA-256 `d1555b016e581d4c9e97864067b1fc802edae8b26543c4045c1ea230307ec2f2`, class major 65. Compiled against Folia 26.2 build 7; compile-validated only.
- Potato Folia 26.3 JAR: a dedicated build (class major 69) for the Potato server's custom core. Compiled only; not runtime-tested on Paper or the Potato custom core. It is supplied to the Potato server separately and is not attached to this GitHub Release.
- Updated README (English and Simplified Chinese), default `unseal.yml` comments, and release notes.

## v1.6.3 — 2027-01-01

### Changed — reusable gunpowder and silent unsealing

- Gunpowder unsealing now defaults to `consume-gunpowder: false`, a reusable-catalyst mode. The submitted snapshot still clears the ingredient slot so BreweryX does not start ordinary brewing; only after `stand.update()` succeeds does the bridge return the complete original gunpowder stack to the player's inventory (overflow drops near the stand). No gunpowder is lost on a successful unseal. Set `consume-gunpowder: true` to keep the legacy single-use behaviour (one consumed, remainder returned).
- Added `send-messages: false` by default. Automatic player chat output for success, partial restoration, failed/legacy rejection, and save errors is suppressed; console logging and explicit operator diagnostics remain. Existing files that omit the new keys use these defaults; the supplied `unseal.yml` template documents both options.
- The v1.6.2 snapshot-inventory commit fix remains in place. Failed saves still leave bottles, brewing state, and gunpowder unchanged.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1, using the new defaults: v1.6.3 loaded as standard; `/brewery bridgecheck` reported **88 passed, 0 failed**. The real-block `/brewery bridgecheck live-unseal` reported **10 passed, 0 failed**, logged `Gunpowder unseal: full=1, partial=0, failed=0, gunpowder-returned=3`, and cleaned up with `block=AIR, nearbyItems=0`. No player was online; automated checks did not simulate a GUI click or verify human-visible chat silence. Legacy single-use accounting is covered by the deterministic self-check, not a separate live-mode run.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.3-folia26.3.jar`, 62,439 bytes, SHA-256 `0e1be0d8a60975335501a375d30480d75ba86b42fcd18c4e595b3f386c3388f6`, class major 69. Runtime-tested as described above.
- Standard Folia 26.2 JAR: `BreweryX-CraftEngine-Bridge-1.6.3-folia26.2.jar`, 62,439 bytes, SHA-256 `cc95aaae69d75842e8d234d28799701941bbb203c7a9c3c86747400a54a83cf3`, class major 65. Compiled against Folia 26.2 build 7; compile-validated only.
- Potato Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.3-folia26.3-potato.jar`, 62,441 bytes, SHA-256 `8cc01853fa1abc19de13ab636fb3abf341639c82bf16c2a195154278cfe76d2f`, class major 69. Compiled only; not runtime-tested on Paper or the Potato custom core.
- Updated README (English and Simplified Chinese), default `unseal.yml` comments, and release notes.

## v1.6.2 — 2027-01-01

### Fixed — live brewing-stand rollback and gunpowder duplication

- **Gunpowder unsealing now commits through the snapshot inventory on Folia 26.3.** v1.6.0/v1.6.1 edited the live `CraftBrewingStand.getInventory()` and then called `CraftBrewingStand.update()`. Folia's `update()` wrote the older captured snapshot back to the real block, undoing the bottle restoration, while the bridge still consumed the check, reported success, and returned surplus gunpowder. This explains reports that a bottle stayed sealed and gunpowder appeared to multiply.
- `GunpowderUnsealing.process(Location, Player)` now edits `stand.getSnapshotInventory()`, resets the snapshot brew time, calls `update()` once, and checks its return value. Success messages, consumption logging, and return of unused gunpowder happen only after a successful save. A failed save sends `messages.save-failed` (with a built-in fallback) and returns without consuming or duplicating gunpowder. The v1.6.1 empty-slot/null guard remains.
- **Diagnostics now exercise a real placed brewing stand.** New `/brewery bridgecheck live-unseal` temporarily places a brewing stand near the default world spawn, restores its block state through BreweryX, reruns the bridge path, reads back the live block state, and cleans up. It checks the restored bottle, emptied ingredient slot, reset brew time, zeroed snapshot, and exact gunpowder accounting.
- The 87 default checks work with gunpowder unsealing either enabled or disabled. In disabled mode, only the diagnostic fixture injects the missing snapshot; the production SEAL listener remains disabled. Live probe cleanup is logged as `live unseal probe cleanup: block=AIR, nearbyItems=0` in the verified local run.
- Documentation now explicitly supersedes the v1.6.1 live-behavior claim: the in-memory restore checks were not sufficient to prove a real Folia block-state write. If unsealing was enabled on an affected server, administrators should audit duplicated gunpowder.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1: final standard v1.6.2 loaded cleanly. `/brewery bridgecheck` reported **87 passed, 0 failed** with unsealing disabled and again after enabling it. `/brewery bridgecheck live-unseal` reported **10 passed, 0 failed** in both modes, with cleanup `block=AIR, nearbyItems=0`. No player was online for the automated run; an in-game retry is still recommended.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.2-folia26.3.jar`, 61,847 bytes, SHA-256 `f9aa41ce79ff6f54527296375a8926f48511812b93e763610ee6e8f39be335ca`, class major 69. Runtime-tested as described above.
- Standard Folia 26.2 JAR: `BreweryX-CraftEngine-Bridge-1.6.2-folia26.2.jar`, 61,843 bytes, SHA-256 `2b33e366a89ff4ab8aacc9e9748604ef7a8f7ec8913bb562a361548754594da5`, class major 65. Compiled against Folia 26.2 build 7; compile-validated only. Run `/brewery bridgecheck` and the live-unseal probe on your own staging server before production use.
- Potato Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.2-folia26.3-potato.jar`, 61,849 bytes, SHA-256 `86c778a36c274a1d8ca3eceee824f6f5dd550e56b08bb939c4710cbb938a3b6a`, class major 69. Loaded on the isolated Paper 26.3 compatibility server with public BreweryX 3.7.1: `Build edition: potato (one-hit-kill locked off)`, **88 passed, 0 failed**, bridge one-hit-kill still locked off. Not tested on the Potato server's modified core.
- README (English and Simplified Chinese) and release notes updated for the v1.6.2 fix, corrected validation scope, new artifact names, and the optional live-state diagnostic.

## v1.6.1 — 2027-01-01

> **Correction:** the local self-check in v1.6.1 passed, but its live Folia 26.3 brewing-stand operation was still broken and could duplicate gunpowder. The successful in-memory restore described below did not validate the real block-state write. Use v1.6.2 or later; the v1.6.1 notes are retained for history only.

### Fixed

- **Gunpowder unsealing no longer crashes when a brewing stand has an empty bottle slot.** On Folia 26.3, `BrewerInventory.getItem(slot)` returns `null` for an empty slot. v1.6.0 passed that value directly to `Brew.get(...)`, which threw `NullPointerException` before it could recognise the real sealed bottles in the other slots. Because the exception aborted the whole pass, the gunpowder was not consumed and the bottle stayed sealed.
- `GunpowderUnsealing.isSealedBottle(ItemStack)` now rejects `null` and non-potion items before calling `Brew.get`. The live scan uses this guard. No recipe, snapshot, or configuration format changed; v1.6.0 snapshots remain usable.

### Validation and distribution

- Local Folia 26.3 build 31 with BreweryX 3.7.1: v1.6.1 loaded as `standard`; `/brewery bridgecheck` reported **87 passed, 0 failed** (including the new empty-slot/null/non-potion guard check). The v1.6.0 `NullPointerException` stack was reproduced in the production log before replacement; no player was online for an in-game unseal retry during automated validation, so that final retry is still required to confirm the user-visible result.
- Standard Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.1-folia26.3.jar`, 56,748 bytes, SHA-256 `d73593762de07a8ca5f7c0fcfb62d4937dc1243b96d060cd0fa415a5764d2d51`, class major 69.
- Standard Folia 26.2 JAR: `BreweryX-CraftEngine-Bridge-1.6.1-folia26.2.jar`, 56,747 bytes, SHA-256 `8e0a53762a483e7bbd38b0bc70b6c82cace17e8e3f7a93b54201b5ce553ea6a6`, class major 65. Compile-validated only.
- Potato Folia 26.3 JAR: `BreweryX-CraftEngine-Bridge-1.6.1-folia26.3-potato.jar`, 56,750 bytes, SHA-256 `ed8117a3093493168fb7c6bda663334e5c752d550a0123caf966f06e455fe97c`, class major 69. Loaded on the isolated Paper 26.3 compatibility server with public BreweryX 3.7.1: `Build edition: potato (one-hit-kill locked off)`, **88 passed, 0 failed**, bridge one-hit-kill still locked off.
- README (English and Simplified Chinese) and release notes updated for the hotfix and new artifact names.

## v1.6.0-potato.1 — 2027-01-01

### Potato edition

- Added a separate Potato edition of the v1.6.0 add-on for servers whose custom `BreweryX 3.7.1-potato.x` core already implements one-hit-kill natively. Artifact: `BreweryX-CraftEngine-Bridge-1.6.0-folia26.3-potato.jar`.
- `build.ps1 -PotatoEdition` embeds an `edition=potato` build marker and a dedicated `onehitkill.yml` template with `enabled: false`. The standard build remains configurable and is not replaced by this distribution.
- The Potato build hard-locks the bridge's one-hit-kill at runtime: it loads no automatic grant tiers, does not register the bridge hit listener, and refuses `/brewery onehitkill` even for OP/console. An existing file set to `enabled: true` is forced back to `enabled: false` on startup or `/brewery reload`; if persistence fails, the in-memory lock still holds. The core's native one-hit-kill is not touched.
- Other bridge features are unchanged. `/brewery bridgecheck` shows the build and adds a Potato lock check: 87 passed, 0 failed with sample recipes.
- Runtime validation used an isolated Paper 26.3 server with public BreweryX 3.7.1, not the actual modified Potato core or production Folia. Loading, bundled disabled config, manual-grant refusal, and reset of a deliberately enabled old config on reload were verified. Test with the real core on a staging server before deployment.
- Added Potato-edition installation, safety, build, and validation documentation in English and Simplified Chinese.
- Artifact: `BreweryX-CraftEngine-Bridge-1.6.0-folia26.3-potato.jar` (56,530 bytes; SHA-256 `c8772540e5cb8194e59e393adfc3b869d1605d85976d54a3fc87fd4cae029295`).

## v1.6.0 — 2027-01-01

### Added

- Timed, single-use one-hit-kill as an optional bridge feature. Drinking a configured BreweryX brew grants a short execution window; the next eligible melee attack is redirected to `generic_kill` attributed to the attacker. The grant is single-use, does not stack (re-drinking can only extend its expiry), and is cleared on expiry, death, quit, disable, or reload. Invalid targets and attacks cancelled by earlier listeners do not consume it.
- `onehitkill.yml`, generated at `plugins/BreweryX/addons/BridgeAddon/onehitkill.yml`, with `enabled` and per-recipe `low`/`normal`/`high` durations in seconds. Nonzero durations are clamped to 1–60 seconds; `0` disables a tier. The default sample uses recipe ID `laowu` with 3/4/5 seconds; it does not add a recipe.
- `/brewery onehitkill <player> <seconds>` (`bridge.onehitkill`, default OP; console allowed) for a manual grant.
- Six new default self-checks (86 total) for one-hit-kill timer expiry boundaries, clamping, tier mapping, and default values. Runtime test on local Folia 26.3: 86 passed, 0 failed.

### Behaviour notes

- This is an independent implementation using public BreweryX and Paper/Folia APIs, not a copy of the Potato server's modified BreweryX JAR. The custom BreweryX core already implements one-hit-kill natively; do not enable both implementations for the same drink. Set `enabled: false` when using that native implementation.
- An administrator grant was exercised through RCON. No player was online, so actual player drinking, melee hits, death attribution, and interaction with third-party protection plugins were not end-to-end tested in-game.
- Documentation now describes installation, configuration, permissions, conflict guidance, validation scope, and the updated artifacts in English and Simplified Chinese.

### Distributions

- Folia 26.3 build 31 with BreweryX 3.7.1: `BreweryX-CraftEngine-Bridge-1.6.0-folia26.3.jar` (54,213 bytes, SHA-256 `baaa49005bc0a4975ef815a9463cc5b0991bd890d52da3d8ab51b6fd7fe840df`). Java 25 bytecode (class major 69). Loaded locally, generated `onehitkill.yml`, and passed 86/86 self-checks.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.6.0-folia26.2.jar` (54,215 bytes, SHA-256 `bbbb4ee20a2f716a1cc01d60841cb94a483240e3f2e8f8eaf32fd79dd4465e68`), compiled separately against the Folia 26.2 API with `-JavaRelease 21` (class major 65); compile-validated only.
- Install only the JAR matching the server's Folia core in `plugins/BreweryX/addons/`. Back up `recipes.yml`, other BreweryX settings, and world data before upgrading.

## v1.5.0 — 2026-12-31

### Added

- Optional gunpowder unsealing at a brewing stand. Put sealed bottles in the three bottle slots and gunpowder in the ingredient slot. One gunpowder is consumed for all eligible bottles restored in that pass (up to three), and surplus gunpowder is returned rather than starting another vanilla brewing operation. The trigger works with hand placement, shift-click, and hopper input.
- A snapshot is saved when v1.5.0 observes BreweryX's real seal event. Unsealing a newly sealed bottle restores its pre-seal ingredients, recipe, quality, alcohol, distillation progress, age, and barrel wood, and makes it an ordinary usable unsealed bottle again.
- `allow-legacy-unseal` (default `true`): bottles already sealed before v1.5.0 have no snapshot and can only be partially restored from their remaining recipe, quality, alcohol, and distillation progress. Their lost ingredients cannot be recovered, aging resets to zero, and barrel wood is cleared. Set the option to `false` to reject legacy bottles; if none of the bottles in that pass can be restored, gunpowder is not consumed. Other eligible bottles in the same batch can still be restored.
- `unseal.yml`, generated at `plugins/BreweryX/addons/BridgeAddon/unseal.yml` on first enable, with `enabled`, `allow-legacy-unseal`, and `messages.restored`, `messages.partial`, and `messages.failed` settings. `/brewery reload` reloads these settings. With `enabled: false`, the add-on leaves brewing stands to BreweryX's normal behaviour.
- Thirteen gunpowder-unsealing checks in `/brewery bridgecheck`, bringing the local default total to **80 passed, 0 failed** with the sample recipes loaded. The tests trigger BreweryX's real `Brew.seal` event on an in-memory bottle, verify full restore and legacy partial restore, and reject ordinary unsealed items.

### Behaviour notes

- BreweryX itself irreversibly discards ingredients, aging time, and barrel wood when sealing. The bridge does not alter BreweryX's sealing code or recipes; it stores its restore snapshot as internal item data while the add-on observes the seal. There is no command for editing snapshots.
- Only bottles sealed while v1.5.0 is active can receive a full snapshot. Older sealed bottles remain limited to partial restoration as described above. Back up bottles that cannot be risked.
- Automated tests ran with no player online. Natural barrel aging, live inventory movement, an in-game right-click, and manual slot interaction in a real brewing stand screen were not exercised; the real BreweryX seal event and restoration were exercised in memory.

### Distributions

- Folia 26.3 build 31 with BreweryX 3.7.1: `BreweryX-CraftEngine-Bridge-1.5.0-folia26.3.jar` (44,045 bytes, SHA-256 `1bf4ee367b8d18241102f8b018f2a500c1486fb8c57cf540d58fd6eacf24c10c`). Loaded locally with clock, aging, and unsealing enabled; generated `unseal.yml` and passed 80/80 self-checks.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.5.0-folia26.2.jar` (44,045 bytes, SHA-256 `f3a57dda2353bab7f4dc82accdde5ae1e89538af963ce6777732a787632a6f6b`), compiled separately against the Folia 26.2 API; compile-validated only.
- README (English and Simplified Chinese) documents the unsealing workflow, snapshot and legacy limitations, settings, diagnostics, and updated build artifacts.

## v1.4.0 — 2026-12-31

### Added

- Optional half-year display for barrel-aged brews. BreweryX still owns the real ageing timer, quality, and stored data; the bridge only updates the numeric age line shown in the potion's Lore. Without the add-on (or with `enabled: false`) BreweryX keeps its original display.
- Fractional results are applied from **0.5 through 200.5 years**: 0.50–0.99 → `0.5`, 1.50–1.99 → `1.5`, and so on, including `200.5` for 200.50–200.99. Values below 0.5, whole-year values, and ages from 201 onward are left to BreweryX's original display. Coloured barrel Lore keeps BreweryX's quality colour and star suffix.
- `aging.yml`, generated at `plugins/BreweryX/addons/BridgeAddon/aging.yml` on first enable. `enabled` defaults to `true`; set it to `false` or remove the add-on to restore BreweryX's original display. `/brewery reload` reloads the setting.
- `AgingDisplay.java`: handles BreweryX's age-modification event and restores the fractional age line when BreweryX converts coloured Lore back to its plain inventory form after certain inventory actions. It never changes the real age or quality.
- Fourteen aging-display checks in `/brewery bridgecheck`: eleven boundary/format checks and three in-memory checks using BreweryX's real `BrewLore` writer. The checks confirm that a 0.5-year Lore line is written while the numeric Brew age stays unchanged, and that whole years are left to the original display. The default self-check now reports **67 passed, 0 failed** when the sample recipes are present.

### Behaviour notes

- Existing bottles are not batch-rewritten at startup. A new BreweryX age update or a handled inventory transition applies the new display.
- This release does **not** implement sealing/unsealing controls. BreweryX's seal action is not changed.

### Distributions

- Folia 26.3 build 31 with BreweryX 3.7.1: `BreweryX-CraftEngine-Bridge-1.4.0-folia26.3.jar` (32,466 bytes, SHA-256 `88cde4ac6924cba220243034c1715389437850fabfc24dc76e5f230040189ffc`). Runtime-tested locally: loaded with the clock and half-year aging display enabled, generated both configs, passed 67/67 self-checks including the in-memory BrewLore write. No player was online, so a natural barrel-ageing event, live inventory movement, and an in-game right-click were not manually exercised.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.4.0-folia26.2.jar` (32,466 bytes, SHA-256 `9590ec3ddd11728028a6d856f8c78ac4bb807014a66bdff988369b3c4606123d`), compiled separately against the Folia 26.2 API; compile-validated only.
- README (English and Simplified Chinese) documents the new display rules, configuration, generated files, validation scope, and updated build artifacts. Install only the JAR matching the server's Folia core in `plugins/BreweryX/addons/`.

## v1.3.0 — 2026-12-27

### Added

- Optional cauldron clock display, configured in `plugins/BreweryX/addons/BridgeAddon/clock.yml`. BreweryX 3.7.1 hard-codes its two-minute display threshold in `BCauldron`; the bridge leaves BreweryX untouched and handles only the player's clock message for cauldrons it tracks.
- `enabled` (default `true`): use the add-on clock or let BreweryX handle it as before.
- `start-at-one-minute` (default `true`): start showing at BreweryX's real 1-minute state. Set it to `false` for the original threshold (waiting message below 2 minutes; whole-minute messages from 2 minutes).
- `show-seconds` (default `true`): use `seconds-message` with `%minutes%`, `%seconds%` (`00`–`59`), and `%total_seconds%`. Set it to `false` to use `minutes-message` with whole minutes only.
- Configurable `waiting-message`, `minutes-message`, and `seconds-message` with legacy `&` colour codes. Defaults are the original Chinese clock messages adapted for whole minutes and minutes-plus-seconds.
- `CauldronClock.java` and the bundled default `clock.yml` resource. The clock uses BreweryX's actual `BCauldron` state as its authoritative minute counter; it never writes cooking state, timers, recipes, or BreweryX language files.

### Timing behaviour

- Active cauldrons are observed every 5 ticks in their owning Folia region after BreweryX accepts the first ingredient into an empty cauldron. Clock right-clicks refresh immediately.
- The seconds gauge advances only while the cauldron is heated, pauses when heat is removed, resets when BreweryX's state changes, and caps at `:59` until BreweryX credits another full minute. It is a within-minute display, not an independent wall-clock countdown or a change to brewing time.
- Existing cauldrons that were already cooking before the add-on was enabled, or restored in progress after a full restart, keep BreweryX's original clock until their next fresh batch. `/brewery reload` reloads the clock settings without discarding active tracking sessions. Removing the JAR or setting `enabled: false` restores BreweryX's original clock.
- No new command or permission: clock clicks still require `brewery.cauldron.time`; `/brewery bridgecheck` remains the existing 53-match diagnostic.

### Validation and distributions

- Folia 26.3 build 31 with BreweryX 3.7.1: `BreweryX-CraftEngine-Bridge-1.3.0-folia26.3.jar` (27016 bytes, SHA-256 `20977048237480b7f25dc6f37868b0ffb751a188432646ffb85496ec9fb2e698`). Loaded with the clock enabled from one minute at seconds precision; config generation and startup log verified, `/brewery bridgecheck` passed 53/53, and server health reported TPS 20 with 0 players online. Clock rendering and simulated state/heating timing passed a standalone Java harness; no live player right-click was available during automated validation.
- Folia 26.2 build 7: `BreweryX-CraftEngine-Bridge-1.3.0-folia26.2.jar` (27016 bytes, SHA-256 `5d1b765704308273d571abe20c75b6d331ab7b7d763e866083a3fcfd00c17fd9`), compiled separately against the Folia 26.2 API; compile-validated only.
- README (English and Simplified Chinese) documents configuration, placeholders, timing semantics, compatibility, and build names for v1.3.0. Install only the JAR matching the server's Folia core, in `plugins/BreweryX/addons/`.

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
