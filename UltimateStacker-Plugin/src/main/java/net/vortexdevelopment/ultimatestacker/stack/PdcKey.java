package net.vortexdevelopment.ultimatestacker.stack;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Spigot / cross-runtime {@link PersistentDataContainer} helpers. Paper's single-arg
 * {@code has(NamespacedKey)} is not on the Spigot API; this supplies portable equivalents.
 */
public final class PdcKey {

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static final PersistentDataType[] COMMON_TYPES = {
            PersistentDataType.STRING,
            PersistentDataType.BYTE,
            PersistentDataType.SHORT,
            PersistentDataType.INTEGER,
            PersistentDataType.LONG,
            PersistentDataType.FLOAT,
            PersistentDataType.DOUBLE,
            PersistentDataType.BYTE_ARRAY,
            PersistentDataType.INTEGER_ARRAY,
            PersistentDataType.LONG_ARRAY
    };

    private PdcKey() {
    }

    /**
     * @return true if the key is present under any of the common {@link PersistentDataType} tags
     */
    public static boolean isPresentOn(PersistentDataContainer pdc, NamespacedKey key) {
        for (PersistentDataType type : COMMON_TYPES) {
            if (pdc.has(key, type)) {
                return true;
            }
        }
        return false;
    }
}
