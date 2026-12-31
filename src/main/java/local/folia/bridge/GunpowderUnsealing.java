package local.folia.bridge;

import com.dre.brewery.Brew;
import com.dre.brewery.BIngredients;
import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.events.brew.BrewModifyEvent;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.BrewingStand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional gunpowder unsealing for BreweryX sealed bottles.
 *
 * <p>BreweryX overwrites the original brew data when it seals a bottle. This
 * listener therefore keeps a copy of the original data at the SEAL event.
 * A later gunpowder operation can rebuild that exact pre-seal bottle. Bottles
 * sealed by an older version have no snapshot: they can only be partially
 * restored from the remaining recipe/quality/distilling fields, because their
 * ingredients, age and barrel wood were irreversibly discarded by BreweryX.</p>
 *
 * <p>All inventory work runs one tick later on the region that owns the
 * brewing stand. This also gives BreweryX's own HIGH-priority click handler
 * time to finish.</p>
 */
final class GunpowderUnsealing implements Listener {
    static final String CONFIG_FILE = "unseal.yml";
    private static final String DEFAULT_RESTORED = "&a火药解封完成：已恢复密封前的酒。";
    private static final String DEFAULT_PARTIAL = "&e火药已解除密封，但这是升级前密封的旧瓶：原料、年份和木桶记录已丢失，无法完整恢复。";
    private static final String DEFAULT_FAILED = "&c这瓶酒缺少可恢复的数据，无法解除密封。";

    enum Outcome {
        /** Original pre-seal brew data was restored, including ingredients and ageing. */
        FULL,
        /** Old sealed bottle: only the information BreweryX retained can be recovered. */
        PARTIAL,
        /** No usable recipe/data; the bottle and gunpowder are left alone. */
        FAILED
    }

    record RestoreResult(Outcome outcome, ItemStack item) {
    }

    private final BridgeAddon addon;
    private final File configFile;
    private final NamespacedKey brewDataKey;
    private final NamespacedKey snapshotKey;
    private volatile boolean enabled;
    private volatile boolean allowLegacy;
    private volatile String restoredMessage;
    private volatile String partialMessage;
    private volatile String failedMessage;
    private volatile boolean closed;

    GunpowderUnsealing(BridgeAddon addon) {
        this.addon = addon;
        addon.getAddonFileManager().generateFile(CONFIG_FILE);
        this.configFile = addon.getAddonFileManager().getFile(CONFIG_FILE);
        BreweryPlugin plugin = BreweryPlugin.getInstance();
        this.brewDataKey = new NamespacedKey(plugin, "brewdata");
        this.snapshotKey = new NamespacedKey(plugin, "bridge_unseal_original_v1");
        loadSettings(true);
    }

    void reloadSettings() {
        loadSettings(false);
    }

    private void loadSettings(boolean initial) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        enabled = config.getBoolean("enabled", true);
        allowLegacy = config.getBoolean("allow-legacy-unseal", true);
        restoredMessage = valueOr(config.getString("messages.restored"), DEFAULT_RESTORED);
        partialMessage = valueOr(config.getString("messages.partial"), DEFAULT_PARTIAL);
        failedMessage = valueOr(config.getString("messages.failed"), DEFAULT_FAILED);
        if (initial) {
            addon.getAddonLogger().info("Gunpowder unsealing " + (enabled ? "enabled" : "disabled")
                    + ": brewing stand + gunpowder, old sealed bottles="
                    + (allowLegacy ? "partial restore allowed" : "refused") + ", config=" + configFile.getPath());
            if (enabled && !allowLegacy) {
                addon.getAddonLogger().info("Only bottles sealed while this addon is enabled carry a full restore snapshot.");
            }
        }
    }

    private static String valueOr(String value, String fallback) {
        return value == null ? fallback : value;
    }

    void shutdown() {
        closed = true;
    }

    NamespacedKey brewDataKey() {
        return brewDataKey;
    }

    NamespacedKey snapshotKey() {
        return snapshotKey;
    }

    /**
     * Called after BreweryX has rewritten the bottle's lore/flags, but before
     * it overwrites the old brewdata PDC entry with the stripped state.
     * Cancellation is checked explicitly because other MONITOR listeners may
     * still cancel the event after us.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrewModified(BrewModifyEvent event) {
        if (closed || !enabled || event.isCancelled() || event.getType() != BrewModifyEvent.Type.SEAL) {
            return;
        }
        if (!(event.getItemMeta() instanceof PotionMeta meta)) {
            return;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        byte[] raw = pdc.get(brewDataKey, PersistentDataType.BYTE_ARRAY);
        if (raw == null || raw.length == 0 || pdc.has(snapshotKey, PersistentDataType.BYTE_ARRAY)) {
            return;
        }
        pdc.set(snapshotKey, PersistentDataType.BYTE_ARRAY, raw.clone());
        // BrewEvent only exposes the mutable ItemMeta reference. Brew.seal()
        // saves this same meta back to the ItemStack after the event returns,
        // so no setItemMeta method is needed (or exists) on the event.
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!active()) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (top instanceof BrewerInventory) {
            scheduleCheck(top, event.getWhoClicked());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!active()) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (top instanceof BrewerInventory) {
            scheduleCheck(top, event.getWhoClicked());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent event) {
        if (!active()) {
            return;
        }
        Inventory destination = event.getDestination();
        if (destination instanceof BrewerInventory) {
            scheduleCheck(destination, null);
        }
    }

    private boolean active() {
        return !closed && enabled;
    }

    private void scheduleCheck(Inventory inventory, HumanEntity actor) {
        Location location = inventory.getLocation();
        if (location == null || location.getWorld() == null) {
            return;
        }
        Location stable = location.toLocation(location.getWorld());
        Player player = actor instanceof Player p ? p : null;
        addon.getScheduler().runTask(stable, () -> process(stable, player));
    }

    /**
     * Runs on the brewing stand's region one tick after the inventory change.
     * One gunpowder unseals every sealed bottle in the three potion slots.
     */
    private void process(Location location, Player player) {
        if (!active()) {
            return;
        }
        World world = location.getWorld();
        if (world == null || !world.isChunkLoaded(Math.floorDiv(location.getBlockX(), 16),
                Math.floorDiv(location.getBlockZ(), 16))) {
            return;
        }
        BlockState state = location.getBlock().getState();
        if (!(state instanceof BrewingStand stand)) {
            return;
        }
        BrewerInventory inventory = stand.getInventory();
        ItemStack ingredient = inventory.getItem(3);
        if (ingredient == null || ingredient.getType() != Material.GUNPOWDER) {
            return;
        }

        List<Integer> sealedSlots = new ArrayList<>(3);
        for (int slot = 0; slot < 3; slot++) {
            if (isSealedBottle(inventory.getItem(slot))) {
                sealedSlots.add(slot);
            }
        }
        if (sealedSlots.isEmpty()) {
            return;
        }

        int full = 0;
        int partial = 0;
        int failed = 0;
        for (int slot : sealedSlots) {
            ItemStack bottle = inventory.getItem(slot);
            RestoreResult result = restore(bottle);
            if (result.outcome() == Outcome.FAILED || result.item() == null) {
                failed++;
                continue;
            }
            if (result.outcome() == Outcome.FULL) {
                full++;
            } else {
                partial++;
            }
            inventory.setItem(slot, result.item());
        }
        if (full + partial == 0) {
            if (player != null) {
                sendMessage(player, failedMessage);
            }
            return;
        }

        // Empty the ingredient slot rather than leaving extra gunpowder behind:
        // vanilla must not immediately start a second brewing animation.
        ItemStack remaining = ingredient.clone();
        int left = remaining.getAmount() - 1;
        inventory.setItem(3, null);
        stand.setBrewingTime(0);
        stand.update();
        if (left > 0) {
            remaining.setAmount(left);
            returnItem(player, location, remaining);
        }

        if (player != null) {
            if (full > 0) {
                sendMessage(player, restoredMessage);
            }
            if (partial > 0) {
                sendMessage(player, partialMessage);
            }
            if (failed > 0) {
                sendMessage(player, failedMessage);
            }
        }
        addon.getAddonLogger().info("Gunpowder unseal: full=" + full + ", partial=" + partial
                + ", failed=" + failed + (player == null ? "" : ", player=" + player.getName()));
    }

    /**
     * An empty bottle slot reads as null on Folia; Brew.get(null) throws before
     * it can return null. Reject empty and non-potion slots before calling it.
     */
    static boolean isSealedBottle(ItemStack bottle) {
        if (bottle == null || bottle.getType() != Material.POTION) {
            return false;
        }
        Brew brew = Brew.get(bottle);
        return brew != null && brew.isStripped();
    }

    private void returnItem(Player player, Location location, ItemStack remaining) {
        if (player != null && player.isOnline()) {
            Map<Integer, ItemStack> overflow = new HashMap<>(player.getInventory().addItem(remaining));
            World world = location.getWorld();
            if (world != null) {
                for (ItemStack stack : overflow.values()) {
                    world.dropItemNaturally(location.clone().add(0.5, 1.0, 0.5), stack);
                }
            }
            return;
        }
        World world = location.getWorld();
        if (world != null) {
            world.dropItemNaturally(location.clone().add(0.5, 1.0, 0.5), remaining);
        }
    }

    /**
     * Unseals one item in memory. Used by the live brewing stand handler and
     * by /brewery bridgecheck; it does not consume gunpowder itself.
     */
    RestoreResult restore(ItemStack sealed) {
        if (sealed == null || sealed.getType() != Material.POTION || sealed.getItemMeta() == null) {
            return new RestoreResult(Outcome.FAILED, null);
        }
        ItemMeta itemMeta = sealed.getItemMeta();
        Brew sealedBrew = Brew.get(sealed);
        if (itemMeta == null || sealedBrew == null || !sealedBrew.isStripped()) {
            return new RestoreResult(Outcome.FAILED, null);
        }
        byte[] snapshot = itemMeta.getPersistentDataContainer().get(snapshotKey, PersistentDataType.BYTE_ARRAY);
        if (snapshot != null && snapshot.length > 0) {
            ItemStack full = restoreFromSnapshot(sealed, snapshot);
            if (full != null) {
                return new RestoreResult(Outcome.FULL, full);
            }
        }
        if (allowLegacy) {
            ItemStack partial = restoreLegacy(sealedBrew);
            if (partial != null) {
                return new RestoreResult(Outcome.PARTIAL, partial);
            }
        }
        return new RestoreResult(Outcome.FAILED, null);
    }

    private ItemStack restoreFromSnapshot(ItemStack sealed, byte[] snapshot) {
        try {
            ItemStack working = sealed.clone();
            ItemMeta meta = working.getItemMeta();
            if (!(meta instanceof PotionMeta)) {
                return null;
            }
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.remove(snapshotKey);
            pdc.set(brewDataKey, PersistentDataType.BYTE_ARRAY, snapshot.clone());
            working.setItemMeta(meta);
            Brew original = Brew.get(working);
            if (original == null || original.isStripped() || original.getCurrentRecipe() == null) {
                return null;
            }
            ItemStack rebuilt = original.createItem(null, false, null);
            if (rebuilt == null || rebuilt.getType() != Material.POTION) {
                return null;
            }
            return rebuilt;
        } catch (RuntimeException ex) {
            addon.getAddonLogger().warning("Could not restore a sealed bottle from its snapshot: "
                    + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            return null;
        }
    }

    /**
     * BreweryX discarded ingredients, ageing and barrel wood before the seal
     * was saved. This restores the remaining recipe, quality, alcohol and
     * distill progress into a usable unsealed bottle, and nothing more.
     */
    private ItemStack restoreLegacy(Brew sealedBrew) {
        try {
            Brew legacy = sealedBrew.clone();
            if (legacy.getCurrentRecipe() == null) {
                return null;
            }
            legacy.setStripped(false);
            legacy.setImmutable(false);
            legacy.setUnlabeled(false);
            if (legacy.getIngredients() == null) {
                legacy.setIngredients(new BIngredients());
            }
            ItemStack rebuilt = legacy.createItem(null, false, null);
            if (rebuilt == null || rebuilt.getType() != Material.POTION) {
                return null;
            }
            return rebuilt;
        } catch (RuntimeException ex) {
            addon.getAddonLogger().warning("Could not partially restore an old sealed bottle: "
                    + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            return null;
        }
    }

    private static void sendMessage(Player player, String message) {
        player.sendMessage(ChatColor.translateAlternateColorCodes('&', message));
    }
}
