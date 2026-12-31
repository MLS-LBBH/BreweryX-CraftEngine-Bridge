package local.folia.bridge;

import com.dre.brewery.Brew;
import com.dre.brewery.api.events.brew.BrewModifyEvent;
import com.dre.brewery.configuration.ConfigManager;
import com.dre.brewery.configuration.files.Lang;
import com.dre.brewery.lore.BrewLore;
import com.dre.brewery.recipe.BRecipe;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;

import java.io.File;

/**
 * Optional half-year display for BreweryX barrel ageing.
 *
 * <p>Only the rendered age line is changed. The real BreweryX age, recipe
 * quality, timing and the stored brew data remain untouched. BreweryX itself
 * uses whole years after one year; this listener adds the half-year steps
 * from 0.5 through 200.5 and leaves the original 201+ label alone.</p>
 */
final class AgingDisplay implements Listener {
    static final String CONFIG_FILE = "aging.yml";
    private static final float FIRST_HALF_YEAR = 0.5f;
    private static final float ORIGINAL_HUNDREDS_YEAR_THRESHOLD = 201.0f;

    private final BridgeAddon addon;
    private final File configFile;
    private volatile boolean enabled;
    private volatile boolean closed;

    AgingDisplay(BridgeAddon addon) {
        this.addon = addon;
        addon.getAddonFileManager().generateFile(CONFIG_FILE);
        this.configFile = addon.getAddonFileManager().getFile(CONFIG_FILE);
        loadSettings(true);
    }

    void reloadSettings() {
        loadSettings(false);
    }

    private void loadSettings(boolean initial) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        enabled = config.getBoolean("enabled", true);
        if (initial) {
            addon.getAddonLogger().info("Aging display " + (enabled ? "enabled" : "disabled")
                    + ": 0.5-year steps from 0.5 through 200.5, display-only, config="
                    + configFile.getPath());
        }
    }

    void shutdown() {
        closed = true;
    }

    /**
     * Returns the numeric part to show for a BreweryX age time in years.
     * Returns {@code null} where the original display should be left alone:
     * below 0.5 years, at 201 years or above, and for non-finite values.
     *
     * <p>Whole-year results are returned for self-check purposes. During an
     * update only fractional results are applied, because BreweryX already
     * renders whole years (and localises its "one year" wording itself).</p>
     */
    static String halfYearNumber(float age) {
        if (!Float.isFinite(age) || age < FIRST_HALF_YEAR || age >= ORIGINAL_HUNDREDS_YEAR_THRESHOLD) {
            return null;
        }
        // A small tolerance avoids a half-year tick being delayed by float drift.
        long halfYears = (long) Math.floor((double) age * 2.0 + 0.0001);
        if (halfYears < 1) {
            return null;
        }
        long whole = halfYears / 2;
        return (halfYears & 1L) == 0 ? Long.toString(whole) : whole + ".5";
    }

    private static boolean needsHalfYearOverride(float age) {
        String value = halfYearNumber(age);
        return value != null && value.indexOf('.') >= 0;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrewModified(BrewModifyEvent event) {
        if (closed || !enabled || event.getType() != BrewModifyEvent.Type.AGE) {
            return;
        }
        if (event.getItemMeta() instanceof PotionMeta meta) {
            updateAgeLine(event.getBrew(), meta);
        }
    }

    /**
     * BreweryX converts coloured barrel lore back to the plain inventory form
     * right after ageing an item in a removed barrel, dropped item or barrel
     * inventory click. These handlers restore only our fractional age line
     * after that conversion; they never alter ingredients or BreweryX data.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (closed || !enabled) {
            return;
        }
        ItemStack current = event.getCurrentItem();
        if (normalize(current)) {
            event.setCurrentItem(current);
        }
        ItemStack cursor = event.getCursor();
        if (normalize(cursor)) {
            event.setCursor(cursor);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryMove(InventoryMoveItemEvent event) {
        if (closed || !enabled) {
            return;
        }
        ItemStack moved = event.getItem();
        if (normalize(moved)) {
            event.setItem(moved);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (closed || !enabled) {
            return;
        }
        Item dropped = event.getEntity();
        ItemStack stack = dropped.getItemStack();
        if (normalize(stack)) {
            dropped.setItemStack(stack);
        }
    }

    private boolean normalize(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta rawMeta = item.getItemMeta();
        if (!(rawMeta instanceof PotionMeta meta)) {
            return false;
        }
        Brew brew = Brew.get(meta);
        if (brew == null || !updateAgeLine(brew, meta)) {
            return false;
        }
        item.setItemMeta(meta);
        return true;
    }

    private boolean updateAgeLine(Brew brew, PotionMeta meta) {
        if (closed || !enabled) {
            return false;
        }
        return applyAgeLine(brew, meta);
    }

    /**
     * Applies the display-only rewrite to an in-memory potion meta. Kept
     * package-private so the diagnostic can exercise a real Brew and the
     * server's BreweryX Lore writer without touching a player or world data.
     */
    static boolean applyAgeLine(Brew brew, PotionMeta meta) {
        if (brew == null || meta == null
                || brew.isStripped() || brew.isUnlabeled()) {
            return false;
        }
        float age = brew.getAgeTime();
        if (!needsHalfYearOverride(age)) {
            return false;
        }
        String value = halfYearNumber(age);
        if (value == null) {
            return false;
        }

        String prefix = "§7";
        String suffix = "";
        // Match the item's current style: coloured barrel lore or plain loot lore.
        if (BrewLore.hasColorLore(meta) && brew.hasRecipe()) {
            BRecipe recipe = brew.getCurrentRecipe();
            if (recipe != null) {
                int quality = brew.getIngredients().getAgeQuality(recipe, age);
                prefix = BrewLore.getQualityColor(quality);
                suffix = " " + BrewLore.getQualityIcon(quality);
            }
        }
        Lang lang = ConfigManager.getConfig(Lang.class);
        if (lang == null) {
            return false;
        }
        String line = value + " " + lang.getEntry("Brew_Years") + " "
                + lang.getEntry("Brew_BarrelRiped");
        BrewLore lore = new BrewLore(brew, meta);
        lore.addOrReplaceLore(BrewLore.Type.AGE, prefix, line, suffix);
        lore.write();
        return true;
    }
}
