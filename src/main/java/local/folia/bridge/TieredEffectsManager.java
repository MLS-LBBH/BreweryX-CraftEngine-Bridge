package local.folia.bridge;

import com.dre.brewery.Brew;
import com.dre.brewery.api.events.brew.BrewDrinkEvent;
import com.dre.brewery.recipe.BRecipe;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Optional native potion effects selected in fixed quality tiers.
 *
 * <p>BreweryX's own recipe {@code effects} syntax interpolates strength and
 * duration over quality 0..10, cannot express three exact plateaus and stores
 * durations as a signed short. This listener complements, rather than
 * replaces, that syntax: only recipe IDs explicitly listed in
 * {@code tiered-effects.yml} receive the effects below. On a non-cancelled
 * {@link BrewDrinkEvent} it applies the configured native effects directly to
 * the drinker, including infinite-duration effects. No player commands or
 * command permissions are involved.</p>
 */
final class TieredEffectsManager implements Listener {
    static final String CONFIG_FILE = "tiered-effects.yml";
    static final int MAX_SECONDS = 24 * 60 * 60;
    static final String[] TIER_NAMES = {"low", "normal", "high"};

    private final BridgeAddon addon;
    private final File configFile;
    private volatile boolean enabled;
    private volatile boolean closed;
    private volatile Map<String, TierEffects> recipeEffects = Map.of();

    record TierEffects(List<PotionEffect> low, List<PotionEffect> normal, List<PotionEffect> high) {
        List<PotionEffect> forQuality(int quality) {
            return switch (tierIndex(quality)) {
                case 0 -> low;
                case 1 -> normal;
                default -> high;
            };
        }
    }

    TieredEffectsManager(BridgeAddon addon) {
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
        boolean configuredEnabled = config.getBoolean("enabled", true);
        Map<String, TierEffects> loaded = new LinkedHashMap<>();
        if (configuredEnabled) {
            ConfigurationSection recipes = config.getConfigurationSection("recipes");
            if (recipes != null) {
                for (String id : recipes.getKeys(false)) {
                    ConfigurationSection recipe = recipes.getConfigurationSection(id);
                    if (recipe == null) {
                        continue;
                    }
                    List<PotionEffect> low = readTier(id, recipe, "low");
                    List<PotionEffect> normal = readTier(id, recipe, "normal");
                    List<PotionEffect> high = readTier(id, recipe, "high");
                    if (!low.isEmpty() || !normal.isEmpty() || !high.isEmpty()) {
                        loaded.put(id.toLowerCase(Locale.ROOT), new TierEffects(low, normal, high));
                    }
                }
            }
        }
        enabled = configuredEnabled;
        recipeEffects = Collections.unmodifiableMap(loaded);
        if (initial) {
            addon.getAddonLogger().info("Tiered potion effects " + (enabled ? "enabled" : "disabled")
                    + ", configured recipes=" + recipeEffects.size() + ", config=" + configFile.getPath());
        }
    }

    private List<PotionEffect> readTier(String recipeId, ConfigurationSection recipe, String tier) {
        List<?> entries = recipe.getList(tier, List.of());
        if (entries.isEmpty()) {
            return List.of();
        }
        List<PotionEffect> parsed = new ArrayList<>();
        for (Object entry : entries) {
            PotionEffect effect = parseEffect(String.valueOf(entry));
            if (effect == null) {
                addon.getAddonLogger().warning("Tiered potion effects: ignoring invalid effect '"
                        + entry + "' for recipe " + recipeId + " tier " + tier
                        + " (expected TYPE/LEVEL/SECONDS or TYPE/LEVEL/infinite)");
            } else {
                parsed.add(effect);
            }
        }
        return List.copyOf(parsed);
    }

    /**
     * Parses {@code TYPE/LEVEL/SECONDS}. A duration of {@code infinite} maps to
     * the API's infinite-duration marker; finite durations are clamped only by
     * rejection to 1..86400 seconds. LEVEL is the player-facing level (1-255),
     * converted to Bukkit's zero-based amplifier.
     */
    static PotionEffect parseEffect(String token) {
        if (token == null) {
            return null;
        }
        String[] parts = token.trim().split("/", -1);
        if (parts.length != 3) {
            return null;
        }
        try {
            String rawName = parts[0].trim().toLowerCase(Locale.ROOT);
            if (rawName.startsWith("minecraft:")) {
                rawName = rawName.substring("minecraft:".length());
            }
            PotionEffectType type = PotionEffectType.getByName(rawName.toUpperCase(Locale.ROOT)
                    .replace('-', '_').replace(' ', '_'));
            if (type == null) {
                return null;
            }
            int level = Integer.parseInt(parts[1].trim());
            if (level < 1 || level > 255) {
                return null;
            }
            String duration = parts[2].trim();
            int ticks;
            if ("infinite".equalsIgnoreCase(duration)) {
                ticks = PotionEffect.INFINITE_DURATION;
            } else {
                int seconds = Integer.parseInt(duration);
                if (seconds < 1 || seconds > MAX_SECONDS) {
                    return null;
                }
                ticks = seconds * 20;
            }
            return new PotionEffect(type, ticks, level - 1, false, true, true);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }

    static int tierIndex(int quality) {
        return OneHitKillManager.tierIndex(quality);
    }

    int configuredRecipeCount() {
        return recipeEffects.size();
    }

    boolean isEnabled() {
        return enabled && !closed;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrewDrink(BrewDrinkEvent event) {
        if (!enabled || closed) {
            return;
        }
        Brew brew = event.getBrew();
        if (brew == null || !brew.hasRecipe()) {
            return;
        }
        BRecipe recipe = brew.getCurrentRecipe();
        if (recipe == null || recipe.getId() == null) {
            return;
        }
        TierEffects configured = recipeEffects.get(recipe.getId().toLowerCase(Locale.ROOT));
        if (configured == null) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || !player.isOnline()) {
            return;
        }
        int tier = tierIndex(event.getQuality());
        List<PotionEffect> effects = configured.forQuality(event.getQuality());
        int applied = 0;
        for (PotionEffect effect : effects) {
            try {
                player.addPotionEffect(effect, true);
                applied++;
            } catch (Throwable ex) {
                addon.getAddonLogger().warning("Tiered potion effects: could not apply "
                        + effect.getType().getName() + " to " + player.getName() + ": " + ex.getMessage());
            }
        }
        addon.getAddonLogger().info("Tiered potion effects: recipe=" + recipe.getId()
                + ", quality=" + event.getQuality() + ", tier=" + TIER_NAMES[tier]
                + ", applied=" + applied + "/" + effects.size());
    }

    void shutdown() {
        closed = true;
        enabled = false;
        recipeEffects = Map.of();
    }
}
