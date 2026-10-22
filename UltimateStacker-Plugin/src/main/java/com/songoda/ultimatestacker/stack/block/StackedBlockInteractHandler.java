package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatestacker.config.BlockConfig;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;

public final class StackedBlockInteractHandler {

    private StackedBlockInteractHandler() {
    }

    public static boolean handleRightClickStack(
            Player player,
            Block block,
            ItemStack itemInHand,
            StackedBlockManagerImpl manager,
            BlockConfig blockConfig
    ) {
        if (!SchedulerUtils.isOwnedByCurrentRegion(player) || !SchedulerUtils.isOwnedByCurrentRegion(block) || itemInHand == null || itemInHand.getType().isAir()) {
            return false;
        }

        String blockIdentity = manager.getBlockIdentity(block);
        if (!manager.canStack(block, itemInHand)) {
            return false;
        }

        Location location = block.getLocation();
        int amountInHand = itemInHand.getAmount();

        StackedBlockImpl stackedBlock = manager.getStackedBlock(location);
        if (stackedBlock == null) {
            // The clicked block forms the initial stack; consume one item from the hand.
            if (manager.createStack(location, blockIdentity, BigInteger.TWO) == null) {
                return false;
            }
            consume(itemInHand, 1);
            Lang.send(player, "Blocks.Stack Created", new MiniMessagePlaceholder("amount", "2"));
        } else {
            // Merge into existing stack
            int amountToAdd = blockConfig.isAlwaysAddAll() || player.isSneaking() ? amountInHand : 1;
            if (!manager.mergeStack(location, blockIdentity, BigInteger.valueOf(amountToAdd))) {
                return false;
            }
            consume(itemInHand, amountToAdd);
        }
        return true;
    }

    private static void consume(ItemStack item, int amount) {
        int remaining = item.getAmount() - amount;
        item.setAmount(Math.max(0, remaining));
    }
}
