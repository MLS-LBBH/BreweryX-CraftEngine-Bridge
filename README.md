# BreweryX CraftEngine Bridge

[English](#english) · [简体中文](#简体中文)

## English

A small BreweryX add-on that lets BreweryX recipes use **custom CraftEngine items** and **specific players' heads** as ingredients, and select poison potions by their **real potion data**, not their display names. Since v1.1.0, one ingredient entry can also accept several item qualities or variants. Since v1.3.0, it includes an optional cauldron clock that can start at one minute and show the seconds within the current BreweryX cooking minute. Since v1.4.0, it can also display barrel age in half-year steps. Since v1.5.0, a brewing stand with gunpowder in its ingredient slot can unseal finished bottles. Since v1.6.0, drinking a configured BreweryX brew can grant a timed, single-use one-hit-kill. Since v1.6.3, gunpowder unsealing sends no automatic player chat messages; since v1.6.4, a successful unseal leaves the entire triggering gunpowder stack unchanged in the brewing stand's ingredient slot, with nothing consumed, returned to the player, or dropped. Since v1.6.5, it also provides a Folia-compatible Q.E.D. reward helper that gives a one-time certificate and the `[解出者]` team prefix, with status and reset commands. Since v1.6.6, it adds the Q.E.D. defensive skill `/brewery qedguard <player> <seconds>` and the Q.E.D. recipe uses effective buff-level caps. Since v1.6.7, an active Q.E.D. guard refreshes a live gold action-bar countdown once per second while it remains active. Since v1.6.8, the bridge also matches real strength potions and offers an opt-in event/easter-egg brew effect that adds a capped mace-smash bonus to ordinary melee hits. Since v1.6.9, an active event-buff window refreshes a live action-bar countdown once per second (golden #ffc857 since v1.7.1), its window can be configured per quality tier (60/120/180 seconds for low/normal/high) with a 180-second maximum, and high falls (3+ blocks) layer the vanilla Wind Burst impact sound over the normal heavy mace smash. Since v1.7.0, an optional configuration can also apply fixed native potion effects by BreweryX quality tier, including finite or infinite-duration effects.

> Community project. Not affiliated with or endorsed by BreweryX, Paper, Folia, CraftEngine, or any other project mentioned here. This repository contains the bridge add-on's source code only; it does not bundle or redistribute those projects or any server configuration.

## Features

| Matcher | Purpose |
| --- | --- |
| `craftengine:<item-id>` | Reads the item's `craftengine:id` from its `minecraft:custom_data` component and matches the ID exactly, independently of its display name or vanilla material. |
| `craftengine:<id1>\|<id2>\|...` | Accepts any one of the explicitly listed CraftEngine IDs in a single ingredient entry (v1.1.0+). |
| `mcpotion:poison`, `mcpotion:strength`, and variants | Matches poison or strength potions by their real effect, base potion type, and bottle form, independently of the display name. |
| `playerhead:<player-name-or-uuid>` | Matches a real `PLAYER_HEAD` by the owner saved in its player profile. Names are case-insensitive; UUIDs are supported, and a `\|` list accepts any listed owner (v1.2.0+). |

- No implicit wildcards. Unlisted IDs, seeds, ordinary items, and unrelated items merely renamed to the same text do not match.
- No network requests or telemetry. The generated configuration files are `clock.yml` for the cauldron clock, `aging.yml` for the half-year aging display, `unseal.yml` for gunpowder unsealing, `onehitkill.yml` for the optional one-hit-kill feature, and `macesmash.yml` for the optional event/easter-egg hit effect. The Q.E.D. guard and reward helper need no configuration files. The clock never changes BreweryX's cooking state, and the aging display changes only the item's rendered Lore, never its real age, effects, or brewing times. Gunpowder unsealing restores a sealed bottle when BreweryX's own brewing-stand tick would otherwise ignore it.
- No server addresses, accounts, secrets, or world data are included.

## Compatibility

- **Tested locally:** BreweryX 3.7.1, Java 25, Folia 26.3 (build 31), CraftEngine 26.12.1, KaleidoscopeCookery 26.12.25, and Farmersdelight-Plugin-Pro 1.2.12 with its CraftEngine content pack. Standard **v1.7.2** loaded on this stack. `/brewery bridgecheck` reported **114 passed, 0 failed**. The ten event-buff checks cover 1–180-second clamping, cooldown defaults and bounds, capped damage bonuses, expiry/cooldown boundaries including countdown rounding, quality-tier duration selection with missing-tier and clamp handling, the shared #ffc857 color, the high-fall Wind Burst threshold and volume/pitch constants, and empty state; five strength-matcher checks cover real Strength II, renamed lookalikes, the exact strong variant, a splash LONG potion, and custom strength data. Earlier checks include the Q.E.D. countdown, guard and reward logic. These deterministic checks do not simulate a real drink, action-bar rendering, or hit sound. The v1.6.8 live run documented 30-second windows, bonus damage from 6.00 to 12.24, at least 2 seconds between effective hits, and no bonus after expiry; the v1.6.9 server started successfully with the updated 180-second live window and one configured event recipe. The PVP-disabled sound-only branch remains code-reviewed and covered by pure boundary logic, not live-tested in a two-player fight. Five additional checks now cover fixed-tier potion-effect parsing (including infinite duration) and tier boundaries. Historical live-unseal and Q.E.D. checks remain in the changelog.
- **Folia 26.3:** use `BreweryX-CraftEngine-Bridge-1.7.2-folia26.3.jar`.
- **Folia 26.2:** use `BreweryX-CraftEngine-Bridge-1.6.4-folia26.2.jar`, compiled separately from the same source with `-JavaRelease 21` (class major 65). Version 1.1.0 had previously been runtime-tested on an isolated Folia 26.2 (build 7) server. The v1.6.4 companion build is compile-validated only; run `/brewery bridgecheck` after installing and test your actual recipes, unsealing, and one-hit-kill behavior before relying on it in production. The v1.6.5 through v1.7.2 changes are distributed for Folia 26.3 only; the latest 26.2 companion remains v1.6.4.
- **Potato edition:** a dedicated build is compiled for the Potato server's custom BreweryX core that already implements one-hit-kill natively. It is supplied only to the Potato server and is not published as a GitHub Release asset. See [Potato edition](#potato-edition-hard-locked-one-hit-kill) below; the v1.6.7 Potato build remains the latest private Potato-edition build and has not been runtime-tested; no v1.6.9 Potato build was produced or published.
- As of 2026-12-27, PaperMC lists Folia 26.2 as `UNSUPPORTED` (last build 26.2-7, 2026-08-25). The companion JAR is provided for existing servers; new deployments should prefer supported Folia 26.3.
- Other BreweryX, Paper, Folia, Minecraft, or CraftEngine versions have not been tested. Recompile against the exact BreweryX and server API versions you use, then test on a staging server.
- The package name remains `local.folia.bridge` for upgrade continuity. It does not refer to a local server path or deployment.

## Installation

1. Stop the server and back up `plugins/BreweryX/` and your world data.
2. Choose one JAR for your server core: `BreweryX-CraftEngine-Bridge-1.7.2-folia26.3.jar` for Folia 26.3, or `BreweryX-CraftEngine-Bridge-1.6.4-folia26.2.jar` for Folia 26.2 (the latest 26.2 companion; no v1.6.5 through v1.7.2 26.2 build is included). Both names include the exact target core version. Place it in `plugins/BreweryX/addons/` (create that directory if needed).
3. Fully restart the server. Confirm the log contains `BreweryX-CraftEngine-Bridge` and `Ingredient matchers ready`.
4. Keep only one bridge JAR installed. Remove older versions and never install both core-specific builds together. Do not overwrite BreweryX's main JAR with the add-on.

### Modrinth JAR note

The Modrinth distribution JAR contains a **comment-only `plugin.yml` at its archive root**. Modrinth's project validator requires a Bukkit/Paper plugin descriptor to list a server plugin, but a BreweryX add-on is not a standalone Bukkit plugin: this file declares no `main`, `name`, or `version` and is not a runnable plugin entry point. Keep installing the JAR in `plugins/BreweryX/addons/`; do not move it to `plugins/` and expect Bukkit to load it as a normal plugin. The add-on code, recipes, and BreweryX loading behaviour are unchanged.

### Potato edition (hard-locked one-hit-kill)

The Potato core's `BreweryX 3.7.1-potato.x` already implements the 老吴酒 one-hit-kill natively. The Potato edition lets that core keep its native feature while the bridge supplies only its other features. It is a separate build of the same add-on, supplied privately to the Potato server as `BreweryX-CraftEngine-Bridge-1.6.7-folia26.3-potato.jar`; it is not attached to release `v1.6.7` or otherwise offered for public download. Do not use this edition on an ordinary server that relies on the bridge's one-hit-kill.

- **Installation:** stop the server, remove the standard bridge JAR from `plugins/BreweryX/addons/`, and place only the Potato JAR there. The standard and Potato builds must not be installed together. No BreweryX core file, recipe, or world data needs to be edited.
- **Fixed configuration:** the build embeds a Potato-specific template, so a newly generated `plugins/BreweryX/addons/BridgeAddon/onehitkill.yml` contains `enabled: false`. This is not just a documentation change: this JAR never enables the bridge's automatic grants or hit handling. It does not register the bridge's one-hit-kill listener; the `recipes` section is ignored, and no grant durations are loaded.
- **Reload and old-config protection:** if an existing `onehitkill.yml` says `enabled: true`, startup or `/brewery reload` forces it back to `enabled: false` and rewrites the file. Even if rewriting fails (for example, the file is read-only), the in-memory feature remains locked off. Editing the file back to `true` cannot enable it.
- **Manual command blocked:** `/brewery onehitkill <player> <seconds>` is refused for players, OP, and console with a message pointing to BreweryX's native implementation.
- **Diagnostics:** `/brewery bridgecheck` reports the locked configuration and has one additional Potato check. With the sample recipes loaded, a v1.6.7 Potato build is expected to report **95 passed, 0 failed**: the 94 standard checks plus the lock check. The v1.6.7 Potato build is compile-validated only.
- **Unchanged features and responsibility:** ingredient matching, the cauldron clock, half-year aging display, gunpowder unsealing, and the BreweryX core's own one-hit-kill remain available. The bridge neither calls nor alters the core's native implementation.
- **Validation scope:** the v1.6.7 Potato JAR was compiled only and was not runtime-tested on the actual modified `3.7.1-potato.x` core, a Folia production server, or Paper. The v1.6.2 Potato JAR had loaded on an isolated Paper 26.3 server with public BreweryX 3.7.1 and passed its then-current checks; that does not validate the updated code. Please keep backups and do a short staging check with the actual Potato core before rollout.

To roll back, stop the server and remove the add-on JAR. If you also want to revert recipe changes, restore your backed-up `recipes.yml` and/or `cauldron.yml`, then restart and check the log.

## Cauldron clock

BreweryX 3.7.1 only displays a cauldron's clock after its cooking state is greater than one minute. That threshold is hard-coded in BreweryX, with no configuration option or event that the bridge could use to change it. Since v1.3.0, the add-on supplies an optional replacement clock message; it does not modify BreweryX's JAR, language files, recipes, or cooking timers. The normal permission (`brewery.cauldron.time`) still applies.

On first enable, the add-on generates `plugins/BreweryX/addons/BridgeAddon/clock.yml`. The defaults are:

```yaml
enabled: true
start-at-one-minute: true
show-seconds: true
waiting-message: '&e这口锅才刚刚烧开。'
minutes-message: '&e这口锅已经炖了 &6%minutes% &e分钟了。'
seconds-message: '&e这口锅已经炖了 &6%minutes% &e分 &6%seconds% &e秒。'
```

| Option | Effect |
| --- | --- |
| `enabled` | `true` uses the add-on clock. `false`, or deleting the add-on, restores BreweryX's original clock behaviour. |
| `start-at-one-minute` | `true` shows the clock as soon as BreweryX credits **1 whole minute**. `false` uses BreweryX's original threshold: the waiting message below 2 minutes, then whole-minute messages from 2 minutes. |
| `show-seconds` | `true` uses `seconds-message`, showing whole minutes plus seconds within the current minute. `false` uses `minutes-message`; `%seconds%` is then not used. |
| `waiting-message` | Message while the real BreweryX state is below the selected starting threshold. |
| `minutes-message` | Template for whole-minute mode (`show-seconds: false`). |
| `seconds-message` | Template for minute-and-second mode (`show-seconds: true`). |

Placeholders apply to the two display messages:

- `%minutes%` is BreweryX's actual credited whole-minute state. It is not a separate wall-clock timer.
- `%seconds%` is `00`–`59`, the observed elapsed seconds within the current BreweryX cooking minute. It resets to `00` when BreweryX credits the next minute or lowers the state after an ingredient is added.
- `%total_seconds%` is `minutes * 60 + seconds` (using the clamped seconds shown above).
- Legacy `&` colour codes work in all three messages. An empty result sends no message. Messages are per-player text; edit the templates to change the language or wording.

How the seconds are measured:

- While the add-on is active, it begins tracking when BreweryX accepts the first ingredient into an empty, loaded cauldron. It observes that cauldron in its owning region every 5 ticks and refreshes when the clock is right-clicked.
- BreweryX's real state is authoritative for whole minutes. The add-on never increments, resets, or saves that state. Its seconds counter advances only while the cauldron is heated, pauses when heating stops, and caps at `:59` so it never shows the next minute before BreweryX credits it.
- Right-clicking with a clock on a tracked cauldron is handled by the add-on and does not run BreweryX's original clock message a second time. Other interactions, including cauldrons not tracked by this add-on, keep BreweryX's original behaviour.
- Tracking starts for freshly started cauldrons after the add-on is enabled. Cauldrons already cooking before the add-on starts, or restored after a full restart, use BreweryX's original clock until their next fresh batch. `/brewery reload` reloads `clock.yml` without discarding active tracking sessions.


## Half-year aging display

BreweryX normally renders barrel age in whole years after its first threshold. Since v1.4.0, the bridge can add the half-year values in between. This is **display-only**: it does not make BreweryX age faster or change the stored age or quality.

On first enable, the add-on generates `plugins/BreweryX/addons/BridgeAddon/aging.yml`:

```yaml
enabled: true
```

| Real BreweryX age | Displayed number |
| --- | --- |
| below 0.5 years | unchanged (not yet a half-year) |
| 0.50–0.99 years | `0.5` |
| 1.00–1.49 years | unchanged whole year (`1`) |
| 1.50–1.99 years | `1.5` |
| 2.00 years | unchanged whole year (`2`) |
| 200.99 years | `200.5` |
| 201.00 years and above | unchanged BreweryX display |

Only the age line in the potion's Lore is rewritten. For coloured barrel Lore it keeps BreweryX's quality colour and star suffix; if BreweryX changes the Lore back to its plain inventory form after certain inventory actions, the add-on restores the fractional age line. With `enabled: false`, or after removing the JAR, BreweryX's original display is used again. `/brewery reload` reloads `aging.yml` as well as `clock.yml`. Existing bottles are not batch-rewritten during startup; a new BreweryX age update (or a handled inventory transition) applies the new rendering.

## Gunpowder unsealing

Since v1.5.0, the bridge can unseal finished BreweryX bottles without modifying BreweryX recipes or its sealing code:

**v1.6.2 live-state fix:** v1.6.0 and v1.6.1 edited the live inventory obtained from `CraftBrewingStand.getInventory()`, then called `stand.update()`. On Folia 26.3 that call writes the older snapshot back over the live brewing-stand state, undoing the unseal, while the old code still reported success and returned surplus gunpowder. This could leave a sealed bottle unchanged and duplicate gunpowder. v1.6.2 edits `getSnapshotInventory()` instead, calls `update()` once, and checks its boolean result. v1.6.4 neither edits, clears, nor removes the ingredient slot: a successful unseal leaves the submitted gunpowder stack exactly where it was and logs success only after that save succeeds. If saving fails, the message `messages.save-failed` is sent (or a built-in fallback is used) and the gunpowder, bottles, and brewing state remain unchanged. The v1.6.1 empty-slot/null guard is retained. Upgrade to v1.6.4 from any earlier version; if unsealing was enabled while testing an older build, check for duplicated gunpowder as with any failed-consumption bug.

1. Put one or more sealed bottles in the three bottle slots of a brewing stand and gunpowder in the ingredient slot.
2. BreweryX's normal next-tick check starts the operation. All eligible bottles restored in that pass (up to three) are processed together. In v1.6.4, a successful save leaves the complete gunpowder stack exactly as it was in the ingredient slot. It is not consumed, returned to the player's inventory, or dropped near the stand. Failed attempts also leave the gunpowder untouched. The ingredient may be placed by hand, shift-click, or a hopper.
3. The bottles become ordinary unsealed BreweryX bottles again and can be put back into a cauldron or distillery.

A newly sealed bottle carries an internal snapshot of its original BreweryX data. Restoring a full snapshot brings back its ingredients, recipe, quality, alcohol, distillation progress, age, and barrel wood. A bottle sealed **before v1.5.0** has no snapshot. With `allow-legacy-unseal: true` (the default), it is restored from the remaining potion data: recipe, quality, alcohol, and remaining distillation progress are kept; ingredients are not recreated; aging time resets to zero; and no barrel wood is assigned. Set it to `false` to reject those legacy bottles. No gunpowder is consumed or returned when an eligible bottle is restored; the triggering stack stays unchanged in the ingredient slot. Rejected legacy bottles remain sealed. This option cannot recover an old bottle's lost ingredients or age.

On first enable the add-on generates `plugins/BreweryX/addons/BridgeAddon/unseal.yml`:

```yaml
enabled: true
send-messages: false       # false: no automatic unseal messages to player chat
allow-legacy-unseal: true
```

After the snapshot update succeeds, the bridge leaves the submitted ingredient slot and its entire gunpowder stack untouched. It does not consume, clear, return, or drop the gunpowder, and the retained gunpowder does not start ordinary brewing. If no bottle can be restored or `stand.update()` fails, the gunpowder and bottles are left unchanged. `send-messages: false` suppresses automatic player chat messages for success, partial, legacy rejection, and save failure; operator commands and console logs are unaffected. The `consume-gunpowder` key has been removed from the template; configurations that still contain it are ignored, so all installs keep the whole stack in the stand on success. `/brewery reload` reloads these settings. With `enabled: false`, the add-on leaves the brewing stand to BreweryX's normal behaviour. Snapshots exist only after v1.5.0 has observed a seal operation; there is no command to edit them. Keep backups of bottles you cannot afford to lose.

## Timed single-use one-hit-kill

Since v1.6.0, drinking a configured BreweryX brew can grant a temporary single-use execution. This optional bridge feature uses public BreweryX and Paper/Folia APIs; it does not modify BreweryX's JAR, recipes, or another plugin's code.

On first enable, `plugins/BreweryX/addons/BridgeAddon/onehitkill.yml` is generated:

```yaml
enabled: true
recipes:
  laowu:
    low: 3
    normal: 4
    high: 5
```

- `recipes` keys are BreweryX recipe IDs from `recipes.yml`, not display names. Each recipe maps BreweryX's `low` (0–3), `normal` (4–7), and `high` (8–10) quality tiers to seconds. Set a tier to `0` to disable it. Nonzero values are clamped to 1–60 seconds. The default `laowu` entry reproduces the example behavior described for the Potato server; it is only a sample binding and does not add a recipe. Replace or remove it for your own drinks.
- `/brewery onehitkill <player> <seconds>` grants the state manually. Permission `bridge.onehitkill` defaults to OP, and the console is allowed.
- A new grant expires after the selected number of seconds. Drinking again never stacks charges: it only extends the existing expiry when the new expiry is later.
- Only the next eligible melee attack consumes the state. The check runs at `HIGHEST`, ignores already-cancelled attacks (so protection plugins get their normal say), and excludes self-attacks, dead or invulnerable entities, armor stands, NPCs, and creative/spectator players.
- On a valid hit, the bridge removes the grant first, cancels the ordinary melee damage, and applies `generic_kill` damage attributed to the attacker. This bypasses resistance, armor, shields, absorption, and totems while preserving the attacker's kill attribution. A critical particle burst and explosion sound play at the target.
- The grant is cleared on use, expiry, death, quit, addon shutdown, or reload. `/brewery reload` reloads `onehitkill.yml`. With `enabled: false`, automatic grants and the administrative grant command are both disabled.
- **Conflict warning:** some custom BreweryX cores (including the Potato server's native `onehitkill` implementation) implement this feature inside BreweryX itself. Do not enable both implementations for the same drink. On such a core, set `enabled: false` here or keep only the native implementation. The default `laowu` binding is intended for servers whose BreweryX does not provide that custom feature.
- Self-checks cover timer, boundary, clamping, quality-tier, and default configuration logic. They do not simulate a real player drinking or landing a hit. Test the actual recipe, permissions, and combat behavior on a staging server and keep backups before production use.

## Event / easter-egg brew hit effect

Since v1.6.8, the bridge can turn a configured drink into a short, opt-in **event/easter-egg combat buff**. This is a bridge feature, not a BreweryX core mechanic. The JAR contains no drinks or recipe IDs: a server opts in through its BreweryX recipe and `macesmash.yml`. Since v1.7.1, activation, the per-second live countdown, and the PVP-disabled feedback share the same #ffc857 bold action bar. The #ffc857 color is also used by the local compound5 drink message; that recipe text remains server configuration.

On first enable, `plugins/BreweryX/addons/BridgeAddon/macesmash.yml` is generated. The shipped template is disabled:

```yaml
enabled: false
cooldown-millis: 2000
base-bonus: 6.0
fall-bonus-per-block: 2.0
max-fall-bonus: 18.0
recipes: {}
```

The local event configuration enables `macesmash.yml` and binds the recipe ID `compound5` to three quality-tier windows: poor (quality 0–3) 60 seconds, good (4–7) 120 seconds, and excellent (8–10) 180 seconds. That is server configuration; it is not bundled in the JAR.

- `enabled` must be `true`. With `false`, automatic grants, both hit listeners, and `/brewery macesmash` are inactive.
- `recipes` maps BreweryX recipe IDs from `recipes.yml` (not display names) to either one window length in seconds or a `low` / `normal` / `high` map. A single value applies the same duration to every quality for compatibility with v1.7.0 and earlier. With a tier map, BreweryX quality 0–3 uses `low`, 4–7 uses `normal`, and 8–10 uses `high`; omit a tier or set it to 0 to disable that tier. Positive values are clamped to 1–180; zero, negative, or missing tiers grant no buff. A new window expires at its absolute deadline. Drinking again extends an existing expiry only when the new deadline is later; it never stacks charges and never resets an already-running attack cooldown. A valid strike spends the cooldown, not the rest of the buff window. One player-bound task refreshes the #ffc857 bold action bar once per second using the remaining wall-clock milliseconds rounded up; extending the expiry or renewing at another quality reuses the same task. State and its task clear on expiry, death, quit, reload, or addon shutdown.
- `cooldown-millis` applies per attacker across targets. Zero or a negative value restores the 2000 ms default; other values are clamped to 250–30000 ms.
- The bonus is `clamp(base-bonus + min(max-fall-bonus, fall-bonus-per-block × fall distance), 0, 40)`. Non-finite settings become zero and each numeric setting is clamped to 0–40 before use. With the defaults the maximum is 24 (6 base + 18 from fall distance), even before the final 40 cap.
- The buff affects an ordinary melee `ENTITY_ATTACK` by a player against a valid living entity. It is an approximation using public Bukkit damage events: it does not require holding a mace, is not vanilla mace code, and adds the bonus with `event.setDamage(original + bonus)` before normal armour, enchantments, resistance, absorption, and protection handling. The listener runs at `HIGH`, ignores already-cancelled events, and never calls `setHealth`, `generic_kill`, or bypasses another plugin's protection. Targets exclude the attacker, dead or invulnerable entities, armour stands, entities with the `NPC` metadata, and creative or spectator players. Other living mobs are not filtered by a whitelist, so choose where the event recipe is available accordingly.
- An accepted strike plays `ITEM_MACE_SMASH_GROUND_HEAVY` when fall distance is greater than 1.5 blocks, otherwise `ITEM_MACE_SMASH_GROUND`, plus a best-effort burst of 18 `CRIT` particles and one `GUST` particle. At a fall distance of 3 blocks or more, the normal-volume heavy smash is layered with the vanilla Wind Burst impact sound. The sound and particles never determine whether damage or the cooldown was applied.
- **PVP disabled:** when the attacker and victim are players, the victim is a valid target, and the victim's world has PVP off, a separate `LOWEST` observer never changes damage. If the attacker's buff is active and the cooldown is ready, it reserves the cooldown, plays the mace sound, sends the #ffc857 bold action bar `五号化合物 · PVP已关闭：仅播放重锤音效`, and logs that the hit was sound-only. It observes even a cancelled event because it is feedback only. Non-player targets are still eligible for the normal damage branch; this special branch concerns player-versus-player hits.
- `/brewery macesmash <player> <seconds>` grants or extends the window manually for an online player, with seconds clamped to 1–180. It accepts the console and requires permission `bridge.macesmash`. Tab completion suggests online players and 10, 30, 60, 120, or 180 seconds. While disabled, the command refuses.
- Activation plays a beacon sound and the #ffc857 bold action bar `五号化合物 · 重锤震荡已激活（剩余 N 秒）`; while active, one entity-bound task then refreshes the same text in the same #ffc857 bold style once per second with wall-clock-rounded seconds. An accepted strike at fall distance above 1.5 blocks plays `ITEM_MACE_SMASH_GROUND_HEAVY`; at 3 blocks or more it keeps the normal heavy smash (volume 1.0, pitch 1.0) and layers the vanilla Wind Burst impact sound ENTITY_WIND_CHARGE_WIND_BURST (BLOCKS channel, volume 4.0, pitch 1.0). Lower strikes use the normal mace ground impact. `/brewery reload` reloads `macesmash.yml` and clears all active windows, cooldowns, and countdown tasks. The self-checks validate pure timer, cap, countdown-rounding, and boundary logic; they do not simulate a real hit, client action-bar rendering, or sound. The PVP-disabled cosmetic branch has not been live-tested; validate permissions and combat behavior on staging with backups.

## Fixed-tier native potion effects

Since v1.7.0, the optional `tiered-effects.yml` inside `plugins/BreweryX/addons/BridgeAddon/` can apply exact native potion effects when a player drinks a configured recipe. It is a bridge-side opt-in feature separate from BreweryX's own `effects` list. The shipped template contains no recipe bindings; `recipes.<id>.low`, `.normal`, and `.high` map to BreweryX's `+` (quality 0–3), `++` (4–7), and `+++` (8–10) tiers.

Each value is a `TYPE/LEVEL/SECONDS` token, or `TYPE/LEVEL/infinite`; `minecraft:` is optional on the effect type. Levels are 1–255, finite durations are 1–86400 seconds, and infinite effects use the server API's real infinite-duration value. Invalid or unknown entries are logged and skipped without discarding other valid entries. The effect is applied directly to the drinking player with ambient particles, display particles, and visible icon; it does not run a server command. The bridge logs `Tiered potion effects: recipe=..., quality=..., tier=..., applied=n/m`. Reloads replace the binding table; shutdown clears applied map state and only affects future drinks.

BreweryX's built-in `servercommands` with vanilla `effect give` commands remain fully supported and are often simpler for a single recipe. Do not bind the same recipe in both places: that applies duplicate effects. The local `pink_fairy_miss` recipe uses three tiers of `effect give` commands and is intentionally unbound from `tiered-effects.yml`. `/brewery bridgecheck` includes deterministic parsing and boundary checks for the optional bridge feature; it does not replace an in-game drink test.

## Q.E.D. guardian skill

v1.6.6 added a defensive counterpart to LaoWu's one-hit-kill, granted from recipe `servercommands` with `/brewery qedguard <player> <seconds>` (alias `breweryx qedguard ...`). It needs no configuration file. Since v1.6.7, an active guard refreshes its gold action-bar countdown every second. The Q.E.D. recipe shipped on the local server calls it at three tiers: `+` grants 5 seconds, `++` grants 10 seconds, and `+++` grants 30 seconds. These are values from that recipe; the built-in fallback defaults used when a recipe omits a duration remain 3, 6, and 10 seconds.

- The duration is clamped to 1–60 seconds and the command accepts the console, so BreweryX can invoke it. Permission node: `bridge.qedguard`. Tab completion suggests online players and 3, 6, 10, or 60 seconds.
- While active, the first otherwise-lethal ordinary damage is cancelled, fire ticks are cleared, and health is restored to the player's current `MAX_HEALTH` attribute value. Void, world-border, and direct `KILL` damage are not intercepted by the damage listener. The guard is consumed once and removed atomically before healing.
- Drinking again during an existing window only keeps the later expiry; it never stacks extra charges or shortens an existing longer window. State is cleared on use, expiry, death, quit, addon shutdown, or `/brewery reload`.
- While the guard is active, a player-bound scheduler refreshes the gold action bar once per second: `证毕 · 不灭论证已就绪（剩余 N 秒）`. `N` is rounded up from the real remaining milliseconds, so the final displayed second lasts until actual expiry and the next refresh after expiry stops the task. Re-granting updates the same expiry and countdown task, so it never stacks or speeds up the displayed countdown. A beacon-activate sound plays on grant. On a successful trigger, totem particles, end rods, totem and beacon sounds, and the action bar `证毕 · 此身即证明` play as best-effort feedback; the damage cancellation and heal are applied independently of those cosmetics.
- **Interaction with LaoWu's one-hit-kill:** the bridge's own standard finisher normally applies `generic_kill`, which bypasses resistance and totems. Before doing so it checks the victim's active Q.E.D. guard. If present, the attacker's charge and the defender's guard are both consumed: the defender survives at full health and the attacker sees `必杀被「证毕 · 不灭论证」抵消了`. This hook covers only the bridge's own one-hit-kill implementation, not a custom core's native kill path.
- The countdown self-check covers rounding and expiry only; client rendering should still be confirmed visually. The grant/heal/trigger path needs an online player to exercise; the deterministic self-checks do not simulate a real lethal hit. Test on staging with backups before relying on it in production.

## Q.E.D. reward helper

v1.6.5 adds a helper for serving the Q.E.D. recipe reward from its `servercommands`. It needs no extra configuration. Reward state is kept on the main scoreboard and in the player's persistent scoreboard tags.

- A recipe can call `/brewery qedreward <player>` (alias `breweryx qedreward <player>`). The Q.E.D. recipe already contains `+++ breweryx qedreward %player_name%`, so only its `+++` tier (BreweryX quality 8–10) calls the helper. The `+` and `++` tiers do not grant this reward. Other recipes grant it only if they include the command in a `servercommands` line for that tier.
- On the first successful call, an online player joins the main-scoreboard team `solvers`, which has gold colour and the bold gold prefix `[解出者] `. The player receives the persistent tag `qed_solver` and one gold, bold, glinting paper certificate named `Q.E.D.`, with the italic purple lore `答案不是终点，提问才是。`. If the inventory is full, the certificate drops naturally at the player's location.
- Later calls still ensure the team colour, prefix, and membership, but never issue another certificate. A player who already has the `qed_solver` tag is not rewarded again even if their team membership was removed. On the first grant, membership of a different main-scoreboard team is replaced by `solvers`. A dropped or lost certificate is not replaced.
- `/brewery qedreward status <player>` reports the current team, whether the persistent tag is present, and how many matching certificates are in the online player's inventory. `/brewery qedreward reset <player>` removes `solvers` membership, removes `qed_solver`, and deletes matching certificates from the inventory. The command is registered as `qedreward` with permission node `bridge.qedreward` and accepts the console, so a BreweryX recipe command can invoke it.
- **Folia compatibility:** Folia rejects `Scoreboard.registerNewTeam(...)`. The bridge creates the `solvers` team through the server scoreboard's `addPlayerTeam` method and then configures it through the ordinary Bukkit `Team` API. If creation fails, the failure is logged and no partial reward is issued. Only the standard Folia 26.3 build was produced and tested for v1.6.5.

## Using CraftEngine items

CraftEngine stores the ID in the root of `minecraft:custom_data`, for example `craftengine:id: "farmersdelight:tomato"`. The underlying vanilla item may be paper, cooked beef, apple, or another material; the bridge does not match on that material or on the display name.

### One ID

```yaml
ingredients:
- craftengine:farmersdelight:tomato/3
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
- **Only the first ID takes the `craftengine:` prefix.** BreweryX removes that one prefix before passing the value to this add-on, so the later alternatives are raw CraftEngine IDs. For example, either tomato in a recipe needing three is `craftengine:farmersdelight:tomato|kaleidoscopecookery:tomato/3`, **not** `craftengine:farmersdelight:tomato|craftengine:kaleidoscopecookery:tomato/3`. A repeated prefix makes that alternative unusable, and v1.2.1 reports it as a configuration warning in `/brewery bridgecheck`. Do not add a vanilla ingredient such as `paper` as a workaround: it matches by base material and accepts ordinary paper too.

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

## Specific player heads as ingredients

Since v1.2.0, `playerhead:` matches a genuine player head by the owner stored in its skull profile. This is a separate matcher from BreweryX's built-in `PLAYER_HEAD` material; existing `PLAYER_HEAD` lines keep their original behaviour.

Normal brewing (`recipes.yml`), requiring one head owned by `MLS_LBBH`:

```yaml
    ingredients:
    - playerhead:MLS_LBBH/1
```

The `/1` is the ingredient amount. Cauldron recipes (`cauldron.yml`) omit the amount, just like other BreweryX ingredients:

```yaml
    ingredients:
    - playerhead:MLS_LBBH
```

You can use a player's UUID instead of the name, or list several acceptable owners in one `|`-separated entry. Quote the whole value and do not put spaces around `|`:

```yaml
    ingredients:
    - playerhead:5b601f2b-873c-47af-94a9-9447f9cb2c8d/1
    - 'playerhead:Alice|Bob/1'
```

For cauldron brewing, omit `/1` in the same way as above. A mixed list of names and UUIDs is also allowed.

- The item must be a real `PLAYER_HEAD` with a skull owner profile (or legacy owning-player data). A renamed item, a renamed head owned by somebody else, an ownerless generic player head, and a zombie/skeleton head do not match.
- Player names are compared case-insensitively against the owner name saved in the head's profile. UUIDs are compared as actual owner UUIDs.
- For a name entry, use the name recorded in the head profile. UUID matching is the stable option if a player may rename their account.
- Display name, lore, custom model data, and who is currently holding the head are ignored.
- A `|` list accepts any listed owner name or UUID. There is no prefix/wildcard syntax and no ownership inheritance.
- `playerhead:` is provided by this add-on; BreweryX does not define it on its own. The generic BreweryX `PLAYER_HEAD` matcher is not changed or disabled.

## Administrator diagnostics

A player with `brewery.admin` or the server console can run:

```text
/brewery bridgecheck
/brewery bridgecheck <recipe-id>
```

- Without an argument, this tests the built-in matcher samples and also reports whether the development sample recipes `douzhi` and `vegetable_juice` are loaded. The sample juice expects Farmer's Delight cabbage and a tomato entry that accepts Farmer's Delight tomato, optionally with KaleidoscopeCookery tomato in the same `|` list. Those recipe IDs and sample ingredients are **not installation requirements**; missing or differently configured sample recipes do not mean the matcher is broken. Focus on the independent behavior checks or your own recipes. When the sample recipes are present, the default self-test currently has 105 checks: five strength-potion matcher checks, six event-buff checks, six Q.E.D. guard checks, and the earlier matcher, aging, unsealing, one-hit-kill, classification, and gunpowder-retention checks. The new checks validate pure boundaries, limits, and quality tiers; they do not simulate a player drinking or attacking. It accepts a multi-ID sample rather than requiring one exact ID, and warns about a repeated `craftengine:` prefix after `|`.
- `/brewery bridgecheck live-unseal` runs the optional **real-state** gunpowder-unsealing probe. It briefly places a brewing stand ten blocks below the world's maximum height at the default world's spawn coordinates, fills it with a sealed sample bottle and a three-item gunpowder stack, triggers the bridge through BreweryX's live recipe path, then reads the actual block state back. It checks the bottle, recipe/quality restoration, snapshot removal, that the ingredient slot still holds the entire three-item GUNPOWDER stack in place, reset brew time, and that no gunpowder was consumed, returned, or dropped. The cleanup block is removed and new nearby drops are removed even on failure; the log ends with `live unseal probe cleanup: block=..., nearbyItems=...`. This is a temporary-world write: use it on a staging server or a quiet production moment. It requires the sample `vegetable_juice` recipe. The default 114-check total does not include this optional probe.
- Since v1.1.1, the check records whether raw custom-data access is available and builds its CraftEngine samples in the real root `minecraft:custom_data` shape. It also verifies that those samples have no nested Bukkit PDC value, that renamed items with the right ID still match, that lookalikes do not match, that legacy nested PDC samples remain readable, and that the renamed-apple fallback still works. Since v1.1.2 it additionally checks real-shape Farmer's Delight tomato and cabbage and builds the legacy KaleidoscopeCookery matcher separately for its compatibility regression.
- With a recipe ID, if the loaded normal or cauldron recipe contains a `playerhead:` ingredient, it prints the parsed owner tokens and verifies that a constructed head for each listed name/UUID is accepted and an unrelated head is rejected. This validates how BreweryX loaded your actual ingredient entry. The recipe must be enabled and loaded first.
- If that recipe has no `playerhead:` ingredient, the command keeps the earlier dragon-fruit diagnostic: it checks the loaded normal/cauldron matcher against the sample ID group (normal, gold-star, and silver-star accepted, seeds rejected). That is tied to the sample group and does not replace testing your own items.
- The command only diagnoses; it does not edit recipes or give items.

## Build from source

You need the JDK, server API (Folia or Paper), and BreweryX JAR matching the target server. Third-party binaries are not bundled. The build script currently targets v1.7.2 and does not download dependencies or install into the server.

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 `
  -ServerDir "D:\path\to\server" `
  -JdkHome "C:\path\to\jdk-25" `
  -FoliaVersion "26.3" `
  -AnnotationsJar "C:\path\to\annotations-26.0.2.jar" `
  -JavaRelease 25
```

- `ServerDir` is the server root. The script finds `plugins/BreweryX-*.jar`, then `paper-api` or `folia-api` and the other dependencies under `libraries/`.
- `JdkHome` is the JDK root; `javac` and `jar` come from its `bin/` directory. Adjust `JavaRelease` for older APIs.
- `FoliaVersion` is required and is written into the artifact name. Use `26.3` with a Folia 26.3 API and `26.2` with a Folia 26.2 API; choose the value that matches the `ServerDir` you compile against.
- `AnnotationsJar` supplies compile-time `org.jetbrains:annotations` (for example 26.0.2 from Maven Central). It is optional if an `annotations-*.jar` already exists under the server's `libraries/`.
- Output is `dist/BreweryX-CraftEngine-Bridge-1.7.2-folia<FoliaVersion>.jar`, for example `dist/BreweryX-CraftEngine-Bridge-1.7.2-folia26.3.jar`. Hash values can differ between rebuilds because of archive timestamps. For the Folia 26.2 companion build, use the JDK 25 compiler but pass `-JavaRelease 21` so the classes target Java 21, and pass `-FoliaVersion "26.2"`. Do not install different-core builds together.
- Add `-PotatoEdition` for the Potato server's core. This writes the `edition=potato` build marker and bundled locked `onehitkill.yml`, and names the output `dist/BreweryX-CraftEngine-Bridge-1.7.2-folia<FoliaVersion>-potato.jar`. The Potato edition is built for Folia 26.3 and is supplied only to the Potato server; it is not attached to a public GitHub Release. This edition is not interchangeable with the standard JAR. No Potato build was produced or published for v1.6.9 through v1.7.2; the latest private build supplied to that server remains v1.6.7.
- The project intentionally uses a small PowerShell build script rather than a Gradle wrapper or automatic release workflow.

## Project layout

```text
src/main/java/local/folia/bridge/
  BridgeAddon.java              Registers matchers, commands, and lifecycle
  BridgeBuildProfile.java       Reads the build-time standard/Potato edition marker
  CraftEngineItemIds.java       Raw custom_data reader, PDC fallback, test sample helper
  CraftEnginePluginItem.java    Single ID, OR list, legacy tomato fallback
  PotionEffectPluginItem.java   Real potion data matching
  PlayerHeadPluginItem.java     Specific player-owned PLAYER_HEAD matching
  BridgeCheckCommand.java       /brewery bridgecheck diagnostic
  CauldronClock.java            Optional configurable cauldron clock display
  AgingDisplay.java             Optional half-year barrel-aging Lore display
  GunpowderUnsealing.java       Gunpowder-triggered bottle unsealing and snapshots
  OneHitKillManager.java        Timed, single-use execution state and hit handling
  OneHitKillCommand.java        Administrative grant command and tab completion
  QedGuardManager.java          Timed defensive guard, live countdown and LaoWu interaction
  QedGuardCommand.java          /brewery qedguard argument handling and tab completion
  QedRewardCommand.java         One-time Q.E.D. team/tag/certificate reward helper
  MaceSmashManager.java         Opt-in event-buff window, capped smash bonus and safe feedback
  MaceSmashCommand.java         Administrative /brewery macesmash grant command
src/main/resources/
  clock.yml                     Default clock settings copied into new installations
  aging.yml                     Default half-year aging display settings
  unseal.yml                    Default gunpowder-unsealing settings
  onehitkill.yml               Default one-hit-kill recipe bindings and timings
  macesmash.yml                Default opt-in event/easter-egg hit-effect settings
src/potato/resources/
  onehitkill.yml               Locked enabled:false template embedded only in Potato builds
build.ps1                       Compiles against installed server dependencies
CHANGELOG.md
LICENSE
SECURITY.md
```

## License and notices

Project code is licensed under the [MIT License](LICENSE). BreweryX, Paper, Folia, CraftEngine, KaleidoscopeCookery, and other names belong to their respective owners and are not distributed in this repository. Check the licenses and rules of your server, plugins, and resource packs before use.

---

## 简体中文

这是一个轻量的 BreweryX 扩展，让 BreweryX 配方可以把**自定义 CraftEngine 物品**和**具体玩家的头颅**用作原料，并按**真实药水数据**而不是显示名称来选择剧毒药水。自 v1.1.0 起，同一条原料还可以接受多种品质或变种物品。自 v1.3.0 起，扩展还提供可选的炼药锅时钟，可以从 1 分钟起显示，并可显示当前这一分钟内的秒数。自 v1.4.0 起，扩展还可以按半年为单位显示木桶陈酿年龄。自 v1.5.0 起，可以在酿造台的材料槽放火药取消已密封酒瓶的密封。自 v1.6.0 起，喝下配置的 BreweryX 酒后还可以获得限时、单次生效的一击必杀状态。自 v1.6.3 起，火药解封不向玩家聊天框发送自动结果消息；自 v1.6.4 起，成功解封后触发解封的整组火药原样留在酿造台材料槽，不消耗、不退回背包，也不掉落。自 v1.6.5 起，扩展还提供兼容 Folia 的 Q.E.D. 奖励辅助，可发放一次性纪念纸和 `[解出者]` 队伍前缀，并提供状态查询与重置命令。自 v1.6.6 起，新增 Q.E.D. 的防御技能 `/brewery qedguard <玩家> <秒数>`，并让 Q.E.D. 配方只使用真正有效的增益等级。自 v1.6.7 起，Q.E.D. 守护生效期间每秒刷新一次金色动作栏倒计时，并显示剩余秒数。自 v1.6.8 起，扩展还可以按真实药水数据匹配力量药水，并提供可选的活动/彩蛋酒效果，让普通近战附带封顶的重锤震荡附加伤害。自 v1.6.9 起，活动酒窗口生效期间每秒刷新一次动作栏倒计时（自 v1.7.1 起统一为 #ffc857），配置时长上限提高到 180 秒，高处下落命中还会叠加原版风爆附魔的爆炸音效。自 v1.7.0 起，还可通过可选配置按品质档位精确施加原生药水效果，并支持有限时长或无限时长。

> 社区项目，与 BreweryX、Paper、Folia、CraftEngine 或其他提及的项目没有隶属或官方认可关系。本仓库只包含桥接扩展的源代码，不打包或再分发这些项目，也不包含任何服务器配置。

### 功能

| 匹配器 | 用途 |
| --- | --- |
| `craftengine:<物品ID>` | 从物品的 `minecraft:custom_data` 组件读取 `craftengine:id`，按 ID 精确匹配，不依赖显示名称或原版底材。 |
| `craftengine:<id1>\|<id2>\|...` | 在一条原料中接受列出的任意一个 CraftEngine ID（v1.1.0+）。 |
| `mcpotion:poison`、`mcpotion:strength` 及变体 | 根据真实药水效果、基础药水类型和瓶型匹配剧毒或力量药水，不依赖显示名称。 |
| `playerhead:<玩家名或UUID>` | 根据玩家头颅档案中保存的所有者匹配真实的 `PLAYER_HEAD`。玩家名不区分大小写，支持 UUID；用 `\|` 列表可在同一项接受多个所有者（v1.2.0+）。 |

- 没有隐式通配符。未列出的 ID、种子、普通物品以及仅仅改成相同名字的其他物品都不会匹配。
- 不发起网络请求、不收集遥测。生成的配置文件是时钟的 `clock.yml`、陈酿显示的 `aging.yml`、解封的 `unseal.yml` 、可选的秒杀配置 `onehitkill.yml`，以及可选的活动/彩蛋命中特效配置 `macesmash.yml`。Q.E.D. 守护与奖励辅助不需要配置文件。时钟不修改 BreweryX 的烹饪状态；陈酿显示只修改物品的 Lore 外观，不修改实际陈酿年龄、效果或酿造耗时。火药解封负责把 BreweryX 原本会在酿造台中被忽略的密封酒瓶恢复为普通未密封酒瓶。
- 不包含服务器地址、账号、密钥或世界数据。

### 兼容性

- **本地实测环境：** BreweryX 3.7.1、Java 25、Folia 26.3（build 31）、CraftEngine 26.12.1、KaleidoscopeCookery 26.12.25，以及 Farmersdelight-Plugin-Pro 1.2.12 和配套 CraftEngine 内容包。普通版 **v1.7.2** 已在该环境加载；`/brewery bridgecheck` 为 **114 项通过、0 失败**。10 项活动酒检查覆盖 1–180 秒时长钳制、冷却默认值与边界、附加伤害封顶、到期/冷却边界与倒计时向上取整，以及分档时长边界、缺档关闭、#ffc857 统一颜色、3 格高落风爆音效阈值与音量/音高常量，以及空状态；5 项力量匹配检查覆盖真实力量 II、改名利诱、精确 strong 变体、喷溅 LONG 药水和 custom 力量数据。此前检查仍包含 Q.E.D. 倒计时、守护与奖励逻辑。这些确定性检查不模拟真实饮酒、客户端动作栏渲染或命中音效。v1.6.8 的实机记录仍保留在更新日志中：当时为 30 秒窗口，附加伤害 6.00 至 12.24，生效间隔至少 2 秒，到期后无附加伤害。v1.6.9 服务器已用更新后的 180 秒活动窗口正常启动并载入 1 个活动配方；v1.7.2 将普通版升级至新构建：活动酒首次提示、每秒倒计时与 PVP 关闭提示统一为 #ffc857 加粗动作栏，compound5 的技能窗口按 BreweryX 品质分档为劣 60 秒、良 120 秒、优 180 秒，饮用药水的 drinkmessage 也使用同一 #ffc857 配色。服务器已载入 1 个活动配方并通过 114 项自检；三档的实机饮用到期观感与高下落音效仍需由玩家在游戏内确认。PVP 关闭的纯音效分支仍只做了代码审查与纯逻辑覆盖，未进行双人实机战斗。 新增的 5 项固定档位药水效果检查覆盖有限/无限时长解析、等级换算、类型校验、非法条目拒绝与档位边界；v1.7.2 自检为 114 项通过、0 失败。
- **Folia 26.3：** 使用 `BreweryX-CraftEngine-Bridge-1.7.2-folia26.3.jar`。
- **Folia 26.2：** 使用 `BreweryX-CraftEngine-Bridge-1.6.4-folia26.2.jar`。它与 26.3 版由同一份源码分别编译，26.2 使用 `-JavaRelease 21`（class major 65）。此前 v1.1.0 已在独立 Folia 26.2（build 7）测试服实际运行验证；v1.6.4 的 26.2 伴随构建只做了编译验证，安装后请运行 `/brewery bridgecheck`，并在正式依赖前测试实际配方、解封和一击必杀。v1.6.5 至 v1.7.2 的改动目前只发布 Folia 26.3 普通版，26.2 伴随版仍为 v1.6.4。
- **土豆特供版：** 为土豆服已原生实现秒杀的定制 BreweryX 核心单独编译。该构建仅交付给土豆服使用，不随 GitHub Release 发布，也不作为公开下载附件。详见下方[土豆特供版](#土豆特供版固定关闭桥接秒杀)。最新的单独构建仍是 v1.6.7 土豆版，尚未在土豆定制核心上运行验证；v1.6.9 至 v1.7.2 都没有构建或发布土豆版。
- 截至 2026-12-27，PaperMC 将 Folia 26.2 标为 `UNSUPPORTED`（最后构建 26.2-7，2026-08-25）。26.2 构建只为已有服务器提供；新部署优先使用仍受支持的 Folia 26.3。
- 其他 BreweryX、Paper、Folia、Minecraft 或 CraftEngine 版本未测试。请针对你实际使用的 BreweryX 与服务器 API 重新编译，并先在测试服验证。
- 为保持升级连续性，Java 包名仍为 `local.folia.bridge`，它不代表本地服务器路径或部署位置。

### 安装

1. 停服，并备份 `plugins/BreweryX/` 和世界数据。
2. 按服务端核心只选一个 JAR：Folia 26.3 用 `BreweryX-CraftEngine-Bridge-1.7.2-folia26.3.jar`，Folia 26.2 用上一版 `BreweryX-CraftEngine-Bridge-1.6.4-folia26.2.jar`（v1.6.5 至 v1.7.2 暂无 26.2 构建）。放入 `plugins/BreweryX/addons/`（目录不存在则新建）。
3. 完整重启服务器。确认日志出现 `BreweryX-CraftEngine-Bridge` 和 `Ingredient matchers ready`。
4. 只保留一个桥接 JAR。移除旧版本，不要同时安装两个不同核心的构建，也不要用扩展覆盖 BreweryX 主 JAR。

### Modrinth 版本的 JAR 说明

Modrinth 分发版 JAR 的根目录包含一个**只有注释的 `plugin.yml`**。Modrinth 的项目校验器要求服务器插件带有 Bukkit/Paper 插件描述文件才能以插件项目发布，但 BreweryX 扩展本身不是独立的 Bukkit 插件：该文件没有声明 `main`、`name` 或 `version`，也不是可运行的插件入口。仍然要把 JAR 安装到 `plugins/BreweryX/addons/`；不要把它直接放进 `plugins/` 当作普通 Bukkit 插件。扩展代码、配方与 BreweryX 的加载行为没有变化。

### 土豆特供版（固定关闭桥接秒杀）

土豆服的定制核心 `BreweryX 3.7.1-potato.x` 已经原生实现了老吴酒的秒杀。土豆特供版让核心继续使用自己的原生功能，桥接只补充其他功能。它是同一份扩展源码的单独构建，文件名是 `BreweryX-CraftEngine-Bridge-1.6.7-folia26.3-potato.jar`，仅单独交付给土豆服使用，不包含在 `v1.6.7` 的 GitHub Release 附件中，也不提供公开下载。普通服务器如果需要桥接的秒杀功能，请不要安装这一版。

- **安装：** 停服，从 `plugins/BreweryX/addons/` 移除普通桥接 JAR，只放入土豆特供版。不要同时保留普通版和土豆版。不需要改动 BreweryX 核心文件、配方或世界数据。
- **固定配置：** 此构建内置了土豆专用模板，新生成的 `plugins/BreweryX/addons/BridgeAddon/onehitkill.yml` 为 `enabled: false`。这不只是改默认文件：此 JAR 从不启用桥接的自动秒杀授予或命中处决，也不会注册桥接的秒杀监听器；`recipes` 段会被忽略，不会加载任何授予时长。
- **重载和旧配置保护：** 如果旧有的 `onehitkill.yml` 写着 `enabled: true`，启动或执行 `/brewery reload` 都会把它强制改回 `false` 并写回文件。即使写回失败（例如文件只读），内存中的功能也始终锁定关闭。手动把文件改回 `true` 不会生效。
- **手动入口被拒绝：** 玩家、OP 和控制台执行 `/brewery onehitkill <玩家> <秒数>` 都会被拒绝，并提示使用 BreweryX 核心自带的原生实现。
- **诊断：** `/brewery bridgecheck` 会显示锁定状态，并多出一项土豆版检查。样例配方存在时，v1.6.7 土豆版预计为 **95 项通过、0 失败**（普通版 94 项加锁定检查）。v1.6.7 土豆版仅做了编译验证。
- **保留的功能与边界：** 原料匹配、炼药锅时钟、陈酿半年显示、火药解封以及 BreweryX 核心自己的秒杀功能都不受影响；桥接不会调用或改动核心的原生秒杀。
- **验证范围：** v1.6.7 土豆 JAR 仅做了编译验证，尚未在土豆实际的 `3.7.1-potato.x` 核心、Folia 正式端或 Paper 上运行。此前 v1.6.2 土豆构建曾在隔离的 Paper 26.3 与公开 BreweryX 3.7.1 上通过当时版本的自检，但这不能验证更新后的代码；固定关闭配置和拒绝手动授予的行为沿用此前已验证的 v1.6.1 构建。上线前请备份，并用实际土豆核心在测试服做一次短测。

回退时停服并移除扩展 JAR。如果也要还原配方修改，恢复备份的 `recipes.yml` 和/或 `cauldron.yml`，再启动并检查日志。

### 炼药锅时钟

BreweryX 3.7.1 只有在炼药锅的烹饪状态大于 1 分钟后才显示时钟。这个门槛写死在 BreweryX 里，没有可供桥接修改的配置项或事件。自 v1.3.0 起，扩展提供一个可选的时钟消息替换；它不修改 BreweryX 的 JAR、语言文件、配方或烹饪计时。仍沿用原来的权限（`brewery.cauldron.time`）。

首次启用时会生成 `plugins/BreweryX/addons/BridgeAddon/clock.yml`，默认内容为：

```yaml
enabled: true
start-at-one-minute: true
show-seconds: true
waiting-message: '&e这口锅才刚刚烧开。'
minutes-message: '&e这口锅已经炖了 &6%minutes% &e分钟了。'
seconds-message: '&e这口锅已经炖了 &6%minutes% &e分 &6%seconds% &e秒。'
```

| 选项 | 作用 |
| --- | --- |
| `enabled` | `true` 使用扩展时钟；改成 `false` 或移除扩展即恢复 BreweryX 原版时钟。 |
| `start-at-one-minute` | `true`：BreweryX 实际累计到 **1 整分钟**就开始显示；`false`：沿用原版门槛，低于 2 分钟显示等待消息，从 2 分钟起显示整分钟。 |
| `show-seconds` | `true` 使用 `seconds-message`，显示整分钟数及当前分钟已过去的秒数；`false` 使用 `minutes-message`，不显示秒。 |
| `waiting-message` | 实际状态尚未达到所选起始门槛时的消息。 |
| `minutes-message` | 整分钟模式（`show-seconds: false`）的模板。 |
| `seconds-message` | 分秒模式（`show-seconds: true`）的模板。 |

两条显示消息支持这些占位符：

- `%minutes%`：BreweryX 真实的整分钟烹饪状态，不是另起一个墙钟计时。
- `%seconds%`：`00`–`59`，当前这一分钟里已观察到的加热秒数。BreweryX 记入下一分钟，或因加料使状态回退时归零。
- `%total_seconds%`：`分钟数 × 60 + 当前显示的秒数`。
- 三条消息都支持传统 `&` 颜色代码；结果为空时不发送消息。消息发给点击时钟的玩家，可自行修改模板来改语言或措辞。

秒数的计算方式：

- 扩展启用后，在 BreweryX 接受空锅的第一份原料时开始跟踪这口已加载的锅；每 5 tick 在锅所属的 region 中观察一次，玩家右键时钟时也会即时刷新。
- 整分钟数以 BreweryX 的真实状态为准。扩展不会增加、重置或保存该状态。秒数只在锅受热时累加，停火后暂停，最多显示到 `:59`，不会在 BreweryX 尚未记入下一分钟时提前报分钟。
- 右键点击被跟踪的炼药锅时，扩展接管并取消本次原版时钟消息，避免重复；其他交互和未被跟踪的锅保持 BreweryX 原样。
- 只有扩展启用后新投料的锅建立跟踪。启用扩展前已经在煮的锅，或完整重启后从存档恢复的锅，在下一次新开一锅前仍使用 BreweryX 原版时钟。`/brewery reload` 会重新读取 `clock.yml`，并保留正在进行的跟踪会话。


### 陈酿半年显示

BreweryX 原本在达到显示门槛后按整年显示木桶陈酿年龄。自 v1.4.0 起，扩展可以补充中间的半年数值。这个功能**只改显示**：不会让木桶陈酿变快，也不修改真实年龄或品质。

首次启用时会生成 `plugins/BreweryX/addons/BridgeAddon/aging.yml`：

```yaml
enabled: true
```

| BreweryX 真实年龄 | 显示数字 |
| --- | --- |
| 不足 0.5 年 | 保持原样（尚未到首个半年） |
| 0.50–0.99 年 | `0.5` |
| 1.00–1.49 年 | 保持原版整年（`1`） |
| 1.50–1.99 年 | `1.5` |
| 2.00 年 | 保持原版整年（`2`） |
| 200.99 年 | `200.5` |
| 201.00 年及以上 | 保持 BreweryX 原版显示 |

扩展只改写药水 Lore 中的年龄行。对于带颜色的木桶 Lore，会保留 BreweryX 的品质颜色和星级后缀；如果 BreweryX 在某些背包操作后把 Lore 转回普通物品形式，扩展会恢复半年年龄行。把 `enabled` 设为 `false` 或移除 JAR 后会恢复 BreweryX 原版显示。`/brewery reload` 会同时重新读取 `aging.yml` 和 `clock.yml`。扩展启动时不会批量改写背包里已有的酒；下一次 BreweryX 年龄更新（或经过扩展处理的背包转移）会应用新的显示。

### 火药解封

自 v1.5.0 起，桥接可以在不改 BreweryX 配方、也不改 BreweryX 本体密封代码的情况下取消已密封酒瓶的密封：

**v1.6.2 真实方块状态修复：** v1.6.0、v1.6.1 修改的是 `CraftBrewingStand.getInventory()` 给出的活库存，随后又调用 `stand.update()`。在 Folia 26.3 上，该调用会用旧快照覆盖真正的酿造台状态，导致解封结果被回滚；旧代码却仍报告成功并退还未用完的火药，出现“显示解封成功但瓶子没变、火药还变多”的现象。v1.6.2 改为只修改 `getSnapshotInventory()`，调用一次 `update()` 并检查其布尔返回值；只有保存成功后才记录或提示成功。v1.6.4 不修改、不清空也不移除材料槽，成功解封后提交的火药原样留在原位；保存失败会发送 `messages.save-failed`（缺省时使用内置回退文案），火药、瓶子和酿造状态均保持原状。v1.6.1 的空槽／非药水物品防护仍保留。请尽快升级到 v1.6.4；若曾在旧版本启用解封时测试，请按刷物故障检查多出来的火药。

1. 把一瓶或多瓶已密封的酒放进酿造台下面的三个药水槽，把火药放进上方材料槽。
2. BreweryX 原有的下一 tick 检查会触发处理。同一轮里会一起恢复所有符合条件的瓶子（最多三瓶）。自 v1.6.4 起，快照保存成功后会保留材料槽里的整组原始火药，数量和位置都不变，不消耗、不退回玩家背包，也不掉落在酿造台旁；保存失败时同样不会改动火药。可以手动放、Shift 点击放，也可以用漏斗送入。
3. 这些酒会恢复为普通的未密封 BreweryX 酒，可以重新放回炼药锅或蒸馏器。

升级到 v1.5.0 之后新密封的酒瓶会在密封时保存一份原始 BreweryX 数据快照。完整恢复会找回原料、配方、品质、酒精度、蒸馏进度、陈酿年龄和木桶木材类型。**在 v1.5.0 之前就已经密封的旧酒瓶没有这份快照。** 默认 `allow-legacy-unseal: true` 时，只能从酒瓶还保留的数据做部分恢复：保留配方、品质、酒精度和剩余蒸馏进度；原料无法找回，陈酿时间会归零，木桶木材类型也会被清空。把这一项设为 `false` 会拒绝旧酒瓶。只要有可恢复的瓶子，触发解封的整组火药就原样留在酿造台，不消耗也不返还；被拒绝的旧瓶会保持密封。这个选项不能找回旧瓶已经丢失的原料或陈酿时间。

首次启用时会生成 `plugins/BreweryX/addons/BridgeAddon/unseal.yml`：

```yaml
enabled: true
send-messages: false       # false：不向玩家聊天框发送自动解封消息
allow-legacy-unseal: true
```

自 v1.6.4 起，成功保存快照后，扩展不改动提交材料槽，也不清空、不消耗、不退回、不掉落其中的整组原始火药；留在酿造台的火药不会触发普通酿造。没有任何可恢复的瓶子或保存失败时，火药和瓶子保持原状。`consume-gunpowder` 已从配置模板移除；旧配置里残留的该键会被忽略，所有安装统一采用整组原样保留。`send-messages: false` 会屏蔽成功、部分恢复、旧瓶被拒和保存失败等自动发给玩家的聊天消息；管理员主动执行的命令及控制台日志不受影响。`/brewery reload` 会重新读取这些设置。把 `enabled` 设为 `false` 后，扩展不再处理酿造台，交回 BreweryX 原本的行为。只有 v1.5.0 启用后观察到的密封操作才会产生快照，且没有编辑快照的命令。对无法承受丢失的旧酒请先备份。

### 限时单次一击必杀

自 v1.6.0 起，喝下配置的 BreweryX 酒可以获得一段限时的下一次近战处决状态。这是桥接提供的可选功能，使用 BreweryX 与 Paper/Folia 公开 API，不修改 BreweryX 主 JAR、配方或其他插件的代码。

首次启用时会生成 `plugins/BreweryX/addons/BridgeAddon/onehitkill.yml`：

```yaml
enabled: true
recipes:
  laowu:
    low: 3
    normal: 4
    high: 5
```

- `recipes` 下填写 `recipes.yml` 中的配方 ID，不是显示名称。`low`、`normal`、`high` 分别对应 BreweryX 的劣质（0–3）、普通（4–7）、极品（8–10）品质档，数值单位为秒；设为 `0` 关闭该档。非零值会被限制在 1–60 秒。默认 `laowu` 只是复刻土豆服玩法的样例绑定，并不会新增配方；请按自己的酒替换或删除。
- 管理员可用 `/brewery onehitkill <玩家> <秒数>` 手动授予。权限节点为 `bridge.onehitkill`，默认仅 OP 可用，控制台始终允许。
- 新授予的状态会在指定秒数后过期。重复饮用不会叠加次数，只会在新到期时间更晚时延长当前到期时间。
- 只消耗于下一次符合条件的近战攻击。检查优先级为 `HIGHEST` 并跳过已被取消的 `ENTITY_ATTACK`，因此保护插件仍会先拦截；攻击自己、已死亡或无敌实体、盔甲架、NPC、创造/旁观模式玩家均不生效也不消耗。
- 合法命中时先原子移除状态，再取消普通近战伤害，并以攻击者为伤害来源造成 `generic_kill` 伤害。该伤害可绕过抗性、护甲、盾牌、伤害吸收与不死图腾，同时保留攻击者击杀归属。命中位置还会播放 40 个暴击粒子和爆炸音效。
- 状态会在使用、过期、死亡、退出、扩展停用或重载时清除。`/brewery reload` 会重新读取 `onehitkill.yml`；`enabled: false` 时自动授予和管理员授予子指令均会拒绝。
- **冲突提示：** 土豆服定制版 BreweryX（`3.7.1-potato.x`）已把秒杀原生写进核心。不要对同一杯酒同时启用原生和桥接两套处理；在这类核心上请将本功能设为 `enabled: false` 或只保留原生实现。默认 `laowu` 样例仅用于 BreweryX 本身没有该定制功能的服务器。
- 自检仅验证计时、边界、数值限制、品质档位和默认配置，不模拟真人饮酒或攻击。请在测试服验证实际配方、权限和战斗表现并备份后再用于正式服。

### 活动 / 彩蛋酒命中特效

自 v1.6.8 起，桥接可以把一杯配置好的酒变成短时的、显式启用的**活动/彩蛋战斗状态**。它属于桥接扩展，不是 BreweryX 原版机制；JAR 不包含酒或配方 ID，需要由服务器自己的 BreweryX 配方和 `macesmash.yml` 显式接入。

首次启用时会生成 `plugins/BreweryX/addons/BridgeAddon/macesmash.yml`。出厂模板默认关闭：

```yaml
enabled: false
cooldown-millis: 2000
base-bonus: 6.0
fall-bonus-per-block: 2.0
max-fall-bonus: 18.0
recipes: {}
```

本服活动配置将 `enabled` 设为 `true`，并把配方 ID `compound5` 绑定到 180 秒（3 分钟）窗口。这是服务器配置，不打包在 JAR 内。

- `enabled` 必须为 `true`。设为 `false` 时，自动授予、两处命中监听和管理员 `/brewery macesmash` 命令都不可用。
- `recipes` 的键是 `recipes.yml` 里的 BreweryX 配方 ID，不是显示名称；值可以是单个秒数，也可以是 `low` / `normal` / `high` 三档映射。单个数值与 v1.7.0 及更早版本兼容，会统一应用到所有品质；映射模式下 BreweryX 品质 0–3 使用 `low`，4–7 使用 `normal`，8–10 使用 `high`，省略某档或设为 0 会关闭该档。正数限制在 1–180 秒，零、负数或缺少对应档位不会授予状态。每次授予有明确的到期时间，再次饮用只在新到期时间更晚时延长，不叠加次数，也不会重置已开始的攻击冷却。命中消耗的是冷却，不会用掉剩余的酒效窗口。每个生效玩家只有一条绑定自身实体调度器的倒计时任务，按真实剩余毫秒向上取整每秒刷新 #ffc857 加粗行动栏；首次激活、续期与 PVP 关闭提示均使用 #ffc857 加粗，续期或改饮另一档沿用同一任务。状态与任务在到期、死亡、退出、重载或扩展关闭时清除。
- `cooldown-millis` 是每名攻击者跨目标共享的冷却。设为 0 或负数恢复默认 2000 毫秒，其余数值限制在 250–30000 毫秒。
- 附加伤害公式为 `clamp(base-bonus + min(max-fall-bonus, fall-bonus-per-block × 下落距离), 0, 40)`。非有限数值按 0 处理，每一项先限制到 0–40。使用默认值时最多为 24（基础 6 + 下落部分上限 18），这是 40 总上限以内的自然最大值。
- 只处理玩家发出的普通近战 `ENTITY_ATTACK`：在 `HIGH` 优先级、跳过已取消事件，并校验目标。它用公开 Bukkit 伤害事件近似重锤震荡，不要求手持重锤，也不是原版重锤代码；通过 `event.setDamage(原始伤害 + 附加伤害)` 增加原始伤害，之后仍经过护甲、附魔、抗性、伤害吸收和保护插件处理。它不调用 `setHealth` 或 `generic_kill`，不能绕过保护插件。目标排除攻击者自己、死亡或无敌实体、盔甲架、带 `NPC` 元数据的实体，以及创造/旁观模式玩家；其他生物没有白名单限制，请自行控制活动酒的分发范围。
- 生效命中会按下落距离播放 `ITEM_MACE_SMASH_GROUND_HEAVY`（超过 1.5 格）或 `ITEM_MACE_SMASH_GROUND`，并尽力播放 18 个 `CRIT` 粒子和 1 个 `GUST` 粒子；下落达到 3 格及以上时，还会在正常音量的重型砸地声上叠加原版风爆附魔的爆炸音效。音效或粒子失败不会回滚已经应用的伤害与冷却。
- **PVP 关闭时：**仅当攻击者、受害者都是玩家、目标是合法目标且受害者所在世界关闭 PVP 时，额外的 `LOWEST` 观察器绝不修改伤害。若攻击者酒效仍在且冷却已好，它会占用一次冷却、播放对应重锤音效、向攻击者显示 #ffc857 加粗行动栏 `五号化合物 · PVP已关闭：仅播放重锤音效`，并记录 `sound-only` 日志。因为这里只负责反馈，所以即使原伤害事件已被取消也会观察。该分支只涉及玩家对玩家；对非玩家生物仍可走正常增伤分支。
- 管理员命令 `/brewery macesmash <玩家> <秒数>` 为在线玩家手动授予或延长窗口，秒数限制在 1–180；允许控制台，权限节点为 `bridge.macesmash`，Tab 补全在线玩家和 10、30、60、120、180 秒候选。功能关闭时命令会拒绝。
- 授予时播放信标音效并短暂显示 #ffc857 加粗行动栏 `五号化合物 · 重锤震荡已激活（剩余 N 秒）`；随后每秒以同样的 #ffc857 加粗刷新同一句实时倒计时，秒数按真实剩余毫秒向上取整；首次激活、续期与后续倒计时颜色一致。生效命中在超过 1.5 格下落时播放 `ITEM_MACE_SMASH_GROUND_HEAVY`；下落达到 3 格及以上时保留正常音量、音高的重型重锤砸地声，并叠加原版风爆音效 ENTITY_WIND_CHARGE_WIND_BURST（BLOCKS 声道，音量 4.0，音高 1.0）；较低距离仍使用普通重锤砸地声。`/brewery reload` 会重新读取 `macesmash.yml`，并清除所有生效窗口、冷却和倒计时任务。自检只验证计时、封顶、倒计时取整和边界等纯逻辑，不模拟真人命中、客户端动作栏渲染或音效；PVP 关闭的纯音效分支也尚未做实机验证，正式依赖前请在测试服备份并验证权限与战斗范围。

### 固定档位原生药水效果

自 v1.7.0 起，`plugins/BreweryX/addons/BridgeAddon/` 中可选的 `tiered-effects.yml` 可以在玩家喝下指定 BreweryX 配方时，按品质档位施加精确的原生药水效果。它独立于 BreweryX 配方自带的 `effects`，模板默认不绑定任何配方。`recipes.<配方ID>.low`、`.normal`、`.high` 分别对应 BreweryX 的 `+`（品质 0–3）、`++`（4–7）与 `+++`（8–10）。

每一项格式为 `类型/等级/秒数`，或 `类型/等级/infinite`；类型可省略 `minecraft:` 前缀。等级范围为 1–255，有限时长为 1–86400 秒，无限效果使用服务端 API 的真实无限时长值。非法或未知条目会记录警告并跳过，不影响同一档位的其他有效条目。效果直接施加给饮酒玩家，带有环境粒子、显示粒子与可见图标，不执行服务器命令。桥接日志格式为 `Tiered potion effects: recipe=..., quality=..., tier=..., applied=n/m`。重载会替换绑定表，关闭扩展只清理内部状态，不影响未来的饮酒效果。

BreweryX 自带的 `servercommands` 加原版 `effect give` 指令同样受支持，对单个配方通常更直接。不要把同一个配方同时写进两种方式，否则会重复施加。本服 `pink_fairy_miss` 已改用三档 `effect give` 指令并根据品质自动选择，且在 `tiered-effects.yml` 中保持未绑定。`/brewery bridgecheck` 对可选桥接功能提供确定性的解析与边界检查；配方指令仍应通过实际饮酒验证。

### Q.E.D. 守护技能

v1.6.6 为 Q.E.D. 增加一项与老吴酒“一击必杀”相对应的防御技能，自 v1.6.7 起守护生效期间每秒刷新金色动作栏倒计时。它不需要配置文件，由配方 `servercommands` 调用 `/brewery qedguard <玩家> <秒数>`（别名 `breweryx qedguard ...`）。本服当前 Q.E.D. 配方分三档调用：`+` 授予 5 秒，`++` 授予 10 秒，`+++` 授予 30 秒；这只是该配方的参数，配方未写时长时命令的内置回退默认值仍是 3、6、10 秒。

- 时长会被钳制到 1–60 秒；命令允许控制台执行，因此 BreweryX 配方可以调用，权限节点为 `bridge.qedguard`。Tab 补全在线玩家以及 3、6、10、60 秒候选。
- 生效期间，第一次原本足以致死的普通伤害会被取消，同时清除火焰，并把生命恢复到玩家当前 `MAX_HEALTH` 属性值。监听器不拦截虚空、世界边界和直接 `KILL` 伤害。守护状态在治疗前以原子操作消耗并移除，一次窗口只挡一次。
- 生效期间再次饮用只会保留更晚的到期时间，不会叠加次数，也不会缩短已有更长的窗口。状态会在触发、到期、死亡、退出、扩展停用或 `/brewery reload` 时清除。
- 守护生效期间，绑定玩家的调度任务每秒刷新一次金色行动栏 `证毕 · 不灭论证已就绪（剩余 N 秒）`。`N` 按真实剩余毫秒向上取整，最后一秒会持续到真正到期，到期后的下一次刷新停止任务。重复授予只更新同一到期时间和同一个倒计时任务，不会叠加或加速倒计时。授予时还会播放信标激活音效。成功抵挡时播放图腾粒子、末地烛粒子、图腾音效、信标音效和金色行动栏 `证毕 · 此身即证明`。音效、粒子和倒计时展示都是尽力而为，不会影响伤害取消和回血。
- **与老吴酒一击必杀的交互：** 桥接普通版自身的一击必杀使用 `generic_kill`，原本会绕过抗性、护甲和保命手段。现在执行必杀前会检查目标的 Q.E.D. 守护；若守护生效，攻击者的一次必杀使用次数与防守者的守护同时消耗，防守者满血存活，攻击者收到红色行动栏 `必杀被「证毕 · 不灭论证」抵消了`。这项联动只覆盖桥接自己的秒杀实现，不拦截土豆定制核心的原生秒杀路径。
- 倒计时自检只验证取整与到期逻辑，客户端实际显示仍需目视确认。授予、致死判定和治疗触发都需要在线玩家实际参与；内置确定性自检不模拟真人受到致命伤害。正式依赖前请先在测试环境用备份验证。

### Q.E.D. 奖励辅助

v1.6.5 新增一个辅助命令，用来在 Q.E.D. 配方的 `servercommands` 中发放奖励，不需要额外配置。奖励状态保存在主计分板和玩家的持久化计分板标签中。

- 配方可以调用 `/brewery qedreward <玩家>`（别名 `breweryx qedreward <玩家>`）。Q.E.D. 配方已经包含 `+++ breweryx qedreward %player_name%`，因此只有 `+++` 档（BreweryX 品质 8–10）会调用该辅助命令，`+` 与 `++` 不会因此获得奖励。其他配方只有在对应档位的 `servercommands` 中写了该命令时才会发放。
- 首次成功时，在线玩家会加入主计分板中的 `solvers` 队伍，该队伍使用金色，并带有金色加粗前缀 `[解出者] `。玩家同时获得持久化标签 `qed_solver`，以及一张金色、加粗、带附魔光效的纸质纪念品，名称是 `Q.E.D.`，紫色斜体描述为 `答案不是终点，提问才是。`。如果背包已满，纪念纸会自然掉落在玩家位置。
- 后续调用仍会确保队伍颜色、前缀和成员关系，但不会重复发放纪念纸。即使队伍成员关系被移除，只要玩家仍带有 `qed_solver` 标签，再次调用也不会重发。首次发放时，玩家会退出原先所在的其他主计分板队伍。已经掉落或丢失的纪念纸不会补发。
- `/brewery qedreward status <玩家>` 会显示该在线玩家当前所在的队伍、是否带有持久化标签，以及背包中匹配的纪念纸数量。`/brewery qedreward reset <玩家>` 会移除 `solvers` 成员关系、移除 `qed_solver` 标签，并删除背包中匹配的纪念纸。命令注册名为 `qedreward`，权限节点为 `bridge.qedreward`，允许控制台执行，因此 BreweryX 配方命令可以调用。
- **Folia 兼容性：** Folia 会拒绝 Bukkit 的 `Scoreboard.registerNewTeam(...)`。桥接改用底层服务端计分板的 `addPlayerTeam` 创建 `solvers` 队伍，再通过普通 Bukkit `Team` 接口设置颜色、前缀和成员。创建失败时会记录错误日志，不会发放不完整的奖励。v1.6.5 只构建并实测了普通版 Folia 26.3 JAR。

### 使用 CraftEngine 物品

CraftEngine 将 ID 存在 `minecraft:custom_data` 根层，例如 `craftengine:id: "farmersdelight:tomato"`。底层原版物品可以是纸、熟牛肉、苹果或其他材质；桥接不按底材或显示名称匹配。

#### 单个 ID

```yaml
ingredients:
- craftengine:farmersdelight:tomato/3
```

`craftengine:` 前缀后填写该物品 `craftengine:id` 的值，`/3` 是 BreweryX 的原料数量。

#### 一条原料接受多个变种

用 `|` 分隔需要接受的 ID，表示“其中任意一个”。**整个值要用引号包住，`|` 两边不要加空格。**

普通酿造（`recipes.yml`），需要 4 个普通、金星或银星火龙果中的任意组合：

```yaml
  dragon_fruit_wine:
    ingredients:
    - 'craftengine:customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star/4'
    - sugar/2
```

锅酿（`cauldron.yml`）是单独的配方文件，通常不写数量：

```yaml
  dragon_fruit_wine:
    ingredients:
    - 'craftengine:customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star'
    - sugar
```

- 列表中的每个 ID 都按一个物品计数。需要 4 个时，可以四个同变种，也可以混用列出的变种。
- ID 比较不区分大小写，每项两侧的空白会忽略；空项和未列出的 ID 不会匹配。
- 没有前缀通配符，也不自动继承品质。只写 `customcrops:pitaya` 不会接受金星或银星变种。
- 保留普通酿造和锅酿原有的数量差异，只修改需要的原料行。
- 不要用 BreweryX 自带的逗号或分号列表写插件物品 ID，它只把其中第一段交给插件匹配器。`|` 是本扩展提供的语法，不是 BreweryX 通用语法。
- **只有列表的第一个 ID 带 `craftengine:` 前缀。** BreweryX 在把值交给本扩展前只去掉最前面的一个前缀，后面的候选应直接写 CraftEngine ID。例如需要 3 个、两种番茄任选其一时，要写 `craftengine:farmersdelight:tomato|kaleidoscopecookery:tomato/3`，**不要写** `craftengine:farmersdelight:tomato|craftengine:kaleidoscopecookery:tomato/3`。重复写前缀会让该候选无法使用，v1.2.1 的 `/brewery bridgecheck` 会报告配置警告。也不要用原版 `paper` 兜底：它只按底材匹配，会连普通纸一起接受。

#### 旧版改名苹果番茄兼容

当原料 ID 列表包含 `kaleidoscopecookery:tomato` 时，匹配器也会接受之前发放的改名苹果（`minecraft:apple`，显示名为 `番茄`、`番茄（银星）` 或 `番茄（金星）`，忽略颜色代码）。因此已发放的旧物品仍可使用。只有这个 ID 有该兼容；普通苹果不会仅因为被改名就被接受。

### 把真实药水作为原料

`mcpotion:` 检查 `PotionMeta`，不检查药水物品的显示名称。

| 原料 | 接受的药水 |
| --- | --- |
| `mcpotion:poison/1` | 任意瓶型，只要真实药水数据含剧毒（POISON）。 |
| `mcpotion:poison_potion/1` | 仅可饮用的普通瓶型，且真实数据含剧毒。 |
| `mcpotion:splash_poison/1` | 仅喷溅型，且真实数据含剧毒。 |
| `mcpotion:lingering_poison/1` | 仅滞留型，且真实数据含剧毒。 |
| `mcpotion:long_poison/1` | 基础药水类型 `LONG_POISON`。 |
| `mcpotion:strong_poison/1` | 基础药水类型 `STRONG_POISON`。 |

锅酿配方省略 `/1`，例如 `- mcpotion:poison`。

匹配规则：

- 基础类型是 `POISON`、`LONG_POISON` 或 `STRONG_POISON`，或者自定义效果包含 `PotionEffectType.POISON`，都算真实剧毒药水。
- 把治疗药水改名成“剧毒药水”不会匹配。
- `poison`、`poison_potion`、`splash_poison`、`lingering_poison` 不限制强度与时长；前两项看剧毒数据和瓶型，喷溅/滞留匹配器也接受该瓶型的延长版或增强版剧毒。
- `long_poison` 与 `strong_poison` 只看基础药水类型，不看自定义效果等级/时长，也不看瓶型。需要限定瓶型时用前四项。
- v1.1.0+ 中 `|` 只用于 CraftEngine ID 列表，不要用于 `mcpotion:`。

### 把具体玩家的头颅作为原料

v1.2.0 起，`playerhead:` 按玩家头颅档案中保存的所有者匹配真实的玩家头。它是本扩展提供的独立匹配器，不会改变 BreweryX 原有 `PLAYER_HEAD` 材料的行为；已有 `PLAYER_HEAD` 原料行继续按原方式工作。

普通酿造（`recipes.yml`）需要 1 个属于 `MLS_LBBH` 的玩家头：

```yaml
    ingredients:
    - playerhead:MLS_LBBH/1
```

`/1` 是原料数量。锅酿配方（`cauldron.yml`）与其他 BreweryX 原料一样省略数量：

```yaml
    ingredients:
    - playerhead:MLS_LBBH
```

也可以用玩家 UUID，或在同一项中用 `|` 列出多个可接受的所有者。整个值用引号包住，`|` 两边不要加空格：

```yaml
    ingredients:
    - playerhead:5b601f2b-873c-47af-94a9-9447f9cb2c8d/1
    - 'playerhead:Alice|Bob/1'
```

锅酿同样去掉 `/1`，列表里也可以混用名字和 UUID。

- 物品必须是带所有者档案（或旧版所有者数据）的真实 `PLAYER_HEAD`。改成玩家名的其他物品、所有者是别人的改名头颅、没有所有者档案的普通玩家头、僵尸或骷髅头都不会匹配。
- 玩家名与头颅档案中保存的所有者名字比较，不区分大小写；UUID 按真实所有者 UUID 比较。
- 用玩家名时，以头颅档案记录的名字为准。如果玩家可能改名，UUID 写法更稳定。
- 不看物品显示名、描述、自定义模型数据，也不看当前是谁拿着这个头。
- `|` 列表接受其中任意一个所有者名字或 UUID；没有前缀通配符，也不会继承所有权。
- `playerhead:` 是本扩展注册的语法，BreweryX 本身不提供；原有通用 `PLAYER_HEAD` 匹配没有被修改或禁用。

### 管理员诊断

拥有 `brewery.admin` 的玩家或服务器控制台可运行：

```text
/brewery bridgecheck
/brewery bridgecheck <配方ID>
```

样例配方存在时当前默认自检共 114 项：5 项力量药水匹配检查、9 项活动酒命中检查、6 项 Q.E.D. 守护检查、5 项固定档位药水效果检查，以及此前的匹配器、陈酿、解封、一击必杀、分类和火药保留检查。活动酒检查已包含 180 秒上限、冷却、伤害封顶、到期边界、倒计时取整、品质分档 1/2/3 分钟、缺档关闭与 #ffc857 统一颜色等纯逻辑，不会模拟玩家饮酒、客户端动作栏实际显示或音效。未带参数的检查不会授予玩家状态。
- 自 v1.1.1 起，自检会记录原始自定义数据访问是否可用，并按真实根层 `minecraft:custom_data` 结构构造 CraftEngine 样例；还会确认这些样例不含嵌套 Bukkit PDC 值、拥有正确 ID 的改名物品仍能匹配、外观相似但 ID 不同的物品不会匹配、旧版嵌套 PDC 样例仍可读，以及旧改名苹果兼容继续有效。自 v1.1.2 起，会额外用真实结构检查农夫乐事番茄和卷心菜，并单独构造旧 KaleidoscopeCookery 匹配器做兼容回归。
- 传入配方 ID 时，如果已加载的普通或锅酿配方包含 `playerhead:` 原料，会输出解析得到的所有者标记，并验证每个列出的玩家名/UUID 构造出的对应头颅会被接受、无关玩家的头会被拒绝。它能验证 BreweryX 实际加载你的原料写法是否正确；配方需先启用并成功加载。
- 如果该配方不含 `playerhead:` 原料，则沿用之前的火龙果样例诊断：检查已加载的普通/锅酿匹配器是否接受普通、金星、银星并拒绝种子。这类检查只针对样例 ID 组，不能代替测试你自己的物品。
- `/brewery bridgecheck live-unseal` 会运行可选的**真实方块状态**火药解封探针：在默认世界出生点上方、世界最高高度以下 10 格的位置临时放一个酿造台，装入带快照的样例密封瓶和三份火药，经 BreweryX 实际配方路径触发桥接，再重新读取真实方块状态。检查瓶中的配方和质量是否恢复、快照是否移除、原料槽是否仍原样放着整组三份 GUNPOWDER、酿造时间是否归零，以及是否没有火药被消耗、返还或掉落。即使中途失败也会移除临时方块和新增掉落物，日志以 `live unseal probe cleanup: block=..., nearbyItems=...` 收尾。该命令会临时修改世界，建议仅在测试服或空闲时使用；它依赖样例配方 `vegetable_juice`，也不计入默认的 105 项自检。
- 该命令只做诊断，不会修改配方或发放物品。

### 从源码构建

需要与目标服务器匹配的 JDK、服务端 API（Folia 或 Paper）和 BreweryX JAR。仓库不附带第三方二进制，构建脚本不下载依赖，也不自动安装到服务器。当前版本为 v1.7.2。

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 `
  -ServerDir "D:\path\to\server" `
  -JdkHome "C:\path\to\jdk-25" `
  -FoliaVersion "26.3" `
  -AnnotationsJar "C:\path\to\annotations-26.0.2.jar" `
  -JavaRelease 25
```

- `ServerDir` 是服务端根目录。脚本在 `plugins/BreweryX-*.jar` 查找 BreweryX，在 `libraries/` 查找 `paper-api` 或 `folia-api` 及其他依赖。
- `JdkHome` 是 JDK 根目录，使用其 `bin/` 下的 `javac` 和 `jar`。旧 API 可调整 `JavaRelease`。
- `FoliaVersion` 必填，并写入产物文件名。针对 Folia 26.3 API 编译用 `26.3`，针对 Folia 26.2 API 编译用 `26.2`；必须与传入 `ServerDir` 的核心匹配。
- `AnnotationsJar` 用于提供编译期 `org.jetbrains:annotations`（例如 Maven Central 的 26.0.2）。若服务器 `libraries/` 已有 `annotations-*.jar`，可以省略。
- 产物为 `dist/BreweryX-CraftEngine-Bridge-1.7.2-folia<FoliaVersion>.jar`，例如 `dist/BreweryX-CraftEngine-Bridge-1.7.2-folia26.3.jar`。重新编译的哈希可能因归档时间戳不同而变化。构建 Folia 26.2 伴随版本时，用 JDK 25 的编译器并传 `-JavaRelease 21`，使字节码目标为 Java 21，再传 `-FoliaVersion "26.2"`。不要同时安装两个不同核心的构建。
- 若为土豆服构建，额外添加 `-PotatoEdition`。它会在 JAR 写入 `edition=potato` 标记和内置的固定关闭 `onehitkill.yml`，产物名为 `dist/BreweryX-CraftEngine-Bridge-1.7.2-folia<FoliaVersion>-potato.jar`。土豆版面向 Folia 26.3，仅单独交付给土豆服，不随公开 GitHub Release 发布；它不能与普通版混用。v1.6.9 至 v1.7.2 都没有构建或发布土豆版，最新单独交付的仍是 v1.6.7 土豆版。
- 本项目有意使用简短的 PowerShell 构建脚本，不使用 Gradle wrapper 或自动发布工作流。

### 项目结构

```text
src/main/java/local/folia/bridge/
  BridgeAddon.java              注册匹配器、命令和生命周期
  BridgeBuildProfile.java       读取构建时的普通版/土豆版标记
  CraftEngineItemIds.java       原始 custom_data 读取、PDC 回退、自检样例工具
  CraftEnginePluginItem.java    单 ID、OR 列表、旧番茄兼容
  PotionEffectPluginItem.java   真实药水数据匹配
  PlayerHeadPluginItem.java     按所有者匹配具体玩家头
  BridgeCheckCommand.java       /brewery bridgecheck 诊断
  CauldronClock.java            可选的炼药锅时钟显示
  AgingDisplay.java             可选的木桶陈酿半年 Lore 显示
  GunpowderUnsealing.java       火药触发的取消密封与密封快照
  OneHitKillManager.java        限时单次秒杀状态与命中处理
  OneHitKillCommand.java        管理员授予子指令与补全
  QedGuardManager.java          限时防御守护、实时倒计时与老吴酒交互
  QedGuardCommand.java          /brewery qedguard 参数处理与补全
  QedRewardCommand.java         一次性 Q.E.D. 队伍、标签与纪念纸奖励
  MaceSmashManager.java         可选活动酒窗口、封顶重锤增伤与安全反馈
  MaceSmashCommand.java         管理员 /brewery macesmash 授予命令
src/main/resources/
  clock.yml                     新安装时生成时钟配置所用的默认值
  aging.yml                     新安装时生成陈酿显示配置所用的默认值
  unseal.yml                    新安装时生成火药解封配置所用的默认值
  onehitkill.yml               新安装时生成秒杀配方绑定与时限的默认值
  macesmash.yml                新安装时生成可选活动/彩蛋命中特效的默认值
src/potato/resources/
  onehitkill.yml               仅打包进土豆构建的 enabled:false 固定模板
build.ps1                       针对已安装的服务端依赖编译
CHANGELOG.md
LICENSE
SECURITY.md
```

### 许可与声明

本项目代码使用 [MIT License](LICENSE)。BreweryX、Paper、Folia、CraftEngine、KaleidoscopeCookery 等名称归各自权利人所有，本仓库不包含这些项目。使用前请确认你的服务器、插件和资源包许可及规则。
