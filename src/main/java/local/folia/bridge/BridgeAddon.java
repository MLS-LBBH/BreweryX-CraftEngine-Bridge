package local.folia.bridge;

import com.dre.brewery.api.addons.AddonInfo;
import com.dre.brewery.api.addons.BreweryAddon;
import com.dre.brewery.recipe.PluginItem;

/**
 * Local BreweryX addon which adds three ingredient matchers, an optional,
 * configurable cauldron clock, and an optional half-year aging display:
 *   craftengine:<item-id>[|<item-id>...] - one of the listed CraftEngine items
 *   mcpotion:<variant>     - a real poison potion, independent of its display name
 *   playerhead:<name-or-uuid>[|<...>] - a player head owned by that player
 */
@AddonInfo(
        name = "BreweryX-CraftEngine-Bridge",
        version = "1.5.0",
        author = "Local",
        description = "Match CraftEngine items, potion effects and specific player heads in BreweryX recipes"
)
public final class BridgeAddon extends BreweryAddon {
    private static final String CRAFTENGINE_ID = "craftengine";
    private static final String POTION_ID = "mcpotion";
    private static final String PLAYER_HEAD_ID = "playerhead";
    private CauldronClock cauldronClock;
    private AgingDisplay agingDisplay;
    private GunpowderUnsealing gunpowderUnsealing;

    @Override
    public void onAddonPreEnable() {
        registerMatchers();
    }

    @Override
    public void onAddonEnable() {
        // BreweryX loads recipes between onAddonPreEnable and onAddonEnable.
        // Registering again is harmless and also covers addons reloaded at runtime.
        registerMatchers();
        gunpowderUnsealing = new GunpowderUnsealing(this);
        registerListener(gunpowderUnsealing);
        registerCommand("bridgecheck", new BridgeCheckCommand(gunpowderUnsealing));
        cauldronClock = new CauldronClock(this);
        registerListener(cauldronClock);
        agingDisplay = new AgingDisplay(this);
        registerListener(agingDisplay);
        getAddonLogger().info("Ingredient matchers ready: craftengine:<id>[|<id>...], "
                + "mcpotion:<poison variant>, playerhead:<player|uuid>[|<player|uuid>...]");
    }

    @Override
    public void onBreweryReload() {
        if (cauldronClock != null) {
            cauldronClock.reloadSettings();
        }
        if (agingDisplay != null) {
            agingDisplay.reloadSettings();
        }
        if (gunpowderUnsealing != null) {
            gunpowderUnsealing.reloadSettings();
        }
        getAddonLogger().info("Ingredient matchers active after BreweryX reload.");
    }

    @Override
    public void onAddonDisable() {
        if (cauldronClock != null) {
            cauldronClock.shutdown();
        }
        if (agingDisplay != null) {
            agingDisplay.shutdown();
        }
        if (gunpowderUnsealing != null) {
            gunpowderUnsealing.shutdown();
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
