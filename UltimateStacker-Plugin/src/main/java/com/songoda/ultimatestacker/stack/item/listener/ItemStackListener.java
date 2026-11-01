package com.songoda.ultimatestacker.stack.item.listener;

import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.config.ItemConfig;
import com.songoda.ultimatestacker.stack.item.StackedItemManagerImpl;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConditional;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;

import static com.songoda.core.compatibility.folia.SchedulerUtils.isOwnedByCurrentRegion;

@RegisterListener
@YamlConditional(configuration = ItemConfig.class, path = "Modules.Items.Enabled")
public class ItemStackListener implements Listener {

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private StackedItemManagerImpl itemStackerService;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (event.isCancelled()) {
            return;
        }
        Item item = event.getItem();
        if (!canHandleItemPickup(event.getEntity(), item)) {
            // Ownership must be established before reading PDC or allowing vanilla pickup.
            event.setCancelled(true);
            return;
        }
        if (itemStackerService.getStackedItem(item) == null) {
            return;
        }
        // Custom transfer via addItem; vanilla pickup must be cancelled or the same items are granted twice.
        event.setCancelled(true);
        itemStackerService.handleItemPickup(event.getEntity(), item);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHopperPickup(InventoryPickupItemEvent event) {
        if (event.isCancelled()) {
            return;
        }
        Item item = event.getItem();
        if (!canHandleItemPickup(event.getInventory(), item)) {
            event.setCancelled(true);
            return;
        }
        if (itemStackerService.getStackedItem(item) == null) {
            return;
        }
        event.setCancelled(true);
        itemStackerService.handleItemPickup(event.getInventory(), item);
    }

    public boolean canHandleItemPickup(org.bukkit.entity.LivingEntity livingEntity, Item item) {
        if (livingEntity == null || item == null) {
            return false;
        }
        return isOwnedByCurrentRegion(livingEntity) && isOwnedByCurrentRegion(item);
    }

    public boolean canHandleItemPickup(org.bukkit.inventory.Inventory inventory, Item item) {
        if (inventory == null || item == null) {
            return false;
        }
        return isOwnedByCurrentRegion(item) && isOwnedByCurrentRegion(inventory);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMerge(ItemMergeEvent event) {
        Item newest = event.getEntity();
        Item existing = event.getTarget();
        if (!isOwnedByCurrentRegion(newest) || !isOwnedByCurrentRegion(existing)) {
            // Cancel before inspecting either item, including its persistent stack amount.
            event.setCancelled(true);
            return;
        }

        boolean hasCustomAmount = itemStackerService.getStackedItem(newest) != null || itemStackerService.getStackedItem(existing) != null;
        boolean stackWithNewest = itemConfig.isStackWithNewest();
        boolean handled = stackWithNewest
                ? itemStackerService.handleItemMerge(existing, newest)
                : itemStackerService.handleItemMerge(newest, existing);

        event.setCancelled(handled || hasCustomAmount);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (!isOwnedByCurrentRegion(event.getPlayer()) || !isOwnedByCurrentRegion(event.getItemDrop())) {
            return;
        }
        if (itemConfig.getDisabledWorlds() != null
                && itemConfig.getDisabledWorlds().contains(event.getPlayer().getWorld().getName())) {
            return;
        }
        if (!itemStackerService.canStack(event.getItemDrop().getItemStack())) {
            return;
        }

        itemStackerService.handlePlayerDropItem(event.getItemDrop());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(ItemSpawnEvent event) {
        if (!isOwnedByCurrentRegion(event.getEntity())) {
            return;
        }
        if (!itemStackerService.canStack(event.getEntity().getItemStack())) {
            return;
        }
        if (itemConfig.getDisabledWorlds() != null
                && itemConfig.getDisabledWorlds().contains(event.getEntity().getWorld().getName())) {
            return;
        }
        itemStackerService.createStackedItem(event.getEntity());
    }
}

