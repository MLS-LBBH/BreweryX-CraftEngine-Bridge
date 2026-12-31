package local.folia.bridge;

import com.dre.brewery.Brew;
import com.dre.brewery.BIngredients;
import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.events.brew.BrewModifyEvent;
import com.dre.brewery.recipe.BRecipe;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.BrewingStand;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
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
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
    private static final String DEFAULT_SAVE_FAILED = "&c酿造台状态保存失败，解封已取消，药水和火药均未消耗，请重试。";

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
    private volatile boolean consumeGunpowder;
    private volatile boolean sendMessages;
    private volatile String restoredMessage;
    private volatile String partialMessage;
    private volatile String failedMessage;
    private volatile String saveFailedMessage;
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
        consumeGunpowder = config.getBoolean("consume-gunpowder", false);
        sendMessages = config.getBoolean("send-messages", false);
        restoredMessage = valueOr(config.getString("messages.restored"), DEFAULT_RESTORED);
        partialMessage = valueOr(config.getString("messages.partial"), DEFAULT_PARTIAL);
        failedMessage = valueOr(config.getString("messages.failed"), DEFAULT_FAILED);
        saveFailedMessage = valueOr(config.getString("messages.save-failed"), DEFAULT_SAVE_FAILED);
        if (initial) {
            addon.getAddonLogger().info("Gunpowder unsealing " + (enabled ? "enabled" : "disabled")
                    + ": brewing stand + gunpowder, old sealed bottles="
                    + (allowLegacy ? "partial restore allowed" : "refused")
                    + ", consume-gunpowder=" + consumeGunpowder
                    + ", send-messages=" + sendMessages
                    + ", config=" + configFile.getPath());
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

    boolean isEnabled() {
        return active();
    }

    /**
     * Gunpowder is a reusable catalyst by default. The legacy single-use mode
     * remains available through {@code consume-gunpowder: true}.
     */
    static int gunpowderToReturn(int originalAmount, boolean consumeOne) {
        if (originalAmount <= 0) {
            return 0;
        }
        return consumeOne ? originalAmount - 1 : originalAmount;
    }

    int gunpowderToReturn(int originalAmount) {
        return gunpowderToReturn(originalAmount, consumeGunpowder);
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
    private boolean process(Location location, Player player) {
        return process(location, player, true);
    }

    private boolean process(Location location, Player player, boolean requireEnabled) {
        if (requireEnabled && !active()) {
            return false;
        }
        World world = location.getWorld();
        if (world == null || !world.isChunkLoaded(Math.floorDiv(location.getBlockX(), 16),
                Math.floorDiv(location.getBlockZ(), 16))) {
            return false;
        }
        BlockState state = location.getBlock().getState();
        if (!(state instanceof BrewingStand stand)) {
            return false;
        }
        // CraftBrewingStand#getInventory() returns the LIVE block entity, while
        // stand.update() writes this state's original SNAPSHOT back. Editing the
        // live inventory and then calling update() rolls back the edit, yet it
        // previously still refunded the gunpowder (an item-duplication bug).
        // Edit only the state's own snapshot, then commit that snapshot once.
        BrewerInventory inventory = stand.getSnapshotInventory();
        ItemStack ingredient = inventory.getItem(3);
        if (ingredient == null || ingredient.getType() != Material.GUNPOWDER) {
            return false;
        }

        List<Integer> sealedSlots = new ArrayList<>(3);
        for (int slot = 0; slot < 3; slot++) {
            if (isSealedBottle(inventory.getItem(slot))) {
                sealedSlots.add(slot);
            }
        }
        if (sealedSlots.isEmpty()) {
            return false;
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
            if (player != null && sendMessages) {
                sendMessage(player, failedMessage);
            }
            return false;
        }

        // Always clear the ingredient slot in the committed snapshot so vanilla
        // cannot start a normal brew. In the default reusable mode the entire
        // original stack is returned after the save commits.
        ItemStack returned = ingredient.clone();
        int returnCount = gunpowderToReturn(returned.getAmount());
        inventory.setItem(3, null);
        stand.setBrewingTime(0);
        boolean saved;
        try {
            saved = stand.update();
        } catch (RuntimeException ex) {
            addon.getAddonLogger().warning("Could not save brewing stand while unsealing: "
                    + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            saved = false;
        }
        if (!saved) {
            // Nothing was copied to the live stand yet, so do not consume or
            // refund anything. In particular, never give gunpowder back when
            // the inventory write did not commit.
            addon.getAddonLogger().warning("Gunpowder unseal cancelled: brewing stand update did not commit"
                    + (player == null ? "" : ", player=" + player.getName()));
            if (player != null && sendMessages) {
                sendMessage(player, saveFailedMessage);
            }
            return false;
        }
        if (returnCount > 0) {
            returned.setAmount(returnCount);
            returnItem(player, location, returned);
        }

        if (player != null && sendMessages) {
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
                + ", failed=" + failed + ", gunpowder-returned=" + returnCount
                + (player == null ? "" : ", player=" + player.getName()));
        return true;
    }

    /**
     * Optional destructive diagnostic: /brewery bridgecheck live-unseal
     *
     * <p>Unlike the in-memory checks, this places a temporary brewing stand in
     * an air block above the first world's spawn, performs the real BlockState
     * snapshot -> inventory -> update cycle, and inspects the LIVE inventory
     * afterwards. It catches exactly the class of bug where an in-memory
     * restore succeeds but update() rolls the live inventory back. It works
     * even while unsealing is disabled, and always restores the test block.</p>
     */
    void runLiveSnapshotProbe(CommandSender sender) {
        final int[] tally = {0, 0};
        try {
            BRecipe recipe = BRecipe.getById("vegetable_juice");
            if (recipe == null) {
                sender.sendMessage("[Bridge][live-probe] SKIP: sample recipe vegetable_juice is not loaded.");
                return;
            }
            Brew original = new Brew(9, 3, recipe, new BIngredients());
            original.setAgeTime(1.5f);
            original.setWood(com.dre.brewery.BarrelWoodType.OAK);
            ItemStack bottle = original.createItem(null, false, null);
            byte[] raw = rawBrewData(bottle);
            original.seal(bottle, null);
            // Normally our SEAL listener saved this already while unsealing is
            // enabled. While disabled, add the same snapshot to the fixture.
            if (!isEnabled() && raw != null && raw.length > 0 && snapshotOfMeta(bottle) == null) {
                PotionMeta meta = (PotionMeta) bottle.getItemMeta();
                meta.getPersistentDataContainer().set(snapshotKey, PersistentDataType.BYTE_ARRAY, raw.clone());
                bottle.setItemMeta(meta);
            }
            if (!isSealedBottle(bottle) || snapshotOfMeta(bottle) == null) {
                sender.sendMessage("[Bridge][live-probe] FAIL: could not construct a sealed snapshot bottle.");
                addon.getAddonLogger().warning("live unseal probe: fixture creation failed");
                return;
            }
            World world = org.bukkit.Bukkit.getWorlds().get(0);
            Location spawn = world.getSpawnLocation();
            Location probe = new Location(world, spawn.getBlockX() + 0.5,
                    world.getMaxHeight() - 10, spawn.getBlockZ() + 0.5);
            sender.sendMessage("[Bridge][live-probe] queued at " + world.getName() + " "
                    + probe.getBlockX() + "," + probe.getBlockY() + "," + probe.getBlockZ()
                    + " (temporary block; auto-cleanup)");
            addon.getScheduler().runTask(probe, () -> executeLiveSnapshotProbe(sender, probe, bottle, tally));
        } catch (Throwable t) {
            sender.sendMessage("[Bridge][live-probe] ERROR: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            addon.getAddonLogger().warning("live unseal probe fixture error: " + t);
        }
    }

    private byte[] snapshotOfMeta(ItemStack bottle) {
        if (bottle == null || !(bottle.getItemMeta() instanceof PotionMeta meta)) {
            return null;
        }
        return meta.getPersistentDataContainer().get(snapshotKey, PersistentDataType.BYTE_ARRAY);
    }

    private byte[] rawBrewData(ItemStack bottle) {
        if (bottle == null || !(bottle.getItemMeta() instanceof PotionMeta meta)) {
            return null;
        }
        return meta.getPersistentDataContainer().get(brewDataKey, PersistentDataType.BYTE_ARRAY);
    }

    private void executeLiveSnapshotProbe(CommandSender sender, Location location, ItemStack sealedBottle, int[] tally) {
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        Block block = location.getBlock();
        BlockData originalData = block.getBlockData();
        boolean modifiedBlock = false;
        Set<UUID> oldItems = new HashSet<>();
        Location center = location.clone().add(0.0, 1.0, 0.0);
        for (Entity e : world.getNearbyEntities(center, 2.5, 2.5, 2.5)) {
            if (e instanceof Item) {
                oldItems.add(e.getUniqueId());
            }
        }
        try {
            if (!originalData.getMaterial().isAir()) {
                failLive(sender, tally, "test location is not an air block; nothing was changed");
                return;
            }
            block.setBlockData(org.bukkit.Bukkit.createBlockData(Material.BREWING_STAND), false);
            modifiedBlock = true;
            BlockState initialState = block.getState();
            if (!(initialState instanceof BrewingStand armed)) {
                failLive(sender, tally, "placed block did not yield a BrewingStand state");
                return;
            }
            BrewerInventory armedInv = armed.getSnapshotInventory();
            armedInv.setItem(0, sealedBottle.clone());
            armedInv.setItem(1, null);
            armedInv.setItem(2, null);
            armedInv.setItem(3, new ItemStack(Material.GUNPOWDER, 3));
            armed.setBrewingTime(400);
            liveExpect(sender, tally, "fixture armed with a sealed bottle and 3 gunpowder", armed.update());
            BrewingStand before = (BrewingStand) block.getState();
            liveExpect(sender, tally, "live stand before unseal: sealed bottle present",
                    isSealedBottle(before.getSnapshotInventory().getItem(0)));
            liveExpect(sender, tally, "live stand before unseal: gunpowder x3 present",
                    isMaterial(before.getSnapshotInventory().getItem(3), Material.GUNPOWDER, 3));

            boolean committed = process(location, null, false);
            liveExpect(sender, tally, "unseal reports commit=true", committed);

            BrewingStand after = (BrewingStand) block.getState();
            BrewerInventory afterInv = after.getSnapshotInventory();
            ItemStack afterBottle = afterInv.getItem(0);
            Brew afterBrew = afterBottle == null ? null : Brew.get(afterBottle);
            liveExpect(sender, tally, "LIVE slot 0 no longer contains a sealed bottle", !isSealedBottle(afterBottle));
            liveExpect(sender, tally, "LIVE slot 0 is the restored vegetable_juice",
                    afterBrew != null && afterBrew.getCurrentRecipe() != null
                            && "vegetable_juice".equalsIgnoreCase(afterBrew.getCurrentRecipe().getId()));
            liveExpect(sender, tally, "restored bottle keeps quality=9 and snapshot is consumed",
                    afterBrew != null && afterBrew.getQuality() == 9 && snapshotOfMeta(afterBottle) == null);
            liveExpect(sender, tally, "LIVE ingredient slot is empty (not rolled back)", afterInv.getItem(3) == null);
            liveExpect(sender, tally, "LIVE brew time is reset to 0", after.getBrewingTime() == 0);

            int expectedReturn = gunpowderToReturn(3);
            int dropped = 0;
            for (Entity e : world.getNearbyEntities(center, 2.5, 2.5, 2.5)) {
                if (e instanceof Item item && !oldItems.contains(e.getUniqueId())) {
                    ItemStack stack = item.getItemStack();
                    if (stack.getType() == Material.GUNPOWDER) {
                        dropped += stack.getAmount();
                    }
                }
            }
            liveExpect(sender, tally, "gunpowder returned=" + expectedReturn
                            + " of 3 (consume=" + consumeGunpowder + "); ingredient slot stays clear",
                    dropped == expectedReturn
                            && (afterInv.getItem(3) == null || afterInv.getItem(3).getType() != Material.GUNPOWDER));
        } catch (Throwable t) {
            failLive(sender, tally, "exception " + t.getClass().getSimpleName() + ": " + t.getMessage());
            addon.getAddonLogger().warning("live unseal probe error: " + t);
        } finally {
            // Clear the test stand before removing it, even when an assertion
            // fails. Never leave potion/gunpowder item entities at spawn.
            try {
                if (modifiedBlock) {
                    BlockState state = block.getState();
                    if (state instanceof BrewingStand stand) {
                        BrewerInventory inv = stand.getSnapshotInventory();
                        for (int slot = 0; slot <= 3; slot++) {
                            inv.setItem(slot, null);
                        }
                        stand.setBrewingTime(0);
                        stand.update();
                    }
                    block.setBlockData(originalData, false);
                }
            } catch (Throwable cleanupError) {
                addon.getAddonLogger().warning("live unseal probe block cleanup failed: " + cleanupError);
            }
            try {
                for (Entity e : world.getNearbyEntities(center, 2.5, 2.5, 2.5)) {
                    if (e instanceof Item && !oldItems.contains(e.getUniqueId())) {
                        e.remove();
                    }
                }
            } catch (Throwable cleanupError) {
                addon.getAddonLogger().warning("live unseal probe drop cleanup failed: " + cleanupError);
            }
            String cleanupState;
            try {
                cleanupState = "block=" + block.getType() + ", nearbyItems="
                        + world.getNearbyEntities(center, 2.5, 2.5, 2.5).size();
            } catch (Throwable cleanupError) {
                cleanupState = "unavailable (" + cleanupError.getClass().getSimpleName() + ")";
            }
            sender.sendMessage("[Bridge][live-probe] 完成: " + tally[0] + " 通过, " + tally[1] + " 失败");
            addon.getAddonLogger().info("live unseal probe completed: passed=" + tally[0] + ", failed=" + tally[1]);
            addon.getAddonLogger().info("live unseal probe cleanup: " + cleanupState);
        }
    }

    private static boolean isMaterial(ItemStack item, Material type, int amount) {
        return item != null && item.getType() == type && item.getAmount() == amount;
    }

    private static void liveExpect(CommandSender sender, int[] tally, String label, boolean ok) {
        if (ok) {
            tally[0]++;
        } else {
            tally[1]++;
        }
        sender.sendMessage("[Bridge][live-probe] " + (ok ? "PASS " : "FAIL ") + label);
    }

    private static void failLive(CommandSender sender, int[] tally, String label) {
        liveExpect(sender, tally, label, false);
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
