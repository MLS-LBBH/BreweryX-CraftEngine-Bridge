package local.folia.bridge;

import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.depend.universalScheduler.scheduling.tasks.MyScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Q.E.D.'s timed single-use defensive counterpart to one-hit-kill.
 *
 * <p>{@code /brewery qedguard <player> <seconds>} prepares one
 * "proof of immortality" for an online player. During the window, the first
 * otherwise-lethal damage is cancelled, the player is healed to full health
 * and the ability is consumed. Re-granting only extends the expiry; it never
 * stacks extra uses. Void, world-border and administrative kill damage are
 * intentionally not prevented.</p>
 */
final class QedGuardManager implements Listener {
    static final int MIN_SECONDS = 1;
    static final int MAX_SECONDS = 60;
    static final int[] DEFAULT_QED_DURATIONS = {3, 6, 10};

    private final BridgeAddon addon;
    private final ConcurrentHashMap<UUID, Long> active = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, MyScheduledTask> countdownTasks = new ConcurrentHashMap<>();
    private volatile boolean closed;

    QedGuardManager(BridgeAddon addon) {
        this.addon = addon;
    }

    static int clampSeconds(int seconds) {
        return Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
    }

    /** An expiry equal to now is still active; only a later instant expires it. */
    static boolean expired(long expiresAtMillis, long nowMillis) {
        return nowMillis > expiresAtMillis;
    }

    /** Equal damage to current health is lethal. Zero health is never a live guard target. */
    static boolean isFatal(double finalDamage, double health) {
        return health > 0.0 && finalDamage >= health;
    }

    /**
     * Whole seconds shown in the action bar. The value is derived from the
     * wall-clock expiry rather than counting scheduler ticks, so server lag or
     * a changed tick rate cannot stretch the displayed countdown.
     */
    static int remainingSeconds(long expiresAtMillis, long nowMillis) {
        long remainingMillis = expiresAtMillis - nowMillis;
        if (remainingMillis <= 0L) {
            return 0;
        }
        return (int) ((remainingMillis + 999L) / 1000L);
    }

    boolean isEnabled() {
        return !closed;
    }

    int activeCount() {
        return active.size();
    }

    int grant(Player player, int seconds) {
        if (player == null || closed) {
            return 0;
        }
        int clamped = clampSeconds(seconds);
        long now = System.currentTimeMillis();
        long expiresAt = now + clamped * 1000L;
        long stored = active.merge(player.getUniqueId(), expiresAt, Math::max);
        ensureCountdown(player, player.getUniqueId());
        notifyReady(player, stored, now);
        return clamped;
    }

    /**
     * Keeps one entity-bound display task per guarded player. Re-granting
     * extends the shared expiry and reuses that task; it never creates a
     * second countdown. The task is always tied to the player via Folia's
     * entity scheduler, so sending action-bar packets stays region-safe.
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
                            "[Bridge] Q.E.D. guard countdown scheduler returned no task for " + player.getName());
                }
                return task;
            } catch (Throwable failure) {
                addon.getAddonLogger().warning("[Bridge] Q.E.D. guard countdown could not be scheduled for "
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
            stopCountdown(uuid);
            return;
        }
        // An expiry equal to now is still active by contract; show at least
        // one second for that instant. The next tick observes the expiry.
        int seconds = Math.max(1, remainingSeconds(expiresAt, now));
        try {
            showCountdown(player, seconds);
        } catch (Throwable ignored) {
            // A failed action-bar packet must not grant extra time or cancel the guard.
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
                // Cancellation is best-effort; the ticker also checks active state.
            }
        }
    }

    private static void showCountdown(Player player, int remainingSeconds) {
        player.sendActionBar(Component.text("证毕 · 不灭论证已就绪（剩余 " + remainingSeconds + " 秒）")
                .color(NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD));
    }

    private void notifyReady(Player player, long expiresAt, long now) {
        int remainingSeconds = Math.max(1, remainingSeconds(expiresAt, now));
        try {
            BreweryPlugin.getScheduler().runTask(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                try {
                    player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.55f);
                    showCountdown(player, remainingSeconds);
                } catch (Throwable ignored) {
                    // The guard is already recorded; optional feedback must not break it.
                }
            });
        } catch (Throwable ignored) {
            // Reads still enforce the expiry, so the guard works even without its cue.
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
            stopCountdown(uuid);
            return false;
        }
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (closed || !(event.getEntity() instanceof Player player)) {
            return;
        }
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.VOID
                || cause == EntityDamageEvent.DamageCause.WORLD_BORDER
                || cause == EntityDamageEvent.DamageCause.KILL) {
            return;
        }
        UUID uuid = player.getUniqueId();
        Long expiresAt = active.get(uuid);
        if (expiresAt == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (expired(expiresAt, now)) {
            active.remove(uuid, expiresAt);
            return;
        }
        double finalDamage = event.getFinalDamage();
        if (!isFatal(finalDamage, player.getHealth())) {
            return;
        }
        event.setCancelled(true);
        // Consume strictly once, atomically, before restoring the player.
        consumeAndRestore(player, cause.name(), finalDamage);
    }

    /**
     * Used by the bridge's own one-hit-kill finisher, which deliberately uses
     * vanilla GENERIC_KILL and therefore never reaches the damage listener.
     * Returns true only when an active guard was consumed for this victim.
     */
    boolean tryProtect(Player player, String cause, double preventedDamage) {
        if (player == null || closed) {
            return false;
        }
        UUID uuid = player.getUniqueId();
        Long expiresAt = active.get(uuid);
        if (expiresAt == null) {
            return false;
        }
        if (expired(expiresAt, System.currentTimeMillis())) {
            active.remove(uuid, expiresAt);
            stopCountdown(uuid);
            return false;
        }
        return consumeAndRestore(player, cause, preventedDamage);
    }

    private boolean consumeAndRestore(Player player, String cause, double finalDamage) {
        UUID uuid = player.getUniqueId();
        Long expiresAt = active.get(uuid);
        if (expiresAt == null || !active.remove(uuid, expiresAt)) {
            return false;
        }
        stopCountdown(uuid);
        try {
            player.setFireTicks(0);
            AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            double restored = maxHealth == null ? 20.0D : maxHealth.getValue();
            restored = Math.max(1.0D, restored);
            player.setHealth(restored);
            addon.getAddonLogger().info("[Bridge] Q.E.D. guard triggered: player=" + player.getName()
                    + ", cause=" + cause
                    + ", prevented_damage=" + String.format(Locale.ROOT, "%.2f", finalDamage)
                    + ", restored_health=" + String.format(Locale.ROOT, "%.2f", restored));
        } catch (Throwable failure) {
            addon.getAddonLogger().warning("[Bridge] Q.E.D. guard cancelled lethal damage for "
                    + player.getName() + " but could not fully restore health: " + failure.getMessage());
        }
        try {
            Location location = player.getLocation();
            if (location.getWorld() != null) {
                Location center = location.clone().add(0.0D, 1.0D, 0.0D);
                location.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,
                        center, 80, 0.7D, 1.0D, 0.7D, 0.25D);
                location.getWorld().spawnParticle(Particle.END_ROD,
                        center, 35, 0.45D, 0.8D, 0.45D, 0.06D);
                location.getWorld().playSound(location, Sound.ITEM_TOTEM_USE, 1.0f, 1.15f);
                location.getWorld().playSound(location, Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.5f);
            }
            player.sendActionBar(Component.text("证毕 · 此身即证明")
                    .color(NamedTextColor.GOLD)
                    .decorate(TextDecoration.BOLD));
        } catch (Throwable ignored) {
            // The lethal hit has already been prevented; cosmetics are best-effort.
        }
        return true;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        active.remove(uuid);
        stopCountdown(uuid);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (event.getEntity() != null) {
            UUID uuid = event.getEntity().getUniqueId();
            active.remove(uuid);
            stopCountdown(uuid);
        }
    }

    void clearState(UUID uuid) {
        if (uuid != null) {
            active.remove(uuid);
            stopCountdown(uuid);
        }
    }

    void clearAll() {
        active.clear();
        for (UUID uuid : countdownTasks.keySet()) {
            stopCountdown(uuid);
        }
    }

    void shutdown() {
        closed = true;
        clearAll();
    }
}
