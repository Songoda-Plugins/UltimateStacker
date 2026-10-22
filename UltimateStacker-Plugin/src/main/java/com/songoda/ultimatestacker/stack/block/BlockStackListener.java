package com.songoda.ultimatestacker.stack.block;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.plugin.HookManager;
import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatestacker.config.BlockConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.math.BigInteger;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RegisterListener
public class BlockStackListener implements Listener {

    private final Map<BlockBreakEvent, StackedBlockImpl> pendingFinalBreaks = new ConcurrentHashMap<>();

    @Inject
    private BlockConfig blockConfig;

    @Inject
    private StackedBlockManagerImpl stackedBlockManagerImpl;


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!blockConfig.isEnabled()) {
            return;
        }

        Block block = event.getBlock();
        if (!SchedulerUtils.isOwnedByCurrentRegion(event.getPlayer(), block)) {
            return;
        }
        Location location = block.getLocation();
        Material material = block.getType();

        // Check if it's a stacked block
        StackedBlockImpl stackedBlock = stackedBlockManagerImpl.getStackedBlock(location);
        if (stackedBlock == null) {
            return;
        }

        boolean customBlock = HookManager.getCustomBlockId(block) != null;
        ItemStack drop = customBlock ? stackedBlockManagerImpl.createItemStack(stackedBlock.getMaterial(), 1) : null;
        if (customBlock && drop == null) {
            event.setCancelled(true);
            return;
        }

        // Handle sneak break
        if (event.getPlayer().isSneaking()) {
            event.setCancelled(true);
            stackedBlockManagerImpl.handleSneakBreak(event.getPlayer(), block);
            return;
        }

        // Normal break - remove one from stack
        if (stackedBlock.getAmount().compareTo(BigInteger.ONE) > 0) {
            event.setCancelled(true);
            BigInteger previousAmount = stackedBlock.getAmount();
            stackedBlock.removeAmount(BigInteger.ONE);

            // Save the updated amount and update hologram
            if (!stackedBlockManagerImpl.saveAndUpdateHologram(stackedBlock)) {
                stackedBlock.setAmount(previousAmount);
                return;
            }

            // Drop one block
            stackedBlockManagerImpl.giveOrDrop(event.getPlayer(), block, customBlock ? drop : new ItemStack(block.getType(), 1));
        } else {
            // Last block, remove stack
            if (customBlock) {
                event.setCancelled(true);
                if (stackedBlockManagerImpl.removeStack(location)) {
                    block.setType(Material.AIR);
                    stackedBlockManagerImpl.giveOrDrop(event.getPlayer(), block, drop);
                }
                return;
            }
            if (!stackedBlockManagerImpl.removeStack(location)) {
                event.setCancelled(true);
                return;
            }
            if (blockConfig.isDropDirectlyToPlayer()) {
                event.setCancelled(true);
                block.setType(Material.AIR);
                stackedBlockManagerImpl.giveOrDrop(event.getPlayer(), block, new ItemStack(material, 1));
            } else {
                pendingFinalBreaks.put(event, stackedBlock);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreakMonitor(BlockBreakEvent event) {
        StackedBlockImpl removedStack = pendingFinalBreaks.remove(event);
        if (removedStack == null) {
            return;
        }
        boolean cancelled = event.isCancelled();
        Location location = removedStack.getLocation();
        SchedulerUtils.runLocationTaskLater(SongodaPlugin.getInstance(), location, () -> {
            if (cancelled) {
                stackedBlockManagerImpl.restoreStack(removedStack);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!blockConfig.isEnabled()) {
            return;
        }

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        if (!SchedulerUtils.isOwnedByCurrentRegion(event.getPlayer(), block)) {
            return;
        }

        ItemStack itemInHand = event.getItem();
        if (itemInHand == null) {
            return;
        }

        if (stackedBlockManagerImpl.handleRightClickStack(event.getPlayer(), block, itemInHand)) {
            event.setCancelled(true);
        }
    }

}

