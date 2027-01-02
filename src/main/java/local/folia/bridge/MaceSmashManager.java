package local.folia.bridge;

import com.dre.brewery.Brew;
import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.events.brew.BrewDrinkEvent;
import com.dre.brewery.depend.universalScheduler.scheduling.tasks.MyScheduledTask;
import com.dre.brewery.recipe.BRecipe;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opt-in event/easter-egg drink effect: after drinking a configured brew,
 * ordinary melee hits for a short window also inflict a capped mace-smash
 * bonus. The bonus is added to the original Bukkit damage event before its
 * normal armour, enchantment, resistance and protection processing. It never
 * calls setHealth/kill and cannot bypass a cancelled event.
 *
 * <p>When PVP is disabled in the victim's world, the attacker only receives
 * the cosmetic mace sound (with the normal cooldown); no damage is changed.
 * The short buff and per-attacker cooldown are configurable in
 * {@code macesmash.yml}.</p>
 */
final class MaceSmashManager implements Listener {
    static final String CONFIG_FILE = "macesmash.yml";
    static final int MIN_SECONDS = 1;
    static final int MAX_SECONDS = 180;
    static final long DEFAULT_COOLDOWN_MILLIS = 2000L;
    static final long MIN_COOLDOWN_MILLIS = 250L;
    static final long MAX_COOLDOWN_MILLIS = 30000L;
    static final double DEFAULT_BASE_BONUS = 6.0D;
    static final double DEFAULT_FALL_BONUS_PER_BLOCK = 2.0D;
    static final double DEFAULT_MAX_FALL_BONUS = 18.0D;
    static final double MAX_TOTAL_BONUS = 40.0D;
    /** High-fall hits reproduce the two impact layers of a vanilla Wind Burst smash. */
    static final double WIND_BURST_IMPACT_MIN_FALL = 3.0D;
    static final float WIND_BURST_SOUND_VOLUME = 4.0F;
    static final float WIND_BURST_SOUND_PITCH = 1.0F;
    /** Shared colour for the activation, countdown, and PVP-disabled action bars. */
    static final TextColor EVENT_COLOR = TextColor.color(0xffc857);

    private final BridgeAddon addon;
    private final File configFile;
    private final ConcurrentHashMap<UUID, Long> active = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> cooldownUntil = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, MyScheduledTask> countdownTasks = new ConcurrentHashMap<>();
    private volatile boolean enabled;
    private volatile boolean closed;
    private volatile Map<String, int[]> recipeDurations = Map.of();
    private volatile long cooldownMillis = DEFAULT_COOLDOWN_MILLIS;
    private volatile double baseBonus = DEFAULT_BASE_BONUS;
    private volatile double fallBonusPerBlock = DEFAULT_FALL_BONUS_PER_BLOCK;
    private volatile double maxFallBonus = DEFAULT_MAX_FALL_BONUS;

    MaceSmashManager(BridgeAddon addon) {
        this.addon = addon;
        addon.getAddonFileManager().generateFile(CONFIG_FILE);
        this.configFile = addon.getAddonFileManager().getFile(CONFIG_FILE);
        loadSettings(true);
    }

    void reloadSettings() {
        clearAll();
        loadSettings(false);
    }

    private void loadSettings(boolean initial) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        enabled = config.getBoolean("enabled", false);
        cooldownMillis = normalizeCooldownMillis(
                config.getLong("cooldown-millis", DEFAULT_COOLDOWN_MILLIS));
        baseBonus = clampBonus(config.getDouble("base-bonus", DEFAULT_BASE_BONUS));
        fallBonusPerBlock = clampBonus(config.getDouble(
                "fall-bonus-per-block", DEFAULT_FALL_BONUS_PER_BLOCK));
        maxFallBonus = clampBonus(config.getDouble("max-fall-bonus", DEFAULT_MAX_FALL_BONUS));

        Map<String, int[]> loaded = new LinkedHashMap<>();
        ConfigurationSection recipes = config.getConfigurationSection("recipes");
        if (recipes != null) {
            for (String id : recipes.getKeys(false)) {
                int[] durations;
                if (recipes.isConfigurationSection(id)) {
                    durations = new int[]{
                            normalizeDuration(recipes.getInt(id + ".low", 0)),
                            normalizeDuration(recipes.getInt(id + ".normal", 0)),
                            normalizeDuration(recipes.getInt(id + ".high", 0))
                    };
                } else {
                    // Legacy scalar form: one duration for every quality tier.
                    int seconds = normalizeDuration(recipes.getInt(id, 0));
                    durations = new int[]{seconds, seconds, seconds};
                }
                if (durations[0] > 0 || durations[1] > 0 || durations[2] > 0) {
                    loaded.put(id.toLowerCase(Locale.ROOT), durations);
                }
            }
        }
        recipeDurations = Collections.unmodifiableMap(loaded);
        if (initial) {
            addon.getAddonLogger().info("Mace-smash event buff " + (enabled ? "enabled" : "disabled")
                    + ", configured recipes=" + recipeDurations.size()
                    + ", cooldown_millis=" + cooldownMillis
                    + ", base_bonus=" + String.format(Locale.ROOT, "%.2f", baseBonus)
                    + ", fall_bonus_per_block=" + String.format(Locale.ROOT, "%.2f", fallBonusPerBlock)
                    + ", max_fall_bonus=" + String.format(Locale.ROOT, "%.2f", maxFallBonus)
                    + ", config=" + configFile.getPath());
        }
    }

    boolean isEnabled() {
        return enabled && !closed;
    }

    static int clampSeconds(int seconds) {
        return Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
    }

    static int normalizeDuration(int seconds) {
        return seconds <= 0 ? 0 : clampSeconds(seconds);
    }

    /**
     * BreweryX's recipe tiers: 0..3 ({@code +}), 4..7 ({@code ++}), and
     * 8..10 ({@code +++}).
     */
    static int tierIndex(int quality) {
        if (quality <= 3) {
            return 0;
        }
        return quality <= 7 ? 1 : 2;
    }

    /** A zero duration disables that quality tier without affecting the others. */
    static int selectDuration(int[] durations, int quality) {
        if (durations == null || durations.length < 3) {
            return 0;
        }
        int value = durations[tierIndex(quality)];
        return value <= 0 ? 0 : clampSeconds(value);
    }

    static long normalizeCooldownMillis(long millis) {
        if (millis <= 0L) {
            return DEFAULT_COOLDOWN_MILLIS;
        }
        return Math.max(MIN_COOLDOWN_MILLIS, Math.min(MAX_COOLDOWN_MILLIS, millis));
    }

    static double clampBonus(double value) {
        if (!Double.isFinite(value)) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(MAX_TOTAL_BONUS, value));
    }

    /**
     * Configurable approximation of a mace smash: a base impact plus a
     * distance-dependent bonus, capped before it can scale without bound.
     */
    static double smashBonus(double base, double perBlock, double maxFall, double fallDistance) {
        double safeBase = clampBonus(base);
        double safePerBlock = clampBonus(perBlock);
        double safeFallCap = clampBonus(maxFall);
        double fall = Double.isFinite(fallDistance) ? Math.max(0.0D, fallDistance) : 0.0D;
        double fallPart = Math.min(safeFallCap, safePerBlock * fall);
        return clampBonus(safeBase + fallPart);
    }

    /** An expiry equal to now is still active; only a later instant expires it. */
    static boolean expired(long expiresAtMillis, long nowMillis) {
        return nowMillis > expiresAtMillis;
    }

    /** A cooldown equal to now has elapsed and may be used again. */
    static boolean cooldownReady(long readyAtMillis, long nowMillis) {
        return nowMillis >= readyAtMillis;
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

    int activeCount() {
        return active.size();
    }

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
     * Grants or extends the short attack window. Repeated drinks never stack
     * charges. An already-running attack cooldown is not reset by re-drinking.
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
        ensureCountdown(player, uuid);
        scheduleExpiryCleanup(uuid, stored, now);
        int shownSeconds = remainingSeconds(stored, now);
        try {
            BreweryPlugin.getScheduler().runTask(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                try {
                    player.playSound(player.getLocation(),
                            Sound.BLOCK_BEACON_POWER_SELECT, 0.9f, 0.85f);
                    showActivation(player, shownSeconds);
                } catch (Throwable ignored) {
                    // Optional feedback must never break the recorded state.
                }
            });
        } catch (Throwable ignored) {
            // Reads still enforce the expiry if the cue cannot be scheduled.
        }
        return clamped;
    }

    static int remainingSeconds(long expiresAtMillis, long nowMillis) {
        long remaining = expiresAtMillis - nowMillis;
        if (remaining <= 0L) {
            return 0;
        }
        return (int) ((remaining + 999L) / 1000L);
    }

    /**
     * Mirrors the Q.E.D. guard's live countdown: one entity-bound display task
     * per player, reusing that task when another drink merely extends the
     * existing absolute expiry. Folia requires the packet work to run on the
     * player's entity scheduler rather than a global region.
     */
    private void ensureCountdown(Player player, UUID uuid) {
        if (closed || player == null || uuid == null) {
            return;
        }
        countdownTasks.computeIfAbsent(uuid, id -> {
            if (closed) {
                return null;
            }
            try {
                MyScheduledTask task = BreweryPlugin.getScheduler().runTaskTimer(
                        player, () -> tickCountdown(player, id), 1L, 20L);
                if (task == null) {
                    addon.getAddonLogger().warning(
                            "[Bridge] Mace-smash countdown scheduler returned no task for "
                                    + player.getName());
                }
                return task;
            } catch (Throwable failure) {
                addon.getAddonLogger().warning("[Bridge] Mace-smash countdown could not be scheduled for "
                        + player.getName() + ": " + failure.getMessage());
                return null;
            }
        });
    }

    private void tickCountdown(Player player, UUID uuid) {
        if (closed || player == null || uuid == null) {
            if (uuid != null) {
                stopCountdown(uuid);
            }
            return;
        }
        if (!player.isOnline()) {
            active.remove(uuid);
            cooldownUntil.remove(uuid);
            stopCountdown(uuid);
            return;
        }
        Long expiresAt = active.get(uuid);
        if (expiresAt == null) {
            stopCountdown(uuid);
            return;
        }
        long now = System.currentTimeMillis();
        if (expired(expiresAt, now)) {
            active.remove(uuid, expiresAt);
            cooldownUntil.remove(uuid);
            stopCountdown(uuid);
            return;
        }
        // Same contract as the Q.E.D. countdown: expiry at now is still live;
        // the next scheduled tick observes the expired state.
        int seconds = Math.max(1, remainingSeconds(expiresAt, now));
        try {
            showCountdown(player, seconds);
        } catch (Throwable ignored) {
            // A failed action-bar packet never extends or consumes the buff.
        }
    }

    private void stopCountdown(UUID uuid) {
        if (uuid == null) {
            return;
        }
        MyScheduledTask task = countdownTasks.remove(uuid);
        if (task != null) {
            try {
                task.cancel();
            } catch (Throwable ignored) {
                // Best-effort cancellation; the ticker also checks active state.
            }
        }
    }

    private static void showCountdown(Player player, int remainingSeconds) {
        player.sendActionBar(statusMessage(remainingSeconds));
    }

    private static void showActivation(Player player, int seconds) {
        player.sendActionBar(statusMessage(seconds));
    }

    private static Component statusMessage(int remainingSeconds) {
        return Component.text("五号化合物 · 重锤震荡已激活（剩余 "
                        + remainingSeconds + " 秒）")
                .color(EVENT_COLOR)
                .decorate(TextDecoration.BOLD);
    }

    private void scheduleExpiryCleanup(UUID uuid, long expiresAt, long now) {
        long delayTicks = Math.max(1L, (Math.max(1L, expiresAt - now) + 49L) / 50L);
        try {
            BreweryPlugin.getScheduler().runTaskLater(() -> {
                if (active.remove(uuid, expiresAt)) {
                    cooldownUntil.remove(uuid);
                    stopCountdown(uuid);
                }
            }, delayTicks);
        } catch (Throwable ignored) {
            // Every read checks the absolute expiry, so this cannot extend a buff.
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
            cooldownUntil.remove(uuid);
            stopCountdown(uuid);
            return false;
        }
        return true;
    }

    /**
     * Atomically claims the next smash after the cooldown. Returns false while
     * another hit is still cooling down.
     */
    private boolean reserveStrike(UUID uuid, long now) {
        boolean[] claimed = {false};
        cooldownUntil.compute(uuid, (id, current) -> {
            if (current != null && !cooldownReady(current, now)) {
                return current;
            }
            claimed[0] = true;
            return now + cooldownMillis;
        });
        return claimed[0];
    }

    /**
     * PVP-disabled feedback. This listener deliberately observes even an
     * already-cancelled event, but only when the victim's world has PVP off
     * and at least one combatant is a player. It never changes damage.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onPvpDisabledHit(EntityDamageByEntityEvent event) {
        if (!isEnabled() || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (!(event.getDamager() instanceof Player attacker)) {
            return;
        }
        if (!(event.getEntity() instanceof Player victim)
                || !isValidTarget(attacker, victim)
                || victim.getWorld().getPVP()) {
            return;
        }
        UUID attackerId = attacker.getUniqueId();
        Long expiresAt = active.get(attackerId);
        if (expiresAt == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (expired(expiresAt, now)) {
            active.remove(attackerId, expiresAt);
            cooldownUntil.remove(attackerId);
            stopCountdown(attackerId);
            return;
        }
        if (!reserveStrike(attackerId, now)) {
            return;
        }
        playSmashSound(victim, attacker.getFallDistance());
        try {
            attacker.sendActionBar(Component.text("五号化合物 · PVP已关闭：仅播放重锤音效")
                    .color(EVENT_COLOR));
        } catch (Throwable ignored) {
            // Cosmetic feedback only.
        }
        addon.getAddonLogger().info("[Bridge] Mace smash sound-only (PVP disabled): attacker="
                + attacker.getName() + ", target=" + victim.getName());
    }

    /**
     * Adds the smash bonus to the original attack event. A normal cancelled
     * hit is skipped, PVP-disabled player hits never reach the damage branch,
     * and later protection listeners can still reduce or cancel this event.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMeleeHit(EntityDamageByEntityEvent event) {
        if (!isEnabled() || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (!(event.getDamager() instanceof Player attacker)
                || !(event.getEntity() instanceof LivingEntity target)
                || !isValidTarget(attacker, target)) {
            return;
        }
        if (target instanceof Player victim && !victim.getWorld().getPVP()) {
            return;
        }
        UUID attackerId = attacker.getUniqueId();
        Long expiresAt = active.get(attackerId);
        if (expiresAt == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (expired(expiresAt, now)) {
            active.remove(attackerId, expiresAt);
            cooldownUntil.remove(attackerId);
            stopCountdown(attackerId);
            return;
        }
        double fallDistance = attacker.getFallDistance();
        double bonus = smashBonus(baseBonus, fallBonusPerBlock, maxFallBonus, fallDistance);
        if (bonus <= 0.0D || !reserveStrike(attackerId, now)) {
            return;
        }
        double originalDamage = event.getDamage();
        event.setDamage(originalDamage + bonus);
        playSmashEffects(target, fallDistance);
        addon.getAddonLogger().info("[Bridge] Mace smash applied: attacker=" + attacker.getName()
                + ", target=" + target.getName()
                + ", original_damage=" + String.format(Locale.ROOT, "%.2f", originalDamage)
                + ", bonus=" + String.format(Locale.ROOT, "%.2f", bonus)
                + ", fall_distance=" + String.format(Locale.ROOT, "%.2f", fallDistance));
    }

    private static boolean isValidTarget(Player attacker, LivingEntity target) {
        if (target.equals(attacker) || target.isDead() || target.getHealth() <= 0.0D) {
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

    private static void playSmashEffects(LivingEntity target, double fallDistance) {
        playSmashSound(target, fallDistance);
        try {
            Location loc = target.getLocation();
            if (loc != null && loc.getWorld() != null) {
                Location center = loc.clone().add(0.0D, 0.8D, 0.0D);
                loc.getWorld().spawnParticle(Particle.CRIT, center, 18,
                        0.35D, 0.35D, 0.35D, 0.18D);
                loc.getWorld().spawnParticle(Particle.GUST, center, 1);
            }
        } catch (Throwable ignored) {
            // The damage event has already been modified; particles are best-effort.
        }
    }

    private static void playSmashSound(LivingEntity target, double fallDistance) {
        try {
            Location loc = target.getLocation();
            if (loc == null || loc.getWorld() == null) {
                return;
            }
            if (usesWindBurstImpact(fallDistance)) {
                // Mirror a vanilla Wind Burst mace landing: the normal heavy
                // mace smash followed by the vanilla wind-charge burst sound.
                // Do not add a slowed voice or a generic body-fall thud here.
                World world = loc.getWorld();
                world.playSound(loc, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.0f, 1.0f);
                world.playSound(loc, Sound.ENTITY_WIND_CHARGE_WIND_BURST,
                        SoundCategory.BLOCKS, WIND_BURST_SOUND_VOLUME, WIND_BURST_SOUND_PITCH);
            } else if (fallDistance > 1.5D) {
                loc.getWorld().playSound(loc, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.05f, 1.0f);
            } else {
                loc.getWorld().playSound(loc, Sound.ITEM_MACE_SMASH_GROUND, 1.0f, 1.0f);
            }
        } catch (Throwable ignored) {
            // A cosmetic sound must never affect damage or the cooldown state.
        }
    }

    /**
     * Whether a hit is high enough to use the Wind Burst impact sound layer.
     * Kept as a side-effect-free predicate so the bridge self-check can cover
     * the boundary without playing audio.
     */
    static boolean usesWindBurstImpact(double fallDistance) {
        return fallDistance >= WIND_BURST_IMPACT_MIN_FALL;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        clearState(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (event.getEntity() != null) {
            clearState(event.getEntity().getUniqueId());
        }
    }

    void clearState(UUID uuid) {
        if (uuid != null) {
            active.remove(uuid);
            cooldownUntil.remove(uuid);
            stopCountdown(uuid);
        }
    }

    void clearAll() {
        active.clear();
        cooldownUntil.clear();
        for (UUID uuid : countdownTasks.keySet()) {
            stopCountdown(uuid);
        }
    }

    void shutdown() {
        closed = true;
        clearAll();
    }
}
