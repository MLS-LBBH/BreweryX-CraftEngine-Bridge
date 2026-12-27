package local.folia.bridge;

import com.dre.brewery.api.addons.AddonInfo;
import com.dre.brewery.api.addons.BreweryAddon;
import com.dre.brewery.recipe.PluginItem;

/**
 * Local BreweryX addon which adds three ingredient matchers and an optional,
 * configurable cauldron clock:
 *   craftengine:<item-id>[|<item-id>...] - one of the listed CraftEngine items
 *   mcpotion:<variant>     - a real poison potion, independent of its display name
 *   playerhead:<name-or-uuid>[|<...>] - a player head owned by that player
 */
@AddonInfo(
        name = "BreweryX-CraftEngine-Bridge",
        version = "1.3.0",
        author = "Local",
        description = "Match CraftEngine items, potion effects and specific player heads in BreweryX recipes"
)
public final class BridgeAddon extends BreweryAddon {
    private static final String CRAFTENGINE_ID = "craftengine";
    private static final String POTION_ID = "mcpotion";
    private static final String PLAYER_HEAD_ID = "playerhead";
    private CauldronClock cauldronClock;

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
        cauldronClock = new CauldronClock(this);
        registerListener(cauldronClock);
        getAddonLogger().info("Ingredient matchers ready: craftengine:<id>[|<id>...], "
                + "mcpotion:<poison variant>, playerhead:<player|uuid>[|<player|uuid>...]");
    }

    @Override
    public void onBreweryReload() {
        if (cauldronClock != null) {
            cauldronClock.reloadSettings();
        }
        getAddonLogger().info("Ingredient matchers active after BreweryX reload.");
    }

    @Override
    public void onAddonDisable() {
        if (cauldronClock != null) {
            cauldronClock.shutdown();
        }
        PluginItem.unRegisterForConfig(CRAFTENGINE_ID);
        PluginItem.unRegisterForConfig(POTION_ID);
        PluginItem.unRegisterForConfig(PLAYER_HEAD_ID);
    }

    private static void registerMatchers() {
        PluginItem.registerForConfig(CRAFTENGINE_ID, CraftEnginePluginItem::new);
        PluginItem.registerForConfig(POTION_ID, PotionEffectPluginItem::new);
        PluginItem.registerForConfig(PLAYER_HEAD_ID, PlayerHeadPluginItem::new);
    }
}
