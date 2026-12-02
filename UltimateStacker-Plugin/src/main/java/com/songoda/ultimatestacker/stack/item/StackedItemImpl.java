package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItem;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.math.BigInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

public class StackedItemImpl implements StackedItem {

    @NotNull
    private final Item item;
    private final ItemNameFormatter itemNameFormatter;
    private final BigInteger maxStackSize;

    public StackedItemImpl(@NotNull Item item, @NotNull ItemNameFormatter itemNameFormatter) {
        this.item = item;
        requireItemOwner();
        this.itemNameFormatter = itemNameFormatter;
        getAmountFromItem(item);
        this.maxStackSize = BigInteger.valueOf(item.getItemStack().getMaxStackSize());
    }

    public StackedItemImpl(@NotNull Item item, BigInteger amount, @NotNull ItemNameFormatter itemNameFormatter) {
        this.item = item;
        requireItemOwner();
        this.itemNameFormatter = itemNameFormatter;
        requireMutable();
        this.maxStackSize = BigInteger.valueOf(item.getItemStack().getMaxStackSize());
        persistAmount(amount);
        refreshName();
    }

    private static BigInteger requireAmount(BigInteger amount) {
        if (amount == null || amount.signum() < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        return amount;
    }

    private BigInteger getAmountFromItem(@NotNull Item item) {
        if (item.isDead()) {
            return BigInteger.ZERO;
        }
        ItemStack itemStack = item.getItemStack();

        PersistentDataContainer pdc = item.getPersistentDataContainer();
        String amountStr = pdc.get(Keys.STACK_AMOUNT, PersistentDataType.STRING);

        if (amountStr == null) {
            // Set if not present
            ItemTransferGuard.requireMutable(item);
            pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, String.valueOf(itemStack.getAmount()));
            return BigInteger.valueOf(itemStack.getAmount());
        }

        try {
            BigInteger storedAmount = new BigInteger(amountStr);
            if (storedAmount.signum() >= 0) {
                return storedAmount;
            }
        } catch (NumberFormatException e) {
            // Fall back to the live Bukkit stack below when stored data is malformed.
        }

        BigInteger fallbackAmount = BigInteger.valueOf(Math.max(1, itemStack.getAmount()));
        ItemTransferGuard.requireMutable(item);
        pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, fallbackAmount.toString());
        return fallbackAmount;
    }

    void persistAmount(BigInteger amount) {
        requireItemOwner();
        requireAmount(amount);
        item.getPersistentDataContainer().set(Keys.STACK_AMOUNT, PersistentDataType.STRING, amount.toString());
        if (amount.signum() == 0) {
            item.remove();
            return;
        }

        ItemStack stack = item.getItemStack();
        stack.setAmount(1);  // Make sure bukkit can always trigger a merge event
        item.setItemStack(stack);
    }

    void refreshName() {
        requireItemOwner();
        if (item.isDead() || getAmount().signum() == 0) {
            return;
        }
        try {
            itemNameFormatter.applyStackedName(this);
        } catch (RuntimeException exception) {
            Logger logger = SongodaPlugin.getInstance() == null ? Logger.getLogger(StackedItemImpl.class.getName()) : SongodaPlugin.getInstance().getLogger();
            if (logger == null) {
                logger = Logger.getLogger(StackedItemImpl.class.getName());
            }
            logger.log(Level.WARNING, "Failed to refresh stacked item name for " + item.getUniqueId() + ". Stored amount remains authoritative.", exception);
        }
    }

    @Override
    public @NonNull BigInteger getAmount() {
        requireItemOwner();
        return getAmountFromItem(item);
    }

    @Override
    public void setAmount(@NonNull BigInteger amount) {
        requireMutable();
        persistAmount(amount);
        refreshName();
    }

    @Override
    public void addAmount(@NonNull BigInteger amountToAdd) {
        requireMutable();
        requireAmount(amountToAdd);
        if (amountToAdd.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        persistAmount(getAmount().add(amountToAdd));
        refreshName();
    }

    @Override
    public void removeAmount(@NonNull BigInteger amountToRemove) {
        requireMutable();
        requireAmount(amountToRemove);
        if (amountToRemove.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to remove cannot be negative");
        }
        BigInteger remaining = getAmount().subtract(amountToRemove);
        if (remaining.signum() < 0) {
            throw new IllegalArgumentException("Amount cannot be less than zero");
        }
        persistAmount(remaining);
        refreshName();
    }

    @Override
    public @NotNull Item getItem() {
        requireItemOwner();
        return this.item;
    }

    @Override
    public @NotNull Location getLocation() {
        requireItemOwner();
        return this.item.getLocation().clone();
    }

    @Override
    public @NotNull BigInteger getMaxStackSize() {
        return maxStackSize;
    }

    @Override
    public @NotNull ItemStack getItemStack() {
        requireItemOwner();
        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(1);
        return itemStack;
    }

    @Override
    public @NotNull ItemStack takeOne() {
        return take(BigInteger.ONE);
    }

    @Override
    public @NotNull ItemStack takeOneStack() {
        return take(getAmount().min(this.maxStackSize));
    }

    private ItemStack take(BigInteger amountToTake) {
        requireMutable();
        BigInteger remaining = getAmount().subtract(amountToTake);
        if (amountToTake.signum() <= 0 || remaining.signum() < 0) {
            throw new IllegalArgumentException("Cannot take more items than the stack contains");
        }
        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(amountToTake.intValueExact());
        persistAmount(remaining);
        refreshName();
        return itemStack;
    }

    private void requireMutable() {
        requireItemOwner();
        ItemTransferGuard.requireMutable(item);
        if (getAmountFromItem(item).signum() == 0) {
            throw new IllegalStateException("Cannot mutate an exhausted stacked item.");
        }
    }

    private void requireItemOwner() {
        SchedulerUtils.requireFoliaOwnedByCurrentRegion(item, "Stacked item access");
    }
}

