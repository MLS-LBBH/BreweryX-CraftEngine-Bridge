package local.folia.bridge;

import com.dre.brewery.api.addons.AddonInfo;
import com.dre.brewery.api.addons.BreweryAddon;
import com.dre.brewery.recipe.PluginItem;

/**
 * Local BreweryX addon which adds two ingredient matchers:
 *   craftengine:<item-id>[|<item-id>...] - one of the listed CraftEngine items
 *   mcpotion:<variant>     - a real poison potion, independent of its display name
 */
@AddonInfo(
        name = "BreweryX-CraftEngine-Bridge",
        version = "1.1.0",
        author = "Local",
        description = "Match CraftEngine items and potion effects in BreweryX recipes"
)
public final class BridgeAddon extends BreweryAddon {
    private static final String CRAFTENGINE_ID = "craftengine";
    private static final String POTION_ID = "mcpotion";

    @Override
    public void onAddonPreEnable() {
        registerMatchers();
    }

    @Override
    public void onAddonEnable() {
        // BreweryX loads recipes between onAddonPreEnable and onAddonEnable.
        // Registering again is harmless and also covers addons reloaded at runtime.
        registerMatchers();
        registerCommand("bridgecheck", new BridgeCheckCommand());
        getAddonLogger().info("Ingredient matchers ready: craftengine:<id>[|<id>...], mcpotion:<poison variant>");
    }

    @Override
    public void onBreweryReload() {
        getAddonLogger().info("Ingredient matchers active after BreweryX reload.");
    }

    @Override
    public void onAddonDisable() {
        PluginItem.unRegisterForConfig(CRAFTENGINE_ID);
        PluginItem.unRegisterForConfig(POTION_ID);
    }

    private static void registerMatchers() {
        PluginItem.registerForConfig(CRAFTENGINE_ID, CraftEnginePluginItem::new);
        PluginItem.registerForConfig(POTION_ID, PotionEffectPluginItem::new);
    }
}
