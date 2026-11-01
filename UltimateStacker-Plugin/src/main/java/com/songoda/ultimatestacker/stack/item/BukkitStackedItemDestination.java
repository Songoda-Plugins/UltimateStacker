package com.songoda.ultimatestacker.stack.item;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatestacker.api.modules.stack.item.StackedItemDestination;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

final class BukkitStackedItemDestination implements StackedItemDestination {

    private final Inventory inventory;

    BukkitStackedItemDestination(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public boolean isSafeOnCurrentThread() {
        return SchedulerUtils.isOwnedByCurrentRegion(inventory);
    }

    @Override
    public int insert(@NotNull ItemStack offered) {
        if (!isSafeOnCurrentThread()) {
            throw new IllegalStateException("The current thread does not own the receiving inventory");
        }
        int amount = offered.getAmount();
        ItemStack[] snapshot = cloneContents(inventory.getStorageContents());
        try {
            Map<Integer, ItemStack> leftovers = inventory.addItem(offered.clone());
            int remaining = 0;
            for (ItemStack leftover : leftovers.values()) {
                if (leftover == null || leftover.getAmount() < 0 || leftover.getAmount() > amount - remaining) {
                    throw new IllegalStateException("Inventory returned invalid insertion leftovers");
                }
                remaining += leftover.getAmount();
            }
            return amount - remaining;
        } catch (RuntimeException exception) {
            try {
                inventory.setStorageContents(snapshot);
            } catch (RuntimeException rollbackFailure) {
                exception.addSuppressed(rollbackFailure);
                throw new UncertainInsertionException(exception);
            }
            throw exception;
        }
    }

    static final class UncertainInsertionException extends IllegalStateException {

        UncertainInsertionException(RuntimeException cause) {
            super("Inventory insertion failed and its previous contents could not be restored", cause);
        }
    }

    private static ItemStack[] cloneContents(ItemStack[] contents) {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int index = 0; index < contents.length; index++) {
            copy[index] = contents[index] == null ? null : contents[index].clone();
        }
        return copy;
    }
}
