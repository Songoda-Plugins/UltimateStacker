package com.songoda.ultimatestacker.stack.item;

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

public class StackedItemImpl implements StackedItem {

    @NotNull
    private final Item item;
    private final ItemNameFormatter itemNameFormatter;
    private final BigInteger maxStackSize;
    private BigInteger amount;

    public StackedItemImpl(@NotNull Item item, @NotNull ItemNameFormatter itemNameFormatter) {
        this.item = item;
        requireItemOwner();
        this.itemNameFormatter = itemNameFormatter;
        this.amount = getAmountFromItem(item);
        this.maxStackSize = BigInteger.valueOf(item.getItemStack().getMaxStackSize());
    }

    public StackedItemImpl(@NotNull Item item, BigInteger amount, @NotNull ItemNameFormatter itemNameFormatter) {
        this.item = item;
        requireItemOwner();
        this.itemNameFormatter = itemNameFormatter;
        this.amount = requireAmount(amount);
        this.maxStackSize = BigInteger.valueOf(item.getItemStack().getMaxStackSize());
        saveAmountToItem();
    }

    private static BigInteger requireAmount(BigInteger amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }
        return amount;
    }

    private BigInteger getAmountFromItem(@NotNull Item item) {
        ItemStack itemStack = item.getItemStack();

        PersistentDataContainer pdc = item.getPersistentDataContainer();
        String amountStr = pdc.get(Keys.STACK_AMOUNT, PersistentDataType.STRING);

        if (amountStr == null) {
            // Set if not present
            pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, String.valueOf(itemStack.getAmount()));
            return BigInteger.valueOf(itemStack.getAmount());
        }

        try {
            BigInteger storedAmount = new BigInteger(amountStr);
            if (storedAmount.signum() > 0) {
                return storedAmount;
            }
        } catch (NumberFormatException e) {
            // Fall back to the live Bukkit stack below when stored data is malformed.
        }

        BigInteger fallbackAmount = BigInteger.valueOf(Math.max(1, itemStack.getAmount()));
        pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, fallbackAmount.toString());
        return fallbackAmount;
    }

    private void saveAmountToItem() {
        requireItemOwner();
        // if amount is 0 remove the item
        if (amount.compareTo(BigInteger.ZERO) <= 0) {
            item.remove();
            return;
        }

        ItemStack stack = item.getItemStack();
        stack.setAmount(1);  // Make sure bukkit can always trigger a merge event
        item.setItemStack(stack);
        PersistentDataContainer pdc = this.item.getPersistentDataContainer();
        pdc.set(Keys.STACK_AMOUNT, PersistentDataType.STRING, amount.toString());
        itemNameFormatter.applyStackedName(this);
    }

    @Override
    public @NonNull BigInteger getAmount() {
        requireItemOwner();
        return amount;
    }

    @Override
    public void setAmount(@NonNull BigInteger amount) {
        requireItemOwner();
        this.amount = requireAmount(amount);
        saveAmountToItem();
    }

    @Override
    public void addAmount(@NonNull BigInteger amountToAdd) {
        requireItemOwner();
        requireAmount(amountToAdd);
        if (amountToAdd.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        this.amount = this.amount.add(amountToAdd);
        saveAmountToItem();
    }

    @Override
    public void removeAmount(@NonNull BigInteger amountToRemove) {
        requireItemOwner();
        requireAmount(amountToRemove);
        if (amountToRemove.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to remove cannot be negative");
        }
        if (this.amount.subtract(amountToRemove).compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be less than zero");
        }
        this.amount = this.amount.subtract(amountToRemove);
        saveAmountToItem();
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
        requireItemOwner();

        // Bukkit will handle zero amount by removing the entity automatically
        this.amount = this.amount.subtract(BigInteger.ONE);
        saveAmountToItem();

        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(1);
        return itemStack;
    }

    @Override
    public @NotNull ItemStack takeOneStack() {
        requireItemOwner();
        BigInteger amountToTake = this.amount.min(this.maxStackSize);

        this.amount = this.amount.subtract(amountToTake);
        saveAmountToItem();

        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(amountToTake.intValueExact());
        return itemStack;
    }

    // Do not save the amount to the item
    ItemStack takeOneStackInternal() {
        requireItemOwner();
        BigInteger amountToTake = this.amount.min(this.maxStackSize);

        this.amount = this.amount.subtract(amountToTake);

        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(amountToTake.intValueExact());
        return itemStack;
    }

    private void requireItemOwner() {
        SchedulerUtils.requireFoliaOwnedByCurrentRegion(item, "Stacked item access");
    }
}

