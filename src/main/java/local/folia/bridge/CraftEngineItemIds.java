package local.folia.bridge;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Reads CraftEngine's item id from the same component it uses on real items.
 *
 * CraftEngine writes {@code craftengine:id} directly into the root of the
 * {@code minecraft:custom_data} item component. That is NOT the nested
 * {@code custom_data.PublicBukkitValues} compound exposed by Bukkit's
 * PersistentDataContainer. An item produced by CraftEngine therefore has an
 * empty Bukkit PDC at that key even though its NBT clearly contains the id.
 *
 * The raw component is read through the server's own item API. The Bukkit PDC
 * is still checked as a fallback so items produced by the old diagnostics (or
 * by plugins that mirror the id into the PDC) remain readable.
 */
final class CraftEngineItemIds {
    static final NamespacedKey PERSISTENT_KEY = new NamespacedKey("craftengine", "id");
    private static final String RAW_KEY = "craftengine:id";
    private static final RawAccess RAW = RawAccess.create();

    private CraftEngineItemIds() {
    }

    /**
     * Returns the id stored directly in minecraft:custom_data, or null when
     * it is absent or the server's raw-item bridge is unavailable.
     */
    static String rawId(ItemStack item) {
        return RAW == null || item == null ? null : RAW.readId(item);
    }

    /**
     * Returns the id stored in the Bukkit PersistentDataContainer, or null.
     * Real CraftEngine items return null here; this is mainly diagnostic.
     */
    static String persistentId(ItemStack item) {
        if (item == null) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer()
                .get(PERSISTENT_KEY, PersistentDataType.STRING);
    }

    /**
     * Reads the raw CraftEngine component first, then falls back to Bukkit PDC.
     */
    static String find(ItemStack item) {
        String raw = rawId(item);
        if (raw != null && !raw.isBlank()) {
            return raw;
        }
        String persistent = persistentId(item);
        return persistent == null || persistent.isBlank() ? null : persistent;
    }

    static boolean rawAccessAvailable() {
        return RAW != null;
    }

    /**
     * Builds a test item with the exact raw component shape used by CraftEngine.
     * Only used by the diagnostic command; never call this in the match path.
     */
    static ItemStack withRawId(Material material, String id) {
        if (RAW == null) {
            throw new IllegalStateException("Raw item component API is unavailable on this server");
        }
        return RAW.writeId(material, id);
    }

    private static final class RawAccess {
        private final Method asNmsCopy;
        private final Method asBukkitCopy;
        private final Method getComponents;
        private final Method getComponent;
        private final Method copyTag;
        private final Method getString;
        private final Method putString;
        private final Method customDataOf;
        private final Method setComponent;
        private final Constructor<?> newCompoundTag;
        private final Object customDataType;

        private RawAccess(Method asNmsCopy, Method asBukkitCopy, Method getComponents,
                          Method getComponent, Method copyTag, Method getString,
                          Method putString, Method customDataOf, Method setComponent,
                          Constructor<?> newCompoundTag, Object customDataType) {
            this.asNmsCopy = asNmsCopy;
            this.asBukkitCopy = asBukkitCopy;
            this.getComponents = getComponents;
            this.getComponent = getComponent;
            this.copyTag = copyTag;
            this.getString = getString;
            this.putString = putString;
            this.customDataOf = customDataOf;
            this.setComponent = setComponent;
            this.newCompoundTag = newCompoundTag;
            this.customDataType = customDataType;
        }

        private static RawAccess create() {
            try {
                Class<?> craftItemStack = Class.forName("org.bukkit.craftbukkit.inventory.CraftItemStack");
                Class<?> nmsItemStack = Class.forName("net.minecraft.world.item.ItemStack");
                Class<?> dataComponents = Class.forName("net.minecraft.core.component.DataComponents");
                Class<?> dataComponentType = Class.forName("net.minecraft.core.component.DataComponentType");
                Class<?> dataComponentMap = Class.forName("net.minecraft.core.component.DataComponentMap");
                Class<?> customData = Class.forName("net.minecraft.world.item.component.CustomData");
                Class<?> compoundTag = Class.forName("net.minecraft.nbt.CompoundTag");
                Class<?> itemInstance = Class.forName("net.minecraft.world.item.ItemInstance");
                Object customDataComponent = dataComponents.getField("CUSTOM_DATA").get(null);

                return new RawAccess(
                        craftItemStack.getMethod("asNMSCopy", ItemStack.class),
                        craftItemStack.getMethod("asBukkitCopy", itemInstance),
                        nmsItemStack.getMethod("getComponents"),
                        dataComponentMap.getMethod("get", dataComponentType),
                        customData.getMethod("copyTag"),
                        compoundTag.getMethod("getString", String.class),
                        compoundTag.getMethod("putString", String.class, String.class),
                        customData.getMethod("of", compoundTag),
                        nmsItemStack.getMethod("set", dataComponentType, Object.class),
                        compoundTag.getConstructor(),
                        customDataComponent
                );
            } catch (Throwable unavailable) {
                return null;
            }
        }

        private String readId(ItemStack item) {
            try {
                Object nmsItem = asNmsCopy.invoke(null, item);
                Object components = getComponents.invoke(nmsItem);
                Object customData = getComponent.invoke(components, customDataType);
                if (customData == null) {
                    return null;
                }
                Object tag = copyTag.invoke(customData);
                Object result = getString.invoke(tag, RAW_KEY);
                if (result instanceof Optional<?> optional && optional.isPresent()) {
                    return String.valueOf(optional.get());
                }
            } catch (Throwable ignored) {
                // Fall through to the Bukkit PDC fallback in find().
            }
            return null;
        }

        private ItemStack writeId(Material material, String id) {
            try {
                ItemStack blank = new ItemStack(material);
                Object nmsItem = asNmsCopy.invoke(null, blank);
                Object tag = newCompoundTag.newInstance();
                putString.invoke(tag, RAW_KEY, id);
                Object customData = customDataOf.invoke(null, tag);
                setComponent.invoke(nmsItem, customDataType, customData);
                return (ItemStack) asBukkitCopy.invoke(null, nmsItem);
            } catch (Throwable failure) {
                throw new IllegalStateException("Could not construct a raw-custom-data test item", failure);
            }
        }
    }
}
