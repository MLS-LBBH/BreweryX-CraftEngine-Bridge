package local.folia.bridge;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.dre.brewery.recipe.PluginItem;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.UUID;

/**
 * Matches a real player head by the owner stored in its skull profile.
 * The item must be a PLAYER_HEAD; display name, lore and custom model data are
 * deliberately ignored. A vanilla renamed head or a mob skull is not enough.
 *
 * Config example: playerhead:MLS_LBBH/1
 * By UUID:        playerhead:5b601f2b-873c-47af-94a9-9447f9cb2c8d/1
 * Either player:  playerhead:Alice|Bob/1
 */
final class PlayerHeadPluginItem extends PluginItem {
    @Override
    public boolean matches(ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD) {
            return false;
        }
        ItemMeta itemMeta = item.getItemMeta();
        if (!(itemMeta instanceof SkullMeta meta)) {
            return false;
        }
        String configured = getItemId();
        if (configured == null || configured.isBlank()) {
            return false;
        }

        UUID ownerId = null;
        String ownerName = null;
        PlayerProfile profile = meta.getPlayerProfile();
        if (profile != null) {
            ownerId = profile.getId();
            ownerName = profile.getName();
        }
        // Some heads (notably heads with a legacy SkullOwner tag) expose their
        // owner through OfflinePlayer but not directly in the Paper profile.
        if (ownerId == null || ownerName == null || ownerName.isBlank()) {
            OfflinePlayer owner = meta.getOwningPlayer();
            if (owner != null) {
                if (ownerId == null) {
                    ownerId = owner.getUniqueId();
                }
                if (ownerName == null || ownerName.isBlank()) {
                    ownerName = owner.getName();
                }
            }
        }
        if (ownerId == null && (ownerName == null || ownerName.isBlank())) {
            return false;
        }

        for (String candidate : configured.split("\\|", -1)) {
            String wanted = candidate.trim();
            if (wanted.isEmpty()) {
                continue;
            }
            if (ownerName != null && ownerName.equalsIgnoreCase(wanted)) {
                return true;
            }
            if (ownerId != null) {
                try {
                    if (ownerId.equals(UUID.fromString(wanted))) {
                        return true;
                    }
                } catch (IllegalArgumentException ignored) {
                    // Not a UUID; it can still be a player name checked above.
                }
            }
        }
        return false;
    }
}
