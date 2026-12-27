package local.folia.bridge;

import com.dre.brewery.recipe.PluginItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Locale;
import java.util.Set;

/**
 * Matches items by CraftEngine's persistent item id, not by their display name.
 * A single id is matched exactly. Multiple ids may be joined with '|' to accept
 * any one of them, e.g. for the normal, silver-star and gold-star qualities of
 * a crop. BreweryX's own comma/semicolon separators cannot be used here: for
 * plugin items it only passes the first comma-separated part to this matcher.
 *
 * Config example: craftengine:kaleidoscopecookery:tomato/3
 * Multiple ids:   craftengine:customcrops:pitaya|customcrops:pitaya_silver_star/4
 */
final class CraftEnginePluginItem extends PluginItem {
    private static final String COOKERY_TOMATO_ID = "kaleidoscopecookery:tomato";
    private static final Set<String> LEGACY_TOMATO_NAMES = Set.of("番茄", "番茄（银星）", "番茄（金星）");

    @Override
    public boolean matches(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        String configuredIds = getItemId();
        if (configuredIds == null || configuredIds.isBlank()) {
            return false;
        }

        // CraftEngine stores craftengine:id at the ROOT of minecraft:custom_data,
        // not under PublicBukkitValues. Reading only Bukkit's PDC returns null
        // for real CraftEngine items and makes every recipe silently reject them.
        String craftEngineId = CraftEngineItemIds.find(item);
        boolean acceptsLegacyTomato = false;
        for (String candidate : configuredIds.split("\\|", -1)) {
            String wantedId = candidate.trim();
            if (wantedId.isEmpty()) {
                continue;
            }
            if (craftEngineId != null && craftEngineId.equalsIgnoreCase(wantedId)) {
                return true;
            }
            if (wantedId.equalsIgnoreCase(COOKERY_TOMATO_ID)) {
                acceptsLegacyTomato = true;
            }
        }

        // Keep the BreweryX tomato obtained earlier usable in the same tomato slots.
        // That item is an apple renamed to 番茄, while real Cookery tomatoes are paper
        // items carrying CraftEngine's custom_data component.
        if (acceptsLegacyTomato
                && item.getType() == Material.APPLE
                && meta.hasDisplayName()) {
            String plainName = ChatColor.stripColor(meta.getDisplayName());
            return plainName != null && LEGACY_TOMATO_NAMES.contains(plainName);
        }
        return false;
    }
}
