package local.folia.bridge;

import com.dre.brewery.BCauldron;
import com.dre.brewery.api.addons.AddonFileManager;
import com.dre.brewery.api.events.IngedientAddEvent;
import com.dre.brewery.depend.universalScheduler.scheduling.tasks.MyScheduledTask;
import com.dre.brewery.utility.MaterialUtil;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.io.File;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional, display-only cauldron clock based on BreweryX's real cooking state.
 *
 * <p>BreweryX only prints its whole-minute state when it is greater than one. This
 * listener keeps the real state authoritative, shows it from one minute when requested,
 * and measures the seconds elapsed within the current BreweryX minute. A small
 * region-local task observes each active cauldron every five ticks; it never writes
 * BreweryX's state, recipes, brewing data or language files.</p>
 */
final class CauldronClock implements Listener {
    static final String CONFIG_FILE = "clock.yml";

    private static final long DUPLICATE_EVENT_WINDOW_NANOS = 75_000_000L; // 75 ms
    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final long POLL_PERIOD_TICKS = 5L;
    private static final String DEFAULT_WAITING = "&e这口锅才刚刚烧开。";
    private static final String DEFAULT_MINUTES = "&e这口锅已经炖了 &6%minutes% &e分钟了。";
    private static final String DEFAULT_SECONDS = "&e这口锅已经炖了 &6%minutes% &e分 &6%seconds% &e秒。";

    private final BridgeAddon addon;
    private final File configFile;
    private final ConcurrentHashMap<UUID, ClockSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> lastDisplayNanos = new ConcurrentHashMap<>();

    private volatile boolean enabled;
    private volatile boolean startAtOneMinute;
    private volatile boolean showSeconds;
    private volatile String waitingMessage;
    private volatile String minutesMessage;
    private volatile String secondsMessage;
    private volatile boolean closed;

    CauldronClock(BridgeAddon addon) {
        this.addon = addon;
        AddonFileManager files = addon.getAddonFileManager();
        files.generateFile(CONFIG_FILE);
        this.configFile = files.getFile(CONFIG_FILE);
        loadSettings(true);
    }

    /**
     * Reloads display options from disk without resetting active timers.
     */
    void reloadSettings() {
        loadSettings(false);
    }

    private void loadSettings(boolean initial) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        enabled = config.getBoolean("enabled", true);
        startAtOneMinute = config.getBoolean("start-at-one-minute", true);
        showSeconds = config.getBoolean("show-seconds", true);
        waitingMessage = valueOr(config.getString("waiting-message"), DEFAULT_WAITING);
        minutesMessage = valueOr(config.getString("minutes-message"), DEFAULT_MINUTES);
        secondsMessage = valueOr(config.getString("seconds-message"), DEFAULT_SECONDS);

        String summary = "Cauldron clock " + (enabled ? "enabled" : "disabled")
                + ": starts at " + (startAtOneMinute ? "1 minute" : "2 minutes (BreweryX default threshold)")
                + ", " + (showSeconds ? "seconds precision" : "whole minutes")
                + ", config=" + configFile.getPath();
        if (initial) {
            addon.getAddonLogger().info(summary);
        }
    }

    private static String valueOr(String value, String fallback) {
        return value == null ? fallback : value;
    }

    /**
     * Registers a cauldron when BreweryX accepts its first ingredient. A new cauldron
     * gets a new UUID; adding more ingredients to the same cauldron keeps it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIngredientAdded(IngedientAddEvent event) {
        if (closed) {
            return;
        }
        BCauldron cauldron = event.getCauldron();
        if (cauldron.getState() != 0) {
            return;
        }
        UUID id = cauldron.getId();
        if (id == null || sessions.containsKey(id)) {
            return;
        }
        Location location = event.getBlock().getLocation().clone();
        ClockSession session = new ClockSession(id, location, System.nanoTime());
        if (sessions.putIfAbsent(id, session) == null) {
            startMonitor(session);
        }
    }

    private void startMonitor(ClockSession session) {
        MyScheduledTask task = addon.getScheduler().runTaskTimer(session.location, () -> pollSession(session),
                POLL_PERIOD_TICKS, POLL_PERIOD_TICKS);
        session.monitorTask = task;
    }

    /**
     * Runs on the region owning the cauldron. The polling time is measured with
     * System.nanoTime(), so server tick timing only determines observation jitter
     * (at most five ticks) and never changes BreweryX's own minute counter.
     */
    private void pollSession(ClockSession session) {
        if (closed) {
            stopSession(session);
            return;
        }
        BCauldron cauldron = liveCauldron(session);
        if (cauldron == null || cauldron.getId() == null || !cauldron.getId().equals(session.id)) {
            stopSession(session);
            return;
        }
        session.observe(cauldron.getState(), isHeated(session.location), System.nanoTime());
    }

    private BCauldron liveCauldron(ClockSession session) {
        World world = session.location.getWorld();
        if (world == null || !world.isChunkLoaded(Math.floorDiv(session.location.getBlockX(), 16),
                Math.floorDiv(session.location.getBlockZ(), 16))) {
            return null;
        }
        return BCauldron.get(session.location.getBlock());
    }

    private static boolean isHeated(Location location) {
        Block block = location.getBlock();
        return MaterialUtil.isWaterCauldron(block.getType())
                && MaterialUtil.isCauldronHeatSource(block.getRelative(BlockFace.DOWN));
    }

    private void stopSession(ClockSession session) {
        sessions.remove(session.id, session);
        MyScheduledTask task = session.monitorTask;
        if (task != null) {
            task.cancel();
        }
    }

    /**
     * Replaces BreweryX's clock message only when this add-on has an active session
     * for the clicked cauldron. Everything else keeps BreweryX's original handling.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClockClick(PlayerInteractEvent event) {
        if (closed || !enabled || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block == null || player.isSneaking()
                || !MaterialUtil.isWaterCauldron(block.getType())
                || event.getMaterial() != Material.CLOCK) {
            return;
        }
        // Leave BreweryX's own permission error, empty-cauldron handling, and messages
        // untouched when there is no active recorded session.
        if (!player.hasPermission("brewery.cauldron.time")) {
            return;
        }
        BCauldron cauldron = BCauldron.get(block);
        if (cauldron == null) {
            return;
        }
        ClockSession session = sessions.get(cauldron.getId());
        if (session == null) {
            return;
        }

        // A right-click can produce both a main-hand and an off-hand event. BreweryX's
        // clock branch sends one message per event; suppress the duplicate while cancelling
        // each handled event so the original HIGH-priority clock handler does not also run.
        long now = System.nanoTime();
        Long previous = lastDisplayNanos.put(player.getUniqueId(), now);
        if (previous != null && now - previous < DUPLICATE_EVENT_WINDOW_NANOS) {
            event.setCancelled(true);
            return;
        }

        // Refresh from BreweryX here as well, so a click between two polls still observes
        // the exact whole-minute state immediately.
        session.observe(cauldron.getState(), isHeated(block.getLocation()), now);
        int minutes = session.state;
        long secondsWithinMinute = session.secondsWithinMinute(now);
        long thresholdMinutes = startAtOneMinute ? 1L : 2L;
        String rendered;
        if (minutes < thresholdMinutes) {
            rendered = waitingMessage;
        } else if (showSeconds) {
            rendered = renderSeconds(secondsMessage, minutes, secondsWithinMinute);
        } else {
            rendered = renderMinutes(minutesMessage, minutes, 0L);
        }
        if (!rendered.isEmpty()) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', rendered));
        }
        event.setCancelled(true);
    }

    /**
     * Formats a whole-minute message. The minute value is BreweryX's real cooking
     * state, not a separate wall-clock estimate.
     */
    static String renderMinutes(String template, long minutes, long secondsWithinMinute) {
        long safeMinutes = Math.max(0L, minutes);
        long safeSeconds = Math.max(0L, Math.min(59L, secondsWithinMinute));
        return template
                .replace("%minutes%", Long.toString(safeMinutes))
                .replace("%total_seconds%", Long.toString(safeMinutes * 60L + safeSeconds));
    }

    /**
     * Formats a message with completed BreweryX minutes and the seconds observed in
     * the current minute (00..59).
     */
    static String renderSeconds(String template, long minutes, long secondsWithinMinute) {
        return renderMinutes(template, minutes, secondsWithinMinute)
                .replace("%seconds%", String.format(Locale.ROOT, "%02d", Math.max(0L, Math.min(59L, secondsWithinMinute))));
    }

    /**
     * Snapshots are deliberately not stored in a separate timer file: BreweryX's
     * own persisted cooking state is authoritative across reloads and restarts.
     */
    void shutdown() {
        closed = true;
        for (ClockSession session : sessions.values()) {
            MyScheduledTask task = session.monitorTask;
            if (task != null) {
                task.cancel();
            }
        }
        sessions.clear();
        lastDisplayNanos.clear();
    }

    private static final class ClockSession {
        private final UUID id;
        private final Location location;
        private final Object lock = new Object();
        private MyScheduledTask monitorTask;
        private int state;
        private long observedAtNanos;
        private long progressMillis;

        private ClockSession(UUID id, Location location, long nowNanos) {
            this.id = id;
            this.location = location;
            this.observedAtNanos = nowNanos;
        }

        /**
         * Synchronizes the displayed minute with BreweryX. The fractional progress is
         * accumulated only while the cauldron is heated and resets whenever BreweryX's
         * state changes. Caps the display at :59 rather than inventing a minute that
         * BreweryX has not yet credited.
         */
        private void observe(int newState, boolean heated, long nowNanos) {
            synchronized (lock) {
                long deltaMillis = Math.max(0L, (nowNanos - observedAtNanos) / NANOS_PER_MILLI);
                observedAtNanos = nowNanos;
                if (newState != state) {
                    state = Math.max(0, newState);
                    progressMillis = 0L;
                } else if (heated) {
                    progressMillis = Math.min(59_999L, progressMillis + Math.min(deltaMillis, 5_000L));
                }
            }
        }

        private long secondsWithinMinute(long nowNanos) {
            synchronized (lock) {
                // No wall-clock accumulation happens here: the last heated observation wins.
                return Math.min(59L, progressMillis / 1000L);
            }
        }
    }
}
