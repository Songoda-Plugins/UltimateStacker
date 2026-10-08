package net.vortexdevelopment.ultimatestacker.stack.item;

import net.vortexdevelopment.vinject.di.DependencyRepository;
import net.vortexdevelopment.ultimatestacker.UltimateStacker;
import net.vortexdevelopment.ultimatestacker.api.modules.stack.item.StackedItem;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;

public class StackedItemImpl implements StackedItem {

    public static final NamespacedKey STACK_AMOUNT_KEY = new NamespacedKey(UltimateStacker.getInstance(), "stack_amount");

    @NotNull private final Item item;
    private BigInteger amount;
    private final int maxStackSize;

    public StackedItemImpl(@NotNull Item item) {
        this.item = item;
        this.amount = getAmountFromItem(item);
        this.maxStackSize = item.getItemStack().getMaxStackSize();
    }

    public StackedItemImpl(@NotNull Item item, BigInteger amount) {
        this.item = item;
        this.amount = amount;
        this.maxStackSize = item.getItemStack().getMaxStackSize();
        saveAmountToItem();
    }



    private BigInteger getAmountFromItem(@NotNull Item item) {
        ItemStack itemStack = item.getItemStack();

        PersistentDataContainer pdc = item.getPersistentDataContainer();
        String amountStr = pdc.get(STACK_AMOUNT_KEY, PersistentDataType.STRING);

        if (amountStr == null) {
            // Set if not present
            pdc.set(STACK_AMOUNT_KEY, PersistentDataType.STRING, String.valueOf(itemStack.getAmount()));
            return BigInteger.valueOf(itemStack.getAmount());
        }

        try {
            return new BigInteger(amountStr);
        } catch (NumberFormatException e) {
            return BigInteger.valueOf(itemStack.getAmount());
        }
    }

    private void saveAmountToItem() {
        // if amount is 0 remove the item
        if (amount.compareTo(BigInteger.ZERO) <= 0) {
            item.remove();
            return;
        }

        ItemStack stack = item.getItemStack();
        stack.setAmount(1);  // Make sure bukkit can always trigger a merge event
        item.setItemStack(stack);
        PersistentDataContainer pdc = this.item.getPersistentDataContainer();
        pdc.set(STACK_AMOUNT_KEY, PersistentDataType.STRING, amount.toString());
        ItemNameFormatter itemNameFormatter = DependencyRepository.getInstance().getDependencyOrNull(ItemNameFormatter.class);
        if (itemNameFormatter != null) {
            itemNameFormatter.applyStackedName(this);
        }
    }

    @Override
    public BigInteger getAmount() {
        return amount;
    }

    @Override
    public void setAmount(BigInteger amount) {
        this.amount = amount;
        saveAmountToItem();
    }

    @Override
    public void addAmount(BigInteger amountToAdd) {
        if (amountToAdd.compareTo(BigInteger.ZERO) < 0) {
            throw new IllegalArgumentException("Amount to add cannot be negative");
        }
        this.amount = this.amount.add(amountToAdd);
        saveAmountToItem();
    }

    @Override
    public void removeAmount(BigInteger amountToRemove) {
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
        return this.item;
    }

    @Override
    public int getMaxStackSize() {
        return maxStackSize;
    }

    @Override
    public @NotNull ItemStack getItemStack() {
        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(1);
        return itemStack;
    }

    @Override
    public @NotNull ItemStack takeOne() {

        // Bukkit will handle zero amount by removing the entity automatically
        this.amount = this.amount.subtract(BigInteger.ONE);
        saveAmountToItem();

        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(1);
        return itemStack;
    }

    @Override
    public @NotNull ItemStack takeOneStack() {
        int maxStackSize = this.item.getItemStack().getMaxStackSize();
        BigInteger amountToTake = this.amount.min(BigInteger.valueOf(maxStackSize));

        this.amount = this.amount.subtract(amountToTake);
        saveAmountToItem();

        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(amountToTake.intValue());
        return itemStack;
    }

    // Do not save the amount to the item
    ItemStack takeOneStackInternal() {
        BigInteger amountToTake = this.amount.min(BigInteger.valueOf(this.maxStackSize));

        this.amount = this.amount.subtract(amountToTake);

        ItemStack itemStack = this.item.getItemStack().clone();
        itemStack.setAmount(amountToTake.intValue());
        return itemStack;
    }
}

