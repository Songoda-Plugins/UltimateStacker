package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.config.BlockConfig;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.Map;
import java.util.function.Consumer;

public final class StackedBlockDropHandler {

    private StackedBlockDropHandler() {
    }

    public static void handleSneakBreak(Player player, Block block, StackedBlockManagerImpl manager, BlockConfig blockConfig) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(player) || !SchedulerUtils.isOwnedByCurrentRegion(block) || !player.isSneaking()) {
            return;
        }

        Location location = block.getLocation();
        StackedBlockImpl stackedBlock = manager.getStackedBlock(location);
        if (stackedBlock == null) {
            return;
        }

        String material = stackedBlock.getMaterial();
        ItemStack itemPrototype = manager.createItemStack(material, 1);
        if (itemPrototype == null) {
            return;
        }
        BigInteger maxStackSize = BigInteger.valueOf(itemPrototype.getMaxStackSize());
        StackedBlockBreakMode behavior = blockConfig.getSneakBreakBehavior();
        if (behavior == null) {
            behavior = StackedBlockBreakMode.DROP_ALL;
        }
        BigInteger amount = getRemovableAmount(stackedBlock.getAmount(), blockConfig.getMaxRemovable(), behavior);
        if (behavior == StackedBlockBreakMode.FILL_INVENTORY) {
            amount = getAvailableInventoryCapacity(player, itemPrototype, amount);
            if (amount.signum() == 0) {
                return;
            }
        }

        if (amount.compareTo(stackedBlock.getAmount()) >= 0) {
            if (!manager.removeStack(location)) {
                return;
            }
            block.setType(Material.AIR);
        } else {
            BigInteger previousAmount = stackedBlock.getAmount();
            stackedBlock.removeAmount(amount);
            if (!manager.saveAndUpdateHologram(stackedBlock)) {
                stackedBlock.setAmount(previousAmount);
                return;
            }
        }

        // Handle drops based on config
        switch (behavior) {
            case DROP_ALL, DROP_ONE -> dropAll(player, block, material, amount, maxStackSize, manager);
            case FILL_INVENTORY -> fillInventory(player, block, material, amount, maxStackSize, false, manager);
            case DIRECT_GIVE -> fillInventory(player, block, material, amount, maxStackSize, true, manager);
        }

        Lang.send(player, "Blocks.Stack Broken", new MiniMessagePlaceholder("amount", amount.toString()));
    }

    static BigInteger getRemovableAmount(BigInteger stackAmount, int maxRemovable, StackedBlockBreakMode behavior) {
        if (behavior == StackedBlockBreakMode.DROP_ONE) {
            return stackAmount.min(BigInteger.ONE);
        }
        return maxRemovable > 0 ? stackAmount.min(BigInteger.valueOf(maxRemovable)) : stackAmount;
    }

    public static BigInteger getAvailableInventoryCapacity(Player player, ItemStack itemPrototype, BigInteger limit) {
        int maxStackSize = itemPrototype.getMaxStackSize();
        BigInteger capacity = BigInteger.ZERO;
        for (ItemStack contents : player.getInventory().getStorageContents()) {
            if (contents == null || contents.getType().isAir()) {
                capacity = capacity.add(BigInteger.valueOf(maxStackSize));
            } else if (contents.isSimilar(itemPrototype)) {
                capacity = capacity.add(BigInteger.valueOf(Math.max(0, maxStackSize - contents.getAmount())));
            }
            if (capacity.compareTo(limit) >= 0) {
                return limit;
            }
        }
        return capacity.min(limit);
    }

    public static void dropAll(Player player, Block block, String material, BigInteger amount,
                               BigInteger maxStackSize, StackedBlockManagerImpl manager) {
        forEachDropStack(material, amount, maxStackSize, drop -> manager.giveOrDrop(player, block, drop), manager);
    }

    public static void fillInventory(Player player, Block block, String material, BigInteger amount,
                                    BigInteger maxStackSize, boolean dropOverflow, StackedBlockManagerImpl manager) {
        BigInteger remaining = amount;
        while (remaining.signum() > 0) {
            int stackSize = remaining.min(maxStackSize).intValueExact();
            ItemStack drop = manager.createItemStack(material, stackSize);
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(drop);
            dropOverflowItems(block, overflow);
            if (!dropOverflow && !overflow.isEmpty()) {
                break;
            }
            remaining = remaining.subtract(BigInteger.valueOf(stackSize));
        }
    }

    public static void forEachDropStack(String material, BigInteger amount, BigInteger maxStackSize,
                                       Consumer<ItemStack> dropConsumer, StackedBlockManagerImpl manager) {
        BigInteger remaining = amount;
        while (remaining.signum() > 0) {
            int stackSize = remaining.min(maxStackSize).intValueExact();
            dropConsumer.accept(manager.createItemStack(material, stackSize));
            remaining = remaining.subtract(BigInteger.valueOf(stackSize));
        }
    }

    public static void dropOverflowItems(Block block, Map<Integer, ItemStack> overflow) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(block)) {
            return;
        }
        for (ItemStack overflowItem : overflow.values()) {
            block.getWorld().dropItemNaturally(block.getLocation(), overflowItem);
        }
    }
}
