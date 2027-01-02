package local.folia.bridge;

import com.dre.brewery.Brew;
import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.events.brew.BrewDrinkEvent;
import com.dre.brewery.recipe.BRecipe;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional, independently implemented timed single-use melee finisher.
 *
 * <p>BreweryX's {@link BrewDrinkEvent} identifies the consumed recipe and
 * quality. A configured recipe grants the drinker one timed melee strike.
 * On a valid attack the state is consumed atomically and the vanilla
 * {@link DamageType#GENERIC_KILL} source is attributed to the attacker.
 * This uses only public Paper and BreweryX APIs; no modified BreweryX core is
 * required.</p>
 */
final class OneHitKillManager implements Listener {
    static final String CONFIG_FILE = "onehitkill.yml";
    static final int MIN_SECONDS = 1;
    static final int MAX_SECONDS = 60;
    static final int[] DEFAULT_LAOWU_DURATIONS = {3, 4, 5};

    private final BridgeAddon addon;
    private final QedGuardManager qedGuard;
    private final File configFile;
    private final ConcurrentHashMap<UUID, Long> active = new ConcurrentHashMap<>();
    private volatile boolean enabled;
    private volatile boolean closed;
    private volatile Map<String, int[]> recipeDurations = Map.of();

    OneHitKillManager(BridgeAddon addon, QedGuardManager qedGuard) {
        this.addon = addon;
        this.qedGuard = qedGuard;
        addon.getAddonFileManager().generateFile(CONFIG_FILE);
        this.configFile = addon.getAddonFileManager().getFile(CONFIG_FILE);
        loadSettings(true);
    }

    /**
     * Reloading BreweryX invalidates outstanding temporary kill permissions,
     * just like an addon restart. This prevents stale combat effects if an
     * administrator disables or reconfigures the feature at runtime.
     */
    void reloadSettings() {
        clearAll();
        loadSettings(false);
    }

    private void loadSettings(boolean initial) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        boolean configuredEnabled = config.getBoolean("enabled", true);
        if (BridgeBuildProfile.ONE_HIT_KILL_LOCKED_OFF) {
            enabled = false;
            recipeDurations = Map.of();
            if (configuredEnabled) {
                config.set("enabled", false);
                try {
                    config.save(configFile);
                    addon.getAddonLogger().info(
                            "Potato edition locked one-hit-kill off and reset enabled: true to false in "
                                    + configFile.getPath());
                } catch (IOException ex) {
                    addon.getAddonLogger().warning(
                            "Potato edition keeps one-hit-kill locked off in memory, but could not rewrite "
                                    + configFile.getPath() + ": " + ex.getMessage());
                }
            }
            if (initial) {
                addon.getAddonLogger().info("One-hit-kill locked OFF (Potato edition), "
                        + "ignoring configured recipes and commands, config=" + configFile.getPath());
            }
            return;
        }
        enabled = configuredEnabled;
        Map<String, int[]> loaded = new LinkedHashMap<>();
        ConfigurationSection recipes = config.getConfigurationSection("recipes");
        if (recipes != null) {
            for (String id : recipes.getKeys(false)) {
                int[] durations = {
                        normalizeDuration(recipes.getInt(id + ".low", 0)),
                        normalizeDuration(recipes.getInt(id + ".normal", 0)),
                        normalizeDuration(recipes.getInt(id + ".high", 0))
                };
                if (durations[0] > 0 || durations[1] > 0 || durations[2] > 0) {
                    loaded.put(id.toLowerCase(Locale.ROOT), durations);
                }
            }
        }
        recipeDurations = Collections.unmodifiableMap(loaded);
        if (initial) {
            addon.getAddonLogger().info("One-hit-kill " + (enabled ? "enabled" : "disabled")
                    + ", configured recipes=" + recipeDurations.size() + ", config=" + configFile.getPath());
        }
    }

    boolean isEnabled() {
        return enabled && !closed;
    }

    static int clampSeconds(int seconds) {
        return Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
    }

    /** Zero disables a quality tier; positive values are clamped to 1..60 seconds. */
    static int normalizeDuration(int seconds) {
        return seconds <= 0 ? 0 : clampSeconds(seconds);
    }

    /**
     * BreweryX's own recipe-name/lore tiers: 0..3 low, 4..7 normal, 8..10 high.
     */
    static int tierIndex(int quality) {
        if (quality <= 3) {
            return 0;
        }
        return quality <= 7 ? 1 : 2;
    }

    static int selectDuration(int[] durations, int quality) {
        if (durations == null || durations.length < 3) {
            return 0;
        }
        int value = durations[tierIndex(quality)];
        return value <= 0 ? 0 : clampSeconds(value);
    }

    static boolean expired(long expiresAtMillis, long nowMillis) {
        return nowMillis > expiresAtMillis;
    }

    int configuredDuration(String recipeId, int quality) {
        if (!enabled || recipeId == null) {
            return 0;
        }
        return selectDuration(recipeDurations.get(recipeId.toLowerCase(Locale.ROOT)), quality);
    }

    int configuredRecipeCount() {
        return recipeDurations.size();
    }

    /**
     * Called after BreweryX has decided that this brew is actually consumed.
     * Reads quality at MONITOR so earlier listeners' quality changes are
     * respected, matching the quality BreweryX uses for the drink's effects.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrewDrink(BrewDrinkEvent event) {
        if (!isEnabled()) {
            return;
        }
        Brew brew = event.getBrew();
        if (brew == null || !brew.hasRecipe()) {
            return;
        }
        BRecipe recipe = brew.getCurrentRecipe();
        if (recipe == null || recipe.getId() == null) {
            return;
        }
        int seconds = configuredDuration(recipe.getId(), event.getQuality());
        if (seconds > 0) {
            grant(event.getPlayer(), seconds);
        }
    }

    /**
     * Grants or extends the single-use state. Re-drinking never stacks uses.
     * The expiry is monotonic: a later drink with a shorter duration cannot
     * shorten an already longer window.
     *
     * @return the clamped duration of this grant
     */
    int grant(Player player, int seconds) {
        if (player == null || closed || !enabled) {
            return 0;
        }
        int clamped = clampSeconds(seconds);
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        long expiresAt = now + clamped * 1000L;
        long stored = active.merge(uuid, expiresAt, Math::max);
        scheduleExpiryCleanup(uuid, stored, now);
        try {
            BreweryPlugin.getScheduler().runTask(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                try {
                    player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 1.3f);
                } catch (Throwable ignored) {
                    // A cosmetic sound must never break the drink/state grant.
                }
            });
        } catch (Throwable ignored) {
            // The state is already recorded; failing to schedule the sound is harmless.
        }
        return clamped;
    }

    private void scheduleExpiryCleanup(UUID uuid, long expiresAt, long now) {
        // Schedule against the final merged expiry. An older, shorter timer
        // cannot remove a newer extension because removal is value-conditional.
        long delayTicks = Math.max(1L, (Math.max(1L, expiresAt - now) + 49L) / 50L);
        try {
            BreweryPlugin.getScheduler().runTaskLater(
                    () -> active.remove(uuid, expiresAt), delayTicks);
        } catch (Throwable ignored) {
            // Reads still enforce expiresAt, so the entry cannot grant extra time.
        }
    }

    boolean isActive(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        Long expiresAt = active.get(uuid);
        if (expiresAt == null) {
            return false;
        }
        if (expired(expiresAt, System.currentTimeMillis())) {
            active.remove(uuid, expiresAt);
            return false;
        }
        return true;
    }

    void clearState(UUID uuid) {
        if (uuid != null) {
            active.remove(uuid);
        }
    }

    void clearAll() {
        active.clear();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!isEnabled() || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            return;
        }
        Entity damager = event.getDamager();
        if (!(damager instanceof Player attacker)) {
            return;
        }
        UUID attackerId = attacker.getUniqueId();
        Long expiresAt = active.get(attackerId);
        if (expiresAt == null) {
            return;
        }
        if (expired(expiresAt, System.currentTimeMillis())) {
            active.remove(attackerId, expiresAt);
            return;
        }
        Entity victimEntity = event.getEntity();
        if (!(victimEntity instanceof LivingEntity target) || !isValidTarget(attacker, target)) {
            return;
        }

        // Consume strictly once, atomically, before issuing the lethal source.
        if (!active.remove(attackerId, expiresAt)) {
            return;
        }
        event.setCancelled(true);
        if (target instanceof Player victim && qedGuard != null
                && qedGuard.tryProtect(victim, "ONE_HIT_KILL", victim.getHealth())) {
            // LaoWu's finisher spent its charge, and Q.E.D.'s ward spent its
            // own: the two single-use effects trade a draw instead of a kill.
            try {
                attacker.sendActionBar(Component.text("必杀被「证毕 · 不灭论证」抵消了")
                        .color(NamedTextColor.RED));
            } catch (Throwable ignored) {
                // Optional attacker feedback must not undo the protected target.
            }
            return;
        }
        executeVanillaGenericKill(attacker, target);
        playStrikeEffects(target);
    }

    private static boolean isValidTarget(Player attacker, LivingEntity target) {
        if (target.equals(attacker) || target.isDead() || target.getHealth() <= 0.0) {
            return false;
        }
        if (target instanceof ArmorStand || target.isInvulnerable() || target.hasMetadata("NPC")) {
            return false;
        }
        if (target instanceof Player victim) {
            GameMode mode = victim.getGameMode();
            return mode != GameMode.CREATIVE && mode != GameMode.SPECTATOR;
        }
        return true;
    }

    private static void executeVanillaGenericKill(Player attacker, LivingEntity target) {
        DamageSource killSource = DamageSource.builder(DamageType.GENERIC_KILL)
                .withCausingEntity(attacker)
                .withDirectEntity(attacker)
                .build();
        target.kill(killSource);
    }

    private static void playStrikeEffects(LivingEntity target) {
        try {
            Location loc = target.getLocation();
            if (loc != null && loc.getWorld() != null) {
                loc.getWorld().spawnParticle(Particle.CRIT,
                        loc.clone().add(0.0, 1.0, 0.0), 40, 0.5, 0.8, 0.5, 0.2);
                loc.getWorld().playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.4f);
            }
        } catch (Throwable ignored) {
            // The target is already dead; an optional cosmetic effect can fail safely.
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        active.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (event.getEntity() != null) {
            active.remove(event.getEntity().getUniqueId());
        }
    }

    void shutdown() {
        closed = true;
        clearAll();
    }
}
