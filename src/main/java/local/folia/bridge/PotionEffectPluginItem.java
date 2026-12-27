package local.folia.bridge;

import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.recipe.PluginItem;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.Locale;
import java.util.Set;

/**
 * Matches real potion data instead of the item's custom display name.
 *
 * mcpotion:poison             poison effect, any potency and any of the three forms
 * mcpotion:poison_potion      drinkable bottle only
 * mcpotion:splash_poison      splash bottle only
 * mcpotion:lingering_poison   lingering bottle only
 * mcpotion:long_poison        base type LONG_POISON only
 * mcpotion:strong_poison      base type STRONG_POISON only
 */
final class PotionEffectPluginItem extends PluginItem {
    private static final Set<String> VALID_IDS = Set.of(
            "poison", "poison_potion", "splash_poison", "lingering_poison",
            "long_poison", "strong_poison"
    );

    @Override
    public boolean matches(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        if (!(item.getItemMeta() instanceof PotionMeta meta)) {
            return false;
        }
        String wantedId = getItemId();
        if (wantedId == null) {
            return false;
        }

        PotionType base = meta.hasBasePotionType() ? meta.getBasePotionType() : null;
        boolean poisonBase = base == PotionType.POISON
                || base == PotionType.LONG_POISON
                || base == PotionType.STRONG_POISON;
        boolean poisonEffect = false;
        if (!poisonBase) {
            for (PotionEffect effect : meta.getCustomEffects()) {
                if (effect.getType().equals(PotionEffectType.POISON)) {
                    poisonEffect = true;
                    break;
                }
            }
        }
        if (!poisonBase && !poisonEffect) {
            return false;
        }

        Material form = item.getType();
        return switch (wantedId.toLowerCase(Locale.ROOT)) {
            case "poison" -> true;
            case "poison_potion" -> form == Material.POTION;
            case "splash_poison" -> form == Material.SPLASH_POTION;
            case "lingering_poison" -> form == Material.LINGERING_POTION;
            case "long_poison" -> base == PotionType.LONG_POISON;
            case "strong_poison" -> base == PotionType.STRONG_POISON;
            default -> false;
        };
    }

    @Override
    protected void onConstruct() {
        String id = getItemId();
        if (id == null || !VALID_IDS.contains(id.toLowerCase(Locale.ROOT))) {
            BreweryPlugin.getInstance().getLogger().warning(
                    "Unknown potion matcher mcpotion:" + id + "; valid values: " + VALID_IDS);
        }
    }
}
