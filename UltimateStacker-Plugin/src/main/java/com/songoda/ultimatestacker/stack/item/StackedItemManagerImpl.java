package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.SongodaPlugin;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.event.item.StackedItemSpawnEvent;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemManager;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemDestination;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemTransferResult;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemTransferResult.Status;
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
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;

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

        StackedItem stackedItem = getStackedItem(item);
        if (stackedItem == null) {
            return;
        }
        transferTo(inventory, stackedItem);
    }

    @Override
    public @NotNull StackedItemTransferResult transferTo(@NotNull Inventory inventory, @NotNull StackedItem source) {
        Objects.requireNonNull(inventory, "inventory cannot be null");
        return transferTo(new BukkitStackedItemDestination(inventory), source);
    }

    @Override
    public @NotNull StackedItemTransferResult transferTo(@NotNull StackedItemDestination destination, @NotNull StackedItem source) {
        Objects.requireNonNull(destination, "destination cannot be null");
        Objects.requireNonNull(source, "source cannot be null");
        Item item;
        try {
            item = source.getItem();
        } catch (IllegalStateException exception) {
            return new StackedItemTransferResult(BigInteger.ZERO, BigInteger.ZERO, Status.REJECTED);
        }
        if (!isOwnedByCurrentRegion(item)) {
            return new StackedItemTransferResult(BigInteger.ZERO, BigInteger.ZERO, Status.REJECTED);
        }
        if (!item.isValid() || !isStackedItem(item)) {
            return new StackedItemTransferResult(BigInteger.ZERO, BigInteger.ZERO, Status.REJECTED);
        }
        StackedItemImpl current = new StackedItemImpl(item, itemNameFormatter);
        BigInteger amount = current.getAmount();
        UUID id = item.getUniqueId();
        if (amount.signum() <= 0 || ItemTransferGuard.isQuarantined(item) || !ItemTransferGuard.begin(id)) {
            return new StackedItemTransferResult(BigInteger.ZERO, amount, Status.REJECTED);
        }
        try {
            return transferGuarded(destination, current, amount);
        } finally {
            ItemTransferGuard.end(id);
        }
    }

    private StackedItemTransferResult transferGuarded(StackedItemDestination destination, StackedItemImpl source, BigInteger initialAmount) {
        BigInteger remaining = initialAmount;
        BigInteger transferred = BigInteger.ZERO;
        try {
            if (!destination.isSafeOnCurrentThread()) {
                return new StackedItemTransferResult(transferred, remaining, Status.REJECTED);
            }
            ItemStack prototype = source.getItemStack();
            int maximum = prototype.getMaxStackSize();
            if (maximum <= 0) {
                return new StackedItemTransferResult(transferred, remaining, Status.REJECTED);
            }
            while (remaining.signum() > 0) {
                int offered = remaining.min(BigInteger.valueOf(maximum)).intValueExact();
                ItemStack batch = prototype.clone();
                batch.setAmount(offered);
                int accepted = destination.insert(batch);
                if (accepted < 0 || accepted > offered) {
                    ItemTransferGuard.quarantine(source.getItem());
                    throw new IllegalStateException("Destination accepted " + accepted + " items from an offer of " + offered);
                }
                if (accepted > 0) {
                    remaining = remaining.subtract(BigInteger.valueOf(accepted));
                    transferred = transferred.add(BigInteger.valueOf(accepted));
                    try {
                        source.persistAmount(remaining);
                    } catch (RuntimeException exception) {
                        ItemTransferGuard.quarantine(source.getItem());
                        throw exception;
                    }
                }
                if (accepted < offered) {
                    break;
                }
            }
            Status status = remaining.signum() == 0 ? Status.COMPLETE : transferred.signum() == 0 ? Status.NO_SPACE : Status.PARTIAL;
            return new StackedItemTransferResult(transferred, remaining, status);
        } catch (RuntimeException exception) {
            if (exception instanceof BukkitStackedItemDestination.UncertainInsertionException) {
                ItemTransferGuard.quarantine(source.getItem());
            }
            SongodaPlugin.getInstance().getLogger().log(Level.SEVERE,
                    "Stacked item destination failed for " + source.getItem().getUniqueId() + ". Transfer stopped; adapters must insert atomically.", exception);
            return new StackedItemTransferResult(transferred, remaining, Status.DESTINATION_ERROR);
        } finally {
            if (transferred.signum() > 0 && remaining.signum() > 0) {
                source.refreshName();
            }
        }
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

        UUID id = item.getUniqueId();
        if (!item.isValid() || ItemTransferGuard.isQuarantined(item) || !ItemTransferGuard.begin(id)) {
            return;
        }
        try {
            StackedItemImpl current = new StackedItemImpl(item, itemNameFormatter);
            BigInteger amount = current.getAmount();
            if (amount.signum() <= 0) {
                return;
            }
            BigInteger accepted = amount.min(current.getMaxStackSize());
            ItemStack itemStack = current.getItemStack();
            itemStack.setAmount(accepted.intValueExact());
            equipment.setItemInMainHand(itemStack);
            try {
                current.persistAmount(amount.subtract(accepted));
            } catch (RuntimeException exception) {
                ItemTransferGuard.quarantine(item);
                throw exception;
            }
            current.refreshName();
        } finally {
            ItemTransferGuard.end(id);
        }
    }

    public boolean handleItemMerge(@NotNull Item from, @NotNull Item to) {
        Objects.requireNonNull(from, "from item cannot be null");
        Objects.requireNonNull(to, "to item cannot be null");
        if (!isOwnedByCurrentRegion(from) || !isOwnedByCurrentRegion(to)) {
            return false;
        }
        if (ItemTransferGuard.isActive(from.getUniqueId()) || ItemTransferGuard.isActive(to.getUniqueId())) {
            return false;
        }
        if (ItemTransferGuard.isQuarantined(from) || ItemTransferGuard.isQuarantined(to)) {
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
