package net.vortexdevelopment.ultimatestacker.stack.item;

import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.ultimatestacker.api.event.item.StackedItemSpawnEvent;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItem;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItemManager;
import net.vortexdevelopment.ultimatestacker.config.ItemConfig;
import net.vortexdevelopment.ultimatestacker.config.ItemsConfig;
import net.vortexdevelopment.ultimatestacker.config.item.ItemSetting;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Map;
import java.util.Objects;

import static net.vortexdevelopment.ultimatestacker.stack.item.StackedItemImpl.STACK_AMOUNT_KEY;

@Component
public class StackedItemManagerImpl implements StackedItemManager {

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private ItemsConfig itemsConfig;

    @Override
    public boolean isEnabled() {
        return itemConfig.isEnabled();
    }

    @Override
    public boolean canStack(ItemStack itemStack) {
        if (itemStack == null || !itemConfig.isEnabled()) {
            return false;
        }

        ItemSetting setting = itemsConfig.getSettings(itemStack.getType());
        if (setting != null && !setting.isEnabled()) {
            return false;
        }

        // Add any custom logic for items that shouldn't be stackable
        return true;
    }

    @Override
    public @Nullable StackedItem getStackedItem(@NotNull Item item) {
        Objects.requireNonNull(item, "item cannot be null");
        if (!isStackedItem(item)) {
            return null;
        }
        return new StackedItemImpl(item);
    }

    private boolean isStackedItem(Item item) {
        PersistentDataContainer dataContainer = item.getPersistentDataContainer();
        return dataContainer.has(STACK_AMOUNT_KEY, PersistentDataType.STRING);
    }

    @Override
    public @Nullable StackedItem createStackedItem(@NotNull ItemStack itemStack, @NotNull Location location, @NotNull BigInteger amount) {
        Objects.requireNonNull(itemStack, "itemStack cannot be null");
        Objects.requireNonNull(location, "location cannot be null");
        Objects.requireNonNull(amount, "amount cannot be null");
        if (amount.compareTo(BigInteger.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (!isValidItemStack(itemStack)) return null;
        
        Item item = location.getWorld().spawn(location, Item.class, spawningItem -> {
            spawningItem.setItemStack(itemStack);
        });

        StackedItemImpl stackedItem = new StackedItemImpl(item, amount);

        // For bukkit event compatibility
        ItemSpawnEvent bukkitEvent = new ItemSpawnEvent(item);
        StackedItemSpawnEvent event = new StackedItemSpawnEvent(bukkitEvent, stackedItem);
        Bukkit.getPluginManager().callEvent(bukkitEvent);
        if (bukkitEvent.isCancelled()) {
            item.remove();
            return null;
        }

        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            item.remove();
            return null;
        }


        return stackedItem;
    }

    @Override
    public @NotNull StackedItem createStackedItem(@NotNull Item item, @NotNull BigInteger amount) {
        Objects.requireNonNull(item, "item cannot be null");
        Objects.requireNonNull(amount, "amount cannot be null");
        if (amount.compareTo(BigInteger.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        return new StackedItemImpl(item, amount);
    }

    @Override
    public @NotNull StackedItem createStackedItem(@NotNull Item item) {
        Objects.requireNonNull(item, "item cannot be null");
        return new StackedItemImpl(item);
    }

    @Override
    public void handleItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item) {
        Objects.requireNonNull(livingEntity, "livingEntity cannot be null");
        Objects.requireNonNull(item, "item cannot be null");

        StackedItemImpl stackedItem = (StackedItemImpl) getStackedItem(item);
        if (stackedItem == null) {
            return;
        }

        if (livingEntity instanceof InventoryHolder inventoryHolder) {
            handleItemPickup(inventoryHolder.getInventory(), item);
            return;
        }

        handleMobItemPickup(livingEntity, item, stackedItem);
    }

    @Override
    public void handleItemPickup(@NotNull Inventory inventory, @NotNull Item item) {
        Objects.requireNonNull(inventory, "inventory cannot be null");
        Objects.requireNonNull(item, "item cannot be null");

        StackedItemImpl stackedItem = (StackedItemImpl) getStackedItem(item);
        if (stackedItem == null) {
            return;
        }

        // takeOneStackInternal does not set the meta, need to do it afterwards
        while (!stackedItem.getAmount().equals(BigInteger.ZERO)) {
            // Do not save here, only after the loop
            Map<Integer, ItemStack> remaining = inventory.addItem(stackedItem.takeOneStackInternal());
            if (!remaining.isEmpty()) {
                // Put back the leftover items, should be only one entry
                for (ItemStack leftover : remaining.values()) {
                    stackedItem.addAmount(BigInteger.valueOf(leftover.getAmount()));
                    return; // Return because addAmount triggers save and update name
                }
            }
        }
        stackedItem.setAmount(stackedItem.getAmount()); // Trigger save and update name
    }

    private boolean isValidItemStack(ItemStack itemStack) {
        return itemStack != null && itemStack.getType() != org.bukkit.Material.AIR && itemStack.getAmount() > 0;
    }

    private void handleMobItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item, StackedItem stackedItem) {
        EntityEquipment equipment = livingEntity.getEquipment();
        if (equipment == null) {
            return; // Should not happen, but just in case
        }

        // Currently only players are supported for item pickup stacking
        // Give one item from the stack to the mob
        stackedItem.removeAmount(BigInteger.ONE);

        // A mob can hold a max stack of items in its hand, so take one stack out
        ItemStack itemStack = stackedItem.takeOneStack();
        equipment.setItemInMainHand(itemStack);
    }

    public boolean handleItemMerge(@NotNull Item from, @NotNull Item to) {
        Objects.requireNonNull(from, "from item cannot be null");
        Objects.requireNonNull(to, "to item cannot be null");

        StackedItemImpl toStack = new StackedItemImpl(to);
        StackedItem fromStack = getStackedItem(from);

        if (fromStack != null) {
            toStack.addAmount(fromStack.getAmount());
        } else {
            // If the from item is not a stacked item, just add its amount as normal
            ItemStack fromItemStack = from.getItemStack();
            if (fromItemStack != null) {
                toStack.addAmount(BigInteger.valueOf(fromItemStack.getAmount()));
            }
        }

        from.remove();
        return true;
    }

    public void handlePlayerDropItem(@NotNull Item item) {
        Objects.requireNonNull(item, "item cannot be null");
        
        ItemStack itemStack = item.getItemStack();
        if (!isValidItemStack(itemStack)) {
            return;
        }

        // Get the vanilla amount before we modify it
        int vanillaAmount = itemStack.getAmount();
        
        // Create a stacked item with the vanilla amount
        // The constructor modifies the item's PDC and sets ItemStack amount to 1
        new StackedItemImpl(item, BigInteger.valueOf(vanillaAmount));
    }
}
