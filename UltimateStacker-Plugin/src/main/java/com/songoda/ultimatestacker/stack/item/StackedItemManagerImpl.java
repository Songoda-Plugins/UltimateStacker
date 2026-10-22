package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.item.StackedItemSpawnEvent;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemManager;
import com.songoda.ultimatestacker.config.ItemConfig;
import com.songoda.ultimatestacker.config.ItemsConfig;
import com.songoda.ultimatestacker.config.item.ItemSetting;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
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

import static com.songoda.core.compatibility.folia.SchedulerUtils.isOwnedByCurrentRegion;

@Component
public class StackedItemManagerImpl implements StackedItemManager {

    @Inject
    private ItemConfig itemConfig;

    @Inject
    private ItemsConfig itemsConfig;

    @Inject
    private ItemNameFormatter itemNameFormatter;

    static int resolveMaximumStackSize(int globalMaximum, int itemMaximum) {
        globalMaximum = Math.max(1, globalMaximum);
        if (itemMaximum <= 0) {
            return globalMaximum;
        }
        return Math.min(itemMaximum, globalMaximum);
    }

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

        if (itemConfig.getWhitelist() != null && !itemConfig.getWhitelist().isEmpty()
                && !itemConfig.getWhitelist().contains(itemStack.getType())) {
            return false;
        }

        if (itemConfig.getDisabledItems() != null && itemConfig.getDisabledItems().contains(itemStack.getType())) {
            return false;
        }

        // Add any custom logic for items that shouldn't be stackable
        return true;
    }

    @Override
    public @Nullable StackedItem getStackedItem(@NotNull Item item) {
        Objects.requireNonNull(item, "item cannot be null");
        if (!isOwnedByCurrentRegion(item)) {
            return null;
        }
        if (!isStackedItem(item)) {
            return null;
        }
        return new StackedItemImpl(item, itemNameFormatter);
    }

    private boolean isStackedItem(Item item) {
        PersistentDataContainer dataContainer = item.getPersistentDataContainer();
        return dataContainer.has(Keys.STACK_AMOUNT, PersistentDataType.STRING);
    }

    @Override
    public @Nullable StackedItem createStackedItem(@NotNull ItemStack itemStack, @NotNull Location location, @NotNull BigInteger amount) {
        Objects.requireNonNull(itemStack, "itemStack cannot be null");
        Objects.requireNonNull(location, "location cannot be null");
        Objects.requireNonNull(amount, "amount cannot be null");
        if (location.getWorld() == null || !isOwnedByCurrentRegion(location)) {
            return null;
        }
        if (amount.compareTo(BigInteger.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (!isValidItemStack(itemStack)) {
            return null;
        }

        Item item = location.getWorld().spawn(location, Item.class, spawningItem -> {
            spawningItem.setItemStack(itemStack);
        });

        if (item == null || !item.isValid()) {
            return null;
        }

        StackedItemImpl stackedItem = new StackedItemImpl(item, amount, itemNameFormatter);

        // World.spawn already dispatched the Bukkit ItemSpawnEvent. Keep the compatibility event
        // available to StackedItemSpawnEvent listeners without firing the Bukkit event a second time.
        ItemSpawnEvent bukkitEvent = new ItemSpawnEvent(item);
        StackedItemSpawnEvent event = new StackedItemSpawnEvent(bukkitEvent, stackedItem);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || bukkitEvent.isCancelled()) {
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
        SchedulerUtils.requireOwnedByCurrentRegion(item, "Stacked item access");
        return new StackedItemImpl(item, amount, itemNameFormatter);
    }

    @Override
    public @NotNull StackedItem createStackedItem(@NotNull Item item) {
        Objects.requireNonNull(item, "item cannot be null");
        SchedulerUtils.requireOwnedByCurrentRegion(item, "Stacked item access");
        return new StackedItemImpl(item, itemNameFormatter);
    }

    @Override
    public void handleItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item) {
        Objects.requireNonNull(livingEntity, "livingEntity cannot be null");
        Objects.requireNonNull(item, "item cannot be null");
        if (!canHandleItemPickup(livingEntity, item)) {
            return;
        }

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
        if (!canHandleItemPickup(inventory, item)) {
            return;
        }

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

    public boolean canHandleItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item) {
        Objects.requireNonNull(livingEntity, "livingEntity cannot be null");
        Objects.requireNonNull(item, "item cannot be null");
        return isOwnedByCurrentRegion(livingEntity) && isOwnedByCurrentRegion(item);
    }

    public boolean canHandleItemPickup(@NotNull Inventory inventory, @NotNull Item item) {
        Objects.requireNonNull(inventory, "inventory cannot be null");
        Objects.requireNonNull(item, "item cannot be null");
        return isOwnedByCurrentRegion(item) && isOwnedByCurrentRegion(inventory);
    }

    private boolean isValidItemStack(ItemStack itemStack) {
        return itemStack != null && itemStack.getType() != Material.AIR && itemStack.getAmount() > 0;
    }

    private void handleMobItemPickup(@NotNull LivingEntity livingEntity, @NotNull Item item, StackedItem stackedItem) {
        EntityEquipment equipment = livingEntity.getEquipment();
        if (equipment == null) {
            return; // Should not happen, but just in case
        }

        // A mob can hold one item stack in its hand, so remove exactly the amount transferred.
        ItemStack itemStack = stackedItem.takeOneStack();
        equipment.setItemInMainHand(itemStack);
    }

    public boolean handleItemMerge(@NotNull Item from, @NotNull Item to) {
        Objects.requireNonNull(from, "from item cannot be null");
        Objects.requireNonNull(to, "to item cannot be null");
        if (!isOwnedByCurrentRegion(from) || !isOwnedByCurrentRegion(to)) {
            return false;
        }

        if (!isEnabled() || from.getWorld() != to.getWorld()
                || itemConfig.getDisabledWorlds() != null && itemConfig.getDisabledWorlds().contains(from.getWorld().getName())
                || !from.getItemStack().isSimilar(to.getItemStack())
                || !canStack(from.getItemStack()) || !canStack(to.getItemStack())) {
            return false;
        }

        StackedItemImpl toStack = new StackedItemImpl(to, itemNameFormatter);
        StackedItem fromStack = getStackedItem(from);

        if (fromStack == null) {
            fromStack = new StackedItemImpl(from, itemNameFormatter);
        }

        BigInteger maximum = BigInteger.valueOf(getMaximumStackSize(to.getItemStack().getType()));
        if (maximum.signum() <= 0) {
            return false;
        }
        BigInteger combined = fromStack.getAmount().add(toStack.getAmount());
        BigInteger mergedAmount = combined.min(maximum);
        BigInteger remainingAmount = combined.subtract(mergedAmount);

        toStack.setAmount(mergedAmount);
        if (remainingAmount.signum() > 0) {
            fromStack.setAmount(remainingAmount);
        } else {
            fromStack.getItem().remove();
        }

        return true;
    }

    private int getMaximumStackSize(Material material) {
        ItemSetting setting = itemsConfig.getSettings(material);
        int itemMaximum = setting == null ? -1 : setting.getMaxStackSize();
        return resolveMaximumStackSize(itemConfig.getMaxStackSize(), itemMaximum);
    }

    public void handlePlayerDropItem(@NotNull Item item) {
        Objects.requireNonNull(item, "item cannot be null");
        if (!isOwnedByCurrentRegion(item)) {
            return;
        }

        ItemStack itemStack = item.getItemStack();
        if (!isValidItemStack(itemStack)) {
            return;
        }

        // Get the vanilla amount before we modify it
        int vanillaAmount = itemStack.getAmount();

        // Create a stacked item with the vanilla amount
        // The constructor modifies the item's PDC and sets ItemStack amount to 1
        new StackedItemImpl(item, BigInteger.valueOf(vanillaAmount), itemNameFormatter);
    }
}
