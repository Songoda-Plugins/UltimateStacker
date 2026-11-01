package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.SongodaPlugin;
import com.songoda.ultimatestacker.api.common.Keys;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.persistence.PersistentDataType;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

final class ItemTransferGuard {

    private static final Set<UUID> ACTIVE_TRANSFERS = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> QUARANTINED_ITEMS = ConcurrentHashMap.newKeySet();
    private static final NamespacedKey UNCERTAIN_TRANSFER_KEY = new NamespacedKey(Keys.STACK_AMOUNT.getNamespace(), "item_transfer_uncertain");

    private ItemTransferGuard() {
    }

    static boolean begin(UUID itemId) {
        return ACTIVE_TRANSFERS.add(itemId);
    }

    static void end(UUID itemId) {
        ACTIVE_TRANSFERS.remove(itemId);
    }

    static boolean isActive(UUID itemId) {
        return ACTIVE_TRANSFERS.contains(itemId);
    }

    static boolean isQuarantined(Item item) {
        return QUARANTINED_ITEMS.contains(item.getUniqueId())
                || item.getPersistentDataContainer().has(UNCERTAIN_TRANSFER_KEY, PersistentDataType.STRING);
    }

    static void quarantine(Item item) {
        UUID itemId = item.getUniqueId();
        QUARANTINED_ITEMS.add(itemId);
        try {
            item.getPersistentDataContainer().set(UNCERTAIN_TRANSFER_KEY, PersistentDataType.STRING, "true");
        } catch (RuntimeException exception) {
            Logger logger = SongodaPlugin.getInstance() == null ? null : SongodaPlugin.getInstance().getLogger();
            if (logger == null) {
                logger = Logger.getLogger(ItemTransferGuard.class.getName());
            }
            logger.log(Level.SEVERE, "Could not persist uncertain transfer quarantine for item " + itemId
                    + ". In-memory quarantine remains active; reconcile source and destination before restarting.", exception);
        }
    }

    static void requireMutable(Item item) {
        if (isQuarantined(item)) {
            throw new IllegalStateException("Cannot mutate an item with an uncertain transfer outcome.");
        }
        if (isActive(item.getUniqueId())) {
            throw new IllegalStateException("Cannot mutate an item during its transfer.");
        }
        if (item.isDead()) {
            throw new IllegalStateException("Cannot mutate a removed item.");
        }
    }
}
