package net.vortexdevelopment.ultimatestacker.stack.item.listener;

import net.vortexdevelopment.vinject.annotation.yaml.YamlConditional;
import net.vortexdevelopment.ultimatestacker.config.ItemConfig;
import com.songoda.core.vinject.annotation.RegisterListener;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.ultimatestacker.stack.item.StackedItemManagerImpl;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;

@RegisterListener
@YamlConditional(configuration = ItemConfig.class, path = "Modules.Items.Enabled")
public class ItemStackListener implements Listener {

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private StackedItemManagerImpl itemStackerService;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        Item item = event.getItem();
        if (itemStackerService.getStackedItem(item) == null) {
            return;
        }
        // Custom transfer via addItem; vanilla pickup must be cancelled or the same items are granted twice.
        itemStackerService.handleItemPickup(event.getEntity(), item);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHopperPickup(InventoryPickupItemEvent event) {
        Item item = event.getItem();
        if (itemStackerService.getStackedItem(item) == null) {
            return;
        }
        itemStackerService.handleItemPickup(event.getInventory(), item);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMerge(ItemMergeEvent event) {
        if (itemConfig.getDisabledWorlds().contains(event.getEntity().getWorld().getName())) return;
        if (itemConfig.getDisabledItems().contains(event.getEntity().getItemStack().getType())) return;
        // TODO add nbt or name checks later

        // From, To
        event.setCancelled(itemStackerService.handleItemMerge(event.getEntity(), event.getTarget()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (itemConfig.getDisabledWorlds().contains(event.getPlayer().getWorld().getName())) return;
        if (itemConfig.getDisabledItems().contains(event.getItemDrop().getItemStack().getType())) return;

        itemStackerService.handlePlayerDropItem(event.getItemDrop());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(ItemSpawnEvent event) {
        itemStackerService.createStackedItem(event.getEntity());
    }
}

