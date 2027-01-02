package local.folia.bridge;

import com.dre.brewery.api.addons.AddonInfo;
import com.dre.brewery.api.addons.BreweryAddon;
import com.dre.brewery.recipe.PluginItem;

/**
 * Local BreweryX addon which adds three ingredient matchers, an optional,
 * configurable cauldron clock, an optional half-year aging display, gunpowder
 * unsealing, an optional timed single-use melee finisher, optional event brew
 * hit effects, and Q.E.D. guard/reward helpers:
 *   craftengine:<item-id>[|<item-id>...] - one of the listed CraftEngine items
 *   mcpotion:<variant>     - real poison or strength potions, independent of display name
 *   playerhead:<name-or-uuid>[|<...>] - a player head owned by that player
 */
@AddonInfo(
        name = "BreweryX-CraftEngine-Bridge",
        version = "1.7.2",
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
    private OneHitKillManager oneHitKill;
    private MaceSmashManager maceSmash;
    private QedGuardManager qedGuard;
    private TieredEffectsManager tieredEffects;

    @Override
    public void onAddonPreEnable() {
        registerMatchers();
    }

    @Override
    public void onAddonEnable() {
        // BreweryX loads recipes between onAddonPreEnable and onAddonEnable.
        // Registering again is harmless and also covers addons reloaded at runtime.
        registerMatchers();
        getAddonLogger().info("Build edition: " + BridgeBuildProfile.EDITION
                + (BridgeBuildProfile.ONE_HIT_KILL_LOCKED_OFF ? " (one-hit-kill locked off)" : ""));
        gunpowderUnsealing = new GunpowderUnsealing(this);
        registerListener(gunpowderUnsealing);
        qedGuard = new QedGuardManager(this);
        oneHitKill = new OneHitKillManager(this, qedGuard);
        maceSmash = new MaceSmashManager(this);
        tieredEffects = new TieredEffectsManager(this);
        if (!BridgeBuildProfile.ONE_HIT_KILL_LOCKED_OFF) {
            registerListener(oneHitKill);
        }
        registerListener(maceSmash);
        registerListener(tieredEffects);
        registerListener(qedGuard);
        registerCommand("onehitkill", new OneHitKillCommand(oneHitKill));
        registerCommand("macesmash", new MaceSmashCommand(maceSmash));
        registerCommand("qedguard", new QedGuardCommand(qedGuard));
        registerCommand("bridgecheck", new BridgeCheckCommand(
                gunpowderUnsealing, oneHitKill, qedGuard, maceSmash, tieredEffects));
        registerCommand("qedreward", new QedRewardCommand());
        cauldronClock = new CauldronClock(this);
        registerListener(cauldronClock);
        agingDisplay = new AgingDisplay(this);
        registerListener(agingDisplay);
        getAddonLogger().info("Ingredient matchers ready: craftengine:<id>[|<id>...], "
                + "mcpotion:<poison|strength variant>, playerhead:<player|uuid>[|<player|uuid>...]");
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
        if (oneHitKill != null) {
            oneHitKill.reloadSettings();
        }
        if (maceSmash != null) {
            maceSmash.reloadSettings();
        }
        if (tieredEffects != null) {
            tieredEffects.reloadSettings();
        }
        if (qedGuard != null) {
            qedGuard.clearAll();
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
        if (oneHitKill != null) {
            oneHitKill.shutdown();
        }
        if (maceSmash != null) {
            maceSmash.shutdown();
        }
        if (qedGuard != null) {
            qedGuard.shutdown();
        }
        if (tieredEffects != null) {
            tieredEffects.shutdown();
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
