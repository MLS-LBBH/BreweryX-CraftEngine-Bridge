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
 * mcpotion:poison              poison effect, any potency and any of the three forms
 * mcpotion:poison_potion       drinkable bottle only
 * mcpotion:splash_poison       splash bottle only
 * mcpotion:lingering_poison    lingering bottle only
 * mcpotion:long_poison         base type LONG_POISON only
 * mcpotion:strong_poison       base type STRONG_POISON only
 * mcpotion:strength            Strength effect, any potency and any form
 * mcpotion:strength_potion     drinkable bottle only
 * mcpotion:splash_strength     splash bottle only
 * mcpotion:lingering_strength  lingering bottle only
 * mcpotion:long_strength       base type LONG_STRENGTH only
 * mcpotion:strong_strength     base type STRONG_STRENGTH only (Strength II)
 *
 * The matcher always reads the real base potion type / custom effects, never
 * the display name.
 */
final class PotionEffectPluginItem extends PluginItem {
    private static final Set<String> VALID_IDS = Set.of(
            "poison", "poison_potion", "splash_poison", "lingering_poison",
            "long_poison", "strong_poison",
            "strength", "strength_potion", "splash_strength", "lingering_strength",
            "long_strength", "strong_strength"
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

        String wanted = wantedId.toLowerCase(Locale.ROOT);
        if (!VALID_IDS.contains(wanted)) {
            return false;
        }
        PotionType base = meta.hasBasePotionType() ? meta.getBasePotionType() : null;
        boolean poisonFamily = belongsTo(wanted, "poison");
        PotionEffectType wantedEffect = poisonFamily ? PotionEffectType.POISON : PotionEffectType.STRENGTH;
        PotionType familyBase;
        PotionType longBase;
        PotionType strongBase;
        if (poisonFamily) {
            familyBase = PotionType.POISON;
            longBase = PotionType.LONG_POISON;
            strongBase = PotionType.STRONG_POISON;
        } else {
            familyBase = PotionType.STRENGTH;
            longBase = PotionType.LONG_STRENGTH;
            strongBase = PotionType.STRONG_STRENGTH;
        }
        boolean hasBase = base == familyBase || base == longBase || base == strongBase;
        boolean hasCustomEffect = false;
        if (!hasBase) {
            for (PotionEffect effect : meta.getCustomEffects()) {
                if (effect.getType().equals(wantedEffect)) {
                    hasCustomEffect = true;
                    break;
                }
            }
        }
        if (!hasBase && !hasCustomEffect) {
            return false;
        }

        Material form = item.getType();
        return switch (wanted) {
            case "poison", "strength" -> true;
            case "poison_potion", "strength_potion" -> form == Material.POTION;
            case "splash_poison", "splash_strength" -> form == Material.SPLASH_POTION;
            case "lingering_poison", "lingering_strength" -> form == Material.LINGERING_POTION;
            case "long_poison", "long_strength" -> base == longBase;
            case "strong_poison", "strong_strength" -> base == strongBase;
            default -> false;
        };
    }

    private static boolean belongsTo(String id, String family) {
        return id.equals(family) || id.startsWith(family + "_") || id.endsWith("_" + family);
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
